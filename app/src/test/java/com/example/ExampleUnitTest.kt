package com.example

import com.example.ai.ByokGeminiClient
import com.example.ai.FingerprintDedupCache
import com.example.ai.MealSommelierEngine
import com.example.analytics.AppEventTracker
import com.example.analytics.AppEventType
import com.example.analytics.AutoSuggestionType
import com.example.analytics.PromptEvaluationContext
import com.example.analytics.PromptTrackingState
import com.example.analytics.SmartPromptDecisionEngine
import com.example.data.local.MenuEntity
import com.example.data.local.MenuHistoryRepository
import com.example.data.local.OfflineDishCatalog
import com.example.donation.DonationConfig
import com.example.donation.EngagementState
import com.example.model.AnalysisEngine
import com.example.model.DietaryProfile
import com.example.model.DietaryRestriction
import com.example.model.DishItem
import com.example.model.QuotaState
import com.example.model.SafetyStatus
import com.example.model.ScannedMenu
import com.example.model.SommelierIntent
import com.example.model.TripPassTier
import com.example.model.languageDisplayNameFromCode
import com.example.model.localizedCustomAllergensPhrase
import com.example.ui.screens.computeClampedZoomRatio
import com.example.ui.screens.formatZoomRatioLabel
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `dietary safety detects direct allergen and hidden broth caution`() {
        val porkDish = DishItem(
            id = "test_pork",
            menuId = "m1",
            localName = "Grilled Pork Noodles",
            englishName = "Charcoal-Grilled Pork & Vermicelli",
            pronunciation = "boon chah",
            category = "Mains",
            price = "55.000đ",
            culturalExplanation = "Grilled pork patties served with warm fish-sauce broth.",
            referenceVisualDescription = "Bowl of dipping broth with vermicelli",
            hiddenIngredients = listOf("Fermented fish sauce", "Pork belly"),
            allergenTags = listOf("PORK", "MEAT", "FISH"),
            spiceLevel = 1,
            orderPhraseLocal = "Cho tôi một suất.",
            orderPhrasePhonetic = "Chaw toy moht swaht."
        )

        // Direct pork match -> AVOID
        val porkEval = porkDish.evaluateSafety(setOf(DietaryRestriction.NO_PORK_HALAL))
        assertEquals(SafetyStatus.AVOID, porkEval.status)
        assertTrue(porkEval.matchedRestrictions.contains(DietaryRestriction.NO_PORK_HALAL))

        // Unrelated allergen (Dairy) -> SAFE
        val dairyEval = porkDish.evaluateSafety(setOf(DietaryRestriction.DAIRY_FREE))
        assertEquals(SafetyStatus.SAFE, dairyEval.status)

        // Hidden ingredient caution test on unseen dish without explicit tag
        val sneakySoup = DishItem(
            id = "test_1",
            menuId = "m1",
            localName = "Udon",
            englishName = "Plain Udon",
            pronunciation = "oo-dohn",
            category = "Mains",
            price = "¥700",
            culturalExplanation = "Thick noodles served in warm bonito dashi broth.",
            referenceVisualDescription = "Bowl of noodles",
            hiddenIngredients = listOf("Bonito dashi stock"),
            allergenTags = listOf("GLUTEN"),
            spiceLevel = 0,
            orderPhraseLocal = "Udon",
            orderPhrasePhonetic = "oo-dohn"
        )
        val fishEval = sneakySoup.evaluateSafety(setOf(DietaryRestriction.SHELLFISH_FISH))
        assertEquals(SafetyStatus.CAUTION, fishEval.status)
    }

    @Test
    fun `waiter order sentence includes all active restrictions and mild option`() {
        val dish = DishItem(
            id = "test_edamame",
            menuId = "m1",
            localName = "枝豆",
            englishName = "Salted Steamed Young Soybeans",
            pronunciation = "eh-dah-mah-meh",
            category = "Starters",
            price = "¥420",
            culturalExplanation = "Steamed soybeans in the pod.",
            referenceVisualDescription = "Green pods with sea salt",
            hiddenIngredients = listOf("Soybeans"),
            allergenTags = listOf("SOY"),
            spiceLevel = 0,
            orderPhraseLocal = "枝豆をひとつお願いします。",
            orderPhrasePhonetic = "Eh-dah-mah-meh oh hee-toh-tsu oh-neh-gai shee-masu."
        )
        val restrictions = setOf(
            DietaryRestriction.PEANUT_NUT,
            DietaryRestriction.SHELLFISH_FISH,
            DietaryRestriction.GLUTEN_FREE
        )
        val sentence = dish.buildWaiterOrderSentence(
            quantity = 2,
            languageCode = "ja-JP",
            activeRestrictions = restrictions,
            requestMildSpice = true
        )
        assertTrue(sentence.contains("2つ"))
        assertTrue(sentence.contains("辛くないでお願いします"))
        assertTrue(sentence.contains("ナッツ"))
        assertTrue(sentence.contains("魚介類"))
        assertTrue(sentence.contains("小麦"))
    }

    @Test
    fun `offline fallback parses user menu text locally and never fabricates dishes for blank text`() {
        val menu = OfflineDishCatalog.analyzeOfflineMenu(
            rawText = "特製豚バラ丼 1200円\n海老天ぷら 980円",
            titleHint = "Test Diner",
            languageCodeHint = "ja-JP",
            fallbackReason = "Offline"
        )
        assertNotNull(menu)
        assertEquals(AnalysisEngine.OFFLINE_CULTURAL_FALLBACK, menu!!.engineUsed)
        assertEquals(2, menu.dishes.size)
        assertFalse(menu.dishes[0].isDeepHydrated)
        assertTrue(menu.dishes[0].allergenTags.contains("PORK"))
        assertTrue(menu.dishes[1].allergenTags.contains("SHELLFISH"))
        assertTrue(menu.dishes[1].allergenTags.contains("GLUTEN"))

        // Blank text must return null instead of fabricating hardcoded sample dishes
        val emptyResult = OfflineDishCatalog.analyzeOfflineMenu(
            rawText = "   \n  ",
            titleHint = "Camera Scan",
            languageCodeHint = null,
            fallbackReason = "Offline"
        )
        assertNull(emptyResult)
    }

    @Test
    fun `quota state tracks grace buffer and exhaustion accurately`() {
        val fresh = QuotaState(passTier = TripPassTier.FREE_EXPLORER, deepScansUsed = 2)
        assertEquals(1, fresh.remainingStandardScans)
        assertFalse(fresh.isInGraceBuffer)
        assertFalse(fresh.isUserQuotaExhausted)

        val inGrace = QuotaState(passTier = TripPassTier.FREE_EXPLORER, deepScansUsed = 3, graceScansUsed = 1)
        assertEquals(0, inGrace.remainingStandardScans)
        assertEquals(1, inGrace.remainingGraceScans)
        assertTrue(inGrace.isInGraceBuffer)
        assertFalse(inGrace.isUserQuotaExhausted)

        val exhausted = QuotaState(passTier = TripPassTier.FREE_EXPLORER, deepScansUsed = 3, graceScansUsed = 2)
        assertTrue(exhausted.isUserQuotaExhausted)
    }

    @Test
    fun `quota state playbook soft nudge byok bypass daily grace and countdown work`() {
        // 8 of 10 scans used == 80% -> soft nudge banner active unless Eco Lite or BYOK is enabled
        val atEightyPercent = QuotaState(
            passTier = TripPassTier.FREE_EXPLORER,
            bonusScans = 7,
            deepScansUsed = 8,
            ecoLiteMode = false
        )
        assertTrue(atEightyPercent.usageRatio >= 0.80f)
        assertTrue(atEightyPercent.isAtSoftNudgeThreshold)
        assertFalse(atEightyPercent.copy(ecoLiteMode = true).isAtSoftNudgeThreshold)
        assertFalse(atEightyPercent.copy(hasByokKey = true).isAtSoftNudgeThreshold)

        // Daily grace claim increases grace pool & respects daily flag
        assertTrue(atEightyPercent.canClaimDailyGrace)
        val claimed = atEightyPercent.copy(bonusGraceCredits = 3, graceClaimedToday = true)
        assertFalse(claimed.canClaimDailyGrace)
        assertEquals(5, claimed.remainingGraceScans)

        // BYOK bypasses exhaustion even when standard & grace counters are 0
        val byokExhaustedPool = QuotaState(
            passTier = TripPassTier.FREE_EXPLORER,
            deepScansUsed = 3,
            graceScansUsed = 2,
            hasByokKey = true,
            byokKeyHint = "AIza...1234"
        )
        assertFalse(byokExhaustedPool.isUserQuotaExhausted)

        // Countdown always formats cleanly with h and m
        val countdown = atEightyPercent.formatResetCountdown()
        assertTrue(countdown.contains("h ") && countdown.endsWith("m"))
    }

    @Test
    fun `fingerprint dedup cache serves fresh hits and expires after ttl`() {
        val cache = FingerprintDedupCache<String>(ttlMs = 45_000L)
        cache.put("menu_1", "cached_result", nowMs = 1_000L)

        assertEquals("cached_result", cache.getIfFresh("menu_1", nowMs = 20_000L))
        assertNull(cache.getIfFresh("menu_2", nowMs = 20_000L))
        assertNull(cache.getIfFresh("menu_1", nowMs = 46_001L))
    }

    @Test
    fun `sommelier local reflex excludes avoid dishes and builds combined waiter order`() {
        val porkDish = DishItem(
            id = "pork_dish",
            menuId = "m_vn",
            localName = "Thịt Nướng",
            englishName = "Grilled Pork",
            pronunciation = "teet nung",
            category = "Mains",
            price = "55,000đ",
            culturalExplanation = "Charcoal-grilled pork slices.",
            referenceVisualDescription = "Grilled pork with vermicelli",
            hiddenIngredients = listOf("Pork belly", "Fish sauce"),
            allergenTags = listOf("PORK", "MEAT", "FISH"),
            spiceLevel = 1,
            orderPhraseLocal = "Thịt Nướng",
            orderPhrasePhonetic = "teet nung"
        )
        val safeMain = DishItem(
            id = "safe_pho",
            menuId = "m_vn",
            localName = "Phở Gà",
            englishName = "Chicken Pho",
            pronunciation = "fuh gah",
            category = "Mains",
            price = "65,000đ",
            culturalExplanation = "Fragrant ginger chicken noodle soup.",
            referenceVisualDescription = "Steaming bowl of rice noodles and chicken",
            hiddenIngredients = listOf("Ginger", "Green onion"),
            allergenTags = listOf("CHICKEN"),
            spiceLevel = 0,
            orderPhraseLocal = "Phở Gà",
            orderPhrasePhonetic = "fuh gah"
        )
        val safeDrink = DishItem(
            id = "safe_tea",
            menuId = "m_vn",
            localName = "Trà Đá",
            englishName = "Iced Jasmine Tea",
            pronunciation = "trah dah",
            category = "Drinks",
            price = "10,000đ",
            culturalExplanation = "Lightly brewed cold jasmine tea.",
            referenceVisualDescription = "Tall glass of pale tea with ice",
            hiddenIngredients = emptyList(),
            allergenTags = emptyList(),
            spiceLevel = 0,
            orderPhraseLocal = "Trà Đá",
            orderPhrasePhonetic = "trah dah"
        )
        val menu = ScannedMenu(
            id = "m_vn",
            restaurantTitle = "Hanoi Kitchen",
            detectedLanguage = "Vietnamese",
            languageCode = "vi-VN",
            cuisineType = "Vietnamese",
            diningEtiquetteTip = "Serve herbs fresh.",
            engineUsed = AnalysisEngine.GEMINI_4_HYDROGEN,
            dishes = listOf(porkDish, safeMain, safeDrink)
        )

        val recommendation = MealSommelierEngine().buildLocalReflexRecommendation(
            menu = menu,
            intent = SommelierIntent.SOLO_MEAL,
            activeRestrictions = setOf(DietaryRestriction.NO_PORK_HALAL),
            note = "Test Local Reflex"
        )

        assertEquals(AnalysisEngine.OFFLINE_CULTURAL_FALLBACK, recommendation.engineUsed)
        assertEquals(2, recommendation.recommendedDishes.size)
        assertFalse(recommendation.recommendedDishes.any { it.id == "pork_dish" })
        assertTrue(recommendation.recommendedDishes.any { it.id == "safe_pho" })
        assertTrue(recommendation.recommendedDishes.any { it.id == "safe_tea" })
        assertNotNull(recommendation.combinedWaiterPhrase)
        assertTrue(recommendation.combinedWaiterPhrase.contains("Phở Gà"))
        assertTrue(recommendation.combinedWaiterPhrase.contains("thịt heo"))
    }

    @Test
    fun `languageDisplayNameFromCode resolves readable names`() {
        assertEquals("Japanese", languageDisplayNameFromCode("ja-JP"))
        assertEquals("Vietnamese", languageDisplayNameFromCode("vi-VN"))
        assertEquals("Spanish", languageDisplayNameFromCode("es-MX"))
    }

    @Test
    fun `paypal donation url formats presets custom amounts and bare fallback`() {
        assertEquals("https://paypal.me/tuyenctbk/5USD", DonationConfig.buildPayPalUrl("5"))
        assertEquals("https://paypal.me/tuyenctbk/7.50USD", DonationConfig.buildPayPalUrl(" $7.50 "))
        assertEquals("https://paypal.me/tuyenctbk", DonationConfig.buildPayPalUrl(null))
        assertEquals("https://paypal.me/tuyenctbk", DonationConfig.buildPayPalUrl("0"))
        assertEquals("https://paypal.me/tuyenctbk", DonationConfig.buildPayPalUrl("abc"))
    }

    @Test
    fun `engagement state enforces satisfaction safeguards cooldowns milestones and supporter override`() {
        val installAt = 1_700_000_000_000L
        val oneDayLater = installAt + TimeUnit.DAYS.toMillis(1)
        val threeDaysLater = installAt + TimeUnit.DAYS.toMillis(3)

        // New user (only 1 day old, < 3 launches, < 3 ops): all prompts suppressed
        val newUser = EngagementState(
            firstInstallAtMs = installAt,
            appLaunchCount = 5,
            successfulCoreOps = 5
        )
        assertFalse(newUser.shouldShowHomeCompactBanner(oneDayLater))
        assertFalse(newUser.shouldTriggerSmartAutoPrompt(oneDayLater))

        // Eligible after 2+ days, 3+ launches, 3+ ops — NEVER on cold app start before a session op
        val engagedUser = EngagementState(
            firstInstallAtMs = installAt,
            appLaunchCount = 3,
            successfulCoreOps = 3
        )
        assertFalse(engagedUser.shouldShowHomeCompactBanner(threeDaysLater, completedOpThisSession = false))
        assertTrue(engagedUser.shouldShowHomeCompactBanner(threeDaysLater, completedOpThisSession = true))
        assertTrue(engagedUser.shouldShowPostOperationSupportCard(threeDaysLater))
        assertFalse(engagedUser.shouldTriggerSmartAutoPrompt(threeDaysLater))

        // Dismissing banner enforces 14-day cooldown
        val dismissed = engagedUser.copy(lastBannerDismissedAtMs = threeDaysLater)
        assertFalse(dismissed.shouldShowHomeCompactBanner(threeDaysLater + TimeUnit.DAYS.toMillis(13)))
        assertTrue(dismissed.shouldShowHomeCompactBanner(threeDaysLater + TimeUnit.DAYS.toMillis(15)))

        // Smart auto-prompt triggers at 7+ ops & 4+ launches, enforces 30-day & 14-day global cooldowns,
        // caps at 2 lifetime displays, and blocks on session friction or opt-out
        val powerUser = engagedUser.copy(appLaunchCount = 4, successfulCoreOps = 7)
        assertTrue(powerUser.shouldTriggerSmartAutoPrompt(threeDaysLater))
        assertFalse(powerUser.shouldTriggerSmartAutoPrompt(threeDaysLater, hadSessionFriction = true))
        assertFalse(
            powerUser.shouldTriggerSmartAutoPrompt(
                nowMs = threeDaysLater,
                lastGlobalPromptAtMs = threeDaysLater - TimeUnit.DAYS.toMillis(5)
            )
        )
        assertFalse(powerUser.copy(autoPromptShownCount = 2).shouldTriggerSmartAutoPrompt(threeDaysLater))
        assertFalse(powerUser.copy(donationOptedOut = true).shouldTriggerSmartAutoPrompt(threeDaysLater))
        val prompted = powerUser.copy(lastAutoPromptAtMs = threeDaysLater)
        assertFalse(prompted.shouldTriggerSmartAutoPrompt(threeDaysLater + TimeUnit.DAYS.toMillis(20)))
        assertTrue(prompted.shouldTriggerSmartAutoPrompt(threeDaysLater + TimeUnit.DAYS.toMillis(31)))

        // Milestones at 10, 25, 50 without repetition & suppressed on friction
        assertEquals(10, powerUser.copy(successfulCoreOps = 10).pendingMilestone())
        assertNull(powerUser.copy(successfulCoreOps = 10).pendingMilestone(hadSessionFriction = true))
        assertNull(powerUser.copy(successfulCoreOps = 12, lastMilestoneShown = 10).pendingMilestone())
        assertEquals(25, powerUser.copy(successfulCoreOps = 25, lastMilestoneShown = 10).pendingMilestone())

        // Active supporter permanently silences all prompts & banners
        val supporter = powerUser.copy(successfulCoreOps = 50, isActiveSupporter = true)
        assertFalse(supporter.shouldShowHomeCompactBanner(threeDaysLater))
        assertFalse(supporter.shouldShowPostOperationSupportCard(threeDaysLater))
        assertFalse(supporter.shouldTriggerSmartAutoPrompt(threeDaysLater))
        assertNull(supporter.pendingMilestone())
    }

    @Test
    fun `byok json extractor strips markdown fences and surrounding prose`() {
        val raw = """
            Here is the decoded menu:
            ```json
            {"restaurantTitle": "Bistro", "dishes": []}
            ```
            Enjoy your meal!
        """.trimIndent()
        assertEquals(
            """{"restaurantTitle": "Bistro", "dishes": []}""",
            ByokGeminiClient.extractJsonObject(raw)
        )
    }

    @Test
    fun `offline allergen heuristic avoids false dairy match on rice and strips currency codes`() {
        val menu = OfflineDishCatalog.analyzeOfflineMenu(
            rawText = "Vegetable Fried Rice - $12 USD\nBún Cá Chả Mực - 150,000 VND",
            titleHint = "Street Bistro",
            languageCodeHint = null,
            fallbackReason = "Offline test"
        )!!
        assertEquals(2, menu.dishes.size)
        val riceDish = menu.dishes[0]
        assertEquals("Vegetable Fried Rice", riceDish.localName)
        assertFalse(riceDish.allergenTags.contains("DAIRY"))

        val fishDish = menu.dishes[1]
        assertEquals("Bún Cá Chả Mực", fishDish.localName)
        assertFalse(fishDish.allergenTags.contains("PORK"))
        assertTrue(fishDish.allergenTags.contains("FISH"))
    }

    @Test
    fun `dietary profile flags custom allergens as high risk and appends them to waiter sentence`() {
        val sesameNoodles = DishItem(
            id = "d_sesame",
            menuId = "m_jp",
            localName = "担々麺",
            englishName = "Tantanmen",
            pronunciation = "tahn-tahn-men",
            category = "Mains",
            price = "¥980",
            culturalExplanation = "Rich chili noodle soup topped with toasted sesame paste and scallions.",
            referenceVisualDescription = "Creamy red noodle bowl",
            hiddenIngredients = listOf("Sesame paste", "Soy sauce"),
            allergenTags = listOf("GLUTEN", "SOY"),
            spiceLevel = 2,
            orderPhraseLocal = "担々麺をお願いします",
            orderPhrasePhonetic = "tahn-tahn-men"
        )
        val profile = DietaryProfile(
            restrictions = setOf(DietaryRestriction.SOY_FREE),
            customAllergens = setOf("Sesame"),
            strictHiddenAlerts = true
        )
        val eval = sesameNoodles.evaluateSafety(profile)
        assertEquals(SafetyStatus.AVOID, eval.status)
        assertTrue(eval.matchedRestrictions.contains(DietaryRestriction.SOY_FREE))
        assertTrue(eval.matchedCustomTriggers.contains("Sesame"))
        assertTrue(eval.note.contains("High Risk"))

        val waiterText = sesameNoodles.buildWaiterOrderSentence(
            quantity = 1,
            languageCode = "ja-JP",
            activeRestrictions = profile.restrictions,
            customAllergens = profile.customAllergens
        )
        assertTrue(waiterText.contains("大豆"))
        assertTrue(waiterText.contains("Sesame"))
    }

    @Test
    fun `strictHiddenAlerts false skips caution while direct EGG_FREE still flags AVOID`() {
        val dish = DishItem(
            id = "d_egg_dashi",
            menuId = "m_jp",
            localName = "茶碗蒸し",
            englishName = "Chawanmushi",
            pronunciation = "chah-wahn-moo-shee",
            category = "Starters",
            price = "¥550",
            culturalExplanation = "Silky steamed egg custard infused with bonito dashi stock.",
            referenceVisualDescription = "Lidded ceramic cup",
            hiddenIngredients = listOf("Bonito dashi stock"),
            allergenTags = listOf("EGGS"),
            spiceLevel = 0,
            orderPhraseLocal = "茶碗蒸し",
            orderPhrasePhonetic = "chah-wahn-moo-shee"
        )
        // Direct EGG_FREE -> AVOID even when strictHiddenAlerts = false
        val eggProfile = DietaryProfile(
            restrictions = setOf(DietaryRestriction.EGG_FREE),
            strictHiddenAlerts = false
        )
        assertEquals(SafetyStatus.AVOID, dish.evaluateSafety(eggProfile).status)

        // Hidden dashi -> CAUTION when strictHiddenAlerts = true, SAFE when false
        val fishStrict = DietaryProfile(
            restrictions = setOf(DietaryRestriction.SHELLFISH_FISH),
            strictHiddenAlerts = true
        )
        val fishRelaxed = fishStrict.copy(strictHiddenAlerts = false)
        assertEquals(SafetyStatus.CAUTION, dish.evaluateSafety(fishStrict).status)
        assertEquals(SafetyStatus.SAFE, dish.evaluateSafety(fishRelaxed).status)
    }

    @Test
    fun `room semantic key normalizes punctuation whitespace and regional language codes`() {
        val k1 = MenuHistoryRepository.buildSemanticKey("Bún Chả Hà Nội!", "vi-VN")
        val k2 = MenuHistoryRepository.buildSemanticKey("  bún chả   hà nội ", "vi")
        assertEquals(k1, k2)
        assertTrue(k1.startsWith("vi:"))
    }

    @Test
    fun `scanned menu resolves ocr text and translated content metadata for offline room storage`() {
        val dish = DishItem(
            id = "d_oyakodon",
            menuId = "m_meta",
            localName = "親子丼",
            englishName = "Chicken & Egg Rice Bowl",
            pronunciation = "oh-yah-koh-dohn",
            category = "Mains",
            price = "¥980",
            culturalExplanation = "Simmered chicken and egg over rice.",
            referenceVisualDescription = "Warm rice bowl with egg ribbons",
            hiddenIngredients = listOf("Dashi", "Soy sauce"),
            allergenTags = listOf("CHICKEN", "EGGS", "FISH", "GLUTEN", "SOY"),
            spiceLevel = 0,
            orderPhraseLocal = "親子丼をひとつお願いします。",
            orderPhrasePhonetic = "Oh-yah-koh-dohn oh hee-toh-tsu oh-neh-gai shee-masu."
        )
        val rawMenu = ScannedMenu(
            id = "m_meta",
            restaurantTitle = "Shibuya Diner",
            detectedLanguage = "Japanese",
            languageCode = "ja-JP",
            cuisineType = "Japanese",
            diningEtiquetteTip = "No tipping.",
            engineUsed = AnalysisEngine.GEMINI_4_HYDROGEN,
            dishes = listOf(dish)
        )

        val resolved = rawMenu.withResolvedMetadata("親子丼 ¥980")
        assertEquals("親子丼 ¥980", resolved.rawOcrText)
        assertTrue(resolved.translatedContent.contains(dish.localName))
        assertTrue(resolved.translatedContent.contains(dish.englishName))

        // Fallback when rawInputText is blank uses dishes
        val resolvedFallback = rawMenu.withResolvedMetadata("")
        assertTrue(resolvedFallback.rawOcrText.contains(dish.localName))
        assertTrue(resolvedFallback.translatedContent.contains(dish.englishName))
    }

    @Test
    fun `offline analysis saves raw ocr metadata and flags custom allergens from dietary preferences`() {
        val menu = OfflineDishCatalog.analyzeOfflineMenu(
            rawText = "Sesame Cold Noodles 850円\n親子丼 980円",
            titleHint = "Noodle Bar",
            languageCodeHint = "ja-JP",
            fallbackReason = "Offline mode",
            customAllergens = setOf("Sesame")
        )!!
        assertTrue(menu.rawOcrText.contains("Sesame Cold Noodles"))
        assertTrue(menu.translatedContent.isNotBlank())
        val sesameDish = menu.dishes.first { it.localName.contains("Sesame") }
        assertTrue(sesameDish.hiddenIngredients.any { it.contains("Sesame", ignoreCase = true) })

        val profile = DietaryProfile(customAllergens = setOf("Sesame"))
        val eval = sesameDish.evaluateSafety(profile)
        assertEquals(SafetyStatus.AVOID, eval.status)
    }

    @Test
    fun `camera pinch zoom clamping respects hardware bounds and formats labels`() {
        assertEquals(2.5f, computeClampedZoomRatio(1.25f, 2.0f, 1.0f, 8.0f), 0.001f)
        assertEquals(8.0f, computeClampedZoomRatio(6.0f, 1.8f, 1.0f, 8.0f), 0.001f)
        assertEquals(1.0f, computeClampedZoomRatio(1.2f, 0.5f, 1.0f, 8.0f), 0.001f)
        assertEquals(1.5f, computeClampedZoomRatio(1.5f, Float.NaN, 1.0f, 8.0f), 0.001f)
        assertEquals("2.4×", formatZoomRatioLabel(2.46f))
        assertEquals("1.0×", formatZoomRatioLabel(1.0f))
    }

    @Test
    fun `room MenuEntity retains captured image uri ocr text and ai translation summary`() {
        val entity = MenuEntity(
            id = "menu_tokyo_01",
            restaurantTitle = "Omoide Yokocho",
            detectedLanguage = "Japanese",
            languageCode = "ja-JP",
            cuisineType = "Izakaya",
            diningEtiquetteTip = "Small cover charge (otoshi) is customary.",
            engineUsed = AnalysisEngine.GEMINI_4_HYDROGEN.name,
            fallbackReason = null,
            scannedAt = 1_750_000_000_000L,
            sourceImageUri = "file:///data/user/0/com.soloprono.menulens/files/menu_photos/menu_tokyo_01.jpg",
            contentHash = "abc123def456",
            rawOcrText = "親子丼 ¥980\n焼き鳥盛り合わせ ¥1,200",
            translatedContent = "親子丼 -> Oyakodon (Chicken & Egg Rice Bowl)\n焼き鳥盛り合わせ -> Assorted Charcoal Yakitori"
        )

        assertEquals("menu_tokyo_01", entity.id)
        assertTrue(entity.sourceImageUri?.endsWith("menu_tokyo_01.jpg") == true)
        assertTrue(entity.rawOcrText.contains("親子丼"))
        assertTrue(entity.translatedContent.contains("Oyakodon"))
    }

    @Test
    fun `smart prompt decision engine blocks app start enforces cooldowns friction guards and caps`() {
        val installAt = 1_700_000_000_000L
        val day12 = installAt + TimeUnit.DAYS.toMillis(12)
        val satisfiedState = PromptTrackingState(
            firstInstallAtMs = installAt,
            appLaunchCount = 6,
            successfulValueOps = 8
        )
        val happyPostOpContext = PromptEvaluationContext(
            isAppStart = false,
            completedValueOpThisSession = true,
            hadErrorInSession = false,
            hadQuotaFrictionInSession = false,
            shownAutoPromptThisSession = false,
            currentVersionCode = 1,
            nowMs = day12
        )

        // Never fires at app start or before a positive value operation
        assertNull(
            SmartPromptDecisionEngine.decideNextPrompt(
                satisfiedState,
                happyPostOpContext.copy(isAppStart = true)
            )
        )
        assertNull(
            SmartPromptDecisionEngine.decideNextPrompt(
                satisfiedState,
                happyPostOpContext.copy(completedValueOpThisSession = false)
            )
        )
        // Never fires twice in the same session
        assertNull(
            SmartPromptDecisionEngine.decideNextPrompt(
                satisfiedState,
                happyPostOpContext.copy(shownAutoPromptThisSession = true)
            )
        )
        // Enforces 14-day global cooldown across all prompts
        assertNull(
            SmartPromptDecisionEngine.decideNextPrompt(
                satisfiedState.copy(lastAnyAutoPromptAtMs = day12 - TimeUnit.DAYS.toMillis(10)),
                happyPostOpContext
            )
        )
        // Blocks Rate & Share on session error or quota friction
        assertNull(
            SmartPromptDecisionEngine.decideNextPrompt(
                satisfiedState,
                happyPostOpContext.copy(hadErrorInSession = true)
            )
        )
        assertNull(
            SmartPromptDecisionEngine.decideNextPrompt(
                satisfiedState,
                happyPostOpContext.copy(hadQuotaFrictionInSession = true)
            )
        )

        // Happy user gets RATE first
        assertEquals(
            AutoSuggestionType.RATE,
            SmartPromptDecisionEngine.decideNextPrompt(satisfiedState, happyPostOpContext)
        )

        // After rating (or opting out / 2 dismissals), established user gets SHARE
        val ratedState = satisfiedState.copy(hasRatedApp = true)
        assertEquals(
            AutoSuggestionType.SHARE,
            SmartPromptDecisionEngine.decideNextPrompt(ratedState, happyPostOpContext)
        )
        assertNull(
            SmartPromptDecisionEngine.decideNextPrompt(
                ratedState.copy(shareDismissCount = SmartPromptDecisionEngine.MAX_LIFETIME_DISMISSALS),
                happyPostOpContext
            )
        )

        // Newer available version takes priority over Rate/Share, unless that version was dismissed
        val updateAvailable = satisfiedState.copy(availableUpdateVersionCode = 2)
        assertEquals(
            AutoSuggestionType.UPDATE,
            SmartPromptDecisionEngine.decideNextPrompt(updateAvailable, happyPostOpContext)
        )
        assertEquals(
            AutoSuggestionType.RATE,
            SmartPromptDecisionEngine.decideNextPrompt(
                updateAvailable.copy(dismissedUpdateVersionCode = 2),
                happyPostOpContext
            )
        )
    }

    @Test
    fun `app event tracker records positive moments errors friction and prompt exposure`() {
        val tracker = AppEventTracker()
        tracker.log(AppEventType.APP_LAUNCH, nowMs = 1_000L)
        assertEquals(1, tracker.session.value.totalSessionEvents)
        assertEquals(0, tracker.session.value.sessionPositiveOps)
        assertFalse(tracker.session.value.hadErrorInSession)

        tracker.log(AppEventType.MENU_SCAN_SUCCESS, detail = "Tokyo Diner", nowMs = 2_000L)
        assertEquals(1, tracker.session.value.sessionPositiveOps)

        tracker.log(AppEventType.MENU_SCAN_ERROR, detail = "timeout", nowMs = 3_000L)
        assertTrue(tracker.session.value.hadErrorInSession)

        tracker.markQuotaFrictionInSession()
        assertTrue(tracker.session.value.hadQuotaFrictionInSession)

        tracker.log(AppEventType.PROMPT_SHOWN_RATE, nowMs = 4_000L)
        assertTrue(tracker.session.value.shownAutoPromptInSession)
        assertEquals(4, tracker.session.value.totalSessionEvents)
        assertEquals(AppEventType.PROMPT_SHOWN_RATE, tracker.session.value.recentEvents.first().type)
    }

    @Test
    fun `lifestyle caution labels use natural culinary wording and custom allergens localize across 7 languages`() {
        val brothDish = DishItem(
            id = "d_broth",
            menuId = "m_1",
            localName = "Vegetable Soup",
            englishName = "House Vegetable Soup",
            pronunciation = "house vegetable soup",
            category = "Starters",
            price = "$8",
            culturalExplanation = "Seasonal root vegetables simmered in rich house broth.",
            referenceVisualDescription = "Warm clear soup bowl",
            hiddenIngredients = listOf("Slow-simmered broth"),
            allergenTags = emptyList(),
            spiceLevel = 0,
            orderPhraseLocal = "Vegetable Soup",
            orderPhrasePhonetic = "Vegetable Soup"
        )
        val veganEval = brothDish.evaluateSafety(setOf(DietaryRestriction.VEGAN))
        assertEquals(SafetyStatus.CAUTION, veganEval.status)
        assertFalse(veganEval.note.contains("possible vegan", ignoreCase = true))
        assertTrue(veganEval.note.contains("animal broth", ignoreCase = true))

        assertTrue(localizedCustomAllergensPhrase("th-TH", setOf("Sesame"))!!.contains("Sesame"))
        assertTrue(localizedCustomAllergensPhrase("ko-KR", setOf("Cilantro"))!!.contains("Cilantro"))
        assertTrue(localizedCustomAllergensPhrase("it-IT", setOf("Garlic"))!!.contains("senza: Garlic"))
    }
}


