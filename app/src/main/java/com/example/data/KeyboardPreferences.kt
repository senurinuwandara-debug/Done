package com.example.data

import com.example.keyboard.KeyboardDisplayMode
import com.example.privacy.PrivacySettings

enum class ToolbarItem(val id: String, val label: String, val glyph: String) {
    EMOJI("emoji", "Emoji", "😊"),
    CLIPBOARD("clip", "Clip", "📋"),
    LANGUAGE("lang", "EN/සිං", "සිං"),
    CURSOR_LEFT("c_left", "Left", "◀"),
    CURSOR_RIGHT("c_right", "Right", "▶"),
    MODE_ONE_HAND("mode", "Mode", "◧"),
    SETTINGS("settings", "Studio", "⚙"),
    ;

    companion object {
        fun fromId(id: String): ToolbarItem? = entries.firstOrNull { it.id == id }
    }
}

data class KeyboardUxSettings(
    val heightScale: Float = 1.0f, // 0.78 .. 1.32
    val keySizeScale: Float = 1.0f, // 0.85 .. 1.18
    val showNumberRow: Boolean = true,
    val showToolbar: Boolean = true,
    val showSuggestions: Boolean = true,
    val autoCorrectEnabled: Boolean = true,
    val enable3DKeyPress: Boolean = true,
    val displayMode: KeyboardDisplayMode = KeyboardDisplayMode.NORMAL,
    val activeThemeId: String = "obsidian_cyber",
    val toolbarItems: List<ToolbarItem> = listOf(
        ToolbarItem.EMOJI,
        ToolbarItem.CLIPBOARD,
        ToolbarItem.LANGUAGE,
        ToolbarItem.CURSOR_LEFT,
        ToolbarItem.CURSOR_RIGHT,
        ToolbarItem.MODE_ONE_HAND,
        ToolbarItem.SETTINGS,
    ),
    val privacy: PrivacySettings = PrivacySettings(),
    val recentEmojis: List<String> = emptyList(),
)
