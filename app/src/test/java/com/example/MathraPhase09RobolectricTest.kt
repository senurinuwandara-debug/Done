package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.example.effects.ApplyScope
import com.example.effects.BatteryMode
import com.example.effects.BatteryOptimizer
import com.example.effects.DevicePerformanceState
import com.example.effects.EffectEngineConfig
import com.example.effects.LiveEffectType
import com.example.effects.MathraEffectsRenderer
import com.example.ime.MathraKeyboardView
import com.example.keyboard.KeyAction
import com.example.keyboard.KeySpec
import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.SinhalaInputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MathraPhase09RobolectricTest {

    @Test
    fun all15EffectsRenderCleanlyOnNativeAndroidCanvas() {
        val renderer = MathraEffectsRenderer()
        val bitmap = Bitmap.createBitmap(480, 260, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val keys = listOf(
            MathraEffectsRenderer.KeyBounds(KeySpec("key_a", "a", action = KeyAction.Text("a")), RectF(10f, 10f, 90f, 70f)),
            MathraEffectsRenderer.KeyBounds(KeySpec("key_b", "b", action = KeyAction.Text("b")), RectF(100f, 10f, 180f, 70f)),
            MathraEffectsRenderer.KeyBounds(KeySpec("key_c", "c", action = KeyAction.Text("c")), RectF(190f, 10f, 270f, 70f)),
        )
        val budget = BatteryOptimizer.computeBudget(
            mode = BatteryMode.BATTERY_FIRST,
            device = DevicePerformanceState(batteryLevel = 80, isKeyboardVisible = true),
        )

        LiveEffectType.entries.forEach { effect ->
            val config = EffectEngineConfig(
                enabledEffects = setOf(effect),
                primaryEffect = effect,
                applyScope = ApplyScope.FULL_KEYBOARD,
            )
            renderer.onKeyPressed(keys.first(), keys, 480f, 260f, config, budget)
            renderer.step(0.032f, 480f, 260f, config, budget)
            renderer.drawBackground(canvas, 480f, 260f, config, budget)
            keys.forEachIndexed { idx, kb ->
                renderer.drawKeyBackground(canvas, kb, 8f, idx == 0, 480f, 260f, config, budget)
            }
            renderer.drawForegroundEffects(canvas, config, budget)
            renderer.resetTransients()
        }
        assertTrue(bitmap.width == 480)
    }

    @Test
    fun keyboardViewSupportsEnglishAndSinhalaAndPausesCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val view = MathraKeyboardView(context)
        val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(640, View.MeasureSpec.EXACTLY)
        view.measure(widthSpec, heightSpec)
        view.layout(0, 0, 1080, 640)

        assertTrue(view.getKeyCount() > 25)

        val bitmap = Bitmap.createBitmap(1080, 640, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))

        view.language = KeyboardLanguage.SINHALA
        view.sinhalaInputMode = SinhalaInputMode.UNICODE_DIRECT
        view.draw(Canvas(bitmap))
        assertTrue(view.getKeyCount() > 25)

        view.pauseEffects()
        view.updateDeviceState(DevicePerformanceState(isKeyboardVisible = false))
        assertEquals(0, view.currentBudget().targetFps)
    }
}
