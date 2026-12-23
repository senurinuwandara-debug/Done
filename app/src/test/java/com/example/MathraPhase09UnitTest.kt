package com.example

import com.example.effects.BatteryMode
import com.example.effects.BatteryOptimizer
import com.example.effects.DevicePerformanceState
import com.example.effects.EffectEngineConfig
import com.example.effects.EffectResourcePool
import com.example.effects.LiveEffectType
import com.example.keyboard.KeyboardLanguage
import com.example.keyboard.KeyboardLayoutMode
import com.example.keyboard.KeyboardLayouts
import com.example.keyboard.SinhalaInputMode
import com.example.keyboard.SinhalaTransliterator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathraPhase09UnitTest {

    @Test
    fun all15LiveEffectsExistWithUniqueIds() {
        val effects = LiveEffectType.entries
        assertEquals(15, effects.size)
        val ids = effects.map { it.id }.toSet()
        assertEquals(15, ids.size)
    }

    @Test
    fun batteryOptimizerPausesWhenKeyboardHidden() {
        val budget = BatteryOptimizer.computeBudget(
            mode = BatteryMode.PERFORMANCE,
            device = DevicePerformanceState(
                batteryLevel = 100,
                isCharging = true,
                isKeyboardVisible = false,
            ),
        )
        assertEquals(0, budget.targetFps)
        assertEquals(0, budget.maxParticles)
        assertFalse(budget.allowContinuousAnimation)
        assertEquals("PAUSED", budget.tierLabel)
    }

    @Test
    fun batteryOptimizerThrottlesInPowerSaveAndLowBattery() {
        val powerSaveBudget = BatteryOptimizer.computeBudget(
            mode = BatteryMode.PERFORMANCE,
            device = DevicePerformanceState(
                batteryLevel = 80,
                isPowerSaveMode = true,
                isKeyboardVisible = true,
            ),
        )
        assertFalse(powerSaveBudget.allowContinuousAnimation)
        assertTrue(powerSaveBudget.targetFps <= 20)
        assertTrue(powerSaveBudget.maxParticles <= 10)

        val criticalBatteryBudget = BatteryOptimizer.computeBudget(
            mode = BatteryMode.BALANCED,
            device = DevicePerformanceState(
                batteryLevel = 12,
                isCharging = false,
                isKeyboardVisible = true,
            ),
        )
        assertEquals("ULTRA", criticalBatteryBudget.tierLabel)
        assertFalse(criticalBatteryBudget.allowContinuousAnimation)
    }

    @Test
    fun batteryOptimizerScalesParticlesOnLowRamDevice() {
        val normalBudget = BatteryOptimizer.computeBudget(
            mode = BatteryMode.BATTERY_FIRST,
            device = DevicePerformanceState(batteryLevel = 90, isLowRamDevice = false),
        )
        val lowRamBudget = BatteryOptimizer.computeBudget(
            mode = BatteryMode.BATTERY_FIRST,
            device = DevicePerformanceState(batteryLevel = 90, isLowRamDevice = true),
        )
        assertTrue(lowRamBudget.maxParticles < normalBudget.maxParticles)
        assertTrue(lowRamBudget.targetFps <= normalBudget.targetFps)
        assertFalse(lowRamBudget.allowGlowHalos)
    }

    @Test
    fun sinhalaPhoneticTransliterationWorksOffline() {
        assertEquals("අම්මා", SinhalaTransliterator.transliterate("ammaa"))
        assertEquals("ලංකා", SinhalaTransliterator.transliterate("langkaa"))
        assertEquals("අයුබොවන්", SinhalaTransliterator.transliterate("ayubowan"))
        assertEquals("සිංහල", SinhalaTransliterator.transliterate("singhala"))
    }

    @Test
    fun englishAndSinhalaLayoutsHaveDistinctKeys() {
        val enRows = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.ENGLISH,
            sinhalaInputMode = SinhalaInputMode.PHONETIC_SINGLISH,
            layoutMode = KeyboardLayoutMode.LETTERS,
            isShifted = false,
        )
        val siRows = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.SINHALA,
            sinhalaInputMode = SinhalaInputMode.UNICODE_DIRECT,
            layoutMode = KeyboardLayoutMode.LETTERS,
            isShifted = false,
        )
        val symRows = KeyboardLayouts.buildRows(
            language = KeyboardLanguage.ENGLISH,
            sinhalaInputMode = SinhalaInputMode.PHONETIC_SINGLISH,
            layoutMode = KeyboardLayoutMode.SYMBOLS,
            isShifted = false,
        )
        assertEquals(4, enRows.size)
        assertEquals(4, siRows.size)
        assertEquals(4, symRows.size)
        val enIds = enRows.flatMap { it.keys }.map { it.id }
        assertEquals(enIds.size, enIds.toSet().size)
    }

    @Test
    fun resourcePoolRespectsCapsAndClearsCleanly() {
        val pool = EffectResourcePool(maxParticlesCapacity = 32)
        pool.spawnBurst(
            cx = 100f,
            cy = 100f,
            count = 50,
            kind = EffectResourcePool.KIND_SPARK,
            colorA = 0xFF00E5FF.toInt(),
            colorB = 0xFFFF2E97.toInt(),
            maxParticlesAllowed = 10,
        )
        pool.step(0.016f, 400f, 300f)
        assertTrue(pool.activeParticleCount <= 10)
        assertTrue(pool.hasActiveTransients())
        pool.clearAll()
        assertFalse(pool.hasActiveTransients())
    }

    @Test
    fun configDetectsContinuousVsReactiveOnly() {
        val reactiveOnly = EffectEngineConfig(
            enabledEffects = setOf(LiveEffectType.WATER_RIPPLE, LiveEffectType.NEON_GLOW),
            primaryEffect = LiveEffectType.WATER_RIPPLE,
        )
        assertFalse(reactiveOnly.hasAnyContinuousEffect())

        val continuous = EffectEngineConfig(
            enabledEffects = setOf(LiveEffectType.AURORA_FLOW),
            primaryEffect = LiveEffectType.AURORA_FLOW,
        )
        assertTrue(continuous.hasAnyContinuousEffect())
    }
}
