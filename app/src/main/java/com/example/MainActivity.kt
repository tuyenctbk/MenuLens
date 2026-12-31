package com.example

import com.example.review.InAppReviewAndShareManager

import androidx.activity.result.contract.ActivityResultContracts
import com.example.update.InAppUpdateController
import com.example.update.InAppUpdateHost

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.donation.EngagementState
import com.example.donation.findActivity
import com.example.model.languageDisplayNameFromCode
import com.example.ui.components.DonationSupportBottomSheet
import com.example.ui.components.MenuLensSplashOverlay
import com.example.ui.components.MenuScanningBeamCard
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.components.PickMyMealBottomSheet
import com.example.ui.components.SmartAutoPromptDonationDialog
import com.example.ui.components.SmartAutoSuggestionDialog
import com.example.ui.components.SmartQuotaRecoverySheet
import com.example.ui.screens.CameraScannerScreen
import com.example.ui.screens.DietaryPassScreen
import com.example.ui.screens.DietaryPreferencesScreen
import com.example.ui.screens.LensHomeScreen
import com.example.ui.screens.MenuHistoryScreen
import com.example.ui.screens.MenuResultScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.WaiterCardScreen
import com.example.ui.theme.MenuLensTheme
import com.example.viewmodel.BottomTab
import com.example.viewmodel.MenuLensViewModel
import com.example.viewmodel.ScanUiState

class MainActivity : ComponentActivity() {
    private lateinit var inAppReviewAndShareManager: InAppReviewAndShareManager

    private lateinit var inAppUpdateController: InAppUpdateController

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        inAppUpdateController.handleActivityResult(result.resultCode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        inAppReviewAndShareManager = InAppReviewAndShareManager(this).also {
            it.recordAppLaunch()
        }
        inAppUpdateController = InAppUpdateController(this).also {
            it.attach(inAppUpdateLauncher)
        }
        inAppUpdateController.checkForUpdates(manual = false, autoLaunchFlow = true)
        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            InAppUpdateHost(controller = inAppUpdateController) {

            MenuLensTheme {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    MenuLensApp(hostActivity = this@MainActivity)
                }
            }
        
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStart()
    }

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.resumeStalledUpdateIfNeeded()
    }

    override fun onStop() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onDestroy()
        super.onDestroy()
    }
}

private data class NavDestination(
    val tab: BottomTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val Destinations = listOf(
    NavDestination(BottomTab.LENS, R.string.nav_lens, Icons.Filled.CameraAlt, Icons.Outlined.CameraAlt, "nav_lens"),
    NavDestination(BottomTab.SAVED, R.string.nav_saved, Icons.Filled.History, Icons.Outlined.History, "nav_saved"),
    NavDestination(BottomTab.PROFILE, R.string.nav_profile, Icons.Filled.Shield, Icons.Outlined.Shield, "nav_profile")
)

private enum class ActiveScreenLayer {
    LOADING_PREFS,
    ONBOARDING,
    WAITER_CARD,
    DIETARY_SETTINGS,
    CAMERA,
    SCAN_ANALYZING,
    SCAN_ERROR,
    SCAN_READY,
    HOME_TABS
}

@Composable
fun MenuLensApp(
    viewModel: MenuLensViewModel = viewModel(),
    enableSplash: Boolean = true,
    hostActivity: Activity? = null
) {
    val uiContext = LocalContext.current
    val resolvedHostActivity = hostActivity ?: uiContext.findActivity()
    val shareMessageText = stringResource(R.string.prompt_share_text)
    val shareChooserTitle = stringResource(R.string.profile_share_app)

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isCameraOpen by viewModel.isCameraOpen.collectAsStateWithLifecycle()
    val isDietarySettingsOpen by viewModel.isDietarySettingsOpen.collectAsStateWithLifecycle()
    val scanUiState by viewModel.scanUiState.collectAsStateWithLifecycle()
    val waiterCard by viewModel.waiterCard.collectAsStateWithLifecycle()
    val dietaryProfile by viewModel.dietaryProfile.collectAsStateWithLifecycle()
    val dietaryRestrictions by viewModel.dietaryRestrictions.collectAsStateWithLifecycle()
    val quotaState by viewModel.quotaState.collectAsStateWithLifecycle()
    val savedMenus by viewModel.savedMenus.collectAsStateWithLifecycle()
    val cachedTranslations by viewModel.cachedTranslations.collectAsStateWithLifecycle()
    val favoriteDishes by viewModel.favoriteDishes.collectAsStateWithLifecycle()
    val cachedDishCount by viewModel.cachedDishCount.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val hydratingDishId by viewModel.hydratingDishId.collectAsStateWithLifecycle()
    val engagementState by viewModel.engagementState.collectAsStateWithLifecycle()
    val promptTrackingState by viewModel.promptTrackingState.collectAsStateWithLifecycle()
    val sessionAnalytics by viewModel.sessionAnalytics.collectAsStateWithLifecycle()
    val activeAutoSuggestion by viewModel.activeAutoSuggestion.collectAsStateWithLifecycle()
    val showDonationSheet by viewModel.showDonationSheet.collectAsStateWithLifecycle()
    val showAutoPromptDialog by viewModel.showAutoPromptDialog.collectAsStateWithLifecycle()
    val activeMilestonePrompt by viewModel.activeMilestonePrompt.collectAsStateWithLifecycle()
    val playBillingState by viewModel.playBillingState.collectAsStateWithLifecycle()
    val localizedPlayPrices by viewModel.localizedPlayPrices.collectAsStateWithLifecycle()
    val showQuotaRecoverySheet by viewModel.showQuotaRecoverySheet.collectAsStateWithLifecycle()
    val showSommelierSheet by viewModel.showSommelierSheet.collectAsStateWithLifecycle()
    val sommelierRecommendation by viewModel.sommelierRecommendation.collectAsStateWithLifecycle()
    val isSommelierLoading by viewModel.isSommelierLoading.collectAsStateWithLifecycle()
    val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsStateWithLifecycle()

    var showSplash by rememberSaveable { mutableStateOf(enableSplash) }

    val activeLayer = when {
        hasCompletedOnboarding == null -> ActiveScreenLayer.LOADING_PREFS
        hasCompletedOnboarding == false -> ActiveScreenLayer.ONBOARDING
        waiterCard != null -> ActiveScreenLayer.WAITER_CARD
        isDietarySettingsOpen -> ActiveScreenLayer.DIETARY_SETTINGS
        isCameraOpen -> ActiveScreenLayer.CAMERA
        scanUiState is ScanUiState.Analyzing -> ActiveScreenLayer.SCAN_ANALYZING
        scanUiState is ScanUiState.Error -> ActiveScreenLayer.SCAN_ERROR
        scanUiState is ScanUiState.Ready -> ActiveScreenLayer.SCAN_READY
        else -> ActiveScreenLayer.HOME_TABS
    }

    // Keep system status/navigation bar icons legible on always-dark Camera & Waiter Card layers
    val isDarkTheme = isSystemInDarkTheme()
    val view = LocalView.current
    val forceDarkSystemBars = activeLayer == ActiveScreenLayer.CAMERA || activeLayer == ActiveScreenLayer.WAITER_CARD
    SideEffect {
        val window = resolvedHostActivity?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        val useLightIcons = forceDarkSystemBars || isDarkTheme
        controller.isAppearanceLightStatusBars = !useLightIcons
        controller.isAppearanceLightNavigationBars = !useLightIcons
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = activeLayer,
            transitionSpec = {
                val easing = FastOutSlowInEasing
                when {
                    // Modal full-screen overlays slide up smoothly
                    targetState == ActiveScreenLayer.CAMERA || targetState == ActiveScreenLayer.WAITER_CARD -> {
                        (slideInVertically(tween(300, easing = easing)) { it / 5 } +
                            fadeIn(tween(240))) togetherWith fadeOut(tween(180))
                    }
                    initialState == ActiveScreenLayer.CAMERA || initialState == ActiveScreenLayer.WAITER_CARD -> {
                        fadeIn(tween(220)) togetherWith
                            (slideOutVertically(tween(240, easing = easing)) { it / 6 } + fadeOut(tween(200)))
                    }
                    // Push-in detail screens slide horizontally
                    targetState == ActiveScreenLayer.DIETARY_SETTINGS || targetState == ActiveScreenLayer.SCAN_READY -> {
                        (slideInHorizontally(tween(280, easing = easing)) { it / 5 } +
                            fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(tween(240, easing = easing)) { -it / 10 } + fadeOut(tween(180)))
                    }
                    initialState == ActiveScreenLayer.DIETARY_SETTINGS || initialState == ActiveScreenLayer.SCAN_READY -> {
                        (slideInHorizontally(tween(260, easing = easing)) { -it / 10 } +
                            fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(240, easing = easing)) { it / 5 } + fadeOut(tween(180)))
                    }
                    // Finishing onboarding transitions into Home with a gentle scale-in reveal
                    initialState == ActiveScreenLayer.ONBOARDING && targetState == ActiveScreenLayer.HOME_TABS -> {
                        (fadeIn(tween(320, easing = easing)) + scaleIn(tween(320, easing = easing), initialScale = 0.96f)) togetherWith
                            fadeOut(tween(220))
                    }
                    else -> {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    }
                }
            },
            label = "root_screen_transition"
        ) { layer ->
            when (layer) {
                ActiveScreenLayer.LOADING_PREFS -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }

                ActiveScreenLayer.ONBOARDING -> {
                    OnboardingScreen(
                        dietaryProfile = dietaryProfile,
                        onToggleRestriction = viewModel::toggleDietaryRestriction,
                        onComplete = viewModel::completeOnboarding
                    )
                }

                ActiveScreenLayer.WAITER_CARD -> {
                    val currentPayload = waiterCard ?: return@AnimatedContent
                    WaiterCardScreen(
                        payload = currentPayload,
                        activeRestrictions = dietaryProfile.restrictions,
                        customAllergens = dietaryProfile.customAllergens,
                        speechState = speechState,
                        onQuantityChange = viewModel::updateWaiterQuantity,
                        onToggleMildSpice = viewModel::toggleWaiterMildSpice,
                        onSpeak = { phrase ->
                            viewModel.speakPhrase(phrase, currentPayload.languageCode, currentPayload.dish.id)
                        },
                        onStopSpeak = viewModel::stopSpeaking,
                        onClose = viewModel::closeWaiterCard
                    )
                }

                ActiveScreenLayer.CAMERA -> {
                    CameraScannerScreen(
                        onBitmapCaptured = viewModel::analyzeCapturedBitmap,
                        onClose = viewModel::closeCamera,
                        dietaryProfile = dietaryProfile,
                        onOpenDietarySettings = viewModel::openDietarySettings
                    )
                }

                ActiveScreenLayer.DIETARY_SETTINGS -> {
                    DietaryPreferencesScreen(
                        profile = dietaryProfile,
                        onToggleRestriction = viewModel::toggleDietaryRestriction,
                        onAddCustomAllergen = viewModel::addCustomAllergen,
                        onRemoveCustomAllergen = viewModel::removeCustomAllergen,
                        onToggleStrictHiddenAlerts = viewModel::setStrictHiddenAlerts,
                        onTogglePrioritizeSafeDishes = viewModel::setPrioritizeSafeDishes,
                        onClearAll = viewModel::clearAllDietaryPreferences,
                        onNavigateBack = viewModel::closeDietarySettings
                    )
                }

                ActiveScreenLayer.SCAN_ANALYZING -> {
                    val stage = (scanUiState as? ScanUiState.Analyzing)?.stageMessage
                        ?: "Decoding menu..."
                    BackHandler(onBack = viewModel::closeScanResult)
                    MenuScanningBeamCard(stageMessage = stage)
                }

                ActiveScreenLayer.SCAN_ERROR -> {
                    val errorMsg = (scanUiState as? ScanUiState.Error)?.message
                        ?: "Menu analysis failed."
                    BackHandler(onBack = viewModel::closeScanResult)
                    MenuErrorScreen(
                        message = errorMsg,
                        onDismiss = viewModel::closeScanResult,
                        onOpenHistory = {
                            viewModel.closeScanResult()
                            viewModel.selectTab(BottomTab.SAVED)
                        }
                    )
                }

                ActiveScreenLayer.SCAN_READY -> {
                    val readyState = scanUiState as? ScanUiState.Ready ?: return@AnimatedContent
                    val showPostOpSupportCard = remember(engagementState) {
                        engagementState.shouldShowPostOperationSupportCard(System.currentTimeMillis())
                    }
                    MenuResultScreen(
                        menu = readyState.menu,
                        infoToast = readyState.infoToast,
                        dietaryProfile = dietaryProfile,
                        isOnline = isOnline,
                        speechState = speechState,
                        hydratingDishId = hydratingDishId,
                        showPostOperationSupportCard = showPostOpSupportCard,
                        onBack = viewModel::closeScanResult,
                        onClearToast = viewModel::clearScanInfoToast,
                        onSpeakDish = { dish ->
                            val spoken = dish.orderPhraseLocal.ifBlank { dish.localName }
                            viewModel.speakPhrase(spoken, readyState.menu.languageCode, dish.id)
                        },
                        onStopSpeak = viewModel::stopSpeaking,
                        onToggleFavorite = viewModel::toggleDishFavorite,
                        onShowWaiterCard = { dish, qty ->
                            viewModel.openWaiterCard(
                                dish = dish,
                                languageCode = readyState.menu.languageCode,
                                languageName = readyState.menu.detectedLanguage,
                                quantity = qty
                            )
                        },
                        onRetryHydrateDish = viewModel::retryDeepHydrateSingleDish,
                        onOpenDietarySettings = viewModel::openDietarySettings,
                        onOpenPassSettings = {
                            viewModel.closeScanResult()
                            viewModel.selectTab(BottomTab.PROFILE)
                        },
                        onOpenSupportSheet = viewModel::openDonationSheet,
                        onDismissSupportCard = viewModel::dismissHomeDonationBanner,
                        onOpenPickMyMeal = viewModel::openSommelierSheet
                    )
                }

                ActiveScreenLayer.HOME_TABS -> {
                    BackHandler(enabled = selectedTab != BottomTab.LENS) {
                        viewModel.selectTab(BottomTab.LENS)
                    }
                    // Adaptive Layout: NavigationRail on Medium/Expanded widths, NavigationBar on Compact phones
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavRail = maxWidth >= 640.dp

                        if (useNavRail) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                            ) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Spacer(Modifier.height(12.dp))
                                    Destinations.forEach { dest ->
                                        val isSelected = selectedTab == dest.tab
                                        NavigationRailItem(
                                            selected = isSelected,
                                            onClick = { viewModel.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(dest.labelRes)) },
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    TabContent(
                                        selectedTab = selectedTab,
                                        viewModel = viewModel,
                                        quotaState = quotaState,
                                        engagementState = engagementState,
                                        dietaryProfile = dietaryProfile,
                                        savedMenus = savedMenus,
                                        cachedTranslations = cachedTranslations,
                                        favoriteDishes = favoriteDishes,
                                        cachedDishCount = cachedDishCount,
                                        isOnline = isOnline,
                                        speechState = speechState,
                                        completedOpThisSession = sessionAnalytics.sessionPositiveOps > 0,
                                        totalLoggedEvents = promptTrackingState.totalEventsLogged,
                                        sessionLoggedEvents = sessionAnalytics.totalSessionEvents,
                                        onManualShare = {
                                            viewModel.manualShareApp(uiContext, shareMessageText, shareChooserTitle)
                                        },
                                        onManualRate = { viewModel.manualRateApp(uiContext) },
                                        onManualCheckUpdates = { viewModel.manualCheckUpdates(uiContext) }
                                    )
                                }
                            }
                        } else {
                            Scaffold(
                                contentWindowInsets = WindowInsets.safeDrawing,
                                bottomBar = {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Destinations.forEach { dest ->
                                            val isSelected = selectedTab == dest.tab
                                            NavigationBarItem(
                                                selected = isSelected,
                                                onClick = { viewModel.selectTab(dest.tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = stringResource(dest.labelRes)
                                                    )
                                                },
                                                label = { Text(stringResource(dest.labelRes)) },
                                                modifier = Modifier.testTag(dest.testTag)
                                            )
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    TabContent(
                                        selectedTab = selectedTab,
                                        viewModel = viewModel,
                                        quotaState = quotaState,
                                        engagementState = engagementState,
                                        dietaryProfile = dietaryProfile,
                                        savedMenus = savedMenus,
                                        cachedTranslations = cachedTranslations,
                                        favoriteDishes = favoriteDishes,
                                        cachedDishCount = cachedDishCount,
                                        isOnline = isOnline,
                                        speechState = speechState,
                                        completedOpThisSession = sessionAnalytics.sessionPositiveOps > 0,
                                        totalLoggedEvents = promptTrackingState.totalEventsLogged,
                                        sessionLoggedEvents = sessionAnalytics.totalSessionEvents,
                                        onManualShare = {
                                            viewModel.manualShareApp(uiContext, shareMessageText, shareChooserTitle)
                                        },
                                        onManualRate = { viewModel.manualRateApp(uiContext) },
                                        onManualCheckUpdates = { viewModel.manualCheckUpdates(uiContext) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val suggestion = activeAutoSuggestion
        val milestone = activeMilestonePrompt
        val canShowEngagementPrompt = !showSplash && hasCompletedOnboarding == true
        if (suggestion != null && canShowEngagementPrompt) {
            SmartAutoSuggestionDialog(
                type = suggestion,
                onAccept = {
                    viewModel.acceptAutoSuggestion(
                        context = uiContext,
                        type = suggestion,
                        shareText = shareMessageText,
                        shareTitle = shareChooserTitle
                    )
                },
                onLater = { viewModel.dismissAutoSuggestionLater(suggestion) },
                onNeverAsk = { viewModel.optOutAutoSuggestion(suggestion) }
            )
        } else if (milestone != null && canShowEngagementPrompt) {
            MilestoneCelebrationDialog(
                milestone = milestone,
                onSupportClick = { viewModel.acceptMilestoneSupport(milestone) },
                onDismissClick = { viewModel.dismissMilestonePrompt(milestone) }
            )
        } else if (showAutoPromptDialog && canShowEngagementPrompt) {
            SmartAutoPromptDonationDialog(
                successfulOps = engagementState.successfulCoreOps,
                onSupportClick = viewModel::acceptAutoPromptSupport,
                onLaterClick = viewModel::dismissAutoPromptDialog,
                onNeverAskClick = viewModel::optOutDonationPrompts
            )
        }

        if (showDonationSheet) {
            DonationSupportBottomSheet(
                hostActivity = resolvedHostActivity,
                isActiveSupporter = engagementState.isActiveSupporter,
                playBillingState = playBillingState,
                localizedPlayPrices = localizedPlayPrices,
                onDismiss = viewModel::closeDonationSheet,
                onLaunchPlayDonation = viewModel::launchPlayDonation,
                onResetPlayNotice = viewModel::resetPlayBillingNotice
            )
        }

        if (showQuotaRecoverySheet) {
            SmartQuotaRecoverySheet(
                quota = quotaState,
                onDismiss = viewModel::dismissQuotaRecoverySheet,
                onClaimDailyGrace = viewModel::claimDailyGraceCredits,
                onEnableEcoLite = { viewModel.setEcoLiteMode(true) },
                onContinueOffline = viewModel::continuePendingScanOffline,
                onOpenPassAndByok = {
                    viewModel.dismissQuotaRecoverySheet()
                    viewModel.closeScanResult()
                    viewModel.selectTab(BottomTab.PROFILE)
                }
            )
        }

        val readyMenuForSommelier = (scanUiState as? ScanUiState.Ready)?.menu
        if (showSommelierSheet && readyMenuForSommelier != null) {
            PickMyMealBottomSheet(
                restaurantTitle = readyMenuForSommelier.restaurantTitle,
                languageName = readyMenuForSommelier.detectedLanguage,
                activeRestrictions = dietaryRestrictions,
                recommendation = sommelierRecommendation,
                isLoading = isSommelierLoading,
                speechState = speechState,
                onCurateMeal = viewModel::curateMeal,
                onSpeakCombinedOrder = { phrase ->
                    viewModel.speakPhrase(phrase, readyMenuForSommelier.languageCode, "sommelier_order")
                },
                onStopSpeak = viewModel::stopSpeaking,
                onSelectDish = { dish ->
                    viewModel.closeSommelierSheet()
                    viewModel.openWaiterCard(
                        dish = dish,
                        languageCode = readyMenuForSommelier.languageCode,
                        languageName = readyMenuForSommelier.detectedLanguage,
                        quantity = 1
                    )
                },
                onDismiss = viewModel::closeSommelierSheet
            )
        }

        MenuLensSplashOverlay(
            visible = showSplash,
            onDismiss = { showSplash = false }
        )
    }
}

@Composable
private fun TabContent(
    selectedTab: BottomTab,
    viewModel: MenuLensViewModel,
    quotaState: com.example.model.QuotaState,
    engagementState: EngagementState,
    dietaryProfile: com.example.model.DietaryProfile,
    savedMenus: List<com.example.model.ScannedMenu>,
    cachedTranslations: List<com.example.model.CachedTranslation>,
    favoriteDishes: List<Pair<com.example.model.DishItem, String>>,
    cachedDishCount: Int,
    isOnline: Boolean,
    speechState: com.example.audio.SpeechUiState,
    completedOpThisSession: Boolean,
    totalLoggedEvents: Int,
    sessionLoggedEvents: Int,
    onManualShare: () -> Unit,
    onManualRate: () -> Unit,
    onManualCheckUpdates: () -> Unit
) {
    Crossfade(
        targetState = selectedTab,
        animationSpec = tween(200),
        label = "tab_crossfade"
    ) { tab ->
        when (tab) {
            BottomTab.LENS -> LensHomeScreen(
                quotaState = quotaState,
                engagementState = engagementState,
                dietaryProfile = dietaryProfile,
                savedMenus = savedMenus,
                isOnline = isOnline,
                cachedDishCount = cachedDishCount,
                onOpenCamera = viewModel::openCamera,
                onPhotoPicked = viewModel::analyzePickedImageUri,
                onPasteMenuSubmit = { title, text -> viewModel.analyzePastedMenuText(text, title) },
                onOpenSavedMenu = viewModel::openSavedMenu,
                onOpenHistoryTab = { viewModel.selectTab(BottomTab.SAVED) },
                onOpenDietarySettings = viewModel::openDietarySettings,
                onOpenProfileTab = { viewModel.selectTab(BottomTab.PROFILE) },
                onOpenSupportSheet = viewModel::openDonationSheet,
                onDismissSupportBanner = viewModel::dismissHomeDonationBanner,
                onEnableEcoLite = { viewModel.setEcoLiteMode(true) },
                completedOpThisSession = completedOpThisSession
            )

            BottomTab.SAVED -> MenuHistoryScreen(
                savedMenus = savedMenus,
                cachedTranslations = cachedTranslations,
                favoriteDishes = favoriteDishes,
                dietaryProfile = dietaryProfile,
                speechState = speechState,
                isOnline = isOnline,
                onOpenMenu = viewModel::openSavedMenu,
                onDeleteMenu = viewModel::deleteSavedMenu,
                onSpeakTranslation = { translation ->
                    val spoken = translation.orderPhraseLocal.ifBlank { translation.localName }
                    viewModel.speakPhrase(spoken, translation.languageCode, translation.normalizedKey)
                },
                onStopSpeak = viewModel::stopSpeaking,
                onOpenTranslationWaiterCard = { translation ->
                    viewModel.openWaiterCard(
                        dish = translation.toDishItem(),
                        languageCode = translation.languageCode,
                        languageName = languageDisplayNameFromCode(translation.languageCode),
                        quantity = 1
                    )
                },
                onDeleteCachedTranslation = viewModel::deleteCachedTranslation,
                onOpenFavoriteWaiterCard = { dish, langCode ->
                    viewModel.openWaiterCard(dish, langCode, languageDisplayNameFromCode(langCode), 1)
                },
                onToggleFavorite = viewModel::toggleDishFavorite,
                onGoToLens = { viewModel.selectTab(BottomTab.LENS) },
                onOpenDietarySettings = viewModel::openDietarySettings
            )

            BottomTab.PROFILE -> DietaryPassScreen(
                dietaryProfile = dietaryProfile,
                quotaState = quotaState,
                engagementState = engagementState,
                cachedDishCount = cachedDishCount,
                onOpenDietarySettings = viewModel::openDietarySettings,
                onToggleRestriction = viewModel::toggleDietaryRestriction,
                onOpenSupportSheet = viewModel::openDonationSheet,
                onToggleEcoLite = viewModel::setEcoLiteMode,
                onClaimDailyGrace = { viewModel.claimDailyGraceCredits() },
                onSaveByokKey = viewModel::saveByokKey,
                onClearByokKey = viewModel::clearByokKey,
                onReplayOnboarding = viewModel::replayOnboarding,
                onShareApp = onManualShare,
                onRateApp = onManualRate,
                onCheckUpdates = onManualCheckUpdates,
                totalLoggedEvents = totalLoggedEvents,
                sessionLoggedEvents = sessionLoggedEvents
            )
        }
    }
}

@Composable
private fun MenuErrorScreen(
    message: String,
    onDismiss: () -> Unit,
    onOpenHistory: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = stringResource(R.string.error_decode_title),
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.error_decode_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("error_try_again_button")
                ) {
                    Text(stringResource(R.string.error_back_lens))
                }
                OutlinedButton(
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("error_open_history_button")
                ) {
                    Text(stringResource(R.string.history_title))
                }
            }
        }
    }
}
