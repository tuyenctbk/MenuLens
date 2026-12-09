package com.example.donation

import java.util.concurrent.TimeUnit

object DonationConfig {
    const val PAYPAL_USERNAME = "tuyenctbk"
    const val KOFI_USERNAME = "tuyenctbk"
    const val KOFI_URL = "https://ko-fi.com/$KOFI_USERNAME"

    fun buildPayPalUrl(amountUsd: String?): String {
        val sanitized = amountUsd?.trim()?.replace("$", "")
            ?.filter { it.isDigit() || it == '.' }
            ?.takeIf { it.toDoubleOrNull()?.let { v -> v > 0.0 } == true }
        return if (sanitized != null) {
            "https://paypal.me/$PAYPAL_USERNAME/${sanitized}USD"
        } else {
            "https://paypal.me/$PAYPAL_USERNAME"
        }
    }
}

enum class DonationChannel(val label: String) {
    PAYPAL_QR("PayPal & QR"),
    KOFI("Ko-fi"),
    GOOGLE_PLAY("Google Play")
}

enum class DonationTier(
    val id: String,
    val label: String,
    val amountUsd: String?,
    val playProductId: String,
    val description: String
) {
    COFFEE_3("tip_3", "$3", "3", "menulens_tip_coffee_3", "Buy a street-side coffee"),
    MEAL_5("tip_5", "$5", "5", "menulens_tip_meal_5", "Sponsor a warm noodle bowl"),
    PATRON_10("tip_10", "$10", "10", "menulens_tip_patron_10", "Fuel offline packs & AI"),
    ANY_AMOUNT("tip_any", "Any Amount", null, "menulens_tip_coffee_3", "Choose your own amount")
}

data class EngagementState(
    val firstInstallAtMs: Long = 0L,
    val appLaunchCount: Int = 0,
    val successfulCoreOps: Int = 0,
    val lastBannerDismissedAtMs: Long = 0L,
    val lastAutoPromptAtMs: Long = 0L,
    val autoPromptShownCount: Int = 0,
    val donationOptedOut: Boolean = false,
    val lastMilestoneShown: Int = 0,
    val isActiveSupporter: Boolean = false
) {
    fun daysSinceInstall(nowMs: Long): Long {
        if (firstInstallAtMs <= 0L || nowMs <= firstInstallAtMs) return 0L
        return TimeUnit.MILLISECONDS.toDays(nowMs - firstInstallAtMs)
    }

    /**
     * Compact Home Screen Banner:
     * Never appears on cold app start (requires completedOpThisSession == true),
     * and only after 3+ successful operations, 3+ app launches, and 2+ days since install.
     * Dismissing via "X" silences it for 14 days. Permanently hidden for Active Supporters or opt-outs.
     */
    fun shouldShowHomeCompactBanner(
        nowMs: Long,
        completedOpThisSession: Boolean = true
    ): Boolean {
        if (isActiveSupporter || donationOptedOut) return false
        if (!completedOpThisSession) return false
        if (daysSinceInstall(nowMs) < MIN_DAYS_FOR_BANNER) return false
        if (appLaunchCount < MIN_LAUNCHES_FOR_BANNER) return false
        if (successfulCoreOps < MIN_OPS_FOR_BANNER) return false
        if (lastBannerDismissedAtMs > 0L && (nowMs - lastBannerDismissedAtMs) < BANNER_COOLDOWN_MS) {
            return false
        }
        return true
    }

    /**
     * Post-Operation Success Card (Value Realization Moment):
     * Shown subtly at the bottom of MenuResultScreen after completing a menu decode once user
     * has 3+ verified operations and hasn't dismissed recently. Never shown on first use.
     */
    fun shouldShowPostOperationSupportCard(nowMs: Long): Boolean {
        if (isActiveSupporter || donationOptedOut) return false
        if (successfulCoreOps < MIN_OPS_FOR_BANNER) return false
        if (lastBannerDismissedAtMs > 0L && (nowMs - lastBannerDismissedAtMs) < BANNER_COOLDOWN_MS) {
            return false
        }
        return true
    }

    /**
     * Smart Auto-Prompt Dialog:
     * Strictly low-frequency: requires 7+ successful ops, 4+ launches, 2+ days since install,
     * 30-day per-prompt cooldown, 14-day global cooldown across all popups, max 2 lifetime prompts,
     * and zero session errors/friction. Triggered strictly after a successful task — NEVER at app start.
     */
    fun shouldTriggerSmartAutoPrompt(
        nowMs: Long,
        lastGlobalPromptAtMs: Long = 0L,
        hadSessionFriction: Boolean = false
    ): Boolean {
        if (isActiveSupporter || donationOptedOut) return false
        if (hadSessionFriction) return false
        if (autoPromptShownCount >= MAX_LIFETIME_AUTO_PROMPTS) return false
        if (daysSinceInstall(nowMs) < MIN_DAYS_FOR_BANNER) return false
        if (appLaunchCount < MIN_LAUNCHES_FOR_AUTO_PROMPT) return false
        if (successfulCoreOps < MIN_OPS_FOR_AUTO_PROMPT) return false
        if (lastAutoPromptAtMs > 0L && (nowMs - lastAutoPromptAtMs) < AUTO_PROMPT_COOLDOWN_MS) {
            return false
        }
        if (lastGlobalPromptAtMs > 0L && (nowMs - lastGlobalPromptAtMs) < GLOBAL_PROMPT_COOLDOWN_MS) {
            return false
        }
        return true
    }

    /**
     * Celebratory milestone achievements at 10, 25, and 50 completed operations.
     * Never fires for Active Supporters, opt-outs, or sessions with errors/friction.
     */
    fun pendingMilestone(hadSessionFriction: Boolean = false): Int? {
        if (isActiveSupporter || donationOptedOut || hadSessionFriction) return null
        val reached = MILESTONES.lastOrNull { successfulCoreOps >= it } ?: return null
        return if (reached > lastMilestoneShown) reached else null
    }

    companion object {
        const val MIN_DAYS_FOR_BANNER = 2L
        const val MIN_LAUNCHES_FOR_BANNER = 3
        const val MIN_OPS_FOR_BANNER = 3
        const val MIN_LAUNCHES_FOR_AUTO_PROMPT = 4
        const val MIN_OPS_FOR_AUTO_PROMPT = 7
        const val MAX_LIFETIME_AUTO_PROMPTS = 2
        val BANNER_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(14)
        val GLOBAL_PROMPT_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(14)
        val AUTO_PROMPT_COOLDOWN_MS: Long = TimeUnit.DAYS.toMillis(30)
        val MILESTONES = listOf(10, 25, 50)
    }
}
