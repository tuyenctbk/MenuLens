package com.example.model

enum class DietaryCategory(val title: String) {
    ALLERGENS("Allergens & Intolerances"),
    LIFESTYLE("Dietary Lifestyles & Religious")
}

enum class DietaryRestriction(
    val id: String,
    val label: String,
    val shortLabel: String,
    val riskConflictLabel: String,
    val cautionIngredientLabel: String,
    val category: DietaryCategory,
    val watchedTriggersSummary: String,
    val matchingAllergenTags: Set<String>,
    val waiterNotesByLang: Map<String, String>
) {
    GLUTEN_FREE(
        id = "GLUTEN_FREE",
        label = "Gluten-Free",
        shortLabel = "Gluten-Free",
        riskConflictLabel = "Gluten",
        cautionIngredientLabel = "gluten or soy sauce",
        category = DietaryCategory.ALLERGENS,
        watchedTriggersSummary = "Wheat, barley, soy sauce, noodles, tempura batter",
        matchingAllergenTags = setOf("GLUTEN", "WHEAT"),
        waiterNotesByLang = mapOf(
            "ja" to "小麦・グルテンアレルギーがあります（醤油にも注意）。",
            "vi" to "Tôi không ăn được lúa mì và gluten.",
            "es" to "Soy celíaco, no puedo comer gluten ni trigo.",
            "fr" to "Je suis intolérant au gluten (sans blé).",
            "it" to "Sono celiaco, senza glutine per favore.",
            "th" to "ฉันแพ้กลูเตนและข้าวสาลีครับ/ค่ะ",
            "ko" to "밀가루와 글루텐 알레르기가 있습니다."
        )
    ),
    PEANUT_NUT(
        id = "PEANUT_NUT",
        label = "Nut-Free",
        shortLabel = "Nut-Free",
        riskConflictLabel = "Nuts",
        cautionIngredientLabel = "peanuts or tree nuts",
        category = DietaryCategory.ALLERGENS,
        watchedTriggersSummary = "Peanuts, tree nuts, satay sauce, mole, nut oils",
        matchingAllergenTags = setOf("PEANUTS", "TREE_NUTS", "NUTS"),
        waiterNotesByLang = mapOf(
            "ja" to "ナッツとピーナッツのアレルギーがあります。",
            "vi" to "Tôi bị dị ứng đậu phộng và các loại hạt.",
            "es" to "Soy alérgico a los cacahuates y frutos secos.",
            "fr" to "Je suis allergique aux arachides et aux noix.",
            "it" to "Sono allergico alle arachidi e alla frutta secca.",
            "th" to "ฉันแพ้ถั่วลิสงและถั่วเปลือกแข็งครับ/ค่ะ",
            "ko" to "땅콩과 견과류 알레르기가 있습니다."
        )
    ),
    SHELLFISH_FISH(
        id = "SHELLFISH_FISH",
        label = "Shellfish & Fish-Free",
        shortLabel = "No Seafood",
        riskConflictLabel = "Seafood",
        cautionIngredientLabel = "fish stock or seafood sauce",
        category = DietaryCategory.ALLERGENS,
        watchedTriggersSummary = "Shrimp, crab, fish, bonito dashi, fish & oyster sauce",
        matchingAllergenTags = setOf("SHELLFISH", "FISH", "SEAFOOD"),
        waiterNotesByLang = mapOf(
            "ja" to "魚介類・甲殻類のアレルギーがあります（だしも含む）。",
            "vi" to "Tôi bị dị ứng hải sản, cá và nước mắm.",
            "es" to "Soy alérgico a los mariscos y al pescado.",
            "fr" to "Je suis allergique aux fruits de mer et au poisson.",
            "it" to "Sono allergico ai crostacei e al pesce.",
            "th" to "ฉันแพ้อาหารทะเล ปลา และน้ำปลาครับ/ค่ะ",
            "ko" to "해산물과 생선 알레르기가 있습니다."
        )
    ),
    DAIRY_FREE(
        id = "DAIRY_FREE",
        label = "Dairy-Free",
        shortLabel = "Dairy-Free",
        riskConflictLabel = "Dairy",
        cautionIngredientLabel = "dairy or butter",
        category = DietaryCategory.ALLERGENS,
        watchedTriggersSummary = "Milk, cheese, butter, cream, condensed milk, gelato",
        matchingAllergenTags = setOf("DAIRY", "MILK"),
        waiterNotesByLang = mapOf(
            "ja" to "乳製品（牛乳・チーズ・バター）が食べられません。",
            "vi" to "Tôi không dùng được sữa và các sản phẩm từ sữa.",
            "es" to "No puedo consumir lácteos, leche ni queso.",
            "fr" to "Je ne consomme pas de produits laitiers.",
            "it" to "Sono intollerante al lattosio e ai latticini.",
            "th" to "ฉันไม่ทานนม เนย และชีสครับ/ค่ะ",
            "ko" to "우유와 유제품을 먹지 못합니다."
        )
    ),
    SOY_FREE(
        id = "SOY_FREE",
        label = "Soy-Free",
        shortLabel = "Soy-Free",
        riskConflictLabel = "Soy",
        cautionIngredientLabel = "soy or miso",
        category = DietaryCategory.ALLERGENS,
        watchedTriggersSummary = "Tofu, edamame, soy sauce, miso, kinako soy flour",
        matchingAllergenTags = setOf("SOY", "SOYA"),
        waiterNotesByLang = mapOf(
            "ja" to "大豆アレルギーがあります（醤油・味噌・豆腐も含む）。",
            "vi" to "Tôi bị dị ứng đậu nành, nước tương và đậu phụ.",
            "es" to "Soy alérgico a la soya, salsa de soya y tofu.",
            "fr" to "Je suis allergique au soja, sauce soja et tofu.",
            "it" to "Sono allergico alla soia, salsa di soia e tofu.",
            "th" to "ฉันแพ้ถั่วเหลือง ซีอิ๊ว และเต้าหู้ครับ/ค่ะ",
            "ko" to "콩(대두), 간장, 된장, 두부 알레르기가 있습니다."
        )
    ),
    EGG_FREE(
        id = "EGG_FREE",
        label = "Egg-Free",
        shortLabel = "Egg-Free",
        riskConflictLabel = "Egg",
        cautionIngredientLabel = "egg or mayo",
        category = DietaryCategory.ALLERGENS,
        watchedTriggersSummary = "Eggs, mayonnaise, egg noodles, custards, batters",
        matchingAllergenTags = setOf("EGGS", "EGG"),
        waiterNotesByLang = mapOf(
            "ja" to "卵アレルギーがあります（マヨネーズも含む）。",
            "vi" to "Tôi bị dị ứng trứng gà và trứng vịt.",
            "es" to "Soy alérgico al huevo y a la mayonesa.",
            "fr" to "Je suis allergique aux œufs et à la mayonnaise.",
            "it" to "Sono allergico alle uova.",
            "th" to "ฉันแพ้ไข่ครับ/ค่ะ",
            "ko" to "계란(달걀) 알레르기가 있습니다."
        )
    ),
    VEGAN(
        id = "VEGAN",
        label = "Vegan",
        shortLabel = "Vegan",
        riskConflictLabel = "Non-Vegan",
        cautionIngredientLabel = "animal broth, egg, or dairy",
        category = DietaryCategory.LIFESTYLE,
        watchedTriggersSummary = "All meat, seafood, dairy, eggs, honey & animal broths",
        matchingAllergenTags = setOf("MEAT", "PORK", "BEEF", "CHICKEN", "FISH", "SHELLFISH", "SEAFOOD", "DAIRY", "EGGS"),
        waiterNotesByLang = mapOf(
            "ja" to "ヴィーガンです。肉・魚・卵・乳製品は食べられません。",
            "vi" to "Tôi ăn thuần chay, không thịt, cá, trứng hay sữa.",
            "es" to "Soy vegano: sin carne, pescado, huevo ni lácteos.",
            "fr" to "Je suis végan : sans viande, poisson, œuf ni lait.",
            "it" to "Sono vegano: senza carne, pesce, uova o latticini.",
            "th" to "ฉันทานเจ/วีแกน ไม่ทานเนื้อสัตว์ ไข่ และนมครับ/ค่ะ",
            "ko" to "비건입니다. 고기, 해산물, 계란, 유제품은 먹지 않습니다."
        )
    ),
    VEGETARIAN(
        id = "VEGETARIAN",
        label = "Vegetarian",
        shortLabel = "Vegetarian",
        riskConflictLabel = "Meat / Fish",
        cautionIngredientLabel = "meat or fish stock",
        category = DietaryCategory.LIFESTYLE,
        watchedTriggersSummary = "Meat, poultry, fish, shellfish, lard & bone stocks",
        matchingAllergenTags = setOf("MEAT", "PORK", "BEEF", "CHICKEN", "FISH", "SHELLFISH", "SEAFOOD"),
        waiterNotesByLang = mapOf(
            "ja" to "ベジタリアンです。肉と魚は食べられません。",
            "vi" to "Tôi ăn chay, không thịt và không cá.",
            "es" to "Soy vegetariano, sin carne ni pescado.",
            "fr" to "Je suis végétarien, sans viande ni poisson.",
            "it" to "Sono vegetariano, senza carne né pesce.",
            "th" to "ฉันทานมังสวิรัติ ไม่ทานเนื้อสัตว์ครับ/ค่ะ",
            "ko" to "채식주의자입니다. 고기와 생선은 먹지 않습니다."
        )
    ),
    NO_PORK_HALAL(
        id = "NO_PORK_HALAL",
        label = "No Pork / Halal-Aware",
        shortLabel = "No Pork",
        riskConflictLabel = "Pork / Alcohol",
        cautionIngredientLabel = "pork lard or cooking wine",
        category = DietaryCategory.LIFESTYLE,
        watchedTriggersSummary = "Pork, bacon, lard, tonkotsu broth & cooking alcohol",
        matchingAllergenTags = setOf("PORK", "ALCOHOL"),
        waiterNotesByLang = mapOf(
            "ja" to "豚肉・ラード・アルコールは食べられません。",
            "vi" to "Tôi không ăn thịt heo, mỡ heo và rượu.",
            "es" to "No como carne de cerdo, manteca ni alcohol.",
            "fr" to "Je ne mange pas de porc ni d'alcool.",
            "it" to "Non mangio carne di maiale né alcolici.",
            "th" to "ฉันไม่ทานเนื้อหมูและแอลกอฮอล์ครับ/ค่ะ",
            "ko" to "돼지고기와 술(알코올)은 먹지 않습니다."
        )
    ),
    NO_ALCOHOL(
        id = "NO_ALCOHOL",
        label = "Alcohol-Free",
        shortLabel = "No Alcohol",
        riskConflictLabel = "Alcohol",
        cautionIngredientLabel = "cooking wine or mirin",
        category = DietaryCategory.LIFESTYLE,
        watchedTriggersSummary = "Wine reductions, sake, mirin, beer batters & spirits",
        matchingAllergenTags = setOf("ALCOHOL"),
        waiterNotesByLang = mapOf(
            "ja" to "お酒・みりん等のアルコール抜きでお願いします。",
            "vi" to "Vui lòng không cho rượu hoặc cồn.",
            "es" to "Sin alcohol en la preparación, por favor.",
            "fr" to "Sans alcool dans le plat, s'il vous plaît.",
            "it" to "Senza alcol nel piatto, per favore.",
            "th" to "ไม่ใส่แอลกอฮอล์ในอาหารครับ/ค่ะ",
            "ko" to "요리에 술(알코올)은 빼 주세요."
        )
    );

    fun localizedAllergyPhrase(languageCode: String): String {
        val baseLang = languageCode.substringBefore("-").lowercase()
        return waiterNotesByLang[baseLang] ?: "Please note: $label."
    }

    companion object {
        fun fromId(id: String): DietaryRestriction? = entries.find { it.id == id }
    }
}

data class DietaryProfile(
    val restrictions: Set<DietaryRestriction> = emptySet(),
    val customAllergens: Set<String> = emptySet(),
    val strictHiddenAlerts: Boolean = true,
    val prioritizeSafeDishes: Boolean = false
) {
    val hasActiveRules: Boolean
        get() = restrictions.isNotEmpty() || customAllergens.isNotEmpty()

    val totalActiveCount: Int
        get() = restrictions.size + customAllergens.size
}

data class CachedTranslation(
    val normalizedKey: String,
    val languageCode: String,
    val localName: String,
    val englishName: String,
    val pronunciation: String,
    val category: String,
    val culturalExplanation: String,
    val referenceVisualDescription: String,
    val hiddenIngredients: List<String>,
    val allergenTags: List<String>,
    val spiceLevel: Int,
    val orderPhraseLocal: String,
    val orderPhrasePhonetic: String,
    val cachedAt: Long
) {
    fun toDishItem(): DishItem = DishItem(
        id = "cached_$normalizedKey",
        menuId = "cached_translations",
        localName = localName,
        englishName = englishName,
        pronunciation = pronunciation,
        category = category,
        price = "",
        culturalExplanation = culturalExplanation,
        referenceVisualDescription = referenceVisualDescription,
        hiddenIngredients = hiddenIngredients,
        allergenTags = allergenTags,
        spiceLevel = spiceLevel,
        orderPhraseLocal = orderPhraseLocal,
        orderPhrasePhonetic = orderPhrasePhonetic,
        isFavorite = false,
        isDeepHydrated = true
    )
}

fun languageDisplayNameFromCode(languageCode: String): String =
    when (languageCode.substringBefore("-").lowercase()) {
        "ja" -> "Japanese"
        "vi" -> "Vietnamese"
        "es" -> "Spanish"
        "fr" -> "French"
        "it" -> "Italian"
        "th" -> "Thai"
        "ko" -> "Korean"
        "zh" -> "Chinese"
        "de" -> "German"
        "pt" -> "Portuguese"
        else -> "Local"
    }

fun localizedMildSpicePhrase(languageCode: String): String =
    when (languageCode.substringBefore("-").lowercase()) {
        "ja" -> "辛くないでお願いします。"
        "vi" -> "Vui lòng làm không cay nhé."
        "es" -> "Sin picante / poco picante, por favor."
        "fr" -> "Pas épicé, s'il vous plaît."
        "it" -> "Non piccante, per favore."
        "th" -> "ขอไม่เผ็ดครับ/ค่ะ"
        "ko" -> "맵지 않게 해 주세요."
        else -> "Not spicy / mild, please."
    }

fun localizedCustomAllergensPhrase(languageCode: String, customAllergens: Set<String>): String? {
    val cleaned = customAllergens.map { it.trim() }.filter { it.isNotBlank() }.sorted()
    if (cleaned.isEmpty()) return null
    val joined = cleaned.joinToString(", ")
    return when (languageCode.substringBefore("-").lowercase()) {
        "ja" -> "また、$joined も食べられません。"
        "vi" -> "Vui lòng không cho: $joined."
        "es" -> "Por favor, sin: $joined."
        "fr" -> "Merci d'éviter : $joined."
        "it" -> "Per favore senza: $joined."
        "th" -> "กรุณาไม่ใส่: $joined ครับ/ค่ะ"
        "ko" -> "또한 $joined 재료는 빼 주세요."
        else -> "Please avoid: $joined."
    }
}

enum class SafetyStatus {
    SAFE,
    CAUTION,
    AVOID
}

data class SafetyEvaluation(
    val status: SafetyStatus,
    val matchedRestrictions: List<DietaryRestriction>,
    val matchedCustomTriggers: List<String> = emptyList(),
    val note: String
)

enum class AnalysisEngine(val displayLabel: String, val badgeShort: String) {
    GEMINI_4_HYDROGEN("Gemini 4 Hydrogen Vision", "Gemini 4"),
    GEMINI_3_5_FLASH_LITE_FAILOVER("Gemini 3.5 Flash-Lite Failover", "Flash-Lite"),
    BYOK_USER_KEY("Your Gemini Key (BYOK)", "BYOK Direct"),
    LOCAL_SEMANTIC_CACHE("Instant Room Semantic Cache", "Cached · 0 Quota"),
    OFFLINE_CULTURAL_FALLBACK("Instant Offline Cultural Mode", "Offline Mode")
}

enum class TripPassTier(
    val id: String,
    val title: String,
    val subtitle: String,
    val priceLabel: String,
    val totalDeepScans: Int,
    val graceBufferScans: Int
) {
    FREE_EXPLORER(
        id = "FREE_EXPLORER",
        title = "Explorer Free Tier",
        subtitle = "3 Deep Cultural AI Scans + Unlimited Offline Menu & Waiter Card",
        priceLabel = "Included",
        totalDeepScans = 3,
        graceBufferScans = 2
    ),
    TRIP_PASS_7_DAY(
        id = "TRIP_PASS_7_DAY",
        title = "7-Day Prepaid Trip Pass",
        subtitle = "100 Deep AI Menu Scans + Unlimited Offline Audio · No auto-renewal",
        priceLabel = "$4.99 · 7 Days",
        totalDeepScans = 100,
        graceBufferScans = 2
    ),
    TRIP_PACK_25(
        id = "TRIP_PACK_25",
        title = "25-Scan Non-Expiring Pack",
        subtitle = "Keep across weekend trips + Unlimited Offline Cultural Mode",
        priceLabel = "$3.99 · One-Time",
        totalDeepScans = 25,
        graceBufferScans = 2
    );

    companion object {
        fun fromId(id: String): TripPassTier = entries.find { it.id == id } ?: FREE_EXPLORER
    }
}

enum class ResilienceTestMode(val id: String, val label: String, val description: String) {
    LIVE_AI(
        id = "LIVE_AI",
        label = "Live Gemini AI (Default)",
        description = "Calls Gemini 4 Hydrogen with automatic Flash-Lite failover and local Room cache."
    ),
    SIMULATE_429_QUOTA(
        id = "SIMULATE_429_QUOTA",
        label = "Simulate API 429 Quota Exceeded",
        description = "Test peak-dinner-rush upstream quota exhaustion dropping smoothly into Offline Cultural Mode."
    ),
    FORCE_OFFLINE(
        id = "FORCE_OFFLINE",
        label = "Force Offline / Airplane Mode",
        description = "Zero network calls — runs 100% on-device cultural catalog, allergen engine, and local TTS."
    );

    companion object {
        fun fromId(id: String): ResilienceTestMode = entries.find { it.id == id } ?: LIVE_AI
    }
}

fun currentLocalDateIso(nowMs: Long = System.currentTimeMillis()): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
    val year = cal.get(java.util.Calendar.YEAR)
    val month = cal.get(java.util.Calendar.MONTH) + 1
    val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
    return "%04d-%02d-%02d".format(java.util.Locale.US, year, month, day)
}

data class QuotaState(
    val passTier: TripPassTier = TripPassTier.FREE_EXPLORER,
    val deepScansUsed: Int = 0,
    val bonusScans: Int = 0,
    val graceScansUsed: Int = 0,
    val bonusGraceCredits: Int = 0,
    val graceClaimedToday: Boolean = false,
    val ecoLiteMode: Boolean = false,
    val periodDateIso: String = currentLocalDateIso(),
    val visionUsedToday: Int = 0,
    val sommelierUsedToday: Int = 0,
    val offlineMenusToday: Int = 0,
    val waiterCardsToday: Int = 0,
    val fallbackCascadeCount: Int = 0,
    val hasByokKey: Boolean = false,
    val byokKeyHint: String? = null,
    val resilienceMode: ResilienceTestMode = ResilienceTestMode.LIVE_AI
) {
    val totalAllowance: Int get() = passTier.totalDeepScans + bonusScans
    val remainingStandardScans: Int get() = (totalAllowance - deepScansUsed).coerceAtLeast(0)
    val totalGraceAllowance: Int get() = passTier.graceBufferScans + bonusGraceCredits
    val remainingGraceScans: Int get() = (totalGraceAllowance - graceScansUsed).coerceAtLeast(0)
    val isInGraceBuffer: Boolean get() = remainingStandardScans == 0 && remainingGraceScans > 0
    val isUserQuotaExhausted: Boolean get() = !hasByokKey && remainingStandardScans == 0 && remainingGraceScans == 0

    val usageRatio: Float
        get() = if (totalAllowance <= 0) 1f else (deepScansUsed.toFloat() / totalAllowance.toFloat()).coerceIn(0f, 1f)

    // Playbook Stage 1: >= 80% usage soft nudge banner (when Eco Lite Mode isn't already enabled and BYOK is off)
    val isAtSoftNudgeThreshold: Boolean
        get() = !hasByokKey && !ecoLiteMode && remainingStandardScans > 0 && usageRatio >= 0.80f

    val canClaimDailyGrace: Boolean
        get() = !hasByokKey && !graceClaimedToday

    fun formatResetCountdown(nowMs: Long = System.currentTimeMillis()): String {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val diffMin = ((cal.timeInMillis - nowMs).coerceAtLeast(60_000L)) / 60_000L
        val hours = diffMin / 60
        val mins = diffMin % 60
        return "${hours}h ${mins}m"
    }
}

enum class SommelierIntent(val label: String, val subtitle: String, val targetCount: Int) {
    SOLO_MEAL("Solo Meal", "Balanced main + side/drink for 1", 2),
    SHARE_FOR_TWO("Share for 2", "Starter + 2 signature plates", 3),
    ADVENTUROUS("Local Gems", "Most authentic regional specialties", 2),
    SAFE_COMFORT("Mild & Safe", "Gentle spice & lowest allergen risk", 2)
}

data class MealRecommendation(
    val intent: SommelierIntent,
    val recommendedDishes: List<DishItem>,
    val pairingRationale: String,
    val combinedWaiterPhrase: String,
    val engineUsed: AnalysisEngine,
    val note: String? = null
)

data class DishItem(
    val id: String,
    val menuId: String,
    val localName: String,
    val englishName: String,
    val pronunciation: String,
    val category: String,
    val price: String,
    val culturalExplanation: String,
    val referenceVisualDescription: String,
    val hiddenIngredients: List<String>,
    val allergenTags: List<String>,
    val spiceLevel: Int, // 0 = mild, 1 = gentle, 2 = medium, 3 = fiery
    val orderPhraseLocal: String,
    val orderPhrasePhonetic: String,
    val isFavorite: Boolean = false,
    val isDeepHydrated: Boolean = true
) {
    fun evaluateSafety(
        activeRestrictions: Set<DietaryRestriction>,
        customAllergens: Set<String> = emptySet(),
        strictHiddenAlerts: Boolean = true
    ): SafetyEvaluation {
        if (activeRestrictions.isEmpty() && customAllergens.isEmpty()) {
            return SafetyEvaluation(
                status = SafetyStatus.SAFE,
                matchedRestrictions = emptyList(),
                note = "Set dietary preferences to highlight risks"
            )
        }

        val normalizedTags = allergenTags.map { it.uppercase().trim() }.toSet()
        val directMatches = activeRestrictions.filter { restriction ->
            restriction.matchingAllergenTags.any { it in normalizedTags }
        }

        val fullSearchBlob = buildString {
            append(localName).append(' ')
            append(englishName).append(' ')
            append(hiddenIngredients.joinToString(" ")).append(' ')
            append(culturalExplanation).append(' ')
            append(allergenTags.joinToString(" "))
        }.lowercase()

        val matchedCustoms = customAllergens
            .map { it.trim() }
            .filter { it.length >= 2 }
            .filter { trigger -> containsWordOrPhrase(fullSearchBlob, trigger.lowercase()) }

        if (directMatches.isNotEmpty() || matchedCustoms.isNotEmpty()) {
            val parts = buildList {
                directMatches.forEach { add(it.riskConflictLabel) }
                matchedCustoms.forEach { add(it) }
            }
            return SafetyEvaluation(
                status = SafetyStatus.AVOID,
                matchedRestrictions = directMatches,
                matchedCustomTriggers = matchedCustoms,
                note = "High Risk: ${parts.joinToString(", ")}"
            )
        }

        if (strictHiddenAlerts) {
            val hiddenBlob = (hiddenIngredients.joinToString(" ") + " " + culturalExplanation).lowercase()
            val cautionMatches = activeRestrictions.filter { restriction ->
                val keywords = when (restriction) {
                    DietaryRestriction.SHELLFISH_FISH -> listOf("dashi", "bonito", "fish sauce", "oyster", "shrimp", "anchovy", "nước mắm", "seafood")
                    DietaryRestriction.NO_PORK_HALAL -> listOf("lard", "pork", "bacon", "mirin", "sake", "wine", "tonkotsu", "guanciale")
                    DietaryRestriction.GLUTEN_FREE -> listOf("soy sauce", "wheat", "flour", "noodle", "noodles", "tempura", "barley", "bread", "pasta")
                    DietaryRestriction.PEANUT_NUT -> listOf("peanut", "peanuts", "cashew", "almond", "walnut", "hazelnut", "nut", "nuts", "satay", "mole")
                    DietaryRestriction.DAIRY_FREE -> listOf("butter", "cream", "cheese", "milk", "condensed milk", "parmesan", "gelato")
                    DietaryRestriction.SOY_FREE -> listOf("soy", "tofu", "edamame", "miso", "kinako", "shoyu")
                    DietaryRestriction.EGG_FREE -> listOf("egg", "eggs", "mayonnaise", "mayo", "custard", "meringue")
                    DietaryRestriction.VEGETARIAN -> listOf("broth", "stock", "dashi", "lard", "gelatin", "fish sauce", "bone")
                    DietaryRestriction.VEGAN -> listOf("broth", "dashi", "egg", "eggs", "honey", "butter", "cream", "fish sauce", "milk", "cheese")
                    DietaryRestriction.NO_ALCOHOL -> listOf("wine", "sake", "mirin", "beer", "rum", "brandy", "fermented")
                }
                keywords.any { kw -> containsWordOrPhrase(hiddenBlob, kw) }
            }
            if (cautionMatches.isNotEmpty()) {
                return SafetyEvaluation(
                    status = SafetyStatus.CAUTION,
                    matchedRestrictions = cautionMatches,
                    note = "Check kitchen: possible ${cautionMatches.joinToString { it.cautionIngredientLabel }}"
                )
            }
        }

        return SafetyEvaluation(
            status = SafetyStatus.SAFE,
            matchedRestrictions = emptyList(),
            note = "Matches your dietary profile"
        )
    }

    fun evaluateSafety(profile: DietaryProfile): SafetyEvaluation =
        evaluateSafety(
            activeRestrictions = profile.restrictions,
            customAllergens = profile.customAllergens,
            strictHiddenAlerts = profile.strictHiddenAlerts
        )

    fun buildWaiterOrderSentence(
        quantity: Int,
        languageCode: String,
        activeRestrictions: Set<DietaryRestriction>,
        requestMildSpice: Boolean = false,
        customAllergens: Set<String> = emptySet()
    ): String {
        val baseLang = languageCode.substringBefore("-").lowercase()
        val baseOrder = when (baseLang) {
            "ja" -> "すみません、「$localName」を${quantity}つお願いします。"
            "vi" -> "Xin chào, cho tôi gọi $quantity phần $localName nhé."
            "es" -> "Hola, me gustaría pedir $quantity de $localName, por favor."
            "fr" -> "Bonjour, je voudrais commander $quantity $localName, s'il vous plaît."
            "it" -> "Buongiorno, vorrei ordinare $quantity $localName, per favore."
            "th" -> "ขอสั่ง $localName จำนวน $quantity ที่ครับ/ค่ะ"
            "ko" -> "저기요, $localName ${quantity}개 주세요."
            else -> if (quantity == 1 && orderPhraseLocal.isNotBlank()) orderPhraseLocal else "Please may I order $quantity × $localName?"
        }

        // Prioritize directly matched restrictions first, then include ALL remaining active restrictions
        // so no traveler allergy is ever silently omitted on the Waiter Card.
        val matched = evaluateSafety(activeRestrictions, customAllergens).matchedRestrictions
        val orderedRestrictions = (matched + activeRestrictions.filter { it !in matched }).distinct()

        val tailNotes = buildList {
            if (requestMildSpice) {
                add(localizedMildSpicePhrase(languageCode))
            }
            orderedRestrictions.forEach { restriction ->
                add(restriction.localizedAllergyPhrase(languageCode))
            }
            localizedCustomAllergensPhrase(languageCode, customAllergens)?.let { add(it) }
        }.joinToString(" ")

        return if (tailNotes.isNotBlank()) "$baseOrder\n\n$tailNotes" else baseOrder
    }
}

private fun containsWordOrPhrase(textLower: String, termLower: String): Boolean {
    if (termLower.isBlank()) return false
    val pattern = Regex("(?<![\\p{L}])${Regex.escape(termLower)}(?![\\p{L}])")
    return pattern.containsMatchIn(textLower)
}

data class ScannedMenu(
    val id: String,
    val restaurantTitle: String,
    val detectedLanguage: String,
    val languageCode: String,
    val cuisineType: String,
    val diningEtiquetteTip: String,
    val engineUsed: AnalysisEngine,
    val fallbackReason: String? = null,
    val dishes: List<DishItem>,
    val scannedAt: Long = System.currentTimeMillis(),
    val sourceImageUri: String? = null,
    val sampleDrawableName: String? = null,
    val contentHash: String = "",
    val rawOcrText: String = "",
    val translatedContent: String = ""
) {
    fun withResolvedMetadata(rawInputText: String = ""): ScannedMenu {
        val resolvedOcr = when {
            rawOcrText.isNotBlank() -> rawOcrText.trim()
            rawInputText.isNotBlank() -> rawInputText.trim()
            else -> buildOcrFallback(dishes)
        }
        val resolvedTranslation = when {
            translatedContent.isNotBlank() -> translatedContent.trim()
            else -> buildTranslatedSummary(dishes)
        }
        return copy(
            rawOcrText = resolvedOcr,
            translatedContent = resolvedTranslation
        )
    }

    companion object {
        fun buildOcrFallback(dishes: List<DishItem>): String =
            dishes.joinToString("\n") { dish ->
                if (dish.price.isNotBlank()) "${dish.localName} ${dish.price}" else dish.localName
            }

        fun buildTranslatedSummary(dishes: List<DishItem>): String =
            dishes.joinToString("\n") { dish ->
                val pricePart = if (dish.price.isNotBlank()) " (${dish.price})" else ""
                "${dish.localName} → ${dish.englishName}$pricePart"
            }
    }
}

data class SampleMenuPreset(
    val id: String,
    val title: String,
    val cityCountry: String,
    val languageName: String,
    val languageCode: String,
    val cuisineType: String,
    val rawMenuText: String,
    val hasRealPhotoDrawable: Boolean = false
)
