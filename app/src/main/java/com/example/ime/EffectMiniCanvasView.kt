package com.example.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.os.SystemClock
import android.view.View
import com.example.effects.BatteryMode
import com.example.effects.BatteryOptimizer
import com.example.effects.DevicePerformanceState
import com.example.effects.EffectEngineConfig
import com.example.effects.LiveEffectType
import com.example.effects.MathraEffectsRenderer
import com.example.keyboard.KeyAction
import com.example.keyboard.KeySpec

/**
 * Compact live mini-keyboard canvas used on effect catalog cards so users preview
 * the real MathraEffectsRenderer output before enabling or applying any effect.
 */
class EffectMiniCanvasView(context: Context) : View(context) {

    private val renderer = MathraEffectsRenderer()
    private var miniKeys: List<MathraEffectsRenderer.KeyBounds> = emptyList()
    private var effect: LiveEffectType = LiveEffectType.RGB_RAINBOW_FLOW
    private var config: EffectEngineConfig = EffectEngineConfig(enabledEffects = setOf(effect), primaryEffect = effect)
    private val budget = BatteryOptimizer.computeBudget(
        mode = BatteryMode.BATTERY_FIRST,
        device = DevicePerformanceState(isKeyboardVisible = true, batteryLevel = 100),
    )

    private var frameScheduled = false
    private var lastFrameMs = 0L
    private var pulseCooldown = 0.2f
    private var pulseIdx = 0
    private val density = resources.displayMetrics.density

    private val tickRunnable = object : Runnable {
        override fun run() {
            frameScheduled = false
            if (!isAttachedToWindow || windowVisibility != VISIBLE) return
            val now = SystemClock.uptimeMillis()
            val dt = if (lastFrameMs == 0L) 0.032f else (now - lastFrameMs) / 1000f
            lastFrameMs = now

            if (!effect.isContinuous && miniKeys.isNotEmpty()) {
                pulseCooldown -= dt
                if (pulseCooldown <= 0f) {
                    pulseCooldown = 0.9f
                    val kb = miniKeys[pulseIdx % miniKeys.size]
                    pulseIdx++
                    renderer.onKeyPressed(kb, miniKeys, width.toFloat(), height.toFloat(), config, budget)
                }
            } else if (miniKeys.isNotEmpty() && (effect == LiveEffectType.LIGHTNING_TOUCH || effect == LiveEffectType.FIRE_ANIMATION)) {
                pulseCooldown -= dt
                if (pulseCooldown <= 0f) {
                    pulseCooldown = 1.15f
                    val kb = miniKeys[pulseIdx % miniKeys.size]
                    pulseIdx++
                    renderer.onKeyPressed(kb, miniKeys, width.toFloat(), height.toFloat(), config, budget)
                }
            }

            renderer.step(dt, width.toFloat(), height.toFloat(), config, budget)
            invalidate()
            scheduleNext()
        }
    }

    fun bindEffect(newEffect: LiveEffectType, primaryColor: Int = newEffect.defaultPrimaryHex, secondaryColor: Int = newEffect.defaultSecondaryHex) {
        if (effect != newEffect) {
            effect = newEffect
            renderer.resetTransients()
            pulseCooldown = 0.15f
        }
        config = EffectEngineConfig(
            enabledEffects = setOf(newEffect),
            primaryEffect = newEffect,
            primaryColorArgb = primaryColor,
            secondaryColorArgb = secondaryColor,
            speed = 0.58f,
            brightness = 0.92f,
            intensity = 0.85f,
        )
        invalidate()
        scheduleNext()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val rows = 2
        val cols = 5
        val gap = 4f * density
        val pad = 6f * density
        val kw = ((w - pad * 2f - gap * (cols - 1)) / cols).coerceAtLeast(8f)
        val kh = ((h - pad * 2f - gap * (rows - 1)) / rows).coerceAtLeast(8f)
        val list = ArrayList<MathraEffectsRenderer.KeyBounds>(rows * cols)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left = pad + c * (kw + gap)
                val top = pad + r * (kh + gap)
                list.add(
                    MathraEffectsRenderer.KeyBounds(
                        spec = KeySpec("m_${r}_$c", "", action = KeyAction.Text("a")),
                        rect = RectF(left, top, left + kw, top + kh),
                    ),
                )
            }
        }
        miniKeys = list
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastFrameMs = SystemClock.uptimeMillis()
        scheduleNext()
    }

    override fun onDetachedFromWindow() {
        frameScheduled = false
        removeCallbacks(tickRunnable)
        renderer.resetTransients()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) {
            lastFrameMs = SystemClock.uptimeMillis()
            scheduleNext()
        } else {
            frameScheduled = false
            removeCallbacks(tickRunnable)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        renderer.drawBackground(canvas, w, h, config, budget)
        val cr = 5f * density
        for (i in miniKeys.indices) {
            renderer.drawKeyBackground(canvas, miniKeys[i], cr, false, w, h, config, budget)
        }
        renderer.drawForegroundEffects(canvas, config, budget)
    }

    private fun scheduleNext() {
        if (frameScheduled || !isAttachedToWindow || windowVisibility != VISIBLE) return
        frameScheduled = true
        postDelayed(tickRunnable, 42L) // ~24 FPS eco preview cap
    }
}
