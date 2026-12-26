package com.breeze.theme.wallpaper

import android.graphics.*
import com.breeze.theme.model.AnimalMascot
import com.breeze.theme.model.BreezeSettings
import com.breeze.theme.model.ParticleStyle
import java.util.Calendar
import kotlin.math.*
import kotlin.random.Random

private data class AmbientParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var alpha: Float,
    var phase: Float,
    var rotation: Float,
    var rotSpeed: Float,
    var depth: Float
)

private data class TouchRipple(
    val x: Float,
    val y: Float,
    var age: Float = 0f,
    val maxAge: Float = 1.15f,
    val maxRadius: Float = 400f,
    val isSuper: Boolean = false
)

private data class BurstParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var age: Float = 0f,
    val maxAge: Float = 0.95f,
    var rotation: Float = 0f,
    val rotSpeed: Float = 2f
)

private data class TrailNode(
    val x: Float,
    val y: Float,
    var age: Float = 0f,
    val maxAge: Float = 0.44f
)

private data class StarDot(
    val nx: Float,
    val ny: Float,
    val size: Float,
    val twinkleSpeed: Float,
    val phase: Float,
    val depth: Float
)

private data class Meteor(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val length: Float,
    var age: Float = 0f,
    val maxAge: Float = 1.1f
)

/**
 * 120Hz interactive physics & atmospheric renderer v2.0:
 * - Fresh Organic: Volumetric Tyndall sunbeams + liquid aurora orbs + kinetic wave ribbons
 * - Cute Pets (6 mascots incl. Maple Fox): Eye tracking, multi-mood petting reactions (hearts / music notes / starry eyes / spin bounce)
 * - Dreamy Fantasy: Flowing Northern Lights curtains, sunset ocean reflections, pulsing bioluminescent jellyfish, firefly lanterns & meteors
 * - Sci-Fi Tech: 3D perspective cyber grid, radar rings, neural constellation beams & HUD lock-on shockwaves
 * - Tactile Touch Playground: Glowing silk finger ribbon, long-press orbital gravity vortex + supernova release, & shake-to-summon shower
 */
class BreezeSceneRenderer(initialSettings: BreezeSettings) {

    enum class HapticCue {
        DOUBLE_TAP_PULSE,
        VORTEX_READY,
        VORTEX_RELEASE,
        MASCOT_PET,
        SHAKE_SHOWER
    }

    var onHapticCue: ((HapticCue) -> Unit)? = null

    var settings: BreezeSettings = initialSettings
        set(value) {
            val countChanged = field.particleCount != value.particleCount
            val styleChanged = field.particleStyle != value.particleStyle
            field = value
            if (width > 0 && height > 0) {
                if (styleChanged) {
                    particles.clear()
                    syncParticleCount()
                } else if (countChanged) {
                    syncParticleCount()
                }
            }
        }

    private var width = 0
    private var height = 0
    private var timeSec = 0f

    private var targetTiltX = 0f
    private var targetTiltY = 0f
    private var smoothTiltX = 0f
    private var smoothTiltY = 0f
    private var pageOffset = 0.5f

    // Shake detection state
    private var lastAccelMag = 9.8f
    private var lastShakeAt = 0L

    // Touch, silk ribbon & long-press gravity vortex state
    private var touchActive = false
    private var touchX = 0f
    private var touchY = 0f
    private var touchDownX = 0f
    private var touchDownY = 0f
    private var touchHoldSec = 0f
    private var vortexReadySignaled = false
    private var lastTapAt = 0L
    private var lastTrailSpawnAt = 0L
    private var lastVortexNoteAt = 0L
    private var waveImpulse = 0f

    // Interactive cute mascot physics & multi-mood state
    private var mascotHappyTimer = 0f
    private var mascotMood = 0 // 0=hearts, 1=music notes, 2=starry eyes, 3=joyful spin wiggle
    private var mascotCenterX = 0f
    private var mascotCenterY = 0f
    private var mascotHitRadius = 180f
    private var mascotLookX = 0f
    private var mascotLookY = 0f

    private val mascotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val mascotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val mascotPath = Path()
    private val mascotRect = RectF()

    private val particles = ArrayList<AmbientParticle>()
    private val ripples = ArrayList<TouchRipple>()
    private val bursts = ArrayList<BurstParticle>()
    private val trailNodes = ArrayList<TrailNode>(48)
    private val meteors = ArrayList<Meteor>(12)
    private val stars = ArrayList<StarDot>(52)
    private var nextAutoMeteorIn = 3.2f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val wavePath = Path()
    private val shapePath = Path()
    private val beamPath = Path()
    private val arcRect = RectF()

    fun resize(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val firstInit = (width == 0 || height == 0)
        width = w
        height = h
        if (stars.isEmpty()) {
            repeat(48) {
                stars.add(
                    StarDot(
                        nx = Random.nextFloat(),
                        ny = Random.nextFloat() * 0.72f,
                        size = 1.6f + Random.nextFloat() * 3.2f,
                        twinkleSpeed = 1.2f + Random.nextFloat() * 2.8f,
                        phase = Random.nextFloat() * 6.28f,
                        depth = 0.25f + Random.nextFloat() * 0.75f
                    )
                )
            }
        }
        if (firstInit || particles.isEmpty()) {
            particles.clear()
            syncParticleCount()
        }
    }

    fun setTilt(gx: Float, gy: Float, gz: Float = 0f) {
        targetTiltX = (-gx / 6.5f).coerceIn(-1f, 1f)
        targetTiltY = ((gy - 5.5f) / 6.5f).coerceIn(-1f, 1f)

        if (settings.enableAmbientMagic) {
            val mag = sqrt(gx * gx + gy * gy + gz * gz)
            val delta = abs(mag - lastAccelMag)
            lastAccelMag = mag * 0.35f + lastAccelMag * 0.65f
            val now = System.currentTimeMillis()
            if (delta > 12.8f && now - lastShakeAt > 1800L && width > 0 && height > 0) {
                lastShakeAt = now
                triggerCelestialShower()
                onHapticCue?.invoke(HapticCue.SHAKE_SHOWER)
            }
        }
    }

    fun setPageOffset(xOffset: Float) {
        pageOffset = xOffset.coerceIn(0f, 1f)
    }

    fun triggerCelestialShower() {
        if (width <= 0 || height <= 0) return
        repeat(6) { idx ->
            spawnMeteor(
                startX = width * (0.18f + Random.nextFloat() * 0.75f),
                startY = height * (0.04f + idx * 0.045f)
            )
        }
        waveImpulse = (waveImpulse + 1.0f).coerceAtMost(1.8f)
        if (settings.preset.mascot != AnimalMascot.NONE) {
            mascotMood = (mascotMood + 1) % 4
            mascotHappyTimer = 1.55f
        }
        spawnBurst(width * 0.5f, height * 0.34f, count = 18, speedScale = 1.35f)
    }

    private fun spawnMeteor(startX: Float? = null, startY: Float? = null) {
        if (meteors.size >= 12 || width <= 0 || height <= 0) return
        val sx = startX ?: (width * (0.25f + Random.nextFloat() * 0.72f))
        val sy = startY ?: (height * (0.03f + Random.nextFloat() * 0.28f))
        val speed = min(width, height) * (0.85f + Random.nextFloat() * 0.55f)
        val angle = (128f + Random.nextFloat() * 18f) * (PI.toFloat() / 180f)
        meteors.add(
            Meteor(
                x = sx,
                y = sy,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                length = min(width, height) * (0.16f + Random.nextFloat() * 0.14f),
                maxAge = 0.75f + Random.nextFloat() * 0.45f
            )
        )
    }

    fun triggerPulseAt(x: Float, y: Float, superPulse: Boolean = false) {
        if (width <= 0 || height <= 0) return
        waveImpulse = (waveImpulse + if (superPulse) 1.1f else 0.45f).coerceAtMost(1.8f)

        if (settings.preset.mascot != AnimalMascot.NONE) {
            val dx = x - mascotCenterX
            val dy = y - mascotCenterY
            val hitMascot = (dx * dx + dy * dy) <= (mascotHitRadius * mascotHitRadius * 1.35f)
            if (hitMascot || superPulse) {
                mascotMood = (mascotMood + 1) % 4
                mascotHappyTimer = if (superPulse) 1.6f else 1.25f
                if (hitMascot) onHapticCue?.invoke(HapticCue.MASCOT_PET)
            } else {
                mascotHappyTimer = max(mascotHappyTimer, 0.88f)
            }
        }
        if (settings.enableTouchRipples && ripples.size < 14) {
            ripples.add(
                TouchRipple(
                    x = x,
                    y = y,
                    maxAge = if (superPulse) 1.45f else 1.15f,
                    maxRadius = min(width, height) * (if (superPulse) 0.74f else 0.44f),
                    isSuper = superPulse
                )
            )
        }
        if (settings.enableFingerParticles) {
            spawnBurst(x, y, count = if (superPulse) 20 else 9, speedScale = if (superPulse) 1.48f else 1.0f)
        }
        if (superPulse && settings.enableAmbientMagic) {
            spawnMeteor()
        }
    }

    fun onTouchDown(x: Float, y: Float) {
        touchActive = true
        touchX = x
        touchY = y
        touchDownX = x
        touchDownY = y
        touchHoldSec = 0f
        vortexReadySignaled = false

        if (settings.enableSilkTrail) {
            addTrailNode(x, y)
        }

        val now = System.currentTimeMillis()
        val isDoubleTap = (now - lastTapAt) in 55L..340L
        lastTapAt = now
        if (isDoubleTap) {
            onHapticCue?.invoke(HapticCue.DOUBLE_TAP_PULSE)
        }
        triggerPulseAt(x, y, superPulse = isDoubleTap)
    }

    fun onTouchMove(x: Float, y: Float) {
        touchActive = true
        touchX = x
        touchY = y
        if (settings.enableSilkTrail) {
            addTrailNode(x, y)
        }
        val now = System.currentTimeMillis()
        if (settings.enableFingerParticles && now - lastTrailSpawnAt >= 30L) {
            lastTrailSpawnAt = now
            spawnBurst(x, y, count = 2, speedScale = 0.58f)
        }
    }

    fun onTouchUp() {
        if (touchActive && settings.enableSilkTrail) {
            val vortexPower = ((touchHoldSec - 0.30f) / 0.75f).coerceIn(0f, 1f)
            if (vortexPower >= 0.38f) {
                // Release charged Gravity Vortex into a glorious radial Supernova!
                waveImpulse = (waveImpulse + 1.25f).coerceAtMost(2.0f)
                if (settings.enableTouchRipples && ripples.size < 14) {
                    ripples.add(
                        TouchRipple(
                            x = touchX,
                            y = touchY,
                            maxAge = 1.5f,
                            maxRadius = min(width, height) * (0.55f + 0.30f * vortexPower),
                            isSuper = true
                        )
                    )
                }
                spawnBurst(
                    touchX,
                    touchY,
                    count = (16 + (16 * vortexPower).toInt()),
                    speedScale = 1.25f + 0.55f * vortexPower
                )
                if (settings.preset.mascot != AnimalMascot.NONE) {
                    mascotMood = (mascotMood + 1) % 4
                    mascotHappyTimer = 1.5f
                }
                onHapticCue?.invoke(HapticCue.VORTEX_RELEASE)
            }
        }
        touchActive = false
        touchHoldSec = 0f
        vortexReadySignaled = false
    }

    private fun addTrailNode(x: Float, y: Float) {
        if (trailNodes.isNotEmpty()) {
            val last = trailNodes.last()
            val dx = x - last.x
            val dy = y - last.y
            if (dx * dx + dy * dy < 36f) return
        }
        if (trailNodes.size >= 44) {
            trailNodes.removeAt(0)
        }
        trailNodes.add(TrailNode(x, y))
    }

    private fun spawnBurst(x: Float, y: Float, count: Int, speedScale: Float) {
        if (bursts.size > 130) return
        for (i in 0 until count) {
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = (85f + Random.nextFloat() * 230f) * speedScale
            bursts.add(
                BurstParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 30f,
                    radius = 5f + Random.nextFloat() * 10f,
                    maxAge = 0.65f + Random.nextFloat() * 0.55f,
                    rotation = Random.nextFloat() * 360f,
                    rotSpeed = (Random.nextFloat() - 0.5f) * 260f
                )
            )
        }
    }

    private fun syncParticleCount() {
        val target = settings.particleCount
        while (particles.size < target) {
            particles.add(randomParticle(randomY = true))
        }
        while (particles.size > target) {
            particles.removeAt(particles.lastIndex)
        }
    }

    private fun randomParticle(randomY: Boolean): AmbientParticle {
        val style = settings.particleStyle
        val isFalling = style == ParticleStyle.PETALS || style == ParticleStyle.LEAVES || style == ParticleStyle.DATA_STREAM
        val isHorizontal = style == ParticleStyle.MINI_FISH
        val vy = when (style) {
            ParticleStyle.DATA_STREAM -> 140f + Random.nextFloat() * 220f
            ParticleStyle.NEURAL_NET -> (Random.nextFloat() - 0.5f) * 44f
            ParticleStyle.MINI_FISH -> (Random.nextFloat() - 0.5f) * 18f
            ParticleStyle.JELLYFISH -> -(18f + Random.nextFloat() * 34f)
            ParticleStyle.FIREFLIES -> -(14f + Random.nextFloat() * 32f)
            ParticleStyle.PETALS, ParticleStyle.LEAVES -> 28f + Random.nextFloat() * 55f
            else -> -(22f + Random.nextFloat() * 48f)
        }
        val vx = when (style) {
            ParticleStyle.DATA_STREAM -> 0f
            ParticleStyle.NEURAL_NET -> (Random.nextFloat() - 0.5f) * 44f
            ParticleStyle.MINI_FISH -> (if (Random.nextBoolean()) 1f else -1f) * (36f + Random.nextFloat() * 56f)
            ParticleStyle.JELLYFISH -> (Random.nextFloat() - 0.5f) * 18f
            ParticleStyle.FIREFLIES -> (Random.nextFloat() - 0.5f) * 32f
            else -> (Random.nextFloat() - 0.5f) * 28f
        }
        val x = when {
            randomY || !isHorizontal -> Random.nextFloat() * width
            vx > 0f -> -40f
            else -> width + 40f
        }
        val y = when {
            randomY || isHorizontal -> Random.nextFloat() * height
            style == ParticleStyle.NEURAL_NET -> Random.nextFloat() * height
            isFalling -> -45f
            else -> height + 55f
        }
        return AmbientParticle(
            x = x,
            y = y,
            vx = vx,
            vy = vy,
            radius = when (style) {
                ParticleStyle.NEURAL_NET -> 3.5f + Random.nextFloat() * 4.5f
                ParticleStyle.DATA_STREAM -> 2.5f + Random.nextFloat() * 3.5f
                ParticleStyle.HEX_NODES -> 10f + Random.nextFloat() * 18f
                ParticleStyle.PAW_PRINTS -> 9f + Random.nextFloat() * 13f
                ParticleStyle.CUTE_HEARTS -> 8f + Random.nextFloat() * 13f
                ParticleStyle.MINI_FISH -> 10f + Random.nextFloat() * 13f
                ParticleStyle.JELLYFISH -> 14f + Random.nextFloat() * 18f
                ParticleStyle.FIREFLIES -> 6f + Random.nextFloat() * 10f
                else -> 7f + Random.nextFloat() * 17f
            },
            alpha = 0.38f + Random.nextFloat() * 0.56f,
            phase = Random.nextFloat() * 6.28f,
            rotation = if (isHorizontal || style == ParticleStyle.JELLYFISH) 0f else Random.nextFloat() * 360f,
            rotSpeed = if (isHorizontal || style == ParticleStyle.JELLYFISH) 0f else (Random.nextFloat() - 0.5f) * 65f,
            depth = 0.45f + Random.nextFloat() * 0.85f
        )
    }

    fun stepAndDraw(canvas: Canvas, dtSecRaw: Float) {
        if (width <= 0 || height <= 0) return
        val dt = dtSecRaw.coerceIn(0.004f, 0.05f)
        val speed = settings.animationSpeed
        timeSec += dt * speed
        waveImpulse *= (1f - dt * 2.4f).coerceAtLeast(0f)

        if (touchActive && settings.enableSilkTrail) {
            touchHoldSec += dt
            if (!vortexReadySignaled && touchHoldSec >= 0.38f) {
                vortexReadySignaled = true
                onHapticCue?.invoke(HapticCue.VORTEX_READY)
            }
            if (touchHoldSec >= 0.38f && settings.preset.mascot != AnimalMascot.NONE) {
                mascotHappyTimer = max(mascotHappyTimer, 0.45f)
                val now = System.currentTimeMillis()
                if (now - lastVortexNoteAt > 260L) {
                    lastVortexNoteAt = now
                    spawnBurst(mascotCenterX, mascotCenterY - mascotHitRadius * 0.65f, count = 2, speedScale = 0.5f)
                }
            }
        }

        val tiltLerp = (dt * 7f).coerceAtMost(1f)
        if (settings.enableGyroParallax) {
            smoothTiltX += (targetTiltX - smoothTiltX) * tiltLerp
            smoothTiltY += (targetTiltY - smoothTiltY) * tiltLerp
        } else {
            smoothTiltX *= 0.9f
            smoothTiltY *= 0.9f
        }

        val p = settings.preset
        val parallaxX = smoothTiltX * width * 0.07f + (0.5f - pageOffset) * width * 0.14f
        val parallaxY = smoothTiltY * height * 0.055f

        val hour = if (settings.enableDayNightSync) Calendar.getInstance().get(Calendar.HOUR_OF_DAY) else 12
        val isNightSync = settings.enableDayNightSync && (hour >= 20 || hour <= 5)
        val isSunsetSync = settings.enableDayNightSync && (hour in 17..19)

        // 1. Base Gradient
        bgPaint.shader = LinearGradient(
            0f, 0f, width * 0.35f, height.toFloat(),
            intArrayOf(p.bgTop, p.bgMid, p.bgBottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Optional Day/Night ambient tint overlay
        if (isNightSync && !p.isDark) {
            bgPaint.shader = null
            bgPaint.color = Color.argb(62, 12, 22, 54)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        } else if (isSunsetSync && !p.isDark) {
            bgPaint.shader = null
            bgPaint.color = Color.argb(34, 251, 146, 60)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }

        // 1.5. Twinkling Starfield on Dark / Fantasy / Night-Synced scenes
        if (settings.enableAmbientMagic && (p.isDark || isNightSync)) {
            drawTwinklingStars(canvas, parallaxX, parallaxY)
        }

        // 2. Breathing Aurora Orbs
        drawAuroraOrbs(canvas, p.orbColors, parallaxX, parallaxY)

        // 2.5. Atmospheric Magic Layers (Northern Lights / Sunset Disc / Volumetric Tyndall Sunbeams / Meteors)
        if (settings.enableAmbientMagic) {
            when {
                p.id == "aurora_prism" || p.id == "jelly_abyss" ->
                    drawNorthernLightsCurtains(canvas, p.accentColor, p.secondaryAccent, parallaxX, parallaxY)
                p.id == "golden_sunset" ->
                    drawSunsetSunAndShimmer(canvas, parallaxX, parallaxY)
                !p.isDark && !p.isTech ->
                    drawVolumetricSunbeams(canvas, parallaxX)
            }
            updateAndDrawMeteors(canvas, dt, p.isDark || p.isFantasy || isNightSync)
        }

        // 3. Tech Perspective Cyber Grid + Radar Rings (for Tech themes) OR Kinetic Wave Ribbons
        if (p.isTech && settings.enableWaveRibbons) {
            drawTechPerspectiveGrid(canvas, p.accentColor, p.secondaryAccent, parallaxX, parallaxY)
        } else if (settings.enableWaveRibbons) {
            drawWaveRibbons(canvas, p.waveColor, parallaxX, parallaxY)
        }

        // 4. Ambient Particles (+ Neural Network Laser Links & Long-Press Orbital Vortex!)
        updateAndDrawParticles(canvas, dt * speed, parallaxX, parallaxY)

        // 4.5. Interactive Live Cute Animal Mascot (6 animals incl. Fox + 4 petting moods!)
        if (p.mascot != AnimalMascot.NONE && settings.enableWaveRibbons) {
            updateAndDrawCuteMascot(canvas, p.mascot, dt, parallaxX, parallaxY)
        }

        // 5. Glowing Silk Finger Trail & Long-Press Charging Gravity Vortex
        if (settings.enableSilkTrail) {
            updateAndDrawSilkTrail(canvas, dt)
            drawChargingVortex(canvas)
        }

        // 6. Touch Water Ripples / Cute Heart Ripples / Sci-Fi Segmented HUD Lock-On Shockwaves
        updateAndDrawRipples(canvas, dt)

        // 7. Fingertip Burst / Trail Particles
        updateAndDrawBursts(canvas, dt)
    }

    // ==================== Atmospheric Magic Layers ====================

    private fun drawTwinklingStars(canvas: Canvas, px: Float, py: Float) {
        particlePaint.style = Paint.Style.FILL
        for (i in stars.indices) {
            val st = stars[i]
            val sx = (st.nx * width + px * st.depth * 0.45f + width) % width
            val sy = (st.ny * height + py * st.depth * 0.35f + height) % height
            val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(timeSec * st.twinkleSpeed + st.phase))
            val a = (twinkle * 190f).toInt().coerceIn(20, 210)
            particlePaint.color = Color.argb(a, 240, 249, 255)
            canvas.drawCircle(sx, sy, st.size, particlePaint)
            if (st.size > 3.6f && twinkle > 0.82f) {
                strokePaint.strokeWidth = 1.1f
                strokePaint.color = Color.argb((a * 0.65f).toInt(), 255, 255, 255)
                val arm = st.size * 2.4f
                canvas.drawLine(sx - arm, sy, sx + arm, sy, strokePaint)
                canvas.drawLine(sx, sy - arm, sx, sy + arm, strokePaint)
            }
        }
    }

    private fun drawVolumetricSunbeams(canvas: Canvas, px: Float) {
        val originX = width * 0.14f + px * 0.5f
        val originY = -height * 0.08f
        for (b in 0 until 4) {
            val sway = sin(timeSec * (0.38f + b * 0.11f) + b * 1.3f) * width * 0.07f
            val baseCenter = width * (0.24f + b * 0.23f) + sway + px * 0.8f
            val spread = width * (0.11f + (b % 2) * 0.05f)
            beamPath.reset()
            beamPath.moveTo(originX, originY)
            beamPath.lineTo(baseCenter - spread, height * 0.72f)
            beamPath.lineTo(baseCenter + spread, height * 0.72f)
            beamPath.close()

            val alphaTop = 36 - b * 5
            beamPaint.shader = LinearGradient(
                originX, 0f, baseCenter, height * 0.68f,
                intArrayOf(Color.argb(alphaTop, 255, 255, 255), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(beamPath, beamPaint)
        }
        beamPaint.shader = null
    }

    private fun drawNorthernLightsCurtains(canvas: Canvas, accent: Int, secondary: Int, px: Float, py: Float) {
        val bands = 3
        for (layer in 0 until bands) {
            val col = if (layer % 2 == 0) accent else secondary
            val cr = Color.red(col)
            val cg = Color.green(col)
            val cb = Color.blue(col)

            wavePath.reset()
            val topBase = height * (0.14f + layer * 0.07f) + py * 0.4f
            val curtainHeight = height * (0.24f - layer * 0.03f)
            val step = (width / 22f).coerceAtLeast(20f)
            var x = 0f
            wavePath.moveTo(0f, topBase)
            while (x <= width + step) {
                val y = topBase +
                    sin(x * 0.0055f + timeSec * (0.7f + layer * 0.22f) + layer) * (height * 0.035f) +
                    cos(x * 0.011f - timeSec * 0.48f + px * 0.003f) * (height * 0.018f)
                wavePath.lineTo(x, y)
                x += step
            }
            x = width.toFloat()
            while (x >= -step) {
                val y = topBase + curtainHeight +
                    sin(x * 0.006f + timeSec * 0.6f + layer * 1.4f) * (height * 0.04f)
                wavePath.lineTo(x, y)
                x -= step
            }
            wavePath.close()

            beamPaint.shader = LinearGradient(
                0f, topBase - height * 0.04f, 0f, topBase + curtainHeight + height * 0.04f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(62 - layer * 12, cr, cg, cb),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(wavePath, beamPaint)
        }
        beamPaint.shader = null
    }

    private fun drawSunsetSunAndShimmer(canvas: Canvas, px: Float, py: Float) {
        val sunX = width * 0.5f + px * 0.55f
        val sunY = height * 0.44f + py * 0.45f + sin(timeSec * 0.9f) * height * 0.008f
        val sunR = min(width, height) * 0.16f * (1f + 0.03f * sin(timeSec * 1.5f))

        // Outer sunset corona
        orbPaint.shader = RadialGradient(
            sunX, sunY, sunR * 2.4f,
            intArrayOf(Color.argb(120, 251, 146, 60), Color.argb(45, 244, 63, 94), Color.TRANSPARENT),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(sunX, sunY, sunR * 2.4f, orbPaint)

        // Glowing golden-coral sun disc
        orbPaint.shader = LinearGradient(
            sunX, sunY - sunR, sunX, sunY + sunR,
            intArrayOf(Color.argb(235, 255, 251, 235), Color.argb(225, 253, 186, 116), Color.argb(210, 251, 113, 133)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(sunX, sunY, sunR, orbPaint)

        // Shimmering water reflection bars below horizon
        linePaint.strokeWidth = 3.5f
        val horizon = height * 0.68f
        for (i in 0 until 11) {
            val t = i / 10f
            val ry = horizon + t * t * (height * 0.25f)
            val halfW = sunR * (0.35f + (1f - t) * 0.75f) * (0.8f + 0.25f * sin(timeSec * 3.1f + i * 1.2f))
            val offset = sin(timeSec * 2.2f + i * 0.9f) * sunR * 0.18f
            val alpha = ((1f - t * 0.75f) * 145f).toInt().coerceIn(25, 165)
            linePaint.color = Color.argb(alpha, 255, 247, 237)
            canvas.drawLine(sunX + offset - halfW, ry, sunX + offset + halfW, ry, linePaint)
        }
    }

    private fun updateAndDrawMeteors(canvas: Canvas, dt: Float, autoSpawn: Boolean) {
        if (autoSpawn) {
            nextAutoMeteorIn -= dt
            if (nextAutoMeteorIn <= 0f) {
                nextAutoMeteorIn = 3.5f + Random.nextFloat() * 4.5f
                spawnMeteor()
            }
        }
        val it = meteors.iterator()
        while (it.hasNext()) {
            val m = it.next()
            m.age += dt
            if (m.age >= m.maxAge) {
                it.remove()
                continue
            }
            m.x += m.vx * dt
            m.y += m.vy * dt
            val t = m.age / m.maxAge
            val alpha = (sin(t * PI.toFloat()) * 235f).toInt().coerceIn(0, 245)
            val speedMag = sqrt(m.vx * m.vx + m.vy * m.vy).coerceAtLeast(1f)
            val tx = m.x - (m.vx / speedMag) * m.length
            val ty = m.y - (m.vy / speedMag) * m.length

            linePaint.strokeWidth = 3.2f
            linePaint.shader = LinearGradient(
                tx, ty, m.x, m.y,
                intArrayOf(Color.TRANSPARENT, Color.argb(alpha, 255, 255, 255)),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(tx, ty, m.x, m.y, linePaint)
            linePaint.shader = null

            particlePaint.style = Paint.Style.FILL
            particlePaint.color = Color.argb(alpha, 255, 255, 255)
            canvas.drawCircle(m.x, m.y, 3.6f, particlePaint)
        }
    }

    // ==================== Glowing Silk Trail & Long-Press Vortex ====================

    private fun updateAndDrawSilkTrail(canvas: Canvas, dt: Float) {
        val it = trailNodes.iterator()
        while (it.hasNext()) {
            val n = it.next()
            n.age += dt
            if (n.age >= n.maxAge) it.remove()
        }
        if (trailNodes.size < 2) return

        val accent = settings.preset.accentColor
        val sec = settings.preset.secondaryAccent
        for (i in 1 until trailNodes.size) {
            val p0 = trailNodes[i - 1]
            val p1 = trailNodes[i]
            val life = (1f - p1.age / p1.maxAge).coerceIn(0f, 1f)
            val w = (life * 14f).coerceAtLeast(1.5f)
            val aOuter = (life * life * 150f).toInt().coerceIn(0, 170)
            val aCore = (life * life * 230f).toInt().coerceIn(0, 240)

            trailPaint.strokeWidth = w * 1.65f
            trailPaint.color = Color.argb(aOuter, Color.red(accent), Color.green(accent), Color.blue(accent))
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, trailPaint)

            trailPaint.strokeWidth = w * 0.55f
            trailPaint.color = if (settings.preset.isDark) {
                Color.argb(aCore, 255, 255, 255)
            } else {
                Color.argb(aCore, Color.red(sec), Color.green(sec), Color.blue(sec))
            }
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, trailPaint)
        }
    }

    private fun drawChargingVortex(canvas: Canvas) {
        if (!touchActive || touchHoldSec < 0.26f) return
        val power = ((touchHoldSec - 0.26f) / 0.80f).coerceIn(0f, 1f)
        val accent = settings.preset.accentColor
        val sec = settings.preset.secondaryAccent
        val baseR = 46f + power * 105f
        val spin = timeSec * (180f + 220f * power)

        // Pulsing soft energy core
        orbPaint.shader = RadialGradient(
            touchX, touchY, baseR * 1.35f,
            intArrayOf(
                Color.argb((85 * power).toInt(), Color.red(accent), Color.green(accent), Color.blue(accent)),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(touchX, touchY, baseR * 1.35f, orbPaint)

        // Swirling dual orbital arcs
        strokePaint.strokeWidth = 2.6f + power * 2.4f
        arcRect.set(touchX - baseR, touchY - baseR, touchX + baseR, touchY + baseR)
        strokePaint.color = Color.argb((210 * power).toInt(), Color.red(accent), Color.green(accent), Color.blue(accent))
        for (k in 0 until 3) {
            canvas.drawArc(arcRect, spin + k * 120f, 68f, false, strokePaint)
        }

        val innerR = baseR * 0.64f
        arcRect.set(touchX - innerR, touchY - innerR, touchX + innerR, touchY + innerR)
        strokePaint.strokeWidth = 2.0f + power * 1.6f
        strokePaint.color = Color.argb((220 * power).toInt(), Color.red(sec), Color.green(sec), Color.blue(sec))
        for (k in 0 until 3) {
            canvas.drawArc(arcRect, -spin * 1.3f + k * 120f, 54f, false, strokePaint)
        }
    }

    // ==================== Core Layers ====================

    private fun drawAuroraOrbs(canvas: Canvas, colors: IntArray, px: Float, py: Float) {
        val minDim = min(width, height).toFloat()
        val configs = arrayOf(
            floatArrayOf(0.22f, 0.20f, 0.56f, 0.42f, 0.31f, 0.7f),
            floatArrayOf(0.82f, 0.34f, 0.62f, -0.35f, 0.27f, 1.0f),
            floatArrayOf(0.32f, 0.74f, 0.58f, 0.29f, -0.38f, 0.85f),
            floatArrayOf(0.76f, 0.82f, 0.48f, -0.25f, -0.22f, 0.6f)
        )
        for (i in configs.indices) {
            val c = configs[i]
            val col = colors[i % colors.size]
            val cx = width * c[0] + sin(timeSec * c[3] + i * 1.4f) * width * 0.14f + px * c[5]
            val cy = height * c[1] + cos(timeSec * c[4] + i * 1.7f) * height * 0.10f + py * c[5]
            val rad = minDim * c[2] * (0.94f + 0.08f * sin(timeSec * 0.65f + i))
            orbPaint.shader = RadialGradient(
                cx, cy, rad,
                intArrayOf(col, col and 0x00FFFFFF),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, rad, orbPaint)
        }
    }

    private fun drawTechPerspectiveGrid(canvas: Canvas, accent: Int, secondary: Int, px: Float, py: Float) {
        val horizonY = height * 0.62f + py * 0.5f
        val vanishX = width * 0.5f + px * 0.8f
        val r = Color.red(accent)
        val g = Color.green(accent)
        val b = Color.blue(accent)

        gridPaint.strokeWidth = 1.6f
        gridPaint.color = Color.argb(46, r, g, b)
        val cols = 10
        for (i in -cols..cols) {
            val bottomX = vanishX + i * (width * 0.16f)
            canvas.drawLine(vanishX + i * 14f, horizonY, bottomX, height.toFloat(), gridPaint)
        }

        val rows = 9
        val scroll = (timeSec * 0.55f) % 1f
        for (j in 0 until rows) {
            val linearT = (j + scroll) / rows
            val easedT = linearT * linearT
            val y = horizonY + easedT * (height - horizonY)
            val a = (easedT * 75f).toInt().coerceIn(8, 85)
            gridPaint.color = Color.argb(a, r, g, b)
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
        }

        val cx = width * 0.5f + px * 0.35f
        val cy = height * 0.36f + py * 0.35f
        val baseR = min(width, height) * 0.28f
        val pulseR = baseR * (0.4f + ((timeSec * 0.28f) % 1f) * 0.9f)
        val pulseAlpha = ((1f - ((timeSec * 0.28f) % 1f)) * 55f).toInt().coerceIn(0, 60)
        gridPaint.strokeWidth = 2.2f
        gridPaint.color = Color.argb(pulseAlpha, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
        canvas.drawCircle(cx, cy, pulseR, gridPaint)

        arcRect.set(cx - baseR, cy - baseR, cx + baseR, cy + baseR)
        gridPaint.strokeWidth = 2f
        gridPaint.color = Color.argb(38, r, g, b)
        val angle = (timeSec * 22f) % 360f
        canvas.drawArc(arcRect, angle, 75f, false, gridPaint)
        canvas.drawArc(arcRect, angle + 180f, 75f, false, gridPaint)
    }

    private fun drawWaveRibbons(canvas: Canvas, baseWaveColor: Int, px: Float, py: Float) {
        val impulseBoost = 1f + waveImpulse * 0.65f
        for (layer in 0 until 3) {
            wavePath.reset()
            val baseY = height * (0.73f + layer * 0.065f) + py * (0.30f + layer * 0.22f)
            val amp = height * (0.030f - layer * 0.006f) * impulseBoost
            val freq = (2.0f + layer * 0.85f) * PI.toFloat() / width
            val phase = timeSec * (0.82f + layer * 0.32f) + layer * 1.9f + px * 0.004f

            wavePath.moveTo(0f, height.toFloat())
            var x = 0f
            val step = (width / 28f).coerceAtLeast(18f)
            while (x <= width + step) {
                val y = baseY + sin(x * freq + phase) * amp + cos(x * freq * 0.55f - phase * 0.7f) * (amp * 0.5f)
                wavePath.lineTo(x, y)
                x += step
            }
            wavePath.lineTo(width.toFloat(), height.toFloat())
            wavePath.close()

            val alphaMul = when (layer) {
                0 -> 0.42f
                1 -> 0.68f
                else -> 0.92f
            }
            val a = ((Color.alpha(baseWaveColor) * alphaMul).toInt()).coerceIn(10, 255)
            wavePaint.color = Color.argb(a, Color.red(baseWaveColor), Color.green(baseWaveColor), Color.blue(baseWaveColor))
            canvas.drawPath(wavePath, wavePaint)
        }
    }

    private fun updateAndDrawParticles(canvas: Canvas, dt: Float, px: Float, py: Float) {
        val style = settings.particleStyle
        val baseCol = settings.preset.particleColor
        val accentCol = settings.preset.accentColor
        val secCol = settings.preset.secondaryAccent
        val isFalling = style == ParticleStyle.PETALS || style == ParticleStyle.LEAVES || style == ParticleStyle.DATA_STREAM
        val isHorizontal = style == ParticleStyle.MINI_FISH
        val vortexActive = touchActive && settings.enableSilkTrail && touchHoldSec >= 0.28f
        val vortexPower = if (vortexActive) ((touchHoldSec - 0.28f) / 0.80f).coerceIn(0f, 1f) else 0f

        val drawXs = FloatArray(particles.size)
        val drawYs = FloatArray(particles.size)

        for (i in particles.indices) {
            val pt = particles[i]
            val sway = when (style) {
                ParticleStyle.DATA_STREAM, ParticleStyle.NEURAL_NET, ParticleStyle.MINI_FISH -> 0f
                ParticleStyle.JELLYFISH -> sin(timeSec * 1.1f + pt.phase) * 18f
                ParticleStyle.FIREFLIES -> sin(timeSec * 1.9f + pt.phase) * 34f
                else -> sin(timeSec * 1.4f + pt.phase) * 26f
            }
            val verticalPulse = when (style) {
                ParticleStyle.MINI_FISH -> sin(timeSec * 3.2f + pt.phase) * 24f
                ParticleStyle.JELLYFISH -> -abs(sin(timeSec * 2.8f + pt.phase)) * 26f
                else -> 0f
            }

            pt.x += (pt.vx + sway) * dt
            pt.y += (pt.vy + verticalPulse) * dt
            if (isHorizontal) {
                pt.rotation = if (pt.vx >= 0f) 0f else 180f
            } else if (style == ParticleStyle.JELLYFISH) {
                pt.rotation = sin(timeSec * 1.4f + pt.phase) * 9f
            } else {
                pt.rotation += pt.rotSpeed * dt
            }

            // Interactive touch physics:
            // - Long-press Vortex swirls particles into a luminous orbit around your finger!
            // - Quick drag gently parts particles (or attracts Neural Net nodes)
            if (touchActive) {
                val dx = pt.x - touchX
                val dy = pt.y - touchY
                val distSq = dx * dx + dy * dy
                val range = if (vortexActive) 460f else 300f
                if (distSq in 1f..(range * range)) {
                    val dist = sqrt(distSq)
                    val factor = (range - dist) / range
                    if (vortexActive) {
                        val nx = dx / dist
                        val ny = dy / dist
                        // Tangential orbital swirl + inward centripetal pull toward orbit ring (r ~ 85px)
                        val orbitTarget = 82f
                        val radialPull = ((dist - orbitTarget) / range) * 380f * (0.4f + vortexPower) * dt
                        val swirlSpeed = factor * 420f * (0.45f + vortexPower) * dt
                        pt.x += (-nx * radialPull) + (-ny * swirlSpeed)
                        pt.y += (-ny * radialPull) + (nx * swirlSpeed)
                    } else if (style == ParticleStyle.NEURAL_NET && dist > 65f) {
                        val pull = factor * 95f * dt
                        pt.x -= (dx / dist) * pull
                        pt.y -= (dy / dist) * pull
                    } else {
                        val push = factor * 320f * dt
                        pt.x += (dx / dist) * push
                        pt.y += (dy / dist) * push
                    }
                }
            }

            if (style == ParticleStyle.NEURAL_NET) {
                if (pt.x < 0f || pt.x > width) pt.vx = -pt.vx
                if (pt.y < 0f || pt.y > height) pt.vy = -pt.vy
                pt.x = pt.x.coerceIn(0f, width.toFloat())
                pt.y = pt.y.coerceIn(0f, height.toFloat())
            } else if (isHorizontal) {
                if (pt.vx > 0f && pt.x > width + 60f) {
                    particles[i] = randomParticle(randomY = false)
                } else if (pt.vx < 0f && pt.x < -60f) {
                    particles[i] = randomParticle(randomY = false)
                }
                if (pt.y < -40f) pt.y = height + 30f
                if (pt.y > height + 40f) pt.y = -30f
            } else {
                if (isFalling && pt.y > height + 70f) {
                    particles[i] = randomParticle(randomY = false)
                } else if (!isFalling && pt.y < -70f) {
                    particles[i] = randomParticle(randomY = false)
                }
                if (pt.x < -55f) pt.x = width + 45f
                if (pt.x > width + 55f) pt.x = -45f
            }

            drawXs[i] = particles[i].x + px * particles[i].depth * 0.65f
            drawYs[i] = particles[i].y + py * particles[i].depth * 0.65f
        }

        // Draw Neural Network Constellation Laser Connections + Fingertip Energy Beams!
        if (style == ParticleStyle.NEURAL_NET) {
            val maxDist = min(width, height) * 0.24f
            val maxDistSq = maxDist * maxDist
            val ar = Color.red(accentCol)
            val ag = Color.green(accentCol)
            val ab = Color.blue(accentCol)
            linePaint.strokeWidth = 1.8f

            for (i in particles.indices) {
                val x1 = drawXs[i]
                val y1 = drawYs[i]
                for (j in (i + 1) until particles.size) {
                    val dx = x1 - drawXs[j]
                    val dy = y1 - drawYs[j]
                    val dSq = dx * dx + dy * dy
                    if (dSq < maxDistSq) {
                        val ratio = 1f - sqrt(dSq) / maxDist
                        linePaint.color = Color.argb((ratio * 135f).toInt().coerceIn(5, 160), ar, ag, ab)
                        canvas.drawLine(x1, y1, drawXs[j], drawYs[j], linePaint)
                    }
                }
                if (touchActive) {
                    val dx = x1 - touchX
                    val dy = y1 - touchY
                    val dSq = dx * dx + dy * dy
                    val fingerRange = maxDist * 1.45f
                    if (dSq < fingerRange * fingerRange) {
                        val ratio = 1f - sqrt(dSq) / fingerRange
                        linePaint.strokeWidth = 2.6f
                        linePaint.color = Color.argb((ratio * 225f).toInt().coerceIn(20, 240), Color.red(secCol), Color.green(secCol), Color.blue(secCol))
                        canvas.drawLine(x1, y1, touchX, touchY, linePaint)
                        linePaint.strokeWidth = 1.8f
                    }
                }
            }
        }

        // Draw particle bodies
        for (i in particles.indices) {
            val pt = particles[i]
            val alphaInt = (pt.alpha * 255f).toInt().coerceIn(25, 245)
            drawStyledParticle(
                canvas = canvas,
                style = style,
                x = drawXs[i],
                y = drawYs[i],
                radius = pt.radius * pt.depth,
                rotation = pt.rotation,
                phase = pt.phase,
                alpha = alphaInt,
                baseColor = baseCol,
                accentColor = accentCol,
                secondaryColor = secCol
            )
        }
    }

    private fun updateAndDrawRipples(canvas: Canvas, dt: Float) {
        val accent = settings.preset.accentColor
        val secondary = settings.preset.secondaryAccent
        val isTech = settings.preset.isTech
        val isFantasy = settings.preset.isFantasy
        val it = ripples.iterator()
        while (it.hasNext()) {
            val r = it.next()
            r.age += dt
            if (r.age >= r.maxAge) {
                it.remove()
                continue
            }
            val t = r.age / r.maxAge
            val eased = 1f - (1f - t).pow(3f)
            val rad = 18f + eased * r.maxRadius
            val alpha = ((1f - t).pow(1.5f) * 215f).toInt().coerceIn(0, 255)

            if (isTech) {
                strokePaint.strokeWidth = (1f - t) * 5.5f + 1.5f
                strokePaint.color = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
                arcRect.set(r.x - rad, r.y - rad, r.x + rad, r.y + rad)
                val rot = t * 140f
                for (seg in 0 until 4) {
                    canvas.drawArc(arcRect, rot + seg * 90f, 52f, false, strokePaint)
                }

                val innerRad = (rad * 0.66f).coerceAtLeast(10f)
                strokePaint.strokeWidth = (1f - t) * 3.5f + 1f
                strokePaint.color = Color.argb((alpha * 0.9f).toInt(), Color.red(secondary), Color.green(secondary), Color.blue(secondary))
                canvas.drawCircle(r.x, r.y, innerRad, strokePaint)

                if (t < 0.45f) {
                    val tick = 14f + eased * 24f
                    val ta = ((1f - t / 0.45f) * 220f).toInt().coerceIn(0, 255)
                    strokePaint.strokeWidth = 2.4f
                    strokePaint.color = Color.argb(ta, 255, 255, 255)
                    canvas.drawLine(r.x - tick, r.y, r.x - tick * 0.45f, r.y, strokePaint)
                    canvas.drawLine(r.x + tick * 0.45f, r.y, r.x + tick, r.y, strokePaint)
                    canvas.drawLine(r.x, r.y - tick, r.x, r.y - tick * 0.45f, strokePaint)
                    canvas.drawLine(r.x, r.y + tick * 0.45f, r.x, r.y + tick, strokePaint)
                }
            } else {
                strokePaint.strokeWidth = (1f - t) * 7f + 1.5f
                strokePaint.color = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
                canvas.drawCircle(r.x, r.y, rad, strokePaint)

                val innerRad = (rad * 0.72f).coerceAtLeast(8f)
                strokePaint.strokeWidth = (1f - t) * 4f + 1f
                strokePaint.color = Color.argb((alpha * 0.85f).toInt(), 255, 255, 255)
                canvas.drawCircle(r.x, r.y, innerRad, strokePaint)

                if (settings.preset.isCute && alpha > 25) {
                    val heartR = (10f + (1f - t) * 8f)
                    for (k in 0 until 4) {
                        val ang = t * 1.4f + k * (PI.toFloat() / 2f)
                        val hx = r.x + cos(ang) * rad
                        val hy = r.y + sin(ang) * rad
                        drawHeartShape(canvas, hx, hy, heartR, 0f, alpha, secondary)
                    }
                } else if (isFantasy && alpha > 25) {
                    // Orbiting 6-point stardust sparkles along expanding dream ripple!
                    val starR = 9f + (1f - t) * 8f
                    for (k in 0 until 5) {
                        val ang = -t * 1.8f + k * (2f * PI.toFloat() / 5f)
                        val sx = r.x + cos(ang) * rad
                        val sy = r.y + sin(ang) * rad
                        drawFourPointStar(canvas, sx, sy, starR, t * 90f, alpha, secondary)
                    }
                }
            }
        }
    }

    private fun updateAndDrawBursts(canvas: Canvas, dt: Float) {
        val style = settings.particleStyle
        val baseCol = settings.preset.particleColor
        val accentCol = settings.preset.accentColor
        val secCol = settings.preset.secondaryAccent
        val it = bursts.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.age += dt
            if (b.age >= b.maxAge) {
                it.remove()
                continue
            }
            val drag = (1f - dt * 2.2f).coerceAtLeast(0.5f)
            b.vx *= drag
            b.vy = b.vy * drag + (if (settings.preset.isTech || settings.preset.isFantasy) -12f * dt else 45f * dt)
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.rotation += b.rotSpeed * dt

            val life = 1f - (b.age / b.maxAge)
            val alpha = (life * life * 240f).toInt().coerceIn(0, 255)
            val burstStyle = when (style) {
                ParticleStyle.DATA_STREAM, ParticleStyle.JELLYFISH -> ParticleStyle.SPARKLES
                else -> style
            }
            drawStyledParticle(
                canvas = canvas,
                style = burstStyle,
                x = b.x,
                y = b.y,
                radius = b.radius * (0.4f + 0.6f * life),
                rotation = b.rotation,
                phase = 0f,
                alpha = alpha,
                baseColor = baseCol,
                accentColor = accentCol,
                secondaryColor = secCol
            )
        }
    }

    private fun drawStyledParticle(
        canvas: Canvas,
        style: ParticleStyle,
        x: Float,
        y: Float,
        radius: Float,
        rotation: Float,
        phase: Float,
        alpha: Int,
        baseColor: Int,
        accentColor: Int,
        secondaryColor: Int
    ) {
        when (style) {
            ParticleStyle.BUBBLES -> {
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb((alpha * 0.28f).toInt(), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                canvas.drawCircle(x, y, radius, particlePaint)

                strokePaint.strokeWidth = (radius * 0.13f).coerceIn(1.2f, 3.2f)
                strokePaint.color = Color.argb((alpha * 0.85f).toInt(), 255, 255, 255)
                canvas.drawCircle(x, y, radius, strokePaint)

                particlePaint.color = Color.argb((alpha * 0.9f).toInt(), 255, 255, 255)
                canvas.drawCircle(x - radius * 0.32f, y - radius * 0.32f, radius * 0.22f, particlePaint)
            }

            ParticleStyle.PETALS -> {
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation)
                shapePath.reset()
                shapePath.moveTo(0f, -radius)
                shapePath.cubicTo(radius * 0.95f, -radius * 0.45f, radius * 0.75f, radius * 0.85f, 0f, radius)
                shapePath.cubicTo(-radius * 0.75f, radius * 0.85f, -radius * 0.95f, -radius * 0.45f, 0f, -radius)
                shapePath.close()
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                canvas.drawPath(shapePath, particlePaint)
                canvas.restore()
            }

            ParticleStyle.SPARKLES -> {
                drawFourPointStar(canvas, x, y, radius * 1.15f, rotation * 0.25f, alpha, baseColor)
            }

            ParticleStyle.LEAVES -> {
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation)
                shapePath.reset()
                shapePath.moveTo(0f, -radius * 1.2f)
                shapePath.quadTo(radius * 0.95f, 0f, 0f, radius * 1.2f)
                shapePath.quadTo(-radius * 0.95f, 0f, 0f, -radius * 1.2f)
                shapePath.close()
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb((alpha * 0.85f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                canvas.drawPath(shapePath, particlePaint)
                canvas.restore()
            }

            ParticleStyle.JELLYFISH -> {
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation)
                val pulse = sin(timeSec * 2.8f + phase)
                val domeW = radius * (1.05f - 0.14f * pulse)
                val domeH = radius * (0.85f + 0.14f * pulse)

                // Soft outer bioluminescent aura
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb((alpha * 0.22f).toInt(), Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor))
                canvas.drawCircle(0f, 0f, radius * 1.6f, particlePaint)

                // 4 graceful sine-wave trailing tentacles
                strokePaint.strokeWidth = (radius * 0.10f).coerceIn(1.3f, 3.0f)
                strokePaint.color = Color.argb((alpha * 0.72f).toInt(), Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor))
                for (tIdx in 0 until 4) {
                    val startX = (-0.54f + tIdx * 0.36f) * domeW
                    val wave1 = sin(timeSec * 4.2f + phase + tIdx) * radius * 0.28f
                    val wave2 = cos(timeSec * 3.5f + phase + tIdx) * radius * 0.36f
                    shapePath.reset()
                    shapePath.moveTo(startX, domeH * 0.15f)
                    shapePath.quadTo(startX + wave1, domeH * 0.95f, startX + wave2, domeH * 1.85f)
                    canvas.drawPath(shapePath, strokePaint)
                }

                // Translucent pulsing jellyfish bell dome
                mascotRect.set(-domeW, -domeH, domeW, domeH * 0.65f)
                particlePaint.color = Color.argb((alpha * 0.58f).toInt(), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                canvas.drawArc(mascotRect, 180f, 180f, true, particlePaint)

                // Glowing inner core + rim highlight
                particlePaint.color = Color.argb((alpha * 0.75f).toInt(), 255, 255, 255)
                canvas.drawOval(RectF(-domeW * 0.45f, -domeH * 0.55f, domeW * 0.45f, -domeH * 0.08f), particlePaint)
                strokePaint.strokeWidth = (radius * 0.11f).coerceIn(1.4f, 2.8f)
                strokePaint.color = Color.argb(alpha, 255, 255, 255)
                canvas.drawArc(mascotRect, 185f, 170f, false, strokePaint)
                canvas.restore()
            }

            ParticleStyle.FIREFLIES -> {
                val glowPulse = 0.72f + 0.28f * sin(timeSec * 3.6f + phase)
                val glowR = radius * (2.6f + 0.8f * glowPulse)
                val aGlow = (alpha * glowPulse).toInt().coerceIn(20, 245)

                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb((aGlow * 0.18f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                canvas.drawCircle(x, y, glowR, particlePaint)
                particlePaint.color = Color.argb((aGlow * 0.42f).toInt(), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                canvas.drawCircle(x, y, radius * 1.35f, particlePaint)
                particlePaint.color = Color.argb(aGlow, 255, 252, 235)
                canvas.drawCircle(x, y, radius * 0.62f, particlePaint)
            }

            ParticleStyle.NEURAL_NET -> {
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb((alpha * 0.35f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                canvas.drawCircle(x, y, radius * 2.2f, particlePaint)
                particlePaint.color = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                canvas.drawCircle(x, y, radius, particlePaint)
            }

            ParticleStyle.DATA_STREAM -> {
                val tailLen = radius * 22f
                linePaint.strokeWidth = radius.coerceIn(2f, 5.5f)
                linePaint.shader = LinearGradient(
                    x, y - tailLen, x, y,
                    intArrayOf(Color.TRANSPARENT, Color.argb(alpha, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawLine(x, y - tailLen, x, y, linePaint)
                linePaint.shader = null
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb(alpha, 255, 255, 255)
                canvas.drawCircle(x, y, radius * 0.95f, particlePaint)
            }

            ParticleStyle.HEX_NODES -> {
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation * 0.4f)
                shapePath.reset()
                for (k in 0 until 6) {
                    val a = (k * 60.0) * PI / 180.0
                    val hx = (cos(a) * radius).toFloat()
                    val hy = (sin(a) * radius).toFloat()
                    if (k == 0) shapePath.moveTo(hx, hy) else shapePath.lineTo(hx, hy)
                }
                shapePath.close()
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb((alpha * 0.16f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                canvas.drawPath(shapePath, particlePaint)
                strokePaint.strokeWidth = 2.2f
                strokePaint.color = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                canvas.drawPath(shapePath, strokePaint)
                canvas.restore()
            }

            ParticleStyle.PAW_PRINTS -> {
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation * 0.45f)
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb((alpha * 0.85f).toInt(), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                mascotRect.set(-radius * 0.65f, -radius * 0.12f, radius * 0.65f, radius * 0.88f)
                canvas.drawOval(mascotRect, particlePaint)
                val toes = arrayOf(
                    floatArrayOf(-radius * 0.66f, -radius * 0.36f, radius * 0.26f),
                    floatArrayOf(-radius * 0.24f, -radius * 0.64f, radius * 0.28f),
                    floatArrayOf(radius * 0.24f, -radius * 0.64f, radius * 0.28f),
                    floatArrayOf(radius * 0.66f, -radius * 0.36f, radius * 0.26f)
                )
                for (toe in toes) {
                    canvas.drawCircle(toe[0], toe[1], toe[2], particlePaint)
                }
                canvas.restore()
            }

            ParticleStyle.CUTE_HEARTS -> {
                drawHeartShape(canvas, x, y, radius, rotation * 0.3f, alpha, baseColor)
            }

            ParticleStyle.MINI_FISH -> {
                canvas.save()
                canvas.translate(x, y)
                if (rotation > 90f) {
                    canvas.scale(-1f, 1f)
                }
                val wag = sin(timeSec * 8f + x * 0.03f) * radius * 0.18f
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb((alpha * 0.86f).toInt(), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                mascotRect.set(-radius * 0.85f, -radius * 0.56f, radius * 0.95f, radius * 0.56f)
                canvas.drawOval(mascotRect, particlePaint)
                shapePath.reset()
                shapePath.moveTo(-radius * 0.68f, 0f)
                shapePath.lineTo(-radius * 1.48f, -radius * 0.52f + wag)
                shapePath.lineTo(-radius * 1.48f, radius * 0.52f + wag)
                shapePath.close()
                canvas.drawPath(shapePath, particlePaint)
                particlePaint.color = Color.argb(alpha, 255, 255, 255)
                canvas.drawCircle(radius * 0.45f, -radius * 0.12f, radius * 0.16f, particlePaint)
                canvas.restore()
            }
        }
    }

    private fun drawFourPointStar(
        canvas: Canvas,
        x: Float,
        y: Float,
        r: Float,
        rotDeg: Float,
        alpha: Int,
        color: Int
    ) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(rotDeg)
        shapePath.reset()
        val inner = r * 0.26f
        shapePath.moveTo(0f, -r)
        shapePath.quadTo(inner, -inner, r, 0f)
        shapePath.quadTo(inner, inner, 0f, r)
        shapePath.quadTo(-inner, inner, -r, 0f)
        shapePath.quadTo(-inner, -inner, 0f, -r)
        shapePath.close()
        particlePaint.style = Paint.Style.FILL
        particlePaint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawPath(shapePath, particlePaint)
        canvas.restore()
    }

    private fun drawHeartShape(
        canvas: Canvas,
        x: Float,
        y: Float,
        radius: Float,
        rotationDeg: Float,
        alpha: Int,
        color: Int
    ) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(rotationDeg)
        val r = radius * 1.05f
        shapePath.reset()
        shapePath.moveTo(0f, r * 0.85f)
        shapePath.cubicTo(-r * 1.35f, r * 0.1f, -r * 1.15f, -r * 0.95f, 0f, -r * 0.32f)
        shapePath.cubicTo(r * 1.15f, -r * 0.95f, r * 1.35f, r * 0.1f, 0f, r * 0.85f)
        shapePath.close()
        particlePaint.style = Paint.Style.FILL
        particlePaint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawPath(shapePath, particlePaint)
        particlePaint.color = Color.argb((alpha * 0.65f).toInt(), 255, 255, 255)
        canvas.drawCircle(-r * 0.34f, -r * 0.22f, r * 0.17f, particlePaint)
        canvas.restore()
    }

    private fun drawMusicNoteShape(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float,
        alpha: Int,
        color: Int
    ) {
        canvas.save()
        canvas.translate(x, y)
        mascotPaint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
        mascotStroke.color = mascotPaint.color
        mascotStroke.strokeWidth = size * 0.18f
        canvas.drawCircle(-size * 0.22f, size * 0.35f, size * 0.28f, mascotPaint)
        canvas.drawLine(0f, size * 0.32f, 0f, -size * 0.52f, mascotStroke)
        canvas.drawLine(0f, -size * 0.52f, size * 0.42f, -size * 0.30f, mascotStroke)
        canvas.restore()
    }

    // ==================== Interactive Cute Animal Mascot Engine (6 Mascots + 4 Moods!) ====================

    private fun updateAndDrawCuteMascot(
        canvas: Canvas,
        mascot: AnimalMascot,
        dt: Float,
        px: Float,
        py: Float
    ) {
        if (mascotHappyTimer > 0f) {
            mascotHappyTimer = (mascotHappyTimer - dt).coerceAtLeast(0f)
        }

        val minDim = min(width, height).toFloat()
        val unit = minDim * 0.18f
        val baseX = width * 0.5f + px * 0.72f
        val baseY = height * 0.43f + py * 0.55f

        val targetLX = if (touchActive) ((touchX - baseX) / (width * 0.45f)).coerceIn(-1f, 1f) else sin(timeSec * 0.7f) * 0.25f
        val targetLY = if (touchActive) ((touchY - baseY) / (height * 0.45f)).coerceIn(-1f, 1f) else cos(timeSec * 0.55f) * 0.18f
        val lookLerp = (dt * 8.5f).coerceAtMost(1f)
        mascotLookX += (targetLX - mascotLookX) * lookLerp
        mascotLookY += (targetLY - mascotLookY) * lookLerp

        val breath = sin(timeSec * 2.2f)
        val happyWave = if (mascotHappyTimer > 0f) sin(mascotHappyTimer * 14f).absoluteValue * (mascotHappyTimer.coerceAtMost(1f)) else 0f
        val jumpOffset = -happyWave * unit * 0.36f
        val floatY = breath * unit * 0.09f + jumpOffset
        val floatX = if (mascot == AnimalMascot.WHALE) sin(timeSec * 0.85f) * unit * 0.38f else mascotLookX * unit * 0.14f

        val cx = baseX + floatX
        val cy = baseY + floatY
        mascotCenterX = cx
        mascotCenterY = cy
        mascotHitRadius = unit * 1.25f

        val sx = 1f + breath * 0.025f - happyWave * 0.05f
        val sy = 1f - breath * 0.025f + happyWave * 0.085f
        val moodSpinWiggle = if (mascotHappyTimer > 0.1f && mascotMood == 3) sin(mascotHappyTimer * 18f) * 16f else 0f
        val tiltDeg = mascotLookX * 6.8f + sin(timeSec * 1.4f) * 2.2f + moodSpinWiggle

        val isHappy = mascotHappyTimer > 0.12f
        val isStarryEyes = isHappy && mascotMood == 2
        val blinkPhase = timeSec % 3.6f
        val isBlinking = !isHappy && (blinkPhase > 3.44f)

        canvas.save()
        canvas.translate(cx, cy)

        // Soft glowing cloud halo behind mascot
        mascotPaint.color = if (settings.preset.isDark) Color.argb(46, 125, 211, 252) else Color.argb(130, 255, 255, 255)
        canvas.drawCircle(0f, unit * 0.08f, unit * 1.25f, mascotPaint)

        // Multi-mood floating emotes above mascot when petted!
        if (mascotHappyTimer > 0.05f) {
            val prog = 1f - (mascotHappyTimer / 1.55f).coerceIn(0f, 1f)
            val ha = ((1f - prog * 0.85f) * 235f).toInt().coerceIn(0, 240)
            val c1 = settings.preset.secondaryAccent
            val c2 = settings.preset.accentColor
            when (mascotMood) {
                1 -> {
                    drawMusicNoteShape(canvas, -unit * 0.75f, -unit * (0.90f + prog * 0.48f), unit * 0.24f, ha, c1)
                    drawMusicNoteShape(canvas, unit * 0.76f, -unit * (0.82f + prog * 0.56f), unit * 0.22f, ha, c2)
                    drawHeartShape(canvas, 0f, -unit * (1.20f + prog * 0.35f), unit * 0.16f, 0f, ha, c1)
                }
                2, 3 -> {
                    drawFourPointStar(canvas, -unit * 0.76f, -unit * (0.92f + prog * 0.45f), unit * 0.22f, prog * 90f, ha, c1)
                    drawFourPointStar(canvas, unit * 0.78f, -unit * (0.84f + prog * 0.52f), unit * 0.20f, -prog * 90f, ha, c2)
                    drawHeartShape(canvas, 0f, -unit * (1.22f + prog * 0.38f), unit * 0.18f, 0f, ha, c1)
                }
                else -> {
                    drawHeartShape(canvas, -unit * 0.72f, -unit * (0.92f + prog * 0.45f), unit * 0.17f, -15f, ha, c1)
                    drawHeartShape(canvas, unit * 0.75f, -unit * (0.82f + prog * 0.55f), unit * 0.15f, 16f, ha, c2)
                    drawHeartShape(canvas, 0f, -unit * (1.22f + prog * 0.38f), unit * 0.19f, 0f, ha, c1)
                }
            }
        }

        canvas.rotate(tiltDeg)
        canvas.scale(sx, sy)

        when (mascot) {
            AnimalMascot.CAT -> drawCuteCat(canvas, unit, isBlinking, isHappy, isStarryEyes)
            AnimalMascot.SHIBA -> drawCuteShiba(canvas, unit, isBlinking, isHappy, isStarryEyes)
            AnimalMascot.BUNNY -> drawCuteBunny(canvas, unit, isBlinking, isHappy, isStarryEyes)
            AnimalMascot.PANDA -> drawCutePanda(canvas, unit, isBlinking, isHappy, isStarryEyes)
            AnimalMascot.FOX -> drawCuteFox(canvas, unit, isBlinking, isHappy, isStarryEyes)
            AnimalMascot.WHALE -> drawCuteWhale(canvas, unit, isBlinking, isHappy)
            AnimalMascot.NONE -> Unit
        }

        canvas.restore()
    }

    private fun drawMascotEyes(
        canvas: Canvas,
        eyeSpacing: Float,
        eyeY: Float,
        eyeRadius: Float,
        isBlinking: Boolean,
        isHappy: Boolean,
        isStarryEyes: Boolean = false,
        eyeColor: Int = Color.parseColor("#2B1F24")
    ) {
        val lx = mascotLookX * eyeRadius * 0.32f
        val ly = mascotLookY * eyeRadius * 0.28f
        if (isStarryEyes) {
            for (dir in intArrayOf(-1, 1)) {
                val ex = dir * eyeSpacing + lx * 0.5f
                val ey = eyeY + ly * 0.5f
                mascotPaint.color = eyeColor
                canvas.drawCircle(ex, ey, eyeRadius * 1.12f, mascotPaint)
                drawFourPointStar(canvas, ex, ey, eyeRadius * 0.78f, timeSec * 70f, 255, Color.parseColor("#FDE047"))
            }
        } else if (isHappy) {
            mascotStroke.color = eyeColor
            mascotStroke.strokeWidth = eyeRadius * 0.52f
            for (dir in intArrayOf(-1, 1)) {
                val ex = dir * eyeSpacing
                mascotRect.set(ex - eyeRadius * 1.15f, eyeY - eyeRadius * 0.75f, ex + eyeRadius * 1.15f, eyeY + eyeRadius * 1.05f)
                canvas.drawArc(mascotRect, 200f, 140f, false, mascotStroke)
            }
        } else if (isBlinking) {
            mascotStroke.color = eyeColor
            mascotStroke.strokeWidth = eyeRadius * 0.45f
            for (dir in intArrayOf(-1, 1)) {
                val ex = dir * eyeSpacing
                canvas.drawLine(ex - eyeRadius, eyeY, ex + eyeRadius, eyeY, mascotStroke)
            }
        } else {
            for (dir in intArrayOf(-1, 1)) {
                val ex = dir * eyeSpacing + lx
                val ey = eyeY + ly
                mascotPaint.color = eyeColor
                canvas.drawCircle(ex, ey, eyeRadius, mascotPaint)
                mascotPaint.color = Color.WHITE
                canvas.drawCircle(ex - eyeRadius * 0.30f, ey - eyeRadius * 0.32f, eyeRadius * 0.36f, mascotPaint)
                canvas.drawCircle(ex + eyeRadius * 0.28f, ey + eyeRadius * 0.28f, eyeRadius * 0.16f, mascotPaint)
            }
        }
    }

    private fun drawCuteCat(canvas: Canvas, u: Float, isBlinking: Boolean, isHappy: Boolean, isStarry: Boolean) {
        val cream = Color.parseColor("#FFF9F2")
        val earCream = Color.parseColor("#FDE8D7")
        val pinkInner = Color.parseColor("#F9A8D4")
        val outline = Color.parseColor("#5C3D3E")
        val blush = Color.argb(if (isHappy) 190 else 135, 251, 113, 133)

        val tailWag = sin(timeSec * (if (isHappy) 9f else 3.2f)) * u * 0.24f
        mascotStroke.color = Color.parseColor("#F6D5B8")
        mascotStroke.strokeWidth = u * 0.22f
        mascotPath.reset()
        mascotPath.moveTo(u * 0.48f, u * 0.56f)
        mascotPath.cubicTo(u * 1.12f, u * 0.52f, u * 1.15f + tailWag, -u * 0.05f, u * 0.86f + tailWag, -u * 0.18f)
        canvas.drawPath(mascotPath, mascotStroke)

        mascotPaint.color = cream
        mascotRect.set(-u * 0.62f, u * 0.22f, u * 0.62f, u * 0.92f)
        canvas.drawOval(mascotRect, mascotPaint)
        mascotStroke.color = outline
        mascotStroke.strokeWidth = u * 0.045f
        canvas.drawOval(mascotRect, mascotStroke)

        val earTwitch = sin(timeSec * 3.8f) * 3.5f
        for (dir in intArrayOf(-1, 1)) {
            canvas.save()
            canvas.rotate(dir * (10f + if (dir == 1) earTwitch else 0f))
            mascotPath.reset()
            mascotPath.moveTo(dir * u * 0.18f, -u * 0.52f)
            mascotPath.lineTo(dir * u * 0.72f, -u * 1.06f)
            mascotPath.lineTo(dir * u * 0.78f, -u * 0.18f)
            mascotPath.close()
            mascotPaint.color = earCream
            canvas.drawPath(mascotPath, mascotPaint)
            canvas.drawPath(mascotPath, mascotStroke)

            mascotPath.reset()
            mascotPath.moveTo(dir * u * 0.30f, -u * 0.46f)
            mascotPath.lineTo(dir * u * 0.64f, -u * 0.86f)
            mascotPath.lineTo(dir * u * 0.66f, -u * 0.26f)
            mascotPath.close()
            mascotPaint.color = pinkInner
            canvas.drawPath(mascotPath, mascotPaint)
            canvas.restore()
        }

        mascotPaint.color = cream
        mascotRect.set(-u * 0.86f, -u * 0.66f, u * 0.86f, u * 0.62f)
        canvas.drawOval(mascotRect, mascotPaint)
        canvas.drawOval(mascotRect, mascotStroke)

        mascotStroke.color = Color.parseColor("#E6B89C")
        mascotStroke.strokeWidth = u * 0.055f
        canvas.drawLine(0f, -u * 0.62f, 0f, -u * 0.40f, mascotStroke)
        canvas.drawLine(-u * 0.16f, -u * 0.58f, -u * 0.12f, -u * 0.42f, mascotStroke)
        canvas.drawLine(u * 0.16f, -u * 0.58f, u * 0.12f, -u * 0.42f, mascotStroke)

        mascotPaint.color = blush
        canvas.drawOval(RectF(-u * 0.68f, u * 0.04f, -u * 0.36f, u * 0.22f), mascotPaint)
        canvas.drawOval(RectF(u * 0.36f, u * 0.04f, u * 0.68f, u * 0.22f), mascotPaint)

        drawMascotEyes(canvas, u * 0.34f, -u * 0.06f, u * 0.125f, isBlinking, isHappy, isStarry, outline)

        mascotPaint.color = Color.parseColor("#FB7185")
        mascotPath.reset()
        mascotPath.moveTo(-u * 0.07f, u * 0.05f)
        mascotPath.lineTo(u * 0.07f, u * 0.05f)
        mascotPath.lineTo(0f, u * 0.13f)
        mascotPath.close()
        canvas.drawPath(mascotPath, mascotPaint)

        mascotStroke.color = outline
        mascotStroke.strokeWidth = u * 0.045f
        mascotRect.set(-u * 0.18f, u * 0.08f, 0f, u * 0.25f)
        canvas.drawArc(mascotRect, 15f, 150f, false, mascotStroke)
        mascotRect.set(0f, u * 0.08f, u * 0.18f, u * 0.25f)
        canvas.drawArc(mascotRect, 15f, 150f, false, mascotStroke)

        mascotStroke.strokeWidth = u * 0.032f
        for (dir in intArrayOf(-1, 1)) {
            canvas.drawLine(dir * u * 0.62f, u * 0.02f, dir * u * 0.98f, -u * 0.04f, mascotStroke)
            canvas.drawLine(dir * u * 0.64f, u * 0.14f, dir * u * 0.98f, u * 0.18f, mascotStroke)
        }

        mascotPaint.color = cream
        mascotStroke.strokeWidth = u * 0.045f
        for (dir in intArrayOf(-1, 1)) {
            mascotRect.set(dir * u * 0.28f - u * 0.17f, u * 0.44f, dir * u * 0.28f + u * 0.17f, u * 0.72f)
            canvas.drawOval(mascotRect, mascotPaint)
            canvas.drawOval(mascotRect, mascotStroke)
        }
    }

    private fun drawCuteShiba(canvas: Canvas, u: Float, isBlinking: Boolean, isHappy: Boolean, isStarry: Boolean) {
        val fur = Color.parseColor("#F59E3D")
        val cream = Color.parseColor("#FFF8EB")
        val outline = Color.parseColor("#4A2A10")
        val blush = Color.argb(if (isHappy) 190 else 130, 251, 113, 133)

        val wag = sin(timeSec * (if (isHappy) 11f else 4.2f)) * 12f
        canvas.save()
        canvas.translate(u * 0.66f, u * 0.42f)
        canvas.rotate(wag)
        mascotPaint.color = fur
        canvas.drawCircle(0f, 0f, u * 0.28f, mascotPaint)
        mascotPaint.color = cream
        canvas.drawCircle(u * 0.06f, -u * 0.05f, u * 0.14f, mascotPaint)
        canvas.restore()

        mascotPaint.color = fur
        mascotRect.set(-u * 0.60f, u * 0.24f, u * 0.60f, u * 0.92f)
        canvas.drawOval(mascotRect, mascotPaint)
        mascotPaint.color = cream
        mascotRect.set(-u * 0.36f, u * 0.34f, u * 0.36f, u * 0.88f)
        canvas.drawOval(mascotRect, mascotPaint)

        mascotStroke.color = Color.parseColor("#EF4444")
        mascotStroke.strokeWidth = u * 0.10f
        mascotRect.set(-u * 0.46f, u * 0.28f, u * 0.46f, u * 0.62f)
        canvas.drawArc(mascotRect, 20f, 140f, false, mascotStroke)
        mascotPaint.color = Color.parseColor("#FACC15")
        canvas.drawCircle(0f, u * 0.62f, u * 0.10f, mascotPaint)

        mascotStroke.color = outline
        mascotStroke.strokeWidth = u * 0.045f
        for (dir in intArrayOf(-1, 1)) {
            mascotPath.reset()
            mascotPath.moveTo(dir * u * 0.22f, -u * 0.56f)
            mascotPath.lineTo(dir * u * 0.72f, -u * 1.05f)
            mascotPath.lineTo(dir * u * 0.78f, -u * 0.22f)
            mascotPath.close()
            mascotPaint.color = fur
            canvas.drawPath(mascotPath, mascotPaint)
            canvas.drawPath(mascotPath, mascotStroke)

            mascotPath.reset()
            mascotPath.moveTo(dir * u * 0.34f, -u * 0.50f)
            mascotPath.lineTo(dir * u * 0.64f, -u * 0.84f)
            mascotPath.lineTo(dir * u * 0.66f, -u * 0.30f)
            mascotPath.close()
            mascotPaint.color = cream
            canvas.drawPath(mascotPath, mascotPaint)
        }

        mascotPaint.color = fur
        mascotRect.set(-u * 0.88f, -u * 0.66f, u * 0.88f, u * 0.60f)
        canvas.drawOval(mascotRect, mascotPaint)
        canvas.drawOval(mascotRect, mascotStroke)

        mascotPaint.color = cream
        mascotRect.set(-u * 0.76f, -u * 0.06f, u * 0.08f, u * 0.56f)
        canvas.drawOval(mascotRect, mascotPaint)
        mascotRect.set(-u * 0.08f, -u * 0.06f, u * 0.76f, u * 0.56f)
        canvas.drawOval(mascotRect, mascotPaint)
        mascotRect.set(-u * 0.38f, -u * 0.20f, u * 0.38f, u * 0.52f)
        canvas.drawOval(mascotRect, mascotPaint)

        mascotPaint.color = cream
        canvas.drawOval(RectF(-u * 0.42f, -u * 0.36f, -u * 0.20f, -u * 0.23f), mascotPaint)
        canvas.drawOval(RectF(u * 0.20f, -u * 0.36f, u * 0.42f, -u * 0.23f), mascotPaint)

        mascotPaint.color = blush
        canvas.drawOval(RectF(-u * 0.68f, u * 0.08f, -u * 0.38f, u * 0.25f), mascotPaint)
        canvas.drawOval(RectF(u * 0.38f, u * 0.08f, u * 0.68f, u * 0.25f), mascotPaint)
        drawMascotEyes(canvas, u * 0.34f, -u * 0.06f, u * 0.115f, isBlinking, isHappy, isStarry, outline)

        mascotPaint.color = outline
        mascotRect.set(-u * 0.11f, u * 0.02f, u * 0.11f, u * 0.16f)
        canvas.drawOval(mascotRect, mascotPaint)

        if (isHappy) {
            mascotPaint.color = Color.parseColor("#FB7185")
            mascotRect.set(-u * 0.09f, u * 0.20f, u * 0.09f, u * 0.37f)
            canvas.drawOval(mascotRect, mascotPaint)
        }
        mascotStroke.color = outline
        mascotStroke.strokeWidth = u * 0.045f
        mascotRect.set(-u * 0.20f, u * 0.10f, 0f, u * 0.28f)
        canvas.drawArc(mascotRect, 15f, 155f, false, mascotStroke)
        mascotRect.set(0f, u * 0.10f, u * 0.20f, u * 0.28f)
        canvas.drawArc(mascotRect, 15f, 155f, false, mascotStroke)
    }

    private fun drawCuteBunny(canvas: Canvas, u: Float, isBlinking: Boolean, isHappy: Boolean, isStarry: Boolean) {
        val fur = Color.parseColor("#FFFDFD")
        val pinkInner = Color.parseColor("#F9A8D4")
        val outline = Color.parseColor("#5B2B49")
        val blush = Color.argb(if (isHappy) 195 else 140, 244, 114, 182)

        mascotStroke.color = outline
        mascotStroke.strokeWidth = u * 0.045f

        val earBounce = sin(timeSec * (if (isHappy) 8f else 2.5f)) * 5f
        for (dir in intArrayOf(-1, 1)) {
            canvas.save()
            val tilt = if (dir == 1) (12f + earBounce + if (isHappy) 14f else 0f) else (-10f - earBounce * 0.5f)
            canvas.translate(dir * u * 0.30f, -u * 0.52f)
            canvas.rotate(tilt)
            mascotPaint.color = fur
            mascotRect.set(-u * 0.21f, -u * 0.92f, u * 0.21f, u * 0.16f)
            canvas.drawOval(mascotRect, mascotPaint)
            canvas.drawOval(mascotRect, mascotStroke)

            mascotPaint.color = pinkInner
            mascotRect.set(-u * 0.11f, -u * 0.74f, u * 0.11f, -u * 0.02f)
            canvas.drawOval(mascotRect, mascotPaint)
            canvas.restore()
        }

        mascotPaint.color = fur
        mascotRect.set(-u * 0.56f, u * 0.24f, u * 0.56f, u * 0.90f)
        canvas.drawOval(mascotRect, mascotPaint)
        canvas.drawOval(mascotRect, mascotStroke)

        mascotPaint.color = fur
        mascotRect.set(-u * 0.82f, -u * 0.60f, u * 0.82f, u * 0.62f)
        canvas.drawOval(mascotRect, mascotPaint)
        canvas.drawOval(mascotRect, mascotStroke)

        mascotPaint.color = blush
        canvas.drawOval(RectF(-u * 0.64f, u * 0.08f, -u * 0.34f, u * 0.25f), mascotPaint)
        canvas.drawOval(RectF(u * 0.34f, u * 0.08f, u * 0.64f, u * 0.25f), mascotPaint)
        drawMascotEyes(canvas, u * 0.32f, -u * 0.04f, u * 0.12f, isBlinking, isHappy, isStarry, outline)

        mascotPaint.color = Color.parseColor("#EC4899")
        canvas.drawOval(RectF(-u * 0.07f, u * 0.06f, u * 0.07f, u * 0.15f), mascotPaint)
        mascotStroke.color = outline
        mascotStroke.strokeWidth = u * 0.042f
        canvas.drawLine(0f, u * 0.14f, 0f, u * 0.22f, mascotStroke)
        canvas.drawLine(0f, u * 0.22f, -u * 0.11f, u * 0.28f, mascotStroke)
        canvas.drawLine(0f, u * 0.22f, u * 0.11f, u * 0.28f, mascotStroke)

        drawHeartShape(canvas, 0f, u * 0.62f, u * 0.17f, 0f, 235, Color.parseColor("#F472B6"))
        mascotPaint.color = fur
        for (dir in intArrayOf(-1, 1)) {
            mascotRect.set(dir * u * 0.26f - u * 0.15f, u * 0.48f, dir * u * 0.26f + u * 0.15f, u * 0.72f)
            canvas.drawOval(mascotRect, mascotPaint)
            canvas.drawOval(mascotRect, mascotStroke)
        }
    }

    private fun drawCutePanda(canvas: Canvas, u: Float, isBlinking: Boolean, isHappy: Boolean, isStarry: Boolean) {
        val white = Color.parseColor("#FFFFFF")
        val dark = Color.parseColor("#24292F")
        val blush = Color.argb(if (isHappy) 185 else 130, 251, 113, 133)

        mascotPaint.color = dark
        mascotRect.set(-u * 0.64f, u * 0.22f, u * 0.64f, u * 0.92f)
        canvas.drawOval(mascotRect, mascotPaint)
        mascotPaint.color = white
        mascotRect.set(-u * 0.42f, u * 0.42f, u * 0.42f, u * 0.88f)
        canvas.drawOval(mascotRect, mascotPaint)

        mascotPaint.color = dark
        canvas.drawCircle(-u * 0.60f, -u * 0.56f, u * 0.28f, mascotPaint)
        canvas.drawCircle(u * 0.60f, -u * 0.56f, u * 0.28f, mascotPaint)

        mascotPaint.color = white
        mascotRect.set(-u * 0.86f, -u * 0.62f, u * 0.86f, u * 0.62f)
        canvas.drawOval(mascotRect, mascotPaint)
        mascotStroke.color = dark
        mascotStroke.strokeWidth = u * 0.045f
        canvas.drawOval(mascotRect, mascotStroke)

        for (dir in intArrayOf(-1, 1)) {
            canvas.save()
            canvas.translate(dir * u * 0.35f, -u * 0.02f)
            canvas.rotate(dir * 22f)
            mascotPaint.color = dark
            mascotRect.set(-u * 0.24f, -u * 0.20f, u * 0.24f, u * 0.20f)
            canvas.drawOval(mascotRect, mascotPaint)
            canvas.restore()
        }

        if (isStarry) {
            for (dir in intArrayOf(-1, 1)) {
                drawFourPointStar(canvas, dir * u * 0.35f, -u * 0.02f, u * 0.11f, timeSec * 70f, 255, Color.parseColor("#FDE047"))
            }
        } else if (isHappy || isBlinking) {
            drawMascotEyes(canvas, u * 0.35f, -u * 0.02f, u * 0.105f, isBlinking, isHappy, false, Color.WHITE)
        } else {
            val lx = mascotLookX * u * 0.035f
            val ly = mascotLookY * u * 0.03f
            for (dir in intArrayOf(-1, 1)) {
                val ex = dir * u * 0.35f + lx
                val ey = -u * 0.02f + ly
                mascotPaint.color = Color.WHITE
                canvas.drawCircle(ex, ey, u * 0.095f, mascotPaint)
                mascotPaint.color = Color.parseColor("#111827")
                canvas.drawCircle(ex + lx * 0.4f, ey + ly * 0.4f, u * 0.055f, mascotPaint)
                mascotPaint.color = Color.WHITE
                canvas.drawCircle(ex - u * 0.03f, ey - u * 0.03f, u * 0.03f, mascotPaint)
            }
        }

        mascotPaint.color = blush
        canvas.drawOval(RectF(-u * 0.68f, u * 0.12f, -u * 0.40f, u * 0.28f), mascotPaint)
        canvas.drawOval(RectF(u * 0.40f, u * 0.12f, u * 0.68f, u * 0.28f), mascotPaint)

        mascotPaint.color = dark
        canvas.drawOval(RectF(-u * 0.10f, u * 0.08f, u * 0.10f, u * 0.20f), mascotPaint)
        mascotStroke.color = dark
        mascotStroke.strokeWidth = u * 0.042f
        mascotRect.set(-u * 0.16f, u * 0.15f, 0f, u * 0.30f)
        canvas.drawArc(mascotRect, 15f, 150f, false, mascotStroke)
        mascotRect.set(0f, u * 0.15f, u * 0.16f, u * 0.30f)
        canvas.drawArc(mascotRect, 15f, 150f, false, mascotStroke)

        mascotPaint.color = Color.parseColor("#22C55E")
        canvas.save()
        canvas.translate(-u * 0.38f, -u * 0.64f)
        canvas.rotate(-28f + sin(timeSec * 2.5f) * 6f)
        mascotRect.set(-u * 0.22f, -u * 0.09f, u * 0.22f, u * 0.09f)
        canvas.drawOval(mascotRect, mascotPaint)
        canvas.restore()
    }

    private fun drawCuteFox(canvas: Canvas, u: Float, isBlinking: Boolean, isHappy: Boolean, isStarry: Boolean) {
        val orange = Color.parseColor("#F97316")
        val cream = Color.parseColor("#FFF7ED")
        val darkEar = Color.parseColor("#431407")
        val blush = Color.argb(if (isHappy) 190 else 135, 251, 113, 133)

        // Big fluffy maple-fox tail with snow-cream tip swishing happily!
        val tailSwing = sin(timeSec * (if (isHappy) 10f else 3.4f)) * 14f
        canvas.save()
        canvas.translate(u * 0.56f, u * 0.52f)
        canvas.rotate(24f + tailSwing)
        mascotPaint.color = orange
        mascotRect.set(-u * 0.15f, -u * 0.68f, u * 0.58f, u * 0.22f)
        canvas.drawOval(mascotRect, mascotPaint)
        mascotPaint.color = cream
        canvas.drawCircle(u * 0.26f, -u * 0.52f, u * 0.21f, mascotPaint)
        canvas.restore()

        // Fox body + fluffy cream chest bib
        mascotPaint.color = orange
        mascotRect.set(-u * 0.58f, u * 0.24f, u * 0.58f, u * 0.90f)
        canvas.drawOval(mascotRect, mascotPaint)
        mascotPaint.color = cream
        mascotPath.reset()
        mascotPath.moveTo(-u * 0.30f, u * 0.32f)
        mascotPath.lineTo(u * 0.30f, u * 0.32f)
        mascotPath.lineTo(0f, u * 0.84f)
        mascotPath.close()
        canvas.drawPath(mascotPath, mascotPaint)

        // Large expressive fox ears with chocolate tips
        mascotStroke.color = darkEar
        mascotStroke.strokeWidth = u * 0.045f
        val earWiggle = sin(timeSec * 3.6f) * 4f
        for (dir in intArrayOf(-1, 1)) {
            canvas.save()
            canvas.rotate(dir * (12f + if (dir == 1) earWiggle else 0f))
            mascotPath.reset()
            mascotPath.moveTo(dir * u * 0.16f, -u * 0.52f)
            mascotPath.lineTo(dir * u * 0.78f, -u * 1.15f)
            mascotPath.lineTo(dir * u * 0.82f, -u * 0.16f)
            mascotPath.close()
            mascotPaint.color = orange
            canvas.drawPath(mascotPath, mascotPaint)
            canvas.drawPath(mascotPath, mascotStroke)

            mascotPath.reset()
            mascotPath.moveTo(dir * u * 0.32f, -u * 0.46f)
            mascotPath.lineTo(dir * u * 0.68f, -u * 0.92f)
            mascotPath.lineTo(dir * u * 0.68f, -u * 0.26f)
            mascotPath.close()
            mascotPaint.color = cream
            canvas.drawPath(mascotPath, mascotPaint)
            canvas.restore()
        }

        // Fox head with cute cheek fluff
        mascotPaint.color = orange
        mascotRect.set(-u * 0.90f, -u * 0.62f, u * 0.90f, u * 0.60f)
        canvas.drawOval(mascotRect, mascotPaint)
        canvas.drawOval(mascotRect, mascotStroke)

        // Twin cream cheek fur swoops meeting at muzzle
        mascotPaint.color = cream
        mascotRect.set(-u * 0.84f, -u * 0.02f, u * 0.06f, u * 0.58f)
        canvas.drawOval(mascotRect, mascotPaint)
        mascotRect.set(-u * 0.06f, -u * 0.02f, u * 0.84f, u * 0.58f)
        canvas.drawOval(mascotRect, mascotPaint)

        // Blush + Eyes
        mascotPaint.color = blush
        canvas.drawOval(RectF(-u * 0.70f, u * 0.08f, -u * 0.40f, u * 0.24f), mascotPaint)
        canvas.drawOval(RectF(u * 0.40f, u * 0.08f, u * 0.70f, u * 0.24f), mascotPaint)
        drawMascotEyes(canvas, u * 0.35f, -u * 0.06f, u * 0.12f, isBlinking, isHappy, isStarry, darkEar)

        // Cute button nose + foxy smile
        mascotPaint.color = darkEar
        canvas.drawOval(RectF(-u * 0.09f, u * 0.04f, u * 0.09f, u * 0.16f), mascotPaint)
        mascotStroke.color = darkEar
        mascotStroke.strokeWidth = u * 0.042f
        mascotRect.set(-u * 0.18f, u * 0.10f, 0f, u * 0.27f)
        canvas.drawArc(mascotRect, 15f, 150f, false, mascotStroke)
        mascotRect.set(0f, u * 0.10f, u * 0.18f, u * 0.27f)
        canvas.drawArc(mascotRect, 15f, 150f, false, mascotStroke)
    }

    private fun drawCuteWhale(canvas: Canvas, u: Float, isBlinking: Boolean, isHappy: Boolean) {
        val bodyCol = Color.parseColor("#38BDF8")
        val bellyCol = Color.parseColor("#E0F2FE")
        val finCol = Color.parseColor("#0284C7")
        val eyeCol = Color.parseColor("#0F172A")

        val spoutScale = if (isHappy) 1.38f else 0.95f
        val spoutPhase = (timeSec * 1.4f) % 1f
        mascotStroke.color = Color.argb(195, 186, 230, 253)
        mascotStroke.strokeWidth = u * 0.055f
        mascotPath.reset()
        mascotPath.moveTo(-u * 0.12f, -u * 0.56f)
        mascotPath.quadTo(-u * 0.18f, -u * (0.98f * spoutScale), -u * 0.44f, -u * (0.86f * spoutScale))
        canvas.drawPath(mascotPath, mascotStroke)
        mascotPath.reset()
        mascotPath.moveTo(-u * 0.12f, -u * 0.56f)
        mascotPath.quadTo(-u * 0.06f, -u * (0.98f * spoutScale), u * 0.20f, -u * (0.86f * spoutScale))
        canvas.drawPath(mascotPath, mascotStroke)
        val dropAlpha = ((1f - spoutPhase) * 220f).toInt().coerceIn(30, 230)
        mascotPaint.color = Color.argb(dropAlpha, 224, 242, 254)
        canvas.drawCircle(-u * 0.48f, -u * (0.88f * spoutScale) - spoutPhase * u * 0.22f, u * 0.06f, mascotPaint)
        canvas.drawCircle(u * 0.24f, -u * (0.88f * spoutScale) - spoutPhase * u * 0.22f, u * 0.06f, mascotPaint)

        val tailFlap = sin(timeSec * (if (isHappy) 9f else 3.2f)) * 12f
        canvas.save()
        canvas.translate(u * 0.88f, u * 0.02f)
        canvas.rotate(tailFlap)
        mascotPaint.color = bodyCol
        mascotPath.reset()
        mascotPath.moveTo(-u * 0.18f, u * 0.08f)
        mascotPath.quadTo(u * 0.22f, u * 0.06f, u * 0.42f, -u * 0.34f)
        mascotPath.quadTo(u * 0.12f, -u * 0.36f, u * 0.05f, -u * 0.12f)
        mascotPath.quadTo(u * 0.18f, -u * 0.06f, u * 0.44f, u * 0.24f)
        mascotPath.quadTo(u * 0.10f, u * 0.32f, -u * 0.18f, u * 0.18f)
        mascotPath.close()
        canvas.drawPath(mascotPath, mascotPaint)
        canvas.restore()

        mascotPaint.color = bodyCol
        mascotRect.set(-u * 1.05f, -u * 0.58f, u * 0.92f, u * 0.56f)
        canvas.drawOval(mascotRect, mascotPaint)

        mascotPaint.color = bellyCol
        mascotRect.set(-u * 0.96f, u * 0.06f, u * 0.42f, u * 0.54f)
        canvas.drawArc(mascotRect, 0f, 180f, true, mascotPaint)

        canvas.save()
        canvas.translate(u * 0.06f, u * 0.22f)
        canvas.rotate(18f + sin(timeSec * 3.6f) * 10f)
        mascotPaint.color = finCol
        mascotRect.set(-u * 0.24f, -u * 0.11f, u * 0.24f, u * 0.14f)
        canvas.drawOval(mascotRect, mascotPaint)
        canvas.restore()

        val ex = -u * 0.54f + mascotLookX * u * 0.04f
        val ey = -u * 0.04f + mascotLookY * u * 0.03f
        if (isHappy) {
            mascotStroke.color = eyeCol
            mascotStroke.strokeWidth = u * 0.055f
            mascotRect.set(ex - u * 0.12f, ey - u * 0.08f, ex + u * 0.12f, ey + u * 0.10f)
            canvas.drawArc(mascotRect, 200f, 140f, false, mascotStroke)
        } else if (isBlinking) {
            mascotStroke.color = eyeCol
            mascotStroke.strokeWidth = u * 0.05f
            canvas.drawLine(ex - u * 0.10f, ey, ex + u * 0.10f, ey, mascotStroke)
        } else {
            mascotPaint.color = eyeCol
            canvas.drawCircle(ex, ey, u * 0.11f, mascotPaint)
            mascotPaint.color = Color.WHITE
            canvas.drawCircle(ex - u * 0.035f, ey - u * 0.035f, u * 0.04f, mascotPaint)
        }

        mascotPaint.color = Color.argb(if (isHappy) 195 else 145, 244, 114, 182)
        canvas.drawOval(RectF(-u * 0.44f, u * 0.06f, -u * 0.20f, u * 0.20f), mascotPaint)

        mascotStroke.color = eyeCol
        mascotStroke.strokeWidth = u * 0.04f
        mascotRect.set(-u * 0.94f, -u * 0.02f, -u * 0.54f, u * 0.24f)
        canvas.drawArc(mascotRect, 15f, 135f, false, mascotStroke)
    }
}
