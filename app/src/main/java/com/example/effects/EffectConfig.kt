package com.example.effects

import com.example.keyboard.SinhalaInputMode

data class EffectEngineConfig(
    val enabledEffects: Set<LiveEffectType> = setOf(
        LiveEffectType.RGB_RAINBOW_FLOW,
        LiveEffectType.WATER_RIPPLE,
        LiveEffectType.NEON_GLOW,
    ),
    val primaryEffect: LiveEffectType = LiveEffectType.RGB_RAINBOW_FLOW,
    val speed: Float = 0.55f,
    val brightness: Float = 0.85f,
    val intensity: Float = 0.78f,
    val primaryColorArgb: Int = 0xFF00E5FF.toInt(),
    val secondaryColorArgb: Int = 0xFFFF2E97.toInt(),
    val applyScope: ApplyScope = ApplyScope.FULL_KEYBOARD,
    val perKeyEffects: Map<String, LiveEffectType> = emptyMap(),
    val favoriteEffectIds: Set<String> = setOf(
        LiveEffectType.RGB_RAINBOW_FLOW.id,
        LiveEffectType.AURORA_FLOW.id,
        LiveEffectType.LIGHTNING_TOUCH.id,
    ),
    val batteryMode: BatteryMode = BatteryMode.BATTERY_FIRST,
    val hapticFeedback: Boolean = true,
    val sinhalaInputMode: SinhalaInputMode = SinhalaInputMode.PHONETIC_SINGLISH,
) {
    fun hasAnyContinuousEffect(): Boolean {
        if (enabledEffects.isEmpty()) return false
        return if (applyScope == ApplyScope.FULL_KEYBOARD) {
            enabledEffects.any { it.isContinuous }
        } else {
            primaryEffect.isContinuous || perKeyEffects.values.any { it.isContinuous }
        }
    }

    fun isEffectActive(effect: LiveEffectType): Boolean = effect in enabledEffects

    fun resolvedEffectForKey(keyId: String): LiveEffectType? {
        if (applyScope == ApplyScope.INDIVIDUAL_KEYS) {
            return perKeyEffects[keyId]
        }
        return if (enabledEffects.contains(primaryEffect)) primaryEffect else enabledEffects.firstOrNull()
    }
}
