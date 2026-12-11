package com.example.data.local

import com.example.model.AnalysisEngine
import com.example.model.DishItem
import com.example.model.ScannedMenu
import java.util.UUID

/**
 * On-device offline menu text parser & multilingual allergen keyword detector.
 * Contains zero hardcoded restaurants, sample menus, or pre-populated dish databases:
 * it exclusively parses dish text supplied by the user, flags allergen/spice keywords locally,
 * and lets [MenuHistoryRepository] enrich dishes from the user's own cached translations.
 */
object OfflineDishCatalog {

    /**
     * Parses user-provided menu text locally with zero network calls.
     * Returns null when [rawText] contains no parseable dish lines (never fabricates placeholder dishes).
     */
    fun analyzeOfflineMenu(
        rawText: String,
        titleHint: String,
        languageCodeHint: String?,
        fallbackReason: String,
        sourceImageUri: String? = null,
        contentHash: String = "",
        customAllergens: Set<String> = emptySet()
    ): ScannedMenu? {
        val menuId = "menu_${UUID.randomUUID().toString().take(8)}"
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.length >= 2 && !it.startsWith("(") }

        val detectedLangCode = languageCodeHint ?: detectLanguageCode(rawText)
        val detectedLangName = languageNameFor(detectedLangCode)

        val parsedDishes = mutableListOf<DishItem>()

        for (line in lines) {
            if (isSectionHeader(line)) continue

            val extractedPrice = extractPrice(line)
            val cleanedName = stripPrice(line)
            if (cleanedName.length < 2) continue

            val inferredAllergens = inferAllergensFromKeywords(cleanedName)
            val customMatches = customAllergens
                .map { it.trim() }
                .filter { it.length >= 2 && cleanedName.contains(it, ignoreCase = true) }
            val hiddenNotes = buildList {
                if (inferredAllergens.isNotEmpty()) {
                    add("Keyword match flagged: ${inferredAllergens.joinToString(", ")}")
                }
                if (customMatches.isNotEmpty()) {
                    add("Custom allergen watchlist match: ${customMatches.joinToString(", ")}")
                }
                if (isEmpty()) {
                    add("Verify hidden sauces or broths with your server using the Waiter Card.")
                }
            }
            parsedDishes.add(
                DishItem(
                    id = "${menuId}_line_${parsedDishes.size}",
                    menuId = menuId,
                    localName = cleanedName,
                    englishName = "Local Menu Item (Offline Mode)",
                    pronunciation = cleanedName,
                    category = "Mains",
                    price = extractedPrice,
                    culturalExplanation = "Decoded locally without cloud AI quota. Tap 'Retry AI' below once signal or quota returns for full cultural notes and cooking history.",
                    referenceVisualDescription = "Visual plating description will hydrate when Cloud AI is available.",
                    hiddenIngredients = hiddenNotes,
                    allergenTags = inferredAllergens,
                    spiceLevel = if (containsSpicyKeyword(cleanedName)) 2 else 0,
                    orderPhraseLocal = cleanedName,
                    orderPhrasePhonetic = cleanedName,
                    isDeepHydrated = false
                )
            )
        }

        if (parsedDishes.isEmpty()) {
            return null
        }

        return ScannedMenu(
            id = menuId,
            restaurantTitle = titleHint.ifBlank { "$detectedLangName Offline Menu" },
            detectedLanguage = detectedLangName,
            languageCode = detectedLangCode,
            cuisineType = "$detectedLangName Local Dining",
            diningEtiquetteTip = etiquetteTipFor(detectedLangCode),
            engineUsed = AnalysisEngine.OFFLINE_CULTURAL_FALLBACK,
            fallbackReason = fallbackReason,
            dishes = parsedDishes,
            sourceImageUri = sourceImageUri,
            contentHash = contentHash
        ).withResolvedMetadata(rawText)
    }

    private fun isSectionHeader(line: String): Boolean {
        val lower = line.lowercase()
        return lower.startsWith("お食事") ||
            lower.startsWith("おつまみ") ||
            lower.startsWith("甘味") ||
            lower in setOf("starters", "mains", "desserts", "drinks", "menu", "entrées", "plats")
    }

    private val PRICE_PATTERN = Regex(
        "([¥$€£฿₩]\\s?[0-9.,]+(?:\\s?(?:MXN|VND|USD|EUR|JPY))?|[0-9.,]+\\s?(?:円|đ|€|฿|MXN|VND|USD))"
    )

    private fun extractPrice(line: String): String {
        return PRICE_PATTERN.find(line)?.value?.trim().orEmpty()
    }

    private fun stripPrice(line: String): String {
        return line
            .replace(PRICE_PATTERN, "")
            .replace(Regex("\\s*[-–—]+\\s*$"), "")
            .trim()
    }

    private fun detectLanguageCode(text: String): String {
        if (text.isBlank()) return "en-US"
        return when {
            text.any { it in '\u3040'..'\u30FF' || it in '\u4E00'..'\u9FFF' } -> "ja-JP"
            text.any { it in '\uAC00'..'\uD7AF' } -> "ko-KR"
            text.any { it in '\u0E00'..'\u0E7F' } -> "th-TH"
            Regex("[ăâđêôơưĂÂĐÊÔƠƯ]").containsMatchIn(text) -> "vi-VN"
            Regex("\\b(pollo|tacos|quesillo|salsa|chile|mxn)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "es-MX"
            Regex("\\b(boeuf|poulet|crème|salade|sauce|entrée)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "fr-FR"
            Regex("\\b(spaghetti|pasta|risotto|gnocchi|pizza)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "it-IT"
            else -> "en-US"
        }
    }

    private fun languageNameFor(code: String): String = when (code.substringBefore("-").lowercase()) {
        "ja" -> "Japanese"
        "vi" -> "Vietnamese"
        "es" -> "Spanish"
        "fr" -> "French"
        "it" -> "Italian"
        "th" -> "Thai"
        "ko" -> "Korean"
        else -> "Local"
    }

    private fun etiquetteTipFor(code: String): String = when (code.substringBefore("-").lowercase()) {
        "ja" -> "Say 'Sumimasen' to catch your server's attention. Tipping is not customary in Japan; pay at the front register."
        "vi" -> "Fresh herbs and lime on the table are meant to be torn and added directly into your bowl. Small bills make street-food payment smooth."
        "es" -> "Say 'Buen provecho' when greeting diners at nearby tables. Ask '¿Pica mucho?' to check salsa heat before pouring."
        "fr" -> "Always greet with 'Bonjour' or 'Bonsoir' first. Service is included ('service compris'), and bread goes directly on the table."
        "it" -> "Ordering 'coperto' is a standard table cover charge. Avoid asking for Parmesan on seafood pasta."
        "th" -> "Use the fork to push food onto your spoon—the spoon goes into your mouth, not the fork. Dishes are shared family-style."
        "ko" -> "Side dishes (banchan) are complimentary and refillable. Look for a small call bell button on the edge of the table."
        else -> "Show the full-screen Waiter Card if the dining room is lively or loud."
    }

    private fun matchesAnyWord(lower: String, latinWords: List<String>, nonLatinSubstrings: List<String> = emptyList()): Boolean {
        if (nonLatinSubstrings.any { it in lower }) return true
        return latinWords.any { word ->
            Regex("(?<![\\p{L}])${Regex.escape(word)}(?![\\p{L}])").containsMatchIn(lower)
        }
    }

    private fun inferAllergensFromKeywords(text: String): List<String> {
        val lower = text.lowercase()
        val tags = mutableSetOf<String>()
        if (matchesAnyWord(
                lower,
                latinWords = listOf("pork", "cerdo", "porc", "thịt heo", "heo", "bacon", "lardon", "lardons", "guanciale", "chashu"),
                nonLatinSubstrings = listOf("豚", "หมู")
            )
        ) tags.add("PORK")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("tôm", "shrimp", "prawn", "camarón", "crevette", "crayfish", "octopus", "crab", "mussel", "lobster"),
                nonLatinSubstrings = listOf("海老", "えび", "たこ")
            )
        ) tags.add("SHELLFISH")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("cá", "fish", "pescado", "poisson", "salmon", "tuna", "dashi", "anchovy"),
                nonLatinSubstrings = listOf("魚")
            )
        ) tags.add("FISH")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("peanut", "peanuts", "đậu phộng", "cacahuate", "mole", "almond", "almonds", "cashew", "walnut", "hazelnut"),
                nonLatinSubstrings = listOf("ถั่ว")
            )
        ) tags.add("PEANUTS")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("queso", "quesillo", "crème", "cream", "cheese", "milk", "butter", "ice cream", "gelato", "crema", "parfait"),
                nonLatinSubstrings = listOf("アイス", "パフェ")
            )
        ) tags.add("DAIRY")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("trứng", "egg", "eggs", "huevo", "oeuf", "œuf"),
                nonLatinSubstrings = listOf("卵", "玉子", "ไข่")
            )
        ) tags.add("EGGS")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("pasta", "spaghetti", "bread", "ramen", "udon", "wheat", "flour", "noodle", "noodles", "tempura"),
                nonLatinSubstrings = listOf("ラーメン", "うどん", "天ぷら")
            )
        ) tags.add("GLUTEN")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("tofu", "soy", "soya", "edamame", "kinako"),
                nonLatinSubstrings = listOf("豆腐", "豆", "きな粉")
            )
        ) tags.add("SOY")
        if (matchesAnyWord(
                lower,
                latinWords = listOf("wine", "vin", "bourguignon", "sake", "mirin", "beer", "rum", "brandy"),
                nonLatinSubstrings = listOf("酒")
            )
        ) tags.add("ALCOHOL")
        return tags.toList()
    }

    private fun containsSpicyKeyword(text: String): Boolean {
        val lower = text.lowercase()
        return matchesAnyWord(
            lower,
            latinWords = listOf("chile", "spicy", "chili", "sichuan", "habanero", "jalapeño", "cay"),
            nonLatinSubstrings = listOf("辣", "辛", "김치", "กะเพรา")
        )
    }
}
