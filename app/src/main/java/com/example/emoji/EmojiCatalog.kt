package com.example.emoji

enum class EmojiCategory(val id: String, val iconLabel: String, val title: String) {
    RECENT("recent", "🕒", "Recent"),
    SMILEYS("smileys", "😀", "Smileys"),
    GESTURES("gestures", "👍", "Gestures"),
    HEARTS("hearts", "❤️", "Hearts"),
    SRI_LANKA("lk", "🇱🇰", "Travel"),
    FOOD("food", "🍛", "Food"),
    SYMBOLS("symbols", "✨", "Symbols"),
}

object EmojiCatalog {

    val byCategory: Map<EmojiCategory, List<String>> = mapOf(
        EmojiCategory.SMILEYS to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉",
            "😊", "😇", "🥰", "😍", "🤩", "😘", "😋", "😛", "😜", "🤪",
            "😎", "🤓", "🧐", "🥳", "🤗", "🤔", "🤫", "🫡", "😴", "😭",
            "😢", "😡", "🤯", "😱", "🥺", "🙏", "🔥", "💯",
        ),
        EmojiCategory.GESTURES to listOf(
            "👍", "👎", "👌", "✌️", "🤞", "🤟", "🤘", "🤙", "👈", "👉",
            "👆", "👇", "👋", "🤚", "🖐️", "✋", "👏", "🙌", "🤝", "🙏",
            "💪", "🫶", "✍️", "👀",
        ),
        EmojiCategory.HEARTS to listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔",
            "❤️‍🔥", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟", "✨",
        ),
        EmojiCategory.SRI_LANKA to listOf(
            "🇱🇰", "🌴", "🌊", "🐘", "🦚", "🪷", "⛰️", "🌅", "🏖️", "🚂",
            "✈️", "🚗", "🛵", "🏠", "🌙", "⭐", "☀️", "🌈", "⛈️", "🌧️",
        ),
        EmojiCategory.FOOD to listOf(
            "🍛", "🍚", "🍵", "☕", "🥥", "🍌", "🥭", "🍍", "🍉", "🍕",
            "🍔", "🍟", "🍜", "🍰", "🍩", "🍪", "🍫", "🥤", "🧃", "🍦",
        ),
        EmojiCategory.SYMBOLS to listOf(
            "✨", "⚡", "🔥", "💎", "🎯", "🏆", "🎉", "🎊", "🎵", "🎶",
            "💡", "📌", "📍", "✅", "❌", "⚠️", "❓", "❗", "💬", "🔔",
            "🕐", "📅", "🚀", "🌟",
        ),
    )

    fun emojisFor(category: EmojiCategory, recentEmojis: List<String>): List<String> =
        if (category == EmojiCategory.RECENT) {
            recentEmojis.ifEmpty { byCategory[EmojiCategory.SMILEYS].orEmpty().take(12) }
        } else {
            byCategory[category].orEmpty()
        }
}
