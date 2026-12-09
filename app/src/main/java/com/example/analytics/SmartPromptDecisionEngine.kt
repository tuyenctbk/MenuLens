package com.example.analytics

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.concurrent.TimeUnit

enum class AutoSuggestionType {
    UPDATE,
    RATE,
    SHARE
}

/**
 * Persisted cross-session state for ultra-low-frequency auto-prompt arbitration.
 */
data class PromptTrackingState(
    val firstInstallAtMs: Long = 0L,
    val appLaunchCount: Int = 0,
    val successfulValueOps: Int = 0,
    val totalEventsLogged: Int = 0,
    val lastAnyAutoPromptAtMs: Long = 0L,
    val hasRatedApp: Boolean = false,
    val rateDismissCount: Int = 0,
    val rateOptedOut: Boolean = false,
    val lastRatePromptAtMs: Long = 0L,
    val hasSharedApp: Boolean = false,
    val shareDismissCount: Int = 0,
    val shareOptedOut: Boolean = false,
    val lastSharePromptAtMs: Long = 0L,
    val availableUpdateVersionCode: Int = 0,
    val dismissedUpdateVersionCode: Int = 0,
    val lastUpdatePromptAtMs: Long = 0L
)

data class PromptEvaluationContext(
    val isAppStart: Boolean,
    val completedValueOpThisSession: Boolean,
    val hadErrorInSession: Boolean,
    val hadQuotaFrictionInSession: Boolean,
    val shownAutoPromptThisSession: Boolean,
    val currentVersionCode: Int,
    val nowMs: Long = System.currentTimeMillis()
)

/**
 * Anti-fatigue algorithm that selects the single best moment to show Update, Rate, or Share prompts
 * while strictly minimizing frequency:
 * 1. NEVER fires at app start or before the user completes a positive core task in the current session.
 * 2. NEVER fires more than once per session or more than once every 14 days globally across all prompt types.
 * 3. Suppresses Rate & Share if the user experienced any error or quota friction in the current session.
 * 4. Permanently respects opt-outs, completed actions, and caps lifetime dismissals at 2.
 */
object SmartPromptDecisionEngine {
    // Minimized global & per-prompt cooldowns
    const val GLOBAL_COOLDOWN_DAYS = 14L
    const val RATE_MIN_INSTALL_DAYS = 5L
    const val RATE_MIN_LAUNCHES = 4
    const val RATE_MIN_VALUE_OPS = 5
    const val RATE_COOLDOWN_DAYS = 60L
    const val SHARE_MIN_INSTALL_DAYS = 10L
    const val SHARE_MIN_LAUNCHES = 6
    const val SHARE_MIN_VALUE_OPS = 8
    const val SHARE_COOLDOWN_DAYS = 45L
    const val UPDATE_MIN_LAUNCHES = 3
    const val UPDATE_COOLDOWN_DAYS = 14L
    const val MAX_LIFETIME_DISMISSALS = 2

    fun decideNextPrompt(
        state: PromptTrackingState,
        context: PromptEvaluationContext
    ): AutoSuggestionType? {
        // Hard Guard 1: Never interrupt on app start or cold launch
        if (context.isAppStart) return null
        // Hard Guard 2: Max 1 auto-prompt per session
        if (context.shownAutoPromptThisSession) return null
        // Hard Guard 3: Must occur right after a verified value-realization moment
        if (!context.completedValueOpThisSession) return null
        // Hard Guard 4: Strict 14-day global cooldown across ALL prompt types
        if (isWithinCooldown(state.lastAnyAutoPromptAtMs, GLOBAL_COOLDOWN_DAYS, context.nowMs)) {
            return null
        }

        // Priority 1: App Update (only if a genuinely newer version code is known & not dismissed)
        if (shouldSuggestUpdate(state, context)) {
            return AutoSuggestionType.UPDATE
        }

        // Hard Guard 5: Never ask to Rate or Share after an error or quota friction in this session
        if (context.hadErrorInSession || context.hadQuotaFrictionInSession) {
            return null
        }

        // Priority 2: Rate App (after verified repeat satisfaction)
        if (shouldSuggestRate(state, context.nowMs)) {
            return AutoSuggestionType.RATE
        }

        // Priority 3: Share App (for established, satisfied repeat users)
        if (shouldSuggestShare(state, context.nowMs)) {
            return AutoSuggestionType.SHARE
        }

        return null
    }

    private fun shouldSuggestUpdate(
        state: PromptTrackingState,
        context: PromptEvaluationContext
    ): Boolean {
        val remoteVersion = state.availableUpdateVersionCode
        if (remoteVersion <= context.currentVersionCode) return false
        if (state.dismissedUpdateVersionCode >= remoteVersion) return false
        if (state.appLaunchCount < UPDATE_MIN_LAUNCHES) return false
        if (isWithinCooldown(state.lastUpdatePromptAtMs, UPDATE_COOLDOWN_DAYS, context.nowMs)) return false
        return true
    }

    private fun shouldSuggestRate(state: PromptTrackingState, nowMs: Long): Boolean {
        if (state.hasRatedApp || state.rateOptedOut) return false
        if (state.rateDismissCount >= MAX_LIFETIME_DISMISSALS) return false
        if (state.firstInstallAtMs <= 0L) return false
        if (daysSince(state.firstInstallAtMs, nowMs) < RATE_MIN_INSTALL_DAYS) return false
        if (state.appLaunchCount < RATE_MIN_LAUNCHES) return false
        if (state.successfulValueOps < RATE_MIN_VALUE_OPS) return false
        if (isWithinCooldown(state.lastRatePromptAtMs, RATE_COOLDOWN_DAYS, nowMs)) return false
        return true
    }

    private fun shouldSuggestShare(state: PromptTrackingState, nowMs: Long): Boolean {
        if (state.hasSharedApp || state.shareOptedOut) return false
        if (state.shareDismissCount >= MAX_LIFETIME_DISMISSALS) return false
        if (state.firstInstallAtMs <= 0L) return false
        if (daysSince(state.firstInstallAtMs, nowMs) < SHARE_MIN_INSTALL_DAYS) return false
        if (state.appLaunchCount < SHARE_MIN_LAUNCHES) return false
        if (state.successfulValueOps < SHARE_MIN_VALUE_OPS) return false
        if (isWithinCooldown(state.lastSharePromptAtMs, SHARE_COOLDOWN_DAYS, nowMs)) return false
        return true
    }

    private fun daysSince(timestampMs: Long, nowMs: Long): Long {
        if (timestampMs <= 0L || nowMs <= timestampMs) return 0L
        return TimeUnit.MILLISECONDS.toDays(nowMs - timestampMs)
    }

    private fun isWithinCooldown(lastAtMs: Long, cooldownDays: Long, nowMs: Long): Boolean {
        if (lastAtMs <= 0L) return false
        val elapsedMs = (nowMs - lastAtMs).coerceAtLeast(0L)
        return elapsedMs < TimeUnit.DAYS.toMillis(cooldownDays)
    }
}

object StoreActionLauncher {
    private const val PACKAGE_NAME = "com.soloprono.menulens"

    fun openPlayStoreListing(context: Context) {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$PACKAGE_NAME")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$PACKAGE_NAME")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun shareApp(context: Context, shareMessage: String, chooserTitle: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareMessage)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}
