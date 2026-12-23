package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MathraDao {
    // Phase 09 Presets & Key Overrides
    @Query("SELECT * FROM effect_presets ORDER BY createdAt DESC")
    fun observePresets(): Flow<List<EffectPresetEntity>>

    @Query("SELECT COUNT(*) FROM effect_presets")
    suspend fun presetCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: EffectPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPresets(presets: List<EffectPresetEntity>)

    @Query("DELETE FROM effect_presets WHERE id = :id")
    suspend fun deletePresetById(id: Long)

    @Query("SELECT * FROM key_effect_overrides")
    fun observeKeyOverrides(): Flow<List<KeyOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKeyOverride(entity: KeyOverrideEntity)

    @Query("DELETE FROM key_effect_overrides WHERE keyId = :keyId")
    suspend fun deleteKeyOverride(keyId: String)

    @Query("DELETE FROM key_effect_overrides")
    suspend fun clearAllKeyOverrides()

    // Personal Dictionary & Recent Words
    @Query("SELECT * FROM dictionary_words ORDER BY frequency DESC, lastUsedAt DESC LIMIT 200")
    fun observeDictionaryWords(): Flow<List<DictionaryWordEntity>>

    @Query("SELECT * FROM dictionary_words WHERE word = :word LIMIT 1")
    suspend fun getWord(word: String): DictionaryWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWord(word: DictionaryWordEntity)

    @Query("DELETE FROM dictionary_words WHERE word = :word")
    suspend fun deleteWord(word: String)

    @Query("DELETE FROM dictionary_words WHERE isCustom = 0")
    suspend fun clearLearnedWords()

    @Query("DELETE FROM dictionary_words")
    suspend fun clearAllWords()

    // Word Shortcuts
    @Query("SELECT * FROM word_shortcuts ORDER BY shortcut ASC")
    fun observeShortcuts(): Flow<List<WordShortcutEntity>>

    @Query("SELECT COUNT(*) FROM word_shortcuts")
    suspend fun shortcutCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShortcut(entity: WordShortcutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcuts(list: List<WordShortcutEntity>)

    @Query("DELETE FROM word_shortcuts WHERE shortcut = :shortcut")
    suspend fun deleteShortcut(shortcut: String)

    // Custom Themes
    @Query("SELECT * FROM custom_themes ORDER BY createdAt DESC")
    fun observeCustomThemes(): Flow<List<CustomThemeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomTheme(theme: CustomThemeEntity)

    @Query("DELETE FROM custom_themes WHERE id = :id")
    suspend fun deleteCustomTheme(id: String)

    // Clipboard History
    @Query("SELECT * FROM clipboard_entries ORDER BY pinned DESC, createdAt DESC LIMIT 30")
    fun observeClipboardEntries(): Flow<List<ClipboardEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboardEntry(entry: ClipboardEntryEntity): Long

    @Query("UPDATE clipboard_entries SET pinned = :pinned WHERE id = :id")
    suspend fun setClipboardPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteClipboardEntry(id: Long)

    @Query("DELETE FROM clipboard_entries WHERE pinned = 0")
    suspend fun clearUnpinnedClipboard()

    @Query("DELETE FROM clipboard_entries")
    suspend fun clearAllClipboard()
}
