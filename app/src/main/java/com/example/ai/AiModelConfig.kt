package com.example.ai

import com.google.firebase.ai.type.ThinkingLevel

/**
 * Centralized Model-Agnostic Capability Tiers (Playbook Section 1A & 1C).
 * Screens and ViewModels never hardcode raw model strings; update only here to upgrade models.
 */
object AiModelConfig {
    // Tier 1 — Primary Standard (used when quota < 80% used and Eco Lite Mode is off)
    const val PRIMARY_REASONING_MODEL = "gemini-4-hydrogen"
    val PRIMARY_THINKING_LEVEL = ThinkingLevel.LOW

    // Tier 2 — High-Efficiency Lite (used on 429/timeout, Eco Lite Mode, or >= 80% soft-nudge opt-in)
    const val ECONOMY_LITE_MODEL = "gemini-3.5-flash-lite"
    val ECONOMY_THINKING_LEVEL = ThinkingLevel.MINIMAL

    // Public Google AI Studio compatibility fallback for user-supplied BYOK keys
    const val BYOK_COMPAT_FALLBACK_MODEL = "gemini-2.5-flash"

    // Token & Request Hygiene Caps
    const val MENU_MAX_OUTPUT_TOKENS = 8192
    const val SINGLE_DISH_MAX_OUTPUT_TOKENS = 4096
    const val SOMMELIER_MAX_OUTPUT_TOKENS = 2048

    const val PRIMARY_TIMEOUT_MS = 25_000L
    const val FALLBACK_TIMEOUT_MS = 35_000L

    // Media Downscaling Before Upload (<= 1024px) & 45s Fingerprint Deduplication Cache
    const val MAX_VISION_DIMENSION_PX = 1024
    const val FINGERPRINT_DEDUP_WINDOW_MS = 45_000L

    // Proactive Free-Tier Guardrails
    const val SOFT_NUDGE_THRESHOLD_RATIO = 0.80f
    const val DAILY_GRACE_CLAIM_AMOUNT = 3
}
