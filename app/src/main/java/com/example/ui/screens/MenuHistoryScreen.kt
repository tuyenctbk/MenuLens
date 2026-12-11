package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.SpeechUiState
import com.example.model.CachedTranslation
import com.example.model.DietaryProfile
import com.example.model.DishItem
import com.example.model.SafetyStatus
import com.example.model.ScannedMenu
import com.example.model.languageDisplayNameFromCode
import com.example.ui.components.EngineBadgeChip
import com.example.ui.components.SafetyBadge
import com.example.ui.components.SpeakingSoundwaveBars
import com.example.ui.theme.LocalDiningSafetyColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MenuHistoryScreen(
    savedMenus: List<ScannedMenu>,
    cachedTranslations: List<CachedTranslation>,
    favoriteDishes: List<Pair<DishItem, String>>,
    dietaryProfile: DietaryProfile,
    speechState: SpeechUiState,
    isOnline: Boolean,
    onOpenMenu: (ScannedMenu) -> Unit,
    onDeleteMenu: (String) -> Unit,
    onSpeakTranslation: (CachedTranslation) -> Unit,
    onStopSpeak: () -> Unit,
    onOpenTranslationWaiterCard: (CachedTranslation) -> Unit,
    onDeleteCachedTranslation: (String) -> Unit,
    onOpenFavoriteWaiterCard: (DishItem, String) -> Unit,
    onToggleFavorite: (DishItem) -> Unit,
    onGoToLens: () -> Unit,
    onOpenDietarySettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedSegment by rememberSaveable { mutableIntStateOf(0) } // 0 = Menus, 1 = Dishes, 2 = Saved
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var menuPendingDelete by remember { mutableStateOf<ScannedMenu?>(null) }

    val q = searchQuery.trim().lowercase()

    val filteredMenus = remember(savedMenus, q) {
        if (q.isBlank()) savedMenus else savedMenus.filter { menu ->
            menu.restaurantTitle.lowercase().contains(q) ||
                menu.detectedLanguage.lowercase().contains(q) ||
                menu.cuisineType.lowercase().contains(q) ||
                menu.rawOcrText.lowercase().contains(q) ||
                menu.translatedContent.lowercase().contains(q) ||
                menu.diningEtiquetteTip.lowercase().contains(q) ||
                menu.dishes.any { it.localName.lowercase().contains(q) || it.englishName.lowercase().contains(q) }
        }
    }

    val filteredTranslations = remember(cachedTranslations, q) {
        if (q.isBlank()) cachedTranslations else cachedTranslations.filter { t ->
            t.localName.lowercase().contains(q) ||
                t.englishName.lowercase().contains(q) ||
                t.culturalExplanation.lowercase().contains(q) ||
                languageDisplayNameFromCode(t.languageCode).lowercase().contains(q)
        }
    }

    val filteredFavorites = remember(favoriteDishes, q) {
        if (q.isBlank()) favoriteDishes else favoriteDishes.filter { (dish, langCode) ->
            dish.localName.lowercase().contains(q) ||
                dish.englishName.lowercase().contains(q) ||
                languageDisplayNameFromCode(langCode).lowercase().contains(q)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("menu_history_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.history_title),
                            style = MaterialTheme.typography.displayMedium
                        )
                        Surface(
                            color = if (isOnline) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (isOnline) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.testTag("offline_storage_status_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Filled.OfflinePin else Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (isOnline) R.string.status_online_cache else R.string.status_offline
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${savedMenus.size} saved ${if (savedMenus.size == 1) "menu" else "menus"} · ${cachedTranslations.size} cached ${if (cachedTranslations.size == 1) "dish" else "dishes"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (onOpenDietarySettings != null) {
                        val safetyColors = LocalDiningSafetyColors.current
                        Surface(
                            onClick = onOpenDietarySettings,
                            color = if (dietaryProfile.hasActiveRules) {
                                safetyColors.safeContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            contentColor = if (dietaryProfile.hasActiveRules) {
                                safetyColors.safeContent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (dietaryProfile.hasActiveRules) safetyColors.safeContent.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.testTag("history_dietary_shield_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (dietaryProfile.hasActiveRules) {
                                        "${stringResource(R.string.dietary_title)} (${dietaryProfile.totalActiveCount})"
                                    } else {
                                        stringResource(R.string.dietary_title)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.history_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("offline_search_clear")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_library_search_input")
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSegment == 0,
                        onClick = { selectedSegment = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        modifier = Modifier.testTag("saved_tab_menus")
                    ) {
                        Text(
                            stringResource(R.string.history_tab_menus, savedMenus.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = selectedSegment == 1,
                        onClick = { selectedSegment = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        modifier = Modifier.testTag("saved_tab_translations")
                    ) {
                        Text(
                            stringResource(R.string.history_tab_dishes, cachedTranslations.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = selectedSegment == 2,
                        onClick = { selectedSegment = 2 },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        modifier = Modifier.testTag("saved_tab_favorites")
                    ) {
                        Text(
                            stringResource(R.string.history_tab_saved, favoriteDishes.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            when (selectedSegment) {
                0 -> {
                    if (filteredMenus.isEmpty()) {
                        item {
                            EmptyHistoryCard(
                                icon = Icons.Filled.History,
                                title = if (q.isBlank()) {
                                    stringResource(R.string.history_empty_title)
                                } else {
                                    "No Matching Menus"
                                },
                                subtitle = if (q.isBlank()) {
                                    stringResource(R.string.history_empty_body)
                                } else {
                                    "No saved menus matched \"$searchQuery\"."
                                },
                                actionLabel = stringResource(
                                    if (q.isBlank()) R.string.history_scan_first else R.string.action_reset
                                ),
                                onAction = if (q.isBlank()) onGoToLens else ({ searchQuery = "" })
                            )
                        }
                    } else {
                        items(filteredMenus, key = { it.id }) { menu ->
                            MenuHistoryCard(
                                menu = menu,
                                dietaryProfile = dietaryProfile,
                                onClick = { onOpenMenu(menu) },
                                onDelete = { menuPendingDelete = menu }
                            )
                        }
                    }
                }

                1 -> {
                    if (filteredTranslations.isEmpty()) {
                        item {
                            EmptyHistoryCard(
                                icon = Icons.Filled.Translate,
                                title = if (q.isBlank()) "No Offline Translations Yet" else "No Matching Translations",
                                subtitle = if (q.isBlank()) {
                                    "As you scan menus, each decoded dish translation, phonetic guide, and allergen breakdown is automatically indexed in Room for offline access."
                                } else {
                                    "No cached dish translations matched \"$searchQuery\"."
                                },
                                actionLabel = if (q.isBlank()) "Scan a Menu" else "Clear Search",
                                onAction = if (q.isBlank()) onGoToLens else ({ searchQuery = "" })
                            )
                        }
                    } else {
                        items(filteredTranslations, key = { it.normalizedKey }) { translation ->
                            val isSpeakingThis = speechState.isSpeaking && speechState.speakingId == translation.normalizedKey
                            CachedTranslationCard(
                                translation = translation,
                                dietaryProfile = dietaryProfile,
                                isSpeaking = isSpeakingThis,
                                onSpeakClick = {
                                    if (isSpeakingThis) onStopSpeak() else onSpeakTranslation(translation)
                                },
                                onWaiterCardClick = { onOpenTranslationWaiterCard(translation) },
                                onDeleteClick = { onDeleteCachedTranslation(translation.normalizedKey) }
                            )
                        }
                    }
                }

                else -> {
                    if (filteredFavorites.isEmpty()) {
                        item {
                            EmptyHistoryCard(
                                icon = Icons.Filled.Bookmark,
                                title = if (q.isBlank()) "No Bookmarked Dishes" else "No Matching Bookmarks",
                                subtitle = if (q.isBlank()) {
                                    "Tap the bookmark icon on any dish to save your go-to travel orders for 1-tap offline Waiter Cards."
                                } else {
                                    "No bookmarked dishes matched \"$searchQuery\"."
                                },
                                actionLabel = if (q.isBlank()) "Explore Menus" else "Clear Search",
                                onAction = if (q.isBlank()) onGoToLens else ({ searchQuery = "" })
                            )
                        }
                    } else {
                        items(filteredFavorites, key = { it.first.id }) { (dish, langCode) ->
                            val evaluation = dish.evaluateSafety(dietaryProfile)
                            val safetyColors = LocalDiningSafetyColors.current
                            val isHighRisk = dietaryProfile.hasActiveRules && evaluation.status == SafetyStatus.AVOID
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isHighRisk) {
                                        safetyColors.avoidContainer.copy(alpha = 0.25f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                ),
                                border = BorderStroke(
                                    if (isHighRisk) 1.5.dp else 1.dp,
                                    if (isHighRisk) safetyColors.avoidContent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dish.localName,
                                            style = MaterialTheme.typography.headlineSmall
                                        )
                                        Text(
                                            text = dish.englishName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        SafetyBadge(
                                            evaluation = evaluation,
                                            hasActiveProfile = dietaryProfile.hasActiveRules
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = { onOpenFavoriteWaiterCard(dish, langCode) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Fullscreen,
                                            contentDescription = "Open waiter card for ${dish.localName}"
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleFavorite(dish) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bookmark,
                                            contentDescription = "Remove bookmark",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = menuPendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { menuPendingDelete = null },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = {
                Text(
                    text = pendingDelete.restaurantTitle,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMenu(pendingDelete.id)
                        menuPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_menu_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { menuPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MenuHistoryCard(
    menu: ScannedMenu,
    dietaryProfile: DietaryProfile,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val safetyColors = LocalDiningSafetyColors.current
    val formattedDate = remember(menu.scannedAt) {
        SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(menu.scannedAt))
    }
    val safetyCounts = remember(menu.dishes, dietaryProfile) {
        if (!dietaryProfile.hasActiveRules) {
            Triple(0, 0, 0)
        } else {
            var avoid = 0
            var caution = 0
            var safe = 0
            menu.dishes.forEach { dish ->
                when (dish.evaluateSafety(dietaryProfile).status) {
                    SafetyStatus.AVOID -> avoid++
                    SafetyStatus.CAUTION -> caution++
                    SafetyStatus.SAFE -> safe++
                }
            }
            Triple(avoid, caution, safe)
        }
    }
    val highRiskCount = safetyCounts.first
    val cautionCount = safetyCounts.second
    val safeCount = safetyCounts.third

    val translatedPreview = remember(menu.translatedContent, menu.dishes) {
        menu.translatedContent
            .lines()
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(" · ")
            .ifBlank {
                menu.dishes.take(2).joinToString(" · ") { "${it.localName} → ${it.englishName}" }
            }
    }
    val ocrSnippet = remember(menu.rawOcrText) {
        menu.rawOcrText
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(" / ")
    }
    val hasPhoto = menu.sampleDrawableName == "img_sample_menu_tokyo" || !menu.sourceImageUri.isNullOrBlank()

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            if (highRiskCount > 0) 1.5.dp else 1.dp,
            if (highRiskCount > 0) safetyColors.avoidContent.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_menu_${menu.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        menu.sampleDrawableName == "img_sample_menu_tokyo" -> {
                            Image(
                                painter = painterResource(id = R.drawable.img_sample_menu_tokyo_1796451953939),
                                contentDescription = "Saved menu thumbnail for ${menu.restaurantTitle}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                        }
                        !menu.sourceImageUri.isNullOrBlank() -> {
                            AsyncImage(
                                model = menu.sourceImageUri,
                                contentDescription = "Saved menu photo for ${menu.restaurantTitle}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                        }
                        else -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestaurantMenu,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = menu.restaurantTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${menu.detectedLanguage} · ${menu.dishes.size} dishes · $formattedDate",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete saved menu",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (translatedPreview.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = translatedPreview,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (ocrSnippet.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "OCR: $ocrSnippet",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (menu.diningEtiquetteTip.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TipsAndUpdates,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = menu.diningEtiquetteTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                EngineBadgeChip(engine = menu.engineUsed)
                if (hasPhoto) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Photo, contentDescription = null, modifier = Modifier.size(13.dp))
                            Text(stringResource(R.string.label_photo), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (menu.rawOcrText.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(13.dp))
                            Text(stringResource(R.string.label_ocr_saved), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (highRiskCount > 0) {
                    Surface(
                        color = safetyColors.avoidContainer,
                        contentColor = safetyColors.avoidContent,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Dangerous,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$highRiskCount ${stringResource(R.string.status_high_risk)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
                if (cautionCount > 0) {
                    Surface(
                        color = safetyColors.cautionContainer,
                        contentColor = safetyColors.cautionContent,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$cautionCount ${stringResource(R.string.status_caution)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
                if (dietaryProfile.hasActiveRules && safeCount > 0) {
                    Surface(
                        color = safetyColors.safeContainer,
                        contentColor = safetyColors.safeContent,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$safeCount ${stringResource(R.string.status_safe)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.history_open_offline),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CachedTranslationCard(
    translation: CachedTranslation,
    dietaryProfile: DietaryProfile,
    isSpeaking: Boolean,
    onSpeakClick: () -> Unit,
    onWaiterCardClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val safetyColors = LocalDiningSafetyColors.current
    val dish = remember(translation) { translation.toDishItem() }
    val evaluation = dish.evaluateSafety(dietaryProfile)
    val isHighRisk = dietaryProfile.hasActiveRules && evaluation.status == SafetyStatus.AVOID
    val langLabel = remember(translation.languageCode) {
        languageDisplayNameFromCode(translation.languageCode)
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isHighRisk) {
                safetyColors.avoidContainer.copy(alpha = 0.24f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            if (isHighRisk) 1.75.dp else 1.dp,
            if (isHighRisk) safetyColors.avoidContent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cached_translation_${translation.normalizedKey}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = translation.localName,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = translation.englishName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (translation.pronunciation.isNotBlank() && translation.pronunciation != translation.localName) {
                        Text(
                            text = "/${translation.pronunciation}/",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Remove cached translation",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (translation.culturalExplanation.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = translation.culturalExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SafetyBadge(evaluation = evaluation, hasActiveProfile = dietaryProfile.hasActiveRules)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = "$langLabel · ${translation.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onSpeakClick,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSpeaking) {
                        SpeakingSoundwaveBars(barColor = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_stop))
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Pronounce ${translation.localName}",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_listen))
                    }
                }
                OutlinedButton(
                    onClick = onWaiterCardClick,
                    modifier = Modifier.weight(1.15f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = "Open waiter card for ${translation.localName}",
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_show_waiter))
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
