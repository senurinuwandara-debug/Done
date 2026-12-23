package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.keyboard.KeyboardDisplayMode
import com.example.prediction.EnglishLexicon
import com.example.prediction.PersonalWord
import com.example.privacy.PrivacySettings
import com.example.theme.MathraThemeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Local-only store for MATHRA Keyboard UX settings, independent themes,
 * personal dictionary, word shortcuts, clipboard entries, and privacy controls.
 * Never transmits any data to external servers.
 */
class MathraKeyboardStore(
    context: Context,
    private val dao: MathraDao = MathraDatabase.getInstance(context).mathraDao(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uxSettings = MutableStateFlow(readUxSettings())
    val uxSettings: StateFlow<KeyboardUxSettings> = _uxSettings.asStateFlow()

    val dictionaryWords: StateFlow<List<DictionaryWordEntity>> = dao.observeDictionaryWords()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val shortcuts: StateFlow<List<WordShortcutEntity>> = dao.observeShortcuts()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val customThemes: StateFlow<List<MathraThemeConfig>> = dao.observeCustomThemes()
        .map { rows ->
            rows.mapNotNull { MathraThemeConfig.fromJsonString(it.themeJson, overrideId = it.id).getOrNull() }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val clipboardEntries: StateFlow<List<ClipboardEntryEntity>> = dao.observeClipboardEntries()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        scope.launch {
            if (dao.shortcutCount() == 0) {
                dao.insertShortcuts(
                    EnglishLexicon.defaultShortcuts.map { (k, v) ->
                        WordShortcutEntity(shortcut = k, expansion = v, language = if (v.any { it.code in 0x0D80..0x0DFF }) "si" else "en")
                    },
                )
            }
        }
    }

    fun getUxSnapshot(): KeyboardUxSettings = _uxSettings.value

    fun getActiveTheme(): MathraThemeConfig {
        val activeId = _uxSettings.value.activeThemeId
        return MathraThemeConfig.builtInThemes.firstOrNull { it.id == activeId }
            ?: customThemes.value.firstOrNull { it.id == activeId }
            ?: MathraThemeConfig.OBSIDIAN_CYBER
    }

    fun allThemes(): List<MathraThemeConfig> = MathraThemeConfig.builtInThemes + customThemes.value

    fun personalWordsSnapshot(): List<PersonalWord> =
        dictionaryWords.value.map { PersonalWord(it.word, it.language, it.frequency) }

    fun shortcutsMapSnapshot(): Map<String, String> =
        shortcuts.value.associate { it.shortcut.lowercase() to it.expansion }

    fun updateUxSettings(transform: (KeyboardUxSettings) -> KeyboardUxSettings) {
        val next = transform(_uxSettings.value)
        _uxSettings.value = next
        writeUxSettings(next)
    }

    fun setActiveTheme(themeId: String) {
        updateUxSettings { it.copy(activeThemeId = themeId) }
    }

    fun saveCustomTheme(theme: MathraThemeConfig) {
        val clean = theme.copy(
            id = if (theme.isBuiltIn || theme.id.isBlank()) "custom_${System.currentTimeMillis()}" else theme.id,
            isBuiltIn = false,
        )
        scope.launch {
            dao.upsertCustomTheme(
                CustomThemeEntity(
                    id = clean.id,
                    name = clean.name,
                    themeJson = clean.toJsonString(),
                ),
            )
        }
        setActiveTheme(clean.id)
    }

    fun deleteCustomTheme(id: String) {
        scope.launch { dao.deleteCustomTheme(id) }
        if (_uxSettings.value.activeThemeId == id) {
            setActiveTheme(MathraThemeConfig.OBSIDIAN_CYBER.id)
        }
    }

    fun importThemeJson(raw: String): Result<MathraThemeConfig> {
        val parsed = MathraThemeConfig.fromJsonString(raw, overrideId = "custom_${System.currentTimeMillis()}")
        parsed.onSuccess { theme ->
            saveCustomTheme(theme)
        }
        return parsed
    }

    fun recordRecentEmoji(emoji: String) {
        updateUxSettings { current ->
            val updated = (listOf(emoji) + current.recentEmojis.filterNot { it == emoji }).take(24)
            current.copy(recentEmojis = updated)
        }
    }

    fun learnWord(rawWord: String, language: String) {
        val clean = rawWord.trim()
        if (clean.length < 2 || clean.length > 48 || clean.any { it.isDigit() }) return
        scope.launch {
            val existing = dao.getWord(clean)
            if (existing != null) {
                dao.upsertWord(
                    existing.copy(
                        frequency = existing.frequency + 1,
                        lastUsedAt = System.currentTimeMillis(),
                    ),
                )
            } else {
                dao.upsertWord(
                    DictionaryWordEntity(
                        word = clean,
                        language = language,
                        frequency = 1,
                        lastUsedAt = System.currentTimeMillis(),
                        isCustom = false,
                    ),
                )
            }
        }
    }

    fun addCustomWord(word: String, language: String) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        scope.launch {
            dao.upsertWord(
                DictionaryWordEntity(
                    word = clean,
                    language = language,
                    frequency = 10,
                    lastUsedAt = System.currentTimeMillis(),
                    isCustom = true,
                ),
            )
        }
    }

    fun deleteWord(word: String) {
        scope.launch { dao.deleteWord(word) }
    }

    fun clearLearnedWords() {
        scope.launch { dao.clearLearnedWords() }
    }

    fun clearAllDictionaryWords() {
        scope.launch { dao.clearAllWords() }
    }

    fun addShortcut(shortcut: String, expansion: String, language: String = "en") {
        val k = shortcut.trim().lowercase()
        val v = expansion.trim()
        if (k.isEmpty() || v.isEmpty()) return
        scope.launch {
            dao.upsertShortcut(WordShortcutEntity(shortcut = k, expansion = v, language = language))
        }
    }

    fun deleteShortcut(shortcut: String) {
        scope.launch { dao.deleteShortcut(shortcut) }
    }

    fun addClipboardText(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        scope.launch {
            // Avoid flooding duplicates with latest item
            val latest = clipboardEntries.value.firstOrNull { !it.pinned }
            if (latest?.text == trimmed) return@launch
            dao.insertClipboardEntry(ClipboardEntryEntity(text = trimmed))
        }
    }

    fun toggleClipboardPin(entry: ClipboardEntryEntity) {
        scope.launch { dao.setClipboardPinned(entry.id, !entry.pinned) }
    }

    fun deleteClipboardEntry(id: Long) {
        scope.launch { dao.deleteClipboardEntry(id) }
    }

    fun clearUnpinnedClipboard() {
        scope.launch { dao.clearUnpinnedClipboard() }
    }

    fun clearAllClipboard() {
        scope.launch { dao.clearAllClipboard() }
    }

    private fun readUxSettings(): KeyboardUxSettings {
        val default = KeyboardUxSettings()
        val toolbarCsv = prefs.getString(KEY_TOOLBAR, null)
        val toolbarItems = if (toolbarCsv.isNullOrBlank()) {
            default.toolbarItems
        } else {
            toolbarCsv.split(",").mapNotNull { ToolbarItem.fromId(it) }.ifEmpty { default.toolbarItems }
        }
        val emojisCsv = prefs.getString(KEY_RECENT_EMOJIS, "").orEmpty()
        val emojis = emojisCsv.split("||").filter { it.isNotBlank() }

        return KeyboardUxSettings(
            heightScale = prefs.getFloat(KEY_HEIGHT_SCALE, default.heightScale).coerceIn(0.78f, 1.32f),
            keySizeScale = prefs.getFloat(KEY_KEY_SIZE_SCALE, default.keySizeScale).coerceIn(0.85f, 1.18f),
            showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, default.showNumberRow),
            showToolbar = prefs.getBoolean(KEY_SHOW_TOOLBAR, default.showToolbar),
            showSuggestions = prefs.getBoolean(KEY_SHOW_SUGGESTIONS, default.showSuggestions),
            autoCorrectEnabled = prefs.getBoolean(KEY_AUTO_CORRECT, default.autoCorrectEnabled),
            enable3DKeyPress = prefs.getBoolean(KEY_3D_ANIM, default.enable3DKeyPress),
            displayMode = KeyboardDisplayMode.fromId(prefs.getString(KEY_DISPLAY_MODE, default.displayMode.id)),
            activeThemeId = prefs.getString(KEY_ACTIVE_THEME, default.activeThemeId) ?: default.activeThemeId,
            toolbarItems = toolbarItems,
            privacy = PrivacySettings(
                incognitoMode = prefs.getBoolean(KEY_INCOGNITO, false),
                disableLearningInPasswords = prefs.getBoolean(KEY_LOCK_PASS_LEARN, true),
                personalLearningEnabled = prefs.getBoolean(KEY_PERSONAL_LEARN, true),
                clipboardHistoryEnabled = prefs.getBoolean(KEY_CLIP_HISTORY, true),
                skipSensitiveClipboardItems = prefs.getBoolean(KEY_CLIP_FILTER, true),
            ),
            recentEmojis = emojis,
        )
    }

    private fun writeUxSettings(s: KeyboardUxSettings) {
        prefs.edit()
            .putFloat(KEY_HEIGHT_SCALE, s.heightScale)
            .putFloat(KEY_KEY_SIZE_SCALE, s.keySizeScale)
            .putBoolean(KEY_NUMBER_ROW, s.showNumberRow)
            .putBoolean(KEY_SHOW_TOOLBAR, s.showToolbar)
            .putBoolean(KEY_SHOW_SUGGESTIONS, s.showSuggestions)
            .putBoolean(KEY_AUTO_CORRECT, s.autoCorrectEnabled)
            .putBoolean(KEY_3D_ANIM, s.enable3DKeyPress)
            .putString(KEY_DISPLAY_MODE, s.displayMode.id)
            .putString(KEY_ACTIVE_THEME, s.activeThemeId)
            .putString(KEY_TOOLBAR, s.toolbarItems.joinToString(",") { it.id })
            .putBoolean(KEY_INCOGNITO, s.privacy.incognitoMode)
            .putBoolean(KEY_LOCK_PASS_LEARN, s.privacy.disableLearningInPasswords)
            .putBoolean(KEY_PERSONAL_LEARN, s.privacy.personalLearningEnabled)
            .putBoolean(KEY_CLIP_HISTORY, s.privacy.clipboardHistoryEnabled)
            .putBoolean(KEY_CLIP_FILTER, s.privacy.skipSensitiveClipboardItems)
            .putString(KEY_RECENT_EMOJIS, s.recentEmojis.joinToString("||"))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "mathra_keyboard_settings_prefs"
        private const val KEY_HEIGHT_SCALE = "height_scale"
        private const val KEY_KEY_SIZE_SCALE = "key_size_scale"
        private const val KEY_NUMBER_ROW = "show_number_row"
        private const val KEY_SHOW_TOOLBAR = "show_toolbar"
        private const val KEY_SHOW_SUGGESTIONS = "show_suggestions"
        private const val KEY_AUTO_CORRECT = "auto_correct"
        private const val KEY_3D_ANIM = "enable_3d_key_press"
        private const val KEY_DISPLAY_MODE = "display_mode"
        private const val KEY_ACTIVE_THEME = "active_theme_id"
        private const val KEY_TOOLBAR = "toolbar_items"
        private const val KEY_INCOGNITO = "privacy_incognito"
        private const val KEY_LOCK_PASS_LEARN = "privacy_lock_pass_learn"
        private const val KEY_PERSONAL_LEARN = "privacy_personal_learn"
        private const val KEY_CLIP_HISTORY = "privacy_clip_history"
        private const val KEY_CLIP_FILTER = "privacy_clip_filter"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
    }
}
