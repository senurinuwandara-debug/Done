package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.keyboard.KeyboardDisplayMode
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.SolarAmber

@Composable
fun ToolsPrivacyTab(
    state: StudioUiState,
    onHeightScaleChange: (Float) -> Unit,
    onKeySizeScaleChange: (Float) -> Unit,
    onToggleNumberRow: (Boolean) -> Unit,
    onToggleToolbar: (Boolean) -> Unit,
    onToggleSuggestions: (Boolean) -> Unit,
    onToggleAutoCorrect: (Boolean) -> Unit,
    onToggle3DPress: (Boolean) -> Unit,
    onDisplayModeChange: (KeyboardDisplayMode) -> Unit,
    onAddWord: (String, String) -> Unit,
    onDeleteWord: (String) -> Unit,
    onAddShortcut: (String, String, String) -> Unit,
    onDeleteShortcut: (String) -> Unit,
    onToggleIncognito: (Boolean) -> Unit,
    onTogglePasswordLock: (Boolean) -> Unit,
    onTogglePersonalLearning: (Boolean) -> Unit,
    onToggleClipboardHistory: (Boolean) -> Unit,
    onToggleSensitiveClipFilter: (Boolean) -> Unit,
    onClearClipboard: () -> Unit,
    onClearLearnedWords: () -> Unit,
    onClearAllDictionary: () -> Unit,
) {
    val ux = state.uxSettings
    var newWord by remember { mutableStateOf("") }
    var newWordLang by remember { mutableStateOf("en") }
    var newShortcutKey by remember { mutableStateOf("") }
    var newShortcutExp by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("tools_privacy_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Keyboard UX & Layout Controls
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Keyboard Layout & UX", style = MaterialTheme.typography.titleLarge)
                    StudioSliderControl(
                        label = "Keyboard Height",
                        value = ((ux.heightScale - 0.78f) / 0.54f).coerceIn(0f, 1f),
                        onValueChange = { onHeightScaleChange(0.78f + it * 0.54f) },
                        testTag = "slider_kb_height",
                    )
                    StudioSliderControl(
                        label = "Key Font Size",
                        value = ((ux.keySizeScale - 0.85f) / 0.33f).coerceIn(0f, 1f),
                        onValueChange = { onKeySizeScaleChange(0.85f + it * 0.33f) },
                        accentColor = MaterialTheme.colorScheme.secondary,
                        testTag = "slider_key_size",
                    )

                    Text("Display Mode", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        KeyboardDisplayMode.entries.take(3).forEach { mode ->
                            FilterChip(
                                selected = ux.displayMode == mode,
                                onClick = { onDisplayModeChange(mode) },
                                label = { Text(mode.label, maxLines = 1) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        KeyboardDisplayMode.entries.drop(3).forEach { mode ->
                            FilterChip(
                                selected = ux.displayMode == mode,
                                onClick = { onDisplayModeChange(mode) },
                                label = { Text(mode.label, maxLines = 1) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    SwitchRow("Number Row", "Show dedicated 1–0 row above letters", ux.showNumberRow, onToggleNumberRow)
                    SwitchRow("Top Toolbar", "Quick emoji, clipboard, cursor & mode icons", ux.showToolbar, onToggleToolbar)
                    SwitchRow("Smart Predictions", "Next-word & Sinhala/English suggestions", ux.showSuggestions, onToggleSuggestions)
                    SwitchRow("Auto-Correct", "Fix common typos automatically on Space", ux.autoCorrectEnabled, onToggleAutoCorrect)
                    SwitchRow("3D Key Press Animation", "Tactile bevel shadow & press depth", ux.enable3DKeyPress, onToggle3DPress)
                }
            }
        }

        // Custom Shortcuts
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Custom Word Shortcuts", style = MaterialTheme.typography.titleLarge)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newShortcutKey,
                            onValueChange = { newShortcutKey = it },
                            label = { Text("Trigger") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f),
                        )
                        OutlinedTextField(
                            value = newShortcutExp,
                            onValueChange = { newShortcutExp = it },
                            label = { Text("Expands to…") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                    Button(
                        onClick = {
                            if (newShortcutKey.isNotBlank() && newShortcutExp.isNotBlank()) {
                                val lang = if (newShortcutExp.any { it.code in 0x0D80..0x0DFF }) "si" else "en"
                                onAddShortcut(newShortcutKey, newShortcutExp, lang)
                                newShortcutKey = ""
                                newShortcutExp = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Add Shortcut")
                    }
                    state.shortcuts.forEach { sc ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${sc.shortcut}  →  ${sc.expansion}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onDeleteShortcut(sc.shortcut) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete shortcut")
                            }
                        }
                    }
                }
            }
        }

        // Personal Dictionary (EN + Sinhala)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Personal Dictionary (${state.dictionaryWords.size})", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = newWordLang == "en", onClick = { newWordLang = "en" }, label = { Text("English") })
                        FilterChip(selected = newWordLang == "si", onClick = { newWordLang = "si" }, label = { Text("සිංහල") })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newWord,
                            onValueChange = { newWord = it },
                            label = { Text("Add word") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (newWord.isNotBlank()) {
                                    onAddWord(newWord, newWordLang)
                                    newWord = ""
                                }
                            },
                        ) { Text("Add") }
                    }
                    state.dictionaryWords.take(12).forEach { w ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${w.word} (${w.language.uppercase()} · ×${w.frequency})",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onDeleteWord(w.word) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete word")
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onClearLearnedWords, modifier = Modifier.weight(1f)) {
                            Text("Clear Recent")
                        }
                        OutlinedButton(onClick = onClearAllDictionary, modifier = Modifier.weight(1f)) {
                            Text("Clear All")
                        }
                    }
                }
            }
        }

        // Security & Privacy Controls
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = EmeraldOk)
                        Text("Security & Privacy", style = MaterialTheme.typography.titleLarge)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = SolarAmber.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.35f)),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                            Text(
                                "Keystroke logging: OFF (locked). Cloud upload: OFF (locked). All learning & clipboard stay strictly local.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    SwitchRow("Incognito Mode", "Pause all learning & clipboard capture", ux.privacy.incognitoMode, onToggleIncognito)
                    SwitchRow("Lock Learning in Passwords", "Never record text in password/PIN fields", ux.privacy.disableLearningInPasswords, onTogglePasswordLock)
                    SwitchRow("Personalized Learning", "Remember words you type frequently", ux.privacy.personalLearningEnabled, onTogglePersonalLearning)
                    SwitchRow("Local Clipboard History", "Store safe copied items on device", ux.privacy.clipboardHistoryEnabled, onToggleClipboardHistory)
                    SwitchRow("Filter Sensitive Clipboard", "Auto-skip card numbers & PIN-like text", ux.privacy.skipSensitiveClipboardItems, onToggleSensitiveClipFilter)
                    OutlinedButton(
                        onClick = onClearClipboard,
                        modifier = Modifier.fillMaxWidth().testTag("clear_clipboard_btn"),
                    ) {
                        Text("Clear Clipboard History (${state.clipboardEntries.size})")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
