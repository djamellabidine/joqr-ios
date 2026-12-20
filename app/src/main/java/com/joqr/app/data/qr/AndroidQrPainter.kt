// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import com.joqr.app.domain.model.EyeStyle
import com.joqr.app.domain.model.FrameConfig
import com.joqr.app.domain.model.FrameStyle
import com.joqr.app.domain.model.GradientType
import com.joqr.app.domain.model.LogoBackgroundMode
import com.joqr.app.domain.model.LogoShape
import com.joqr.app.domain.model.ModuleShape
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun Canvas.drawStyledQr(spec: QrDrawSpec, geometry: QrGeometry) {
    val style = spec.style
    if (!style.transparentBackground) {
        drawRect(0f, 0f, geometry.canvasSize, geometry.canvasSize, Paint().apply {
            color = style.backgroundColor.toInt()
        })
    }

    val g = style.foregroundGradient
    val cx = geometry.qrCenterX
    val cy = geometry.qrCenterY
    val gradColors = if (g.midColor != null) {
        intArrayOf(g.startColor.toInt(), g.midColor.toInt(), g.endColor.toInt())
    } else {
        intArrayOf(g.startColor.toInt(), g.endColor.toInt())
    }
    val gradPositions = if (g.midColor != null) floatArrayOf(0f, 0.5f, 1f) else floatArrayOf(0f, 1f)

    val moduleShader: Shader? = when (g.type) {
        GradientType.NONE -> null
        GradientType.LINEAR -> {
            val angle = Math.toRadians(g.angleDegrees.toDouble())
            val dx = (cos(angle) * geometry.qrSize / 2f).toFloat()
            val dy = (sin(angle) * geometry.qrSize / 2f).toFloat()
            LinearGradient(cx - dx, cy - dy, cx + dx, cy + dy, gradColors, gradPositions, Shader.TileMode.CLAMP)
        }
        GradientType.RADIAL -> RadialGradient(
            cx, cy, geometry.qrSize * 0.72f,
            gradColors, gradPositions, Shader.TileMode.CLAMP
        )
        GradientType.SWEEP -> {
            val sweepColors = if (g.midColor != null) {
                intArrayOf(g.startColor.toInt(), g.midColor.toInt(), g.endColor.toInt(), g.startColor.toInt())
            } else {
                intArrayOf(g.startColor.toInt(), g.endColor.toInt(), g.startColor.toInt())
            }
            val sweepPos = if (g.midColor != null) floatArrayOf(0f, 0.33f, 0.66f, 1f) else floatArrayOf(0f, 0.5f, 1f)
            SweepGradient(cx, cy, sweepColors, sweepPos)
        }
    }

    val modulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = style.foregroundColor.toInt()
        shader = moduleShader
    }
    val eyeOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (style.eyeOuterColor ?: style.foregroundColor).toInt()
        if (style.eyeOuterColor == null) shader = moduleShader
    }
    val eyeInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (style.eyeInnerColor ?: style.foregroundColor).toInt()
        if (style.eyeInnerColor == null) shader = moduleShader
    }

    val logoBounds = if (style.logo.enabled) geometry.logoBounds(style.logo.sizeFraction) else null
    val scaledPadding = if (logoBounds != null) geometry.scaledLogoPadding(style.logo.paddingPx) else 0f
    val logoPaddingModules = if (logoBounds != null && scaledPadding > 0f) {
        scaledPadding / geometry.moduleSize
    } else 0f

    fun isLiquidActive(c: Int, r: Int): Boolean {
        if (!geometry.isDataModule(c, r)) return false
        return logoBounds == null || !geometry.isUnderLogo(c, r, logoBounds, logoPaddingModules)
    }

    for (row in 0 until geometry.dimension) {
        for (col in 0 until geometry.dimension) {
            if (!isLiquidActive(col, row)) continue
            val left = geometry.moduleLeft(col)
            val top = geometry.moduleTop(row)
            val s = geometry.moduleSize
            when (style.moduleShape) {
                ModuleShape.SQUARE -> drawRect(RectF(left + s * .04f, top + s * .04f, left + s * .96f, top + s * .96f), modulePaint)
                ModuleShape.ROUNDED -> drawRoundRect(RectF(left + s * .03f, top + s * .03f, left + s * .97f, top + s * .97f), s * .32f, s * .32f, modulePaint)
                ModuleShape.DOTS -> drawCircle(left + s / 2f, top + s / 2f, s * .46f, modulePaint)
                ModuleShape.MICRO_DOTS -> drawCircle(left + s / 2f, top + s / 2f, s * .34f, modulePaint)
                ModuleShape.DIAMOND -> {
                    val p = Path().apply {
                        moveTo(left + s / 2f, top + s * .04f)
                        lineTo(left + s * .96f, top + s / 2f)
                        lineTo(left + s / 2f, top + s * .96f)
                        lineTo(left + s * .04f, top + s / 2f)
                        close()
                    }
                    drawPath(p, modulePaint)
                }
                ModuleShape.CLASSY -> drawRoundRect(RectF(left + s * .08f, top + s * .08f, left + s * .92f, top + s * .92f), s * .22f, s * .22f, modulePaint)
                ModuleShape.LIQUID -> {
                    val up = isLiquidActive(col, row - 1)
                    val down = isLiquidActive(col, row + 1)
                    val lft = isLiquidActive(col - 1, row)
                    val rgt = isLiquidActive(col + 1, row)
                    val r = s * 0.45f
                    val tl = if (up || lft) 0f else r
                    val tr = if (up || rgt) 0f else r
                    val br = if (down || rgt) 0f else r
                    val bl = if (down || lft) 0f else r
                    val radii = floatArrayOf(tl, tl, tr, tr, br, br, bl, bl)
                    val bleed = s * 0.015f
                    val rect = RectF(
                        left - if (lft) bleed else 0f,
                        top - if (up) bleed else 0f,
                        left + s + if (rgt) bleed else 0f,
                        top + s + if (down) bleed else 0f
                    )
                    drawPath(Path().apply { addRoundRect(rect, radii, Path.Direction.CW) }, modulePaint)
                }
            }
        }
    }

    val n = geometry.dimension
    listOf(0 to 0, n - 7 to 0, 0 to n - 7).forEach { (col, row) ->
        drawFinderEye(
            left = geometry.moduleLeft(col),
            top = geometry.moduleTop(row),
            s = geometry.moduleSize,
            eyeStyle = style.eyeStyle,
            outerPaint = eyeOuterPaint,
            innerPaint = eyeInnerPaint
        )
    }

    if (logoBounds != null) {
        val logoBgColor = when (style.logo.backgroundMode) {
            LogoBackgroundMode.ADAPTIVE -> style.backgroundColor.toInt()
            LogoBackgroundMode.WHITE -> Color.WHITE
            LogoBackgroundMode.NONE -> null
        }
        drawLogo(spec, logoBounds, scaledPadding, logoBgColor)
    }

    if (style.frame.style != FrameStyle.NONE) {
        drawFrame(style.frame, style.backgroundColor, geometry)
    }
}

private fun Canvas.drawFinderEye(
    left: Float,
    top: Float,
    s: Float,
    eyeStyle: EyeStyle,
    outerPaint: Paint,
    innerPaint: Paint
) {
    val outerRect = RectF(left, top, left + 7 * s, top + 7 * s)
    val holeRect = RectF(left + s, top + s, left + 6 * s, top + 6 * s)
    val innerRect = RectF(left + 2 * s, top + 2 * s, left + 5 * s, top + 5 * s)

    val ringPath = Path().apply { fillType = Path.FillType.EVEN_ODD }
    val innerPath = Path()

    when (eyeStyle) {
        EyeStyle.SQUARE -> {
            ringPath.addRect(outerRect, Path.Direction.CW)
            ringPath.addRect(holeRect, Path.Direction.CW)
            innerPath.addRect(innerRect, Path.Direction.CW)
        }
        EyeStyle.ROUNDED -> {
            ringPath.addRoundRect(outerRect, 1.8f * s, 1.8f * s, Path.Direction.CW)
            ringPath.addRoundRect(holeRect, 1.1f * s, 1.1f * s, Path.Direction.CW)
            innerPath.addRoundRect(innerRect, 0.8f * s, 0.8f * s, Path.Direction.CW)
        }
        EyeStyle.SQUIRCLE -> {
            ringPath.addRoundRect(outerRect, 2.55f * s, 2.55f * s, Path.Direction.CW)
            ringPath.addRoundRect(holeRect, 1.7f * s, 1.7f * s, Path.Direction.CW)
            innerPath.addRoundRect(innerRect, 1.05f * s, 1.05f * s, Path.Direction.CW)
        }
        EyeStyle.CIRCLE -> {
            val cx = left + 3.5f * s
            val cy = top + 3.5f * s
            ringPath.addCircle(cx, cy, 3.5f * s, Path.Direction.CW)
            ringPath.addCircle(cx, cy, 2.5f * s, Path.Direction.CW)
            innerPath.addCircle(cx, cy, 1.5f * s, Path.Direction.CW)
        }
        EyeStyle.LEAF -> {
            ringPath.addRoundRect(outerRect, leafRadii(2.8f * s, 0.4f * s), Path.Direction.CW)
            ringPath.addRoundRect(holeRect, leafRadii(1.9f * s, 0.25f * s), Path.Direction.CW)
            innerPath.addRoundRect(innerRect, leafRadii(1.2f * s, 0.2f * s), Path.Direction.CW)
        }
        EyeStyle.DOT_RING -> {
            val cx = left + 3.5f * s
            val cy = top + 3.5f * s
            ringPath.addRoundRect(outerRect, 2.1f * s, 2.1f * s, Path.Direction.CW)
            ringPath.addRoundRect(holeRect, 1.4f * s, 1.4f * s, Path.Direction.CW)
            innerPath.addCircle(cx, cy, 1.45f * s, Path.Direction.CW)
        }
    }

    drawPath(ringPath, outerPaint)
    drawPath(innerPath, innerPaint)
}

private fun leafRadii(big: Float, small: Float): FloatArray = floatArrayOf(
    big, big,
    small, small,
    big, big,
    small, small
)

private fun Canvas.drawFrame(frame: FrameConfig, canvasBackgroundColor: Long, geometry: QrGeometry) {
    val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = frame.backgroundColor.toInt() }
    val s = geometry.canvasSize
    val sw = s * 0.020f
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = frame.backgroundColor.toInt()
        style = Paint.Style.STROKE
        strokeWidth = sw
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = QrGeometry.resolveFrameAccentColor(frame.accentColor, frame.backgroundColor).toInt()
    }
    val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = QrGeometry.highContrastColor(frame.backgroundColor).toInt()
    }
    when (frame.style) {
        FrameStyle.NONE -> Unit
        FrameStyle.SIMPLE -> {
            drawRoundRect(RectF(s * 0.14f, s * 0.06f, s * 0.86f, s * 0.94f), s * 0.04f, s * 0.04f, strokePaint)
            drawRect(RectF(s * 0.14f, s * 0.78f, s * 0.86f, s * 0.94f), framePaint)
        }
        FrameStyle.TOP_BUBBLE -> {
            drawRoundRect(RectF(s * 0.22f, s * 0.05f, s * 0.78f, s * 0.18f), s * 0.035f, s * 0.035f, framePaint)
            val tri = Path().apply { moveTo(s * 0.50f, s * 0.23f); lineTo(s * 0.45f, s * 0.18f); lineTo(s * 0.55f, s * 0.18f); close() }
            drawPath(tri, framePaint)
            drawRoundRect(RectF(s * 0.15f, s * 0.25f, s * 0.85f, s * 0.93f), s * 0.04f, s * 0.04f, strokePaint)
        }
        FrameStyle.BOTTOM_BUBBLE -> {
            drawRoundRect(RectF(s * 0.15f, s * 0.06f, s * 0.85f, s * 0.72f), s * 0.04f, s * 0.04f, strokePaint)
            val tri = Path().apply { moveTo(s * 0.50f, s * 0.74f); lineTo(s * 0.45f, s * 0.79f); lineTo(s * 0.55f, s * 0.79f); close() }
            drawPath(tri, framePaint)
            drawRoundRect(RectF(s * 0.20f, s * 0.79f, s * 0.80f, s * 0.93f), s * 0.035f, s * 0.035f, framePaint)
        }
        FrameStyle.PILL_BADGE -> {
            drawRoundRect(RectF(s * 0.15f, s * 0.06f, s * 0.85f, s * 0.72f), s * 0.04f, s * 0.04f, strokePaint)
            drawRoundRect(RectF(s * 0.14f, s * 0.79f, s * 0.86f, s * 0.93f), s * 0.07f, s * 0.07f, framePaint)
            drawCircle(s * 0.22f, s * 0.86f, s * 0.042f, fgPaint)
        }
        FrameStyle.ENVELOPE -> {
            val env = Path().apply {
                moveTo(s * 0.10f, s * 0.52f); lineTo(s * 0.50f, s * 0.64f); lineTo(s * 0.90f, s * 0.52f)
                lineTo(s * 0.90f, s * 0.95f); lineTo(s * 0.10f, s * 0.95f); close()
            }
            drawPath(env, framePaint)
        }
        FrameStyle.SCRIPT_TEXT -> {
            val curve = Path().apply { moveTo(s * 0.20f, s * 0.91f); quadTo(s * 0.50f, s * 0.86f, s * 0.80f, s * 0.91f) }
            drawPath(curve, strokePaint)
        }
        FrameStyle.CURVED_ARROW -> {
            val arrow = Path().apply {
                moveTo(s * 0.17f, s * 0.80f); quadTo(s * 0.05f, s * 0.56f, s * 0.15f, s * 0.31f)
                moveTo(s * 0.09f, s * 0.36f); lineTo(s * 0.15f, s * 0.30f); lineTo(s * 0.19f, s * 0.38f)
            }
            drawPath(arrow, strokePaint)
        }
        FrameStyle.PLAIN_BOTTOM -> {
            drawRoundRect(RectF(s * 0.15f, s * 0.06f, s * 0.85f, s * 0.76f), s * 0.04f, s * 0.04f, strokePaint)
        }
        FrameStyle.SHOPPING_BAG -> {
            val handle = Path().apply { moveTo(s * 0.36f, s * 0.21f); cubicTo(s * 0.36f, s * 0.05f, s * 0.64f, s * 0.05f, s * 0.64f, s * 0.21f) }
            drawPath(handle, strokePaint)
            drawRoundRect(RectF(s * 0.19f, s * 0.20f, s * 0.81f, s * 0.94f), s * 0.04f, s * 0.04f, strokePaint)
            drawRect(RectF(s * 0.19f, s * 0.79f, s * 0.81f, s * 0.94f), framePaint)
        }
        FrameStyle.SPEED_LINES -> {
            drawLine(s * 0.04f, s * 0.28f, s * 0.12f, s * 0.20f, strokePaint)
            drawLine(s * 0.03f, s * 0.50f, s * 0.11f, s * 0.42f, strokePaint)
            drawLine(s * 0.05f, s * 0.72f, s * 0.12f, s * 0.64f, strokePaint)
            drawLine(s * 0.88f, s * 0.26f, s * 0.96f, s * 0.18f, strokePaint)
            drawLine(s * 0.89f, s * 0.50f, s * 0.97f, s * 0.42f, strokePaint)
            drawLine(s * 0.88f, s * 0.74f, s * 0.95f, s * 0.66f, strokePaint)
            drawRoundRect(RectF(s * 0.18f, s * 0.08f, s * 0.82f, s * 0.90f), s * 0.04f, s * 0.04f, strokePaint)
            drawRect(RectF(s * 0.18f, s * 0.75f, s * 0.82f, s * 0.90f), framePaint)
        }
        FrameStyle.TAKEAWAY_BAG -> {
            drawRoundRect(RectF(s * 0.06f, s * 0.56f, s * 0.18f, s * 0.88f), s * 0.02f, s * 0.02f, strokePaint)
            drawRoundRect(RectF(s * 0.045f, s * 0.51f, s * 0.195f, s * 0.56f), s * 0.015f, s * 0.015f, framePaint)
            drawRoundRect(RectF(s * 0.23f, s * 0.20f, s * 0.77f, s * 0.90f), s * 0.03f, s * 0.03f, strokePaint)
            drawRect(RectF(s * 0.23f, s * 0.20f, s * 0.77f, s * 0.27f), framePaint)
            drawRect(RectF(s * 0.23f, s * 0.76f, s * 0.77f, s * 0.90f), framePaint)
        }
        FrameStyle.GIFT_BOX -> {
            drawOval(RectF(s * 0.29f, s * 0.08f, s * 0.49f, s * 0.20f), framePaint)
            drawOval(RectF(s * 0.51f, s * 0.08f, s * 0.71f, s * 0.20f), framePaint)
            drawCircle(s * 0.50f, s * 0.14f, s * 0.034f, accentPaint)
            drawRoundRect(RectF(s * 0.14f, s * 0.21f, s * 0.86f, s * 0.35f), s * 0.03f, s * 0.03f, framePaint)
            drawRoundRect(RectF(s * 0.20f, s * 0.35f, s * 0.80f, s * 0.91f), s * 0.035f, s * 0.035f, strokePaint)
        }
        FrameStyle.COFFEE_CUP -> {
            listOf(0.40f, 0.50f, 0.60f).forEach { sx ->
                val steam = Path().apply {
                    moveTo(s * sx, s * 0.21f)
                    cubicTo(s * (sx - 0.025f), s * 0.16f, s * (sx + 0.025f), s * 0.11f, s * sx, s * 0.06f)
                }
                drawPath(steam, strokePaint)
            }
            drawRoundRect(RectF(s * 0.23f, s * 0.25f, s * 0.77f, s * 0.75f), s * 0.08f, s * 0.08f, strokePaint)
            drawArc(RectF(s * 0.73f, s * 0.34f, s * 0.89f, s * 0.62f), -85f, 170f, false, strokePaint)
            drawRoundRect(RectF(s * 0.16f, s * 0.75f, s * 0.84f, s * 0.81f), s * 0.03f, s * 0.03f, framePaint)
        }
        FrameStyle.DELIVERY_SCOOTER -> {
            drawRoundRect(RectF(s * 0.24f, s * 0.10f, s * 0.76f, s * 0.67f), s * 0.035f, s * 0.035f, strokePaint)
            drawRect(RectF(s * 0.24f, s * 0.55f, s * 0.76f, s * 0.67f), framePaint)
            drawRoundRect(RectF(s * 0.22f, s * 0.71f, s * 0.78f, s * 0.76f), s * 0.025f, s * 0.025f, framePaint)
            drawCircle(s * 0.33f, s * 0.84f, s * 0.065f, framePaint)
            drawCircle(s * 0.67f, s * 0.84f, s * 0.065f, framePaint)
        }
        FrameStyle.CHEF_HAT -> {
            drawCircle(s * 0.37f, s * 0.18f, s * 0.075f, strokePaint)
            drawCircle(s * 0.50f, s * 0.14f, s * 0.085f, strokePaint)
            drawCircle(s * 0.63f, s * 0.18f, s * 0.075f, strokePaint)
            drawRect(RectF(s * 0.28f, s * 0.23f, s * 0.72f, s * 0.31f), framePaint)
            drawRoundRect(RectF(s * 0.20f, s * 0.31f, s * 0.80f, s * 0.93f), s * 0.04f, s * 0.04f, strokePaint)
            drawRect(RectF(s * 0.20f, s * 0.80f, s * 0.80f, s * 0.93f), framePaint)
        }
        FrameStyle.NOTCH_BAR -> {
            val tri = Path().apply { moveTo(s * 0.50f, s * 0.73f); lineTo(s * 0.44f, s * 0.78f); lineTo(s * 0.56f, s * 0.78f); close() }
            drawPath(tri, framePaint)
            drawRoundRect(RectF(s * 0.13f, s * 0.78f, s * 0.87f, s * 0.93f), s * 0.03f, s * 0.03f, framePaint)
        }
    }
    drawFrameText(this, frame, canvasBackgroundColor, geometry)
}

private fun drawFrameText(canvas: Canvas, frame: FrameConfig, canvasBackgroundColor: Long, geometry: QrGeometry) {
    val text = frame.text.trim()
    if (text.isBlank()) return
    val slot = geometry.slot ?: QrGeometry.slotFor(frame.style)
    val s = geometry.canvasSize
    val resolvedTextColor = QrGeometry.resolveFrameTextColor(frame, canvasBackgroundColor)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resolvedTextColor.toInt()
        textAlign = Paint.Align.CENTER
        textSize = s * slot.textSizeRatio
        typeface = if (slot.italicSerif) {
            Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        letterSpacing = if (slot.italicSerif) 0.01f else 0.05f
    }
    val maxWidth = s * slot.textMaxWidth
    val measured = paint.measureText(text)
    if (measured > maxWidth && measured > 0f) {
        paint.textSize = paint.textSize * (maxWidth / measured)
    }
    val y = s * slot.textCenterY - (paint.descent() + paint.ascent()) / 2f
    canvas.drawText(text, s / 2f, y, paint)
}

private fun Canvas.drawLogo(spec: QrDrawSpec, bounds: QrRect, padding: Float, bgColor: Int?) {
    val source = spec.logo as? Bitmap ?: return
    val style = spec.style
    val corner = when (style.logo.shape) {
        LogoShape.SQUARE -> 0f
        LogoShape.ROUNDED -> min(bounds.width, bounds.height) * 0.18f
        LogoShape.SQUIRCLE -> min(bounds.width, bounds.height) * 0.30f
        LogoShape.CIRCLE -> min(bounds.width, bounds.height) / 2f
    }
    if (padding > 0f && bgColor != null && !style.transparentBackground) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        drawRoundRectCompat(
            RectF(bounds.left - padding, bounds.top - padding, bounds.right + padding, bounds.bottom + padding),
            corner + padding * 0.5f, bgPaint
        )
    }
    val side = min(spec.logoPixelWidth, spec.logoPixelHeight)
    if (side <= 0) return
    val cropped = Bitmap.createBitmap(
        source,
        (spec.logoPixelWidth - side) / 2,
        (spec.logoPixelHeight - side) / 2,
        side, side
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    save()
    clipPath(Path().apply { addRoundRect(RectF(bounds.left, bounds.top, bounds.right, bounds.bottom), corner, corner, Path.Direction.CW) })
    drawBitmap(cropped, null, RectF(bounds.left, bounds.top, bounds.right, bounds.bottom), paint)
    restore()
}

private fun Canvas.drawRoundRectCompat(rect: RectF, radius: Float, paint: Paint) {
    if (radius <= 0f) drawRect(rect, paint) else drawRoundRect(rect, radius, radius, paint)
}
