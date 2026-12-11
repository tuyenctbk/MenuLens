package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.OfflineDishCatalog
import com.example.donation.EngagementState
import com.example.model.DietaryProfile
import com.example.model.QuotaState
import com.example.model.SampleMenuPreset
import com.example.ui.components.HeaderSupportAction
import com.example.ui.components.HomeCompactDonationBanner
import com.example.ui.components.QuotaSummaryPill
import com.example.ui.components.SoftQuotaNudgeBanner
import com.example.ui.theme.LocalDiningSafetyColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LensHomeScreen(
    quotaState: QuotaState,
    engagementState: EngagementState,
    dietaryProfile: DietaryProfile,
    isOnline: Boolean,
    cachedDishCount: Int,
    onOpenCamera: () -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onPasteMenuSubmit: (title: String, rawText: String) -> Unit,
    onSamplePresetSelected: (SampleMenuPreset) -> Unit,
    onOpenDietarySettings: () -> Unit,
    onOpenProfileTab: () -> Unit,
    onOpenSupportSheet: () -> Unit,
    onDismissSupportBanner: () -> Unit,
    onEnableEcoLite: () -> Unit,
    completedOpThisSession: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showPasteDialog by rememberSaveable { mutableStateOf(false) }
    val showHomeDonationBanner = remember(engagementState, completedOpThisSession) {
        engagementState.shouldShowHomeCompactBanner(
            nowMs = System.currentTimeMillis(),
            completedOpThisSession = completedOpThisSession
        )
    }

    // Zero-permission Android Photo Picker per Google Play Policy
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onPhotoPicked(uri)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Brand Bar, Support Action & Live Quota Status Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HeaderSupportAction(
                            isActiveSupporter = engagementState.isActiveSupporter,
                            onClick = onOpenSupportSheet
                        )
                        QuotaSummaryPill(
                            quota = quotaState,
                            onClick = onOpenProfileTab
                        )
                    }
                }
            }

            // Atmospheric Editorial Hero Card with Primary Camera CTA
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(196.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_bistro_hero_1796451953335),
                                contentDescription = "Evening street-side foreign restaurant table with illuminated menu and noodles",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0xCC18120E)
                                            ),
                                            startY = 120f
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp)
                            ) {
                                Surface(
                                    color = Color(0xD9C2492B),
                                    contentColor = Color.White,
                                    shape = RoundedCornerShape(100.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = stringResource(R.string.home_hero_badge),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.home_hero_headline),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenCamera,
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(vertical = 15.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("snap_menu_camera_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.action_scan_camera),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(vertical = 13.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("import_menu_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = stringResource(R.string.action_pick_photo),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = { showPasteDialog = true },
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(vertical = 13.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("paste_menu_text_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EditNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = stringResource(R.string.action_paste_text),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Dietary Shield Strip
            item {
                val safetyColors = LocalDiningSafetyColors.current
                Card(
                    onClick = onOpenDietarySettings,
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (dietaryProfile.hasActiveRules) safetyColors.avoidContent.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dietary_shield_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = "Dietary shield",
                                    tint = if (dietaryProfile.hasActiveRules) safetyColors.avoidContent else MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (dietaryProfile.hasActiveRules) {
                                        "${stringResource(R.string.dietary_title)} (${dietaryProfile.totalActiveCount})"
                                    } else {
                                        stringResource(R.string.dietary_title)
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = stringResource(R.string.action_edit),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!dietaryProfile.hasActiveRules) {
                            Text(
                                text = "Tap to toggle Gluten-Free, Nut-Free, Vegan, or custom allergens so high-risk dishes are auto-highlighted in red.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                dietaryProfile.restrictions.forEach { restriction ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        shape = RoundedCornerShape(100.dp)
                                    ) {
                                        Text(
                                            text = restriction.shortLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                dietaryProfile.customAllergens.sorted().forEach { custom ->
                                    Surface(
                                        color = safetyColors.avoidContainer,
                                        contentColor = safetyColors.avoidContent,
                                        shape = RoundedCornerShape(100.dp)
                                    ) {
                                        Text(
                                            text = "No $custom",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Playbook Stage 1: Soft Nudge Banner at >= 80% AI usage
            if (quotaState.isAtSoftNudgeThreshold) {
                item(key = "soft_quota_nudge") {
                    SoftQuotaNudgeBanner(
                        quota = quotaState,
                        onEnableEcoLite = onEnableEcoLite
                    )
                }
            }

            // Smart Home Compact Banner (gated by 3+ ops, 3+ launches, 2+ days since install, 14-day cooldown)
            if (showHomeDonationBanner) {
                item(key = "home_donation_banner") {
                    HomeCompactDonationBanner(
                        successfulOps = engagementState.successfulCoreOps,
                        onSupportClick = onOpenSupportSheet,
                        onDismissClick = onDismissSupportBanner
                    )
                }
            }

            // Section Header for Live Test Menus
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_sample_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isOnline) {
                                "Tap any menu for instant cultural notes & allergen checks · $cachedDishCount dishes cached offline"
                            } else {
                                "Offline mode · Decoding from $cachedDishCount saved dishes & built-in cultural catalog"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Real Photo Menu Card (Tokyo Izakaya) + Text Presets
            items(OfflineDishCatalog.sampleMenuPresets, key = { it.id }) { preset ->
                SampleMenuPresetCard(
                    preset = preset,
                    onClick = { onSamplePresetSelected(preset) }
                )
            }
        }
    }

    if (showPasteDialog) {
        PasteMenuDialog(
            onDismiss = { showPasteDialog = false },
            onSubmit = { title, text ->
                showPasteDialog = false
                onPasteMenuSubmit(title, text)
            }
        )
    }
}

@Composable
private fun SampleMenuPresetCard(
    preset: SampleMenuPreset,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sample_menu_${preset.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (preset.hasRealPhotoDrawable) {
                Image(
                    painter = painterResource(id = R.drawable.img_sample_menu_tokyo_1796451953939),
                    contentDescription = "Sample Japanese izakaya paper menu photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestaurantMenu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = preset.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = if (preset.hasRealPhotoDrawable) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (preset.hasRealPhotoDrawable) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = preset.languageCode.substringBefore("-").uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "${preset.cityCountry} · ${preset.languageName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (preset.hasRealPhotoDrawable) {
                        "Real menu photo · Multimodal Vision scan"
                    } else {
                        preset.rawMenuText.lines().take(2).joinToString(" · ")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PasteMenuDialog(
    onDismiss: () -> Unit,
    onSubmit: (title: String, rawText: String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var menuText by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.home_paste_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.home_paste_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Restaurant name (optional)") },
                    placeholder = { Text("e.g. Kyoto Ramen Bar") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_title_input")
                )
                OutlinedTextField(
                    value = menuText,
                    onValueChange = { menuText = it },
                    label = { Text("Dish names & prices") },
                    placeholder = { Text("親子丼 980円\nBún chả Hà Nội\nMole Negro con Pollo") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_body_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(title, menuText) },
                enabled = menuText.isNotBlank(),
                modifier = Modifier.testTag("paste_submit_button")
            ) {
                Text("Decode Menu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
