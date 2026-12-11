package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DietaryProfile
import com.example.model.DietaryRestriction
import com.example.model.DishItem
import com.example.model.SafetyStatus
import com.example.ui.theme.LocalDiningSafetyColors
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

private data class OnboardingFeaturePill(
    val icon: ImageVector,
    val label: String
)

private data class PreviewBadgeStyle(
    val icon: ImageVector,
    val label: String,
    val container: Color,
    val content: Color
)

private data class OnboardingStoryPage(
    val badge: String,
    val titleRes: Int,
    val subtitleRes: Int,
    val imageRes: Int,
    val pills: List<OnboardingFeaturePill>
)

private val StoryPages = listOf(
    OnboardingStoryPage(
        badge = "01",
        titleRes = R.string.onboard_p1_title,
        subtitleRes = R.string.onboard_p1_body,
        imageRes = R.drawable.img_onboard_scan_1796569800681,
        pills = listOf(
            OnboardingFeaturePill(Icons.Filled.ZoomIn, "Zoom"),
            OnboardingFeaturePill(Icons.Filled.FlashlightOn, "Torch"),
            OnboardingFeaturePill(Icons.Filled.AutoAwesome, "AI Lens")
        )
    ),
    OnboardingStoryPage(
        badge = "02",
        titleRes = R.string.onboard_p2_title,
        subtitleRes = R.string.onboard_p2_body,
        imageRes = R.drawable.img_onboard_waiter_1796569802822,
        pills = listOf(
            OnboardingFeaturePill(Icons.Filled.RecordVoiceOver, "Audio"),
            OnboardingFeaturePill(Icons.Filled.Translate, "Script"),
            OnboardingFeaturePill(Icons.Filled.Shield, "Allergies")
        )
    ),
    OnboardingStoryPage(
        badge = "03",
        titleRes = R.string.onboard_p3_title,
        subtitleRes = R.string.onboard_p3_body,
        imageRes = R.drawable.img_onboard_offline_1796569803208,
        pills = listOf(
            OnboardingFeaturePill(Icons.Filled.History, "Room"),
            OnboardingFeaturePill(Icons.Filled.CloudOff, "Offline"),
            OnboardingFeaturePill(Icons.Filled.CameraAlt, "OCR")
        )
    )
)

private const val TOTAL_ONBOARDING_PAGES = 4

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    dietaryProfile: DietaryProfile,
    onToggleRestriction: (DietaryRestriction) -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { TOTAL_ONBOARDING_PAGES })
    val coroutineScope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == TOTAL_ONBOARDING_PAGES - 1

    BackHandler(enabled = pagerState.currentPage > 0) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(pagerState.currentPage - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: brand emblem pill + Skip action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.menu_lens_emblem_1796569799580),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                TextButton(
                    onClick = onComplete,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = stringResource(if (isLastPage) R.string.action_done else R.string.action_skip),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Main Swipeable Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val pageOffset = ((pagerState.currentPage - pageIndex) +
                    pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)

                if (pageIndex < StoryPages.size) {
                    OnboardingStoryPageContent(
                        page = StoryPages[pageIndex],
                        pageOffset = pageOffset
                    )
                } else {
                    OnboardingDietarySetupPage(
                        dietaryProfile = dietaryProfile,
                        onToggleRestriction = onToggleRestriction,
                        pageOffset = pageOffset
                    )
                }
            }

            // Bottom Dock: Animated Pill Indicators + Back / Next / Start Exploring
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated expanding pill dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(TOTAL_ONBOARDING_PAGES) { index ->
                        val selected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 28.dp else 8.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "onboarding_dot_width"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            label = "onboarding_dot_color"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(RoundedCornerShape(100.dp))
                                .background(dotColor)
                                .clickable {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                }
                                .testTag("onboarding_dot_$index")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_back))
                        }
                    }

                    Button(
                        onClick = {
                            if (isLastPage) {
                                onComplete()
                            } else {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag(if (isLastPage) "onboarding_finish_button" else "onboarding_next_button")
                    ) {
                        Text(
                            text = stringResource(if (isLastPage) R.string.onboard_start else R.string.action_next),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isLastPage) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingStoryPageContent(
    page: OnboardingStoryPage,
    pageOffset: Float
) {
    val scale = 1f - (0.06f * pageOffset)
    val contentAlpha = 1f - (0.35f * pageOffset)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = contentAlpha
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Editorial framed illustration card
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.18f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = page.imageRes),
                    contentDescription = stringResource(page.titleRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f))
                            )
                        )
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(100.dp)
        ) {
            Text(
                text = page.badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = stringResource(page.titleRes),
            style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = stringResource(page.subtitleRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        Spacer(Modifier.height(18.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            page.pills.forEach { pill ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = pill.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = pill.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingDietarySetupPage(
    dietaryProfile: DietaryProfile,
    onToggleRestriction: (DietaryRestriction) -> Unit,
    pageOffset: Float
) {
    val safetyColors = LocalDiningSafetyColors.current
    val activeCount = dietaryProfile.restrictions.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
            .graphicsLayer {
                alpha = 1f - (0.35f * pageOffset)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.HealthAndSafety,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(100.dp)
        ) {
            Text(
                text = "04 · PERSONAL ALLERGEN SHIELD",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.onboard_p4_title),
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.onboard_p4_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        Spacer(Modifier.height(10.dp))

        // Live Interactive Highlight Preview Card (updates instantly as user toggles chips below!)
        val samplePreviewDish = androidx.compose.runtime.remember {
            DishItem(
                id = "onboard_preview_ramen",
                menuId = "preview",
                localName = "豚骨ラーメン",
                englishName = "Tonkotsu Ramen",
                pronunciation = "tohn-koh-tsoo rah-men",
                category = "Mains",
                price = "¥1,100",
                culturalExplanation = "Rich pork bone broth with wheat noodles, soy tare, and soft-boiled egg.",
                referenceVisualDescription = "Creamy bowl of noodles",
                hiddenIngredients = listOf("Pork bone broth", "Wheat noodles", "Soy tare", "Soft-boiled egg"),
                allergenTags = listOf("GLUTEN", "PORK", "SOY", "EGGS"),
                spiceLevel = 0,
                orderPhraseLocal = "豚骨ラーメンをください",
                orderPhrasePhonetic = "tohn-koh-tsoo rah-men oh koo-dah-sai"
            )
        }
        val previewEval = samplePreviewDish.evaluateSafety(dietaryProfile)
        val previewContainer by animateColorAsState(
            targetValue = when {
                !dietaryProfile.hasActiveRules -> MaterialTheme.colorScheme.surfaceContainerLow
                previewEval.status == SafetyStatus.AVOID -> safetyColors.avoidContainer.copy(alpha = 0.35f)
                previewEval.status == SafetyStatus.CAUTION -> safetyColors.cautionContainer.copy(alpha = 0.32f)
                else -> safetyColors.safeContainer.copy(alpha = 0.32f)
            },
            label = "onboard_preview_bg"
        )
        val previewBorder by animateColorAsState(
            targetValue = when {
                !dietaryProfile.hasActiveRules -> MaterialTheme.colorScheme.outlineVariant
                previewEval.status == SafetyStatus.AVOID -> safetyColors.avoidContent
                previewEval.status == SafetyStatus.CAUTION -> safetyColors.cautionContent
                else -> safetyColors.safeContent
            },
            label = "onboard_preview_border"
        )

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = previewContainer),
            border = BorderStroke(if (dietaryProfile.hasActiveRules) 1.5.dp else 1.dp, previewBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_live_preview_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = samplePreviewDish.englishName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val badgeStyle = when {
                        !dietaryProfile.hasActiveRules -> PreviewBadgeStyle(
                            icon = Icons.Filled.Shield,
                            label = stringResource(R.string.onboard_optional),
                            container = MaterialTheme.colorScheme.surfaceContainerHigh,
                            content = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        previewEval.status == SafetyStatus.AVOID -> PreviewBadgeStyle(
                            icon = Icons.Filled.Dangerous,
                            label = stringResource(R.string.status_high_risk),
                            container = safetyColors.avoidContainer,
                            content = safetyColors.avoidContent
                        )
                        previewEval.status == SafetyStatus.CAUTION -> PreviewBadgeStyle(
                            icon = Icons.Filled.Warning,
                            label = stringResource(R.string.status_caution),
                            container = safetyColors.cautionContainer,
                            content = safetyColors.cautionContent
                        )
                        else -> PreviewBadgeStyle(
                            icon = Icons.Filled.CheckCircle,
                            label = stringResource(R.string.status_safe),
                            container = safetyColors.safeContainer,
                            content = safetyColors.safeContent
                        )
                    }
                    OverlayLegendChip(
                        icon = badgeStyle.icon,
                        label = badgeStyle.label,
                        container = badgeStyle.container,
                        content = badgeStyle.content
                    )
                }
                Text(
                    text = if (dietaryProfile.hasActiveRules) {
                        previewEval.note
                    } else {
                        stringResource(R.string.onboard_preview_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.onboard_quick_select),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Surface(
                        color = if (activeCount > 0) safetyColors.safeContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (activeCount > 0) safetyColors.safeContent
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = if (activeCount > 0) "$activeCount" else stringResource(R.string.onboard_optional),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    DietaryRestriction.entries.forEach { restriction ->
                        val selected = restriction in dietaryProfile.restrictions
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleRestriction(restriction) },
                            label = { Text(restriction.label, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("onboarding_dietary_chip_${restriction.id}")
                        )
                    }
                }

                Text(
                    text = "Saved privately on-device. Add custom allergens anytime under Dietary & Pass.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OverlayLegendChip(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color
) {
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(100.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
