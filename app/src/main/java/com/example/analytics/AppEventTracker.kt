package com.example.analytics

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "MenuLensAnalytics"
private const val MAX_BUFFER_EVENTS = 50

enum class AppEventType(val eventName: String, val isPositiveValueMoment: Boolean = false) {
    APP_LAUNCH("app_launch"),
    ONBOARDING_COMPLETED("onboarding_completed"),
    MENU_SCAN_SUCCESS("menu_scan_success", isPositiveValueMoment = true),
    MENU_SCAN_OFFLINE("menu_scan_offline", isPositiveValueMoment = true),
    MENU_SCAN_ERROR("menu_scan_error"),
    WAITER_CARD_OPENED("waiter_card_opened", isPositiveValueMoment = true),
    DIETARY_PREF_CHANGED("dietary_pref_changed"),
    AUDIO_PLAYED("audio_played"),
    HISTORY_REOPENED("history_reopened"),
    PROMPT_SHOWN_RATE("prompt_shown_rate"),
    PROMPT_ACCEPTED_RATE("prompt_accepted_rate"),
    PROMPT_DISMISSED_RATE("prompt_dismissed_rate"),
    PROMPT_SHOWN_SHARE("prompt_shown_share"),
    PROMPT_ACCEPTED_SHARE("prompt_accepted_share"),
    PROMPT_DISMISSED_SHARE("prompt_dismissed_share"),
    PROMPT_SHOWN_UPDATE("prompt_shown_update"),
    PROMPT_ACCEPTED_UPDATE("prompt_accepted_update"),
    PROMPT_DISMISSED_UPDATE("prompt_dismissed_update"),
    MANUAL_SHARE_CLICKED("manual_share_clicked"),
    MANUAL_RATE_CLICKED("manual_rate_clicked"),
    MANUAL_UPDATE_CHECKED("manual_update_checked")
}

data class AppEventRecord(
    val type: AppEventType,
    val timestampMs: Long,
    val detail: String = ""
)

data class SessionAnalyticsSnapshot(
    val totalSessionEvents: Int = 0,
    val sessionPositiveOps: Int = 0,
    val hadErrorInSession: Boolean = false,
    val hadQuotaFrictionInSession: Boolean = false,
    val shownAutoPromptInSession: Boolean = false,
    val recentEvents: List<AppEventRecord> = emptyList()
)

/**
 * Privacy-first, on-device event logger & session tracker.
 * Feeds real behavioral signals into SmartPromptDecisionEngine without sending PII externally.
 */
class AppEventTracker {
    private val _session = MutableStateFlow(SessionAnalyticsSnapshot())
    val session: StateFlow<SessionAnalyticsSnapshot> = _session.asStateFlow()

    fun log(
        type: AppEventType,
        detail: String = "",
        nowMs: Long = System.currentTimeMillis()
    ) {
        val record = AppEventRecord(type = type, timestampMs = nowMs, detail = detail)
        runCatching { Log.d(TAG, "event=${type.eventName} detail=$detail") }
        _session.update { current ->
            val updatedRecent = (listOf(record) + current.recentEvents).take(MAX_BUFFER_EVENTS)
            val isPromptShown = type == AppEventType.PROMPT_SHOWN_RATE ||
                type == AppEventType.PROMPT_SHOWN_SHARE ||
                type == AppEventType.PROMPT_SHOWN_UPDATE
            current.copy(
                totalSessionEvents = current.totalSessionEvents + 1,
                sessionPositiveOps = current.sessionPositiveOps + if (type.isPositiveValueMoment) 1 else 0,
                hadErrorInSession = current.hadErrorInSession || type == AppEventType.MENU_SCAN_ERROR,
                shownAutoPromptInSession = current.shownAutoPromptInSession || isPromptShown,
                recentEvents = updatedRecent
            )
        }
    }

    fun markQuotaFrictionInSession() {
        _session.update { it.copy(hadQuotaFrictionInSession = true) }
    }

    fun markAutoPromptShownInSession() {
        _session.update { it.copy(shownAutoPromptInSession = true) }
    }
}
