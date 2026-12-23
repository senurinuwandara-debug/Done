package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.effects.ApplyScope
import com.example.effects.BatteryMode
import com.example.effects.EffectEngineConfig
import com.example.effects.LiveEffectType
import com.example.keyboard.SinhalaInputMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Unified local-only repository synchronizing instant SharedPreferences config
 * (for zero-latency IME startup) with Room-backed favorite combos and per-key overrides.
 * Never transmits any data externally.
 */
class MathraEffectRepository(
    context: Context,
    private val dao: MathraDao = MathraDatabase.getInstance(context).mathraDao(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _baseConfig = MutableStateFlow(readPrefsConfig())

    val presets: StateFlow<List<EffectPresetEntity>> = dao.observePresets()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val keyOverrides: StateFlow<List<KeyOverrideEntity>> = dao.observeKeyOverrides()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _configFlow = MutableStateFlow(_baseConfig.value)
    val configFlow: StateFlow<EffectEngineConfig> = _configFlow.asStateFlow()

    init {
        scope.launch {
            seedDefaultPresetsIfEmpty()
        }
        scope.launch {
            combine(_baseConfig, keyOverrides) { base, overrides ->
                val map = overrides.associate { it.keyId to LiveEffectType.fromId(it.effectId) }
                base.copy(perKeyEffects = map)
            }.collect { merged ->
                _configFlow.value = merged
            }
        }
    }

    fun getSnapshot(): EffectEngineConfig = _configFlow.value

    fun applyConfig(newConfig: EffectEngineConfig) {
        val currentMap = _configFlow.value.perKeyEffects
        val merged = newConfig.copy(perKeyEffects = newConfig.perKeyEffects.ifEmpty { currentMap })
        _baseConfig.value = merged
        _configFlow.value = merged
        writePrefsConfig(merged)
    }

    fun toggleEffectEnabled(effect: LiveEffectType) {
        val current = _configFlow.value
        val nextSet = current.enabledEffects.toMutableSet()
        if (!nextSet.add(effect)) {
            nextSet.remove(effect)
        }
        val nextPrimary = when {
            current.primaryEffect in nextSet -> current.primaryEffect
            nextSet.isNotEmpty() -> nextSet.first()
            else -> effect
        }
        applyConfig(current.copy(enabledEffects = nextSet, primaryEffect = nextPrimary))
    }

    fun setPrimaryEffect(effect: LiveEffectType) {
        val current = _configFlow.value
        val nextSet = current.enabledEffects + effect
        applyConfig(current.copy(enabledEffects = nextSet, primaryEffect = effect))
    }

    fun toggleEffectFavorite(effect: LiveEffectType) {
        val current = _configFlow.value
        val nextFavs = current.favoriteEffectIds.toMutableSet()
        if (!nextFavs.add(effect.id)) {
            nextFavs.remove(effect.id)
        }
        applyConfig(current.copy(favoriteEffectIds = nextFavs))
    }

    fun updateBatteryMode(mode: BatteryMode) {
        applyConfig(_configFlow.value.copy(batteryMode = mode))
    }

    fun updateSpeed(speed: Float) {
        applyConfig(_configFlow.value.copy(speed = speed.coerceIn(0f, 1f)))
    }

    fun updateIntensity(intensity: Float) {
        applyConfig(_configFlow.value.copy(intensity = intensity.coerceIn(0f, 1f)))
    }

    fun updateBrightness(brightness: Float) {
        applyConfig(_configFlow.value.copy(brightness = brightness.coerceIn(0.1f, 1f)))
    }

    fun updateHapticFeedback(enabled: Boolean) {
        applyConfig(_configFlow.value.copy(hapticFeedback = enabled))
    }

    fun updateSinhalaInputMode(mode: SinhalaInputMode) {
        applyConfig(_configFlow.value.copy(sinhalaInputMode = mode))
    }

    fun setKeyOverride(keyId: String, effect: LiveEffectType) {
        val updated = _configFlow.value.perKeyEffects.toMutableMap().apply { put(keyId, effect) }
        _configFlow.value = _configFlow.value.copy(perKeyEffects = updated)
        scope.launch {
            dao.upsertKeyOverride(KeyOverrideEntity(keyId = keyId, effectId = effect.id))
        }
    }

    fun clearAllKeyOverrides() {
        _configFlow.value = _configFlow.value.copy(perKeyEffects = emptyMap())
        scope.launch {
            dao.clearAllKeyOverrides()
        }
    }

    fun savePreset(name: String, config: EffectEngineConfig) {
        val safeName = name.trim().ifEmpty { config.primaryEffect.displayName }
        scope.launch {
            dao.insertPreset(
                EffectPresetEntity(
                    name = safeName,
                    effectIdsCsv = config.enabledEffects.joinToString(",") { it.id },
                    primaryEffectId = config.primaryEffect.id,
                    speed = config.speed,
                    brightness = config.brightness,
                    intensity = config.intensity,
                    primaryColorArgb = config.primaryColorArgb,
                    secondaryColorArgb = config.secondaryColorArgb,
                    applyScopeId = config.applyScope.id,
                ),
            )
        }
    }

    fun deletePreset(id: Long) {
        scope.launch { dao.deletePresetById(id) }
    }

    fun applyPreset(preset: EffectPresetEntity) {
        val ids = preset.effectIdsCsv.split(",").filter { it.isNotBlank() }
        val effects = ids.map { LiveEffectType.fromId(it) }.toSet()
        val primary = LiveEffectType.fromId(preset.primaryEffectId)
        val scope = ApplyScope.entries.firstOrNull { it.id == preset.applyScopeId } ?: ApplyScope.FULL_KEYBOARD
        applyConfig(
            _configFlow.value.copy(
                enabledEffects = if (effects.isEmpty()) setOf(primary) else effects,
                primaryEffect = primary,
                speed = preset.speed,
                brightness = preset.brightness,
                intensity = preset.intensity,
                primaryColorArgb = preset.primaryColorArgb,
                secondaryColorArgb = preset.secondaryColorArgb,
                applyScope = scope,
            ),
        )
    }

    private suspend fun seedDefaultPresetsIfEmpty() {
        if (dao.presetCount() > 0) return
        dao.insertPresets(
            listOf(
                EffectPresetEntity(
                    name = "Cyber Cyan Flow",
                    effectIdsCsv = "${LiveEffectType.RGB_RAINBOW_FLOW.id},${LiveEffectType.NEON_GLOW.id},${LiveEffectType.WATER_RIPPLE.id}",
                    primaryEffectId = LiveEffectType.RGB_RAINBOW_FLOW.id,
                    speed = 0.55f,
                    brightness = 0.88f,
                    intensity = 0.82f,
                    primaryColorArgb = 0xFF00E5FF.toInt(),
                    secondaryColorArgb = 0xFFFF2E97.toInt(),
                    applyScopeId = ApplyScope.FULL_KEYBOARD.id,
                ),
                EffectPresetEntity(
                    name = "Aurora Zen",
                    effectIdsCsv = "${LiveEffectType.AURORA_FLOW.id},${LiveEffectType.GLASS_GLOW.id},${LiveEffectType.MAGIC_SPARKLE.id}",
                    primaryEffectId = LiveEffectType.AURORA_FLOW.id,
                    speed = 0.38f,
                    brightness = 0.80f,
                    intensity = 0.72f,
                    primaryColorArgb = 0xFF26E096.toInt(),
                    secondaryColorArgb = 0xFF9D4EDD.toInt(),
                    applyScopeId = ApplyScope.FULL_KEYBOARD.id,
                ),
                EffectPresetEntity(
                    name = "Storm Strike",
                    effectIdsCsv = "${LiveEffectType.LIGHTNING_TOUCH.id},${LiveEffectType.ELECTRIC_GLOW.id},${LiveEffectType.WAVE_TYPING.id}",
                    primaryEffectId = LiveEffectType.LIGHTNING_TOUCH.id,
                    speed = 0.74f,
                    brightness = 0.94f,
                    intensity = 0.90f,
                    primaryColorArgb = 0xFF7BE8FF.toInt(),
                    secondaryColorArgb = 0xFF4C6FFF.toInt(),
                    applyScopeId = ApplyScope.FULL_KEYBOARD.id,
                ),
            ),
        )
    }

    private fun readPrefsConfig(): EffectEngineConfig {
        val default = EffectEngineConfig()
        val enabledCsv = prefs.getString(KEY_ENABLED, null)
        val enabled = if (enabledCsv == null) {
            default.enabledEffects
        } else {
            enabledCsv.split(",").filter { it.isNotBlank() }.map { LiveEffectType.fromId(it) }.toSet()
        }
        val favCsv = prefs.getString(KEY_FAVORITES, null)
        val favs = if (favCsv == null) {
            default.favoriteEffectIds
        } else {
            favCsv.split(",").filter { it.isNotBlank() }.toSet()
        }
        val primary = LiveEffectType.fromId(prefs.getString(KEY_PRIMARY, default.primaryEffect.id))
        val scope = ApplyScope.entries.firstOrNull {
            it.id == prefs.getString(KEY_SCOPE, default.applyScope.id)
        } ?: default.applyScope
        val batteryMode = BatteryMode.fromId(prefs.getString(KEY_BATTERY_MODE, default.batteryMode.id))
        val siMode = SinhalaInputMode.entries.firstOrNull {
            it.id == prefs.getString(KEY_SINHALA_MODE, default.sinhalaInputMode.id)
        } ?: default.sinhalaInputMode

        return EffectEngineConfig(
            enabledEffects = enabled,
            primaryEffect = primary,
            speed = prefs.getFloat(KEY_SPEED, default.speed),
            brightness = prefs.getFloat(KEY_BRIGHTNESS, default.brightness),
            intensity = prefs.getFloat(KEY_INTENSITY, default.intensity),
            primaryColorArgb = prefs.getInt(KEY_COLOR_PRIMARY, default.primaryColorArgb),
            secondaryColorArgb = prefs.getInt(KEY_COLOR_SECONDARY, default.secondaryColorArgb),
            applyScope = scope,
            favoriteEffectIds = favs,
            batteryMode = batteryMode,
            hapticFeedback = prefs.getBoolean(KEY_HAPTIC, default.hapticFeedback),
            sinhalaInputMode = siMode,
        )
    }

    private fun writePrefsConfig(config: EffectEngineConfig) {
        prefs.edit()
            .putString(KEY_ENABLED, config.enabledEffects.joinToString(",") { it.id })
            .putString(KEY_FAVORITES, config.favoriteEffectIds.joinToString(","))
            .putString(KEY_PRIMARY, config.primaryEffect.id)
            .putFloat(KEY_SPEED, config.speed)
            .putFloat(KEY_BRIGHTNESS, config.brightness)
            .putFloat(KEY_INTENSITY, config.intensity)
            .putInt(KEY_COLOR_PRIMARY, config.primaryColorArgb)
            .putInt(KEY_COLOR_SECONDARY, config.secondaryColorArgb)
            .putString(KEY_SCOPE, config.applyScope.id)
            .putString(KEY_BATTERY_MODE, config.batteryMode.id)
            .putBoolean(KEY_HAPTIC, config.hapticFeedback)
            .putString(KEY_SINHALA_MODE, config.sinhalaInputMode.id)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "mathra_live_effects_prefs"
        private const val KEY_ENABLED = "enabled_effects"
        private const val KEY_FAVORITES = "favorite_effects"
        private const val KEY_PRIMARY = "primary_effect"
        private const val KEY_SPEED = "effect_speed"
        private const val KEY_BRIGHTNESS = "effect_brightness"
        private const val KEY_INTENSITY = "effect_intensity"
        private const val KEY_COLOR_PRIMARY = "color_primary"
        private const val KEY_COLOR_SECONDARY = "color_secondary"
        private const val KEY_SCOPE = "apply_scope"
        private const val KEY_BATTERY_MODE = "battery_mode"
        private const val KEY_HAPTIC = "haptic_feedback"
        private const val KEY_SINHALA_MODE = "sinhala_input_mode"
    }
}
