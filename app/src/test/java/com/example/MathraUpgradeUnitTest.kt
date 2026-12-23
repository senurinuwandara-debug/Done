package com.example

import com.example.keyboard.KeyboardInputProfile
import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.KeyboardLayoutMode
import com.example.keyboard.KeyboardLayouts
import com.example.keyboard.SinhalaInputMode
import com.example.prediction.PersonalWord
import com.example.prediction.SmartPredictionEngine
import com.example.privacy.PrivacyPolicyManager
import com.example.privacy.PrivacySettings
import com.example.theme.MathraThemeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MathraUpgradeUnitTest {

    private val prediction = SmartPredictionEngine()

    @Test
    fun smartPredictionCoversEnglishAutoCorrectShortcutsAndBigrams() {
        val shortcuts = mapOf("omw" to "On my way!")
        val personal = listOf(PersonalWord("MathraStudio", "en", 50))

        // Shortcut priority
        val sc = prediction.suggest(
            currentToken = "omw",
            previousWord = "",
            language = KeyboardLanguage.ENGLISH,
            sinhalaMode = SinhalaInputMode.PHONETIC_SINGLISH,
            personalWords = personal,
            shortcuts = shortcuts,
            allowSuggestions = true,
            allowAutoCorrect = true,
        )
        assertEquals("On my way!", sc.first().text)
        assertTrue(sc.first().isShortcut)

        // Auto-correct
        val fixed = prediction.resolveAutoCorrection(
            token = "teh",
            language = KeyboardLanguage.ENGLISH,
            sinhalaMode = SinhalaInputMode.PHONETIC_SINGLISH,
            shortcuts = shortcuts,
            allowAutoCorrect = true,
        )
        assertEquals("the", fixed)

        // Next-word bigram
        val next = prediction.suggest(
            currentToken = "",
            previousWord = "good",
            language = KeyboardLanguage.ENGLISH,
            sinhalaMode = SinhalaInputMode.PHONETIC_SINGLISH,
            personalWords = personal,
            shortcuts = shortcuts,
            allowSuggestions = true,
            allowAutoCorrect = true,
        )
        assertEquals("morning", next.first().text)

        // Personal dictionary prefix
        val pref = prediction.suggest(
            currentToken = "mathra",
            previousWord = "",
            language = KeyboardLanguage.ENGLISH,
            sinhalaMode = SinhalaInputMode.PHONETIC_SINGLISH,
            personalWords = personal,
            shortcuts = shortcuts,
            allowSuggestions = true,
            allowAutoCorrect = true,
        )
        assertEquals("MathraStudio", pref.first().text)
    }

    @Test
    fun sinhalaPredictionsAndBigramsWorkOffline() {
        val singlish = prediction.suggest(
            currentToken = "ayubowan",
            previousWord = "",
            language = KeyboardLanguage.SINHALA,
            sinhalaMode = SinhalaInputMode.PHONETIC_SINGLISH,
            personalWords = emptyList(),
            shortcuts = emptyMap(),
            allowSuggestions = true,
            allowAutoCorrect = true,
        )
        assertEquals("ආයුබෝවන්", singlish.first().text)

        val bigram = prediction.suggest(
            currentToken = "",
            previousWord = "සුබ",
            language = KeyboardLanguage.SINHALA,
            sinhalaMode = SinhalaInputMode.UNICODE_DIRECT,
            personalWords = emptyList(),
            shortcuts = emptyMap(),
            allowSuggestions = true,
            allowAutoCorrect = true,
        )
        assertEquals("උදෑසනක්", bigram.first().text)
    }

    @Test
    fun privacyRejectsSensitiveClipboardText() {
        val privacy = PrivacySettings()
        assertTrue(PrivacyPolicyManager.looksSensitive("4111 2222 3333 4444"))
        assertTrue(PrivacyPolicyManager.looksSensitive("123456"))
        assertTrue(PrivacyPolicyManager.looksSensitive("MyP@ssw0rd!"))
        assertFalse(PrivacyPolicyManager.looksSensitive("Hello see you tomorrow"))
        assertFalse(PrivacyPolicyManager.shouldStoreClipboardText("123456", privacy, null))
        assertTrue(PrivacyPolicyManager.shouldStoreClipboardText("Meeting at 3pm", privacy, null))
        assertFalse(PrivacyPolicyManager.shouldStoreClipboardText("Meeting at 3pm", privacy.copy(incognitoMode = true), null))
    }

    @Test
    fun layoutsSupportNumberRowContextualProfilesAndAlternates() {
        val withNumbers = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.ENGLISH,
            sinhalaInputMode = SinhalaInputMode.PHONETIC_SINGLISH,
            layoutMode = KeyboardLayoutMode.LETTERS,
            isShifted = false,
            showNumberRow = true,
            profile = KeyboardInputProfile.EMAIL,
        )
        assertEquals(5, withNumbers.size)
        val flat = withNumbers.flatMap { it.keys }
        assertNotNull(flat.firstOrNull { it.label == "@" })
        assertNotNull(flat.firstOrNull { it.label == ".com" })
        assertTrue(flat.first { it.id == "key_a" }.alternates.contains("á"))

        val numPad = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.ENGLISH,
            sinhalaInputMode = SinhalaInputMode.PHONETIC_SINGLISH,
            layoutMode = KeyboardLayoutMode.NUMBER_PAD,
            isShifted = false,
            profile = KeyboardInputProfile.NUMBER,
        )
        assertEquals(4, numPad.size)
    }
}
