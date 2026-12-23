package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.keyboard.KeyboardDisplayMode

private val primaryNavTabs = listOf(
    StudioTab.PREVIEW,
    StudioTab.ALL_EFFECTS,
    StudioTab.THEMES,
    StudioTab.TOOLS,
    StudioTab.SETTINGS,
)

private fun StudioTab.icon(selected: Boolean): ImageVector = when (this) {
    StudioTab.ALL_EFFECTS -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    StudioTab.MY_EFFECTS -> if (selected) Icons.Filled.Layers else Icons.Outlined.Layers
    StudioTab.FAVORITES -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    StudioTab.THEMES -> if (selected) Icons.Filled.Palette else Icons.Outlined.Palette
    StudioTab.PREVIEW -> if (selected) Icons.Filled.Keyboard else Icons.Outlined.Keyboard
    StudioTab.TOOLS -> if (selected) Icons.Filled.Build else Icons.Outlined.Build
    StudioTab.SETTINGS -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
}

private fun StudioTab.isSelectedFor(activeTab: StudioTab): Boolean =
    if (this == StudioTab.ALL_EFFECTS) {
        activeTab == StudioTab.ALL_EFFECTS || activeTab == StudioTab.MY_EFFECTS || activeTab == StudioTab.FAVORITES
    } else {
        activeTab == this
    }

@Composable
fun StudioScreen(
    state: StudioUiState,
    viewModel: EffectStudioViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.lastMessage) {
        val msg = state.lastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    val headerGradient = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            MaterialTheme.colorScheme.background,
        ),
    )

    val inEffectsHub = state.activeTab == StudioTab.ALL_EFFECTS ||
        state.activeTab == StudioTab.MY_EFFECTS ||
        state.activeTab == StudioTab.FAVORITES

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        primaryNavTabs.forEach { tab ->
                            val selected = tab.isSelectedFor(state.activeTab)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tab.icon(selected), contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.weight(0.2f))
                        primaryNavTabs.forEach { tab ->
                            val selected = tab.isSelectedFor(state.activeTab)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tab.icon(selected), contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerGradient)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.studio_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Native IME · ${state.activeTheme.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        BatteryBudgetBadge(
                            budget = state.budget,
                            batteryLevel = state.deviceState.batteryLevel,
                            isCharging = state.deviceState.isCharging,
                        )
                    }

                    // Compact sub-switcher inside Effects hub (All / My Effects / Favorites)
                    if (inEffectsHub) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                StudioTab.ALL_EFFECTS to "All (15)",
                                StudioTab.MY_EFFECTS to "My Effects (${state.appliedConfig.enabledEffects.size})",
                                StudioTab.FAVORITES to "Favorites",
                            ).forEach { (tab, text) ->
                                FilterChip(
                                    selected = state.activeTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    label = { Text(text, maxLines = 1) },
                                    modifier = Modifier.testTag("subtab_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 760.dp)
                            .fillMaxWidth(),
                    ) {
                        when (state.activeTab) {
                            StudioTab.ALL_EFFECTS -> AllEffectsTab(
                                state = state,
                                onSelectCategory = viewModel::selectCategory,
                                onToggleEnabled = viewModel::toggleEffectEnabled,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPreviewEffect = viewModel::previewSingleEffect,
                            )
                            StudioTab.MY_EFFECTS -> MyEffectsTab(
                                state = state,
                                onToggleEnabled = viewModel::toggleEffectEnabled,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSetPrimary = viewModel::setPrimaryEffect,
                                onPreviewEffect = viewModel::previewSingleEffect,
                                onOpenAllEffects = { viewModel.selectTab(StudioTab.ALL_EFFECTS) },
                                onClearKeyOverrides = viewModel::clearAllKeyOverrides,
                            )
                            StudioTab.FAVORITES -> FavoritesTab(
                                state = state,
                                onToggleEnabled = viewModel::toggleEffectEnabled,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPreviewEffect = viewModel::previewSingleEffect,
                                onApplyPreset = viewModel::applyPreset,
                                onDeletePreset = viewModel::deletePreset,
                                onOpenPreview = { viewModel.selectTab(StudioTab.PREVIEW) },
                            )
                            StudioTab.THEMES -> ThemeStudioTab(
                                state = state,
                                onSelectTheme = viewModel::selectTheme,
                                onSaveTheme = viewModel::saveCustomTheme,
                                onDeleteTheme = viewModel::deleteCustomTheme,
                                onImportJson = viewModel::importThemeJson,
                            )
                            StudioTab.PREVIEW -> PreviewStudioTab(
                                state = state,
                                onPreviewKeyAction = viewModel::handlePreviewKeyAction,
                                onSuggestionClicked = viewModel::applyPreviewSuggestion,
                                onEmojiClicked = viewModel::insertPreviewEmoji,
                                onClearPreviewText = viewModel::clearPreviewText,
                                onSetPreviewLanguage = viewModel::setPreviewLanguage,
                                onCycleDisplayMode = {
                                    val modes = KeyboardDisplayMode.entries
                                    val next = modes[(modes.indexOf(state.uxSettings.displayMode) + 1) % modes.size]
                                    viewModel.setDisplayMode(next)
                                },
                                onOpenSettings = { viewModel.selectTab(StudioTab.SETTINGS) },
                                onSelectBrushEffect = viewModel::selectBrushEffect,
                                onMixEffect = viewModel::addEffectToPreviewMix,
                                onSpeedChange = viewModel::updatePreviewSpeed,
                                onIntensityChange = viewModel::updatePreviewIntensity,
                                onBrightnessChange = viewModel::updatePreviewBrightness,
                                onPrimaryColorChange = viewModel::updatePrimaryColor,
                                onSecondaryColorChange = viewModel::updateSecondaryColor,
                                onScopeChange = viewModel::updateApplyScope,
                                onAssignKeyEffect = viewModel::assignBrushEffectToKey,
                                onClearKeyOverrides = viewModel::clearAllKeyOverrides,
                                onApplyToKeyboard = viewModel::applyPreviewToKeyboard,
                                onSaveCombo = viewModel::saveCurrentCombo,
                            )
                            StudioTab.TOOLS -> ToolsPrivacyTab(
                                state = state,
                                onHeightScaleChange = viewModel::updateHeightScale,
                                onKeySizeScaleChange = viewModel::updateKeySizeScale,
                                onToggleNumberRow = viewModel::toggleNumberRow,
                                onToggleToolbar = viewModel::toggleToolbar,
                                onToggleSuggestions = viewModel::toggleSuggestions,
                                onToggleAutoCorrect = viewModel::toggleAutoCorrect,
                                onToggle3DPress = viewModel::toggle3DKeyPress,
                                onDisplayModeChange = viewModel::setDisplayMode,
                                onAddWord = viewModel::addCustomWord,
                                onDeleteWord = viewModel::deleteWord,
                                onAddShortcut = viewModel::addShortcut,
                                onDeleteShortcut = viewModel::deleteShortcut,
                                onToggleIncognito = viewModel::toggleIncognito,
                                onTogglePasswordLock = viewModel::togglePasswordLearningLock,
                                onTogglePersonalLearning = viewModel::togglePersonalLearning,
                                onToggleClipboardHistory = viewModel::toggleClipboardHistory,
                                onToggleSensitiveClipFilter = viewModel::toggleSensitiveClipboardFilter,
                                onClearClipboard = viewModel::clearAllClipboard,
                                onClearLearnedWords = viewModel::clearLearnedWords,
                                onClearAllDictionary = viewModel::clearAllDictionary,
                            )
                            StudioTab.SETTINGS -> SettingsTab(
                                state = state,
                                onNavigateTab = viewModel::selectTab,
                                onSpeedChange = viewModel::applySpeedImmediately,
                                onIntensityChange = viewModel::applyIntensityImmediately,
                                onBatteryModeChange = viewModel::updateBatteryMode,
                                onHapticChange = viewModel::updateHapticFeedback,
                                onSinhalaModeChange = viewModel::updateSinhalaInputMode,
                                onRefreshStatus = viewModel::refreshSystemStatus,
                            )
                        }
                    }
                }
            }
        }
    }
}
