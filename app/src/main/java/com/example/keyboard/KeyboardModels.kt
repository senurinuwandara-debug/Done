package com.example.keyboard

enum class KeyboardLanguage(val code: String, val displayLabel: String) {
    ENGLISH("EN", "English"),
    SINHALA("සිං", "සිංහල"),
}

enum class SinhalaInputMode(val id: String, val displayName: String, val description: String) {
    PHONETIC_SINGLISH(
        id = "phonetic",
        displayName = "Phonetic Singlish",
        description = "Type English sounds like 'amma', 'lanka', 'ayubowan' to convert live to Sinhala.",
    ),
    UNICODE_DIRECT(
        id = "unicode_direct",
        displayName = "Direct Sinhala Keys",
        description = "Tap native Sinhala Unicode consonants, vowels, and pillam signs directly.",
    ),
}

enum class KeyboardLayoutMode {
    LETTERS,
    SYMBOLS,
    SYMBOLS_ALT,
    NUMBER_PAD,
    PHONE_PAD,
}

enum class KeyboardInputProfile(
    val label: String,
    val isSensitivePassword: Boolean = false,
    val allowLearning: Boolean = true,
    val allowAutoCorrect: Boolean = true,
    val allowSuggestions: Boolean = true,
    val preferredLayout: KeyboardLayoutMode = KeyboardLayoutMode.LETTERS,
) {
    STANDARD("Text"),
    MULTILINE("Message"),
    SEARCH("Search", allowAutoCorrect = true),
    EMAIL("Email", allowAutoCorrect = false),
    URL("URL", allowAutoCorrect = false, allowSuggestions = true),
    NUMBER("Number", allowLearning = false, allowAutoCorrect = false, allowSuggestions = false, preferredLayout = KeyboardLayoutMode.NUMBER_PAD),
    PHONE("Phone", allowLearning = false, allowAutoCorrect = false, allowSuggestions = false, preferredLayout = KeyboardLayoutMode.PHONE_PAD),
    PASSWORD("Password", isSensitivePassword = true, allowLearning = false, allowAutoCorrect = false, allowSuggestions = false),
}

enum class KeyboardDisplayMode(val id: String, val label: String) {
    NORMAL("normal", "Full"),
    ONE_HANDED_LEFT("one_left", "One-Hand L"),
    ONE_HANDED_RIGHT("one_right", "One-Hand R"),
    FLOATING("floating", "Floating"),
    SPLIT("split", "Split"),
    ;

    companion object {
        fun fromId(id: String?): KeyboardDisplayMode =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

sealed interface KeyAction {
    data class Text(val value: String) : KeyAction
    data object Backspace : KeyAction
    data object Space : KeyAction
    data object Enter : KeyAction
    data object Shift : KeyAction
    data object ToggleSymbols : KeyAction
    data object ToggleSymbolsAlt : KeyAction
    data object ToggleLanguage : KeyAction
    data object ToggleEmoji : KeyAction
    data object ToggleClipboard : KeyAction
    data object CursorLeft : KeyAction
    data object CursorRight : KeyAction
    data object NextIme : KeyAction
    data object OpenSettings : KeyAction
    data object DismissKeyboard : KeyAction
}

data class KeySpec(
    val id: String,
    val label: String,
    val secondaryLabel: String? = null,
    val action: KeyAction,
    val weight: Float = 1f,
    val isSpecial: Boolean = false,
    val alternates: List<String> = emptyList(),
)

data class KeyRow(
    val keys: List<KeySpec>,
    val horizontalPaddingDp: Float = 0f,
    val splitAfterIndex: Int? = null,
)
