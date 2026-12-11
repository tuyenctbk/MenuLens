package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AnalysisEngine
import com.example.model.DietaryProfile
import com.example.model.DietaryRestriction
import com.example.model.DishItem
import com.example.model.QuotaState
import com.example.model.ResilienceTestMode
import com.example.model.SafetyEvaluation
import com.example.model.SafetyStatus
import com.example.ui.theme.LocalDiningSafetyColors

@Composable
fun SafetyBadge(
    evaluation: SafetyEvaluation,
    hasActiveProfile: Boolean,
    modifier: Modifier = Modifier
) {
    if (!hasActiveProfile) return
    val safetyColors = LocalDiningSafetyColors.current
    val (bg, fg, icon, text) = when (evaluation.status) {
        SafetyStatus.SAFE -> Quad(
            safetyColors.safeContainer,
            safetyColors.safeContent,
            Icons.Filled.CheckCircle,
            "Safe for you"
        )
        SafetyStatus.CAUTION -> Quad(
            safetyColors.cautionContainer,
            safetyColors.cautionContent,
            Icons.Filled.Warning,
            evaluation.note
        )
        SafetyStatus.AVOID -> Quad(
            safetyColors.avoidContainer,
            safetyColors.avoidContent,
            Icons.Filled.Dangerous,
            evaluation.note
        )
    }

    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(100.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun EngineBadgeChip(
    engine: AnalysisEngine,
    modifier: Modifier = Modifier
) {
    val (icon, container, content) = when (engine) {
        AnalysisEngine.GEMINI_4_HYDROGEN -> Triple(
            Icons.Filled.AutoAwesome,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        AnalysisEngine.GEMINI_3_5_FLASH_LITE_FAILOVER -> Triple(
            Icons.Filled.Bolt,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        AnalysisEngine.BYOK_USER_KEY -> Triple(
            Icons.Filled.Bolt,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        AnalysisEngine.LOCAL_SEMANTIC_CACHE -> Triple(
            Icons.Filled.OfflineBolt,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        AnalysisEngine.OFFLINE_CULTURAL_FALLBACK -> Triple(
            Icons.Filled.CloudOff,
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(100.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = engine.displayLabel,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = engine.badgeShort,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
fun QuotaSummaryPill(
    quota: QuotaState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when {
        quota.resilienceMode == ResilienceTestMode.FORCE_OFFLINE -> "Offline Test"
        quota.resilienceMode == ResilienceTestMode.SIMULATE_429_QUOTA -> "429 Test"
        quota.hasByokKey -> "BYOK Active"
        quota.ecoLiteMode && quota.remainingStandardScans > 0 -> "Eco · ${quota.remainingStandardScans} left"
        quota.remainingStandardScans > 0 -> "${quota.remainingStandardScans} AI left"
        quota.remainingGraceScans > 0 -> "Grace: ${quota.remainingGraceScans}"
        else -> "Offline · Recover"
    }
    val isWarning = quota.resilienceMode != ResilienceTestMode.LIVE_AI ||
        (!quota.hasByokKey && quota.remainingStandardScans == 0)
    Surface(
        color = when {
            quota.hasByokKey -> MaterialTheme.colorScheme.tertiaryContainer
            isWarning -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = when {
            quota.hasByokKey -> MaterialTheme.colorScheme.onTertiaryContainer
            isWarning -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        shape = RoundedCornerShape(100.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(100.dp))
            .clickable(onClick = onClick)
            .testTag("quota_pill_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = when {
                    quota.hasByokKey -> Icons.Filled.Bolt
                    isWarning -> Icons.Filled.CloudOff
                    else -> Icons.Filled.AutoAwesome
                },
                contentDescription = "Scan quota status",
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun SpiceIndicator(spiceLevel: Int, modifier: Modifier = Modifier) {
    if (spiceLevel <= 0) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
    ) {
        repeat(spiceLevel.coerceAtMost(3)) {
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = "Spicy level $spiceLevel",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorialDishCard(
    dish: DishItem,
    dietaryProfile: DietaryProfile,
    isSpeaking: Boolean,
    onCardClick: () -> Unit,
    onSpeakClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
    showColorOverlay: Boolean = true
) {
    val hasProfile = dietaryProfile.hasActiveRules
    val evaluation = dish.evaluateSafety(dietaryProfile)
    val safetyColors = LocalDiningSafetyColors.current

    val applyOverlay = hasProfile && showColorOverlay
    val isHighRisk = applyOverlay && evaluation.status == SafetyStatus.AVOID
    val isCaution = applyOverlay && evaluation.status == SafetyStatus.CAUTION
    val isSafe = applyOverlay && evaluation.status == SafetyStatus.SAFE

    val targetBorderColor = when {
        !applyOverlay -> MaterialTheme.colorScheme.outlineVariant
        isHighRisk -> safetyColors.avoidContent
        isCaution -> safetyColors.cautionContent.copy(alpha = 0.85f)
        else -> safetyColors.safeContent.copy(alpha = 0.72f)
    }

    val targetContainerColor = when {
        isHighRisk -> safetyColors.avoidContainer.copy(alpha = 0.30f)
        isCaution -> safetyColors.cautionContainer.copy(alpha = 0.24f)
        isSafe -> safetyColors.safeContainer.copy(alpha = 0.22f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    val accentBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(260),
        label = "dish_card_border"
    )
    val cardContainerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = tween(260),
        label = "dish_card_container"
    )

    Card(
        onClick = onCardClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = cardContainerColor
        ),
        border = BorderStroke(if (isHighRisk) 2.dp else if (isCaution || isSafe) 1.5.dp else 1.dp, accentBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dish_card_${dish.id}")
    ) {
        if (isHighRisk) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(safetyColors.avoidContent)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
                    .testTag("high_risk_banner_${dish.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Dangerous,
                    contentDescription = "High risk allergen alert",
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "HIGH RISK · AVOID — ${evaluation.note.removePrefix("High Risk: ")}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onError,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (isCaution) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(safetyColors.cautionContainer)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("caution_banner_${dish.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Hidden ingredient caution",
                    tint = safetyColors.cautionContent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "CAUTION · ${evaluation.note}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = safetyColors.cautionContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (isSafe) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(safetyColors.safeContainer)
                    .padding(horizontal = 14.dp, vertical = 5.dp)
                    .testTag("safe_overlay_banner_${dish.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Safe for your dietary preferences",
                    tint = safetyColors.safeContent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "SAFE FOR YOUR DIETARY PREFERENCES",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = safetyColors.safeContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = dish.localName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        SpiceIndicator(dish.spiceLevel)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dish.englishName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (dish.pronunciation.isNotBlank() && dish.pronunciation != dish.localName) {
                        Text(
                            text = "/${dish.pronunciation}/",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    if (dish.price.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = dish.price,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row {
                        IconButton(
                            onClick = onSpeakClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("speak_dish_${dish.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSpeaking) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.primaryContainer
                                    )
                            ) {
                                if (isSpeaking) {
                                    SpeakingSoundwaveBars(
                                        barColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Pronounce ${dish.localName}",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        val bookmarkScale by animateFloatAsState(
                            targetValue = if (dish.isFavorite) 1.16f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "bookmark_bounce"
                        )
                        IconButton(
                            onClick = onFavoriteClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fav_dish_${dish.id}")
                        ) {
                            Icon(
                                imageVector = if (dish.isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (dish.isFavorite) "Remove bookmark" else "Bookmark dish",
                                tint = if (dish.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.scale(bookmarkScale)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = dish.culturalExplanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!applyOverlay) {
                    SafetyBadge(
                        evaluation = evaluation,
                        hasActiveProfile = hasProfile
                    )
                }
                if (hasProfile && (evaluation.matchedRestrictions.isNotEmpty() || evaluation.matchedCustomTriggers.isNotEmpty())) {
                    val chipBg = if (evaluation.status == SafetyStatus.AVOID) {
                        safetyColors.avoidContainer
                    } else {
                        safetyColors.cautionContainer
                    }
                    val chipFg = if (evaluation.status == SafetyStatus.AVOID) {
                        safetyColors.avoidContent
                    } else {
                        safetyColors.cautionContent
                    }
                    val matchedLabels = evaluation.matchedRestrictions.map { it.label } + evaluation.matchedCustomTriggers
                    matchedLabels.distinct().forEach { label ->
                        Surface(
                            color = chipBg,
                            contentColor = chipFg,
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(1.dp, chipFg.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("matched_pref_chip_${dish.id}_${label.lowercase()}")
                        ) {
                            Text(
                                text = "Matches: $label",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = dish.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (!dish.isDeepHydrated) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = "Offline · Tap to deepen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
