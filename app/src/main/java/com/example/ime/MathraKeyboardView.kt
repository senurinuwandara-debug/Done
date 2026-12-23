package com.example.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import com.example.data.KeyboardUxSettings
import com.example.effects.BatteryOptimizer
import com.example.effects.DevicePerformanceState
import com.example.effects.EffectBudget
import com.example.effects.EffectEngineConfig
import com.example.effects.MathraEffectsRenderer
import com.example.keyboard.KeyAction
import com.example.keyboard.KeyRow
import com.example.keyboard.KeySpec
import com.example.keyboard.KeyboardDisplayMode
import com.example.keyboard.KeyboardInputProfile
import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.KeyboardLayoutMode
import com.example.keyboard.KeyboardLayouts
import com.example.keyboard.SinhalaInputMode
import com.example.theme.MathraThemeConfig
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Upgraded native Android keyboard View shared by MathraInputMethodService and Preview Studio.
 * Supports:
 *  - Independent Theme Engine (background, shapes, fonts, colors, 3D bevel depth)
 *  - All 15 Live Effects (battery-first, zero typing latency)
 *  - Number row, Numeric/Phone/Email/URL/Password layouts
 *  - Adjustable height scale & key size scale
 *  - One-handed left/right, Floating, and Split keyboard modes
 *  - Long-press alternate character popup with slide-to-select
 *  - Spacebar swipe cursor left/right
 *  - Backspace hold-to-repeat
 */
class MathraKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onKeyAction: ((KeyAction, KeySpec) -> Unit)? = null
    var onKeyTappedForOverride: ((KeySpec) -> Unit)? = null
    var paintKeysOnTap: Boolean = false

    private val renderer = MathraEffectsRenderer()
    private var keyBounds: List<MathraEffectsRenderer.KeyBounds> = emptyList()
    private var currentRows: List<KeyRow> = emptyList()

    private val pressedPointerToKey = HashMap<Int, KeySpec>(4)
    private val pressedKeyIds = HashSet<String>(4)

    var language: KeyboardLanguage = KeyboardLanguage.ENGLISH
        set(value) {
            if (field != value) {
                field = value
                rebuildLayout()
            }
        }

    var sinhalaInputMode: SinhalaInputMode = SinhalaInputMode.PHONETIC_SINGLISH
        set(value) {
            if (field != value) {
                field = value
                rebuildLayout()
            }
        }

    var layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.LETTERS
        set(value) {
            if (field != value) {
                field = value
                rebuildLayout()
            }
        }

    var inputProfile: KeyboardInputProfile = KeyboardInputProfile.STANDARD
        set(value) {
            if (field != value) {
                field = value
                rebuildLayout()
            }
        }

    var enterLabel: String = "↵"
        set(value) {
            if (field != value) {
                field = value
                rebuildLayout()
            }
        }

    var isShifted: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                rebuildLayout()
            }
        }

    private var config: EffectEngineConfig = EffectEngineConfig()
    private var themeConfig: MathraThemeConfig = MathraThemeConfig.OBSIDIAN_CYBER
    private var uxSettings: KeyboardUxSettings = KeyboardUxSettings()
    private var deviceState: DevicePerformanceState = BatteryOptimizer.readDeviceState(context, isKeyboardVisible = true)
    private var budget: EffectBudget = BatteryOptimizer.computeBudget(config.batteryMode, deviceState)

    private var isPaused: Boolean = false
    private var frameScheduled: Boolean = false
    private var lastFrameTimeMs: Long = 0L

    // Long-press popup state
    private var popupKey: MathraEffectsRenderer.KeyBounds? = null
    private var popupSelectedIndex: Int = 0
    private val popupRect = RectF()
    private var longPressTarget: MathraEffectsRenderer.KeyBounds? = null
    private var longPressPointerId: Int = -1

    // Backspace hold-to-repeat state
    private var backspaceRepeating = false
    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!backspaceRepeating) return
            val bs = KeySpec("key_backspace", "⌫", action = KeyAction.Backspace, isSpecial = true)
            onKeyAction?.invoke(KeyAction.Backspace, bs)
            postDelayed(this, 65L)
        }
    }

    // Spacebar cursor drag state
    private var spacePointerId: Int = -1
    private var spaceDragStartX: Float = 0f
    private var spaceDragConsumed: Boolean = false

    private val longPressRunnable = Runnable {
        val target = longPressTarget ?: return@Runnable
        if (target.spec.alternates.isNotEmpty() && !paintKeysOnTap) {
            popupKey = target
            popupSelectedIndex = 0
            invalidate()
        }
    }

    private val density = resources.displayMetrics.density
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = themeConfig.keyTextArgb
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
    }
    private val specialLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = themeConfig.keyTextArgb
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF8C9BB8.toInt()
        textAlign = Paint.Align.RIGHT
        isSubpixelText = true
    }
    private val spaceLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = themeConfig.keyTextArgb
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
    }
    private val popupBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val popupHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val popupBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    private val frameRunnable = object : Runnable {
        override fun run() {
            frameScheduled = false
            if (isPaused || !isAttachedToWindow || windowVisibility != VISIBLE) {
                return
            }
            val now = SystemClock.uptimeMillis()
            val dt = if (lastFrameTimeMs == 0L) 0.016f else (now - lastFrameTimeMs) / 1000f
            lastFrameTimeMs = now

            renderer.step(dt, width.toFloat(), height.toFloat(), config, budget)
            invalidate()

            if (renderer.hasActiveWork(config, budget)) {
                scheduleNextFrame()
            }
        }
    }

    init {
        isClickable = true
        isFocusable = false
        contentDescription = context.getString(com.example.R.string.cd_preview_keyboard)
        applyThemeTypography()
        rebuildLayout()
    }

    fun applyEngineConfig(newConfig: EffectEngineConfig, newDeviceState: DevicePerformanceState? = null) {
        config = newConfig
        if (newDeviceState != null) {
            deviceState = newDeviceState
        }
        sinhalaInputMode = newConfig.sinhalaInputMode
        budget = BatteryOptimizer.computeBudget(config.batteryMode, deviceState)
        invalidate()
        ensureAnimatingIfNeeded()
    }

    fun applyThemeAndUx(theme: MathraThemeConfig, ux: KeyboardUxSettings) {
        val layoutChanged = ux.showNumberRow != uxSettings.showNumberRow ||
            ux.displayMode != uxSettings.displayMode ||
            abs(ux.heightScale - uxSettings.heightScale) > 0.01f
        themeConfig = theme
        uxSettings = ux
        applyThemeTypography()
        if (layoutChanged) {
            requestLayout()
            rebuildLayout()
        } else {
            invalidate()
        }
    }

    fun updateDeviceState(newState: DevicePerformanceState) {
        deviceState = newState
        budget = BatteryOptimizer.computeBudget(config.batteryMode, deviceState)
        if (!newState.isKeyboardVisible) {
            pauseEffects()
        } else {
            ensureAnimatingIfNeeded()
        }
        invalidate()
    }

    fun pauseEffects() {
        isPaused = true
        frameScheduled = false
        removeCallbacks(frameRunnable)
        removeCallbacks(longPressRunnable)
        stopBackspaceRepeat()
        popupKey = null
        lastFrameTimeMs = 0L
        renderer.resetTransients()
        pressedPointerToKey.clear()
        pressedKeyIds.clear()
    }

    fun resumeEffects() {
        isPaused = false
        deviceState = BatteryOptimizer.readDeviceState(context, isKeyboardVisible = true)
        budget = BatteryOptimizer.computeBudget(config.batteryMode, deviceState)
        lastFrameTimeMs = SystemClock.uptimeMillis()
        ensureAnimatingIfNeeded()
        invalidate()
    }

    fun currentBudget(): EffectBudget = budget

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val defaultWidth = resources.displayMetrics.widthPixels
        val w = resolveSize(defaultWidth, widthMeasureSpec)
        val baseHeightDp = if (uxSettings.showNumberRow && layoutMode == KeyboardLayoutMode.LETTERS) 268f else 228f
        val scaledHeight = (baseHeightDp * uxSettings.heightScale * density).toInt()
            .coerceIn((180f * density).toInt(), (360f * density).toInt())
        val h = resolveSize(scaledHeight, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        computeKeyBounds(w.toFloat(), h.toFloat())
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isPaused = false
        deviceState = BatteryOptimizer.readDeviceState(context, isKeyboardVisible = windowVisibility == VISIBLE)
        budget = BatteryOptimizer.computeBudget(config.batteryMode, deviceState)
        ensureAnimatingIfNeeded()
    }

    override fun onDetachedFromWindow() {
        pauseEffects()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) {
            resumeEffects()
        } else {
            pauseEffects()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val actionIndex = event.actionIndex
        val pointerId = event.getPointerId(actionIndex)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val x = event.getX(actionIndex)
                val y = event.getY(actionIndex)
                val hit = findKeyAt(x, y) ?: return true
                pressedPointerToKey[pointerId] = hit.spec
                pressedKeyIds.add(hit.spec.id)

                if (paintKeysOnTap) {
                    onKeyTappedForOverride?.invoke(hit.spec)
                } else {
                    when (hit.spec.action) {
                        KeyAction.Space -> {
                            spacePointerId = pointerId
                            spaceDragStartX = x
                            spaceDragConsumed = false
                        }
                        KeyAction.Backspace -> {
                            // Fire immediate delete + arm hold-to-repeat
                            onKeyAction?.invoke(hit.spec.action, hit.spec)
                            startBackspaceRepeat()
                        }
                        else -> {
                            if (hit.spec.alternates.isNotEmpty()) {
                                longPressTarget = hit
                                longPressPointerId = pointerId
                                postDelayed(longPressRunnable, 310L)
                            } else {
                                onKeyAction?.invoke(hit.spec.action, hit.spec)
                            }
                        }
                    }
                }

                if (config.hapticFeedback) {
                    performHapticFeedback(
                        HapticFeedbackConstants.KEYBOARD_TAP,
                        HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
                    )
                }

                if (!isPaused && budget.targetFps > 0) {
                    renderer.onKeyPressed(hit, keyBounds, width.toFloat(), height.toFloat(), config, budget)
                    if (lastFrameTimeMs == 0L) lastFrameTimeMs = SystemClock.uptimeMillis()
                    ensureAnimatingIfNeeded()
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                // Handle slide-to-select inside long-press alternate popup
                val popup = popupKey
                if (popup != null && longPressPointerId != -1) {
                    val idx = event.findPointerIndex(longPressPointerId)
                    if (idx >= 0) {
                        val px = event.getX(idx)
                        val count = popup.spec.alternates.size
                        val cellW = popupRect.width() / count.coerceAtLeast(1)
                        popupSelectedIndex = (((px - popupRect.left) / cellW).toInt()).coerceIn(0, count - 1)
                        invalidate()
                        return true
                    }
                }
                // Handle spacebar horizontal swipe cursor movement
                if (spacePointerId != -1) {
                    val idx = event.findPointerIndex(spacePointerId)
                    if (idx >= 0) {
                        val curX = event.getX(idx)
                        val delta = curX - spaceDragStartX
                        val threshold = 22f * density
                        if (abs(delta) >= threshold) {
                            spaceDragConsumed = true
                            spaceDragStartX = curX
                            val action = if (delta > 0f) KeyAction.CursorRight else KeyAction.CursorLeft
                            onKeyAction?.invoke(action, KeySpec("cursor_swipe", "", action = action))
                            return true
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val removed = pressedPointerToKey.remove(pointerId)
                if (removed != null && pressedPointerToKey.values.none { it.id == removed.id }) {
                    pressedKeyIds.remove(removed.id)
                }
                if (removed?.action == KeyAction.Backspace) {
                    stopBackspaceRepeat()
                }

                if (pointerId == longPressPointerId) {
                    removeCallbacks(longPressRunnable)
                    val activePopup = popupKey
                    if (activePopup != null) {
                        val chosen = activePopup.spec.alternates.getOrNull(popupSelectedIndex)
                        if (chosen != null) {
                            onKeyAction?.invoke(KeyAction.Text(chosen), activePopup.spec)
                        }
                        popupKey = null
                    } else if (removed != null && !paintKeysOnTap && removed.alternates.isNotEmpty()) {
                        onKeyAction?.invoke(removed.action, removed)
                    }
                    longPressTarget = null
                    longPressPointerId = -1
                }

                if (pointerId == spacePointerId) {
                    if (!spaceDragConsumed && !paintKeysOnTap && removed != null) {
                        onKeyAction?.invoke(KeyAction.Space, removed)
                    }
                    spacePointerId = -1
                    spaceDragConsumed = false
                }

                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                stopBackspaceRepeat()
                popupKey = null
                longPressTarget = null
                longPressPointerId = -1
                spacePointerId = -1
                pressedPointerToKey.clear()
                pressedKeyIds.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        renderer.drawBackground(canvas, w, h, config, budget, themeConfig)

        val cornerRadius = themeConfig.cornerRadiusDp * density
        val keyCount = keyBounds.size
        val fontScale = uxSettings.keySizeScale
        labelPaint.textSize = 17.5f * density * fontScale
        specialLabelPaint.textSize = 12f * density * fontScale
        spaceLabelPaint.textSize = 11f * density * fontScale
        hintPaint.textSize = 8.5f * density

        val mainFM = labelPaint.fontMetrics
        val specialFM = specialLabelPaint.fontMetrics
        val spaceFM = spaceLabelPaint.fontMetrics
        val use3D = uxSettings.enable3DKeyPress

        for (i in 0 until keyCount) {
            val kb = keyBounds[i]
            val isPressed = kb.spec.id in pressedKeyIds
            renderer.drawKeyBackground(
                canvas = canvas,
                key = kb,
                cornerRadius = cornerRadius,
                isPressed = isPressed,
                width = w,
                height = h,
                config = config,
                budget = budget,
                theme = themeConfig,
                enable3DKeyPress = use3D,
                density = density,
            )

            val r = kb.rect
            val pressOffset = if (use3D && isPressed) themeConfig.elevation3DDp * density * 0.5f else 0f
            val cx = r.centerX()
            val cy = r.centerY() + pressOffset

            when {
                kb.spec.action is KeyAction.Space -> {
                    val baseline = cy - (spaceFM.ascent + spaceFM.descent) / 2f
                    canvas.drawText(kb.spec.label, cx, baseline, spaceLabelPaint)
                }
                kb.spec.isSpecial -> {
                    val baseline = cy - (specialFM.ascent + specialFM.descent) / 2f
                    canvas.drawText(kb.spec.label, cx, baseline, specialLabelPaint)
                }
                else -> {
                    val baseline = cy - (mainFM.ascent + mainFM.descent) / 2f
                    canvas.drawText(kb.spec.label, cx, baseline, labelPaint)
                }
            }

            kb.spec.secondaryLabel?.let { hint ->
                if (r.width() >= 26f * density) {
                    canvas.drawText(hint, r.right - 4.5f * density, r.top + 10.5f * density + pressOffset, hintPaint)
                }
            }
        }

        renderer.drawForegroundEffects(canvas, config, budget)

        // Draw long-press alternate character popup on top
        popupKey?.let { drawAlternatePopup(canvas, it, w) }
    }

    private fun drawAlternatePopup(canvas: Canvas, kb: MathraEffectsRenderer.KeyBounds, boardW: Float) {
        val alts = kb.spec.alternates
        if (alts.isEmpty()) return
        val cellW = (34f * density).coerceAtLeast(kb.rect.width() * 0.9f)
        val popW = cellW * alts.size
        val popH = 42f * density
        val left = (kb.centerX - popW / 2f).coerceIn(6f * density, (boardW - popW - 6f * density).coerceAtLeast(6f * density))
        val top = (kb.rect.top - popH - 6f * density).coerceAtLeast(2f * density)
        popupRect.set(left, top, left + popW, top + popH)

        popupBgPaint.color = themeConfig.specialKeyFillArgb
        popupHighlightPaint.color = themeConfig.accentArgb
        popupBorderPaint.color = themeConfig.accentArgb
        popupBorderPaint.strokeWidth = 2f

        val cr = 10f * density
        canvas.drawRoundRect(popupRect, cr, cr, popupBgPaint)
        canvas.drawRoundRect(popupRect, cr, cr, popupBorderPaint)

        val selLeft = left + popupSelectedIndex * cellW + 3f * density
        val selRect = RectF(selLeft, top + 3f * density, selLeft + cellW - 6f * density, top + popH - 3f * density)
        canvas.drawRoundRect(selRect, cr * 0.7f, cr * 0.7f, popupHighlightPaint)

        val fm = labelPaint.fontMetrics
        val baseline = popupRect.centerY() - (fm.ascent + fm.descent) / 2f
        val origColor = labelPaint.color
        alts.forEachIndexed { idx, ch ->
            labelPaint.color = if (idx == popupSelectedIndex) 0xFF0A0C12.toInt() else themeConfig.keyTextArgb
            canvas.drawText(ch, left + idx * cellW + cellW / 2f, baseline, labelPaint)
        }
        labelPaint.color = origColor
    }

    private fun applyThemeTypography() {
        val tf = themeConfig.keyFont.toTypeface()
        labelPaint.typeface = tf
        labelPaint.color = themeConfig.keyTextArgb
        specialLabelPaint.typeface = tf
        specialLabelPaint.color = blendTextAlpha(themeConfig.keyTextArgb, 220)
        spaceLabelPaint.typeface = tf
        spaceLabelPaint.color = blendTextAlpha(themeConfig.keyTextArgb, 185)
    }

    private fun blendTextAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    private fun rebuildLayout() {
        currentRows = KeyboardLayouts.buildRows(
            language = language,
            sinhalaInputMode = sinhalaInputMode,
            layoutMode = layoutMode,
            isShifted = isShifted,
            showNumberRow = uxSettings.showNumberRow,
            profile = inputProfile,
            enterLabel = enterLabel,
        )
        if (width > 0 && height > 0) {
            computeKeyBounds(width.toFloat(), height.toFloat())
        }
        invalidate()
    }

    private fun computeKeyBounds(w: Float, h: Float) {
        if (currentRows.isEmpty() || w <= 0f || h <= 0f) {
            keyBounds = emptyList()
            return
        }
        val mode = uxSettings.displayMode
        val sideMarginLeft = when (mode) {
            KeyboardDisplayMode.ONE_HANDED_RIGHT -> w * 0.22f
            KeyboardDisplayMode.FLOATING -> w * 0.06f
            else -> 0f
        }
        val sideMarginRight = when (mode) {
            KeyboardDisplayMode.ONE_HANDED_LEFT -> w * 0.22f
            KeyboardDisplayMode.FLOATING -> w * 0.06f
            else -> 0f
        }
        val splitGap = if (mode == KeyboardDisplayMode.SPLIT) 32f * density else 0f

        val boardLeft = sideMarginLeft
        val boardW = (w - sideMarginLeft - sideMarginRight).coerceAtLeast(180f)

        val padH = 5f * density
        val padV = 6f * density
        val gapH = 4.2f * density
        val gapV = 6f * density

        val rowCount = currentRows.size
        val usableH = h - padV * 2f - gapV * (rowCount - 1)
        val rowH = (usableH / rowCount).coerceAtLeast(28f * density)

        val result = ArrayList<MathraEffectsRenderer.KeyBounds>(54)
        for (rIdx in 0 until rowCount) {
            val row = currentRows[rIdx]
            val rowSidePad = padH + row.horizontalPaddingDp * density
            val hasSplit = splitGap > 0f && row.splitAfterIndex != null
            val usableW = (boardW - rowSidePad * 2f - gapH * (row.keys.size - 1) - if (hasSplit) splitGap else 0f)
                .coerceAtLeast(120f)
            val totalWeight = row.keys.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
            var x = boardLeft + rowSidePad
            val top = padV + rIdx * (rowH + gapV)
            val bottom = top + rowH
            row.keys.forEachIndexed { kIdx, spec ->
                val kw = usableW * (spec.weight / totalWeight)
                result.add(MathraEffectsRenderer.KeyBounds(spec, RectF(x, top, x + kw, bottom)))
                x += kw + gapH
                if (hasSplit && row.splitAfterIndex == kIdx) {
                    x += splitGap
                }
            }
        }
        keyBounds = result
    }

    private fun findKeyAt(x: Float, y: Float): MathraEffectsRenderer.KeyBounds? {
        for (i in keyBounds.indices) {
            if (keyBounds[i].rect.contains(x, y)) return keyBounds[i]
        }
        var best: MathraEffectsRenderer.KeyBounds? = null
        var bestDist = Float.MAX_VALUE
        val maxGap = 16f * density
        for (i in keyBounds.indices) {
            val kb = keyBounds[i]
            val d = hypot(kb.centerX - x, kb.centerY - y)
            if (d < bestDist && d < kb.rect.width() * 0.65f + maxGap) {
                bestDist = d
                best = kb
            }
        }
        return best
    }

    private fun startBackspaceRepeat() {
        stopBackspaceRepeat()
        backspaceRepeating = true
        postDelayed(backspaceRepeatRunnable, 360L)
    }

    private fun stopBackspaceRepeat() {
        backspaceRepeating = false
        removeCallbacks(backspaceRepeatRunnable)
    }

    private fun ensureAnimatingIfNeeded() {
        if (frameScheduled || isPaused || !isAttachedToWindow || windowVisibility != VISIBLE) return
        if (budget.targetFps <= 0) return
        if (renderer.hasActiveWork(config, budget)) {
            scheduleNextFrame()
        }
    }

    private fun scheduleNextFrame() {
        if (frameScheduled || isPaused) return
        frameScheduled = true
        val delay = budget.frameIntervalMs.coerceIn(16L, 80L)
        postDelayed(frameRunnable, delay)
    }

    fun getCurrentEffectConfig(): EffectEngineConfig = config
    fun getKeyCount(): Int = keyBounds.size
}
