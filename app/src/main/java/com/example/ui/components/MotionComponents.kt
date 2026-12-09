package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.delay

@Composable
fun MenuLensSplashOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var playEmblem by remember { mutableStateOf(false) }
    var playTitle by remember { mutableStateOf(false) }
    var playTagline by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            playEmblem = true
            delay(160L)
            playTitle = true
            delay(140L)
            playTagline = true
            delay(920L)
            onDismiss()
        }
    }

    val emblemScale by animateFloatAsState(
        targetValue = if (playEmblem) 1f else 0.68f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "splash_emblem_scale"
    )

    val bracketInset by animateFloatAsState(
        targetValue = if (playEmblem) 1f else 1.24f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "splash_bracket_lock"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ring")
    val ringSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_sweep_angle"
    )
    val counterSweep by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_counter_sweep"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_glow_pulse"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val goldAccent = Color(0xFFEAB862)
    val terracottaEmblemBg = Color(0xFFB2391A)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(360, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("splash_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Subtle warm radial ambient aura behind emblem
            Canvas(modifier = Modifier.fillMaxSize()) {
                val auraRadius = size.minDimension * 0.44f * glowPulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.16f),
                            goldAccent.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height * 0.43f),
                        radius = auraRadius
                    ),
                    radius = auraRadius,
                    center = Offset(size.width / 2f, size.height * 0.43f)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(164.dp)
                        .scale(emblemScale)
                ) {
                    // Viewfinder corner ticks + dual counter-rotating orbital arcs
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 3.5.dp.toPx()
                        val ringInset = 12.dp.toPx()
                        val arcSize = Size(size.width - ringInset * 2, size.height - ringInset * 2)
                        val arcTopLeft = Offset(ringInset, ringInset)

                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    goldAccent,
                                    terracottaEmblemBg,
                                    Color.Transparent
                                )
                            ),
                            startAngle = ringSweep,
                            sweepAngle = 220f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )

                        val innerInset = 20.dp.toPx()
                        drawArc(
                            color = goldAccent.copy(alpha = 0.42f),
                            startAngle = counterSweep,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(innerInset, innerInset),
                            size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Camera viewfinder corner brackets snapping into focus
                        val bLen = 16.dp.toPx()
                        val bStroke = 2.5.dp.toPx()
                        val pad = ((1f - (bracketInset - 1f)) * 4f).dp.toPx().coerceAtLeast(2.dp.toPx())
                        val bracketColor = primaryColor.copy(alpha = 0.55f)

                        // Top-left
                        drawLine(bracketColor, Offset(pad, pad + bLen), Offset(pad, pad), bStroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(pad, pad), Offset(pad + bLen, pad), bStroke, StrokeCap.Round)
                        // Top-right
                        drawLine(bracketColor, Offset(size.width - pad - bLen, pad), Offset(size.width - pad, pad), bStroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + bLen), bStroke, StrokeCap.Round)
                        // Bottom-left
                        drawLine(bracketColor, Offset(pad, size.height - pad - bLen), Offset(pad, size.height - pad), bStroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad + bLen, size.height - pad), bStroke, StrokeCap.Round)
                        // Bottom-right
                        drawLine(bracketColor, Offset(size.width - pad - bLen, size.height - pad), Offset(size.width - pad, size.height - pad), bStroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(size.width - pad, size.height - pad - bLen), Offset(size.width - pad, size.height - pad), bStroke, StrokeCap.Round)
                    }

                    Box(
                        modifier = Modifier
                            .size(114.dp)
                            .clip(CircleShape)
                            .background(terracottaEmblemBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.menu_lens_emblem_1796569799580),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(108.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                AnimatedVisibility(
                    visible = playTitle,
                    enter = fadeIn(tween(320)) + slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 3 }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                AnimatedVisibility(
                    visible = playTagline,
                    enter = fadeIn(tween(300)) + slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 2 }
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.splash_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MenuScanningBeamCard(
    stageMessage: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "menu_scan_beam")
    val beamProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_progress"
    )

    var activeStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        delay(800L)
        activeStep = 1
        delay(1400L)
        activeStep = 2
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val goldAccent = Color(0xFFEAB862)
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val paperColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(
        modifier = modifier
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
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Animated Menu Page + Sweeping Laser Beam
                Box(
                    modifier = Modifier
                        .size(width = 140.dp, height = 164.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(paperColor),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Draw stylized menu text lines
                        val padX = 20.dp.toPx()
                        var y = 26.dp.toPx()
                        val widths = listOf(0.55f, 0.72f, 0.62f, 0.78f, 0.5f, 0.68f, 0.58f)
                        widths.forEachIndexed { idx, wRatio ->
                            val isHeader = idx == 0 || idx == 4
                            drawRoundRect(
                                color = if (isHeader) primaryColor.copy(alpha = 0.45f) else lineColor,
                                topLeft = Offset(padX, y),
                                size = Size((size.width - padX * 2) * wRatio, if (isHeader) 8.dp.toPx() else 5.dp.toPx()),
                                cornerRadius = CornerRadius(4.dp.toPx())
                            )
                            y += 18.dp.toPx()
                        }

                        // Sweeping laser scan beam + glow
                        val beamY = size.height * beamProgress
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    primaryColor.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                startY = beamY - 18.dp.toPx(),
                                endY = beamY + 18.dp.toPx()
                            ),
                            topLeft = Offset(0f, beamY - 18.dp.toPx()),
                            size = Size(size.width, 36.dp.toPx())
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(primaryColor, goldAccent, primaryColor)
                            ),
                            start = Offset(8.dp.toPx(), beamY),
                            end = Offset(size.width - 8.dp.toPx(), beamY),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.scanning_title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stageMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Progressive 3-Stage Pipeline Pills
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PipelineStageRow(
                        icon = Icons.Filled.CheckCircle,
                        label = "Local hash & image compression",
                        isActive = activeStep >= 0
                    )
                    PipelineStageRow(
                        icon = Icons.Filled.AutoAwesome,
                        label = "Gemini Cultural Lens & hidden ingredients",
                        isActive = activeStep >= 1
                    )
                    PipelineStageRow(
                        icon = Icons.Filled.Shield,
                        label = "Matching your dietary & allergy shield",
                        isActive = activeStep >= 2
                    )
                }

                Text(
                    text = stringResource(R.string.scanning_fallback_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PipelineStageRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean
) {
    val bg = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.surfaceContainer
    val fg = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
fun SpeakingSoundwaveBars(
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tts_soundwave")
    val bar1 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "bar1"
    )
    val bar2 by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "bar2"
    )
    val bar3 by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(290), RepeatMode.Reverse),
        label = "bar3"
    )

    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((14f * fraction).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
        }
    }
}
