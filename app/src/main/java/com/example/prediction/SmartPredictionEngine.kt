package com.example.prediction

import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.SinhalaInputMode
import com.example.keyboard.SinhalaTransliterator
import com.example.sinhala.SinhalaLexicon

data class SuggestionItem(
    val text: String,
    val isPrimary: Boolean = false,
    val isShortcut: Boolean = false,
    val isAutoCorrect: Boolean = false,
)

data class PersonalWord(
    val word: String,
    val language: String,
    val frequency: Int,
)

/**
 * Modular offline prediction engine supporting:
 * - Current-word prefix suggestions (English & Sinhala)
 * - Live Singlish-to-Sinhala phonetic primary candidate + smart word lookup
 * - Context-aware next-word prediction
 * - Auto-correction on space
 * - Custom word shortcuts & personal/frequent dictionary
 *
 * Strictly privacy-safe: returns empty suggestions and never learns in password/incognito mode.
 */
class SmartPredictionEngine {

    fun suggest(
        currentToken: String,
        previousWord: String,
        language: KeyboardLanguage,
        sinhalaMode: SinhalaInputMode,
        personalWords: List<PersonalWord>,
        shortcuts: Map<String, String>,
        allowSuggestions: Boolean,
        allowAutoCorrect: Boolean,
        maxResults: Int = 4,
    ): List<SuggestionItem> {
        if (!allowSuggestions) return emptyList()

        val results = ArrayList<SuggestionItem>(maxResults + 2)
        val seen = HashSet<String>()

        fun addUnique(item: SuggestionItem) {
            val key = item.text.lowercase()
            if (key.isNotBlank() && seen.add(key) && results.size < maxResults) {
                results.add(item)
            }
        }

        val token = currentToken.trim()

        // 1. Custom shortcut match takes top priority
        if (token.isNotEmpty()) {
            val shortcutMatch = shortcuts[token.lowercase()]
            if (shortcutMatch != null) {
                addUnique(SuggestionItem(shortcutMatch, isPrimary = true, isShortcut = true))
            }
        }

        // 2. Empty current token -> context-aware next-word prediction
        if (token.isEmpty()) {
            val prev = previousWord.trim().lowercase()
            val bigrams = if (language == KeyboardLanguage.SINHALA) {
                SinhalaLexicon.nextWordBigrams[previousWord.trim()].orEmpty()
            } else {
                EnglishLexicon.nextWordBigrams[prev].orEmpty()
            }
            bigrams.forEachIndexed { idx, w ->
                addUnique(SuggestionItem(w, isPrimary = idx == 0))
            }
            if (results.size < maxResults) {
                val langCode = if (language == KeyboardLanguage.SINHALA) "si" else "en"
                personalWords
                    .filter { it.language == langCode }
                    .sortedByDescending { it.frequency }
                    .forEach { addUnique(SuggestionItem(it.word)) }
            }
            if (results.size < maxResults) {
                val defaults = if (language == KeyboardLanguage.SINHALA) {
                    listOf("ආයුබෝවන්", "කොහොමද", "හොඳයි", "ස්තුතියි")
                } else {
                    listOf("I", "Hi", "Thanks", "Good")
                }
                defaults.forEach { addUnique(SuggestionItem(it)) }
            }
            return results
        }

        // 3. Sinhala phonetic Singlish mode
        if (language == KeyboardLanguage.SINHALA && sinhalaMode == SinhalaInputMode.PHONETIC_SINGLISH) {
            val lower = token.lowercase()
            val exactSinglish = SinhalaLexicon.commonSinglishMap[lower]
            if (exactSinglish != null) {
                addUnique(SuggestionItem(exactSinglish, isPrimary = true))
            }
            val liveConverted = SinhalaTransliterator.transliterate(token)
            if (liveConverted.isNotBlank()) {
                addUnique(SuggestionItem(liveConverted, isPrimary = results.isEmpty()))
            }
            SinhalaLexicon.commonSinglishMap.entries
                .filter { it.key.startsWith(lower) && it.value != exactSinglish }
                .take(2)
                .forEach { addUnique(SuggestionItem(it.value)) }
            SinhalaLexicon.coreWords
                .filter { it.startsWith(liveConverted) }
                .forEach { addUnique(SuggestionItem(it)) }
            // Keep raw Roman spelling accessible as final option
            addUnique(SuggestionItem(token))
            return results
        }

        // 4. Direct Sinhala Unicode prefix suggestions
        if (language == KeyboardLanguage.SINHALA) {
            personalWords
                .filter { it.language == "si" && it.word.startsWith(token) }
                .sortedByDescending { it.frequency }
                .forEach { addUnique(SuggestionItem(it.word, isPrimary = results.isEmpty())) }
            SinhalaLexicon.coreWords
                .filter { it.startsWith(token) }
                .forEach { addUnique(SuggestionItem(it, isPrimary = results.isEmpty())) }
            addUnique(SuggestionItem(token))
            return results
        }

        // 5. English mode: Auto-correct + personal words + core dictionary prefix
        val lower = token.lowercase()
        val correction = if (allowAutoCorrect) EnglishLexicon.autoCorrectMap[lower] else null
        if (correction != null) {
            addUnique(SuggestionItem(matchCase(token, correction), isPrimary = true, isAutoCorrect = true))
        }
        personalWords
            .filter { it.language == "en" && it.word.lowercase().startsWith(lower) }
            .sortedByDescending { it.frequency }
            .forEach { addUnique(SuggestionItem(matchCase(token, it.word), isPrimary = results.isEmpty())) }
        EnglishLexicon.coreWords
            .filter { it.lowercase().startsWith(lower) }
            .forEach { addUnique(SuggestionItem(matchCase(token, it), isPrimary = results.isEmpty())) }
        addUnique(SuggestionItem(token))
        return results
    }

    fun resolveAutoCorrection(
        token: String,
        language: KeyboardLanguage,
        sinhalaMode: SinhalaInputMode,
        shortcuts: Map<String, String>,
        allowAutoCorrect: Boolean,
    ): String? {
        if (!allowAutoCorrect || token.isBlank()) return null
        val lower = token.lowercase()
        shortcuts[lower]?.let { return it }
        if (language == KeyboardLanguage.SINHALA && sinhalaMode == SinhalaInputMode.PHONETIC_SINGLISH) {
            return SinhalaLexicon.commonSinglishMap[lower]
        }
        if (language == KeyboardLanguage.ENGLISH) {
            val fixed = EnglishLexicon.autoCorrectMap[lower] ?: return null
            return matchCase(token, fixed)
        }
        return null
    }

    private fun matchCase(source: String, target: String): String = when {
        source.length > 1 && source.all { it.isUpperCase() } -> target.uppercase()
        source.firstOrNull()?.isUpperCase() == true -> target.replaceFirstChar { it.uppercase() }
        else -> target
    }
}
