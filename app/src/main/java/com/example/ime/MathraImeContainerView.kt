package com.example.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.data.ClipboardEntryEntity
import com.example.data.KeyboardUxSettings
import com.example.data.ToolbarItem
import com.example.effects.DevicePerformanceState
import com.example.effects.EffectEngineConfig
import com.example.emoji.EmojiCatalog
import com.example.emoji.EmojiCategory
import com.example.keyboard.KeyAction
import com.example.keyboard.KeySpec
import com.example.keyboard.KeyboardDisplayMode
import com.example.keyboard.KeyboardInputProfile
import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.KeyboardLayoutMode
import com.example.prediction.SuggestionItem
import com.example.theme.MathraThemeConfig

enum class ImePanelMode {
    KEYBOARD,
    EMOJI,
    CLIPBOARD,
}

/**
 * Complete native Android IME root container combining:
 *  - Customizable Toolbar (Emoji, Clipboard, EN/සිං, Cursor ←/→, Mode switcher, Studio Settings)
 *  - Smart Suggestion Strip (EN + Sinhala + Auto-correct + Shortcut + Password Private Mode lock)
 *  - MathraKeyboardView (all 15 live effects + Theme Engine + 3D press)
 *  - Native Emoji Grid panel (categories + recent emojis)
 *  - Native Clipboard Manager panel (paste, pin, delete, clear unpinned)
 */
class MathraImeContainerView(context: Context) : LinearLayout(context) {

    val keyboardView = MathraKeyboardView(context)

    var onKeyAction: ((KeyAction, KeySpec) -> Unit)? = null
        set(value) {
            field = value
            keyboardView.onKeyAction = value
        }
    var onSuggestionClicked: ((SuggestionItem) -> Unit)? = null
    var onEmojiClicked: ((String) -> Unit)? = null
    var onClipboardPaste: ((ClipboardEntryEntity) -> Unit)? = null
    var onClipboardTogglePin: ((ClipboardEntryEntity) -> Unit)? = null
    var onClipboardDelete: ((ClipboardEntryEntity) -> Unit)? = null
    var onClipboardClearUnpinned: (() -> Unit)? = null
    var onToolbarAction: ((ToolbarItem) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val toolbarRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, (40f * density).toInt())
        setPadding(dp(6), dp(2), dp(6), dp(2))
    }

    private val suggestionScroll = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, (36f * density).toInt())
    }
    private val suggestionRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(2), dp(8), dp(2))
    }

    private val panelContainer = LinearLayout(context).apply {
        orientation = VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }

    private val emojiPanel = LinearLayout(context).apply {
        orientation = VERTICAL
        visibility = GONE
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, (238f * density).toInt())
    }
    private val emojiCatRow = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(4))
    }
    private val emojiGrid = GridLayout(context).apply {
        columnCount = 8
        setPadding(dp(6), dp(4), dp(6), dp(8))
    }

    private val clipboardPanel = LinearLayout(context).apply {
        orientation = VERTICAL
        visibility = GONE
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, (238f * density).toInt())
    }
    private val clipboardHeader = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), dp(6), dp(10), dp(4))
    }
    private val clipboardList = LinearLayout(context).apply {
        orientation = VERTICAL
        setPadding(dp(8), dp(2), dp(8), dp(8))
    }

    private var currentTheme: MathraThemeConfig = MathraThemeConfig.OBSIDIAN_CYBER
    private var currentUx: KeyboardUxSettings = KeyboardUxSettings()
    private var currentPanelMode: ImePanelMode = ImePanelMode.KEYBOARD
    private var selectedEmojiCategory: EmojiCategory = EmojiCategory.SMILEYS
    private var currentSuggestions: List<SuggestionItem> = emptyList()
    private var currentProfile: KeyboardInputProfile = KeyboardInputProfile.STANDARD
    private var isPrivateMode: Boolean = false
    private var currentLanguage: KeyboardLanguage = KeyboardLanguage.ENGLISH
    private var currentClipboard: List<ClipboardEntryEntity> = emptyList()

    init {
        orientation = VERTICAL
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)

        suggestionScroll.addView(suggestionRow)
        addView(toolbarRow)
        addView(suggestionScroll)

        // Build Emoji Drawer
        val emojiScroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        emojiScroll.addView(emojiGrid)
        emojiPanel.addView(emojiCatRow)
        emojiPanel.addView(emojiScroll)

        // Build Clipboard Drawer
        val clipScroll = ScrollView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        }
        clipScroll.addView(clipboardList)
        clipboardPanel.addView(clipboardHeader)
        clipboardPanel.addView(clipScroll)

        panelContainer.addView(keyboardView)
        panelContainer.addView(emojiPanel)
        panelContainer.addView(clipboardPanel)
        addView(panelContainer)

        applyThemeAndUx(currentTheme, currentUx)
        rebuildEmojiPanel()
        rebuildClipboardPanel()
    }

    fun applyConfig(
        effectConfig: EffectEngineConfig,
        theme: MathraThemeConfig,
        ux: KeyboardUxSettings,
        deviceState: DevicePerformanceState? = null,
    ) {
        currentTheme = theme
        currentUx = ux
        keyboardView.applyEngineConfig(effectConfig, deviceState)
        applyThemeAndUx(theme, ux)
    }

    fun applyThemeAndUx(theme: MathraThemeConfig, ux: KeyboardUxSettings) {
        currentTheme = theme
        currentUx = ux
        setBackgroundColor(theme.backgroundStartArgb)
        toolbarRow.setBackgroundColor(theme.toolbarBgArgb)
        suggestionScroll.setBackgroundColor(theme.toolbarBgArgb)
        emojiPanel.setBackgroundColor(theme.backgroundStartArgb)
        clipboardPanel.setBackgroundColor(theme.backgroundStartArgb)

        toolbarRow.visibility = if (ux.showToolbar) VISIBLE else GONE
        suggestionScroll.visibility = if (ux.showSuggestions) VISIBLE else GONE
        keyboardView.applyThemeAndUx(theme, ux)

        rebuildToolbar()
        rebuildSuggestions()
        if (currentPanelMode == ImePanelMode.EMOJI) rebuildEmojiPanel()
        if (currentPanelMode == ImePanelMode.CLIPBOARD) rebuildClipboardPanel()
    }

    fun updateFieldState(
        profile: KeyboardInputProfile,
        enterLabel: String,
        language: KeyboardLanguage,
        layoutMode: KeyboardLayoutMode,
        isShifted: Boolean,
        privateActive: Boolean,
    ) {
        currentProfile = profile
        isPrivateMode = privateActive
        currentLanguage = language
        keyboardView.inputProfile = profile
        keyboardView.enterLabel = enterLabel
        keyboardView.language = language
        keyboardView.layoutMode = layoutMode
        keyboardView.isShifted = isShifted
        rebuildToolbar()
        rebuildSuggestions()
    }

    fun updateSuggestions(items: List<SuggestionItem>) {
        currentSuggestions = items
        rebuildSuggestions()
    }

    fun updateClipboardEntries(entries: List<ClipboardEntryEntity>) {
        currentClipboard = entries
        if (currentPanelMode == ImePanelMode.CLIPBOARD) {
            rebuildClipboardPanel()
        }
    }

    fun setPanelMode(mode: ImePanelMode) {
        currentPanelMode = mode
        keyboardView.visibility = if (mode == ImePanelMode.KEYBOARD) VISIBLE else GONE
        emojiPanel.visibility = if (mode == ImePanelMode.EMOJI) VISIBLE else GONE
        clipboardPanel.visibility = if (mode == ImePanelMode.CLIPBOARD) VISIBLE else GONE
        if (mode == ImePanelMode.KEYBOARD) {
            keyboardView.resumeEffects()
        } else {
            keyboardView.pauseEffects()
        }
        if (mode == ImePanelMode.EMOJI) rebuildEmojiPanel()
        if (mode == ImePanelMode.CLIPBOARD) rebuildClipboardPanel()
        rebuildToolbar()
    }

    fun getPanelMode(): ImePanelMode = currentPanelMode

    fun pauseEffects() = keyboardView.pauseEffects()
    fun resumeEffects() {
        if (currentPanelMode == ImePanelMode.KEYBOARD) keyboardView.resumeEffects()
    }

    private fun rebuildToolbar() {
        toolbarRow.removeAllViews()
        currentUx.toolbarItems.forEach { item ->
            val active = (item == ToolbarItem.EMOJI && currentPanelMode == ImePanelMode.EMOJI) ||
                (item == ToolbarItem.CLIPBOARD && currentPanelMode == ImePanelMode.CLIPBOARD)
            val displayText = when (item) {
                ToolbarItem.LANGUAGE -> currentLanguage.code
                ToolbarItem.MODE_ONE_HAND -> when (currentUx.displayMode) {
                    KeyboardDisplayMode.NORMAL -> "▭"
                    KeyboardDisplayMode.ONE_HANDED_LEFT -> "◧"
                    KeyboardDisplayMode.ONE_HANDED_RIGHT -> "◨"
                    KeyboardDisplayMode.FLOATING -> "▣"
                    KeyboardDisplayMode.SPLIT -> "⫼"
                }
                else -> item.glyph
            }
            val tv = TextView(context).apply {
                text = displayText
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                setTextColor(if (active) Color.parseColor("#0A0C12") else currentTheme.keyTextArgb)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(8).toFloat()
                    setColor(if (active) currentTheme.accentArgb else Color.TRANSPARENT)
                }
                layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                contentDescription = item.label
                setOnClickListener { onToolbarAction?.invoke(item) }
            }
            toolbarRow.addView(tv)
        }
    }

    private fun rebuildSuggestions() {
        suggestionRow.removeAllViews()
        if (isPrivateMode) {
            val badge = TextView(context).apply {
                text = "🔒 Private Mode · Learning & logging disabled"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setTextColor(Color.parseColor("#FFB300"))
                setPadding(dp(8), dp(2), dp(8), dp(2))
            }
            suggestionRow.addView(badge)
            return
        }

        if (currentSuggestions.isEmpty()) {
            val hint = TextView(context).apply {
                text = "MATHRA · ${currentProfile.label} · ${currentLanguage.displayLabel}"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextColor(withAlpha(currentTheme.keyTextArgb, 130))
                setPadding(dp(6), dp(2), dp(6), dp(2))
            }
            suggestionRow.addView(hint)
            return
        }

        currentSuggestions.forEach { item ->
            val chip = TextView(context).apply {
                text = if (item.isShortcut) "⚡ ${item.text}" else item.text
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = if (item.isPrimary) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(
                    when {
                        item.isPrimary -> Color.parseColor("#0A0C12")
                        item.isAutoCorrect -> currentTheme.accentArgb
                        else -> currentTheme.keyTextArgb
                    },
                )
                setPadding(dp(12), dp(4), dp(12), dp(4))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(12).toFloat()
                    setColor(
                        if (item.isPrimary) currentTheme.accentArgb
                        else withAlpha(currentTheme.keyFillArgb, 220),
                    )
                }
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = dp(6)
                }
                setOnClickListener { onSuggestionClicked?.invoke(item) }
            }
            suggestionRow.addView(chip)
        }
    }

    private fun rebuildEmojiPanel() {
        emojiCatRow.removeAllViews()
        val backBtn = TextView(context).apply {
            text = "ABC"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(currentTheme.accentArgb)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { setPanelMode(ImePanelMode.KEYBOARD) }
        }
        emojiCatRow.addView(backBtn)

        EmojiCategory.entries.forEach { cat ->
            val active = cat == selectedEmojiCategory
            val btn = TextView(context).apply {
                text = cat.iconLabel
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(0, dp(34), 1f)
                background = GradientDrawable().apply {
                    cornerRadius = dp(8).toFloat()
                    setColor(if (active) withAlpha(currentTheme.accentArgb, 90) else Color.TRANSPARENT)
                }
                contentDescription = cat.title
                setOnClickListener {
                    selectedEmojiCategory = cat
                    rebuildEmojiPanel()
                }
            }
            emojiCatRow.addView(btn)
        }

        val bsBtn = TextView(context).apply {
            text = "⌫"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            setTextColor(currentTheme.keyTextArgb)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener {
                onKeyAction?.invoke(KeyAction.Backspace, KeySpec("emoji_bs", "⌫", action = KeyAction.Backspace))
            }
        }
        emojiCatRow.addView(bsBtn)

        emojiGrid.removeAllViews()
        val emojis = EmojiCatalog.emojisFor(selectedEmojiCategory, currentUx.recentEmojis)
        emojis.forEach { emoji ->
            val tv = TextView(context).apply {
                text = emoji
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                gravity = Gravity.CENTER
                setPadding(dp(2), dp(8), dp(2), dp(8))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                setOnClickListener { onEmojiClicked?.invoke(emoji) }
            }
            emojiGrid.addView(tv)
        }
    }

    private fun rebuildClipboardPanel() {
        clipboardHeader.removeAllViews()
        val title = TextView(context).apply {
            text = if (isPrivateMode) "Clipboard (Locked in Private Mode)" else "Clipboard · Local Only"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(currentTheme.keyTextArgb)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }
        val clearBtn = TextView(context).apply {
            text = "Clear"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(Color.parseColor("#FF5C5C"))
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { onClipboardClearUnpinned?.invoke() }
        }
        val backBtn = TextView(context).apply {
            text = "ABC"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(currentTheme.accentArgb)
            setPadding(dp(10), dp(6), dp(6), dp(6))
            setOnClickListener { setPanelMode(ImePanelMode.KEYBOARD) }
        }
        clipboardHeader.addView(title)
        clipboardHeader.addView(clearBtn)
        clipboardHeader.addView(backBtn)

        clipboardList.removeAllViews()
        if (currentClipboard.isEmpty()) {
            val empty = TextView(context).apply {
                text = "Copied safe text appears here. Passwords & card numbers are skipped automatically."
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(withAlpha(currentTheme.keyTextArgb, 150))
                setPadding(dp(12), dp(24), dp(12), dp(24))
                gravity = Gravity.CENTER
            }
            clipboardList.addView(empty)
            return
        }

        currentClipboard.forEach { entry ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(8), dp(6), dp(8))
                background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(currentTheme.keyFillArgb)
                }
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
            }
            val textTv = TextView(context).apply {
                text = entry.text
                maxLines = 2
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(currentTheme.keyTextArgb)
                layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { onClipboardPaste?.invoke(entry) }
            }
            val pinBtn = TextView(context).apply {
                text = if (entry.pinned) "📌" else "📍"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setPadding(dp(8), dp(4), dp(8), dp(4))
                setOnClickListener { onClipboardTogglePin?.invoke(entry) }
            }
            val delBtn = TextView(context).apply {
                text = "✕"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(Color.parseColor("#FF5C5C"))
                setPadding(dp(8), dp(4), dp(8), dp(4))
                setOnClickListener { onClipboardDelete?.invoke(entry) }
            }
            row.addView(textTv)
            row.addView(pinBtn)
            row.addView(delBtn)
            clipboardList.addView(row)
        }
    }

    private fun dp(value: Int): Int = (value * density).toInt()

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
}
