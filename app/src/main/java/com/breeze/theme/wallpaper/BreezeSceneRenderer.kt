package com.breeze.theme.wallpaper

import android.graphics.*
import com.breeze.theme.model.BreezeSettings
import com.breeze.theme.model.ParticleStyle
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

/**
 * 120Hz interactive physics renderer supporting both Fresh Organic themes and Sci-Fi Tech themes:
 * - Liquid aurora orbs + gossamer waves (Fresh)
 * - 3D perspective cyber grid + radar rings + neural constellation beams to fingertip (Tech)
 * - Water ripples / Sci-Fi segmented HUD lock-on shockwaves + double-tap super pulse
 */
class BreezeSceneRenderer(initialSettings: BreezeSettings) {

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

    private var touchActive = false
    private var touchX = 0f
    private var touchY = 0f
    private var lastTapAt = 0L
    private var lastTrailSpawnAt = 0L

    private val particles = ArrayList<AmbientParticle>()
    private val ripples = ArrayList<TouchRipple>()
    private val bursts = ArrayList<BurstParticle>()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val wavePath = Path()
    private val shapePath = Path()
    private val arcRect = RectF()

    fun resize(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val firstInit = (width == 0 || height == 0)
        width = w
        height = h
        if (firstInit || particles.isEmpty()) {
            particles.clear()
            syncParticleCount()
        }
    }

    fun setTilt(gx: Float, gy: Float) {
        targetTiltX = (-gx / 6.5f).coerceIn(-1f, 1f)
        targetTiltY = ((gy - 5.5f) / 6.5f).coerceIn(-1f, 1f)
    }

    fun setPageOffset(xOffset: Float) {
        pageOffset = xOffset.coerceIn(0f, 1f)
    }

    fun triggerPulseAt(x: Float, y: Float, superPulse: Boolean = false) {
        if (width <= 0 || height <= 0) return
        if (settings.enableTouchRipples && ripples.size < 12) {
            ripples.add(
                TouchRipple(
                    x = x,
                    y = y,
                    maxAge = if (superPulse) 1.45f else 1.15f,
                    maxRadius = min(width, height) * (if (superPulse) 0.72f else 0.44f),
                    isSuper = superPulse
                )
            )
        }
        if (settings.enableFingerParticles) {
            spawnBurst(x, y, count = if (superPulse) 18 else 9, speedScale = if (superPulse) 1.45f else 1.0f)
        }
    }

    fun onTouchDown(x: Float, y: Float) {
        touchActive = true
        touchX = x
        touchY = y
        val now = System.currentTimeMillis()
        val isDoubleTap = (now - lastTapAt) in 60L..340L
        lastTapAt = now
        triggerPulseAt(x, y, superPulse = isDoubleTap)
    }

    fun onTouchMove(x: Float, y: Float) {
        touchActive = true
        touchX = x
        touchY = y
        val now = System.currentTimeMillis()
        if (settings.enableFingerParticles && now - lastTrailSpawnAt >= 32L) {
            lastTrailSpawnAt = now
            spawnBurst(x, y, count = 2, speedScale = 0.58f)
        }
    }

    fun onTouchUp() {
        touchActive = false
    }

    private fun spawnBurst(x: Float, y: Float, count: Int, speedScale: Float) {
        if (bursts.size > 110) return
        for (i in 0 until count) {
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = (85f + Random.nextFloat() * 220f) * speedScale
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
        val vy = when (style) {
            ParticleStyle.DATA_STREAM -> 140f + Random.nextFloat() * 220f
            ParticleStyle.NEURAL_NET -> (Random.nextFloat() - 0.5f) * 44f
            ParticleStyle.PETALS, ParticleStyle.LEAVES -> 28f + Random.nextFloat() * 55f
            else -> -(22f + Random.nextFloat() * 48f)
        }
        val vx = when (style) {
            ParticleStyle.DATA_STREAM -> 0f
            ParticleStyle.NEURAL_NET -> (Random.nextFloat() - 0.5f) * 44f
            else -> (Random.nextFloat() - 0.5f) * 28f
        }
        val y = when {
            randomY -> Random.nextFloat() * height
            style == ParticleStyle.NEURAL_NET -> Random.nextFloat() * height
            isFalling -> -40f
            else -> height + 40f
        }
        return AmbientParticle(
            x = Random.nextFloat() * width,
            y = y,
            vx = vx,
            vy = vy,
            radius = when (style) {
                ParticleStyle.NEURAL_NET -> 3.5f + Random.nextFloat() * 4.5f
                ParticleStyle.DATA_STREAM -> 2.5f + Random.nextFloat() * 3.5f
                ParticleStyle.HEX_NODES -> 10f + Random.nextFloat() * 18f
                else -> 7f + Random.nextFloat() * 17f
            },
            alpha = 0.35f + Random.nextFloat() * 0.58f,
            phase = Random.nextFloat() * 6.28f,
            rotation = Random.nextFloat() * 360f,
            rotSpeed = (Random.nextFloat() - 0.5f) * 65f,
            depth = 0.45f + Random.nextFloat() * 0.85f
        )
    }

    fun stepAndDraw(canvas: Canvas, dtSecRaw: Float) {
        if (width <= 0 || height <= 0) return
        val dt = dtSecRaw.coerceIn(0.004f, 0.05f)
        val speed = settings.animationSpeed
        timeSec += dt * speed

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

        // 1. Base Gradient
        bgPaint.shader = LinearGradient(
            0f, 0f, width * 0.35f, height.toFloat(),
            intArrayOf(p.bgTop, p.bgMid, p.bgBottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Breathing Aurora Orbs
        drawAuroraOrbs(canvas, p.orbColors, parallaxX, parallaxY)

        // 3. Tech Perspective Cyber Grid + Radar Rings (for Tech themes) OR Wave Ribbons
        if (p.isTech && settings.enableWaveRibbons) {
            drawTechPerspectiveGrid(canvas, p.accentColor, p.secondaryAccent, parallaxX, parallaxY)
        } else if (settings.enableWaveRibbons) {
            drawWaveRibbons(canvas, p.waveColor, parallaxX, parallaxY)
        }

        // 4. Ambient Particles (+ Neural Network Laser Links & Fingertip Energy Beams!)
        updateAndDrawParticles(canvas, dt * speed, parallaxX, parallaxY)

        // 5. Touch Water Ripples OR Sci-Fi Segmented HUD Lock-On Shockwaves
        updateAndDrawRipples(canvas, dt)

        // 6. Fingertip Burst / Trail Particles
        updateAndDrawBursts(canvas, dt)
    }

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

        // Perspective radiating floor lines
        gridPaint.strokeWidth = 1.6f
        gridPaint.color = Color.argb(46, r, g, b)
        val cols = 10
        for (i in -cols..cols) {
            val bottomX = vanishX + i * (width * 0.16f)
            canvas.drawLine(vanishX + i * 14f, horizonY, bottomX, height.toFloat(), gridPaint)
        }

        // Moving horizontal scan depth lines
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

        // Subtle pulsing holographic radar rings in upper center
        val cx = width * 0.5f + px * 0.35f
        val cy = height * 0.36f + py * 0.35f
        val baseR = min(width, height) * 0.28f
        val pulseR = baseR * (0.4f + ((timeSec * 0.28f) % 1f) * 0.9f)
        val pulseAlpha = ((1f - ((timeSec * 0.28f) % 1f)) * 55f).toInt().coerceIn(0, 60)
        gridPaint.strokeWidth = 2.2f
        gridPaint.color = Color.argb(pulseAlpha, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
        canvas.drawCircle(cx, cy, pulseR, gridPaint)

        // Rotating segmented arc ring
        arcRect.set(cx - baseR, cy - baseR, cx + baseR, cy + baseR)
        gridPaint.strokeWidth = 2f
        gridPaint.color = Color.argb(38, r, g, b)
        val angle = (timeSec * 22f) % 360f
        canvas.drawArc(arcRect, angle, 75f, false, gridPaint)
        canvas.drawArc(arcRect, angle + 180f, 75f, false, gridPaint)
    }

    private fun drawWaveRibbons(canvas: Canvas, baseWaveColor: Int, px: Float, py: Float) {
        for (layer in 0 until 2) {
            wavePath.reset()
            val baseY = height * (0.76f + layer * 0.08f) + py * (0.35f + layer * 0.25f)
            val amp = height * (0.032f - layer * 0.008f)
            val freq = (2.2f + layer * 0.9f) * PI.toFloat() / width
            val phase = timeSec * (0.85f + layer * 0.35f) + layer * 2.1f + px * 0.004f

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

            val alphaMul = if (layer == 0) 0.55f else 0.85f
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

        val drawXs = FloatArray(particles.size)
        val drawYs = FloatArray(particles.size)

        for (i in particles.indices) {
            val pt = particles[i]
            val sway = if (style == ParticleStyle.DATA_STREAM || style == ParticleStyle.NEURAL_NET) 0f
            else sin(timeSec * 1.4f + pt.phase) * 26f

            pt.x += (pt.vx + sway) * dt
            pt.y += pt.vy * dt
            pt.rotation += pt.rotSpeed * dt

            // Interactive touch physics: Neural Net attracts gently toward finger, others fluidly part around finger!
            if (touchActive) {
                val dx = pt.x - touchX
                val dy = pt.y - touchY
                val distSq = dx * dx + dy * dy
                val range = 300f
                if (distSq in 1f..(range * range)) {
                    val dist = sqrt(distSq)
                    val factor = (range - dist) / range
                    if (style == ParticleStyle.NEURAL_NET && dist > 65f) {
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
            } else {
                if (isFalling && pt.y > height + 60f) {
                    particles[i] = randomParticle(randomY = false)
                } else if (!isFalling && pt.y < -60f) {
                    particles[i] = randomParticle(randomY = false)
                }
                if (pt.x < -50f) pt.x = width + 40f
                if (pt.x > width + 50f) pt.x = -40f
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
                // Snap bright energy beam directly to active fingertip!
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
            drawStyledParticle(canvas, style, drawXs[i], drawYs[i], pt.radius * pt.depth, pt.rotation, alphaInt, baseCol, accentCol)
        }
    }

    private fun updateAndDrawRipples(canvas: Canvas, dt: Float) {
        val accent = settings.preset.accentColor
        val secondary = settings.preset.secondaryAccent
        val isTech = settings.preset.isTech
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
                // Sci-Fi Rotating Segmented HUD Lock-On Shockwave!
                strokePaint.strokeWidth = (1f - t) * 5.5f + 1.5f
                strokePaint.color = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
                arcRect.set(r.x - rad, r.y - rad, r.x + rad, r.y + rad)
                val rot = t * 140f
                for (seg in 0 until 4) {
                    canvas.drawArc(arcRect, rot + seg * 90f, 52f, false, strokePaint)
                }

                // Inner secondary neon pulse ring
                val innerRad = (rad * 0.66f).coerceAtLeast(10f)
                strokePaint.strokeWidth = (1f - t) * 3.5f + 1f
                strokePaint.color = Color.argb((alpha * 0.9f).toInt(), Color.red(secondary), Color.green(secondary), Color.blue(secondary))
                canvas.drawCircle(r.x, r.y, innerRad, strokePaint)

                // Crisp central lock-on reticle cross ticks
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
                // Organic Translucent Glass Water Ripple
                strokePaint.strokeWidth = (1f - t) * 7f + 1.5f
                strokePaint.color = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
                canvas.drawCircle(r.x, r.y, rad, strokePaint)

                val innerRad = (rad * 0.72f).coerceAtLeast(8f)
                strokePaint.strokeWidth = (1f - t) * 4f + 1f
                strokePaint.color = Color.argb((alpha * 0.85f).toInt(), 255, 255, 255)
                canvas.drawCircle(r.x, r.y, innerRad, strokePaint)
            }
        }
    }

    private fun updateAndDrawBursts(canvas: Canvas, dt: Float) {
        val style = settings.particleStyle
        val baseCol = settings.preset.particleColor
        val accentCol = settings.preset.accentColor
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
            b.vy = b.vy * drag + (if (settings.preset.isTech) 0f else 45f * dt)
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.rotation += b.rotSpeed * dt

            val life = 1f - (b.age / b.maxAge)
            val alpha = (life * life * 240f).toInt().coerceIn(0, 255)
            val burstStyle = if (style == ParticleStyle.DATA_STREAM) ParticleStyle.SPARKLES else style
            drawStyledParticle(canvas, burstStyle, b.x, b.y, b.radius * (0.4f + 0.6f * life), b.rotation, alpha, baseCol, accentCol)
        }
    }

    private fun drawStyledParticle(
        canvas: Canvas,
        style: ParticleStyle,
        x: Float,
        y: Float,
        radius: Float,
        rotation: Float,
        alpha: Int,
        baseColor: Int,
        accentColor: Int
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
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation * 0.25f)
                shapePath.reset()
                val r = radius * 1.15f
                val inner = r * 0.26f
                shapePath.moveTo(0f, -r)
                shapePath.quadTo(inner, -inner, r, 0f)
                shapePath.quadTo(inner, inner, 0f, r)
                shapePath.quadTo(-inner, inner, -r, 0f)
                shapePath.quadTo(-inner, -inner, 0f, -r)
                shapePath.close()
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                canvas.drawPath(shapePath, particlePaint)
                canvas.restore()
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

            ParticleStyle.NEURAL_NET -> {
                // Soft outer neon halo + crisp bright core node
                particlePaint.style = Paint.Style.FILL
                particlePaint.color = Color.argb((alpha * 0.35f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                canvas.drawCircle(x, y, radius * 2.2f, particlePaint)
                particlePaint.color = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                canvas.drawCircle(x, y, radius, particlePaint)
            }

            ParticleStyle.DATA_STREAM -> {
                // Luminous cyber vertical data streak with bright leading node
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
        }
    }
}
