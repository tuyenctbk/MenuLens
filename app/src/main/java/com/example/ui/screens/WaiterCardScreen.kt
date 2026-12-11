package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SpeechUiState
import com.example.model.DietaryRestriction
import com.example.ui.components.SpeakingSoundwaveBars
import com.example.viewmodel.WaiterCardPayload
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaiterCardScreen(
    payload: WaiterCardPayload,
    activeRestrictions: Set<DietaryRestriction>,
    customAllergens: Set<String> = emptySet(),
    speechState: SpeechUiState,
    onQuantityChange: (Int) -> Unit,
    onToggleMildSpice: () -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    var copiedJustNow by remember { mutableStateOf(false) }

    LaunchedEffect(copiedJustNow) {
        if (copiedJustNow) {
            delay(1800L)
            copiedJustNow = false
        }
    }

    val fullWaiterText = payload.dish.buildWaiterOrderSentence(
        quantity = payload.quantity,
        languageCode = payload.languageCode,
        activeRestrictions = activeRestrictions,
        requestMildSpice = payload.requestMildSpice,
        customAllergens = customAllergens
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF16110E))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with Copy & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFF2D241E),
                    contentColor = Color(0xFFF3B85A),
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "SHOW TO YOUR SERVER · ${payload.languageName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Menu Lens Order", fullWaiterText))
                            copiedJustNow = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("waiter_copy_button")
                    ) {
                        Icon(
                            imageVector = if (copiedJustNow) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = "Copy local order phrase",
                            tint = if (copiedJustNow) Color(0xFF7AD6A3) else Color(0xFFF5EFE6)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("waiter_card_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = Color(0xFFF5EFE6)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // High-Contrast Legible Local Script Card
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBF4)),
                border = BorderStroke(2.dp, Color(0xFFC2492B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        color = Color(0xFFC2492B),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${payload.quantity}×  ${payload.dish.englishName}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    val textParts = fullWaiterText.split("\n\n", limit = 2)
                    val primaryOrderLine = textParts.firstOrNull().orEmpty()
                    val dietaryNotesBlock = textParts.getOrNull(1).orEmpty()

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("waiter_card_local_text")
                    ) {
                        Text(
                            text = primaryOrderLine,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 27.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF1A1411),
                            textAlign = TextAlign.Center
                        )
                        if (dietaryNotesBlock.isNotBlank()) {
                            HorizontalDivider(
                                color = Color(0xFFE5D8C8),
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                            Text(
                                text = dietaryNotesBlock,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 19.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color(0xFF4A251A),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    val hasExactSinglePhonetic = payload.quantity == 1 && !payload.requestMildSpice &&
                        payload.dish.orderPhrasePhonetic.isNotBlank()
                    val fallbackDishPhonetic = payload.dish.pronunciation.takeIf {
                        it.isNotBlank() && it != payload.dish.localName
                    }
                    if (hasExactSinglePhonetic || !fallbackDishPhonetic.isNullOrBlank()) {
                        Surface(
                            color = Color(0xFFF3EAE0),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (hasExactSinglePhonetic) {
                                        "Say it out loud:"
                                    } else {
                                        "Dish pronunciation (tap Speak Order below for ${payload.quantity}×):"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF6B5D52),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (hasExactSinglePhonetic) {
                                        payload.dish.orderPhrasePhonetic
                                    } else {
                                        "/$fallbackDishPhonetic/"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color(0xFF2E2620),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (activeRestrictions.isNotEmpty() || customAllergens.isNotEmpty()) {
                        Surface(
                            color = Color(0xFFFFE5E3),
                            contentColor = Color(0xFF8C1D18),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFD9534F)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = "Allergy warning",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "ACTIVE DIETARY ALERTS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeRestrictions.forEach { restriction ->
                                        Surface(
                                            color = Color(0xFFB3261E),
                                            contentColor = Color.White,
                                            shape = RoundedCornerShape(100.dp)
                                        ) {
                                            Text(
                                                text = restriction.shortLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    customAllergens.sorted().forEach { custom ->
                                        Surface(
                                            color = Color(0xFF7D1B15),
                                            contentColor = Color.White,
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
            }

            Spacer(Modifier.height(14.dp))

            // Low-Volume or TTS Fallback Warning
            if (speechState.isVolumeLow || !speechState.statusNotice.isNullOrBlank()) {
                Surface(
                    color = Color(0xFF422C08),
                    contentColor = Color(0xFFFFD584),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (speechState.isVolumeLow) {
                                stringResource(R.string.volume_muted_warning)
                            } else {
                                speechState.statusNotice.orEmpty()
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Bottom Controls: Quantity Stepper + Mild Spice Toggle + Audio Button
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0xFF2B231E),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = { onQuantityChange(payload.quantity - 1) },
                                enabled = payload.quantity > 1,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("waiter_qty_minus")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = "Decrease order count",
                                    tint = if (payload.quantity > 1) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                            AnimatedContent(
                                targetState = payload.quantity,
                                transitionSpec = {
                                    val dir = if (targetState > initialState) 1 else -1
                                    (slideInVertically(tween(180)) { dir * it / 2 } + fadeIn(tween(160))) togetherWith
                                        (slideOutVertically(tween(150)) { -dir * it / 2 } + fadeOut(tween(130)))
                                },
                                label = "waiter_qty_counter"
                            ) { qty ->
                                Text(
                                    text = "${qty}×",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                            IconButton(
                                onClick = { onQuantityChange(payload.quantity + 1) },
                                enabled = payload.quantity < 8,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("waiter_qty_plus")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Increase order count",
                                    tint = if (payload.quantity < 8) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }

                    FilterChip(
                        selected = payload.requestMildSpice,
                        onClick = onToggleMildSpice,
                        label = { Text("Ask for Mild") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF2B231E),
                            labelColor = Color(0xFFF5EFE6),
                            iconColor = Color(0xFFEAB862),
                            selectedContainerColor = Color(0xFFEAB862),
                            selectedLabelColor = Color(0xFF1A1411),
                            selectedLeadingIconColor = Color(0xFF1A1411)
                        ),
                        border = null,
                        modifier = Modifier.testTag("waiter_mild_toggle")
                    )
                }

                Button(
                    onClick = {
                        if (speechState.isSpeaking) onStopSpeak() else onSpeak(fullWaiterText)
                    },
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(vertical = 18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC2492B),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("waiter_speak_button")
                ) {
                    if (speechState.isSpeaking) {
                        SpeakingSoundwaveBars(barColor = Color.White)
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Stop Speaking",
                            style = MaterialTheme.typography.titleMedium
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Speak Order in ${payload.languageName}",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
