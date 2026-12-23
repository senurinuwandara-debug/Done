package com.example.effects

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-allocation pre-allocated object pools used by MathraEffectsRenderer
 * to keep GC pressure near zero during fast typing and on low-memory devices.
 */
class EffectResourcePool(
    maxParticlesCapacity: Int = 96,
    maxRipplesCapacity: Int = 12,
    maxBoltsCapacity: Int = 8,
    maxWavesCapacity: Int = 6,
) {
    class Particle {
        var active = false
        var x = 0f
        var y = 0f
        var vx = 0f
        var vy = 0f
        var size = 2f
        var life = 0f
        var maxLife = 1f
        var color = 0xFFFFFFFF.toInt()
        var kind = KIND_SPARK // KIND_STAR, KIND_EMBER, KIND_SPARK, KIND_SPARKLE
        var phase = 0f
    }

    class Ripple {
        var active = false
        var cx = 0f
        var cy = 0f
        var radius = 0f
        var maxRadius = 180f
        var life = 0f
        var maxLife = 0.65f
        var color = 0xFF00E5FF.toInt()
    }

    class LightningBolt {
        var active = false
        var life = 0f
        var maxLife = 0.28f
        var color = 0xFF7BE8FF.toInt()
        val xs = FloatArray(BOLT_SEGMENTS + 1)
        val ys = FloatArray(BOLT_SEGMENTS + 1)
    }

    class WavePulse {
        var active = false
        var originX = 0f
        var originY = 0f
        var radius = 0f
        var maxRadius = 400f
        var life = 0f
        var maxLife = 0.72f
        var color = 0xFF26E096.toInt()
    }

    class KeyPressState(val keyId: String) {
        var heat = 0f
        var hueOffset = 0f
    }

    val particles: Array<Particle> = Array(maxParticlesCapacity) { Particle() }
    val ripples: Array<Ripple> = Array(maxRipplesCapacity) { Ripple() }
    val bolts: Array<LightningBolt> = Array(maxBoltsCapacity) { LightningBolt() }
    val waves: Array<WavePulse> = Array(maxWavesCapacity) { WavePulse() }
    private val keyHeatMap = HashMap<String, KeyPressState>(64)

    var activeParticleCount = 0
        private set
    var activeRippleCount = 0
        private set
    var activeBoltCount = 0
        private set
    var activeWaveCount = 0
        private set

    fun getOrCreateKeyState(keyId: String): KeyPressState =
        keyHeatMap.getOrPut(keyId) { KeyPressState(keyId) }

    fun keyHeat(keyId: String): Float = keyHeatMap[keyId]?.heat ?: 0f

    fun keyHueOffset(keyId: String): Float = keyHeatMap[keyId]?.hueOffset ?: 0f

    fun registerKeyPress(keyId: String, hueOffset: Float) {
        val state = getOrCreateKeyState(keyId)
        state.heat = 1f
        state.hueOffset = hueOffset
    }

    fun spawnRipple(cx: Float, cy: Float, maxRadius: Float, color: Int, maxCount: Int) {
        val slot = acquireRipple(maxCount) ?: return
        slot.active = true
        slot.cx = cx
        slot.cy = cy
        slot.radius = 6f
        slot.maxRadius = maxRadius
        slot.life = 0f
        slot.maxLife = 0.62f
        slot.color = color
    }

    fun spawnWave(originX: Float, originY: Float, maxRadius: Float, color: Int) {
        var slot: WavePulse? = null
        var oldest: WavePulse = waves[0]
        for (w in waves) {
            if (!w.active) {
                slot = w
                break
            }
            if (w.life > oldest.life) oldest = w
        }
        val target = slot ?: oldest
        target.active = true
        target.originX = originX
        target.originY = originY
        target.radius = 0f
        target.maxRadius = maxRadius
        target.life = 0f
        target.maxLife = 0.7f
        target.color = color
    }

    fun spawnBolt(startX: Float, startY: Float, targetX: Float, targetY: Float, color: Int, maxCount: Int) {
        if (maxCount <= 0) return
        val slot = acquireBolt(maxCount) ?: return
        slot.active = true
        slot.life = 0f
        slot.maxLife = 0.24f
        slot.color = color
        val dx = targetX - startX
        val dy = targetY - startY
        for (i in 0..BOLT_SEGMENTS) {
            val t = i.toFloat() / BOLT_SEGMENTS
            val jitter = if (i == 0 || i == BOLT_SEGMENTS) 0f else (Random.nextFloat() - 0.5f) * 34f
            slot.xs[i] = startX + dx * t + jitter
            slot.ys[i] = startY + dy * t + jitter * 0.65f
        }
    }

    fun spawnBurst(
        cx: Float,
        cy: Float,
        count: Int,
        kind: Int,
        colorA: Int,
        colorB: Int,
        maxParticlesAllowed: Int,
        rainbowColors: IntArray? = null,
    ) {
        if (maxParticlesAllowed <= 0) return
        val toSpawn = count.coerceAtMost(maxParticlesAllowed)
        for (i in 0 until toSpawn) {
            val slot = acquireParticle(maxParticlesAllowed) ?: return
            val angle = Random.nextFloat() * (Math.PI.toFloat() * 2f)
            val speed = when (kind) {
                KIND_EMBER -> 20f + Random.nextFloat() * 55f
                KIND_SPARKLE -> 12f + Random.nextFloat() * 34f
                else -> 65f + Random.nextFloat() * 145f
            }
            slot.active = true
            slot.x = cx + (Random.nextFloat() - 0.5f) * 16f
            slot.y = cy + (Random.nextFloat() - 0.5f) * 10f
            slot.vx = cos(angle) * speed
            slot.vy = if (kind == KIND_EMBER) -(45f + Random.nextFloat() * 105f) else sin(angle) * speed
            slot.size = when (kind) {
                KIND_STAR -> 1.5f + Random.nextFloat() * 2.5f
                KIND_EMBER -> 3f + Random.nextFloat() * 5f
                KIND_SPARKLE -> 3.5f + Random.nextFloat() * 4.5f
                else -> 2.5f + Random.nextFloat() * 4f
            }
            slot.life = 0f
            slot.maxLife = when (kind) {
                KIND_STAR -> 2.5f + Random.nextFloat() * 2.5f
                KIND_EMBER -> 0.7f + Random.nextFloat() * 0.6f
                else -> 0.45f + Random.nextFloat() * 0.45f
            }
            slot.color = when {
                rainbowColors != null -> rainbowColors[Random.nextInt(rainbowColors.size)]
                Random.nextBoolean() -> colorA
                else -> colorB
            }
            slot.kind = kind
            slot.phase = Random.nextFloat() * 6.28f
        }
    }

    fun seedAmbientParticle(
        width: Float,
        height: Float,
        kind: Int,
        colorA: Int,
        colorB: Int,
        maxParticlesAllowed: Int,
    ) {
        if (maxParticlesAllowed <= 0 || width <= 0f || height <= 0f) return
        if (activeParticleCount >= maxParticlesAllowed) return
        val slot = acquireParticle(maxParticlesAllowed) ?: return
        slot.active = true
        slot.x = Random.nextFloat() * width
        slot.y = if (kind == KIND_EMBER) height - Random.nextFloat() * 20f else Random.nextFloat() * height
        slot.vx = (Random.nextFloat() - 0.5f) * if (kind == KIND_STAR) 14f else 22f
        slot.vy = when (kind) {
            KIND_EMBER -> -(28f + Random.nextFloat() * 56f)
            KIND_SPARKLE -> (Random.nextFloat() - 0.5f) * 10f
            else -> (Random.nextFloat() - 0.5f) * 10f
        }
        slot.size = when (kind) {
            KIND_STAR -> 1.5f + Random.nextFloat() * 2.8f
            KIND_EMBER -> 3f + Random.nextFloat() * 5.5f
            else -> 3f + Random.nextFloat() * 4.5f
        }
        slot.life = 0f
        slot.maxLife = when (kind) {
            KIND_STAR -> 2.8f + Random.nextFloat() * 2.4f
            KIND_EMBER -> 0.95f + Random.nextFloat() * 0.7f
            else -> 1.4f + Random.nextFloat() * 1.2f
        }
        slot.color = if (Random.nextBoolean()) colorA else colorB
        slot.kind = kind
        slot.phase = Random.nextFloat() * 6.28f
    }

    fun step(dt: Float, width: Float, height: Float) {
        var pCount = 0
        for (p in particles) {
            if (!p.active) continue
            p.life += dt
            if (p.life >= p.maxLife) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.kind == KIND_SPARK) {
                p.vy += 120f * dt // gentle gravity
            } else if (p.kind == KIND_EMBER) {
                p.vx += sin(p.life * 6f + p.phase) * 18f * dt
            }
            if (p.x < -20f || p.x > width + 20f || p.y < -20f || p.y > height + 20f) {
                p.active = false
                continue
            }
            pCount++
        }
        activeParticleCount = pCount

        var rCount = 0
        for (r in ripples) {
            if (!r.active) continue
            r.life += dt
            if (r.life >= r.maxLife) {
                r.active = false
                continue
            }
            val progress = r.life / r.maxLife
            r.radius = r.maxRadius * (1f - (1f - progress) * (1f - progress))
            rCount++
        }
        activeRippleCount = rCount

        var bCount = 0
        for (b in bolts) {
            if (!b.active) continue
            b.life += dt
            if (b.life >= b.maxLife) {
                b.active = false
                continue
            }
            bCount++
        }
        activeBoltCount = bCount

        var wCount = 0
        for (w in waves) {
            if (!w.active) continue
            w.life += dt
            if (w.life >= w.maxLife) {
                w.active = false
                continue
            }
            w.radius = w.maxRadius * (w.life / w.maxLife)
            wCount++
        }
        activeWaveCount = wCount

        for (state in keyHeatMap.values) {
            if (state.heat > 0f) {
                state.heat = (state.heat - dt * 2.7f).coerceAtLeast(0f)
            }
        }
    }

    fun hasActiveTransients(): Boolean {
        if (activeParticleCount > 0 || activeRippleCount > 0 || activeBoltCount > 0 || activeWaveCount > 0) {
            return true
        }
        for (state in keyHeatMap.values) {
            if (state.heat > 0.01f) return true
        }
        return false
    }

    fun clearAll() {
        for (p in particles) p.active = false
        for (r in ripples) r.active = false
        for (b in bolts) b.active = false
        for (w in waves) w.active = false
        activeParticleCount = 0
        activeRippleCount = 0
        activeBoltCount = 0
        activeWaveCount = 0
        for (state in keyHeatMap.values) state.heat = 0f
    }

    private fun acquireParticle(cap: Int): Particle? {
        val limit = cap.coerceAtMost(particles.size)
        for (i in 0 until limit) {
            if (!particles[i].active) return particles[i]
        }
        return null
    }

    private fun acquireRipple(cap: Int): Ripple? {
        val limit = cap.coerceAtMost(ripples.size)
        for (i in 0 until limit) {
            if (!ripples[i].active) return ripples[i]
        }
        return ripples.firstOrNull()
    }

    private fun acquireBolt(cap: Int): LightningBolt? {
        val limit = cap.coerceAtMost(bolts.size)
        for (i in 0 until limit) {
            if (!bolts[i].active) return bolts[i]
        }
        return bolts.firstOrNull()
    }

    companion object {
        const val KIND_STAR = 0
        const val KIND_EMBER = 1
        const val KIND_SPARK = 2
        const val KIND_SPARKLE = 3
        const val BOLT_SEGMENTS = 7
    }
}
