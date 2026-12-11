package com.example.ai

import android.util.Log
import com.example.model.AnalysisEngine
import com.example.model.DietaryRestriction
import com.example.model.DishItem
import com.example.model.MealRecommendation
import com.example.model.ResilienceTestMode
import com.example.model.SafetyStatus
import com.example.model.ScannedMenu
import com.example.model.SommelierIntent
import com.example.model.localizedCustomAllergensPhrase
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MealSommelierEngine"

data class SommelierResult(
    val recommendation: MealRecommendation,
    val consumedAiQuota: Boolean
)

/**
 * High-Value Scoped AI Assistant ("Pick My Meal" Tableside Sommelier):
 * Operates strictly on the already-parsed ScannedMenu JSON (0 vision/image tokens).
 * Cascades cleanly: Tier 1 (Primary/BYOK) -> Tier 2 (Economy Flash-Lite) -> Tier 3 (Instant Local Reflex Engine).
 */
class MealSommelierEngine {

    private val cache = FingerprintDedupCache<MealRecommendation>()

    private val sommelierSchema = Schema.obj(
        properties = mapOf(
            "selectedDishIds" to Schema.array(
                items = Schema.string(),
                description = "2 or 3 dish IDs from the provided menu that best satisfy the traveler's intent and dietary profile"
            ),
            "pairingRationale" to Schema.string(
                description = "2 concise sentences explaining why these dishes balance textures, flavors, and local dining custom"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sommelierSchema
        maxOutputTokens = AiModelConfig.SOMMELIER_MAX_OUTPUT_TOKENS
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val systemPromptText =
        "You are Menu Lens's tableside meal curator. Pick strictly from the given dish IDs. " +
            "Never choose dishes flagged AVOID for the traveler's dietary restrictions."

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.PRIMARY_REASONING_MODEL,
            generationConfig = buildConfig(AiModelConfig.PRIMARY_THINKING_LEVEL),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    private val liteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.ECONOMY_LITE_MODEL,
            generationConfig = buildConfig(AiModelConfig.ECONOMY_THINKING_LEVEL),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    suspend fun recommendMeal(
        menu: ScannedMenu,
        intent: SommelierIntent,
        cravingNote: String,
        activeRestrictions: Set<DietaryRestriction>,
        customAllergens: Set<String> = emptySet(),
        strictHiddenAlerts: Boolean = true,
        isOnline: Boolean = true,
        resilienceMode: ResilienceTestMode,
        ecoLiteMode: Boolean,
        isUserQuotaExhausted: Boolean,
        byokApiKey: String?
    ): SommelierResult {
        if (menu.dishes.isEmpty()) {
            return SommelierResult(
                recommendation = buildLocalReflexRecommendation(
                    menu = menu,
                    intent = intent,
                    activeRestrictions = activeRestrictions,
                    customAllergens = customAllergens,
                    strictHiddenAlerts = strictHiddenAlerts,
                    note = "Instant Local Reflex Engine — scan dishes first to curate a meal."
                ),
                consumedAiQuota = false
            )
        }

        val customKey = customAllergens.sorted().joinToString(",") { it.lowercase() }
        val dedupKey = "${menu.id}:${intent.name}:${cravingNote.trim().lowercase()}:${activeRestrictions.joinToString { it.id }}:$customKey:$strictHiddenAlerts"
        cache.getIfFresh(dedupKey)?.let { cached ->
            return SommelierResult(
                recommendation = cached.copy(
                    engineUsed = AnalysisEngine.LOCAL_SEMANTIC_CACHE,
                    note = "45s dedup cache hit — 0 tokens consumed."
                ),
                consumedAiQuota = false
            )
        }

        // Tier 3: Zero-Cost Local Reflex Engine when offline, simulated 429, or user quota is 0
        if (!isOnline || resilienceMode != ResilienceTestMode.LIVE_AI || isUserQuotaExhausted) {
            val reason = when {
                !isOnline ->
                    "No internet connection — curated instantly on-device with your dietary profile (0 cloud credits)."
                resilienceMode == ResilienceTestMode.SIMULATE_429_QUOTA ->
                    "Simulated 429 limit — curated instantly by On-Device Local Reflex Engine (0 cloud credits)."
                resilienceMode == ResilienceTestMode.FORCE_OFFLINE ->
                    "Offline Mode active — curated locally with your dietary shield (0 cloud credits)."
                else ->
                    "Cloud credits paused — Instant Local Reflex Engine picked safe dishes for free."
            }
            val localRec = buildLocalReflexRecommendation(
                menu = menu,
                intent = intent,
                activeRestrictions = activeRestrictions,
                customAllergens = customAllergens,
                strictHiddenAlerts = strictHiddenAlerts,
                note = reason
            )
            cache.put(dedupKey, localRec)
            return SommelierResult(localRec, consumedAiQuota = false)
        }

        val compactMenuLines = menu.dishes.joinToString("\n") { dish ->
            val safety = dish.evaluateSafety(activeRestrictions, customAllergens, strictHiddenAlerts).status.name
            "- id=${dish.id} | ${dish.localName} (${dish.englishName}) | cat=${dish.category} | spice=${dish.spiceLevel} | safety=$safety"
        }

        val promptText = buildString {
            appendLine("Curate a ${intent.label} (${intent.subtitle}) from ${menu.restaurantTitle} (${menu.cuisineType}).")
            appendLine("Target dish count: ${intent.targetCount}.")
            if (cravingNote.isNotBlank()) appendLine("Traveler craving/note: ${cravingNote.trim()}")
            if (customAllergens.isNotEmpty()) appendLine("Traveler custom allergens to strictly avoid: ${customAllergens.joinToString(", ")}")
            appendLine("Available dishes (NEVER pick safety=AVOID):")
            appendLine(compactMenuLines)
        }

        // Optional BYOK direct pass-through (0 dev cost — never burns app credits on failure)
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
            for (modelName in models) {
                try {
                    val jsonText = ByokGeminiClient.generateStructuredJson(
                        apiKey = byokApiKey,
                        modelName = modelName,
                        systemInstruction = systemPromptText,
                        promptText = promptText + "\nReturn ONLY JSON: {\"selectedDishIds\":[...],\"pairingRationale\":\"...\"}",
                        maxOutputTokens = AiModelConfig.SOMMELIER_MAX_OUTPUT_TOKENS
                    )
                    val parsed = parseCloudResponse(
                        jsonText, menu, intent, activeRestrictions, customAllergens,
                        AnalysisEngine.BYOK_USER_KEY,
                        "Curated via your BYOK key ($modelName)."
                    )
                    if (parsed != null) {
                        cache.put(dedupKey, parsed)
                        return SommelierResult(parsed, consumedAiQuota = false)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ByokHttpException) {
                    if (e.statusCode in listOf(400, 401, 403)) {
                        val localRec = buildLocalReflexRecommendation(
                            menu = menu,
                            intent = intent,
                            activeRestrictions = activeRestrictions,
                            customAllergens = customAllergens,
                            strictHiddenAlerts = strictHiddenAlerts,
                            note = "BYOK key rejected (HTTP ${e.statusCode}) — curated locally by On-Device Reflex Engine."
                        )
                        return SommelierResult(localRec, consumedAiQuota = false)
                    }
                    Log.w(TAG, "BYOK sommelier failed on $modelName", e)
                } catch (e: Exception) {
                    Log.w(TAG, "BYOK sommelier failed on $modelName", e)
                }
            }
            val localRec = buildLocalReflexRecommendation(
                menu = menu,
                intent = intent,
                activeRestrictions = activeRestrictions,
                customAllergens = customAllergens,
                strictHiddenAlerts = strictHiddenAlerts,
                note = "BYOK endpoint busy — curated locally by On-Device Reflex Engine (0 app credits used)."
            )
            cache.put(dedupKey, localRec)
            return SommelierResult(localRec, consumedAiQuota = false)
        }

        // Tier 1 (Primary) -> Tier 2 (Eco Lite) -> Tier 3 (Local Reflex)
        return try {
            val (jsonText, engine) = if (ecoLiteMode) {
                val res = withTimeout(AiModelConfig.FALLBACK_TIMEOUT_MS) {
                    val buf = StringBuilder()
                    liteModel.generateContentStream(promptText).collect { buf.append(it.text.orEmpty()) }
                    buf.toString()
                }
                res to AnalysisEngine.GEMINI_3_5_FLASH_LITE_FAILOVER
            } else {
                try {
                    val res = withTimeout(AiModelConfig.PRIMARY_TIMEOUT_MS) {
                        val buf = StringBuilder()
                        primaryModel.generateContentStream(promptText).collect { buf.append(it.text.orEmpty()) }
                        buf.toString()
                    }
                    res to AnalysisEngine.GEMINI_4_HYDROGEN
                } catch (e: TimeoutCancellationException) {
                    val res = withTimeout(AiModelConfig.FALLBACK_TIMEOUT_MS) {
                        val buf = StringBuilder()
                        liteModel.generateContentStream(promptText).collect { buf.append(it.text.orEmpty()) }
                        buf.toString()
                    }
                    res to AnalysisEngine.GEMINI_3_5_FLASH_LITE_FAILOVER
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    val res = withTimeout(AiModelConfig.FALLBACK_TIMEOUT_MS) {
                        val buf = StringBuilder()
                        liteModel.generateContentStream(promptText).collect { buf.append(it.text.orEmpty()) }
                        buf.toString()
                    }
                    res to AnalysisEngine.GEMINI_3_5_FLASH_LITE_FAILOVER
                }
            }

            val parsed = parseCloudResponse(jsonText, menu, intent, activeRestrictions, customAllergens, engine, null)
            if (parsed != null) {
                cache.put(dedupKey, parsed)
                SommelierResult(parsed, consumedAiQuota = true)
            } else {
                val localRec = buildLocalReflexRecommendation(
                    menu, intent, activeRestrictions, customAllergens, strictHiddenAlerts,
                    "Instant Local Reflex Engine matched dishes cleanly."
                )
                SommelierResult(localRec, consumedAiQuota = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sommelier cloud tiers unavailable; using Local Reflex Engine", e)
            val localRec = buildLocalReflexRecommendation(
                menu = menu,
                intent = intent,
                activeRestrictions = activeRestrictions,
                customAllergens = customAllergens,
                strictHiddenAlerts = strictHiddenAlerts,
                note = "Curated privately on-device for your dietary profile (0 credits used)."
            )
            cache.put(dedupKey, localRec)
            SommelierResult(localRec, consumedAiQuota = false)
        }
    }

    private fun parseCloudResponse(
        jsonString: String,
        menu: ScannedMenu,
        intent: SommelierIntent,
        activeRestrictions: Set<DietaryRestriction>,
        customAllergens: Set<String>,
        engine: AnalysisEngine,
        note: String?
    ): MealRecommendation? {
        if (jsonString.isBlank()) return null
        return runCatching {
            val root = JSONObject(ByokGeminiClient.extractJsonObject(jsonString))
            val idsArray = root.optJSONArray("selectedDishIds") ?: return@runCatching null
            val chosen = buildList {
                for (i in 0 until idsArray.length()) {
                    val id = idsArray.optString(i)
                    menu.dishes.find { it.id == id }?.let { add(it) }
                }
            }.distinctBy { it.id }.take(intent.targetCount)
            if (chosen.isEmpty()) return@runCatching null

            val rationale = root.optString("pairingRationale").ifBlank {
                "Balanced selection tailored for ${intent.label.lowercase()} and your dietary profile."
            }
            MealRecommendation(
                intent = intent,
                recommendedDishes = chosen,
                pairingRationale = rationale,
                combinedWaiterPhrase = buildCombinedWaiterOrder(chosen, menu.languageCode, activeRestrictions, customAllergens),
                engineUsed = engine,
                note = note
            )
        }.getOrNull()
    }

    /**
     * Playbook Tier 3: Deterministic Local Reflex Engine (0 cloud tokens).
     * Scores safe dishes, balances categories, and synthesizes a combined local ordering phrase.
     */
    fun buildLocalReflexRecommendation(
        menu: ScannedMenu,
        intent: SommelierIntent,
        activeRestrictions: Set<DietaryRestriction>,
        customAllergens: Set<String> = emptySet(),
        strictHiddenAlerts: Boolean = true,
        note: String? = null
    ): MealRecommendation {
        val safeDishes = menu.dishes.filter {
            it.evaluateSafety(activeRestrictions, customAllergens, strictHiddenAlerts).status == SafetyStatus.SAFE
        }
        val cautionDishes = menu.dishes.filter {
            it.evaluateSafety(activeRestrictions, customAllergens, strictHiddenAlerts).status == SafetyStatus.CAUTION
        }
        val pool = when {
            safeDishes.isNotEmpty() -> safeDishes
            cautionDishes.isNotEmpty() -> cautionDishes
            else -> menu.dishes
        }

        val scored = pool.sortedByDescending { dish ->
            var score = 0
            if (dish.evaluateSafety(activeRestrictions, customAllergens, strictHiddenAlerts).status == SafetyStatus.SAFE) score += 20
            if (dish.isDeepHydrated) score += 5
            when (intent) {
                SommelierIntent.SAFE_COMFORT -> score += (3 - dish.spiceLevel) * 6
                SommelierIntent.ADVENTUROUS -> score += dish.spiceLevel * 4 + if (dish.culturalExplanation.length > 80) 4 else 0
                SommelierIntent.SOLO_MEAL -> if (dish.category == "Mains") score += 10 else if (dish.category in listOf("Sides", "Drinks")) score += 6
                SommelierIntent.SHARE_FOR_TWO -> if (dish.category in listOf("Starters", "Mains")) score += 8
            }
            score
        }

        val picked = mutableListOf<DishItem>()
        // Encourage course variety first
        val distinctCats = scored.groupBy { it.category }
        for (cat in listOf("Mains", "Starters", "Sides", "Drinks", "Desserts")) {
            if (picked.size >= intent.targetCount) break
            distinctCats[cat]?.firstOrNull()?.let { candidate ->
                if (candidate !in picked) picked.add(candidate)
            }
        }
        for (dish in scored) {
            if (picked.size >= intent.targetCount) break
            if (dish !in picked) picked.add(dish)
        }

        val hasAnyRule = activeRestrictions.isNotEmpty() || customAllergens.isNotEmpty()
        val rationale = when {
            picked.isEmpty() -> "No dishes available on this menu yet."
            safeDishes.isEmpty() && hasAnyRule ->
                "Picked lowest-risk options (${picked.joinToString(" + ") { it.englishName }}). Confirm hidden sauces with your server using the phrase below."
            picked.size == 1 ->
                "Picked ${picked.first().englishName} as the safest dish matching your dietary profile."
            else ->
                "Balanced ${picked.joinToString(" + ") { it.englishName }} across textures and courses while matching your dietary profile."
        }

        return MealRecommendation(
            intent = intent,
            recommendedDishes = picked,
            pairingRationale = rationale,
            combinedWaiterPhrase = buildCombinedWaiterOrder(picked, menu.languageCode, activeRestrictions, customAllergens),
            engineUsed = AnalysisEngine.OFFLINE_CULTURAL_FALLBACK,
            note = note
        )
    }

    private fun buildCombinedWaiterOrder(
        dishes: List<DishItem>,
        languageCode: String,
        activeRestrictions: Set<DietaryRestriction>,
        customAllergens: Set<String> = emptySet()
    ): String {
        if (dishes.isEmpty()) return ""
        val namesJoined = dishes.joinToString(", ") { it.localName }
        val baseLang = languageCode.substringBefore("-").lowercase()
        val orderLine = if (dishes.size == 1) {
            val single = dishes.first().localName
            when (baseLang) {
                "ja" -> "すみません、「$single」をひとつお願いします。"
                "vi" -> "Xin chào, cho tôi gọi 1 phần $single nhé."
                "es" -> "Hola, me gustaría pedir $single, por favor."
                "fr" -> "Bonjour, je voudrais commander $single, s'il vous plaît."
                "it" -> "Buongiorno, vorrei ordinare $single, per favore."
                "th" -> "ขอสั่ง $single 1 ที่ครับ/ค่ะ"
                "ko" -> "저기요, $single 하나 주세요."
                else -> "Please may I order 1 $single?"
            }
        } else {
            when (baseLang) {
                "ja" -> "すみません、${dishes.joinToString(" と ") { "「${it.localName}」" }} をひとつずつお願いします。"
                "vi" -> "Xin chào, cho tôi gọi mỗi món 1 phần: $namesJoined nhé."
                "es" -> "Hola, nos gustaría pedir uno de cada: $namesJoined, por favor."
                "fr" -> "Bonjour, nous voudrions commander un de chaque : $namesJoined, s'il vous plaît."
                "it" -> "Buongiorno, vorremmo ordinare uno ciascuno di: $namesJoined, per favore."
                "th" -> "ขอสั่ง $namesJoined อย่างละ 1 ที่ครับ/ค่ะ"
                "ko" -> "저기요, $namesJoined 하나씩 주세요."
                else -> "Please may we order 1 each of: $namesJoined?"
            }
        }
        val notes = buildList {
            activeRestrictions.forEach { add(it.localizedAllergyPhrase(languageCode)) }
            localizedCustomAllergensPhrase(languageCode, customAllergens)?.let { add(it) }
        }.joinToString(" ")
        return if (notes.isNotBlank()) "$orderLine\n\n$notes" else orderLine
    }
}
