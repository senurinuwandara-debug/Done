package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.ToolbarItem
import com.example.effects.ApplyScope
import com.example.effects.LiveEffectType
import com.example.ime.ImePanelMode
import com.example.ime.MathraImeContainerView
import com.example.keyboard.KeyAction
import com.example.keyboard.KeyboardDisplayMode
import com.example.keyboard.KeyboardLanguage

@Composable
fun PreviewStudioTab(
    state: StudioUiState,
    onPreviewKeyAction: (KeyAction) -> Unit,
    onSuggestionClicked: (com.example.prediction.SuggestionItem) -> Unit,
    onEmojiClicked: (String) -> Unit,
    onClearPreviewText: () -> Unit,
    onSetPreviewLanguage: (KeyboardLanguage) -> Unit,
    onCycleDisplayMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectBrushEffect: (LiveEffectType) -> Unit,
    onMixEffect: (LiveEffectType) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onPrimaryColorChange: (Int) -> Unit,
    onSecondaryColorChange: (Int) -> Unit,
    onScopeChange: (ApplyScope) -> Unit,
    onAssignKeyEffect: (String) -> Unit,
    onClearKeyOverrides: () -> Unit,
    onApplyToKeyboard: () -> Unit,
    onSaveCombo: (String) -> Unit,
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var comboName by remember { mutableStateOf("") }
    var containerRef by remember { mutableStateOf<MathraImeContainerView?>(null) }

    DisposableEffect(Unit) {
        onDispose { containerRef?.pauseEffects() }
    }

    val isPaintingKeys = state.previewConfig.applyScope == ApplyScope.INDIVIDUAL_KEYS

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("preview_studio_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Live typed text box showing real EN + Sinhala + Emoji output
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KeyboardLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.previewLanguage == lang,
                                onClick = { onSetPreviewLanguage(lang) },
                                label = { Text(lang.displayLabel) },
                                modifier = Modifier.testTag("preview_lang_${lang.name.lowercase()}"),
                            )
                        }
                    }
                    IconButton(
                        onClick = onClearPreviewText,
                        modifier = Modifier.testTag("clear_preview_text_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear preview text",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                val text = state.previewDisplayText
                Text(
                    text = text.ifEmpty { stringResource(R.string.label_preview_placeholder) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (text.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    minLines = 2,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_output_text"),
                )
            }
        }

        // Authentic full native Android MathraImeContainerView (toolbar + suggestions + emoji + clipboard + keyboard)
        Surface(
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isPaintingKeys) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            ),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isPaintingKeys) {
                            "TAP KEYS TO PAINT · ${state.selectedBrushEffect.shortTag}"
                        } else {
                            "${state.activeTheme.name.uppercase()} · ${state.previewConfig.primaryEffect.shortTag}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPaintingKeys) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${state.budget.maxParticles}pt · ${state.budget.tierLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AndroidView(
                    factory = { ctx ->
                        MathraImeContainerView(ctx).also { c ->
                            containerRef = c
                            c.onKeyAction = { action, _ -> onPreviewKeyAction(action) }
                            c.onSuggestionClicked = onSuggestionClicked
                            c.onEmojiClicked = onEmojiClicked
                            c.onToolbarAction = { item ->
                                when (item) {
                                    ToolbarItem.EMOJI -> c.setPanelMode(
                                        if (c.getPanelMode() == ImePanelMode.EMOJI) ImePanelMode.KEYBOARD else ImePanelMode.EMOJI,
                                    )
                                    ToolbarItem.CLIPBOARD -> c.setPanelMode(
                                        if (c.getPanelMode() == ImePanelMode.CLIPBOARD) ImePanelMode.KEYBOARD else ImePanelMode.CLIPBOARD,
                                    )
                                    ToolbarItem.LANGUAGE -> onPreviewKeyAction(KeyAction.ToggleLanguage)
                                    ToolbarItem.CURSOR_LEFT -> onPreviewKeyAction(KeyAction.CursorLeft)
                                    ToolbarItem.CURSOR_RIGHT -> onPreviewKeyAction(KeyAction.CursorRight)
                                    ToolbarItem.MODE_ONE_HAND -> onCycleDisplayMode()
                                    ToolbarItem.SETTINGS -> onOpenSettings()
                                }
                            }
                            c.keyboardView.onKeyTappedForOverride = { spec -> onAssignKeyEffect(spec.id) }
                            c.applyConfig(state.previewConfig, state.activeTheme, state.uxSettings, state.deviceState)
                            c.updateSuggestions(state.previewSuggestions)
                            c.updateClipboardEntries(state.clipboardEntries)
                        }
                    },
                    update = { c ->
                        c.onKeyAction = { action, _ -> onPreviewKeyAction(action) }
                        c.onSuggestionClicked = onSuggestionClicked
                        c.onEmojiClicked = onEmojiClicked
                        c.keyboardView.paintKeysOnTap = isPaintingKeys
                        c.keyboardView.onKeyTappedForOverride = { spec -> onAssignKeyEffect(spec.id) }
                        c.applyConfig(state.previewConfig, state.activeTheme, state.uxSettings, state.deviceState)
                        c.updateFieldState(
                            profile = state.previewProfile,
                            enterLabel = "↵",
                            language = state.previewLanguage,
                            layoutMode = state.previewLayoutMode,
                            isShifted = state.previewShifted,
                            privateActive = state.uxSettings.privacy.incognitoMode,
                        )
                        c.updateSuggestions(state.previewSuggestions)
                        c.updateClipboardEntries(state.clipboardEntries)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_preview_keyboard_view"),
                )
            }
        }

        // Quick 15-effect switcher strip
        Text(
            text = if (isPaintingKeys) "Choose Brush Effect" else "Switch Live Effect",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LiveEffectType.entries.forEach { effect ->
                val isSelected = if (isPaintingKeys) {
                    state.selectedBrushEffect == effect
                } else {
                    effect in state.previewConfig.enabledEffects
                }
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        if (isPaintingKeys) onSelectBrushEffect(effect) else onMixEffect(effect)
                    },
                    label = { Text(effect.displayName) },
                    modifier = Modifier.testTag("chip_effect_${effect.id}"),
                )
            }
        }

        // Scope Selector
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Apply Scope", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.appliedConfig.perKeyEffects.isNotEmpty()) {
                        TextButton(onClick = onClearKeyOverrides) {
                            Text("Reset (${state.appliedConfig.perKeyEffects.size})")
                        }
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ApplyScope.entries.forEachIndexed { index, scope ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, ApplyScope.entries.size),
                            selected = state.previewConfig.applyScope == scope,
                            onClick = { onScopeChange(scope) },
                            modifier = Modifier.testTag("scope_${scope.id}"),
                        ) {
                            Text(scope.label)
                        }
                    }
                }
            }
        }

        // Fine-Tuning Studio Sliders + Custom Colors
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Live Effect Controls", style = MaterialTheme.typography.titleLarge)
                StudioSliderControl(
                    label = stringResource(R.string.label_effect_speed),
                    value = state.previewConfig.speed,
                    onValueChange = onSpeedChange,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTag = "slider_preview_speed",
                )
                StudioSliderControl(
                    label = stringResource(R.string.label_effect_intensity),
                    value = state.previewConfig.intensity,
                    onValueChange = onIntensityChange,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    testTag = "slider_preview_intensity",
                )
                StudioSliderControl(
                    label = stringResource(R.string.label_brightness),
                    value = state.previewConfig.brightness,
                    valueRange = 0.15f..1f,
                    onValueChange = onBrightnessChange,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    testTag = "slider_preview_brightness",
                )
                ColorSwatchRow("Primary Color", state.previewConfig.primaryColorArgb, onPrimaryColorChange)
                ColorSwatchRow("Secondary Accent Color", state.previewConfig.secondaryColorArgb, onSecondaryColorChange)
            }
        }

        // Save Favorite Combo + Apply to Real Keyboard
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    comboName = "${state.previewConfig.primaryEffect.shortTag} Mix"
                    showSaveDialog = true
                },
                modifier = Modifier.weight(1f).height(50.dp).testTag("save_combo_btn"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.action_save_favorite))
            }
            Button(
                onClick = onApplyToKeyboard,
                modifier = Modifier.weight(1.3f).height(50.dp).testTag("apply_to_keyboard_btn"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.action_apply_to_keyboard))
            }
        }

        Spacer(Modifier.height(20.dp))
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Effect Combination") },
            text = {
                OutlinedTextField(
                    value = comboName,
                    onValueChange = { comboName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("combo_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCombo(comboName)
                        showSaveDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_combo_btn"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            },
        )
    }
}
