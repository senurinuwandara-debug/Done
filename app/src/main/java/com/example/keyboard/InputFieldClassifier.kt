package com.example.keyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo

data class InputFieldAnalysis(
    val profile: KeyboardInputProfile,
    val imeAction: Int,
    val enterLabel: String,
    val isSingleLine: Boolean,
    val autoCapSentences: Boolean,
)

/**
 * Classifies Android EditorInfo across messaging, browser, search, email, URL,
 * numeric, phone, and password fields so MATHRA behaves properly in every app.
 */
object InputFieldClassifier {

    fun analyze(info: EditorInfo?): InputFieldAnalysis {
        if (info == null) {
            return InputFieldAnalysis(
                profile = KeyboardInputProfile.STANDARD,
                imeAction = EditorInfo.IME_ACTION_NONE,
                enterLabel = "↵",
                isSingleLine = false,
                autoCapSentences = true,
            )
        }

        val inputType = info.inputType
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS

        val isPassword = when (klass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }

        val imeAction = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val noEnterAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

        val profile = when {
            isPassword -> KeyboardInputProfile.PASSWORD
            klass == InputType.TYPE_CLASS_PHONE -> KeyboardInputProfile.PHONE
            klass == InputType.TYPE_CLASS_NUMBER || klass == InputType.TYPE_CLASS_DATETIME -> KeyboardInputProfile.NUMBER
            klass == InputType.TYPE_CLASS_TEXT && (
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                ) -> KeyboardInputProfile.EMAIL
            klass == InputType.TYPE_CLASS_TEXT && variation == InputType.TYPE_TEXT_VARIATION_URI -> KeyboardInputProfile.URL
            imeAction == EditorInfo.IME_ACTION_SEARCH -> KeyboardInputProfile.SEARCH
            (flags and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0 -> KeyboardInputProfile.MULTILINE
            else -> KeyboardInputProfile.STANDARD
        }

        val enterLabel = if (noEnterAction && profile == KeyboardInputProfile.MULTILINE) {
            "↵"
        } else {
            when (imeAction) {
                EditorInfo.IME_ACTION_SEND -> "Send"
                EditorInfo.IME_ACTION_SEARCH -> "Search"
                EditorInfo.IME_ACTION_GO -> "Go"
                EditorInfo.IME_ACTION_NEXT -> "Next"
                EditorInfo.IME_ACTION_DONE -> "Done"
                EditorInfo.IME_ACTION_PREVIOUS -> "Prev"
                else -> "↵"
            }
        }

        val autoCap = !profile.isSensitivePassword &&
            profile != KeyboardInputProfile.EMAIL &&
            profile != KeyboardInputProfile.URL &&
            (flags and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0

        return InputFieldAnalysis(
            profile = profile,
            imeAction = imeAction,
            enterLabel = enterLabel,
            isSingleLine = profile != KeyboardInputProfile.MULTILINE,
            autoCapSentences = autoCap,
        )
    }
}
