package com.example.ui

import android.app.Application
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MathraApplication
import com.example.data.ClipboardEntryEntity
import com.example.data.DictionaryWordEntity
import com.example.data.EffectPresetEntity
import com.example.data.KeyboardUxSettings
import com.example.data.WordShortcutEntity
import com.example.effects.ApplyScope
import com.example.effects.BatteryMode
import com.example.effects.BatteryOptimizer
import com.example.effects.DevicePerformanceState
import com.example.effects.EffectBudget
import com.example.effects.EffectCategory
import com.example.effects.EffectEngineConfig
import com.example.effects.LiveEffectType
import com.example.keyboard.KeyAction
import com.example.keyboard.KeyboardDisplayMode
import com.example.keyboard.KeyboardInputProfile
import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.KeyboardLayoutMode
import com.example.keyboard.SinhalaInputMode
import com.example.keyboard.SinhalaTransliterator
import com.example.prediction.PersonalWord
import com.example.prediction.SmartPredictionEngine
import com.example.prediction.SuggestionItem
import com.example.theme.MathraThemeConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudioTab(val label: String) {
    ALL_EFFECTS("Effects"),
    MY_EFFECTS("My Effects"),
    FAVORITES("Favorites"),
    THEMES("Themes"),
    PREVIEW("Preview"),
    TOOLS("Tools"),
    SETTINGS("Studio"),
}

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.PREVIEW,
    val selectedCategory: EffectCategory? = null,
    val appliedConfig: EffectEngineConfig = EffectEngineConfig(),
    val previewConfig: EffectEngineConfig = EffectEngineConfig(),
    val uxSettings: KeyboardUxSettings = KeyboardUxSettings(),
    val activeTheme: MathraThemeConfig = MathraThemeConfig.OBSIDIAN_CYBER,
    val allThemes: List<MathraThemeConfig> = MathraThemeConfig.builtInThemes,
    val savedPresets: List<EffectPresetEntity> = emptyList(),
    val dictionaryWords: List<DictionaryWordEntity> = emptyList(),
    val shortcuts: List<WordShortcutEntity> = emptyList(),
    val clipboardEntries: List<ClipboardEntryEntity> = emptyList(),
    val deviceState: DevicePerformanceState = DevicePerformanceState(),
    val budget: EffectBudget = BatteryOptimizer.computeBudget(BatteryMode.BATTERY_FIRST, DevicePerformanceState()),
    val isImeEnabled: Boolean = false,
    val isImeSelected: Boolean = false,
    val previewLanguage: KeyboardLanguage = KeyboardLanguage.ENGLISH,
    val previewLayoutMode: KeyboardLayoutMode = KeyboardLayoutMode.LETTERS,
    val previewProfile: KeyboardInputProfile = KeyboardInputProfile.STANDARD,
    val previewShifted: Boolean = false,
    val previewCommittedText: String = "",
    val previewComposingSinhala: String = "",
    val previewSuggestions: List<SuggestionItem> = emptyList(),
    val selectedBrushEffect: LiveEffectType = LiveEffectType.NEON_GLOW,
    val lastMessage: String? = null,
) {
    val previewDisplayText: String
        get() = previewCommittedText + previewComposingSinhala
}

class EffectStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MathraApplication
    private val repository = app.effectRepository
    private val store = app.keyboardStore
    private val predictionEngine = SmartPredictionEngine()
    private val phoneticBuffer = StringBuilder()
    private val previewWordBuffer = StringBuilder()
    private var lastPreviewWord: String = ""

    private val _uiState = MutableStateFlow(
        StudioUiState(
            appliedConfig = repository.getSnapshot(),
            previewConfig = repository.getSnapshot(),
            uxSettings = store.getUxSnapshot(),
            activeTheme = store.getActiveTheme(),
            allThemes = store.allThemes(),
        ),
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        refreshSystemStatus()
        refreshPreviewSuggestions()

        viewModelScope.launch {
            repository.configFlow.collect { cfg ->
                val device = BatteryOptimizer.readDeviceState(getApplication(), isKeyboardVisible = true)
                val budget = BatteryOptimizer.computeBudget(cfg.batteryMode, device)
                _uiState.update { state ->
                    state.copy(
                        appliedConfig = cfg,
                        previewConfig = state.previewConfig.copy(
                            perKeyEffects = cfg.perKeyEffects,
                            favoriteEffectIds = cfg.favoriteEffectIds,
                            batteryMode = cfg.batteryMode,
                            hapticFeedback = cfg.hapticFeedback,
                            sinhalaInputMode = cfg.sinhalaInputMode,
                        ),
                        deviceState = device,
                        budget = budget,
                    )
                }
                refreshPreviewSuggestions()
            }
        }
        viewModelScope.launch {
            repository.presets.collect { list ->
                _uiState.update { it.copy(savedPresets = list) }
            }
        }
        viewModelScope.launch {
            store.uxSettings.collect { ux ->
                _uiState.update {
                    it.copy(
                        uxSettings = ux,
                        activeTheme = store.getActiveTheme(),
                    )
                }
                refreshPreviewSuggestions()
            }
        }
        viewModelScope.launch {
            store.customThemes.collect {
                _uiState.update {
                    it.copy(
                        allThemes = store.allThemes(),
                        activeTheme = store.getActiveTheme(),
                    )
                }
            }
        }
        viewModelScope.launch {
            store.dictionaryWords.collect { list ->
                _uiState.update { it.copy(dictionaryWords = list) }
                refreshPreviewSuggestions()
            }
        }
        viewModelScope.launch {
            store.shortcuts.collect { list ->
                _uiState.update { it.copy(shortcuts = list) }
                refreshPreviewSuggestions()
            }
        }
        viewModelScope.launch {
            store.clipboardEntries.collect { list ->
                _uiState.update { it.copy(clipboardEntries = list) }
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectCategory(category: EffectCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    // ---- Effects & Presets ----
    fun toggleEffectEnabled(effect: LiveEffectType) {
        repository.toggleEffectEnabled(effect)
        val updated = repository.getSnapshot()
        _uiState.update {
            it.copy(
                appliedConfig = updated,
                previewConfig = it.previewConfig.copy(
                    enabledEffects = updated.enabledEffects,
                    primaryEffect = updated.primaryEffect,
                ),
            )
        }
    }

    fun previewSingleEffect(effect: LiveEffectType) {
        _uiState.update { state ->
            state.copy(
                activeTab = StudioTab.PREVIEW,
                selectedBrushEffect = effect,
                previewConfig = state.previewConfig.copy(
                    enabledEffects = setOf(effect),
                    primaryEffect = effect,
                    primaryColorArgb = effect.defaultPrimaryHex,
                    secondaryColorArgb = effect.defaultSecondaryHex,
                ),
            )
        }
    }

    fun addEffectToPreviewMix(effect: LiveEffectType) {
        _uiState.update { state ->
            val nextSet = state.previewConfig.enabledEffects.toMutableSet()
            if (!nextSet.add(effect) && nextSet.size > 1) {
                nextSet.remove(effect)
            }
            state.copy(
                selectedBrushEffect = effect,
                previewConfig = state.previewConfig.copy(
                    enabledEffects = nextSet,
                    primaryEffect = effect,
                ),
            )
        }
    }

    fun setPrimaryEffect(effect: LiveEffectType) {
        repository.setPrimaryEffect(effect)
        val updated = repository.getSnapshot()
        _uiState.update {
            it.copy(
                previewConfig = it.previewConfig.copy(
                    enabledEffects = updated.enabledEffects,
                    primaryEffect = updated.primaryEffect,
                ),
                lastMessage = "${effect.displayName} set as primary effect",
            )
        }
    }

    fun toggleFavorite(effect: LiveEffectType) = repository.toggleEffectFavorite(effect)

    fun updatePreviewSpeed(value: Float) {
        _uiState.update { it.copy(previewConfig = it.previewConfig.copy(speed = value.coerceIn(0f, 1f))) }
    }

    fun updatePreviewIntensity(value: Float) {
        _uiState.update { it.copy(previewConfig = it.previewConfig.copy(intensity = value.coerceIn(0f, 1f))) }
    }

    fun updatePreviewBrightness(value: Float) {
        _uiState.update { it.copy(previewConfig = it.previewConfig.copy(brightness = value.coerceIn(0.1f, 1f))) }
    }

    fun updatePrimaryColor(argb: Int) {
        _uiState.update { it.copy(previewConfig = it.previewConfig.copy(primaryColorArgb = argb)) }
    }

    fun updateSecondaryColor(argb: Int) {
        _uiState.update { it.copy(previewConfig = it.previewConfig.copy(secondaryColorArgb = argb)) }
    }

    fun updateApplyScope(scope: ApplyScope) {
        _uiState.update { it.copy(previewConfig = it.previewConfig.copy(applyScope = scope)) }
    }

    fun selectBrushEffect(effect: LiveEffectType) {
        _uiState.update { it.copy(selectedBrushEffect = effect) }
    }

    fun assignBrushEffectToKey(keyId: String) {
        val effect = _uiState.value.selectedBrushEffect
        repository.setKeyOverride(keyId, effect)
        _uiState.update { it.copy(lastMessage = "Assigned ${effect.shortTag} to $keyId") }
    }

    fun clearAllKeyOverrides() {
        repository.clearAllKeyOverrides()
        _uiState.update { it.copy(lastMessage = "Cleared individual key overrides") }
    }

    fun applyPreviewToKeyboard() {
        val draft = _uiState.value.previewConfig
        repository.applyConfig(draft)
        _uiState.update {
            it.copy(
                appliedConfig = repository.getSnapshot(),
                lastMessage = "Applied ${draft.primaryEffect.displayName} to MATHRA Keyboard",
            )
        }
    }

    fun applySpeedImmediately(value: Float) {
        repository.updateSpeed(value)
        _uiState.update { it.copy(previewConfig = it.previewConfig.copy(speed = value.coerceIn(0f, 1f))) }
    }

    fun applyIntensityImmediately(value: Float) {
        repository.updateIntensity(value)
        _uiState.update { it.copy(previewConfig = it.previewConfig.copy(intensity = value.coerceIn(0f, 1f))) }
    }

    fun updateBatteryMode(mode: BatteryMode) {
        repository.updateBatteryMode(mode)
        val device = BatteryOptimizer.readDeviceState(getApplication(), isKeyboardVisible = true)
        _uiState.update {
            it.copy(
                previewConfig = it.previewConfig.copy(batteryMode = mode),
                deviceState = device,
                budget = BatteryOptimizer.computeBudget(mode, device),
                lastMessage = "Battery mode: ${mode.displayName}",
            )
        }
    }

    fun updateHapticFeedback(enabled: Boolean) = repository.updateHapticFeedback(enabled)

    fun updateSinhalaInputMode(mode: SinhalaInputMode) {
        commitPreviewBuffer()
        repository.updateSinhalaInputMode(mode)
    }

    fun saveCurrentCombo(name: String) {
        repository.savePreset(name, _uiState.value.previewConfig)
        _uiState.update { it.copy(lastMessage = "Saved combination \"$name\"") }
    }

    fun deletePreset(id: Long) {
        repository.deletePreset(id)
        _uiState.update { it.copy(lastMessage = "Removed saved combination") }
    }

    fun applyPreset(preset: EffectPresetEntity) {
        repository.applyPreset(preset)
        val updated = repository.getSnapshot()
        _uiState.update {
            it.copy(
                previewConfig = updated,
                activeTab = StudioTab.PREVIEW,
                lastMessage = "Loaded \"${preset.name}\"",
            )
        }
    }

    // ---- Theme Engine ----
    fun selectTheme(theme: MathraThemeConfig) {
        store.setActiveTheme(theme.id)
        _uiState.update { it.copy(activeTheme = theme, lastMessage = "Theme \"${theme.name}\" applied") }
    }

    fun saveCustomTheme(theme: MathraThemeConfig) {
        store.saveCustomTheme(theme)
        _uiState.update { it.copy(lastMessage = "Saved theme \"${theme.name}\"") }
    }

    fun deleteCustomTheme(id: String) {
        store.deleteCustomTheme(id)
        _uiState.update { it.copy(lastMessage = "Deleted custom theme") }
    }

    fun importThemeJson(raw: String) {
        val result = store.importThemeJson(raw)
        result.fold(
            onSuccess = { t -> _uiState.update { it.copy(lastMessage = "Imported theme \"${t.name}\"") } },
            onFailure = { _uiState.update { it.copy(lastMessage = "Invalid theme JSON") } },
        )
    }

    // ---- UX Settings ----
    fun updateHeightScale(value: Float) = store.updateUxSettings { it.copy(heightScale = value.coerceIn(0.78f, 1.32f)) }
    fun updateKeySizeScale(value: Float) = store.updateUxSettings { it.copy(keySizeScale = value.coerceIn(0.85f, 1.18f)) }
    fun toggleNumberRow(enabled: Boolean) = store.updateUxSettings { it.copy(showNumberRow = enabled) }
    fun toggleToolbar(enabled: Boolean) = store.updateUxSettings { it.copy(showToolbar = enabled) }
    fun toggleSuggestions(enabled: Boolean) = store.updateUxSettings { it.copy(showSuggestions = enabled) }
    fun toggleAutoCorrect(enabled: Boolean) = store.updateUxSettings { it.copy(autoCorrectEnabled = enabled) }
    fun toggle3DKeyPress(enabled: Boolean) = store.updateUxSettings { it.copy(enable3DKeyPress = enabled) }
    fun setDisplayMode(mode: KeyboardDisplayMode) = store.updateUxSettings { it.copy(displayMode = mode) }

    // ---- Privacy & Dictionary ----
    fun toggleIncognito(enabled: Boolean) = store.updateUxSettings { it.copy(privacy = it.privacy.copy(incognitoMode = enabled)) }
    fun togglePasswordLearningLock(enabled: Boolean) = store.updateUxSettings { it.copy(privacy = it.privacy.copy(disableLearningInPasswords = enabled)) }
    fun togglePersonalLearning(enabled: Boolean) = store.updateUxSettings { it.copy(privacy = it.privacy.copy(personalLearningEnabled = enabled)) }
    fun toggleClipboardHistory(enabled: Boolean) = store.updateUxSettings { it.copy(privacy = it.privacy.copy(clipboardHistoryEnabled = enabled)) }
    fun toggleSensitiveClipboardFilter(enabled: Boolean) = store.updateUxSettings { it.copy(privacy = it.privacy.copy(skipSensitiveClipboardItems = enabled)) }

    fun addCustomWord(word: String, language: String) {
        store.addCustomWord(word, language)
        _uiState.update { it.copy(lastMessage = "Added \"$word\" to dictionary") }
    }

    fun deleteWord(word: String) = store.deleteWord(word)
    fun clearLearnedWords() {
        store.clearLearnedWords()
        _uiState.update { it.copy(lastMessage = "Cleared recent learned words") }
    }
    fun clearAllDictionary() {
        store.clearAllDictionaryWords()
        _uiState.update { it.copy(lastMessage = "Cleared personal dictionary") }
    }

    fun addShortcut(shortcut: String, expansion: String, language: String) {
        store.addShortcut(shortcut, expansion, language)
        _uiState.update { it.copy(lastMessage = "Added shortcut \"$shortcut\"") }
    }
    fun deleteShortcut(shortcut: String) = store.deleteShortcut(shortcut)

    fun clearUnpinnedClipboard() {
        store.clearUnpinnedClipboard()
        _uiState.update { it.copy(lastMessage = "Cleared unpinned clipboard items") }
    }
    fun clearAllClipboard() {
        store.clearAllClipboard()
        _uiState.update { it.copy(lastMessage = "Cleared all clipboard history") }
    }

    // ---- Live Preview Interaction ----
    fun handlePreviewKeyAction(action: KeyAction) {
        val state = _uiState.value
        when (action) {
            is KeyAction.Text -> {
                val isSinglish = state.previewLanguage == KeyboardLanguage.SINHALA &&
                    state.appliedConfig.sinhalaInputMode == SinhalaInputMode.PHONETIC_SINGLISH &&
                    state.previewLayoutMode == KeyboardLayoutMode.LETTERS &&
                    action.value.length == 1 &&
                    action.value[0].isLetter()
                if (isSinglish) {
                    phoneticBuffer.append(action.value)
                    _uiState.update {
                        it.copy(
                            previewComposingSinhala = SinhalaTransliterator.transliterate(phoneticBuffer.toString()),
                            previewShifted = false,
                        )
                    }
                } else {
                    commitPreviewBuffer()
                    _uiState.update {
                        it.copy(
                            previewCommittedText = it.previewCommittedText + action.value,
                            previewShifted = false,
                        )
                    }
                    if (action.value.length == 1 && (action.value[0].isLetter() || action.value[0].code in 0x0D80..0x0DFF)) {
                        previewWordBuffer.append(action.value)
                    } else {
                        lastPreviewWord = previewWordBuffer.toString().ifBlank { lastPreviewWord }
                        previewWordBuffer.clear()
                    }
                }
            }
            KeyAction.Space -> {
                commitPreviewBuffer()
                _uiState.update { it.copy(previewCommittedText = it.previewCommittedText + " ") }
            }
            KeyAction.Backspace -> {
                if (phoneticBuffer.isNotEmpty()) {
                    phoneticBuffer.deleteCharAt(phoneticBuffer.length - 1)
                    _uiState.update {
                        it.copy(
                            previewComposingSinhala = if (phoneticBuffer.isEmpty()) "" else SinhalaTransliterator.transliterate(phoneticBuffer.toString()),
                        )
                    }
                } else {
                    if (previewWordBuffer.isNotEmpty()) previewWordBuffer.deleteCharAt(previewWordBuffer.length - 1)
                    _uiState.update { it.copy(previewCommittedText = it.previewCommittedText.dropLast(1)) }
                }
            }
            KeyAction.Enter -> {
                commitPreviewBuffer()
                _uiState.update { it.copy(previewCommittedText = it.previewCommittedText + "\n") }
            }
            KeyAction.Shift -> _uiState.update { it.copy(previewShifted = !it.previewShifted) }
            KeyAction.ToggleSymbols -> {
                commitPreviewBuffer()
                _uiState.update {
                    it.copy(
                        previewLayoutMode = if (it.previewLayoutMode == KeyboardLayoutMode.LETTERS) {
                            KeyboardLayoutMode.SYMBOLS
                        } else {
                            KeyboardLayoutMode.LETTERS
                        },
                    )
                }
            }
            KeyAction.ToggleSymbolsAlt -> {
                commitPreviewBuffer()
                _uiState.update { it.copy(previewLayoutMode = KeyboardLayoutMode.SYMBOLS_ALT) }
            }
            KeyAction.ToggleLanguage -> {
                commitPreviewBuffer()
                _uiState.update {
                    it.copy(
                        previewLanguage = if (it.previewLanguage == KeyboardLanguage.ENGLISH) KeyboardLanguage.SINHALA else KeyboardLanguage.ENGLISH,
                        previewLayoutMode = KeyboardLayoutMode.LETTERS,
                    )
                }
            }
            else -> Unit
        }
        refreshPreviewSuggestions()
    }

    fun applyPreviewSuggestion(item: SuggestionItem) {
        if (phoneticBuffer.isNotEmpty()) {
            phoneticBuffer.clear()
            _uiState.update {
                it.copy(
                    previewCommittedText = it.previewCommittedText + item.text + " ",
                    previewComposingSinhala = "",
                )
            }
        } else if (previewWordBuffer.isNotEmpty()) {
            val dropLen = previewWordBuffer.length
            previewWordBuffer.clear()
            _uiState.update {
                it.copy(previewCommittedText = it.previewCommittedText.dropLast(dropLen) + item.text + " ")
            }
        } else {
            _uiState.update { it.copy(previewCommittedText = it.previewCommittedText + item.text + " ") }
        }
        lastPreviewWord = item.text
        refreshPreviewSuggestions()
    }

    fun insertPreviewEmoji(emoji: String) {
        commitPreviewBuffer()
        _uiState.update { it.copy(previewCommittedText = it.previewCommittedText + emoji) }
        store.recordRecentEmoji(emoji)
    }

    fun clearPreviewText() {
        phoneticBuffer.clear()
        previewWordBuffer.clear()
        lastPreviewWord = ""
        _uiState.update { it.copy(previewCommittedText = "", previewComposingSinhala = "") }
        refreshPreviewSuggestions()
    }

    fun setPreviewLanguage(language: KeyboardLanguage) {
        commitPreviewBuffer()
        _uiState.update { it.copy(previewLanguage = language, previewLayoutMode = KeyboardLayoutMode.LETTERS) }
        refreshPreviewSuggestions()
    }

    fun consumeMessage() = _uiState.update { it.copy(lastMessage = null) }

    fun refreshSystemStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(InputMethodManager::class.java)
        val pkg = ctx.packageName
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == pkg } ?: false
        val currentDefault = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull()
        val selected = currentDefault?.startsWith(pkg) == true
        val device = BatteryOptimizer.readDeviceState(ctx, isKeyboardVisible = true)
        val budget = BatteryOptimizer.computeBudget(_uiState.value.appliedConfig.batteryMode, device)
        _uiState.update {
            it.copy(
                isImeEnabled = enabled,
                isImeSelected = selected,
                deviceState = device,
                budget = budget,
            )
        }
    }

    private fun refreshPreviewSuggestions() {
        val s = _uiState.value
        val token = if (phoneticBuffer.isNotEmpty()) phoneticBuffer.toString() else previewWordBuffer.toString()
        val items = predictionEngine.suggest(
            currentToken = token,
            previousWord = lastPreviewWord,
            language = s.previewLanguage,
            sinhalaMode = s.appliedConfig.sinhalaInputMode,
            personalWords = s.dictionaryWords.map { PersonalWord(it.word, it.language, it.frequency) },
            shortcuts = s.shortcuts.associate { it.shortcut.lowercase() to it.expansion },
            allowSuggestions = s.uxSettings.showSuggestions && !s.uxSettings.privacy.incognitoMode,
            allowAutoCorrect = s.uxSettings.autoCorrectEnabled,
        )
        _uiState.update { it.copy(previewSuggestions = items) }
    }

    private fun commitPreviewBuffer() {
        if (phoneticBuffer.isNotEmpty()) {
            val converted = SinhalaTransliterator.transliterate(phoneticBuffer.toString())
            phoneticBuffer.clear()
            lastPreviewWord = converted
            _uiState.update {
                it.copy(
                    previewCommittedText = it.previewCommittedText + converted,
                    previewComposingSinhala = "",
                )
            }
        }
        if (previewWordBuffer.isNotEmpty()) {
            lastPreviewWord = previewWordBuffer.toString()
            previewWordBuffer.clear()
        }
    }
}
