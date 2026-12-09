package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Egg
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.NoFood
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DietaryCategory
import com.example.model.DietaryProfile
import com.example.model.DietaryRestriction
import com.example.ui.theme.LocalDiningSafetyColors

private val QUICK_CUSTOM_TRIGGERS = listOf("Sesame", "MSG", "Cilantro", "Garlic", "Buckwheat", "Mustard")
private val PREVIEW_LANGUAGES = listOf(
    "ja-JP" to "Japanese",
    "es-ES" to "Spanish",
    "vi-VN" to "Vietnamese",
    "fr-FR" to "French"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DietaryPreferencesScreen(
    profile: DietaryProfile,
    onToggleRestriction: (DietaryRestriction) -> Unit,
    onAddCustomAllergen: (String) -> Unit,
    onRemoveCustomAllergen: (String) -> Unit,
    onToggleStrictHiddenAlerts: (Boolean) -> Unit,
    onTogglePrioritizeSafeDishes: (Boolean) -> Unit,
    onClearAll: () -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    val safetyColors = LocalDiningSafetyColors.current
    var customInput by rememberSaveable { mutableStateOf("") }
    var previewLangCode by rememberSaveable { mutableStateOf("ja-JP") }

    val allergenItems = remember {
        DietaryRestriction.entries.filter { it.category == DietaryCategory.ALLERGENS }
    }
    val lifestyleItems = remember {
        DietaryRestriction.entries.filter { it.category == DietaryCategory.LIFESTYLE }
    }

    val submitCustom = {
        val cleaned = customInput.trim()
        if (cleaned.length >= 2) {
            onAddCustomAllergen(cleaned)
            customInput = ""
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.testTag("dietary_preferences_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.dietary_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (profile.hasActiveRules) {
                                "${profile.totalActiveCount} active · ${stringResource(R.string.status_online_cache)}"
                            } else {
                                stringResource(R.string.status_online_cache)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("dietary_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (profile.hasActiveRules) {
                        TextButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("dietary_clear_all_button")
                        ) {
                            Text(stringResource(R.string.action_clear_all), color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Live Shield Status & Color-Coded Overlay Legend Banner
                item {
                    val containerColor by animateColorAsState(
                        targetValue = if (profile.hasActiveRules) {
                            safetyColors.avoidContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        label = "shield_banner_bg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (profile.hasActiveRules) {
                            safetyColors.avoidContent.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        label = "shield_banner_border"
                    )
                    Surface(
                        color = containerColor,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.25.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dietary_shield_status_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (profile.hasActiveRules) {
                                        safetyColors.avoidContent
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (profile.hasActiveRules) Icons.Filled.VerifiedUser else Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = if (profile.hasActiveRules) {
                                                MaterialTheme.colorScheme.onError
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (profile.hasActiveRules) {
                                            "Active Dietary Overlay Shield (${profile.totalActiveCount})"
                                        } else {
                                            "No Dietary Rules Enabled Yet"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (profile.hasActiveRules) {
                                            safetyColors.avoidContent
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (profile.hasActiveRules) {
                                            "Every scanned menu automatically applies color-coded highlight overlays (online & offline) and updates your Waiter Card."
                                        } else {
                                            "Toggle Gluten-Free, Nut-Free, Vegan, or custom allergens below. Changes save immediately to DataStore and re-highlight saved menus."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OverlayLegendPill(
                                    label = stringResource(R.string.status_safe),
                                    containerColor = safetyColors.safeContainer,
                                    contentColor = safetyColors.safeContent
                                )
                                OverlayLegendPill(
                                    label = stringResource(R.string.status_caution),
                                    containerColor = safetyColors.cautionContainer,
                                    contentColor = safetyColors.cautionContent
                                )
                                OverlayLegendPill(
                                    label = stringResource(R.string.status_high_risk),
                                    containerColor = safetyColors.avoidContainer,
                                    contentColor = safetyColors.avoidContent
                                )
                            }
                        }
                    }
                }

                // 2. Allergens & Intolerances Section
                item {
                    DietaryToggleGroupCard(
                        title = DietaryCategory.ALLERGENS.title,
                        subtitle = "Flagged with a prominent HIGH RISK · AVOID banner when detected in ingredients or hidden sauces.",
                        items = allergenItems,
                        selectedRestrictions = profile.restrictions,
                        onToggle = onToggleRestriction
                    )
                }

                // 3. Dietary Lifestyles Section
                item {
                    DietaryToggleGroupCard(
                        title = DietaryCategory.LIFESTYLE.title,
                        subtitle = "Checks meats, stocks, animal fats, and cooking alcohols like mirin or wine reductions.",
                        items = lifestyleItems,
                        selectedRestrictions = profile.restrictions,
                        onToggle = onToggleRestriction
                    )
                }

                // 4. Custom Allergen Watchlist
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.dietary_custom_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.dietary_custom_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customInput,
                                    onValueChange = { if (it.length <= 32) customInput = it },
                                    label = { Text(stringResource(R.string.dietary_custom_title)) },
                                    placeholder = { Text(stringResource(R.string.dietary_custom_hint)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitCustom() }),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_allergen_input")
                                )
                                FilledTonalButton(
                                    onClick = submitCustom,
                                    enabled = customInput.trim().length >= 2,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                    modifier = Modifier.testTag("add_custom_allergen_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.action_add),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_add))
                                }
                            }

                            if (profile.customAllergens.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    profile.customAllergens.sorted().forEach { term ->
                                        InputChip(
                                            selected = true,
                                            onClick = { onRemoveCustomAllergen(term) },
                                            label = { Text(term, fontWeight = FontWeight.SemiBold) },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Remove $term",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            colors = InputChipDefaults.inputChipColors(
                                                selectedContainerColor = safetyColors.avoidContainer,
                                                selectedLabelColor = safetyColors.avoidContent,
                                                selectedTrailingIconColor = safetyColors.avoidContent
                                            ),
                                            modifier = Modifier.testTag("custom_allergen_chip_${term.lowercase()}")
                                        )
                                    }
                                }
                            }

                            val remainingSuggestions = QUICK_CUSTOM_TRIGGERS.filter { suggestion ->
                                profile.customAllergens.none { it.equals(suggestion, ignoreCase = true) }
                            }
                            if (remainingSuggestions.isNotEmpty()) {
                                Text(
                                    text = "Quick add common triggers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    remainingSuggestions.forEach { trigger ->
                                        AssistChip(
                                            onClick = { onAddCustomAllergen(trigger) },
                                            label = { Text("+ $trigger") },
                                            modifier = Modifier.testTag("quick_add_allergen_${trigger.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Scan Highlighting & Ordering Behavior
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.dietary_behavior_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            PreferenceSwitchRow(
                                title = stringResource(R.string.dietary_strict_title),
                                subtitle = "Flag amber 'Check Kitchen' cautions for sneaky broths, dashi, soy sauce, or cooking fats.",
                                checked = profile.strictHiddenAlerts,
                                onCheckedChange = onToggleStrictHiddenAlerts,
                                testTag = "switch_strict_hidden_alerts"
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            PreferenceSwitchRow(
                                title = stringResource(R.string.dietary_pin_safe_title),
                                subtitle = "Automatically sort scanned menus so Safe dishes appear at the top and High-Risk items sit below.",
                                checked = profile.prioritizeSafeDishes,
                                onCheckedChange = onTogglePrioritizeSafeDishes,
                                testTag = "switch_prioritize_safe_dishes"
                            )
                        }
                    }
                }

                // 6. Live Localized Waiter Card Preview
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = stringResource(R.string.dietary_preview_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                PREVIEW_LANGUAGES.forEach { (code, label) ->
                                    FilterChip(
                                        selected = previewLangCode == code,
                                        onClick = { previewLangCode = code },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("preview_lang_$code")
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!profile.hasActiveRules) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Toggle any allergen above to preview the exact phrase your server will read in ${PREVIEW_LANGUAGES.first { it.first == previewLangCode }.second}.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        profile.restrictions.forEach { restriction ->
                                            Text(
                                                text = "• ${restriction.localizedAllergyPhrase(previewLangCode)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (profile.customAllergens.isNotEmpty()) {
                                            val joined = profile.customAllergens.sorted().joinToString(", ")
                                            val baseLang = previewLangCode.substringBefore("-")
                                            val customLine = when (baseLang) {
                                                "ja" -> "また、$joined も食べられません。"
                                                "vi" -> "Vui lòng không cho: $joined."
                                                "es" -> "Por favor, sin: $joined."
                                                "fr" -> "Merci d'éviter : $joined."
                                                else -> "Please avoid: $joined."
                                            }
                                            Text(
                                                text = "• $customLine",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = safetyColors.avoidContent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun DietaryToggleGroupCard(
    title: String,
    subtitle: String,
    items: List<DietaryRestriction>,
    selectedRestrictions: Set<DietaryRestriction>,
    onToggle: (DietaryRestriction) -> Unit
) {
    val safetyColors = LocalDiningSafetyColors.current

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            items.forEachIndexed { index, restriction ->
                val isChecked = restriction in selectedRestrictions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Switch,
                            onClick = { onToggle(restriction) }
                        )
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .testTag("dietary_row_${restriction.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isChecked) {
                            safetyColors.avoidContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = iconForRestriction(restriction),
                                contentDescription = null,
                                tint = if (isChecked) {
                                    safetyColors.avoidContent
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = restriction.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = restriction.watchedTriggersSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Switch(
                        checked = isChecked,
                        onCheckedChange = { onToggle(restriction) },
                        modifier = Modifier.testTag("dietary_switch_${restriction.id}")
                    )
                }

                if (index != items.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch, onClick = { onCheckedChange(!checked) })
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun iconForRestriction(restriction: DietaryRestriction): ImageVector = when (restriction) {
    DietaryRestriction.GLUTEN_FREE -> Icons.Filled.Grain
    DietaryRestriction.PEANUT_NUT -> Icons.Filled.NoFood
    DietaryRestriction.SHELLFISH_FISH -> Icons.Filled.SetMeal
    DietaryRestriction.DAIRY_FREE -> Icons.Filled.Restaurant
    DietaryRestriction.SOY_FREE -> Icons.Filled.Spa
    DietaryRestriction.EGG_FREE -> Icons.Filled.Egg
    DietaryRestriction.VEGAN -> Icons.Filled.Eco
    DietaryRestriction.VEGETARIAN -> Icons.Filled.Spa
    DietaryRestriction.NO_PORK_HALAL -> Icons.Filled.Shield
    DietaryRestriction.NO_ALCOHOL -> Icons.Filled.LocalBar
}

@Composable
private fun OverlayLegendPill(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(100.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(contentColor, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}
