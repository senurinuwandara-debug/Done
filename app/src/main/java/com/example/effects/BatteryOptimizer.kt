package com.example.effects

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager

enum class BatteryMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
) {
    ULTRA_SAVER(
        id = "ultra_saver",
        displayName = "Ultra Saver",
        subtitle = "Zero ambient loops; crisp reactive flash only.",
    ),
    BATTERY_FIRST(
        id = "battery_first",
        displayName = "Battery First",
        subtitle = "Recommended · 30 FPS cap, smart particle scaling, auto-throttle.",
    ),
    BALANCED(
        id = "balanced",
        displayName = "Balanced",
        subtitle = "Smooth 45 FPS visuals with moderate battery protection.",
    ),
    PERFORMANCE(
        id = "performance",
        displayName = "Performance",
        subtitle = "Up to 60 FPS full particle density when battery permits.",
    );

    companion object {
        fun fromId(id: String?): BatteryMode =
            entries.firstOrNull { it.id == id } ?: BATTERY_FIRST
    }
}

data class DevicePerformanceState(
    val batteryLevel: Int = 100,
    val isCharging: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val isLowRamDevice: Boolean = false,
    val isKeyboardVisible: Boolean = true,
)

data class EffectBudget(
    val targetFps: Int,
    val frameIntervalMs: Long,
    val maxParticles: Int,
    val maxRipples: Int,
    val maxBolts: Int,
    val allowContinuousAnimation: Boolean,
    val allowGlowHalos: Boolean,
    val intensityMultiplier: Float,
    val tierLabel: String,
    val reasonSummary: String,
)

object BatteryOptimizer {

    fun computeBudget(
        mode: BatteryMode,
        device: DevicePerformanceState,
    ): EffectBudget {
        if (!device.isKeyboardVisible) {
            return EffectBudget(
                targetFps = 0,
                frameIntervalMs = Long.MAX_VALUE,
                maxParticles = 0,
                maxRipples = 0,
                maxBolts = 0,
                allowContinuousAnimation = false,
                allowGlowHalos = false,
                intensityMultiplier = 0f,
                tierLabel = "PAUSED",
                reasonSummary = "Keyboard hidden — animations suspended",
            )
        }

        val criticallyLow = !device.isCharging && device.batteryLevel in 1..15
        val moderatelyLow = !device.isCharging && device.batteryLevel in 16..30

        if (mode == BatteryMode.ULTRA_SAVER || device.isPowerSaveMode || criticallyLow) {
            val reason = when {
                device.isPowerSaveMode -> "System Power Saver active"
                criticallyLow -> "Battery ${device.batteryLevel}% — emergency throttle"
                else -> "Ultra Saver enabled"
            }
            return EffectBudget(
                targetFps = 20,
                frameIntervalMs = 50L,
                maxParticles = 10,
                maxRipples = 3,
                maxBolts = 1,
                allowContinuousAnimation = false,
                allowGlowHalos = false,
                intensityMultiplier = 0.65f,
                tierLabel = "ULTRA",
                reasonSummary = reason,
            )
        }

        val lowRamFactor = if (device.isLowRamDevice) 0.55f else 1f
        val lowBatteryFactor = if (moderatelyLow) 0.75f else 1f

        return when (mode) {
            BatteryMode.BATTERY_FIRST -> {
                val fps = if (device.isLowRamDevice || moderatelyLow) 24 else 30
                EffectBudget(
                    targetFps = fps,
                    frameIntervalMs = (1000L / fps).coerceAtLeast(32L),
                    maxParticles = (32 * lowRamFactor * lowBatteryFactor).toInt().coerceAtLeast(10),
                    maxRipples = if (device.isLowRamDevice) 4 else 6,
                    maxBolts = if (device.isLowRamDevice) 2 else 3,
                    allowContinuousAnimation = true,
                    allowGlowHalos = !device.isLowRamDevice && !moderatelyLow,
                    intensityMultiplier = if (moderatelyLow) 0.8f else 0.95f,
                    tierLabel = "ECO ${fps}FPS",
                    reasonSummary = when {
                        device.isLowRamDevice -> "Low-memory scaling active"
                        moderatelyLow -> "Battery ${device.batteryLevel}% — reduced load"
                        else -> "Battery-First optimization active"
                    },
                )
            }
            BatteryMode.BALANCED -> {
                val fps = if (device.isLowRamDevice || moderatelyLow) 30 else 45
                EffectBudget(
                    targetFps = fps,
                    frameIntervalMs = (1000L / fps).coerceAtLeast(22L),
                    maxParticles = (54 * lowRamFactor * lowBatteryFactor).toInt().coerceAtLeast(16),
                    maxRipples = 8,
                    maxBolts = 4,
                    allowContinuousAnimation = true,
                    allowGlowHalos = !device.isLowRamDevice,
                    intensityMultiplier = if (moderatelyLow) 0.85f else 1f,
                    tierLabel = "BAL ${fps}FPS",
                    reasonSummary = if (device.isLowRamDevice) "Low-RAM capped at ${fps} FPS" else "Balanced thermal profile",
                )
            }
            BatteryMode.PERFORMANCE -> {
                val fps = if (device.isLowRamDevice) 36 else 60
                EffectBudget(
                    targetFps = fps,
                    frameIntervalMs = (1000L / fps).coerceAtLeast(16L),
                    maxParticles = (84 * lowRamFactor).toInt().coerceAtLeast(24),
                    maxRipples = 10,
                    maxBolts = 6,
                    allowContinuousAnimation = true,
                    allowGlowHalos = true,
                    intensityMultiplier = 1.0f,
                    tierLabel = "MAX ${fps}FPS",
                    reasonSummary = if (device.isCharging) "Charging · full effect density" else "Full visual density",
                )
            }
            BatteryMode.ULTRA_SAVER -> error("Handled above")
        }
    }

    fun readDeviceState(context: Context, isKeyboardVisible: Boolean = true): DevicePerformanceState {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        return extractFromSystem(
            batteryIntent = batteryIntent,
            isPowerSaveMode = powerManager?.isPowerSaveMode ?: false,
            isLowRamDevice = activityManager?.isLowRamDevice ?: false,
            isKeyboardVisible = isKeyboardVisible,
        )
    }

    fun extractFromSystem(
        batteryIntent: Intent?,
        isPowerSaveMode: Boolean,
        isLowRamDevice: Boolean,
        isKeyboardVisible: Boolean,
    ): DevicePerformanceState {
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return DevicePerformanceState(
            batteryLevel = pct,
            isCharging = charging,
            isPowerSaveMode = isPowerSaveMode,
            isLowRamDevice = isLowRamDevice,
            isKeyboardVisible = isKeyboardVisible,
        )
    }
}
