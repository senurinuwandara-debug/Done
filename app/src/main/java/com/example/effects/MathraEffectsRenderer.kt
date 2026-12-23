package com.example.effects

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.example.keyboard.KeySpec
import com.example.theme.KeyShapeStyle
import com.example.theme.MathraThemeConfig
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Native Android Canvas Live Effects Engine supporting all 15 MATHRA Phase 09 effects
 * PLUS independent MathraThemeConfig styling and 3D keycap bevel/press animations.
 * Zero per-frame Paint/Path allocations; honors BatteryOptimizer EffectBudget strictly.
 */
class MathraEffectsRenderer(
    private val pool: EffectResourcePool = EffectResourcePool(),
) {
    data class KeyBounds(
        val spec: KeySpec,
        val rect: RectF,
    ) {
        val centerX: Float get() = rect.centerX()
        val centerY: Float get() = rect.centerY()
    }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glowStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val fxStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val sparklePath = Path()
    private val boltPath = Path()
    private val tempRect = RectF()
    private val shadowRect = RectF()
    private val hsv = FloatArray(3)
    private val rainbowPalette = IntArray(6) { idx ->
        Color.HSVToColor(floatArrayOf(idx * 60f, 0.92f, 1f))
    }

    // Cached gradients rebuilt only on resize/theme color change
    private var cachedWidth = 0f
    private var cachedHeight = 0f
    private var cachedBgStart = 0
    private var cachedBgEnd = 0
    private var baseBgGradient: LinearGradient? = null

    var animTimeSec: Float = 0f
        private set
    private var lastRainbowHue = 0f
    private var ambientSpawnAcc = 0f

    fun step(
        dtRaw: Float,
        width: Float,
        height: Float,
        config: EffectEngineConfig,
        budget: EffectBudget,
    ) {
        val dt = dtRaw.coerceIn(0.001f, 0.08f)
        val speedMult = 0.35f + config.speed * 1.95f
        if (budget.allowContinuousAnimation) {
            animTimeSec += dt * speedMult
        }

        if (budget.allowContinuousAnimation && width > 0f && height > 0f) {
            ambientSpawnAcc += dt * (4f + config.intensity * 10f) * speedMult
            while (ambientSpawnAcc >= 1f) {
                ambientSpawnAcc -= 1f
                if (config.isEffectActive(LiveEffectType.GALAXY_PARTICLES)) {
                    pool.seedAmbientParticle(
                        width, height, EffectResourcePool.KIND_STAR,
                        config.primaryColorArgb, config.secondaryColorArgb,
                        budget.maxParticles,
                    )
                }
                if (config.isEffectActive(LiveEffectType.FIRE_ANIMATION)) {
                    pool.seedAmbientParticle(
                        width, height, EffectResourcePool.KIND_EMBER,
                        0xFFFF4D2E.toInt(), 0xFFFFD84D.toInt(),
                        budget.maxParticles,
                    )
                }
                if (config.isEffectActive(LiveEffectType.MAGIC_SPARKLE)) {
                    pool.seedAmbientParticle(
                        width, height, EffectResourcePool.KIND_SPARKLE,
                        0xFFFFD84D.toInt(), config.secondaryColorArgb,
                        budget.maxParticles,
                    )
                }
            }
        }

        pool.step(dt * (0.75f + config.speed * 0.85f), width, height)
    }

    fun onKeyPressed(
        key: KeyBounds,
        allKeys: List<KeyBounds>,
        width: Float,
        height: Float,
        config: EffectEngineConfig,
        budget: EffectBudget,
    ) {
        lastRainbowHue = (lastRainbowHue + 47f) % 360f
        pool.registerKeyPress(key.spec.id, lastRainbowHue)

        val scopedEffect = if (config.applyScope == ApplyScope.INDIVIDUAL_KEYS) {
            config.perKeyEffects[key.spec.id]
        } else null

        fun active(effect: LiveEffectType): Boolean =
            if (config.applyScope == ApplyScope.INDIVIDUAL_KEYS) {
                scopedEffect == effect
            } else {
                config.isEffectActive(effect)
            }

        val cx = key.centerX
        val cy = key.centerY
        val intensity = (config.intensity * budget.intensityMultiplier).coerceIn(0.1f, 1.2f)

        if (active(LiveEffectType.WATER_RIPPLE)) {
            pool.spawnRipple(
                cx = cx,
                cy = cy,
                maxRadius = max(width, height) * (0.28f + intensity * 0.22f),
                color = config.primaryColorArgb,
                maxCount = budget.maxRipples,
            )
        }
        if (active(LiveEffectType.WAVE_TYPING)) {
            pool.spawnWave(
                originX = cx,
                originY = cy,
                maxRadius = hypot(width, height) * 0.65f,
                color = blendColor(config.primaryColorArgb, config.secondaryColorArgb, 0.35f),
            )
        }
        if (active(LiveEffectType.LIGHTNING_TOUCH) && allKeys.isNotEmpty() && budget.maxBolts > 0) {
            val boltCount = (1 + (intensity * 2f).toInt()).coerceAtMost(budget.maxBolts)
            repeat(boltCount) {
                val neighbor = allKeys[Random.nextInt(allKeys.size)]
                pool.spawnBolt(cx, cy, neighbor.centerX, neighbor.centerY, config.primaryColorArgb, budget.maxBolts)
            }
        }
        if (active(LiveEffectType.FIRE_ANIMATION)) {
            pool.spawnBurst(
                cx, cy, 4 + (intensity * 6).toInt(),
                EffectResourcePool.KIND_EMBER,
                0xFFFF4D2E.toInt(), 0xFFFFD84D.toInt(),
                budget.maxParticles,
            )
        }
        if (active(LiveEffectType.COLOR_EXPLOSION)) {
            pool.spawnBurst(
                cx, cy, 6 + (intensity * 10).toInt(),
                EffectResourcePool.KIND_SPARK,
                config.primaryColorArgb, config.secondaryColorArgb,
                budget.maxParticles,
                rainbowColors = rainbowPalette,
            )
        }
        if (active(LiveEffectType.GALAXY_PARTICLES)) {
            pool.spawnBurst(
                cx, cy, 3 + (intensity * 5).toInt(),
                EffectResourcePool.KIND_STAR,
                config.primaryColorArgb, config.secondaryColorArgb,
                budget.maxParticles,
            )
        }
        if (active(LiveEffectType.MAGIC_SPARKLE)) {
            pool.spawnBurst(
                cx, cy, 4 + (intensity * 5).toInt(),
                EffectResourcePool.KIND_SPARKLE,
                0xFFFFD84D.toInt(), config.secondaryColorArgb,
                budget.maxParticles,
            )
        }
        if (active(LiveEffectType.ELECTRIC_GLOW) && allKeys.isNotEmpty() && budget.maxBolts > 0) {
            val target = allKeys[Random.nextInt(allKeys.size)]
            pool.spawnBolt(cx, cy, target.centerX, target.centerY, 0xFF00E5FF.toInt(), 1.coerceAtLeast(budget.maxBolts / 2))
        }
    }

    fun drawBackground(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: EffectEngineConfig,
        budget: EffectBudget,
        theme: MathraThemeConfig = MathraThemeConfig.OBSIDIAN_CYBER,
    ) {
        if (width <= 0f || height <= 0f) return
        ensureBgGradient(width, height, theme.backgroundStartArgb, theme.backgroundEndArgb)
        bgPaint.shader = baseBgGradient
        bgPaint.alpha = 255
        canvas.drawRect(0f, 0f, width, height, bgPaint)
        bgPaint.shader = null

        val intensity = (config.intensity * config.brightness * budget.intensityMultiplier).coerceIn(0f, 1.2f)
        if (intensity <= 0.01f) return

        if (config.isEffectActive(LiveEffectType.AURORA_FLOW) && budget.allowContinuousAnimation) {
            drawAuroraBands(canvas, width, height, config, intensity)
        }

        if (config.isEffectActive(LiveEffectType.PLASMA_EFFECT) && budget.allowContinuousAnimation) {
            drawPlasmaField(canvas, width, height, config, intensity)
        }

        if (config.isEffectActive(LiveEffectType.RGB_RAINBOW_FLOW) && budget.allowContinuousAnimation) {
            val alpha = (24 + intensity * 38).toInt().coerceIn(0, 95)
            val cols = 8
            val stepW = width / cols
            for (i in 0 until cols) {
                val hue = ((i * 42f) + animTimeSec * 90f) % 360f
                hsv[0] = hue
                hsv[1] = 0.85f
                hsv[2] = 0.95f
                fxFillPaint.color = withAlpha(Color.HSVToColor(hsv), alpha)
                canvas.drawRect(i * stepW, 0f, (i + 1) * stepW + 1f, height, fxFillPaint)
            }
        }

        if (config.isEffectActive(LiveEffectType.FIRE_ANIMATION) && budget.allowContinuousAnimation) {
            val pulse = 0.72f + 0.28f * sin(animTimeSec * 5.2f)
            val fireCols = 10
            val cellW = width / fireCols
            for (i in 0 until fireCols) {
                val hWave = 0.35f + 0.35f * sin(animTimeSec * 4.5f + i * 1.15f)
                val barH = height * hWave * (0.45f + intensity * 0.4f) * pulse
                fxFillPaint.color = withAlpha(
                    blendColor(0xFFFF4D2E.toInt(), 0xFFFFB300.toInt(), (i % 3) * 0.35f),
                    (28 + intensity * 45).toInt().coerceIn(0, 95),
                )
                canvas.drawRect(i * cellW, height - barH, (i + 1) * cellW + 1f, height, fxFillPaint)
            }
        }

        if (config.isEffectActive(LiveEffectType.PULSE_ANIMATION) && budget.allowContinuousAnimation) {
            val breath = 0.5f + 0.5f * sin(animTimeSec * 3.1f)
            fxFillPaint.color = withAlpha(config.primaryColorArgb, (12 + breath * 48 * intensity).toInt().coerceIn(0, 88))
            canvas.drawRect(0f, 0f, width, height, fxFillPaint)
        }
    }

    fun drawKeyBackground(
        canvas: Canvas,
        key: KeyBounds,
        cornerRadius: Float,
        isPressed: Boolean,
        width: Float,
        height: Float,
        config: EffectEngineConfig,
        budget: EffectBudget,
        theme: MathraThemeConfig = MathraThemeConfig.OBSIDIAN_CYBER,
        enable3DKeyPress: Boolean = true,
        density: Float = 2.5f,
    ) {
        val rawRect = key.rect
        val heat = pool.keyHeat(key.spec.id)
        val intensity = (config.intensity * config.brightness * budget.intensityMultiplier).coerceIn(0f, 1.2f)

        val scopedEffect = if (config.applyScope == ApplyScope.INDIVIDUAL_KEYS) {
            config.perKeyEffects[key.spec.id]
        } else null

        fun active(effect: LiveEffectType): Boolean =
            if (config.applyScope == ApplyScope.INDIVIDUAL_KEYS) {
                scopedEffect == effect
            } else {
                config.isEffectActive(effect)
            }

        val effectiveRadius = when (theme.keyShape) {
            KeyShapeStyle.SHARP -> 3f * density
            KeyShapeStyle.PILL -> rawRect.height() * 0.45f
            KeyShapeStyle.ROUNDED, KeyShapeStyle.SOFT_3D, KeyShapeStyle.OUTLINE -> cornerRadius
        }

        val use3D = enable3DKeyPress && (theme.keyShape == KeyShapeStyle.SOFT_3D || theme.elevation3DDp > 0.5f)
        val depthPx = if (use3D) theme.elevation3DDp * density else 0f
        val pressShift = if (use3D && isPressed) depthPx * 0.72f else 0f

        // 3D base extrusion shadow
        if (use3D && depthPx > 0.5f) {
            shadowRect.set(rawRect.left, rawRect.top + depthPx * 0.75f, rawRect.right, rawRect.bottom)
            fxFillPaint.color = darkenColor(if (key.spec.isSpecial) theme.specialKeyFillArgb else theme.keyFillArgb, 0.52f)
            canvas.drawRoundRect(shadowRect, effectiveRadius, effectiveRadius, fxFillPaint)
        }

        // Top face rectangle shifted down on press for real tactile 3D feel
        val r = tempRect.apply {
            set(rawRect.left, rawRect.top + pressShift, rawRect.right, rawRect.bottom - if (use3D) depthPx * 0.45f - pressShift * 0.1f else 0f)
        }

        val baseFill = if (key.spec.isSpecial) theme.specialKeyFillArgb else theme.keyFillArgb
        val isGlass = active(LiveEffectType.GLASS_GLOW)
        when {
            theme.keyShape == KeyShapeStyle.OUTLINE -> {
                keyFillPaint.color = withAlpha(baseFill, if (isPressed) 200 else 80)
            }
            isGlass -> {
                keyFillPaint.color = withAlpha(baseFill, if (isPressed) 225 else 168)
            }
            isPressed -> {
                keyFillPaint.color = blendColor(baseFill, theme.accentArgb, 0.24f)
            }
            else -> {
                keyFillPaint.color = baseFill
            }
        }
        canvas.drawRoundRect(r, effectiveRadius, effectiveRadius, keyFillPaint)

        // Subtle top bevel highlight for 3D keycap realism
        if (use3D && !isPressed) {
            fxStrokePaint.strokeWidth = 1.1f * density
            fxStrokePaint.color = withAlpha(0xFFFFFFFF.toInt(), 36)
            canvas.drawLine(r.left + effectiveRadius, r.top + 1.2f, r.right - effectiveRadius, r.top + 1.2f, fxStrokePaint)
        }

        // Theme outline
        keyStrokePaint.strokeWidth = if (theme.keyShape == KeyShapeStyle.OUTLINE) 2.2f else 1.5f
        keyStrokePaint.color = if (isPressed) withAlpha(theme.accentArgb, 235) else theme.keyBorderArgb
        canvas.drawRoundRect(r, effectiveRadius, effectiveRadius, keyStrokePaint)

        // Dynamic live effect glow computations
        val nx = r.centerX() / max(1f, width)
        val ny = r.centerY() / max(1f, height)
        var accentColor = config.primaryColorArgb
        var glowStrength = 0f

        if (active(LiveEffectType.RGB_RAINBOW_FLOW)) {
            val hue = ((nx * 240f + ny * 90f) + animTimeSec * 95f) % 360f
            hsv[0] = hue
            hsv[1] = 0.88f
            hsv[2] = 1f
            accentColor = Color.HSVToColor(hsv)
            glowStrength = max(glowStrength, (if (budget.allowContinuousAnimation) 0.45f else 0.12f) + heat * 0.55f)
        }

        if (active(LiveEffectType.RAINBOW_KEY_PRESS) && (heat > 0.02f || isPressed)) {
            hsv[0] = pool.keyHueOffset(key.spec.id)
            hsv[1] = 0.95f
            hsv[2] = 1f
            accentColor = Color.HSVToColor(hsv)
            glowStrength = max(glowStrength, heat.coerceAtLeast(if (isPressed) 1f else 0f))
            fxFillPaint.color = withAlpha(accentColor, (heat * 130 * intensity).toInt().coerceIn(0, 180))
            canvas.drawRoundRect(r, effectiveRadius, effectiveRadius, fxFillPaint)
        }

        if (active(LiveEffectType.PLASMA_EFFECT) && budget.allowContinuousAnimation) {
            val v1 = sin(nx * 6.5f + animTimeSec * 1.9f)
            val v2 = sin(ny * 5.2f - animTimeSec * 1.4f)
            val v3 = sin((nx + ny) * 4.5f + animTimeSec * 2.1f)
            val norm = ((v1 + v2 + v3) / 3f) * 0.5f + 0.5f
            accentColor = blendColor(config.primaryColorArgb, config.secondaryColorArgb, norm)
            fxFillPaint.color = withAlpha(accentColor, (norm * 85 * intensity).toInt().coerceIn(0, 130))
            canvas.drawRoundRect(r, effectiveRadius, effectiveRadius, fxFillPaint)
            glowStrength = max(glowStrength, norm * 0.55f)
        }

        if (active(LiveEffectType.WAVE_TYPING) && pool.activeWaveCount > 0) {
            for (w in pool.waves) {
                if (!w.active) continue
                val d = hypot(r.centerX() - w.originX, r.centerY() - w.originY)
                val band = abs(d - w.radius)
                if (band < 75f) {
                    val f = (1f - band / 75f) * (1f - w.life / w.maxLife)
                    fxFillPaint.color = withAlpha(w.color, (f * 135 * intensity).toInt().coerceIn(0, 180))
                    canvas.drawRoundRect(r, effectiveRadius, effectiveRadius, fxFillPaint)
                    glowStrength = max(glowStrength, f * 0.85f)
                    accentColor = w.color
                }
            }
        }

        if (active(LiveEffectType.PULSE_ANIMATION) && budget.allowContinuousAnimation) {
            val breath = 0.5f + 0.5f * sin(animTimeSec * 3.1f + (nx + ny) * 0.6f)
            glowStrength = max(glowStrength, breath * 0.55f + heat * 0.5f)
        }

        if (active(LiveEffectType.NEON_GLOW)) {
            glowStrength = max(glowStrength, 0.55f + heat * 0.45f)
        }

        if (active(LiveEffectType.ELECTRIC_GLOW)) {
            val flicker = 0.55f + 0.45f * sin(animTimeSec * 16f + nx * 19f + ny * 11f)
            accentColor = blendColor(0xFF4C6FFF.toInt(), 0xFF00E5FF.toInt(), flicker)
            glowStrength = max(glowStrength, 0.4f + flicker * 0.45f + heat * 0.4f)
        }

        if (isGlass) {
            val sweep = ((animTimeSec * 0.45f) % 1.8f) - 0.4f
            val dist = abs(nx - sweep)
            val sheen = 1f - (dist / 0.28f).coerceIn(0f, 1f)
            fxFillPaint.color = withAlpha(0xFFFFFFFF.toInt(), ((20 + sheen * 48 + heat * 55) * intensity).toInt().coerceIn(0, 145))
            shadowRect.set(r.left + 2f, r.top + 2f, r.right - 2f, r.top + r.height() * 0.48f)
            canvas.drawRoundRect(shadowRect, effectiveRadius * 0.7f, effectiveRadius * 0.7f, fxFillPaint)
            keyStrokePaint.strokeWidth = 1.8f
            keyStrokePaint.color = withAlpha(0xFFB9F2FF.toInt(), (95 + sheen * 110).toInt().coerceIn(0, 225))
            canvas.drawRoundRect(r, effectiveRadius, effectiveRadius, keyStrokePaint)
        }

        if (glowStrength > 0.03f && intensity > 0.05f) {
            val clampedGlow = (glowStrength * intensity).coerceIn(0f, 1f)
            if (budget.allowGlowHalos) {
                glowStrokePaint.strokeWidth = 5.5f
                glowStrokePaint.color = withAlpha(accentColor, (clampedGlow * 68f).toInt().coerceIn(0, 120))
                canvas.drawRoundRect(r, effectiveRadius, effectiveRadius, glowStrokePaint)
            }
            keyStrokePaint.strokeWidth = if (isPressed) 3.2f else 2.2f
            keyStrokePaint.color = withAlpha(accentColor, (clampedGlow * 225f).toInt().coerceIn(0, 255))
            canvas.drawRoundRect(r, effectiveRadius, effectiveRadius, keyStrokePaint)
        }

        if (config.applyScope == ApplyScope.INDIVIDUAL_KEYS && scopedEffect != null) {
            fxFillPaint.color = scopedEffect.defaultPrimaryHex
            canvas.drawCircle(r.right - 9f, r.top + 9f, 3.5f, fxFillPaint)
        }

        if (heat > 0.01f && !active(LiveEffectType.RAINBOW_KEY_PRESS)) {
            fxFillPaint.color = withAlpha(accentColor, (heat * 78f * intensity).toInt().coerceIn(0, 140))
            canvas.drawRoundRect(r, effectiveRadius, effectiveRadius, fxFillPaint)
        }
    }

    fun drawForegroundEffects(
        canvas: Canvas,
        config: EffectEngineConfig,
        budget: EffectBudget,
    ) {
        val intensity = (config.intensity * config.brightness * budget.intensityMultiplier).coerceIn(0f, 1.2f)
        if (intensity <= 0.01f) return

        for (r in pool.ripples) {
            if (!r.active) continue
            val p = r.life / r.maxLife
            val alpha = ((1f - p) * 190 * intensity).toInt().coerceIn(0, 220)
            fxStrokePaint.color = withAlpha(r.color, alpha)
            fxStrokePaint.strokeWidth = (4.5f * (1f - p * 0.6f)).coerceAtLeast(1.5f)
            canvas.drawCircle(r.cx, r.cy, r.radius, fxStrokePaint)
            if (r.radius > 22f) {
                fxStrokePaint.color = withAlpha(0xFFFFFFFF.toInt(), (alpha * 0.45f).toInt())
                fxStrokePaint.strokeWidth = 1.6f
                canvas.drawCircle(r.cx, r.cy, r.radius * 0.68f, fxStrokePaint)
            }
        }

        for (b in pool.bolts) {
            if (!b.active) continue
            val p = b.life / b.maxLife
            val alpha = ((1f - p) * 245 * intensity).toInt().coerceIn(0, 255)
            boltPath.reset()
            boltPath.moveTo(b.xs[0], b.ys[0])
            for (i in 1..EffectResourcePool.BOLT_SEGMENTS) {
                boltPath.lineTo(b.xs[i], b.ys[i])
            }
            if (budget.allowGlowHalos) {
                fxStrokePaint.color = withAlpha(b.color, (alpha * 0.42f).toInt())
                fxStrokePaint.strokeWidth = 7f
                canvas.drawPath(boltPath, fxStrokePaint)
            }
            fxStrokePaint.color = withAlpha(0xFFFFFFFF.toInt(), alpha)
            fxStrokePaint.strokeWidth = 2.4f
            canvas.drawPath(boltPath, fxStrokePaint)
        }

        for (pt in pool.particles) {
            if (!pt.active) continue
            val p = pt.life / pt.maxLife
            val fade = when (pt.kind) {
                EffectResourcePool.KIND_STAR, EffectResourcePool.KIND_SPARKLE ->
                    sin(p * PI.toFloat()).coerceIn(0f, 1f)
                else -> (1f - p).coerceIn(0f, 1f)
            }
            val alpha = (fade * 235 * intensity).toInt().coerceIn(0, 255)
            fxFillPaint.color = withAlpha(pt.color, alpha)

            when (pt.kind) {
                EffectResourcePool.KIND_SPARKLE -> {
                    val s = pt.size * (0.7f + 0.5f * fade)
                    sparklePath.reset()
                    sparklePath.moveTo(pt.x, pt.y - s * 1.9f)
                    sparklePath.lineTo(pt.x + s * 0.45f, pt.y - s * 0.45f)
                    sparklePath.lineTo(pt.x + s * 1.9f, pt.y)
                    sparklePath.lineTo(pt.x + s * 0.45f, pt.y + s * 0.45f)
                    sparklePath.lineTo(pt.x, pt.y + s * 1.9f)
                    sparklePath.lineTo(pt.x - s * 0.45f, pt.y + s * 0.45f)
                    sparklePath.lineTo(pt.x - s * 1.9f, pt.y)
                    sparklePath.lineTo(pt.x - s * 0.45f, pt.y - s * 0.45f)
                    sparklePath.close()
                    canvas.drawPath(sparklePath, fxFillPaint)
                }
                EffectResourcePool.KIND_EMBER -> {
                    val s = pt.size * (0.4f + 0.8f * (1f - p))
                    canvas.drawCircle(pt.x, pt.y, s, fxFillPaint)
                }
                else -> {
                    canvas.drawCircle(pt.x, pt.y, pt.size, fxFillPaint)
                }
            }
        }
    }

    fun hasActiveWork(config: EffectEngineConfig, budget: EffectBudget): Boolean {
        if (!budget.allowContinuousAnimation) {
            return pool.hasActiveTransients()
        }
        return config.hasAnyContinuousEffect() || pool.hasActiveTransients()
    }

    fun resetTransients() {
        pool.clearAll()
    }

    private fun drawAuroraBands(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: EffectEngineConfig,
        intensity: Float,
    ) {
        val bands = 3
        val slices = 12
        val sliceW = width / slices
        for (b in 0 until bands) {
            val baseColor = when (b) {
                0 -> 0xFF26E096.toInt()
                1 -> config.primaryColorArgb
                else -> config.secondaryColorArgb
            }
            val alpha = ((26 + b * 6) * intensity).toInt().coerceIn(0, 80)
            fxFillPaint.color = withAlpha(baseColor, alpha)
            for (s in 0 until slices) {
                val x = s * sliceW
                val wave = sin(animTimeSec * (1.2f + b * 0.4f) + s * 0.65f + b * 1.7f)
                val centerY = height * (0.28f + b * 0.22f) + wave * height * 0.16f
                val bandH = height * 0.28f
                canvas.drawRect(x, centerY - bandH * 0.5f, x + sliceW + 1f, centerY + bandH * 0.5f, fxFillPaint)
            }
        }
    }

    private fun drawPlasmaField(
        canvas: Canvas,
        width: Float,
        height: Float,
        config: EffectEngineConfig,
        intensity: Float,
    ) {
        val cols = 10
        val rows = 4
        val cw = width / cols
        val ch = height / rows
        val alpha = (52 * intensity).toInt().coerceIn(0, 110)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val nx = c.toFloat() / cols
                val ny = r.toFloat() / rows
                val v = sin(nx * 6f + animTimeSec * 2f) + sin(ny * 5f - animTimeSec * 1.6f)
                val t = (v * 0.25f + 0.5f).coerceIn(0f, 1f)
                fxFillPaint.color = withAlpha(blendColor(config.primaryColorArgb, config.secondaryColorArgb, t), alpha)
                canvas.drawRect(c * cw, r * ch, (c + 1) * cw + 1f, (r + 1) * ch + 1f, fxFillPaint)
            }
        }
    }

    private fun ensureBgGradient(width: Float, height: Float, startArgb: Int, endArgb: Int) {
        if (baseBgGradient == null || cachedWidth != width || cachedHeight != height ||
            cachedBgStart != startArgb || cachedBgEnd != endArgb
        ) {
            cachedWidth = width
            cachedHeight = height
            cachedBgStart = startArgb
            cachedBgEnd = endArgb
            baseBgGradient = LinearGradient(
                0f, 0f, 0f, height,
                intArrayOf(startArgb, endArgb),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    private fun darkenColor(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255),
    )

    private fun blendColor(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        return Color.rgb(
            ((Color.red(c1) * inv) + (Color.red(c2) * t)).toInt(),
            ((Color.green(c1) * inv) + (Color.green(c2) * t)).toInt(),
            ((Color.blue(c1) * inv) + (Color.blue(c2) * t)).toInt(),
        )
    }
}
