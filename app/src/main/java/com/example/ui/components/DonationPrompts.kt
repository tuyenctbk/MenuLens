package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Header action icon on Home Screen: turns into a permanent "Supporter" badge once unlocked.
 */
@Composable
fun HeaderSupportAction(
    isActiveSupporter: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isActiveSupporter) {
        Surface(
            onClick = onClick,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            shape = RoundedCornerShape(100.dp),
            modifier = modifier
                .minimumInteractiveComponentSize()
                .testTag("active_supporter_badge")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "Active Supporter",
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Supporter",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier
                .size(48.dp)
                .testTag("header_support_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.FavoriteBorder,
                contentDescription = "Support Menu Lens",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Compact Home Screen Banner — only shown after 3+ ops, 3+ launches, and 2+ days since install.
 * Dismissing with "X" triggers a 14-day cooldown.
 */
@Composable
fun HomeCompactDonationBanner(
    successfulOps: Int,
    onSupportClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_compact_donation_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Coffee,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Helpful on $successfulOps meals so far?",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Menu Lens stays ad-free thanks to traveler tips.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onSupportClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("home_donation_support_cta")
            ) {
                Text("Support", style = MaterialTheme.typography.labelMedium)
            }
            IconButton(
                onClick = onDismissClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_donation_dismiss")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss support banner for 14 days",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Post-Operation Success Card placed subtly at the bottom of MenuResultScreen
 * once the user has experienced verified value (3+ successful operations).
 */
@Composable
fun PostOperationSupportCard(
    onSupportClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_operation_support_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Saved your meal today?",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                IconButton(
                    onClick = onDismissClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("post_op_support_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Hide tip card",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = "Menu Lens runs without ads or trackers. If decoding this menu helped at your table, consider buying the developer a coffee.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(
                onClick = onSupportClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_op_support_cta")
            ) {
                Icon(Icons.Filled.Coffee, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buy the Dev a Coffee")
            }
        }
    }
}

/**
 * Smart Auto-Prompt Dialog — shown strictly after a completed task when 7+ ops & 2+ days reached (30-day cooldown).
 */
@Composable
fun SmartAutoPromptDonationDialog(
    successfulOps: Int,
    onSupportClick: () -> Unit,
    onLaterClick: () -> Unit,
    onNeverAskClick: () -> Unit = onLaterClick
) {
    AlertDialog(
        onDismissRequest = onLaterClick,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Filled.Coffee,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        },
        title = {
            Text(
                text = "Enjoying Menu Lens?",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "You've successfully decoded $successfulOps dishes & menus without a single ad! If Menu Lens made dining abroad easier, a small coffee tip keeps independent updates rolling.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onNeverAskClick,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("auto_prompt_never_ask_button")
                ) {
                    Text(
                        text = "Don't ask again",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSupportClick,
                modifier = Modifier.testTag("auto_prompt_support_button")
            ) {
                Text("Support Options")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onLaterClick,
                modifier = Modifier.testTag("auto_prompt_later_button")
            ) {
                Text("Maybe Later")
            }
        }
    )
}

/**
 * Celebratory Milestone Prompt triggered once when reaching 10, 25, or 50 successful operations.
 */
@Composable
fun MilestoneCelebrationDialog(
    milestone: Int,
    onSupportClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissClick,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Filled.Celebration,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        title = {
            Text(
                text = "$milestone Menus & Orders Decoded!",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = "You've reached a traveler milestone of $milestone smooth meals with Menu Lens. Thank you for exploring local cuisines with confidence!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onSupportClick,
                modifier = Modifier.testTag("milestone_support_button")
            ) {
                Text("Tip a Coffee")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissClick,
                modifier = Modifier.testTag("milestone_dismiss_button")
            ) {
                Text("Keep Exploring")
            }
        }
    )
}
