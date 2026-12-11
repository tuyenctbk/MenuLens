package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SpeechUiState
import com.example.data.local.OfflineDishCatalog
import com.example.data.local.OfflineDishEntry
import com.example.model.DietaryProfile
import com.example.model.DishItem
import com.example.model.SafetyStatus
import com.example.ui.components.SafetyBadge
import com.example.ui.components.SpeakingSoundwaveBars
import com.example.ui.components.SpiceIndicator
import com.example.ui.theme.LocalDiningSafetyColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfflineGuideScreen(
    dietaryProfile: DietaryProfile,
    speechState: SpeechUiState,
    onSpeakEntry: (OfflineDishEntry) -> Unit,
    onStopSpeak: () -> Unit,
    onShowWaiterCard: (DishItem, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCountry by rememberSaveable { mutableStateOf("All") }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredEntries = remember(selectedCountry, searchQuery) {
        OfflineDishCatalog.entries.filter { entry ->
            val matchesCountry = selectedCountry == "All" || entry.country == selectedCountry
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                entry.localName.lowercase().contains(q) ||
                entry.englishName.lowercase().contains(q) ||
                entry.country.lowercase().contains(q) ||
                entry.culturalExplanation.lowercase().contains(q)
            matchesCountry && matchesQuery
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.guide_title),
                            style = MaterialTheme.typography.displayMedium
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = "${filteredEntries.size} dishes",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.guide_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.guide_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search dishes") },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("offline_guide_clear_search")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_guide_search")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OfflineDishCatalog.supportedCountries) { country ->
                        FilterChip(
                            selected = selectedCountry == country,
                            onClick = { selectedCountry = country },
                            label = { Text(country) },
                            modifier = Modifier.testTag("country_chip_$country")
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item(key = "offline_guide_empty") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restaurant,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.guide_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.guide_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedCountry = "All"
                                },
                                modifier = Modifier.testTag("offline_guide_reset_filters")
                            ) {
                                Text(stringResource(R.string.action_reset))
                            }
                        }
                    }
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    val dishModel = remember(entry.id) { OfflineDishCatalog.toDishItem(entry) }
                    val evaluation = remember(entry.id, dietaryProfile) {
                        dishModel.evaluateSafety(dietaryProfile)
                    }
                    val isEntrySpeaking = speechState.isSpeaking && speechState.speakingId == entry.id
                    val safetyColors = LocalDiningSafetyColors.current

                    val cardContainer = when {
                        !dietaryProfile.hasActiveRules -> MaterialTheme.colorScheme.surfaceContainerLow
                        evaluation.status == SafetyStatus.AVOID -> safetyColors.avoidContainer.copy(alpha = 0.28f)
                        evaluation.status == SafetyStatus.CAUTION -> safetyColors.cautionContainer.copy(alpha = 0.25f)
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val cardBorder = when {
                        !dietaryProfile.hasActiveRules -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        evaluation.status == SafetyStatus.AVOID -> BorderStroke(1.5.dp, safetyColors.avoidContent.copy(alpha = 0.55f))
                        evaluation.status == SafetyStatus.CAUTION -> BorderStroke(1.25.dp, safetyColors.cautionContent.copy(alpha = 0.5f))
                        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    }

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = cardContainer),
                        border = cardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .testTag("guide_entry_${entry.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                            text = entry.localName,
                                            style = MaterialTheme.typography.headlineSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        SpiceIndicator(entry.spiceLevel)
                                    }
                                    Text(
                                        text = entry.englishName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${entry.country} · /${entry.pronunciation}/",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = entry.typicalPrice,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = entry.culturalExplanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (entry.hiddenIngredients.isNotEmpty()) {
                                Text(
                                    text = "Watch for: ${entry.hiddenIngredients.joinToString(" · ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SafetyBadge(
                                    evaluation = evaluation,
                                    hasActiveProfile = dietaryProfile.hasActiveRules
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        if (isEntrySpeaking) onStopSpeak() else onSpeakEntry(entry)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isEntrySpeaking) {
                                        SpeakingSoundwaveBars(barColor = MaterialTheme.colorScheme.onSecondaryContainer)
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_stop))
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_listen))
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onShowWaiterCard(dishModel, entry.languageCode, entry.languageName)
                                    },
                                    modifier = Modifier.weight(1.15f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fullscreen,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_show_waiter))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
