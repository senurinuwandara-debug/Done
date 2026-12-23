package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dictionary_words")
data class DictionaryWordEntity(
    @PrimaryKey val word: String,
    val language: String, // "en" or "si"
    val frequency: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis(),
    val isCustom: Boolean = false,
)

@Entity(tableName = "word_shortcuts")
data class WordShortcutEntity(
    @PrimaryKey val shortcut: String,
    val expansion: String,
    val language: String = "en",
)

@Entity(tableName = "custom_themes")
data class CustomThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val themeJson: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "clipboard_entries")
data class ClipboardEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
