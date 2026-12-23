package com.example.ime

import android.content.BroadcastReceiver
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.inputmethodservice.InputMethodService
import android.os.PowerManager
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import com.example.MainActivity
import com.example.MathraApplication
import com.example.data.MathraEffectRepository
import com.example.data.MathraKeyboardStore
import com.example.data.ToolbarItem
import com.example.effects.BatteryOptimizer
import com.example.keyboard.InputFieldAnalysis
import com.example.keyboard.InputFieldClassifier
import com.example.keyboard.KeyAction
import com.example.keyboard.KeyboardDisplayMode
import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.KeyboardLayoutMode
import com.example.keyboard.SinhalaInputMode
import com.example.keyboard.SinhalaTransliterator
import com.example.prediction.SmartPredictionEngine
import com.example.prediction.SuggestionItem
import com.example.privacy.PrivacyPolicyManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Production-grade native Android InputMethodService for MATHRA Keyboard.
 * Integrates:
 *  - Universal EditorInfo input profiles (chat, multiline, search, email, URL, numeric, phone, password)
 *  - Original Sinhala (phonetic Singlish + direct Unicode) & English typing engines
 *  - Offline SmartPredictionEngine (prefix, next-word bigrams, auto-correct, shortcuts, personal dictionary)
 *  - Independent Theme Engine + 3D keycap animations + all 15 Phase 09 live effects
 *  - Native Emoji Grid & Local Clipboard Manager (with sensitive-text filter)
 *  - Cursor movement, backspace repeat, long-press alternates, one-handed/floating/split modes
 *  - Strict Battery-First lifecycle & zero keystroke logging / zero network transmission
 */
class MathraInputMethodService : InputMethodService() {

    private var containerView: MathraImeContainerView? = null
    private lateinit var effectRepository: MathraEffectRepository
    private lateinit var keyboardStore: MathraKeyboardStore
    private val predictionEngine = SmartPredictionEngine()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var language: KeyboardLanguage = KeyboardLanguage.ENGLISH
    private var layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.LETTERS
    private var isShifted: Boolean = false
    private var currentField: InputFieldAnalysis = InputFieldClassifier.analyze(null)
    private val phoneticBuffer = StringBuilder()
    private var currentWordBuffer = StringBuilder()
    private var lastCommittedWord: String = ""
    private var receiverRegistered = false
    private var clipboardListenerRegistered = false

    private val clipboardManager by lazy {
        getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        val clip = clipboardManager?.primaryClip ?: return@OnPrimaryClipChangedListener
        val text = clip.getItemAt(0)?.coerceToText(this)?.toString() ?: return@OnPrimaryClipChangedListener
        val ux = keyboardStore.getUxSnapshot()
        if (PrivacyPolicyManager.shouldStoreClipboardText(text, ux.privacy, currentField)) {
            keyboardStore.addClipboardText(text)
        }
    }

    private val systemPowerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val state = BatteryOptimizer.readDeviceState(context, isKeyboardVisible = isInputViewShown)
            containerView?.keyboardView?.updateDeviceState(state)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val app = application as MathraApplication
        effectRepository = app.effectRepository
        keyboardStore = app.keyboardStore

        serviceScope.launch {
            effectRepository.configFlow.collect { cfg ->
                pushVisualState()
            }
        }
        serviceScope.launch {
            keyboardStore.uxSettings.collect {
                pushVisualState()
                refreshSuggestions()
            }
        }
        serviceScope.launch {
            keyboardStore.customThemes.collect {
                pushVisualState()
            }
        }
        serviceScope.launch {
            keyboardStore.clipboardEntries.collect { entries ->
                containerView?.updateClipboardEntries(entries)
            }
        }
    }

    override fun onCreateInputView(): View {
        val container = MathraImeContainerView(this).apply {
            onKeyAction = { action, _ -> handleKeyAction(action) }
            onSuggestionClicked = { item -> applySuggestion(item) }
            onEmojiClicked = { emoji -> handleEmojiInserted(emoji) }
            onClipboardPaste = { entry ->
                commitActiveBuffers(currentInputConnection)
                currentInputConnection?.commitText(entry.text, 1)
                setPanelMode(ImePanelMode.KEYBOARD)
            }
            onClipboardTogglePin = { entry -> keyboardStore.toggleClipboardPin(entry) }
            onClipboardDelete = { entry -> keyboardStore.deleteClipboardEntry(entry.id) }
            onClipboardClearUnpinned = { keyboardStore.clearUnpinnedClipboard() }
            onToolbarAction = { item -> handleToolbarAction(item) }
            updateClipboardEntries(keyboardStore.clipboardEntries.value)
        }
        containerView = container
        pushVisualState()
        return container
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        phoneticBuffer.clear()
        currentWordBuffer.clear()
        lastCommittedWord = ""
        currentField = InputFieldClassifier.analyze(info)
        layoutMode = currentField.profile.preferredLayout
        isShifted = currentField.autoCapSentences

        registerReceiversIfNeeded()
        containerView?.apply {
            setPanelMode(ImePanelMode.KEYBOARD)
            pushVisualState()
            resumeEffects()
        }
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        commitActiveBuffers(currentInputConnection)
        unregisterReceiversIfNeeded()
        containerView?.pauseEffects()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        commitActiveBuffers(currentInputConnection)
        unregisterReceiversIfNeeded()
        containerView?.pauseEffects()
        super.onWindowHidden()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (candidatesStart == -1 && candidatesEnd == -1 && phoneticBuffer.isNotEmpty()) {
            phoneticBuffer.clear()
        }
    }

    override fun onDestroy() {
        unregisterReceiversIfNeeded()
        containerView?.pauseEffects()
        containerView = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleToolbarAction(item: ToolbarItem) {
        when (item) {
            ToolbarItem.EMOJI -> {
                val c = containerView ?: return
                c.setPanelMode(if (c.getPanelMode() == ImePanelMode.EMOJI) ImePanelMode.KEYBOARD else ImePanelMode.EMOJI)
            }
            ToolbarItem.CLIPBOARD -> {
                val c = containerView ?: return
                c.setPanelMode(if (c.getPanelMode() == ImePanelMode.CLIPBOARD) ImePanelMode.KEYBOARD else ImePanelMode.CLIPBOARD)
            }
            ToolbarItem.LANGUAGE -> handleKeyAction(KeyAction.ToggleLanguage)
            ToolbarItem.CURSOR_LEFT -> handleKeyAction(KeyAction.CursorLeft)
            ToolbarItem.CURSOR_RIGHT -> handleKeyAction(KeyAction.CursorRight)
            ToolbarItem.MODE_ONE_HAND -> {
                val modes = KeyboardDisplayMode.entries
                keyboardStore.updateUxSettings { ux ->
                    val next = modes[(modes.indexOf(ux.displayMode) + 1) % modes.size]
                    ux.copy(displayMode = next)
                }
            }
            ToolbarItem.SETTINGS -> {
                val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }
        }
    }

    private fun handleEmojiInserted(emoji: String) {
        commitActiveBuffers(currentInputConnection)
        currentInputConnection?.commitText(emoji, 1)
        if (!currentField.profile.isSensitivePassword && !keyboardStore.getUxSnapshot().privacy.incognitoMode) {
            keyboardStore.recordRecentEmoji(emoji)
        }
    }

    private fun handleKeyAction(action: KeyAction) {
        val ic = currentInputConnection ?: return
        val cfg = effectRepository.getSnapshot()
        val ux = keyboardStore.getUxSnapshot()

        when (action) {
            is KeyAction.Text -> {
                val isSinglish = language == KeyboardLanguage.SINHALA &&
                    cfg.sinhalaInputMode == SinhalaInputMode.PHONETIC_SINGLISH &&
                    layoutMode == KeyboardLayoutMode.LETTERS &&
                    action.value.length == 1 &&
                    action.value[0].isLetter()
                if (isSinglish) {
                    phoneticBuffer.append(action.value)
                    ic.setComposingText(SinhalaTransliterator.transliterate(phoneticBuffer.toString()), 1)
                } else {
                    commitActiveBuffers(ic)
                    ic.commitText(action.value, 1)
                    if (action.value.length == 1 && (action.value[0].isLetter() || action.value[0].code in 0x0D80..0x0DFF)) {
                        currentWordBuffer.append(action.value)
                    } else if (action.value == "." || action.value == "?" || action.value == "!") {
                        recordCurrentWordIfAllowed()
                        if (currentField.autoCapSentences) isShifted = true
                    } else if (action.value == "," || action.value == " ") {
                        recordCurrentWordIfAllowed()
                    }
                }
                if (isShifted && action.value.length == 1 && action.value[0].isLetter()) {
                    isShifted = false
                }
                pushVisualState()
                refreshSuggestions()
            }
            KeyAction.Space -> {
                val allowAuto = PrivacyPolicyManager.canAutoCorrect(ux.privacy, currentField, ux.autoCorrectEnabled)
                if (phoneticBuffer.isNotEmpty()) {
                    val raw = phoneticBuffer.toString()
                    val smart = predictionEngine.resolveAutoCorrection(
                        token = raw,
                        language = language,
                        sinhalaMode = cfg.sinhalaInputMode,
                        shortcuts = keyboardStore.shortcutsMapSnapshot(),
                        allowAutoCorrect = allowAuto,
                    ) ?: SinhalaTransliterator.transliterate(raw)
                    phoneticBuffer.clear()
                    ic.commitText("$smart ", 1)
                    lastCommittedWord = smart
                    if (PrivacyPolicyManager.canLearn(ux.privacy, currentField)) {
                        keyboardStore.learnWord(smart, "si")
                    }
                } else {
                    val rawWord = currentWordBuffer.toString()
                    val corrected = predictionEngine.resolveAutoCorrection(
                        token = rawWord,
                        language = language,
                        sinhalaMode = cfg.sinhalaInputMode,
                        shortcuts = keyboardStore.shortcutsMapSnapshot(),
                        allowAutoCorrect = allowAuto,
                    )
                    if (corrected != null && corrected != rawWord) {
                        ic.deleteSurroundingText(rawWord.length, 0)
                        ic.commitText("$corrected ", 1)
                        lastCommittedWord = corrected
                    } else {
                        ic.commitText(" ", 1)
                        if (rawWord.isNotBlank()) {
                            lastCommittedWord = rawWord
                            if (PrivacyPolicyManager.canLearn(ux.privacy, currentField)) {
                                keyboardStore.learnWord(rawWord, if (language == KeyboardLanguage.SINHALA) "si" else "en")
                            }
                        }
                    }
                    currentWordBuffer.clear()
                }
                refreshSuggestions()
            }
            KeyAction.Backspace -> {
                if (phoneticBuffer.isNotEmpty()) {
                    phoneticBuffer.deleteCharAt(phoneticBuffer.length - 1)
                    if (phoneticBuffer.isEmpty()) {
                        ic.commitText("", 1)
                    } else {
                        ic.setComposingText(SinhalaTransliterator.transliterate(phoneticBuffer.toString()), 1)
                    }
                } else {
                    val selected = ic.getSelectedText(0)
                    if (!selected.isNullOrEmpty()) {
                        ic.commitText("", 1)
                    } else {
                        ic.deleteSurroundingText(1, 0)
                    }
                    if (currentWordBuffer.isNotEmpty()) {
                        currentWordBuffer.deleteCharAt(currentWordBuffer.length - 1)
                    }
                }
                refreshSuggestions()
            }
            KeyAction.Enter -> {
                commitActiveBuffers(ic)
                val actionId = currentField.imeAction
                if (actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED && currentField.isSingleLine) {
                    ic.performEditorAction(actionId)
                } else {
                    ic.commitText("\n", 1)
                }
                refreshSuggestions()
            }
            KeyAction.Shift -> {
                isShifted = !isShifted
                pushVisualState()
            }
            KeyAction.ToggleSymbols -> {
                commitActiveBuffers(ic)
                layoutMode = if (layoutMode == KeyboardLayoutMode.LETTERS) {
                    KeyboardLayoutMode.SYMBOLS
                } else {
                    KeyboardLayoutMode.LETTERS
                }
                pushVisualState()
            }
            KeyAction.ToggleSymbolsAlt -> {
                commitActiveBuffers(ic)
                layoutMode = KeyboardLayoutMode.SYMBOLS_ALT
                pushVisualState()
            }
            KeyAction.ToggleLanguage -> {
                commitActiveBuffers(ic)
                language = if (language == KeyboardLanguage.ENGLISH) {
                    KeyboardLanguage.SINHALA
                } else {
                    KeyboardLanguage.ENGLISH
                }
                layoutMode = KeyboardLayoutMode.LETTERS
                pushVisualState()
                refreshSuggestions()
            }
            KeyAction.CursorLeft -> moveCursor(ic, KeyEvent.KEYCODE_DPAD_LEFT)
            KeyAction.CursorRight -> moveCursor(ic, KeyEvent.KEYCODE_DPAD_RIGHT)
            KeyAction.ToggleEmoji -> handleToolbarAction(ToolbarItem.EMOJI)
            KeyAction.ToggleClipboard -> handleToolbarAction(ToolbarItem.CLIPBOARD)
            KeyAction.NextIme -> {
                val imm = getSystemService(InputMethodManager::class.java)
                runCatching { imm?.showInputMethodPicker() }
            }
            KeyAction.OpenSettings -> handleToolbarAction(ToolbarItem.SETTINGS)
            KeyAction.DismissKeyboard -> requestHideSelf(0)
        }
    }

    private fun applySuggestion(item: SuggestionItem) {
        val ic = currentInputConnection ?: return
        if (phoneticBuffer.isNotEmpty()) {
            phoneticBuffer.clear()
            ic.commitText("${item.text} ", 1)
        } else if (currentWordBuffer.isNotEmpty()) {
            ic.deleteSurroundingText(currentWordBuffer.length, 0)
            currentWordBuffer.clear()
            ic.commitText("${item.text} ", 1)
        } else {
            ic.commitText("${item.text} ", 1)
        }
        lastCommittedWord = item.text
        val ux = keyboardStore.getUxSnapshot()
        if (PrivacyPolicyManager.canLearn(ux.privacy, currentField)) {
            val lang = if (language == KeyboardLanguage.SINHALA) "si" else "en"
            keyboardStore.learnWord(item.text, lang)
        }
        refreshSuggestions()
    }

    private fun moveCursor(ic: InputConnection, keyCode: Int) {
        commitActiveBuffers(ic)
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun commitActiveBuffers(ic: InputConnection?) {
        if (phoneticBuffer.isNotEmpty()) {
            val converted = SinhalaTransliterator.transliterate(phoneticBuffer.toString())
            phoneticBuffer.clear()
            ic?.commitText(converted, 1)
            lastCommittedWord = converted
        }
        recordCurrentWordIfAllowed()
    }

    private fun recordCurrentWordIfAllowed() {
        val w = currentWordBuffer.toString()
        currentWordBuffer.clear()
        if (w.isNotBlank()) {
            lastCommittedWord = w
            val ux = keyboardStore.getUxSnapshot()
            if (PrivacyPolicyManager.canLearn(ux.privacy, currentField)) {
                keyboardStore.learnWord(w, if (language == KeyboardLanguage.SINHALA) "si" else "en")
            }
        }
    }

    private fun refreshSuggestions() {
        val ux = keyboardStore.getUxSnapshot()
        val canSuggest = PrivacyPolicyManager.canSuggest(ux.privacy, currentField, ux.showSuggestions)
        val allowAuto = PrivacyPolicyManager.canAutoCorrect(ux.privacy, currentField, ux.autoCorrectEnabled)
        val token = if (phoneticBuffer.isNotEmpty()) phoneticBuffer.toString() else currentWordBuffer.toString()
        val suggestions = predictionEngine.suggest(
            currentToken = token,
            previousWord = lastCommittedWord,
            language = language,
            sinhalaMode = effectRepository.getSnapshot().sinhalaInputMode,
            personalWords = keyboardStore.personalWordsSnapshot(),
            shortcuts = keyboardStore.shortcutsMapSnapshot(),
            allowSuggestions = canSuggest,
            allowAutoCorrect = allowAuto,
        )
        containerView?.updateSuggestions(suggestions)
    }

    private fun pushVisualState() {
        val c = containerView ?: return
        val cfg = effectRepository.getSnapshot()
        val ux = keyboardStore.getUxSnapshot()
        val theme = keyboardStore.getActiveTheme()
        val device = BatteryOptimizer.readDeviceState(this, isKeyboardVisible = isInputViewShown)
        c.applyConfig(cfg, theme, ux, device)
        c.updateFieldState(
            profile = currentField.profile,
            enterLabel = currentField.enterLabel,
            language = language,
            layoutMode = layoutMode,
            isShifted = isShifted,
            privateActive = currentField.profile.isSensitivePassword || ux.privacy.incognitoMode,
        )
    }

    private fun registerReceiversIfNeeded() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            }
            runCatching {
                registerReceiver(systemPowerReceiver, filter)
                receiverRegistered = true
            }
        }
        if (!clipboardListenerRegistered) {
            runCatching {
                clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
                clipboardListenerRegistered = true
            }
        }
    }

    private fun unregisterReceiversIfNeeded() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(systemPowerReceiver) }
            receiverRegistered = false
        }
        if (clipboardListenerRegistered) {
            runCatching { clipboardManager?.removePrimaryClipChangedListener(clipboardListener) }
            clipboardListenerRegistered = false
        }
    }
}
