package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.SpeechUiState
import com.example.model.AnalysisEngine
import com.example.model.DietaryProfile
import com.example.model.DishItem
import com.example.model.SafetyStatus
import com.example.model.ScannedMenu
import com.example.ui.components.EditorialDishCard
import com.example.ui.components.EngineBadgeChip
import com.example.ui.components.PostOperationSupportCard
import com.example.ui.components.SafetyBadge
import com.example.ui.components.SpeakingSoundwaveBars
import com.example.ui.components.SpiceIndicator
import com.example.ui.theme.LocalDiningSafetyColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MenuResultScreen(
    menu: ScannedMenu,
    infoToast: String?,
    dietaryProfile: DietaryProfile,
    isOnline: Boolean,
    speechState: SpeechUiState,
    hydratingDishId: String?,
    showPostOperationSupportCard: Boolean,
    onBack: () -> Unit,
    onClearToast: () -> Unit,
    onSpeakDish: (DishItem) -> Unit,
    onStopSpeak: () -> Unit,
    onToggleFavorite: (DishItem) -> Unit,
    onShowWaiterCard: (DishItem, Int) -> Unit,
    onRetryHydrateDish: (DishItem) -> Unit,
    onOpenDietarySettings: () -> Unit,
    onOpenPassSettings: () -> Unit,
    onOpenSupportSheet: () -> Unit,
    onDismissSupportCard: () -> Unit,
    onOpenPickMyMeal: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val safetyColors = LocalDiningSafetyColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(infoToast) {
        if (!infoToast.isNullOrBlank()) {
            snackbarHostState.showSnackbar(infoToast)
            onClearToast()
        }
    }

    var selectedFilter by rememberSaveable(menu.id) { mutableStateOf("All") }
    var searchVisible by rememberSaveable(menu.id) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(menu.id) { mutableStateOf("") }
    var selectedDishId by rememberSaveable(menu.id) { mutableStateOf<String?>(null) }
    var showZoomPhotoDialog by remember { mutableStateOf(false) }
    var showHighlightOverlays by rememberSaveable(menu.id) { mutableStateOf(true) }
    var showOcrMetadata by rememberSaveable(menu.id) { mutableStateOf(false) }

    val selectedDish = remember(menu.dishes, selectedDishId) {
        menu.dishes.find { it.id == selectedDishId }
    }

    val riskCounts = remember(menu.dishes, dietaryProfile) {
        var high = 0
        var caution = 0
        var safe = 0
        menu.dishes.forEach { dish ->
            when (dish.evaluateSafety(dietaryProfile).status) {
                SafetyStatus.AVOID -> high++
                SafetyStatus.CAUTION -> caution++
                SafetyStatus.SAFE -> safe++
            }
        }
        Triple(high, caution, safe)
    }
    val highRiskCount = riskCounts.first
    val cautionCount = riskCounts.second
    val safeCount = riskCounts.third

    val categories = remember(menu.dishes, dietaryProfile, highRiskCount, cautionCount) {
        buildList {
            add("All")
            if (dietaryProfile.hasActiveRules) {
                if (highRiskCount > 0 || cautionCount > 0) add("High Risk")
                add("Safe For Me")
            }
            menu.dishes.map { it.category }.distinct().forEach { add(it) }
        }
    }

    LaunchedEffect(categories) {
        if (selectedFilter !in categories) {
            selectedFilter = "All"
        }
    }

    val filteredDishes = remember(menu.dishes, selectedFilter, searchQuery, dietaryProfile) {
        val q = searchQuery.trim().lowercase()
        val matching = menu.dishes.filter { dish ->
            val safetyStatus = dish.evaluateSafety(dietaryProfile).status
            val matchesFilter = when (selectedFilter) {
                "All" -> true
                "High Risk" -> safetyStatus == SafetyStatus.AVOID || safetyStatus == SafetyStatus.CAUTION
                "Safe For Me" -> safetyStatus == SafetyStatus.SAFE
                else -> dish.category == selectedFilter
            }
            val matchesSearch = q.isBlank() ||
                dish.localName.lowercase().contains(q) ||
                dish.englishName.lowercase().contains(q) ||
                dish.culturalExplanation.lowercase().contains(q) ||
                dish.hiddenIngredients.any { it.lowercase().contains(q) }
            matchesFilter && matchesSearch
        }
        if (dietaryProfile.hasActiveRules && dietaryProfile.prioritizeSafeDishes) {
            matching.sortedBy { dish ->
                when (dish.evaluateSafety(dietaryProfile).status) {
                    SafetyStatus.SAFE -> 0
                    SafetyStatus.CAUTION -> 1
                    SafetyStatus.AVOID -> 2
                }
            }
        } else {
            matching
        }
    }

    val hasMenuImage = menu.sampleDrawableName == "img_sample_menu_tokyo" || !menu.sourceImageUri.isNullOrBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = menu.restaurantTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleLine = remember(menu.cuisineType, menu.detectedLanguage) {
                            if (menu.cuisineType.contains(menu.detectedLanguage, ignoreCase = true)) {
                                menu.cuisineType
                            } else {
                                "${menu.cuisineType} · ${menu.detectedLanguage}"
                            }
                        }
                        Text(
                            text = subtitleLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("result_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) searchQuery = ""
                        },
                        modifier = Modifier.testTag("result_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = if (searchVisible) "Close dish search" else "Search dishes in menu"
                        )
                    }
                    EngineBadgeChip(
                        engine = menu.engineUsed,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Expandable inline search field
                item {
                    AnimatedVisibility(
                        visible = searchVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Filter dishes by name, ingredient, or English...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                                .testTag("result_search_input")
                        )
                    }
                }

                // Compact Quota / Failover / Cache Notice Strip
                if (!menu.fallbackReason.isNullOrBlank()) {
                    item {
                        val isOffline = menu.engineUsed == AnalysisEngine.OFFLINE_CULTURAL_FALLBACK
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = if (isOffline) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                            else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(
                                1.dp,
                                if (isOffline) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fallback_status_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = if (isOffline) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = menu.fallbackReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOffline) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.onTertiaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isOffline) {
                                    TextButton(
                                        onClick = onOpenPassSettings,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("banner_manage_pass_button")
                                    ) {
                                        Text(
                                            text = "Pass",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Menu photo thumbnail (tap to zoom) + Cultural Etiquette Card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when {
                                menu.sampleDrawableName == "img_sample_menu_tokyo" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable { showZoomPhotoDialog = true }
                                            .testTag("menu_photo_thumbnail")
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_sample_menu_tokyo_1796451953939),
                                            contentDescription = "Tap to inspect Tokyo menu photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xAA000000)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ZoomIn,
                                                contentDescription = "Zoom menu photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                !menu.sourceImageUri.isNullOrBlank() -> {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable { showZoomPhotoDialog = true }
                                            .testTag("menu_photo_thumbnail")
                                    ) {
                                        AsyncImage(
                                            model = menu.sourceImageUri,
                                            contentDescription = "Tap to inspect scanned menu photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xAA000000)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ZoomIn,
                                                contentDescription = "Zoom menu photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.TipsAndUpdates,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasMenuImage) "Local Etiquette · Tap photo to zoom" else "Local Dining Etiquette",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = menu.diningEtiquetteTip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Expandable Offline OCR Text & Saved Metadata Card
                if (menu.rawOcrText.isNotBlank()) {
                    item(key = "saved_ocr_metadata") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_ocr_metadata_card")
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showOcrMetadata = !showOcrMetadata }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("toggle_ocr_metadata_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Saved OCR Text & Offline Record",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (!menu.sourceImageUri.isNullOrBlank() || menu.sampleDrawableName != null) {
                                                "Photo, OCR text & translations saved on-device"
                                            } else {
                                                "OCR text & translations saved on-device"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showOcrMetadata) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = if (showOcrMetadata) "Collapse OCR metadata" else "Expand OCR metadata",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AnimatedVisibility(
                                    visible = showOcrMetadata,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            text = "Captured Menu OCR Text",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = MaterialTheme.shapes.medium,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = menu.rawOcrText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                        if (menu.translatedContent.isNotBlank()) {
                                            Text(
                                                text = "Offline Translated Summary",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = menu.translatedContent,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Scoped "Pick My Meal" Tableside Sommelier CTA
                if (menu.dishes.size >= 2) {
                    item(key = "pick_my_meal_cta") {
                        FilledTonalButton(
                            onClick = onOpenPickMyMeal,
                            shape = MaterialTheme.shapes.large,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_pick_my_meal_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pick My Meal for Me (Smart Pairing)")
                        }
                    }
                }

                // Dietary Risk Summary & 1-Tap Profile Control
                item(key = "dietary_risk_summary") {
                    if (dietaryProfile.hasActiveRules) {
                        val hasDanger = highRiskCount > 0
                        Surface(
                            color = if (hasDanger) {
                                safetyColors.avoidContainer.copy(alpha = 0.45f)
                            } else {
                                safetyColors.safeContainer.copy(alpha = 0.45f)
                            },
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(
                                1.25.dp,
                                if (hasDanger) safetyColors.avoidContent.copy(alpha = 0.5f)
                                else safetyColors.safeContent.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("result_dietary_summary_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (hasDanger) Icons.Filled.Dangerous else Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = if (hasDanger) safetyColors.avoidContent else safetyColors.safeContent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = if (hasDanger) {
                                                    "$highRiskCount High-Risk Dish${if (highRiskCount == 1) "" else "es"} Flagged"
                                                } else {
                                                    "No Direct Allergen Conflicts Found"
                                                },
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (hasDanger) safetyColors.avoidContent else safetyColors.safeContent
                                            )
                                            Text(
                                                text = "$safeCount Safe · $cautionCount Check Kitchen · ${dietaryProfile.totalActiveCount} active rule(s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = onOpenDietarySettings,
                                        modifier = Modifier.testTag("result_edit_dietary_profile_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tune,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ColorOverlayDotBadge(
                                        label = "Safe $safeCount",
                                        dotColor = safetyColors.safeContent,
                                        containerColor = safetyColors.safeContainer
                                    )
                                    ColorOverlayDotBadge(
                                        label = "Caution $cautionCount",
                                        dotColor = safetyColors.cautionContent,
                                        containerColor = safetyColors.cautionContainer
                                    )
                                    ColorOverlayDotBadge(
                                        label = "Risk $highRiskCount",
                                        dotColor = safetyColors.avoidContent,
                                        containerColor = safetyColors.avoidContainer
                                    )
                                    Surface(
                                        onClick = { showHighlightOverlays = !showHighlightOverlays },
                                        shape = RoundedCornerShape(100.dp),
                                        color = if (showHighlightOverlays) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        modifier = Modifier.testTag("toggle_color_overlays_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Layers,
                                                contentDescription = "Toggle color-coded highlight overlays",
                                                tint = if (showHighlightOverlays) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (showHighlightOverlays) "Overlays On" else "Overlays Off",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (showHighlightOverlays) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = onOpenDietarySettings,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("result_setup_dietary_profile_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Color-Coded Dietary Overlays",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Toggle Gluten-Free, Nut-Free, or Vegan to auto-highlight safe & high-risk dishes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Preferences",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Course & Dietary Filter Chips
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories) { category ->
                            val chipLabel = when (category) {
                                "High Risk" -> "High Risk (${highRiskCount + cautionCount})"
                                "Safe For Me" -> "Safe For Me ($safeCount)"
                                else -> category
                            }
                            FilterChip(
                                selected = selectedFilter == category,
                                onClick = { selectedFilter = category },
                                label = { Text(chipLabel) },
                                modifier = Modifier.testTag("filter_chip_$category")
                            )
                        }
                    }
                }

                // Decoded Dish Cards with smooth item placement animations
                if (filteredDishes.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Restaurant,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "No dishes match your filter",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Try switching back to 'All' or clearing your search query.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredDishes, key = { it.id }) { dish ->
                        val isDishSpeaking = speechState.isSpeaking && speechState.speakingId == dish.id
                        EditorialDishCard(
                            dish = dish,
                            dietaryProfile = dietaryProfile,
                            isSpeaking = isDishSpeaking,
                            onCardClick = { selectedDishId = dish.id },
                            onSpeakClick = {
                                if (isDishSpeaking) onStopSpeak() else onSpeakDish(dish)
                            },
                            onFavoriteClick = { onToggleFavorite(dish) },
                            showColorOverlay = showHighlightOverlays,
                            modifier = Modifier.animateItem()
                        )
                    }

                    if (showPostOperationSupportCard) {
                        item(key = "post_operation_support") {
                            PostOperationSupportCard(
                                onSupportClick = onOpenSupportSheet,
                                onDismissClick = onDismissSupportCard
                            )
                        }
                    }
                }
            }
        }
    }

    // Full-Screen Zoomable Menu Photo Preview
    if (showZoomPhotoDialog && hasMenuImage) {
        MenuPhotoZoomDialog(
            sampleDrawableName = menu.sampleDrawableName,
            sourceImageUri = menu.sourceImageUri,
            onDismiss = { showZoomPhotoDialog = false }
        )
    }

    // Detailed Cultural Dish Sheet
    if (selectedDish != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedDishId = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            val isSelectedSpeaking = speechState.isSpeaking && speechState.speakingId == selectedDish.id
            DishCulturalDetailSheet(
                dish = selectedDish,
                languageName = menu.detectedLanguage,
                dietaryProfile = dietaryProfile,
                isOnline = isOnline,
                isSpeaking = isSelectedSpeaking,
                isHydrating = hydratingDishId == selectedDish.id,
                onSpeak = {
                    if (isSelectedSpeaking) onStopSpeak() else onSpeakDish(selectedDish)
                },
                onShowWaiterCard = { qty ->
                    selectedDishId = null
                    onShowWaiterCard(selectedDish, qty)
                },
                onRetryHydrate = { onRetryHydrateDish(selectedDish) }
            )
        }
    }
}

@Composable
private fun MenuPhotoZoomDialog(
    sampleDrawableName: String?,
    sourceImageUri: String?,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = newScale
        offset = if (newScale > 1f) offset + panChange else Offset.Zero
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clickable {
                    if (scale <= 1.05f) {
                        onDismiss()
                    } else {
                        scale = 1f
                        offset = Offset.Zero
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .transformable(state = transformState)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (sampleDrawableName == "img_sample_menu_tokyo") {
                    Image(
                        painter = painterResource(id = R.drawable.img_sample_menu_tokyo_1796451953939),
                        contentDescription = "Original menu photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (!sourceImageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = sourceImageUri,
                        contentDescription = "Original menu photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Surface(
                color = Color(0x99000000),
                contentColor = Color.White,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = if (scale > 1.05f) "Pinch to zoom · Tap to reset" else "Pinch to zoom · Tap to close",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0x88000000))
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close photo zoom", tint = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DishCulturalDetailSheet(
    dish: DishItem,
    languageName: String,
    dietaryProfile: DietaryProfile,
    isOnline: Boolean,
    isSpeaking: Boolean,
    isHydrating: Boolean,
    onSpeak: () -> Unit,
    onShowWaiterCard: (Int) -> Unit,
    onRetryHydrate: () -> Unit
) {
    var quantity by rememberSaveable(dish.id) { mutableIntStateOf(1) }
    val evaluation = dish.evaluateSafety(dietaryProfile)
    val safetyColors = LocalDiningSafetyColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (dietaryProfile.hasActiveRules && evaluation.status == SafetyStatus.AVOID) {
            Surface(
                color = safetyColors.avoidContainer,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.5.dp, safetyColors.avoidContent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_high_risk_alert")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Dangerous,
                        contentDescription = "High risk allergen warning",
                        tint = safetyColors.avoidContent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HIGH-RISK ALLERGEN WARNING",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = safetyColors.avoidContent
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${evaluation.note}. Avoid ordering or verify ingredients directly with your server using the Waiter Card below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = safetyColors.avoidContent
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dish.localName,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = dish.englishName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (dish.pronunciation.isNotBlank()) {
                    Text(
                        text = "Pronounced: /${dish.pronunciation}/",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (dish.price.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = dish.price,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SafetyBadge(evaluation = evaluation, hasActiveProfile = dietaryProfile.hasActiveRules)
            SpiceIndicator(dish.spiceLevel)
            dish.allergenTags.forEach { tag ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = tag.lowercase().replaceFirstChar { it.uppercase() }.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "What It Actually Is",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dish.culturalExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "What Arrives at Your Table",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dish.referenceVisualDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (dish.hiddenIngredients.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Hidden Ingredients & Kitchen Notes",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    dish.hiddenIngredients.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (!dish.isDeepHydrated) {
            FilledTonalButton(
                onClick = onRetryHydrate,
                enabled = !isHydrating,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("retry_hydrate_dish_button")
            ) {
                if (isHydrating) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Decoding cultural details with Gemini...")
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isOnline) stringResource(R.string.action_retry_ai)
                        else "Check Local Room Translation Cache"
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Order Quantity",
                style = MaterialTheme.typography.titleSmall
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (quantity > 1) quantity-- },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("qty_minus_button")
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                }
                Text(
                    text = "${quantity}×",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                IconButton(
                    onClick = { if (quantity < 8) quantity++ },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("qty_plus_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onSpeak,
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("sheet_speak_button")
            ) {
                if (isSpeaking) {
                    SpeakingSoundwaveBars(barColor = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(8.dp))
                    Text("Speaking...")
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Hear $languageName")
                }
            }

            Button(
                onClick = { onShowWaiterCard(quantity) },
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("open_waiter_card_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Fullscreen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_show_waiter))
            }
        }
    }
}

@Composable
private fun ColorOverlayDotBadge(
    label: String,
    dotColor: Color,
    containerColor: Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(100.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = dotColor,
                maxLines = 1
            )
        }
    }
}

