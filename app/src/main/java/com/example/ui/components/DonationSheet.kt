package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.donation.DonationChannel
import com.example.donation.DonationConfig
import com.example.donation.DonationLauncher
import com.example.donation.DonationTier
import com.example.donation.ExternalLaunchOutcome
import com.example.donation.PlayBillingUiState
import com.example.donation.QrBitmapGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonationSupportBottomSheet(
    hostActivity: Activity?,
    isActiveSupporter: Boolean,
    playBillingState: PlayBillingUiState,
    localizedPlayPrices: Map<String, String> = emptyMap(),
    onDismiss: () -> Unit,
    onLaunchPlayDonation: (Activity?, Context, DonationTier) -> Unit,
    onResetPlayNotice: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedChannel by rememberSaveable { mutableStateOf(DonationChannel.PAYPAL_QR) }
    var actionFeedback by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = {
            onResetPlayNotice()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("donation_support_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = if (isActiveSupporter) Icons.Filled.Verified else Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isActiveSupporter) "Thank You, Supporter!" else "Support Menu Lens",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "100% ad-free, offline-ready & built by an indie traveler.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isActiveSupporter) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Active Supporter badge unlocked — all reminder banners are silenced.",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Channel Selector Pills
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DonationChannel.entries.forEach { channel ->
                        val selected = selectedChannel == channel
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(100.dp))
                                .clickable {
                                    selectedChannel = channel
                                    actionFeedback = null
                                }
                                .testTag("donation_channel_${channel.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                            ) {
                                Text(
                                    text = channel.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !actionFeedback.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = actionFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = selectedChannel,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "donation_channel_content"
            ) { channel ->
                when (channel) {
                    DonationChannel.PAYPAL_QR -> PayPalQrChannelPanel(
                        hostActivity = hostActivity,
                        onFeedback = { actionFeedback = it }
                    )

                    DonationChannel.KOFI -> KofiChannelPanel(
                        hostActivity = hostActivity,
                        onFeedback = { actionFeedback = it }
                    )

                    DonationChannel.GOOGLE_PLAY -> GooglePlayChannelPanel(
                        hostActivity = hostActivity,
                        playBillingState = playBillingState,
                        localizedPlayPrices = localizedPlayPrices,
                        onLaunchPlayDonation = onLaunchPlayDonation,
                        onSwitchToPayPal = {
                            onResetPlayNotice()
                            selectedChannel = DonationChannel.PAYPAL_QR
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PayPalQrChannelPanel(
    hostActivity: Activity?,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTier by rememberSaveable { mutableStateOf(DonationTier.MEAL_5) }
    var customAmount by rememberSaveable { mutableStateOf("") }

    val payPalUrl = remember(selectedTier, customAmount) {
        if (selectedTier == DonationTier.ANY_AMOUNT) {
            DonationConfig.buildPayPalUrl(customAmount)
        } else {
            DonationConfig.buildPayPalUrl(selectedTier.amountUsd)
        }
    }

    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(payPalUrl) {
        qrBitmap = QrBitmapGenerator.generateQrBitmap(payPalUrl, sizePx = 512)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Choose an amount — QR updates live for instant scanning:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DonationTier.entries.forEach { tier ->
                val selected = selectedTier == tier
                FilterChip(
                    selected = selected,
                    onClick = { selectedTier = tier },
                    label = { Text(tier.label) },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.testTag("paypal_tier_${tier.id}")
                )
            }
        }

        AnimatedVisibility(visible = selectedTier == DonationTier.ANY_AMOUNT) {
            OutlinedTextField(
                value = customAmount,
                onValueChange = { input ->
                    if (input.length <= 7 &&
                        input.all { it.isDigit() || it == '.' } &&
                        input.count { it == '.' } <= 1
                    ) {
                        customAmount = input
                    }
                },
                label = { Text("Custom USD amount (optional)") },
                placeholder = { Text("e.g., 7.50") },
                prefix = { Text("$") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("paypal_custom_amount_input")
            )
        }

        // Live QR Card (Ivory frame ensures crisp high-contrast scan in Light & Dark modes)
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color(0xFFFFFBF4),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, Color(0xFFD5C9BA))
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(172.dp)
                            .padding(10.dp)
                    ) {
                        val bmp = qrBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Scannable PayPal QR code for $payPalUrl",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(152.dp)
                                    .testTag("paypal_qr_image")
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = "Generating PayPal QR code",
                                tint = Color(0xFF1D1916),
                                modifier = Modifier.size(64.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Scan with PayPal app or camera",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Copyable direct URL box
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = payPalUrl,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                DonationLauncher.copyToClipboard(context, "PayPal Donation Link", payPalUrl)
                                onFeedback("PayPal link copied to clipboard!")
                            },
                            modifier = Modifier.testTag("paypal_copy_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy PayPal link",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                when (val outcome = DonationLauncher.shareLink(context, payPalUrl, "Share PayPal link", hostActivity)) {
                                    is ExternalLaunchOutcome.OpenedBrowserOrApp -> {
                                        onFeedback("Sharing PayPal support link.")
                                    }
                                    is ExternalLaunchOutcome.CopiedFallback -> {
                                        onFeedback(outcome.message)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("paypal_share_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share PayPal link",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                when (val outcome = DonationLauncher.openUrlWithClipboardFallback(context, payPalUrl, "PayPal", hostActivity)) {
                    is ExternalLaunchOutcome.OpenedBrowserOrApp -> {
                        onFeedback("Opening PayPal checkout — thank you for your kindness!")
                    }
                    is ExternalLaunchOutcome.CopiedFallback -> {
                        onFeedback(outcome.message)
                    }
                }
            },
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("paypal_open_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (selectedTier == DonationTier.ANY_AMOUNT) "Open PayPal"
                else "Open PayPal (${selectedTier.label})"
            )
        }
    }
}

@Composable
private fun KofiChannelPanel(
    hostActivity: Activity?,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Coffee,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column {
                        Text(
                            text = "Indie Tip Jar on Ko-fi",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Zero platform fee · Card, Apple/Google Pay & PayPal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Your support funds regional menu packs, dietary allergen accuracy, and keeping core offline translation free for travelers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = DonationConfig.KOFI_URL,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Button(
            onClick = {
                when (val outcome = DonationLauncher.openUrlWithClipboardFallback(context, DonationConfig.KOFI_URL, "Ko-fi", hostActivity)) {
                    is ExternalLaunchOutcome.OpenedBrowserOrApp -> {
                        onFeedback("Opening Ko-fi page — thank you for buying a coffee!")
                    }
                    is ExternalLaunchOutcome.CopiedFallback -> {
                        onFeedback(outcome.message)
                    }
                }
            },
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("kofi_open_button")
        ) {
            Icon(Icons.Filled.Coffee, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Buy a Coffee on Ko-fi")
        }

        OutlinedButton(
            onClick = {
                DonationLauncher.copyToClipboard(context, "Ko-fi Support Link", DonationConfig.KOFI_URL)
                onFeedback("Ko-fi link copied to clipboard!")
            },
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("kofi_copy_button")
        ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Copy Ko-fi Link")
        }
    }
}

@Composable
private fun GooglePlayChannelPanel(
    hostActivity: Activity?,
    playBillingState: PlayBillingUiState,
    localizedPlayPrices: Map<String, String>,
    onLaunchPlayDonation: (Activity?, Context, DonationTier) -> Unit,
    onSwitchToPayPal: () -> Unit
) {
    val uiContext = LocalContext.current
    val playTiers = remember {
        listOf(DonationTier.COFFEE_3, DonationTier.MEAL_5, DonationTier.PATRON_10)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "One-time Google Play tip unlocks the Active Supporter badge and permanently disables support reminders.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        playTiers.forEach { tier ->
            val displayPrice = localizedPlayPrices[tier.playProductId] ?: tier.label
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(
                        enabled = playBillingState !is PlayBillingUiState.Connecting &&
                            playBillingState !is PlayBillingUiState.LaunchingFlow
                    ) {
                        onLaunchPlayDonation(hostActivity, uiContext, tier)
                    }
                    .testTag("play_tier_${tier.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = tier.description,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "One-time Play Store tip · No subscription",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = displayPrice,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        when (playBillingState) {
            PlayBillingUiState.Idle -> Unit
            PlayBillingUiState.Connecting, PlayBillingUiState.LaunchingFlow -> {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (playBillingState is PlayBillingUiState.Connecting) {
                                "Connecting to Google Play Billing..."
                            } else {
                                "Opening Google Play checkout sheet..."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            is PlayBillingUiState.Success -> {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = playBillingState.message,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            is PlayBillingUiState.UnavailableOrInfo -> {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = playBillingState.message,
                            style = MaterialTheme.typography.bodySmall
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.2f))
                        TextButton(
                            onClick = onSwitchToPayPal,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text("Switch to PayPal QR (instant)")
                        }
                    }
                }
            }
        }
    }
}
