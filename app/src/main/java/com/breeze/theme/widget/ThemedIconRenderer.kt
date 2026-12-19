package com.breeze.theme.widget

import android.content.Context
import android.graphics.*
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import com.breeze.theme.model.AnimalMascot
import com.breeze.theme.model.BreezePreset
import kotlin.math.min

/**
 * Dynamically renders an app's recognizable native icon fused with the active BreezePreset's
 * visual language:
 * - Cute Pets (5 animals): custom ear/spout silhouette on top + soft pastel frame + paw/heart/leaf corner badge
 * - Sci-Fi Tech (4 themes): dark obsidian cyber chassis + neon gradient bevel + HUD corner brackets + subtle scanlines
 * - Fresh Organic (6 themes): frosted glass gradient squircle + specular water-drop shine + soft accent rim
 */
object ThemedIconRenderer {

    fun renderThemedAppIcon(
        context: Context,
        packageName: String,
        preset: BreezePreset,
        sizePx: Int = 128
    ): Bitmap {
        val pm = context.packageManager
        val rawIcon: Drawable? = runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
        return renderDrawableWithTheme(rawIcon, preset, sizePx)
    }

    fun renderDrawableWithTheme(
        rawIcon: Drawable?,
        preset: BreezePreset,
        sizePx: Int = 128
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = sizePx.toFloat()

        when {
            preset.isCute -> drawCuteAnimalThemedIcon(canvas, rawIcon, preset, s)
            preset.isTech -> drawTechCyberThemedIcon(canvas, rawIcon, preset, s)
            else -> drawFreshGlassThemedIcon(canvas, rawIcon, preset, s)
        }
        return bmp
    }

    // ==================== 1. Cute Pets Series (5 Unique Animal Frames!) ====================

    private fun drawCuteAnimalThemedIcon(
        canvas: Canvas,
        rawIcon: Drawable?,
        preset: BreezePreset,
        s: Float
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Leave generous top headroom so adorable animal ears / whale spout sit proudly on the icon!
        val boxLeft = s * 0.10f
        val boxTop = s * 0.21f
        val boxRight = s * 0.90f
        val boxBottom = s * 0.95f
        val boxRect = RectF(boxLeft, boxTop, boxRight, boxBottom)
        val cornerR = s * 0.24f

        // A. Draw cute animal ears / spout behind & atop the rounded frame
        when (preset.mascot) {
            AnimalMascot.CAT -> drawCatEarsOnIcon(canvas, s, fillPaint, strokePaint)
            AnimalMascot.SHIBA -> drawShibaEarsOnIcon(canvas, s, fillPaint, strokePaint)
            AnimalMascot.BUNNY -> drawBunnyEarsOnIcon(canvas, s, fillPaint, strokePaint)
            AnimalMascot.PANDA -> drawPandaEarsOnIcon(canvas, s, fillPaint, strokePaint)
            AnimalMascot.WHALE -> drawWhaleSpoutOnIcon(canvas, s, fillPaint, strokePaint)
            AnimalMascot.NONE -> Unit
        }

        // B. Soft pastel / starlight frame body
        fillPaint.shader = LinearGradient(
            boxLeft, boxTop, boxRight, boxBottom,
            intArrayOf(preset.bgTop, preset.bgMid),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(boxRect, cornerR, cornerR, fillPaint)
        fillPaint.shader = null

        // C. Crisp recognizable original app icon nested cleanly inside
        val pad = s * 0.085f
        val innerRect = RectF(boxLeft + pad, boxTop + pad, boxRight - pad, boxBottom - pad)
        drawClippedAppLogo(canvas, rawIcon, innerRect, cornerR * 0.72f, boostTech = false)

        // D. Soft theme-colored outline border
        val borderColor = when (preset.mascot) {
            AnimalMascot.CAT -> Color.parseColor("#F472B6")
            AnimalMascot.SHIBA -> Color.parseColor("#F59E0B")
            AnimalMascot.BUNNY -> Color.parseColor("#EC4899")
            AnimalMascot.PANDA -> Color.parseColor("#24292F")
            AnimalMascot.WHALE -> Color.parseColor("#38BDF8")
            AnimalMascot.NONE -> preset.accentColor
        }
        strokePaint.color = borderColor
        strokePaint.strokeWidth = s * 0.036f
        canvas.drawRoundRect(boxRect, cornerR, cornerR, strokePaint)

        // E. Signature corner mini-charm (paw / heart / bamboo leaf / sparkle bubble)
        val bx = boxRight - s * 0.06f
        val by = boxBottom - s * 0.06f
        val br = s * 0.12f
        fillPaint.color = if (preset.isDark) Color.parseColor("#0F2747") else Color.WHITE
        canvas.drawCircle(bx, by, br, fillPaint)
        strokePaint.color = borderColor
        strokePaint.strokeWidth = s * 0.020f
        canvas.drawCircle(bx, by, br, strokePaint)

        when (preset.mascot) {
            AnimalMascot.CAT, AnimalMascot.SHIBA -> {
                fillPaint.color = borderColor
                canvas.drawOval(RectF(bx - br * 0.44f, by - br * 0.08f, bx + br * 0.44f, by + br * 0.54f), fillPaint)
                canvas.drawCircle(bx - br * 0.44f, by - br * 0.24f, br * 0.18f, fillPaint)
                canvas.drawCircle(bx - br * 0.15f, by - br * 0.44f, br * 0.19f, fillPaint)
                canvas.drawCircle(bx + br * 0.15f, by - br * 0.44f, br * 0.19f, fillPaint)
                canvas.drawCircle(bx + br * 0.44f, by - br * 0.24f, br * 0.18f, fillPaint)
            }
            AnimalMascot.BUNNY -> {
                drawTinyHeart(canvas, bx, by + br * 0.05f, br * 0.62f, Color.parseColor("#EC4899"), fillPaint)
            }
            AnimalMascot.PANDA -> {
                canvas.save()
                canvas.translate(bx, by)
                canvas.rotate(-32f)
                fillPaint.color = Color.parseColor("#22C55E")
                canvas.drawOval(RectF(-br * 0.55f, -br * 0.26f, br * 0.55f, br * 0.26f), fillPaint)
                canvas.restore()
            }
            AnimalMascot.WHALE -> {
                fillPaint.color = Color.parseColor("#7DD3FC")
                canvas.drawCircle(bx, by, br * 0.48f, fillPaint)
                fillPaint.color = Color.WHITE
                canvas.drawCircle(bx - br * 0.16f, by - br * 0.16f, br * 0.16f, fillPaint)
            }
            AnimalMascot.NONE -> Unit
        }
    }

    private fun drawCatEarsOnIcon(canvas: Canvas, s: Float, fill: Paint, stroke: Paint) {
        val outer = Color.parseColor("#FFF4EA")
        val inner = Color.parseColor("#F9A8D4")
        val line = Color.parseColor("#F472B6")
        val path = Path()
        stroke.color = line
        stroke.strokeWidth = s * 0.032f

        for (isRight in booleanArrayOf(false, true)) {
            val baseX1 = if (isRight) s * 0.84f else s * 0.16f
            val baseX2 = if (isRight) s * 0.58f else s * 0.42f
            val tipX = if (isRight) s * 0.80f else s * 0.20f
            path.reset()
            path.moveTo(baseX1, s * 0.34f)
            path.lineTo(tipX, s * 0.04f)
            path.lineTo(baseX2, s * 0.25f)
            path.close()
            fill.color = outer
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)

            path.reset()
            val ix1 = if (isRight) s * 0.78f else s * 0.22f
            val ix2 = if (isRight) s * 0.64f else s * 0.36f
            val itip = if (isRight) s * 0.76f else s * 0.24f
            path.moveTo(ix1, s * 0.28f)
            path.lineTo(itip, s * 0.11f)
            path.lineTo(ix2, s * 0.24f)
            path.close()
            fill.color = inner
            canvas.drawPath(path, fill)
        }
    }

    private fun drawShibaEarsOnIcon(canvas: Canvas, s: Float, fill: Paint, stroke: Paint) {
        val fur = Color.parseColor("#F59E3D")
        val inner = Color.parseColor("#FFF8EB")
        val line = Color.parseColor("#D97706")
        val path = Path()
        stroke.color = line
        stroke.strokeWidth = s * 0.032f

        for (isRight in booleanArrayOf(false, true)) {
            val baseX1 = if (isRight) s * 0.86f else s * 0.14f
            val baseX2 = if (isRight) s * 0.58f else s * 0.42f
            val tipX = if (isRight) s * 0.82f else s * 0.18f
            path.reset()
            path.moveTo(baseX1, s * 0.35f)
            path.lineTo(tipX, s * 0.04f)
            path.lineTo(baseX2, s * 0.25f)
            path.close()
            fill.color = fur
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)

            path.reset()
            val ix1 = if (isRight) s * 0.79f else s * 0.21f
            val ix2 = if (isRight) s * 0.65f else s * 0.35f
            val itip = if (isRight) s * 0.77f else s * 0.23f
            path.moveTo(ix1, s * 0.28f)
            path.lineTo(itip, s * 0.12f)
            path.lineTo(ix2, s * 0.24f)
            path.close()
            fill.color = inner
            canvas.drawPath(path, fill)
        }
    }

    private fun drawBunnyEarsOnIcon(canvas: Canvas, s: Float, fill: Paint, stroke: Paint) {
        val fur = Color.parseColor("#FFFDFD")
        val inner = Color.parseColor("#F9A8D4")
        val line = Color.parseColor("#EC4899")
        stroke.color = line
        stroke.strokeWidth = s * 0.030f

        // Left straight ear + right playfully tilted ear
        val ears = arrayOf(
            floatArrayOf(s * 0.31f, s * 0.24f, -10f),
            floatArrayOf(s * 0.69f, s * 0.24f, 16f)
        )
        for (e in ears) {
            canvas.save()
            canvas.translate(e[0], e[1])
            canvas.rotate(e[2])
            val outerR = RectF(-s * 0.105f, -s * 0.24f, s * 0.105f, s * 0.12f)
            fill.color = fur
            canvas.drawOval(outerR, fill)
            canvas.drawOval(outerR, stroke)
            val innerR = RectF(-s * 0.052f, -s * 0.18f, s * 0.052f, s * 0.04f)
            fill.color = inner
            canvas.drawOval(innerR, fill)
            canvas.restore()
        }
    }

    private fun drawPandaEarsOnIcon(canvas: Canvas, s: Float, fill: Paint, stroke: Paint) {
        fill.color = Color.parseColor("#24292F")
        canvas.drawCircle(s * 0.23f, s * 0.21f, s * 0.14f, fill)
        canvas.drawCircle(s * 0.77f, s * 0.21f, s * 0.14f, fill)
        // Subtle glossy sheen on round panda ears
        fill.color = Color.argb(65, 255, 255, 255)
        canvas.drawCircle(s * 0.19f, s * 0.17f, s * 0.04f, fill)
        canvas.drawCircle(s * 0.73f, s * 0.17f, s * 0.04f, fill)
    }

    private fun drawWhaleSpoutOnIcon(canvas: Canvas, s: Float, fill: Paint, stroke: Paint) {
        stroke.color = Color.parseColor("#7DD3FC")
        stroke.strokeWidth = s * 0.038f
        val p = Path()
        p.moveTo(s * 0.50f, s * 0.22f)
        p.quadTo(s * 0.46f, s * 0.03f, s * 0.30f, s * 0.10f)
        canvas.drawPath(p, stroke)
        p.reset()
        p.moveTo(s * 0.50f, s * 0.22f)
        p.quadTo(s * 0.54f, s * 0.03f, s * 0.70f, s * 0.10f)
        canvas.drawPath(p, stroke)
        fill.color = Color.parseColor("#BAE6FD")
        canvas.drawCircle(s * 0.27f, s * 0.12f, s * 0.036f, fill)
        canvas.drawCircle(s * 0.73f, s * 0.12f, s * 0.036f, fill)
    }

    // ==================== 2. Sci-Fi Tech Series (Cyber HUD Chassis) ====================

    private fun drawTechCyberThemedIcon(
        canvas: Canvas,
        rawIcon: Drawable?,
        preset: BreezePreset,
        s: Float
    ) {
        val pad = s * 0.07f
        val boxRect = RectF(pad, pad, s - pad, s - pad)
        val cornerR = s * 0.22f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Dark or Holo-Silver cyber chassis background
        fill.shader = LinearGradient(
            0f, 0f, s, s,
            intArrayOf(preset.bgTop, preset.bgMid, preset.bgBottom),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(boxRect, cornerR, cornerR, fill)
        fill.shader = null

        // Subtle cyber micro-grid lines clipped inside chassis
        canvas.save()
        val clipPath = Path().apply { addRoundRect(boxRect, cornerR, cornerR, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        stroke.color = Color.argb(36, Color.red(preset.accentColor), Color.green(preset.accentColor), Color.blue(preset.accentColor))
        stroke.strokeWidth = s * 0.012f
        val step = s * 0.18f
        var x = step
        while (x < s) {
            canvas.drawLine(x, 0f, x, s, stroke)
            canvas.drawLine(0f, x, s, x, stroke)
            x += step
        }
        canvas.restore()

        // Crisp original app icon nested cleanly inside
        val innerPad = s * 0.17f
        val innerRect = RectF(innerPad, innerPad, s - innerPad, s - innerPad)
        drawClippedAppLogo(canvas, rawIcon, innerRect, s * 0.16f, boostTech = true)

        // Glowing dual-tone neon gradient rim
        stroke.shader = LinearGradient(
            0f, 0f, s, s,
            intArrayOf(preset.accentColor, preset.secondaryAccent),
            null,
            Shader.TileMode.CLAMP
        )
        stroke.strokeWidth = s * 0.036f
        canvas.drawRoundRect(boxRect, cornerR, cornerR, stroke)
        stroke.shader = null

        // Crisp glowing HUD corner reticle ticks
        stroke.color = if (preset.isDark) Color.WHITE else preset.accentColor
        stroke.strokeWidth = s * 0.024f
        val tLen = s * 0.11f
        val inset = s * 0.045f
        // Top-left & Bottom-right corner energy accents
        canvas.drawLine(inset, inset + tLen, inset, inset + s * 0.04f, stroke)
        canvas.drawLine(inset + s * 0.04f, inset, inset + tLen, inset, stroke)
        canvas.drawLine(s - inset, s - inset - tLen, s - inset, s - inset - s * 0.04f, stroke)
        canvas.drawLine(s - inset - s * 0.04f, s - inset, s - inset - tLen, s - inset, stroke)
    }

    // ==================== 3. Fresh Organic Series (Frosted Dew Glass) ====================

    private fun drawFreshGlassThemedIcon(
        canvas: Canvas,
        rawIcon: Drawable?,
        preset: BreezePreset,
        s: Float
    ) {
        val pad = s * 0.07f
        val boxRect = RectF(pad, pad, s - pad, s - pad)
        val cornerR = s * 0.28f
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // Translucent frosted pastel gradient squircle
        fill.shader = LinearGradient(
            0f, 0f, s * 0.85f, s,
            intArrayOf(preset.bgTop, preset.bgMid, preset.bgBottom),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(boxRect, cornerR, cornerR, fill)
        fill.shader = null

        // Subtle luminous aurora glow orb in top-left corner
        val glow = preset.accentColor
        fill.shader = RadialGradient(
            s * 0.25f, s * 0.22f, s * 0.55f,
            intArrayOf(Color.argb(65, Color.red(glow), Color.green(glow), Color.blue(glow)), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(boxRect, cornerR, cornerR, fill)
        fill.shader = null

        // Crisp original app logo nested inside frosted capsule
        val innerPad = s * 0.175f
        val innerRect = RectF(innerPad, innerPad, s - innerPad, s - innerPad)
        drawClippedAppLogo(canvas, rawIcon, innerRect, s * 0.18f, boostTech = false)

        // Frosted white glass rim + specular highlight dot
        stroke.shader = LinearGradient(
            0f, 0f, s, s,
            intArrayOf(
                Color.argb(235, 255, 255, 255),
                Color.argb(150, Color.red(glow), Color.green(glow), Color.blue(glow))
            ),
            null,
            Shader.TileMode.CLAMP
        )
        stroke.strokeWidth = s * 0.036f
        canvas.drawRoundRect(boxRect, cornerR, cornerR, stroke)
        stroke.shader = null

        fill.color = Color.argb(180, 255, 255, 255)
        canvas.drawCircle(s * 0.24f, s * 0.19f, s * 0.038f, fill)
    }

    // ==================== Shared App Logo Extraction & Clipping ====================

    private fun drawClippedAppLogo(
        canvas: Canvas,
        rawIcon: Drawable?,
        dest: RectF,
        cornerRadius: Float,
        boostTech: Boolean
    ) {
        if (rawIcon == null) return
        val w = dest.width().toInt().coerceAtLeast(1)
        val h = dest.height().toInt().coerceAtLeast(1)

        // Render drawable cleanly onto a temporary bitmap (handles AdaptiveIconDrawable safely!)
        val iconBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val ic = Canvas(iconBmp)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && rawIcon is AdaptiveIconDrawable) {
            // Zoom slightly into adaptive icon to trim outer launcher safe-zone padding cleanly
            val extra = (min(w, h) * 0.14f).toInt()
            rawIcon.setBounds(-extra, -extra, w + extra, h + extra)
            rawIcon.draw(ic)
        } else {
            rawIcon.setBounds(0, 0, w, h)
            rawIcon.draw(ic)
        }

        val save = canvas.save()
        val clip = Path().apply { addRoundRect(dest, cornerRadius, cornerRadius, Path.Direction.CW) }
        canvas.clipPath(clip)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (boostTech) {
            // Subtle crispness/saturation pop so icons look futuristic on dark cyber glass
            val cm = ColorMatrix().apply { setSaturation(1.16f) }
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(iconBmp, null, dest, paint)
        canvas.restoreToCount(save)
        iconBmp.recycle()
    }

    private fun drawTinyHeart(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, paint: Paint) {
        val path = Path()
        path.moveTo(x, y + r * 0.78f)
        path.cubicTo(x - r * 1.25f, y + r * 0.08f, x - r * 1.05f, y - r * 0.85f, x, y - r * 0.25f)
        path.cubicTo(x + r * 1.05f, y - r * 0.85f, x + r * 1.25f, y + r * 0.08f, x, y + r * 0.78f)
        path.close()
        paint.color = color
        canvas.drawPath(path, paint)
    }
}
