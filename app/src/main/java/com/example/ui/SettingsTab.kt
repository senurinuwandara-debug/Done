package com.example.ui

import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.effects.BatteryMode
import com.example.effects.LiveEffectType
import com.example.keyboard.SinhalaInputMode
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.SolarAmber

@Composable
fun SettingsTab(
    state: StudioUiState,
    onNavigateTab: (StudioTab) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onBatteryModeChange: (BatteryMode) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onSinhalaModeChange: (SinhalaInputMode) -> Unit,
    onRefreshStatus: () -> Unit,
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("settings_studio_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Native Keyboard Setup Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(
                1.dp,
                if (state.isImeSelected) EmeraldOk.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
            ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Keyboard,
                        contentDescription = null,
                        tint = if (state.isImeSelected) EmeraldOk else MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("System Keyboard Status", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = when {
                                state.isImeSelected -> "MATHRA Keyboard is active as your default IME"
                                state.isImeEnabled -> "Enabled · Tap Switch Input Method to select MATHRA"
                                else -> "Enable MATHRA Keyboard in Android Language Settings"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.isImeSelected) EmeraldOk else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                            onRefreshStatus()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("enable_ime_btn"),
                    ) {
                        Text(stringResource(R.string.action_enable_keyboard))
                    }
                    OutlinedButton(
                        onClick = {
                            val imm = context.getSystemService(InputMethodManager::class.java)
                            imm?.showInputMethodPicker()
                            onRefreshStatus()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("select_ime_btn"),
                    ) {
                        Text("Switch IME")
                    }
                }
            }
        }

        // Section Header: MATHRA EFFECT STUDIO
        Text(
            text = "MATHRA EFFECT STUDIO",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp),
        )

        // Required navigation links inside MATHRA EFFECT STUDIO
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column {
                StudioMenuRow(
                    icon = Icons.Filled.Layers,
                    title = stringResource(R.string.tab_my_effects),
                    subtitle = "${state.appliedConfig.enabledEffects.size} active · Primary: ${state.appliedConfig.primaryEffect.shortTag}",
                    testTag = "menu_my_effects",
                    onClick = { onNavigateTab(StudioTab.MY_EFFECTS) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                StudioMenuRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = stringResource(R.string.tab_all_effects),
                    subtitle = "${LiveEffectType.entries.size} live native effects ready",
                    testTag = "menu_all_effects",
                    onClick = { onNavigateTab(StudioTab.ALL_EFFECTS) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                StudioMenuRow(
                    icon = Icons.Filled.Favorite,
                    title = "Favorite Effects",
                    subtitle = "${state.savedPresets.size} saved combos · ${state.appliedConfig.favoriteEffectIds.size} starred",
                    testTag = "menu_favorite_effects",
                    onClick = { onNavigateTab(StudioTab.FAVORITES) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                StudioMenuRow(
                    icon = Icons.Filled.PlayArrow,
                    title = stringResource(R.string.tab_preview),
                    subtitle = "Interactive live keyboard with EN & සිං typing",
                    testTag = "menu_preview_studio",
                    onClick = { onNavigateTab(StudioTab.PREVIEW) },
                )
            }
        }

        // Effect Speed & Effect Intensity right inside Settings
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Global Effect Tuning", style = MaterialTheme.typography.titleLarge)
                StudioSliderControl(
                    label = stringResource(R.string.label_effect_speed),
                    value = state.appliedConfig.speed,
                    onValueChange = onSpeedChange,
                    accentColor = MaterialTheme.colorScheme.primary,
                    testTag = "settings_speed_slider",
                )
                StudioSliderControl(
                    label = stringResource(R.string.label_effect_intensity),
                    value = state.appliedConfig.intensity,
                    onValueChange = onIntensityChange,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    testTag = "settings_intensity_slider",
                )
            }
        }

        // Battery Mode & Live Telemetry
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.BatterySaver, contentDescription = null, tint = EmeraldOk)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.label_battery_mode), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = state.budget.reasonSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Live Telemetry Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TelemetryMiniBox("FPS CAP", "${state.budget.targetFps}", Modifier.weight(1f))
                    TelemetryMiniBox("PARTICLES", "${state.budget.maxParticles}", Modifier.weight(1f))
                    TelemetryMiniBox(
                        "BATTERY",
                        "${state.deviceState.batteryLevel}%${if (state.deviceState.isCharging) "+" else ""}",
                        Modifier.weight(1f),
                    )
                    TelemetryMiniBox(
                        "LOW RAM",
                        if (state.deviceState.isLowRamDevice) "YES" else "NO",
                        Modifier.weight(1f),
                    )
                }

                BatteryMode.entries.forEach { mode ->
                    val selected = state.appliedConfig.batteryMode == mode
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("battery_mode_${mode.id}")
                            .clickable { onBatteryModeChange(mode) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Typing & Sinhala Mode
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.label_sinhala_mode), style = MaterialTheme.typography.titleLarge)
                SinhalaInputMode.entries.forEach { mode ->
                    val selected = state.appliedConfig.sinhalaInputMode == mode
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sinhala_mode_${mode.id}")
                            .clickable { onSinhalaModeChange(mode) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.label_haptic_feedback), style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Subtle tactile vibration on key touch",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.appliedConfig.hapticFeedback,
                        onCheckedChange = onHapticChange,
                        modifier = Modifier.testTag("haptic_switch"),
                    )
                }
            }
        }

        // Offline Privacy Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = SolarAmber.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = SolarAmber)
                Text(
                    text = stringResource(R.string.label_privacy_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun StudioMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TelemetryMiniBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
