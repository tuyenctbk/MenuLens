package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.OfflineDishCatalog
import com.example.model.AnalysisEngine
import com.example.model.DietaryRestriction
import com.example.model.DishItem
import com.example.model.ResilienceTestMode
import com.example.model.ScannedMenu
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.IOException
import java.net.UnknownHostException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MenuLensAiRepo"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface MenuAnalysisOutcome {
    data class Success(
        val menu: ScannedMenu,
        val consumedAiQuota: Boolean,
        val usedFallbackCascade: Boolean = false
    ) : MenuAnalysisOutcome
    data class Error(val message: String) : MenuAnalysisOutcome
}

sealed interface SingleDishHydrationOutcome {
    data class Success(
        val dish: DishItem,
        val engine: AnalysisEngine,
        val consumedAiQuota: Boolean = true,
        val usedFallbackCascade: Boolean = false
    ) : SingleDishHydrationOutcome
    data class QuotaFallback(val message: String) : SingleDishHydrationOutcome
    data class Error(val message: String) : SingleDishHydrationOutcome
}

class MenuLensAiRepository {

    private val dishSchema = Schema.obj(
        properties = mapOf(
            "localName" to Schema.string(description = "Original dish name in the menu's local script"),
            "englishName" to Schema.string(description = "Clear, appetizing English translation"),
            "pronunciation" to Schema.string(description = "Easy phonetic pronunciation for an English speaker"),
            "category" to Schema.enumeration(
                values = listOf("Starters", "Mains", "Sides", "Desserts", "Drinks"),
                description = "Menu course category"
            ),
            "price" to Schema.string(description = "Price shown on the menu or empty string if none"),
            "culturalExplanation" to Schema.string(
                description = "2-3 vivid sentences explaining what the dish actually is, cooking method, flavor/texture, and how locals eat it"
            ),
            "referenceVisualDescription" to Schema.string(
                description = "Concrete visual plating description so the traveler recognizes what arrives at the table"
            ),
            "hiddenIngredients" to Schema.array(
                items = Schema.string(),
                description = "Hidden broths, sauces, fats, or cross-contamination risks (e.g. pork bone stock, fish sauce, peanuts)"
            ),
            "allergenTags" to Schema.array(
                items = Schema.enumeration(
                    values = listOf(
                        "PEANUTS", "TREE_NUTS", "SHELLFISH", "FISH", "GLUTEN",
                        "DAIRY", "PORK", "BEEF", "CHICKEN", "MEAT", "EGGS", "SOY", "ALCOHOL"
                    )
                ),
                description = "Canonical dietary/allergen tags present or likely in this dish"
            ),
            "spiceLevel" to Schema.integer(description = "Spice heat from 0 (mild) to 3 (very spicy)"),
            "orderPhraseLocal" to Schema.string(description = "Polite phrase in the local language to order 1 portion of this dish"),
            "orderPhrasePhonetic" to Schema.string(description = "Phonetic pronunciation of the local order phrase")
        )
    )

    private val menuAnalysisSchema = Schema.obj(
        properties = mapOf(
            "restaurantTitle" to Schema.string(description = "Inferred restaurant or cuisine title"),
            "detectedLanguage" to Schema.string(description = "Human-readable language name, e.g. Japanese, Vietnamese, Spanish"),
            "languageCode" to Schema.string(description = "BCP-47 language code for TTS, e.g. ja-JP, vi-VN, es-MX, fr-FR, it-IT, th-TH, ko-KR"),
            "cuisineType" to Schema.string(description = "Regional culinary style, e.g. Tokyo Izakaya, Northern Vietnamese"),
            "diningEtiquetteTip" to Schema.string(description = "One practical local dining or ordering tip for a traveler"),
            "rawOcrText" to Schema.string(description = "Verbatim OCR-extracted menu lines as printed on the photo in the original script, separated by newlines"),
            "dishes" to Schema.array(
                items = dishSchema,
                description = "Up to 10 key dishes decoded from the menu"
            )
        )
    )

    private val menuDedupCache = FingerprintDedupCache<ScannedMenu>()

    private fun buildMenuConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = menuAnalysisSchema
        maxOutputTokens = AiModelConfig.MENU_MAX_OUTPUT_TOKENS
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun buildSingleDishConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dishSchema
        maxOutputTokens = AiModelConfig.SINGLE_DISH_MAX_OUTPUT_TOKENS
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPromptText =
        "You are Menu Lens, an expert culinary anthropologist and food-allergy safety guide for international travelers. " +
            "Never give bare word-for-word translations; explain what each dish actually is, how it is prepared, what it looks like on the plate, " +
            "and call out culturally hidden ingredients (like bonito dashi, fish sauce, pork lard, mirin alcohol, or peanut sauces). " +
            "Keep descriptions crisp, warm, and immediately scannable at a restaurant table."

    private val systemPrompt = content { text(systemPromptText) }

    // Lazily initialized primary & economy lite models via centralized AiModelConfig
    private val primaryMenuModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.PRIMARY_REASONING_MODEL,
            generationConfig = buildMenuConfig(AiModelConfig.PRIMARY_THINKING_LEVEL),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackMenuModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.ECONOMY_LITE_MODEL,
            generationConfig = buildMenuConfig(AiModelConfig.ECONOMY_THINKING_LEVEL),
            systemInstruction = systemPrompt
        )
    }

    private val primarySingleDishModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.PRIMARY_REASONING_MODEL,
            generationConfig = buildSingleDishConfig(AiModelConfig.PRIMARY_THINKING_LEVEL),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackSingleDishModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.ECONOMY_LITE_MODEL,
            generationConfig = buildSingleDishConfig(AiModelConfig.ECONOMY_THINKING_LEVEL),
            systemInstruction = systemPrompt
        )
    }

    private fun isFirebaseUnavailable(e: Throwable): Boolean {
        if (e is IllegalStateException) {
            val msg = e.message.orEmpty().lowercase()
            if ("firebaseapp" in msg || "not initialized" in msg || "default firebase" in msg) {
                return true
            }
        }
        val cause = e.cause
        return cause != null && cause !== e && isFirebaseUnavailable(cause)
    }

    private fun isTransientOrQuotaFailure(e: Exception): Boolean {
        if (isFirebaseUnavailable(e)) {
            return true
        }
        if (e is RequestTimeoutException || e is QuotaExceededException || e is UnknownHostException || e is IOException) {
            return true
        }
        val cause = e.cause
        if (cause is UnknownHostException || cause is IOException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        val msgLower = e.message.orEmpty().lowercase()
        if ("app check" in msgLower || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msgLower)) {
            return false
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msgLower) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { it in msgLower } ||
            "unable to resolve host" in msgLower ||
            "network" in msgLower
    }

    private suspend fun <T> runWithFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        ecoLiteMode: Boolean,
        block: suspend (GenerativeModel) -> T
    ): Pair<T, AnalysisEngine> {
        if (ecoLiteMode) {
            val liteResult = withTimeout(AiModelConfig.FALLBACK_TIMEOUT_MS) { block(fallback) }
            return liteResult to AnalysisEngine.GEMINI_3_5_FLASH_LITE_FAILOVER
        }
        try {
            val result = withTimeout(AiModelConfig.PRIMARY_TIMEOUT_MS) { block(primary) }
            return result to AnalysisEngine.GEMINI_4_HYDROGEN
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary ${AiModelConfig.PRIMARY_REASONING_MODEL} timed out; failing over to ${AiModelConfig.ECONOMY_LITE_MODEL}", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientOrQuotaFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary ${AiModelConfig.PRIMARY_REASONING_MODEL} hit transient/quota error; failing over to ${AiModelConfig.ECONOMY_LITE_MODEL}", e)
        }
        val fallbackResult = withTimeout(AiModelConfig.FALLBACK_TIMEOUT_MS) { block(fallback) }
        return fallbackResult to AnalysisEngine.GEMINI_3_5_FLASH_LITE_FAILOVER
    }

    suspend fun analyzeMenu(
        bitmap: Bitmap?,
        rawMenuText: String,
        titleHint: String,
        languageCodeHint: String?,
        activeRestrictions: Set<DietaryRestriction>,
        customAllergens: Set<String> = emptySet(),
        resilienceMode: ResilienceTestMode,
        ecoLiteMode: Boolean = false,
        byokApiKey: String? = null,
        sourceImageUri: String?,
        sampleDrawableName: String?,
        contentHash: String
    ): MenuAnalysisOutcome {
        // Explicit Resilience Test Mode (for testing 429 quota & offline cascade)
        if (resilienceMode == ResilienceTestMode.FORCE_OFFLINE) {
            val offlineMenu = OfflineDishCatalog.analyzeOfflineMenu(
                rawText = rawMenuText,
                titleHint = titleHint,
                languageCodeHint = languageCodeHint,
                fallbackReason = "Offline Resilience Mode active — decoded 100% on-device with 0 AI quota used. Local audio & Waiter Card ready.",
                sourceImageUri = sourceImageUri,
                sampleDrawableName = sampleDrawableName,
                contentHash = contentHash,
                customAllergens = customAllergens
            )
            return MenuAnalysisOutcome.Success(offlineMenu, consumedAiQuota = false)
        }

        if (resilienceMode == ResilienceTestMode.SIMULATE_429_QUOTA) {
            val offlineMenu = OfflineDishCatalog.analyzeOfflineMenu(
                rawText = rawMenuText,
                titleHint = titleHint,
                languageCodeHint = languageCodeHint,
                fallbackReason = "Peak dinner rush (simulated HTTP 429 Quota Exceeded)! Seamlessly switched to Instant Offline Cultural Mode & Local Audio. Tap any dish to retry deep AI.",
                sourceImageUri = sourceImageUri,
                sampleDrawableName = sampleDrawableName,
                contentHash = contentHash,
                customAllergens = customAllergens
            )
            return MenuAnalysisOutcome.Success(offlineMenu, consumedAiQuota = false)
        }

        // 45s Fingerprint Deduplication Cache (Playbook Section 1C)
        val bitmapFp = bitmap?.let { FingerprintDedupCache.computeBitmapFingerprint(it) }.orEmpty()
        val customKey = customAllergens.sorted().joinToString(",") { it.lowercase() }
        val dedupKey = "${contentHash}_${bitmapFp}_${activeRestrictions.joinToString(",") { it.id }}_$customKey"
        menuDedupCache.getIfFresh(dedupKey)?.let { freshCached ->
            return MenuAnalysisOutcome.Success(
                menu = freshCached.copy(
                    engineUsed = AnalysisEngine.LOCAL_SEMANTIC_CACHE,
                    fallbackReason = "Duplicate scan skipped (45s fingerprint cache) — 0 cloud tokens used!"
                ),
                consumedAiQuota = false
            )
        }

        val restrictionSummary = buildList {
            activeRestrictions.forEach { add(it.label) }
            customAllergens.forEach { add("Avoid $it") }
        }.joinToString(", ").ifBlank { "None specified" }

        val downscaledBitmap = bitmap?.let { downscaleForVision(it) }
        val promptString = buildString {
            appendLine("Analyze this foreign restaurant menu for a traveler.")
            if (titleHint.isNotBlank()) appendLine("Context / Restaurant hint: $titleHint")
            appendLine("Traveler's active dietary restrictions & allergens: $restrictionSummary.")
            appendLine("Critically flag any dish containing these allergens or hidden ingredients in allergenTags and hiddenIngredients so high-risk items are clearly highlighted.")
            if (customAllergens.isNotEmpty()) {
                appendLine("Custom allergen watchlist: ${customAllergens.joinToString(", ")}. Explicitly mention any of these in hiddenIngredients if present or likely.")
            }
            if (rawMenuText.isNotBlank()) {
                appendLine("Menu text:")
                appendLine(rawMenuText)
            } else {
                appendLine("Extract and decode up to 10 prominent dishes visible in the menu image.")
            }
        }

        // Optional User-Supplied BYOK Direct Pass-Through (0 developer API cost)
        if (!byokApiKey.isNullOrBlank()) {
            val byokResult = runByokMenuCall(
                apiKey = byokApiKey,
                bitmap = downscaledBitmap,
                promptText = promptString + "\nReturn ONLY raw valid JSON matching keys: restaurantTitle, detectedLanguage, languageCode, cuisineType, diningEtiquetteTip, rawOcrText, dishes[{localName,englishName,pronunciation,category,price,culturalExplanation,referenceVisualDescription,hiddenIngredients,allergenTags,spiceLevel,orderPhraseLocal,orderPhrasePhonetic}].",
                rawMenuText = rawMenuText,
                ecoLiteMode = ecoLiteMode,
                sourceImageUri = sourceImageUri,
                sampleDrawableName = sampleDrawableName,
                contentHash = contentHash
            )
            if (byokResult is MenuAnalysisOutcome.Success) {
                menuDedupCache.put(dedupKey, byokResult.menu)
                return byokResult
            } else if (byokResult is MenuAnalysisOutcome.Error) {
                return byokResult
            }
        }

        val promptContent: Content = content {
            if (downscaledBitmap != null) {
                image(downscaledBitmap)
            }
            text(promptString)
        }

        return try {
            val (jsonString, engineUsed) = runWithFailover(
                primary = primaryMenuModel,
                fallback = fallbackMenuModel,
                ecoLiteMode = ecoLiteMode
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return MenuAnalysisOutcome.Error("Gemini returned an empty menu response. Please try again.")
            }

            val isFailover = !ecoLiteMode && engineUsed == AnalysisEngine.GEMINI_3_5_FLASH_LITE_FAILOVER
            val bannerMsg = when {
                ecoLiteMode -> "Eco Lite Mode active — decoded with fast ${AiModelConfig.ECONOMY_LITE_MODEL} to stretch quota 3×."
                isFailover -> "Primary model busy — seamlessly decoded with fast Flash-Lite failover."
                else -> null
            }

            val parsedMenu = runCatching {
                parseMenuJson(
                    jsonString = jsonString,
                    engineUsed = engineUsed,
                    fallbackBanner = bannerMsg,
                    sourceImageUri = sourceImageUri,
                    sampleDrawableName = sampleDrawableName,
                    contentHash = contentHash,
                    rawMenuText = rawMenuText
                )
            }.getOrElse { parseErr ->
                Log.w(TAG, "Malformed JSON from cloud model; retrying offline fallback", parseErr)
                return MenuAnalysisOutcome.Error(
                    "Could not read the menu format cleanly. Try snapping closer in brighter light or paste the dish names."
                )
            }
            if (parsedMenu.dishes.isEmpty()) {
                return MenuAnalysisOutcome.Error(
                    "No menu items could be detected from that input. Try framing the dish list closer or use Type/Paste."
                )
            }
            menuDedupCache.put(dedupKey, parsedMenu)
            MenuAnalysisOutcome.Success(
                menu = parsedMenu,
                consumedAiQuota = true,
                usedFallbackCascade = isFailover
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Both primary and fallback Gemini models timed out; dropping to offline cultural fallback", e)
            val offlineMenu = OfflineDishCatalog.analyzeOfflineMenu(
                rawText = rawMenuText,
                titleHint = titleHint,
                languageCodeHint = languageCodeHint,
                fallbackReason = "Cloud AI timed out on slow dining-room data — showing Instant Offline Cultural Mode & Waiter Card. Tap any dish to retry deep AI.",
                sourceImageUri = sourceImageUri,
                sampleDrawableName = sampleDrawableName,
                contentHash = contentHash,
                customAllergens = customAllergens
            )
            MenuAnalysisOutcome.Success(offlineMenu, consumedAiQuota = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isTransientOrQuotaFailure(e)) {
                Log.w(TAG, "Upstream AI quota/network unavailable; activating Tier-4 Offline Cultural Fallback", e)
                val reason = when {
                    isFirebaseUnavailable(e) ->
                        "Showing Instant Offline Cultural Mode, Allergen Shield & Local Audio (0 cloud credits used). Add a BYOK Gemini key in Pass & Settings for live cloud vision."
                    e is QuotaExceededException || e.message.orEmpty().contains("429") || e.message.orEmpty().contains("quota", ignoreCase = true) ->
                        "Peak dinner rush (AI API quota reached)! Showing Instant Offline Translations, Allergen Flags & Local Audio. Tap any dish to retry deep AI."
                    else ->
                        "No cloud AI connection right now — switched to Instant Offline Cultural Mode & Local Audio."
                }
                val offlineMenu = OfflineDishCatalog.analyzeOfflineMenu(
                    rawText = rawMenuText,
                    titleHint = titleHint,
                    languageCodeHint = languageCodeHint,
                    fallbackReason = reason,
                    sourceImageUri = sourceImageUri,
                    sampleDrawableName = sampleDrawableName,
                    contentHash = contentHash,
                    customAllergens = customAllergens
                )
                MenuAnalysisOutcome.Success(offlineMenu, consumedAiQuota = false)
            } else {
                // Non-transient error (e.g., HTTP 403 App Check or 400): surface authentically!
                Log.e(TAG, "Non-transient Firebase AI error during menu analysis", e)
                MenuAnalysisOutcome.Error(e.localizedMessage ?: "Menu analysis failed.")
            }
        }
    }

    /**
     * Stage-2 Progressive Hydration: decode a single uncached/offline dish on-demand
     * to minimize AI quota consumption.
     */
    suspend fun hydrateSingleDish(
        dish: DishItem,
        languageName: String,
        languageCode: String,
        activeRestrictions: Set<DietaryRestriction>,
        customAllergens: Set<String> = emptySet(),
        resilienceMode: ResilienceTestMode,
        ecoLiteMode: Boolean = false,
        byokApiKey: String? = null
    ): SingleDishHydrationOutcome {
        if (resilienceMode != ResilienceTestMode.LIVE_AI) {
            return SingleDishHydrationOutcome.QuotaFallback(
                "Resilience Test Mode (${resilienceMode.label}) is active — switch back to Live Gemini AI in Dietary & Pass to hydrate from the cloud."
            )
        }

        val restrictionSummary = buildList {
            activeRestrictions.forEach { add(it.label) }
            customAllergens.forEach { add("Avoid $it") }
        }.joinToString(", ").ifBlank { "None" }
        val promptString =
            "Explain this single $languageName ($languageCode) restaurant dish in rich cultural detail: \"${dish.localName}\". " +
                "Price: ${dish.price}. Traveler dietary profile & custom allergens: $restrictionSummary. " +
                "Provide accurate local ordering phrase, canonical allergenTags, and hidden ingredient risks."

        if (!byokApiKey.isNullOrBlank()) {
            val models = if (ecoLiteMode) {
                listOf(AiModelConfig.ECONOMY_LITE_MODEL, AiModelConfig.BYOK_COMPAT_FALLBACK_MODEL)
            } else {
                listOf(
                    AiModelConfig.PRIMARY_REASONING_MODEL,
                    AiModelConfig.ECONOMY_LITE_MODEL,
                    AiModelConfig.BYOK_COMPAT_FALLBACK_MODEL
                )
            }
            for ((idx, model) in models.withIndex()) {
                try {
                    val jsonText = ByokGeminiClient.generateStructuredJson(
                        apiKey = byokApiKey,
                        modelName = model,
                        systemInstruction = systemPromptText,
                        promptText = promptString + " Return ONLY JSON matching single dish fields.",
                        maxOutputTokens = AiModelConfig.SINGLE_DISH_MAX_OUTPUT_TOKENS
                    )
                    val json = JSONObject(ByokGeminiClient.extractJsonObject(jsonText))
                    val hydrated = parseDishObject(json, dish.menuId, dish.id).copy(
                        price = json.optString("price").ifBlank { dish.price },
                        isFavorite = dish.isFavorite,
                        isDeepHydrated = true
                    )
                    return SingleDishHydrationOutcome.Success(
                        dish = hydrated,
                        engine = AnalysisEngine.BYOK_USER_KEY,
                        consumedAiQuota = false
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ByokHttpException) {
                    if (e.statusCode in listOf(400, 401, 403)) {
                        return SingleDishHydrationOutcome.Error("BYOK key rejected (${e.message}). Check Advanced BYOK settings.")
                    }
                    if (idx == models.lastIndex) {
                        return SingleDishHydrationOutcome.QuotaFallback("BYOK request unavailable right now — offline card remains ready.")
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "BYOK single dish call failed on $model", e)
                    if (idx == models.lastIndex) {
                        return SingleDishHydrationOutcome.QuotaFallback("BYOK request unavailable right now — offline card remains ready.")
                    }
                }
            }
        }

        val prompt = content { text(promptString) }

        return try {
            val (jsonString, engine) = runWithFailover(
                primary = primarySingleDishModel,
                fallback = fallbackSingleDishModel,
                ecoLiteMode = ecoLiteMode
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return SingleDishHydrationOutcome.Error("Empty response when hydrating dish.")
            }
            val json = JSONObject(ByokGeminiClient.extractJsonObject(jsonString))
            val hydrated = parseDishObject(json, dish.menuId, dish.id).copy(
                price = json.optString("price").ifBlank { dish.price },
                isFavorite = dish.isFavorite,
                isDeepHydrated = true
            )
            SingleDishHydrationOutcome.Success(
                dish = hydrated,
                engine = engine,
                consumedAiQuota = true,
                usedFallbackCascade = !ecoLiteMode && engine == AnalysisEngine.GEMINI_3_5_FLASH_LITE_FAILOVER
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Single dish hydration timed out", e)
            SingleDishHydrationOutcome.QuotaFallback("Deep AI timed out — keeping offline dish card active.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isTransientOrQuotaFailure(e)) {
                Log.w(TAG, "Single dish hydration hit quota/network/config limit", e)
                val msg = if (isFirebaseUnavailable(e)) {
                    "Cloud AI isn't configured on this build — Waiter Card and local audio stay ready offline. You can add a BYOK Gemini key in Pass & Settings."
                } else {
                    "AI quota is still busy — Waiter Card and local audio remain ready offline."
                }
                SingleDishHydrationOutcome.QuotaFallback(msg)
            } else {
                Log.e(TAG, "Single dish hydration failed with non-transient error", e)
                SingleDishHydrationOutcome.Error(e.localizedMessage ?: "Failed to decode dish.")
            }
        }
    }

    private suspend fun runByokMenuCall(
        apiKey: String,
        bitmap: Bitmap?,
        promptText: String,
        rawMenuText: String,
        ecoLiteMode: Boolean,
        sourceImageUri: String?,
        sampleDrawableName: String?,
        contentHash: String
    ): MenuAnalysisOutcome? {
        val modelOrder = if (ecoLiteMode) {
            listOf(AiModelConfig.ECONOMY_LITE_MODEL, AiModelConfig.BYOK_COMPAT_FALLBACK_MODEL)
        } else {
            listOf(
                AiModelConfig.PRIMARY_REASONING_MODEL,
                AiModelConfig.ECONOMY_LITE_MODEL,
                AiModelConfig.BYOK_COMPAT_FALLBACK_MODEL
            )
        }
        for ((index, model) in modelOrder.withIndex()) {
            try {
                val jsonText = ByokGeminiClient.generateStructuredJson(
                    apiKey = apiKey,
                    modelName = model,
                    systemInstruction = systemPromptText,
                    promptText = promptText,
                    bitmap = bitmap,
                    maxOutputTokens = AiModelConfig.MENU_MAX_OUTPUT_TOKENS
                )
                if (jsonText.isNotBlank()) {
                    val parsed = parseMenuJson(
                        jsonString = jsonText,
                        engineUsed = AnalysisEngine.BYOK_USER_KEY,
                        fallbackBanner = "Decoded directly using your own Gemini key ($model) — 0 app credits used.",
                        sourceImageUri = sourceImageUri,
                        sampleDrawableName = sampleDrawableName,
                        contentHash = contentHash,
                        rawMenuText = rawMenuText
                    )
                    if (parsed.dishes.isNotEmpty()) {
                        return MenuAnalysisOutcome.Success(menu = parsed, consumedAiQuota = false)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ByokHttpException) {
                if (e.statusCode in listOf(400, 401, 403)) {
                    return MenuAnalysisOutcome.Error(
                        "Your BYOK Gemini API key was rejected (${e.message}). Verify or clear your key in Dietary & Trip Pass."
                    )
                }
                if (index == modelOrder.lastIndex) return null
            } catch (e: Exception) {
                Log.w(TAG, "BYOK call failed on $model", e)
                if (index == modelOrder.lastIndex) return null
            }
        }
        return null
    }

    private fun parseMenuJson(
        jsonString: String,
        engineUsed: AnalysisEngine,
        fallbackBanner: String?,
        sourceImageUri: String?,
        sampleDrawableName: String?,
        contentHash: String,
        rawMenuText: String = ""
    ): ScannedMenu {
        val root = JSONObject(ByokGeminiClient.extractJsonObject(jsonString))
        val menuId = "menu_${UUID.randomUUID().toString().take(8)}"
        val dishesJson = root.optJSONArray("dishes")
        val dishes = mutableListOf<DishItem>()
        if (dishesJson != null) {
            for (i in 0 until dishesJson.length()) {
                val obj = dishesJson.optJSONObject(i) ?: continue
                dishes.add(parseDishObject(obj, menuId, "${menuId}_dish_$i"))
            }
        }
        val extractedOcrText = root.optString("rawOcrText").trim()
        val effectiveOcr = rawMenuText.trim().ifBlank { extractedOcrText }
        return ScannedMenu(
            id = menuId,
            restaurantTitle = root.optString("restaurantTitle").ifBlank { "Foreign Restaurant Menu" },
            detectedLanguage = root.optString("detectedLanguage").ifBlank { "Local Language" },
            languageCode = root.optString("languageCode").ifBlank { "en-US" },
            cuisineType = root.optString("cuisineType").ifBlank { "Local Cuisine" },
            diningEtiquetteTip = root.optString("diningEtiquetteTip").ifBlank {
                "Tap any dish to play local audio or display the full-screen Waiter Card."
            },
            engineUsed = engineUsed,
            fallbackReason = fallbackBanner,
            dishes = dishes,
            sourceImageUri = sourceImageUri,
            sampleDrawableName = sampleDrawableName,
            contentHash = contentHash,
            rawOcrText = effectiveOcr
        ).withResolvedMetadata(effectiveOcr)
    }

    private fun parseDishObject(obj: JSONObject, menuId: String, dishId: String): DishItem {
        val hiddenArray = obj.optJSONArray("hiddenIngredients")
        val hiddenList = buildList {
            if (hiddenArray != null) {
                for (i in 0 until hiddenArray.length()) {
                    val item = hiddenArray.optString(i).trim()
                    if (item.isNotBlank()) add(item)
                }
            }
        }
        val allergenArray = obj.optJSONArray("allergenTags")
        val allergenList = buildList {
            if (allergenArray != null) {
                for (i in 0 until allergenArray.length()) {
                    val item = allergenArray.optString(i).trim().uppercase()
                    if (item.isNotBlank()) add(item)
                }
            }
        }
        return DishItem(
            id = dishId,
            menuId = menuId,
            localName = obj.optString("localName").ifBlank { "Menu Item" },
            englishName = obj.optString("englishName").ifBlank { "Local Specialty" },
            pronunciation = obj.optString("pronunciation"),
            category = obj.optString("category").ifBlank { "Mains" },
            price = obj.optString("price"),
            culturalExplanation = obj.optString("culturalExplanation"),
            referenceVisualDescription = obj.optString("referenceVisualDescription"),
            hiddenIngredients = hiddenList,
            allergenTags = allergenList,
            spiceLevel = obj.optInt("spiceLevel", 0).coerceIn(0, 3),
            orderPhraseLocal = obj.optString("orderPhraseLocal"),
            orderPhrasePhonetic = obj.optString("orderPhrasePhonetic"),
            isDeepHydrated = true
        )
    }

    private fun downscaleForVision(bitmap: Bitmap): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= AiModelConfig.MAX_VISION_DIMENSION_PX) return bitmap
        val scale = AiModelConfig.MAX_VISION_DIMENSION_PX.toFloat() / maxSide.toFloat()
        val newWidth = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val newHeight = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
}
