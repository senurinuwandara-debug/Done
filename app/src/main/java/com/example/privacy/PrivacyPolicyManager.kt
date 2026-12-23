package com.example.privacy

import com.example.keyboard.InputFieldAnalysis

data class PrivacySettings(
    val incognitoMode: Boolean = false,
    val disableLearningInPasswords: Boolean = true,
    val personalLearningEnabled: Boolean = true,
    val clipboardHistoryEnabled: Boolean = true,
    val skipSensitiveClipboardItems: Boolean = true,
) {
    /** Hard architectural guarantee: MATHRA never logs or uploads keystrokes. */
    val keystrokeLoggingEnabled: Boolean get() = false
    val cloudUploadEnabled: Boolean get() = false
}

/**
 * Enforces strict privacy rules for passwords, incognito mode, and sensitive clipboard strings.
 */
object PrivacyPolicyManager {

    private val cardOrPinPattern = Regex("^\\d{4,19}$")
    private val formattedCardPattern = Regex("^(?:\\d{4}[-\\s]){3}\\d{4}$")

    fun canLearn(privacy: PrivacySettings, field: InputFieldAnalysis): Boolean {
        if (privacy.incognitoMode) return false
        if (!privacy.personalLearningEnabled) return false
        if (field.profile.isSensitivePassword && privacy.disableLearningInPasswords) return false
        return field.profile.allowLearning
    }

    fun canSuggest(privacy: PrivacySettings, field: InputFieldAnalysis, userEnabledSuggestions: Boolean): Boolean {
        if (!userEnabledSuggestions) return false
        if (field.profile.isSensitivePassword) return false
        return field.profile.allowSuggestions
    }

    fun canAutoCorrect(privacy: PrivacySettings, field: InputFieldAnalysis, userEnabledAutoCorrect: Boolean): Boolean {
        if (!userEnabledAutoCorrect) return false
        if (field.profile.isSensitivePassword) return false
        return field.profile.allowAutoCorrect
    }

    fun shouldStoreClipboardText(
        text: String,
        privacy: PrivacySettings,
        field: InputFieldAnalysis?,
    ): Boolean {
        if (!privacy.clipboardHistoryEnabled || privacy.incognitoMode) return false
        if (field?.profile?.isSensitivePassword == true) return false
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > 500) return false
        if (privacy.skipSensitiveClipboardItems && looksSensitive(trimmed)) return false
        return true
    }

    fun looksSensitive(text: String): Boolean {
        val compact = text.trim()
        if (cardOrPinPattern.matches(compact)) return true
        if (formattedCardPattern.matches(compact)) return true
        if (compact.length in 8..32 &&
            !compact.contains(' ') &&
            compact.any { it.isDigit() } &&
            compact.any { it.isUpperCase() } &&
            compact.any { !it.isLetterOrDigit() }
        ) {
            return true
        }
        return false
    }
}
