package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EffectPresetEntity
import com.example.effects.EffectCategory
import com.example.effects.LiveEffectType

@Composable
fun AllEffectsTab(
    state: StudioUiState,
    onSelectCategory: (EffectCategory?) -> Unit,
    onToggleEnabled: (LiveEffectType) -> Unit,
    onToggleFavorite: (LiveEffectType) -> Unit,
    onPreviewEffect: (LiveEffectType) -> Unit,
) {
    val effects = if (state.selectedCategory == null) {
        LiveEffectType.entries
    } else {
        LiveEffectType.entries.filter { it.category == state.selectedCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("all_effects_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "All 15 Live Effects",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${state.appliedConfig.enabledEffects.size} active · Tap any card to open interactive live preview",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All (${LiveEffectType.entries.size})") },
                        modifier = Modifier.testTag("filter_all"),
                    )
                    EffectCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("filter_${cat.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        items(effects, key = { it.id }) { effect ->
            LiveEffectCard(
                effect = effect,
                isEnabled = effect in state.appliedConfig.enabledEffects,
                isPrimary = state.appliedConfig.primaryEffect == effect,
                isFavorite = effect.id in state.appliedConfig.favoriteEffectIds,
                onToggleEnabled = { onToggleEnabled(effect) },
                onToggleFavorite = { onToggleFavorite(effect) },
                onPreview = { onPreviewEffect(effect) },
            )
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
fun MyEffectsTab(
    state: StudioUiState,
    onToggleEnabled: (LiveEffectType) -> Unit,
    onToggleFavorite: (LiveEffectType) -> Unit,
    onSetPrimary: (LiveEffectType) -> Unit,
    onPreviewEffect: (LiveEffectType) -> Unit,
    onOpenAllEffects: () -> Unit,
    onClearKeyOverrides: () -> Unit,
) {
    val activeList = LiveEffectType.entries.filter { it in state.appliedConfig.enabledEffects }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("my_effects_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Active Lighting Stack", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Scope: ${state.appliedConfig.applyScope.label} · ${state.appliedConfig.perKeyEffects.size} custom key overrides",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (state.appliedConfig.perKeyEffects.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onClearKeyOverrides,
                            modifier = Modifier.testTag("clear_key_overrides_btn"),
                        ) {
                            Text(stringResource(R.string.action_clear_key_overrides))
                        }
                    }
                }
            }
        }

        if (activeList.isEmpty()) {
            item {
                StudioEmptyCard(
                    icon = Icons.Filled.AutoAwesome,
                    title = "No active effects",
                    message = stringResource(R.string.label_empty_my_effects),
                    actionLabel = "Browse All Effects",
                    onAction = onOpenAllEffects,
                )
            }
        } else {
            items(activeList, key = { it.id }) { effect ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiveEffectCard(
                        effect = effect,
                        isEnabled = true,
                        isPrimary = state.appliedConfig.primaryEffect == effect,
                        isFavorite = effect.id in state.appliedConfig.favoriteEffectIds,
                        onToggleEnabled = { onToggleEnabled(effect) },
                        onToggleFavorite = { onToggleFavorite(effect) },
                        onPreview = { onPreviewEffect(effect) },
                    )
                    if (state.appliedConfig.primaryEffect != effect) {
                        OutlinedButton(
                            onClick = { onSetPrimary(effect) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("set_primary_${effect.id}"),
                        ) {
                            Text("Set ${effect.shortTag} as Primary")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
fun FavoritesTab(
    state: StudioUiState,
    onToggleEnabled: (LiveEffectType) -> Unit,
    onToggleFavorite: (LiveEffectType) -> Unit,
    onPreviewEffect: (LiveEffectType) -> Unit,
    onApplyPreset: (EffectPresetEntity) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onOpenPreview: () -> Unit,
) {
    val favEffects = LiveEffectType.entries.filter { it.id in state.appliedConfig.favoriteEffectIds }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("favorites_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Saved Combinations",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Stored locally on device via Room — instant one-tap switching.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.savedPresets.isEmpty() && favEffects.isEmpty()) {
            item {
                StudioEmptyCard(
                    icon = Icons.Filled.Favorite,
                    title = "Favorites empty",
                    message = stringResource(R.string.label_empty_favorites),
                    actionLabel = "Open Preview Studio",
                    onAction = onOpenPreview,
                )
            }
        }

        items(state.savedPresets, key = { "preset_${it.id}" }) { preset ->
            PresetComboCard(
                preset = preset,
                onApply = { onApplyPreset(preset) },
                onDelete = { onDeletePreset(preset.id) },
            )
        }

        if (favEffects.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Starred Effects (${favEffects.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(favEffects, key = { "fav_${it.id}" }) { effect ->
                LiveEffectCard(
                    effect = effect,
                    isEnabled = effect in state.appliedConfig.enabledEffects,
                    isPrimary = state.appliedConfig.primaryEffect == effect,
                    isFavorite = true,
                    onToggleEnabled = { onToggleEnabled(effect) },
                    onToggleFavorite = { onToggleFavorite(effect) },
                    onPreview = { onPreviewEffect(effect) },
                )
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun PresetComboCard(
    preset: EffectPresetEntity,
    onApply: () -> Unit,
    onDelete: () -> Unit,
) {
    val effectNames = preset.effectIdsCsv.split(",").filter { it.isNotBlank() }
        .map { LiveEffectType.fromId(it).shortTag }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(preset.primaryColorArgb)),
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(preset.secondaryColorArgb)),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(preset.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${effectNames.joinToString(" + ")} · Speed ${(preset.speed * 100).toInt()}% · Int ${(preset.intensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_preset_${preset.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.cd_delete_preset),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onApply,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apply_preset_${preset.id}"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.cd_apply_preset))
            }
        }
    }
}

@Composable
private fun StudioEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}
