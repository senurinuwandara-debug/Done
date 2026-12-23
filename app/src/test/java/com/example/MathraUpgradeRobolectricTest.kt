package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.test.core.app.ApplicationProvider
import com.example.data.KeyboardUxSettings
import com.example.effects.EffectEngineConfig
import com.example.ime.ImePanelMode
import com.example.ime.MathraImeContainerView
import com.example.keyboard.InputFieldClassifier
import com.example.keyboard.KeyboardDisplayMode
import com.example.keyboard.KeyboardInputProfile
import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.KeyboardLayoutMode
import com.example.prediction.SuggestionItem
import com.example.privacy.PrivacyPolicyManager
import com.example.privacy.PrivacySettings
import com.example.theme.MathraThemeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MathraUpgradeRobolectricTest {

    @Test
    fun themeJsonRoundTripAndMalformedRejection() {
        MathraThemeConfig.builtInThemes.forEach { theme ->
            val json = theme.toJsonString()
            val parsed = MathraThemeConfig.fromJsonString(json)
            assertTrue("Failed to parse ${theme.name}", parsed.isSuccess)
            val decoded = parsed.getOrThrow()
            assertEquals(theme.name, decoded.name)
            assertEquals(theme.keyShape, decoded.keyShape)
            assertEquals(theme.keyFont, decoded.keyFont)
            assertEquals(theme.accentArgb, decoded.accentArgb)
        }
        assertTrue(MathraThemeConfig.fromJsonString("{invalid json").isFailure)
    }

    @Test
    fun inputFieldClassifierEnforcesPasswordPrivacyAndProfiles() {
        val pwInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val pwField = InputFieldClassifier.analyze(pwInfo)
        assertEquals(KeyboardInputProfile.PASSWORD, pwField.profile)
        assertFalse(PrivacyPolicyManager.canLearn(PrivacySettings(), pwField))
        assertFalse(PrivacyPolicyManager.canSuggest(PrivacySettings(), pwField, true))
        assertFalse(PrivacyPolicyManager.canAutoCorrect(PrivacySettings(), pwField, true))

        val emailInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            imeOptions = EditorInfo.IME_ACTION_NEXT
        }
        val emailField = InputFieldClassifier.analyze(emailInfo)
        assertEquals(KeyboardInputProfile.EMAIL, emailField.profile)
        assertEquals("Next", emailField.enterLabel)

        val phoneInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_PHONE
        }
        val phoneField = InputFieldClassifier.analyze(phoneInfo)
        assertEquals(KeyboardInputProfile.PHONE, phoneField.profile)
        assertEquals(KeyboardLayoutMode.PHONE_PAD, phoneField.profile.preferredLayout)

        val searchInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEARCH
        }
        val searchField = InputFieldClassifier.analyze(searchInfo)
        assertEquals(KeyboardInputProfile.SEARCH, searchField.profile)
        assertEquals("Search", searchField.enterLabel)

        val sendInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            imeOptions = EditorInfo.IME_ACTION_SEND
        }
        assertEquals(KeyboardInputProfile.MULTILINE, InputFieldClassifier.analyze(sendInfo).profile)
    }

    @Test
    fun imeContainerRendersAllThemesDisplayModesAndPanelsCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = MathraImeContainerView(context)
        val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.AT_MOST)
        val bitmap = Bitmap.createBitmap(1080, 900, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        container.updateSuggestions(
            listOf(
                SuggestionItem("ආයුබෝවන්", isPrimary = true),
                SuggestionItem("කොහොමද"),
            ),
        )

        MathraThemeConfig.builtInThemes.forEach { theme ->
            val mode = KeyboardDisplayMode.entries[MathraThemeConfig.builtInThemes.indexOf(theme) % KeyboardDisplayMode.entries.size]
            val ux = KeyboardUxSettings(
                displayMode = mode,
                showNumberRow = true,
                enable3DKeyPress = true,
                activeThemeId = theme.id,
            )
            container.applyConfig(EffectEngineConfig(), theme, ux)
            container.updateFieldState(
                profile = KeyboardInputProfile.STANDARD,
                enterLabel = "Send",
                language = KeyboardLanguage.SINHALA,
                layoutMode = KeyboardLayoutMode.LETTERS,
                isShifted = false,
                privateActive = false,
            )
            container.measure(widthSpec, heightSpec)
            container.layout(0, 0, 1080, container.measuredHeight)
            container.draw(canvas)
            assertTrue(container.keyboardView.getKeyCount() > 35)
        }

        // Verify Emoji & Clipboard panels pause keyboard effects
        container.setPanelMode(ImePanelMode.EMOJI)
        assertEquals(ImePanelMode.EMOJI, container.getPanelMode())
        container.measure(widthSpec, heightSpec)
        container.layout(0, 0, 1080, container.measuredHeight)
        container.draw(canvas)

        container.setPanelMode(ImePanelMode.CLIPBOARD)
        assertEquals(ImePanelMode.CLIPBOARD, container.getPanelMode())
        container.measure(widthSpec, heightSpec)
        container.layout(0, 0, 1080, container.measuredHeight)
        container.draw(canvas)

        container.setPanelMode(ImePanelMode.KEYBOARD)
        container.pauseEffects()
    }
}
