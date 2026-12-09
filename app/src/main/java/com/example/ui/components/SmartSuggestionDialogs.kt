package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.analytics.AutoSuggestionType

@Composable
fun SmartAutoSuggestionDialog(
    type: AutoSuggestionType,
    onAccept: () -> Unit,
    onLater: () -> Unit,
    onNeverAsk: () -> Unit
) {
    val icon = when (type) {
        AutoSuggestionType.RATE -> Icons.Filled.StarRate
        AutoSuggestionType.SHARE -> Icons.Filled.Share
        AutoSuggestionType.UPDATE -> Icons.Filled.SystemUpdate
    }
    val titleRes = when (type) {
        AutoSuggestionType.RATE -> R.string.prompt_rate_title
        AutoSuggestionType.SHARE -> R.string.prompt_share_title
        AutoSuggestionType.UPDATE -> R.string.prompt_update_title
    }
    val bodyRes = when (type) {
        AutoSuggestionType.RATE -> R.string.prompt_rate_body
        AutoSuggestionType.SHARE -> R.string.prompt_share_body
        AutoSuggestionType.UPDATE -> R.string.prompt_update_body
    }
    val ctaRes = when (type) {
        AutoSuggestionType.RATE -> R.string.prompt_rate_cta
        AutoSuggestionType.SHARE -> R.string.prompt_share_cta
        AutoSuggestionType.UPDATE -> R.string.prompt_update_cta
    }
    val neverAskRes = when (type) {
        AutoSuggestionType.RATE -> R.string.prompt_rate_already
        AutoSuggestionType.SHARE, AutoSuggestionType.UPDATE -> R.string.action_never_ask
    }

    AlertDialog(
        onDismissRequest = onLater,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onNeverAsk,
                        modifier = Modifier.testTag("prompt_never_${type.name.lowercase()}")
                    ) {
                        Text(
                            text = stringResource(neverAskRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onLater,
                        modifier = Modifier.testTag("prompt_later_${type.name.lowercase()}")
                    ) {
                        Text(
                            text = stringResource(R.string.action_later),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                modifier = Modifier.testTag("prompt_accept_${type.name.lowercase()}")
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(ctaRes))
            }
        }
    )
}
