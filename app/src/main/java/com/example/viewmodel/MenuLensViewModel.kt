package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.ai.FingerprintDedupCache
import com.example.ai.MealSommelierEngine
import com.example.ai.MenuAnalysisOutcome
import com.example.ai.MenuLensAiRepository
import com.example.ai.SingleDishHydrationOutcome
import com.example.analytics.AppEventTracker
import com.example.analytics.AppEventType
import com.example.analytics.AutoSuggestionType
import com.example.analytics.PromptEvaluationContext
import com.example.analytics.PromptTrackingState
import com.example.analytics.SessionAnalyticsSnapshot
import com.example.analytics.SmartPromptDecisionEngine
import com.example.analytics.StoreActionLauncher
import com.example.audio.MenuSpeechController
import com.example.audio.SpeechUiState
import com.example.data.PreferencesRepository
import com.example.data.local.MenuHistoryRepository
import com.example.data.local.MenuLensDatabase
import com.example.data.local.NetworkConnectivityMonitor
import com.example.data.local.OfflineDishCatalog
import com.example.data.local.OfflineMenuImageStore
import com.example.donation.DonationTier
import com.example.donation.EngagementState
import com.example.donation.PlayBillingDonationManager
import com.example.donation.PlayBillingUiState
import com.example.model.AnalysisEngine
import com.example.model.CachedTranslation
import com.example.model.DietaryProfile
import com.example.model.DietaryRestriction
import com.example.model.DishItem
import com.example.model.MealRecommendation
import com.example.model.QuotaState
import com.example.model.ResilienceTestMode
import com.example.model.SampleMenuPreset
import com.example.model.ScannedMenu
import com.example.model.SommelierIntent
import com.example.model.TripPassTier
import com.example.model.languageDisplayNameFromCode
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "MenuLensViewModel"

enum class BottomTab {
    LENS, SAVED, GUIDE, PROFILE
}

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Analyzing(val stageMessage: String) : ScanUiState
    data class Ready(val menu: ScannedMenu, val infoToast: String? = null) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

data class WaiterCardPayload(
    val dish: DishItem,
    val languageCode: String,
    val languageName: String,
    val quantity: Int = 1,
    val requestMildSpice: Boolean = false
)

class MenuLensViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferencesRepo = PreferencesRepository(appContext)
    private val historyRepo = MenuHistoryRepository(MenuLensDatabase.getInstance(appContext).menuDao())
    private val offlineImageStore = OfflineMenuImageStore(appContext)
    private val networkMonitor = NetworkConnectivityMonitor(appContext)
    private val aiRepo = MenuLensAiRepository()
    private val sommelierEngine = MealSommelierEngine()
    private val speechController = MenuSpeechController(appContext)
    private val eventTracker = AppEventTracker()
    private val playBillingManager = PlayBillingDonationManager(appContext) {
        viewModelScope.launch {
            preferencesRepo.markActiveSupporter(true)
        }
    }

    private data class PendingScanRequest(
        val bitmap: Bitmap?,
        val rawText: String,
        val titleHint: String,
        val languageCodeHint: String?,
        val sourceImageUri: String?,
        val sampleDrawableName: String?,
        val contentHash: String
    )

    val dietaryProfile: StateFlow<DietaryProfile> = preferencesRepo.dietaryProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DietaryProfile())

    val dietaryRestrictions: StateFlow<Set<DietaryRestriction>> = preferencesRepo.dietaryRestrictions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val quotaState: StateFlow<QuotaState> = preferencesRepo.quotaState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuotaState())

    val engagementState: StateFlow<EngagementState> = preferencesRepo.engagementState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EngagementState())

    val promptTrackingState: StateFlow<PromptTrackingState> = preferencesRepo.promptTrackingState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PromptTrackingState())

    val sessionAnalytics: StateFlow<SessionAnalyticsSnapshot> = eventTracker.session

    val hasCompletedOnboarding: StateFlow<Boolean?> = preferencesRepo.hasCompletedOnboarding
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val savedMenus: StateFlow<List<ScannedMenu>> = historyRepo.savedMenus
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteDishes: StateFlow<List<Pair<DishItem, String>>> = historyRepo.favoriteDishes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cachedDishCount: StateFlow<Int> = historyRepo.cachedDishCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val cachedTranslations: StateFlow<List<CachedTranslation>> = historyRepo.cachedTranslations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val speechState: StateFlow<SpeechUiState> = speechController.state
    val playBillingState: StateFlow<PlayBillingUiState> = playBillingManager.state
    val localizedPlayPrices: StateFlow<Map<String, String>> = playBillingManager.localizedPrices

    private val _selectedTab = MutableStateFlow(BottomTab.LENS)
    val selectedTab: StateFlow<BottomTab> = _selectedTab.asStateFlow()

    private val _isCameraOpen = MutableStateFlow(false)
    val isCameraOpen: StateFlow<Boolean> = _isCameraOpen.asStateFlow()

    private val _isDietarySettingsOpen = MutableStateFlow(false)
    val isDietarySettingsOpen: StateFlow<Boolean> = _isDietarySettingsOpen.asStateFlow()

    private val _scanUiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanUiState: StateFlow<ScanUiState> = _scanUiState.asStateFlow()

    private val _waiterCard = MutableStateFlow<WaiterCardPayload?>(null)
    val waiterCard: StateFlow<WaiterCardPayload?> = _waiterCard.asStateFlow()

    private val _hydratingDishId = MutableStateFlow<String?>(null)
    val hydratingDishId: StateFlow<String?> = _hydratingDishId.asStateFlow()

    private val _showDonationSheet = MutableStateFlow(false)
    val showDonationSheet: StateFlow<Boolean> = _showDonationSheet.asStateFlow()

    private val _showAutoPromptDialog = MutableStateFlow(false)
    val showAutoPromptDialog: StateFlow<Boolean> = _showAutoPromptDialog.asStateFlow()

    private val _activeMilestonePrompt = MutableStateFlow<Int?>(null)
    val activeMilestonePrompt: StateFlow<Int?> = _activeMilestonePrompt.asStateFlow()

    private val _activeAutoSuggestion = MutableStateFlow<AutoSuggestionType?>(null)
    val activeAutoSuggestion: StateFlow<AutoSuggestionType?> = _activeAutoSuggestion.asStateFlow()

    private val _showQuotaRecoverySheet = MutableStateFlow(false)
    val showQuotaRecoverySheet: StateFlow<Boolean> = _showQuotaRecoverySheet.asStateFlow()

    private val _showSommelierSheet = MutableStateFlow(false)
    val showSommelierSheet: StateFlow<Boolean> = _showSommelierSheet.asStateFlow()

    private val _sommelierRecommendation = MutableStateFlow<MealRecommendation?>(null)
    val sommelierRecommendation: StateFlow<MealRecommendation?> = _sommelierRecommendation.asStateFlow()

    private val _isSommelierLoading = MutableStateFlow(false)
    val isSommelierLoading: StateFlow<Boolean> = _isSommelierLoading.asStateFlow()

    private var activeAnalysisJob: Job? = null
    private var activeSommelierJob: Job? = null
    private var pendingScanRequest: PendingScanRequest? = null
    private var pendingHydrationDish: DishItem? = null
    private var pendingPostScanPromptCheck = false

    init {
        logEvent(AppEventType.APP_LAUNCH, "v${BuildConfig.VERSION_NAME}")
        viewModelScope.launch {
            preferencesRepo.recordAppLaunch()
        }
    }

    private fun logEvent(type: AppEventType, detail: String = "") {
        eventTracker.log(type, detail)
        viewModelScope.launch {
            preferencesRepo.incrementLoggedEventCount()
        }
    }

    fun selectTab(tab: BottomTab) {
        _selectedTab.value = tab
    }

    fun completeOnboarding() {
        logEvent(AppEventType.ONBOARDING_COMPLETED)
        viewModelScope.launch {
            preferencesRepo.setOnboardingCompleted(true)
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            preferencesRepo.setOnboardingCompleted(false)
        }
    }

    fun openCamera() {
        _isCameraOpen.value = true
    }

    fun closeCamera() {
        _isCameraOpen.value = false
    }

    fun openDietarySettings() {
        _isDietarySettingsOpen.value = true
    }

    fun closeDietarySettings() {
        _isDietarySettingsOpen.value = false
    }

    fun closeScanResult() {
        activeAnalysisJob?.cancel()
        activeAnalysisJob = null
        activeSommelierJob?.cancel()
        activeSommelierJob = null
        _isSommelierLoading.value = false
        speechController.stop()
        pendingHydrationDish = null
        _scanUiState.value = ScanUiState.Idle
        _showSommelierSheet.value = false
        _sommelierRecommendation.value = null
        if (pendingPostScanPromptCheck) {
            pendingPostScanPromptCheck = false
            evaluatePostOperationPrompt()
        }
    }

    fun clearScanInfoToast() {
        val current = _scanUiState.value
        if (current is ScanUiState.Ready && current.infoToast != null) {
            _scanUiState.value = current.copy(infoToast = null)
        }
    }

    fun openWaiterCard(dish: DishItem, languageCode: String, languageName: String, quantity: Int = 1) {
        speechController.checkMediaVolumeLow()
        logEvent(AppEventType.WAITER_CARD_OPENED, languageCode)
        viewModelScope.launch {
            preferencesRepo.recordWaiterCardUsed()
        }
        val resolvedName = if (languageName.isBlank() || languageName.length <= 3) {
            languageDisplayNameFromCode(languageCode)
        } else {
            languageName
        }
        _waiterCard.value = WaiterCardPayload(
            dish = dish,
            languageCode = languageCode,
            languageName = resolvedName,
            quantity = quantity,
            requestMildSpice = false
        )
    }

    fun updateWaiterQuantity(quantity: Int) {
        val current = _waiterCard.value ?: return
        _waiterCard.value = current.copy(quantity = quantity.coerceIn(1, 8))
    }

    fun toggleWaiterMildSpice() {
        val current = _waiterCard.value ?: return
        _waiterCard.value = current.copy(requestMildSpice = !current.requestMildSpice)
    }

    fun closeWaiterCard() {
        speechController.stop()
        _waiterCard.value = null
        viewModelScope.launch {
            preferencesRepo.incrementSuccessfulCoreOp()
            // Only show post-op prompt dialog if user isn't mid-scan on MenuResultScreen
            if (_scanUiState.value !is ScanUiState.Ready) {
                evaluatePostOperationPrompt()
            } else {
                pendingPostScanPromptCheck = true
            }
        }
    }

    fun speakPhrase(text: String, languageCode: String, itemId: String) {
        logEvent(AppEventType.AUDIO_PLAYED, languageCode)
        speechController.speak(text, languageCode, itemId)
    }

    fun stopSpeaking() {
        speechController.stop()
    }

    fun openDonationSheet() {
        _showAutoPromptDialog.value = false
        _activeMilestonePrompt.value = null
        playBillingManager.resetNotice()
        playBillingManager.warmUp()
        _showDonationSheet.value = true
    }

    fun closeDonationSheet() {
        playBillingManager.resetNotice()
        _showDonationSheet.value = false
    }

    fun dismissHomeDonationBanner() {
        viewModelScope.launch {
            preferencesRepo.dismissHomeBanner()
        }
    }

    fun dismissAutoPromptDialog() {
        _showAutoPromptDialog.value = false
    }

    fun optOutDonationPrompts() {
        _showAutoPromptDialog.value = false
        _activeMilestonePrompt.value = null
        viewModelScope.launch {
            preferencesRepo.optOutDonationPrompts()
        }
    }

    fun dismissMilestonePrompt(milestone: Int) {
        _activeMilestonePrompt.value = null
        viewModelScope.launch {
            preferencesRepo.recordMilestoneShown(milestone)
        }
    }

    fun acceptAutoPromptSupport() {
        _showAutoPromptDialog.value = false
        playBillingManager.warmUp()
        _showDonationSheet.value = true
    }

    fun acceptMilestoneSupport(milestone: Int) {
        _activeMilestonePrompt.value = null
        viewModelScope.launch {
            preferencesRepo.recordMilestoneShown(milestone)
        }
        playBillingManager.warmUp()
        _showDonationSheet.value = true
    }

    fun launchPlayDonation(hostActivity: Activity?, uiContext: Context, tier: DonationTier) {
        playBillingManager.launchDonation(hostActivity, uiContext, tier)
    }

    fun resetPlayBillingNotice() {
        playBillingManager.resetNotice()
    }

    fun acceptAutoSuggestion(
        context: Context,
        type: AutoSuggestionType,
        shareText: String,
        shareTitle: String
    ) {
        _activeAutoSuggestion.value = null
        viewModelScope.launch {
            when (type) {
                AutoSuggestionType.RATE -> {
                    logEvent(AppEventType.PROMPT_ACCEPTED_RATE)
                    preferencesRepo.recordRateAccepted()
                    StoreActionLauncher.openPlayStoreListing(context)
                }
                AutoSuggestionType.SHARE -> {
                    logEvent(AppEventType.PROMPT_ACCEPTED_SHARE)
                    preferencesRepo.recordShareAccepted()
                    StoreActionLauncher.shareApp(context, shareText, shareTitle)
                }
                AutoSuggestionType.UPDATE -> {
                    logEvent(AppEventType.PROMPT_ACCEPTED_UPDATE)
                    val remoteVer = promptTrackingState.value.availableUpdateVersionCode
                    preferencesRepo.recordUpdateDismissed(remoteVer, permanent = true)
                    StoreActionLauncher.openPlayStoreListing(context)
                }
            }
        }
    }

    fun dismissAutoSuggestionLater(type: AutoSuggestionType) {
        _activeAutoSuggestion.value = null
        viewModelScope.launch {
            when (type) {
                AutoSuggestionType.RATE -> {
                    logEvent(AppEventType.PROMPT_DISMISSED_RATE, "later")
                    preferencesRepo.recordRateDismissed(optOut = false)
                }
                AutoSuggestionType.SHARE -> {
                    logEvent(AppEventType.PROMPT_DISMISSED_SHARE, "later")
                    preferencesRepo.recordShareDismissed(optOut = false)
                }
                AutoSuggestionType.UPDATE -> {
                    logEvent(AppEventType.PROMPT_DISMISSED_UPDATE, "later")
                    val remoteVer = promptTrackingState.value.availableUpdateVersionCode
                    preferencesRepo.recordUpdateDismissed(remoteVer, permanent = false)
                }
            }
        }
    }

    fun optOutAutoSuggestion(type: AutoSuggestionType) {
        _activeAutoSuggestion.value = null
        viewModelScope.launch {
            when (type) {
                AutoSuggestionType.RATE -> {
                    logEvent(AppEventType.PROMPT_DISMISSED_RATE, "opt_out")
                    preferencesRepo.recordRateDismissed(optOut = true)
                }
                AutoSuggestionType.SHARE -> {
                    logEvent(AppEventType.PROMPT_DISMISSED_SHARE, "opt_out")
                    preferencesRepo.recordShareDismissed(optOut = true)
                }
                AutoSuggestionType.UPDATE -> {
                    logEvent(AppEventType.PROMPT_DISMISSED_UPDATE, "opt_out")
                    val remoteVer = promptTrackingState.value.availableUpdateVersionCode
                    preferencesRepo.recordUpdateDismissed(remoteVer, permanent = true)
                }
            }
        }
    }

    fun manualShareApp(context: Context, shareText: String, shareTitle: String) {
        logEvent(AppEventType.MANUAL_SHARE_CLICKED)
        viewModelScope.launch { preferencesRepo.recordShareAccepted() }
        StoreActionLauncher.shareApp(context, shareText, shareTitle)
    }

    fun manualRateApp(context: Context) {
        logEvent(AppEventType.MANUAL_RATE_CLICKED)
        viewModelScope.launch { preferencesRepo.recordRateAccepted() }
        StoreActionLauncher.openPlayStoreListing(context)
    }

    fun manualCheckUpdates(context: Context) {
        logEvent(AppEventType.MANUAL_UPDATE_CHECKED)
        StoreActionLauncher.openPlayStoreListing(context)
    }

    /**
     * Unified anti-fatigue post-operation evaluator.
     * NEVER runs on app start; enforces max 1 auto-popup per session and 14-day global cooldown
     * across Update, Rate, Share, Milestone, and Donation prompts.
     */
    private fun evaluatePostOperationPrompt() {
        viewModelScope.launch {
            val session = eventTracker.session.value
            if (session.shownAutoPromptInSession) return@launch
            val nowMs = System.currentTimeMillis()
            val promptState = preferencesRepo.promptTrackingState.first()

            val nextSuggestion = SmartPromptDecisionEngine.decideNextPrompt(
                state = promptState,
                context = PromptEvaluationContext(
                    isAppStart = false,
                    completedValueOpThisSession = session.sessionPositiveOps > 0,
                    hadErrorInSession = session.hadErrorInSession,
                    hadQuotaFrictionInSession = session.hadQuotaFrictionInSession,
                    shownAutoPromptThisSession = session.shownAutoPromptInSession,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    nowMs = nowMs
                )
            )
            if (nextSuggestion != null) {
                preferencesRepo.recordSuggestionPromptShown(nextSuggestion, nowMs)
                val logType = when (nextSuggestion) {
                    AutoSuggestionType.RATE -> AppEventType.PROMPT_SHOWN_RATE
                    AutoSuggestionType.SHARE -> AppEventType.PROMPT_SHOWN_SHARE
                    AutoSuggestionType.UPDATE -> AppEventType.PROMPT_SHOWN_UPDATE
                }
                logEvent(logType)
                _activeAutoSuggestion.value = nextSuggestion
                return@launch
            }

            val hadFriction = session.hadErrorInSession || session.hadQuotaFrictionInSession
            if (hadFriction || session.sessionPositiveOps <= 0) return@launch

            val latest = preferencesRepo.engagementState.first()
            val milestone = latest.pendingMilestone(hadSessionFriction = hadFriction)
            if (milestone != null) {
                preferencesRepo.recordMilestoneShown(milestone, nowMs)
                eventTracker.markAutoPromptShownInSession()
                _activeMilestonePrompt.value = milestone
                return@launch
            }
            if (latest.shouldTriggerSmartAutoPrompt(
                    nowMs = nowMs,
                    lastGlobalPromptAtMs = promptState.lastAnyAutoPromptAtMs,
                    hadSessionFriction = hadFriction
                )
            ) {
                preferencesRepo.recordAutoPromptShown(nowMs)
                eventTracker.markAutoPromptShownInSession()
                _showAutoPromptDialog.value = true
            }
        }
    }

    fun toggleDietaryRestriction(restriction: DietaryRestriction) {
        logEvent(AppEventType.DIETARY_PREF_CHANGED, restriction.id)
        viewModelScope.launch {
            preferencesRepo.toggleDietaryRestriction(restriction)
        }
    }

    fun addCustomAllergen(term: String) {
        viewModelScope.launch {
            preferencesRepo.addCustomAllergen(term)
        }
    }

    fun removeCustomAllergen(term: String) {
        viewModelScope.launch {
            preferencesRepo.removeCustomAllergen(term)
        }
    }

    fun setStrictHiddenAlerts(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setStrictHiddenAlerts(enabled)
        }
    }

    fun setPrioritizeSafeDishes(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setPrioritizeSafeDishes(enabled)
        }
    }

    fun clearAllDietaryPreferences() {
        viewModelScope.launch {
            preferencesRepo.clearAllDietaryPreferences()
        }
    }

    fun activateTripPass(tier: TripPassTier) {
        viewModelScope.launch {
            preferencesRepo.activatePass(tier)
        }
    }

    fun topUpScans(extra: Int = 10) {
        viewModelScope.launch {
            preferencesRepo.addTopUpScans(extra)
        }
    }

    fun setEcoLiteMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setEcoLiteMode(enabled)
        }
    }

    fun claimDailyGraceCredits() {
        viewModelScope.launch {
            val granted = preferencesRepo.claimDailyGraceCredits()
            _showQuotaRecoverySheet.value = false
            val pending = pendingScanRequest
            val pendingDish = pendingHydrationDish
            if (granted && pending != null) {
                pendingScanRequest = null
                pendingHydrationDish = null
                runMenuAnalysisPipeline(
                    bitmap = pending.bitmap,
                    rawText = pending.rawText,
                    titleHint = pending.titleHint,
                    languageCodeHint = pending.languageCodeHint,
                    sourceImageUri = pending.sourceImageUri,
                    sampleDrawableName = pending.sampleDrawableName
                )
            } else if (granted && pendingDish != null) {
                pendingHydrationDish = null
                retryDeepHydrateSingleDish(pendingDish)
            }
        }
    }

    fun dismissQuotaRecoverySheet() {
        _showQuotaRecoverySheet.value = false
        pendingScanRequest = null
        pendingHydrationDish = null
    }

    fun continuePendingScanOffline() {
        _showQuotaRecoverySheet.value = false
        val pending = pendingScanRequest
        pendingScanRequest = null
        pendingHydrationDish = null
        if (pending == null) {
            val ready = _scanUiState.value as? ScanUiState.Ready
            if (ready != null) {
                _scanUiState.value = ready.copy(
                    infoToast = "Continuing in Instant Offline Cultural Mode — Waiter Card & audio stay unlimited."
                )
            }
            return
        }
        activeAnalysisJob?.cancel()
        _sommelierRecommendation.value = null
        activeAnalysisJob = viewModelScope.launch {
            val profile = preferencesRepo.dietaryProfile.first()
            var offlineMenu = OfflineDishCatalog.analyzeOfflineMenu(
                rawText = pending.rawText,
                titleHint = pending.titleHint,
                languageCodeHint = pending.languageCodeHint,
                fallbackReason = "Running in free Instant Offline Cultural Mode (0 cloud credits used). Local audio & Waiter Card stay unlimited.",
                sourceImageUri = pending.sourceImageUri,
                sampleDrawableName = pending.sampleDrawableName,
                contentHash = pending.contentHash,
                customAllergens = profile.customAllergens
            )
            offlineMenu = historyRepo.enrichOfflineMenuFromCache(offlineMenu)
                .withResolvedMetadata(pending.rawText)
            if (pending.bitmap != null && offlineMenu.sampleDrawableName == null) {
                val persistedUri = withContext(Dispatchers.IO) {
                    offlineImageStore.saveMenuBitmap(offlineMenu.id, pending.bitmap)
                }
                if (persistedUri != null) {
                    offlineMenu = offlineMenu.copy(sourceImageUri = persistedUri)
                }
            }
            historyRepo.saveMenuAndCacheDishes(offlineMenu)
            preferencesRepo.recordOfflineMenuDecoded()
            preferencesRepo.incrementSuccessfulCoreOp()
            logEvent(AppEventType.MENU_SCAN_OFFLINE, offlineMenu.languageCode)
            pendingPostScanPromptCheck = true
            _scanUiState.value = ScanUiState.Ready(
                menu = offlineMenu,
                infoToast = "Offline Cultural Mode ready — saved to Room History."
            )
        }
    }

    fun saveByokKey(rawKey: String): Boolean {
        return preferencesRepo.saveByokKey(rawKey)
    }

    fun clearByokKey() {
        preferencesRepo.clearByokKey()
    }

    fun openSommelierSheet() {
        _showSommelierSheet.value = true
    }

    fun closeSommelierSheet() {
        _showSommelierSheet.value = false
    }

    fun curateMeal(intent: SommelierIntent, cravingNote: String) {
        val readyState = _scanUiState.value as? ScanUiState.Ready ?: return
        if (_isSommelierLoading.value) return
        activeSommelierJob?.cancel()
        activeSommelierJob = viewModelScope.launch {
            _isSommelierLoading.value = true
            try {
                val latestQuota = preferencesRepo.quotaState.first()
                val usingGrace = latestQuota.resilienceMode == ResilienceTestMode.LIVE_AI &&
                    !latestQuota.hasByokKey &&
                    latestQuota.isInGraceBuffer
                val profile = dietaryProfile.value
                val result = sommelierEngine.recommendMeal(
                    menu = readyState.menu,
                    intent = intent,
                    cravingNote = cravingNote,
                    activeRestrictions = profile.restrictions,
                    customAllergens = profile.customAllergens,
                    strictHiddenAlerts = profile.strictHiddenAlerts,
                    isOnline = isOnline.value,
                    resilienceMode = latestQuota.resilienceMode,
                    ecoLiteMode = latestQuota.ecoLiteMode,
                    isUserQuotaExhausted = latestQuota.isUserQuotaExhausted,
                    byokApiKey = preferencesRepo.readByokKey()
                )
                _sommelierRecommendation.value = result.recommendation
                preferencesRepo.recordSommelierUsage(
                    consumedCloudQuota = result.consumedAiQuota,
                    usedGraceBuffer = usingGrace
                )
            } finally {
                _isSommelierLoading.value = false
            }
        }
    }

    fun setResilienceMode(mode: ResilienceTestMode) {
        viewModelScope.launch {
            preferencesRepo.setResilienceTestMode(mode)
        }
    }

    fun simulateUserQuotaExhausted() {
        viewModelScope.launch {
            preferencesRepo.simulateExhaustedUserPass()
        }
    }

    fun openSavedMenu(menu: ScannedMenu) {
        logEvent(AppEventType.HISTORY_REOPENED, menu.languageCode)
        _sommelierRecommendation.value = null
        _showSommelierSheet.value = false
        _scanUiState.value = ScanUiState.Ready(
            menu = menu.copy(
                fallbackReason = menu.fallbackReason
                    ?: "Opened offline from local Room history (0 AI quota used)."
            )
        )
    }

    fun deleteSavedMenu(menuId: String) {
        viewModelScope.launch {
            historyRepo.deleteMenu(menuId)
            withContext(Dispatchers.IO) {
                offlineImageStore.deleteMenuPhoto(menuId)
            }
        }
    }

    fun deleteCachedTranslation(normalizedKey: String) {
        viewModelScope.launch {
            historyRepo.deleteCachedTranslation(normalizedKey)
        }
    }

    fun toggleDishFavorite(dish: DishItem) {
        val newFav = !dish.isFavorite
        viewModelScope.launch {
            historyRepo.toggleFavorite(dish.id, newFav)
            val current = _scanUiState.value
            if (current is ScanUiState.Ready) {
                val updatedDishes = current.menu.dishes.map {
                    if (it.id == dish.id) it.copy(isFavorite = newFav) else it
                }
                _scanUiState.value = current.copy(menu = current.menu.copy(dishes = updatedDishes))
            }
        }
    }

    fun analyzeCapturedBitmap(bitmap: Bitmap) {
        _isCameraOpen.value = false
        runMenuAnalysisPipeline(
            bitmap = bitmap,
            rawText = "",
            titleHint = "Camera Menu Scan",
            languageCodeHint = null,
            sourceImageUri = null,
            sampleDrawableName = null
        )
    }

    fun analyzePickedImageUri(uri: Uri) {
        activeAnalysisJob?.cancel()
        _sommelierRecommendation.value = null
        activeAnalysisJob = viewModelScope.launch {
            _scanUiState.value = ScanUiState.Analyzing("Optimizing menu photo for lens...")
            val bitmap = withContext(Dispatchers.IO) { loadBitmapFromUri(uri) }
            if (bitmap == null) {
                _scanUiState.value = ScanUiState.Error("Could not read the selected menu photo. Please pick another image.")
                return@launch
            }
            executeMenuAnalysisPipeline(
                bitmap = bitmap,
                rawText = "",
                titleHint = "Imported Menu Photo",
                languageCodeHint = null,
                sourceImageUri = uri.toString(),
                sampleDrawableName = null
            )
        }
    }

    fun analyzePastedMenuText(rawText: String, titleHint: String) {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return
        runMenuAnalysisPipeline(
            bitmap = null,
            rawText = trimmed,
            titleHint = titleHint.ifBlank { "Custom Menu Notes" },
            languageCodeHint = null,
            sourceImageUri = null,
            sampleDrawableName = null
        )
    }

    fun analyzeSamplePreset(preset: SampleMenuPreset) {
        activeAnalysisJob?.cancel()
        _sommelierRecommendation.value = null
        activeAnalysisJob = viewModelScope.launch {
            val bitmap = if (preset.hasRealPhotoDrawable) {
                withContext(Dispatchers.IO) {
                    BitmapFactory.decodeResource(
                        appContext.resources,
                        R.drawable.img_sample_menu_tokyo_1796451953939
                    )
                }
            } else {
                null
            }
            executeMenuAnalysisPipeline(
                bitmap = bitmap,
                rawText = preset.rawMenuText,
                titleHint = "${preset.title} (${preset.cityCountry})",
                languageCodeHint = preset.languageCode,
                sourceImageUri = null,
                sampleDrawableName = if (preset.hasRealPhotoDrawable) "img_sample_menu_tokyo" else null
            )
        }
    }

    private fun runMenuAnalysisPipeline(
        bitmap: Bitmap?,
        rawText: String,
        titleHint: String,
        languageCodeHint: String?,
        sourceImageUri: String?,
        sampleDrawableName: String?
    ) {
        activeAnalysisJob?.cancel()
        _sommelierRecommendation.value = null
        activeAnalysisJob = viewModelScope.launch {
            executeMenuAnalysisPipeline(
                bitmap = bitmap,
                rawText = rawText,
                titleHint = titleHint,
                languageCodeHint = languageCodeHint,
                sourceImageUri = sourceImageUri,
                sampleDrawableName = sampleDrawableName
            )
        }
    }

    private suspend fun executeMenuAnalysisPipeline(
        bitmap: Bitmap?,
        rawText: String,
        titleHint: String,
        languageCodeHint: String?,
        sourceImageUri: String?,
        sampleDrawableName: String?
    ) {
        val currentQuota = preferencesRepo.quotaState.first()
        val profile = preferencesRepo.dietaryProfile.first()
        val activeRestrictions = profile.restrictions
        val customAllergens = profile.customAllergens
        val currentlyOnline = isOnline.value

        val hashInput = when {
            rawText.isNotBlank() -> rawText
            bitmap != null -> "$titleHint:bmp:${FingerprintDedupCache.computeBitmapFingerprint(bitmap)}"
            !sourceImageUri.isNullOrBlank() -> "$titleHint:$sourceImageUri"
            else -> "$titleHint:${System.currentTimeMillis()}"
        }
        val contentHash = sha256Short(hashInput)

        // TIER 0 (Offline-First): Check local Room menu history cache BEFORE touching cloud or quota
        if (currentQuota.resilienceMode != ResilienceTestMode.SIMULATE_429_QUOTA) {
            val includeOfflineFallback = !currentlyOnline || currentQuota.resilienceMode == ResilienceTestMode.FORCE_OFFLINE
            val cachedMenu = historyRepo.findCachedMenuByHash(
                hash = contentHash,
                includeOfflineFallback = includeOfflineFallback
            )
            if (cachedMenu != null) {
                _scanUiState.value = ScanUiState.Ready(
                    menu = cachedMenu,
                    infoToast = if (currentlyOnline) {
                        "Loaded instantly from Room offline cache — 0 AI quota used!"
                    } else {
                        "Offline mode — restored past scan from local Room database!"
                    }
                )
                return
            }
        }

        // True Device-Offline Route: immediately decode locally & enrich with past Room translations
        if (!currentlyOnline && currentQuota.resilienceMode == ResilienceTestMode.LIVE_AI) {
            _scanUiState.value = ScanUiState.Analyzing("No internet — decoding from local Room translations & cultural catalog...")
            var offlineMenu = OfflineDishCatalog.analyzeOfflineMenu(
                rawText = rawText,
                titleHint = titleHint,
                languageCodeHint = languageCodeHint,
                fallbackReason = "Offline mode active — decoded locally with your dietary profile & saved Room translations (0 cloud quota used).",
                sourceImageUri = sourceImageUri,
                sampleDrawableName = sampleDrawableName,
                contentHash = contentHash,
                customAllergens = customAllergens
            )
            offlineMenu = historyRepo.enrichOfflineMenuFromCache(offlineMenu)
                .withResolvedMetadata(rawText)
            if (bitmap != null && offlineMenu.sampleDrawableName == null) {
                val persistedUri = withContext(Dispatchers.IO) {
                    offlineImageStore.saveMenuBitmap(offlineMenu.id, bitmap)
                }
                if (persistedUri != null) {
                    offlineMenu = offlineMenu.copy(sourceImageUri = persistedUri)
                }
            }
            historyRepo.saveMenuAndCacheDishes(offlineMenu)
            preferencesRepo.recordOfflineMenuDecoded()
            preferencesRepo.incrementSuccessfulCoreOp()
            logEvent(AppEventType.MENU_SCAN_OFFLINE, offlineMenu.languageCode)
            pendingPostScanPromptCheck = true
            _scanUiState.value = ScanUiState.Ready(
                menu = offlineMenu,
                infoToast = "Offline mode — saved to local Room History."
            )
            return
        }

        // TIER 3 CHECK: Playbook Stage 2 Smart Quota Recovery Sheet if cloud credits are exhausted
        if (currentQuota.resilienceMode == ResilienceTestMode.LIVE_AI && currentQuota.isUserQuotaExhausted) {
            eventTracker.markQuotaFrictionInSession()
            pendingScanRequest = PendingScanRequest(
                bitmap = bitmap,
                rawText = rawText,
                titleHint = titleHint,
                languageCodeHint = languageCodeHint,
                sourceImageUri = sourceImageUri,
                sampleDrawableName = sampleDrawableName,
                contentHash = contentHash
            )
            _showQuotaRecoverySheet.value = true
            return
        }

        val usingGraceBuffer = currentQuota.resilienceMode == ResilienceTestMode.LIVE_AI &&
            !currentQuota.hasByokKey &&
            currentQuota.isInGraceBuffer

        val stageText = when (currentQuota.resilienceMode) {
            ResilienceTestMode.FORCE_OFFLINE -> "Running on-device Room cache & cultural allergen engine..."
            ResilienceTestMode.SIMULATE_429_QUOTA -> "Testing HTTP 429 quota cascade -> Offline Fallback..."
            ResilienceTestMode.LIVE_AI -> when {
                currentQuota.hasByokKey -> "Decoding with your own Gemini API key (BYOK)..."
                currentQuota.ecoLiteMode -> "Decoding with Eco Lite AI (3× quota stretch)..."
                bitmap != null -> "Reading menu photo with Gemini 4 Hydrogen..."
                else -> "Decoding dishes, hidden allergens & local audio..."
            }
        }
        _scanUiState.value = ScanUiState.Analyzing(stageText)

        val outcome = aiRepo.analyzeMenu(
            bitmap = bitmap,
            rawMenuText = rawText,
            titleHint = titleHint,
            languageCodeHint = languageCodeHint,
            activeRestrictions = activeRestrictions,
            customAllergens = customAllergens,
            resilienceMode = currentQuota.resilienceMode,
            ecoLiteMode = currentQuota.ecoLiteMode,
            byokApiKey = preferencesRepo.readByokKey(),
            sourceImageUri = sourceImageUri,
            sampleDrawableName = sampleDrawableName,
            contentHash = contentHash
        )

        when (outcome) {
            is MenuAnalysisOutcome.Success -> {
                var finalMenu = outcome.menu
                if (finalMenu.engineUsed == AnalysisEngine.OFFLINE_CULTURAL_FALLBACK) {
                    finalMenu = historyRepo.enrichOfflineMenuFromCache(finalMenu)
                }
                if (bitmap != null && finalMenu.sampleDrawableName == null) {
                    val persistedUri = withContext(Dispatchers.IO) {
                        offlineImageStore.saveMenuBitmap(finalMenu.id, bitmap)
                    }
                    if (persistedUri != null) {
                        finalMenu = finalMenu.copy(sourceImageUri = persistedUri)
                    }
                }
                finalMenu = finalMenu.withResolvedMetadata(rawText)
                if (outcome.consumedAiQuota) {
                    preferencesRepo.recordDeepScanUsage(
                        usedGraceBuffer = usingGraceBuffer,
                        usedFallbackCascade = outcome.usedFallbackCascade
                    )
                    if (usingGraceBuffer) {
                        val leftAfter = (currentQuota.remainingGraceScans - 1).coerceAtLeast(0)
                        finalMenu = finalMenu.copy(
                            fallbackReason = "Emergency Table Grace Buffer used ($leftAfter grace left) so your meal isn't interrupted."
                        )
                    }
                } else if (finalMenu.engineUsed == AnalysisEngine.OFFLINE_CULTURAL_FALLBACK) {
                    preferencesRepo.recordOfflineMenuDecoded()
                }
                historyRepo.saveMenuAndCacheDishes(finalMenu)
                preferencesRepo.incrementSuccessfulCoreOp()
                logEvent(
                    if (finalMenu.engineUsed == AnalysisEngine.OFFLINE_CULTURAL_FALLBACK) {
                        AppEventType.MENU_SCAN_OFFLINE
                    } else {
                        AppEventType.MENU_SCAN_SUCCESS
                    },
                    finalMenu.languageCode
                )
                pendingPostScanPromptCheck = true
                _scanUiState.value = ScanUiState.Ready(menu = finalMenu)
            }

            is MenuAnalysisOutcome.Error -> {
                logEvent(AppEventType.MENU_SCAN_ERROR, outcome.message.take(60))
                _scanUiState.value = ScanUiState.Error(outcome.message)
            }
        }
    }

    /**
     * Stage-2 Progressive On-Demand Hydration:
     * Retries or deepens a single dish from Offline Mode via Room semantic cache or Gemini AI.
     */
    fun retryDeepHydrateSingleDish(dish: DishItem) {
        val currentState = _scanUiState.value as? ScanUiState.Ready ?: return
        val menu = currentState.menu
        if (_hydratingDishId.value != null) return

        viewModelScope.launch {
            _hydratingDishId.value = dish.id
            try {
                // First check dish-level Room semantic cache (0 AI quota!)
                val cached = historyRepo.lookupCachedDish(dish.localName, menu.languageCode)
                if (cached != null) {
                    val fromCache = dish.copy(
                        englishName = cached.englishName,
                        pronunciation = cached.pronunciation,
                        category = cached.category,
                        culturalExplanation = cached.culturalExplanation,
                        referenceVisualDescription = cached.referenceVisualDescription,
                        hiddenIngredients = cached.hiddenIngredientsJoined.split("||").filter { it.isNotBlank() },
                        allergenTags = cached.allergenTagsJoined.split("||").filter { it.isNotBlank() },
                        spiceLevel = cached.spiceLevel,
                        orderPhraseLocal = cached.orderPhraseLocal,
                        orderPhrasePhonetic = cached.orderPhrasePhonetic,
                        isDeepHydrated = true
                    )
                    applyHydratedDish(fromCache, menu.languageCode, "Decoded from local Room translation cache (0 AI quota)!")
                    return@launch
                }

                if (!isOnline.value) {
                    val latest = _scanUiState.value as? ScanUiState.Ready ?: return@launch
                    _scanUiState.value = latest.copy(
                        infoToast = "You're offline — Waiter Card, allergen shield & local audio stay fully usable."
                    )
                    return@launch
                }

                val currentQuota = preferencesRepo.quotaState.first()
                if (currentQuota.resilienceMode == ResilienceTestMode.LIVE_AI && currentQuota.isUserQuotaExhausted) {
                    pendingHydrationDish = dish
                    _showQuotaRecoverySheet.value = true
                    return@launch
                }

                val usingGrace = currentQuota.resilienceMode == ResilienceTestMode.LIVE_AI &&
                    !currentQuota.hasByokKey &&
                    currentQuota.isInGraceBuffer

                val profile = dietaryProfile.value
                val result = aiRepo.hydrateSingleDish(
                    dish = dish,
                    languageName = menu.detectedLanguage,
                    languageCode = menu.languageCode,
                    activeRestrictions = profile.restrictions,
                    customAllergens = profile.customAllergens,
                    resilienceMode = currentQuota.resilienceMode,
                    ecoLiteMode = currentQuota.ecoLiteMode,
                    byokApiKey = preferencesRepo.readByokKey()
                )
                when (result) {
                    is SingleDishHydrationOutcome.Success -> {
                        if (result.consumedAiQuota) {
                            preferencesRepo.recordDeepScanUsage(
                                usedGraceBuffer = usingGrace,
                                usedFallbackCascade = result.usedFallbackCascade
                            )
                        }
                        val badge = when (result.engine) {
                            AnalysisEngine.BYOK_USER_KEY -> "Hydrated via your BYOK Gemini key!"
                            AnalysisEngine.GEMINI_3_5_FLASH_LITE_FAILOVER -> "Hydrated with Eco Flash-Lite!"
                            else -> "Deep cultural breakdown ready!"
                        }
                        applyHydratedDish(result.dish, menu.languageCode, badge)
                    }

                    is SingleDishHydrationOutcome.QuotaFallback -> {
                        val latest = _scanUiState.value as? ScanUiState.Ready ?: return@launch
                        _scanUiState.value = latest.copy(infoToast = result.message)
                    }

                    is SingleDishHydrationOutcome.Error -> {
                        val latest = _scanUiState.value as? ScanUiState.Ready ?: return@launch
                        _scanUiState.value = latest.copy(infoToast = result.message)
                    }
                }
            } finally {
                _hydratingDishId.value = null
            }
        }
    }

    private suspend fun applyHydratedDish(hydrated: DishItem, languageCode: String, toast: String) {
        historyRepo.updateHydratedDish(hydrated, languageCode)
        val latest = _scanUiState.value as? ScanUiState.Ready ?: return
        val updatedDishes = latest.menu.dishes.map {
            if (it.id == hydrated.id) hydrated else it
        }
        val updatedTranslatedContent = ScannedMenu.buildTranslatedSummary(updatedDishes)
        historyRepo.updateMenuTranslatedContent(latest.menu.id, updatedTranslatedContent)
        _scanUiState.value = latest.copy(
            menu = latest.menu.copy(
                dishes = updatedDishes,
                translatedContent = updatedTranslatedContent
            ),
            infoToast = toast
        )
    }

    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
        return try {
            val maxSide = 1280
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(appContext.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val longest = max(info.size.width, info.size.height)
                    if (longest > maxSide && longest > 0) {
                        val scale = maxSide.toFloat() / longest.toFloat()
                        val targetW = (info.size.width * scale).roundToInt().coerceAtLeast(1)
                        val targetH = (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            } else {
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }
                val longest = max(boundsOptions.outWidth, boundsOptions.outHeight)
                var sampleSize = 1
                while (longest / sampleSize > maxSide * 2) {
                    sampleSize *= 2
                }
                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode picked image URI", e)
            null
        }
    }

    private fun sha256Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.take(12).joinToString("") { "%02x".format(it) }
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.unregister()
        speechController.shutdown()
        playBillingManager.destroy()
    }
}
