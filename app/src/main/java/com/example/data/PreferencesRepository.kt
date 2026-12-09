package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ai.AiModelConfig
import com.example.ai.ByokKeyVault
import com.example.analytics.AutoSuggestionType
import com.example.analytics.PromptTrackingState
import com.example.donation.EngagementState
import com.example.model.DietaryProfile
import com.example.model.DietaryRestriction
import com.example.model.QuotaState
import com.example.model.ResilienceTestMode
import com.example.model.TripPassTier
import com.example.model.currentLocalDateIso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private val Context.menuLensDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "menu_lens_preferences"
)

class PreferencesRepository(private val context: Context) {

    private val byokVault = ByokKeyVault(context)
    private val byokVersion = MutableStateFlow(0)

    private object Keys {
        val DIETARY_RESTRICTIONS = stringSetPreferencesKey("dietary_restrictions")
        val CUSTOM_ALLERGENS = stringSetPreferencesKey("custom_allergens")
        val STRICT_HIDDEN_ALERTS = booleanPreferencesKey("strict_hidden_alerts")
        val PRIORITIZE_SAFE_DISHES = booleanPreferencesKey("prioritize_safe_dishes")
        val PASS_TIER = stringPreferencesKey("pass_tier")
        val DEEP_SCANS_USED = intPreferencesKey("deep_scans_used")
        val BONUS_SCANS = intPreferencesKey("bonus_scans")
        val GRACE_SCANS_USED = intPreferencesKey("grace_scans_used")
        val BONUS_GRACE_CREDITS = intPreferencesKey("bonus_grace_credits")
        val GRACE_CLAIMED_TODAY = booleanPreferencesKey("grace_claimed_today")
        val ECO_LITE_MODE = booleanPreferencesKey("eco_lite_mode")
        val PERIOD_DATE_ISO = stringPreferencesKey("period_date_iso")
        val VISION_USED_TODAY = intPreferencesKey("vision_used_today")
        val SOMMELIER_USED_TODAY = intPreferencesKey("sommelier_used_today")
        val OFFLINE_MENUS_TODAY = intPreferencesKey("offline_menus_today")
        val WAITER_CARDS_TODAY = intPreferencesKey("waiter_cards_today")
        val FALLBACK_CASCADE_COUNT = intPreferencesKey("fallback_cascade_count")
        val RESILIENCE_MODE = stringPreferencesKey("resilience_mode")

        // Smart donation engagement & satisfaction metrics
        val FIRST_INSTALL_AT_MS = longPreferencesKey("first_install_at_ms")
        val APP_LAUNCH_COUNT = intPreferencesKey("app_launch_count")
        val SUCCESSFUL_CORE_OPS = intPreferencesKey("successful_core_ops")
        val LAST_BANNER_DISMISSED_AT_MS = longPreferencesKey("last_banner_dismissed_at_ms")
        val LAST_AUTO_PROMPT_AT_MS = longPreferencesKey("last_auto_prompt_at_ms")
        val AUTO_PROMPT_SHOWN_COUNT = intPreferencesKey("auto_prompt_shown_count")
        val DONATION_OPTED_OUT = booleanPreferencesKey("donation_opted_out")
        val LAST_MILESTONE_SHOWN = intPreferencesKey("last_milestone_shown")
        val IS_ACTIVE_SUPPORTER = booleanPreferencesKey("is_active_supporter")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

        // Event tracking & low-frequency auto-suggestion state (Update / Rate / Share)
        val TOTAL_EVENTS_LOGGED = intPreferencesKey("total_events_logged")
        val LAST_ANY_AUTO_PROMPT_AT_MS = longPreferencesKey("last_any_auto_prompt_at_ms")
        val HAS_RATED_APP = booleanPreferencesKey("has_rated_app")
        val RATE_DISMISS_COUNT = intPreferencesKey("rate_dismiss_count")
        val RATE_OPTED_OUT = booleanPreferencesKey("rate_opted_out")
        val LAST_RATE_PROMPT_AT_MS = longPreferencesKey("last_rate_prompt_at_ms")
        val HAS_SHARED_APP = booleanPreferencesKey("has_shared_app")
        val SHARE_DISMISS_COUNT = intPreferencesKey("share_dismiss_count")
        val SHARE_OPTED_OUT = booleanPreferencesKey("share_opted_out")
        val LAST_SHARE_PROMPT_AT_MS = longPreferencesKey("last_share_prompt_at_ms")
        val AVAILABLE_UPDATE_VERSION_CODE = intPreferencesKey("available_update_version_code")
        val DISMISSED_UPDATE_VERSION_CODE = intPreferencesKey("dismissed_update_version_code")
        val LAST_UPDATE_PROMPT_AT_MS = longPreferencesKey("last_update_prompt_at_ms")
    }

    val dietaryRestrictions: Flow<Set<DietaryRestriction>> =
        context.menuLensDataStore.data.map { prefs ->
            val saved = prefs[Keys.DIETARY_RESTRICTIONS] ?: emptySet()
            saved.mapNotNull { DietaryRestriction.fromId(it) }.toSet()
        }

    val dietaryProfile: Flow<DietaryProfile> =
        context.menuLensDataStore.data.map { prefs ->
            val saved = prefs[Keys.DIETARY_RESTRICTIONS] ?: emptySet()
            DietaryProfile(
                restrictions = saved.mapNotNull { DietaryRestriction.fromId(it) }.toSet(),
                customAllergens = prefs[Keys.CUSTOM_ALLERGENS] ?: emptySet(),
                strictHiddenAlerts = prefs[Keys.STRICT_HIDDEN_ALERTS] ?: true,
                prioritizeSafeDishes = prefs[Keys.PRIORITIZE_SAFE_DISHES] ?: false
            )
        }

    val hasCompletedOnboarding: Flow<Boolean> =
        context.menuLensDataStore.data.map { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] ?: false
        }

    val quotaState: Flow<QuotaState> =
        combine(context.menuLensDataStore.data, byokVersion) { prefs, _ ->
            val todayIso = currentLocalDateIso()
            val storedIso = prefs[Keys.PERIOD_DATE_ISO] ?: todayIso
            val rolledOver = storedIso != todayIso
            val tier = TripPassTier.fromId(prefs[Keys.PASS_TIER] ?: TripPassTier.FREE_EXPLORER.id)
            val effectiveUsed = if (rolledOver && tier == TripPassTier.FREE_EXPLORER) {
                0
            } else {
                prefs[Keys.DEEP_SCANS_USED] ?: 0
            }
            QuotaState(
                passTier = tier,
                deepScansUsed = effectiveUsed,
                bonusScans = prefs[Keys.BONUS_SCANS] ?: 0,
                graceScansUsed = if (rolledOver) 0 else (prefs[Keys.GRACE_SCANS_USED] ?: 0),
                bonusGraceCredits = if (rolledOver) 0 else (prefs[Keys.BONUS_GRACE_CREDITS] ?: 0),
                graceClaimedToday = if (rolledOver) false else (prefs[Keys.GRACE_CLAIMED_TODAY] ?: false),
                ecoLiteMode = prefs[Keys.ECO_LITE_MODE] ?: false,
                periodDateIso = todayIso,
                visionUsedToday = if (rolledOver) 0 else (prefs[Keys.VISION_USED_TODAY] ?: 0),
                sommelierUsedToday = if (rolledOver) 0 else (prefs[Keys.SOMMELIER_USED_TODAY] ?: 0),
                offlineMenusToday = if (rolledOver) 0 else (prefs[Keys.OFFLINE_MENUS_TODAY] ?: 0),
                waiterCardsToday = if (rolledOver) 0 else (prefs[Keys.WAITER_CARDS_TODAY] ?: 0),
                fallbackCascadeCount = prefs[Keys.FALLBACK_CASCADE_COUNT] ?: 0,
                hasByokKey = byokVault.hasSavedKey(),
                byokKeyHint = byokVault.getMaskedHint(),
                resilienceMode = ResilienceTestMode.fromId(
                    prefs[Keys.RESILIENCE_MODE] ?: ResilienceTestMode.LIVE_AI.id
                )
            )
        }

    val engagementState: Flow<EngagementState> =
        context.menuLensDataStore.data.map { prefs ->
            EngagementState(
                firstInstallAtMs = prefs[Keys.FIRST_INSTALL_AT_MS] ?: 0L,
                appLaunchCount = prefs[Keys.APP_LAUNCH_COUNT] ?: 0,
                successfulCoreOps = prefs[Keys.SUCCESSFUL_CORE_OPS] ?: 0,
                lastBannerDismissedAtMs = prefs[Keys.LAST_BANNER_DISMISSED_AT_MS] ?: 0L,
                lastAutoPromptAtMs = prefs[Keys.LAST_AUTO_PROMPT_AT_MS] ?: 0L,
                autoPromptShownCount = prefs[Keys.AUTO_PROMPT_SHOWN_COUNT] ?: 0,
                donationOptedOut = prefs[Keys.DONATION_OPTED_OUT] ?: false,
                lastMilestoneShown = prefs[Keys.LAST_MILESTONE_SHOWN] ?: 0,
                isActiveSupporter = prefs[Keys.IS_ACTIVE_SUPPORTER] ?: false
            )
        }

    val promptTrackingState: Flow<PromptTrackingState> =
        context.menuLensDataStore.data.map { prefs ->
            PromptTrackingState(
                firstInstallAtMs = prefs[Keys.FIRST_INSTALL_AT_MS] ?: 0L,
                appLaunchCount = prefs[Keys.APP_LAUNCH_COUNT] ?: 0,
                successfulValueOps = prefs[Keys.SUCCESSFUL_CORE_OPS] ?: 0,
                totalEventsLogged = prefs[Keys.TOTAL_EVENTS_LOGGED] ?: 0,
                lastAnyAutoPromptAtMs = prefs[Keys.LAST_ANY_AUTO_PROMPT_AT_MS] ?: 0L,
                hasRatedApp = prefs[Keys.HAS_RATED_APP] ?: false,
                rateDismissCount = prefs[Keys.RATE_DISMISS_COUNT] ?: 0,
                rateOptedOut = prefs[Keys.RATE_OPTED_OUT] ?: false,
                lastRatePromptAtMs = prefs[Keys.LAST_RATE_PROMPT_AT_MS] ?: 0L,
                hasSharedApp = prefs[Keys.HAS_SHARED_APP] ?: false,
                shareDismissCount = prefs[Keys.SHARE_DISMISS_COUNT] ?: 0,
                shareOptedOut = prefs[Keys.SHARE_OPTED_OUT] ?: false,
                lastSharePromptAtMs = prefs[Keys.LAST_SHARE_PROMPT_AT_MS] ?: 0L,
                availableUpdateVersionCode = prefs[Keys.AVAILABLE_UPDATE_VERSION_CODE] ?: 0,
                dismissedUpdateVersionCode = prefs[Keys.DISMISSED_UPDATE_VERSION_CODE] ?: 0,
                lastUpdatePromptAtMs = prefs[Keys.LAST_UPDATE_PROMPT_AT_MS] ?: 0L
            )
        }

    private fun applyDailyRolloverIfNeeded(prefs: MutablePreferences, todayIso: String = currentLocalDateIso()) {
        val stored = prefs[Keys.PERIOD_DATE_ISO]
        if (stored == null) {
            prefs[Keys.PERIOD_DATE_ISO] = todayIso
            return
        }
        if (stored != todayIso) {
            prefs[Keys.PERIOD_DATE_ISO] = todayIso
            val tier = TripPassTier.fromId(prefs[Keys.PASS_TIER] ?: TripPassTier.FREE_EXPLORER.id)
            if (tier == TripPassTier.FREE_EXPLORER) {
                prefs[Keys.DEEP_SCANS_USED] = 0
            }
            prefs[Keys.GRACE_SCANS_USED] = 0
            prefs[Keys.BONUS_GRACE_CREDITS] = 0
            prefs[Keys.GRACE_CLAIMED_TODAY] = false
            prefs[Keys.VISION_USED_TODAY] = 0
            prefs[Keys.SOMMELIER_USED_TODAY] = 0
            prefs[Keys.OFFLINE_MENUS_TODAY] = 0
            prefs[Keys.WAITER_CARDS_TODAY] = 0
            // Preserve ecoLiteMode, passTier, bonusScans, and BYOK key
        }
    }

    fun readByokKey(): String? = byokVault.loadKey()

    fun saveByokKey(rawKey: String): Boolean {
        val ok = byokVault.saveKey(rawKey)
        if (ok) byokVersion.value += 1
        return ok
    }

    fun clearByokKey() {
        byokVault.clearKey()
        byokVersion.value += 1
    }

    suspend fun ensureDailyRollover() {
        context.menuLensDataStore.edit { prefs ->
            applyDailyRolloverIfNeeded(prefs)
        }
    }

    suspend fun toggleDietaryRestriction(restriction: DietaryRestriction) {
        context.menuLensDataStore.edit { prefs ->
            val current = prefs[Keys.DIETARY_RESTRICTIONS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(restriction.id)) {
                current.remove(restriction.id)
            }
            prefs[Keys.DIETARY_RESTRICTIONS] = current
        }
    }

    suspend fun addCustomAllergen(rawTerm: String): Boolean {
        val cleaned = rawTerm.trim().replace(Regex("\\s+"), " ")
        if (cleaned.length < 2 || cleaned.length > 32) return false
        var added = false
        context.menuLensDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_ALLERGENS]?.toMutableSet() ?: mutableSetOf()
            val alreadyExists = current.any { it.equals(cleaned, ignoreCase = true) }
            if (!alreadyExists && current.size < 12) {
                current.add(cleaned)
                prefs[Keys.CUSTOM_ALLERGENS] = current
                added = true
            }
        }
        return added
    }

    suspend fun removeCustomAllergen(term: String) {
        context.menuLensDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_ALLERGENS]?.toMutableSet() ?: return@edit
            current.removeAll { it.equals(term, ignoreCase = true) }
            prefs[Keys.CUSTOM_ALLERGENS] = current
        }
    }

    suspend fun setStrictHiddenAlerts(enabled: Boolean) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.STRICT_HIDDEN_ALERTS] = enabled
        }
    }

    suspend fun setPrioritizeSafeDishes(enabled: Boolean) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.PRIORITIZE_SAFE_DISHES] = enabled
        }
    }

    suspend fun clearAllDietaryPreferences() {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.DIETARY_RESTRICTIONS] = emptySet()
            prefs[Keys.CUSTOM_ALLERGENS] = emptySet()
        }
    }

    suspend fun recordDeepScanUsage(usedGraceBuffer: Boolean, usedFallbackCascade: Boolean = false) {
        context.menuLensDataStore.edit { prefs ->
            applyDailyRolloverIfNeeded(prefs)
            if (usedGraceBuffer) {
                prefs[Keys.GRACE_SCANS_USED] = (prefs[Keys.GRACE_SCANS_USED] ?: 0) + 1
            } else {
                prefs[Keys.DEEP_SCANS_USED] = (prefs[Keys.DEEP_SCANS_USED] ?: 0) + 1
            }
            prefs[Keys.VISION_USED_TODAY] = (prefs[Keys.VISION_USED_TODAY] ?: 0) + 1
            if (usedFallbackCascade) {
                prefs[Keys.FALLBACK_CASCADE_COUNT] = (prefs[Keys.FALLBACK_CASCADE_COUNT] ?: 0) + 1
            }
        }
    }

    /**
     * Atomic refund helper (Playbook Section 1B) in case an AI call fails or times out after charging.
     */
    suspend fun refundScanCredit(wasGraceBuffer: Boolean) {
        context.menuLensDataStore.edit { prefs ->
            applyDailyRolloverIfNeeded(prefs)
            if (wasGraceBuffer) {
                val cur = prefs[Keys.GRACE_SCANS_USED] ?: 0
                if (cur > 0) prefs[Keys.GRACE_SCANS_USED] = cur - 1
            } else {
                val cur = prefs[Keys.DEEP_SCANS_USED] ?: 0
                if (cur > 0) prefs[Keys.DEEP_SCANS_USED] = cur - 1
            }
        }
    }

    suspend fun recordSommelierUsage(consumedCloudQuota: Boolean, usedGraceBuffer: Boolean) {
        context.menuLensDataStore.edit { prefs ->
            applyDailyRolloverIfNeeded(prefs)
            prefs[Keys.SOMMELIER_USED_TODAY] = (prefs[Keys.SOMMELIER_USED_TODAY] ?: 0) + 1
            if (consumedCloudQuota) {
                if (usedGraceBuffer) {
                    prefs[Keys.GRACE_SCANS_USED] = (prefs[Keys.GRACE_SCANS_USED] ?: 0) + 1
                } else {
                    prefs[Keys.DEEP_SCANS_USED] = (prefs[Keys.DEEP_SCANS_USED] ?: 0) + 1
                }
            }
        }
    }

    suspend fun recordOfflineMenuDecoded() {
        context.menuLensDataStore.edit { prefs ->
            applyDailyRolloverIfNeeded(prefs)
            prefs[Keys.OFFLINE_MENUS_TODAY] = (prefs[Keys.OFFLINE_MENUS_TODAY] ?: 0) + 1
        }
    }

    suspend fun recordWaiterCardUsed() {
        context.menuLensDataStore.edit { prefs ->
            applyDailyRolloverIfNeeded(prefs)
            prefs[Keys.WAITER_CARDS_TODAY] = (prefs[Keys.WAITER_CARDS_TODAY] ?: 0) + 1
        }
    }

    suspend fun setEcoLiteMode(enabled: Boolean) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.ECO_LITE_MODE] = enabled
        }
    }

    /**
     * Playbook Stage 2 Suggestion 1: Claim one-time daily +3 Free Grace Credits.
     */
    suspend fun claimDailyGraceCredits(): Boolean {
        var granted = false
        context.menuLensDataStore.edit { prefs ->
            applyDailyRolloverIfNeeded(prefs)
            val claimed = prefs[Keys.GRACE_CLAIMED_TODAY] ?: false
            if (!claimed) {
                prefs[Keys.GRACE_CLAIMED_TODAY] = true
                prefs[Keys.BONUS_GRACE_CREDITS] =
                    (prefs[Keys.BONUS_GRACE_CREDITS] ?: 0) + AiModelConfig.DAILY_GRACE_CLAIM_AMOUNT
                granted = true
            }
        }
        return granted
    }

    suspend fun activatePass(tier: TripPassTier) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.PASS_TIER] = tier.id
            prefs[Keys.DEEP_SCANS_USED] = 0
            prefs[Keys.GRACE_SCANS_USED] = 0
        }
    }

    suspend fun addTopUpScans(extraScans: Int = 10) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.BONUS_SCANS] = (prefs[Keys.BONUS_SCANS] ?: 0) + extraScans
            prefs[Keys.GRACE_SCANS_USED] = 0
        }
    }

    suspend fun setResilienceTestMode(mode: ResilienceTestMode) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.RESILIENCE_MODE] = mode.id
        }
    }

    suspend fun simulateExhaustedUserPass() {
        context.menuLensDataStore.edit { prefs ->
            applyDailyRolloverIfNeeded(prefs)
            val tier = TripPassTier.fromId(prefs[Keys.PASS_TIER] ?: TripPassTier.FREE_EXPLORER.id)
            val bonus = prefs[Keys.BONUS_SCANS] ?: 0
            val bonusGrace = prefs[Keys.BONUS_GRACE_CREDITS] ?: 0
            prefs[Keys.DEEP_SCANS_USED] = tier.totalDeepScans + bonus
            prefs[Keys.GRACE_SCANS_USED] = tier.graceBufferScans + bonusGrace
        }
    }

    suspend fun recordAppLaunch(nowMs: Long = System.currentTimeMillis()) {
        context.menuLensDataStore.edit { prefs ->
            applyDailyRolloverIfNeeded(prefs, currentLocalDateIso(nowMs))
            if ((prefs[Keys.FIRST_INSTALL_AT_MS] ?: 0L) == 0L) {
                prefs[Keys.FIRST_INSTALL_AT_MS] = nowMs
            }
            prefs[Keys.APP_LAUNCH_COUNT] = (prefs[Keys.APP_LAUNCH_COUNT] ?: 0) + 1
        }
    }

    suspend fun incrementSuccessfulCoreOp(): Int {
        var newTotal = 0
        context.menuLensDataStore.edit { prefs ->
            newTotal = (prefs[Keys.SUCCESSFUL_CORE_OPS] ?: 0) + 1
            prefs[Keys.SUCCESSFUL_CORE_OPS] = newTotal
        }
        return newTotal
    }

    suspend fun dismissHomeBanner(nowMs: Long = System.currentTimeMillis()) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.LAST_BANNER_DISMISSED_AT_MS] = nowMs
        }
    }

    suspend fun recordAutoPromptShown(nowMs: Long = System.currentTimeMillis()) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.LAST_AUTO_PROMPT_AT_MS] = nowMs
            prefs[Keys.LAST_ANY_AUTO_PROMPT_AT_MS] = nowMs
            prefs[Keys.AUTO_PROMPT_SHOWN_COUNT] = (prefs[Keys.AUTO_PROMPT_SHOWN_COUNT] ?: 0) + 1
        }
    }

    suspend fun optOutDonationPrompts() {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.DONATION_OPTED_OUT] = true
        }
    }

    suspend fun recordMilestoneShown(milestone: Int, nowMs: Long = System.currentTimeMillis()) {
        context.menuLensDataStore.edit { prefs ->
            val current = prefs[Keys.LAST_MILESTONE_SHOWN] ?: 0
            if (milestone > current) {
                prefs[Keys.LAST_MILESTONE_SHOWN] = milestone
            }
            prefs[Keys.LAST_ANY_AUTO_PROMPT_AT_MS] = nowMs
        }
    }

    suspend fun markActiveSupporter(isSupporter: Boolean = true) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.IS_ACTIVE_SUPPORTER] = isSupporter
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun incrementLoggedEventCount() {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.TOTAL_EVENTS_LOGGED] = (prefs[Keys.TOTAL_EVENTS_LOGGED] ?: 0) + 1
        }
    }

    suspend fun recordSuggestionPromptShown(
        type: AutoSuggestionType,
        nowMs: Long = System.currentTimeMillis()
    ) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.LAST_ANY_AUTO_PROMPT_AT_MS] = nowMs
            when (type) {
                AutoSuggestionType.RATE -> prefs[Keys.LAST_RATE_PROMPT_AT_MS] = nowMs
                AutoSuggestionType.SHARE -> prefs[Keys.LAST_SHARE_PROMPT_AT_MS] = nowMs
                AutoSuggestionType.UPDATE -> prefs[Keys.LAST_UPDATE_PROMPT_AT_MS] = nowMs
            }
        }
    }

    suspend fun recordRateAccepted() {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.HAS_RATED_APP] = true
        }
    }

    suspend fun recordRateDismissed(optOut: Boolean, nowMs: Long = System.currentTimeMillis()) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.LAST_RATE_PROMPT_AT_MS] = nowMs
            prefs[Keys.LAST_ANY_AUTO_PROMPT_AT_MS] = nowMs
            prefs[Keys.RATE_DISMISS_COUNT] = (prefs[Keys.RATE_DISMISS_COUNT] ?: 0) + 1
            if (optOut) {
                prefs[Keys.RATE_OPTED_OUT] = true
            }
        }
    }

    suspend fun recordShareAccepted() {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.HAS_SHARED_APP] = true
        }
    }

    suspend fun recordShareDismissed(optOut: Boolean, nowMs: Long = System.currentTimeMillis()) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.LAST_SHARE_PROMPT_AT_MS] = nowMs
            prefs[Keys.LAST_ANY_AUTO_PROMPT_AT_MS] = nowMs
            prefs[Keys.SHARE_DISMISS_COUNT] = (prefs[Keys.SHARE_DISMISS_COUNT] ?: 0) + 1
            if (optOut) {
                prefs[Keys.SHARE_OPTED_OUT] = true
            }
        }
    }

    suspend fun recordUpdateDismissed(
        versionCode: Int,
        permanent: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.LAST_UPDATE_PROMPT_AT_MS] = nowMs
            prefs[Keys.LAST_ANY_AUTO_PROMPT_AT_MS] = nowMs
            if (permanent && versionCode > 0) {
                prefs[Keys.DISMISSED_UPDATE_VERSION_CODE] = versionCode
            }
        }
    }

    suspend fun setAvailableUpdateVersionCode(versionCode: Int) {
        context.menuLensDataStore.edit { prefs ->
            prefs[Keys.AVAILABLE_UPDATE_VERSION_CODE] = versionCode
        }
    }
}
