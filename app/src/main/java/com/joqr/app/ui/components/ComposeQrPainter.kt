// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.joqr.app.data.qr.QrDrawSpec
import com.joqr.app.data.qr.QrGeometry
import com.joqr.app.data.qr.QrRect
import com.joqr.app.data.qr.isUnderLogo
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

fun DrawScope.drawStyledQr(
    spec: QrDrawSpec,
    geometry: QrGeometry,
    textMeasurer: TextMeasurer? = null
) {
    val scaleFactor = size.minDimension / geometry.canvasSize
    if (scaleFactor <= 0f) return

    scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
        val style = spec.style
        if (!style.transparentBackground) {
            drawRect(
                color = Color(style.backgroundColor),
                topLeft = Offset.Zero,
                size = Size(geometry.canvasSize, geometry.canvasSize)
            )
        }

        val g = style.foregroundGradient
        val gradColors = if (g.midColor != null) {
            listOf(Color(g.startColor), Color(g.midColor), Color(g.endColor))
        } else {
            listOf(Color(g.startColor), Color(g.endColor))
        }
        val center = Offset(geometry.qrCenterX, geometry.qrCenterY)

        val moduleBrush: Brush = when (g.type) {
            GradientType.NONE -> SolidColor(Color(style.foregroundColor))
            GradientType.LINEAR -> {
                val angle = Math.toRadians(g.angleDegrees.toDouble())
                val dx = cos(angle).toFloat() * geometry.qrSize
                val dy = sin(angle).toFloat() * geometry.qrSize
                Brush.linearGradient(
                    colors = gradColors,
                    start = center - Offset(dx, dy) / 2f,
                    end = center + Offset(dx, dy) / 2f
                )
            }
            GradientType.RADIAL -> Brush.radialGradient(
                colors = gradColors,
                center = center,
                radius = geometry.qrSize * 0.72f
            )
            GradientType.SWEEP -> Brush.sweepGradient(
                colors = if (g.midColor != null) {
                    listOf(Color(g.startColor), Color(g.midColor), Color(g.endColor), Color(g.startColor))
                } else {
                    listOf(Color(g.startColor), Color(g.endColor), Color(g.startColor))
                },
                center = center
            )
        }

        val logoBounds = if (style.logo.enabled) geometry.logoBounds(style.logo.sizeFraction) else null
        val scaledPadding = if (logoBounds != null) geometry.scaledLogoPadding(style.logo.paddingPx) else 0f
        val logoPaddingModules = if (logoBounds != null && scaledPadding > 0f) {
            scaledPadding / geometry.moduleSize
        } else 0f

        val dim = geometry.dimension
        val cell = geometry.moduleSize
        val active = BooleanArray(dim * dim)
        for (row in 0 until dim) {
            for (col in 0 until dim) {
                if (geometry.isDataModule(col, row) &&
                    (logoBounds == null || !geometry.isUnderLogo(col, row, logoBounds, logoPaddingModules))
                ) {
                    active[row * dim + col] = true
                }
            }
        }
        fun isActive(c: Int, r: Int): Boolean =
            c in 0 until dim && r in 0 until dim && active[r * dim + c]

        // Batch all QR modules into a single GPU Path draw call for smooth, lag-free rendering.
        val modulesPath = Path()
        for (row in 0 until dim) {
            val top = geometry.moduleTop(row)
            val rowOffset = row * dim
            for (col in 0 until dim) {
                if (!active[rowOffset + col]) continue
                val left = geometry.moduleLeft(col)
                when (style.moduleShape) {
                    ModuleShape.SQUARE -> modulesPath.addRect(
                        Rect(left + cell * 0.04f, top + cell * 0.04f, left + cell * 0.96f, top + cell * 0.96f)
                    )
                    ModuleShape.ROUNDED -> modulesPath.addRoundRect(
                        RoundRect(
                            Rect(left + cell * 0.03f, top + cell * 0.03f, left + cell * 0.97f, top + cell * 0.97f),
                            CornerRadius(cell * 0.32f)
                        )
                    )
                    ModuleShape.DOTS -> modulesPath.addOval(
                        Rect(left + cell * 0.04f, top + cell * 0.04f, left + cell * 0.96f, top + cell * 0.96f)
                    )
                    ModuleShape.MICRO_DOTS -> modulesPath.addOval(
                        Rect(left + cell * 0.16f, top + cell * 0.16f, left + cell * 0.84f, top + cell * 0.84f)
                    )
                    ModuleShape.DIAMOND -> {
                        modulesPath.moveTo(left + cell * 0.5f, top + cell * 0.04f)
                        modulesPath.lineTo(left + cell * 0.96f, top + cell * 0.5f)
                        modulesPath.lineTo(left + cell * 0.5f, top + cell * 0.96f)
                        modulesPath.lineTo(left + cell * 0.04f, top + cell * 0.5f)
                        modulesPath.close()
                    }
                    ModuleShape.CLASSY -> modulesPath.addRoundRect(
                        RoundRect(
                            Rect(left + cell * 0.08f, top + cell * 0.08f, left + cell * 0.92f, top + cell * 0.92f),
                            CornerRadius(cell * 0.22f)
                        )
                    )
                    ModuleShape.LIQUID -> {
                        val up = isActive(col, row - 1)
                        val down = isActive(col, row + 1)
                        val lft = isActive(col - 1, row)
                        val rgt = isActive(col + 1, row)
                        val r = cell * 0.45f
                        val bleed = cell * 0.015f
                        val rect = Rect(
                            left - if (lft) bleed else 0f,
                            top - if (up) bleed else 0f,
                            left + cell + if (rgt) bleed else 0f,
                            top + cell + if (down) bleed else 0f
                        )
                        modulesPath.addRoundRect(
                            RoundRect(
                                rect = rect,
                                topLeft = CornerRadius(if (up || lft) 0f else r),
                                topRight = CornerRadius(if (up || rgt) 0f else r),
                                bottomRight = CornerRadius(if (down || rgt) 0f else r),
                                bottomLeft = CornerRadius(if (down || lft) 0f else r)
                            )
                        )
                    }
                }
            }
        }
        drawPath(modulesPath, brush = moduleBrush)

        val outerBrush = style.eyeOuterColor?.let { SolidColor(Color(it)) } ?: moduleBrush
        val innerBrush = style.eyeInnerColor?.let { SolidColor(Color(it)) } ?: moduleBrush
        val n = geometry.dimension
        listOf(0 to 0, n - 7 to 0, 0 to n - 7).forEach { (col, row) ->
            drawFinderEye(
                left = geometry.moduleLeft(col),
                top = geometry.moduleTop(row),
                s = geometry.moduleSize,
                eyeStyle = style.eyeStyle,
                outerBrush = outerBrush,
                innerBrush = innerBrush
            )
        }

        if (logoBounds != null) {
            val bgColor = when (style.logo.backgroundMode) {
                LogoBackgroundMode.ADAPTIVE -> Color(style.backgroundColor)
                LogoBackgroundMode.WHITE -> Color.White
                LogoBackgroundMode.NONE -> null
            }
            drawLogo(spec, logoBounds, scaledPadding, bgColor)
        }
        if (style.frame.style != FrameStyle.NONE) {
            drawFrame(style.frame, style.backgroundColor, geometry, textMeasurer)
        }
    }
}

private fun DrawScope.drawFinderEye(
    left: Float,
    top: Float,
    s: Float,
    eyeStyle: EyeStyle,
    outerBrush: Brush,
    innerBrush: Brush
) {
    val outerRect = Rect(left, top, left + 7 * s, top + 7 * s)
    val holeRect = Rect(left + s, top + s, left + 6 * s, top + 6 * s)
    val innerRect = Rect(left + 2 * s, top + 2 * s, left + 5 * s, top + 5 * s)

    val ringPath = Path().apply { fillType = PathFillType.EvenOdd }
    val innerPath = Path()

    when (eyeStyle) {
        EyeStyle.SQUARE -> {
            ringPath.addRect(outerRect)
            ringPath.addRect(holeRect)
            innerPath.addRect(innerRect)
        }
        EyeStyle.ROUNDED -> {
            ringPath.addRoundRect(RoundRect(outerRect, CornerRadius(1.8f * s)))
            ringPath.addRoundRect(RoundRect(holeRect, CornerRadius(1.1f * s)))
            innerPath.addRoundRect(RoundRect(innerRect, CornerRadius(0.8f * s)))
        }
        EyeStyle.SQUIRCLE -> {
            ringPath.addRoundRect(RoundRect(outerRect, CornerRadius(2.55f * s)))
            ringPath.addRoundRect(RoundRect(holeRect, CornerRadius(1.7f * s)))
            innerPath.addRoundRect(RoundRect(innerRect, CornerRadius(1.05f * s)))
        }
        EyeStyle.CIRCLE -> {
            ringPath.addOval(outerRect)
            ringPath.addOval(holeRect)
            innerPath.addOval(innerRect)
        }
        EyeStyle.LEAF -> {
            ringPath.addRoundRect(leafRoundRect(outerRect, 2.8f * s, 0.4f * s))
            ringPath.addRoundRect(leafRoundRect(holeRect, 1.9f * s, 0.25f * s))
            innerPath.addRoundRect(leafRoundRect(innerRect, 1.2f * s, 0.2f * s))
        }
        EyeStyle.DOT_RING -> {
            ringPath.addRoundRect(RoundRect(outerRect, CornerRadius(2.1f * s)))
            ringPath.addRoundRect(RoundRect(holeRect, CornerRadius(1.4f * s)))
            val cx = left + 3.5f * s
            val cy = top + 3.5f * s
            val r = 1.45f * s
            innerPath.addOval(Rect(cx - r, cy - r, cx + r, cy + r))
        }
    }

    drawPath(ringPath, outerBrush)
    drawPath(innerPath, innerBrush)
}

private fun leafRoundRect(rect: Rect, big: Float, small: Float): RoundRect = RoundRect(
    rect = rect,
    topLeft = CornerRadius(big),
    topRight = CornerRadius(small),
    bottomRight = CornerRadius(big),
    bottomLeft = CornerRadius(small)
)

private fun DrawScope.drawFrame(
    frame: FrameConfig,
    canvasBackgroundColor: Long,
    geometry: QrGeometry,
    textMeasurer: TextMeasurer?
) {
    val slot = geometry.slot ?: QrGeometry.slotFor(frame.style)
    val bg = Color(frame.backgroundColor)
    val accent = Color(QrGeometry.resolveFrameAccentColor(frame.accentColor, frame.backgroundColor))
    val s = geometry.canvasSize
    val sw = s * 0.020f
    val fg = Color(QrGeometry.resolveFrameTextColor(frame, canvasBackgroundColor))
    val pillBadgeFg = Color(QrGeometry.highContrastColor(frame.backgroundColor))
    when (frame.style) {
        FrameStyle.NONE -> Unit
        FrameStyle.SIMPLE -> {
            drawRoundRect(bg, Offset(s * 0.14f, s * 0.06f), Size(s * 0.72f, s * 0.88f), CornerRadius(s * 0.04f), style = Stroke(sw))
            drawRect(bg, Offset(s * 0.14f, s * 0.78f), Size(s * 0.72f, s * 0.16f))
        }
        FrameStyle.TOP_BUBBLE -> {
            drawRoundRect(bg, Offset(s * 0.22f, s * 0.05f), Size(s * 0.56f, s * 0.13f), CornerRadius(s * 0.035f))
            val tri = Path().apply { moveTo(s * 0.50f, s * 0.23f); lineTo(s * 0.45f, s * 0.18f); lineTo(s * 0.55f, s * 0.18f); close() }
            drawPath(tri, bg)
            drawRoundRect(bg, Offset(s * 0.15f, s * 0.25f), Size(s * 0.70f, s * 0.68f), CornerRadius(s * 0.04f), style = Stroke(sw))
        }
        FrameStyle.BOTTOM_BUBBLE -> {
            drawRoundRect(bg, Offset(s * 0.15f, s * 0.06f), Size(s * 0.70f, s * 0.66f), CornerRadius(s * 0.04f), style = Stroke(sw))
            val tri = Path().apply { moveTo(s * 0.50f, s * 0.74f); lineTo(s * 0.45f, s * 0.79f); lineTo(s * 0.55f, s * 0.79f); close() }
            drawPath(tri, bg)
            drawRoundRect(bg, Offset(s * 0.20f, s * 0.79f), Size(s * 0.60f, s * 0.14f), CornerRadius(s * 0.035f))
        }
        FrameStyle.PILL_BADGE -> {
            drawRoundRect(bg, Offset(s * 0.15f, s * 0.06f), Size(s * 0.70f, s * 0.66f), CornerRadius(s * 0.04f), style = Stroke(sw))
            drawRoundRect(bg, Offset(s * 0.14f, s * 0.79f), Size(s * 0.72f, s * 0.14f), CornerRadius(s * 0.07f))
            drawCircle(pillBadgeFg, radius = s * 0.042f, center = Offset(s * 0.22f, s * 0.86f))
        }
        FrameStyle.ENVELOPE -> {
            val env = Path().apply {
                moveTo(s * 0.10f, s * 0.52f); lineTo(s * 0.50f, s * 0.64f); lineTo(s * 0.90f, s * 0.52f)
                lineTo(s * 0.90f, s * 0.95f); lineTo(s * 0.10f, s * 0.95f); close()
            }
            drawPath(env, bg)
        }
        FrameStyle.SCRIPT_TEXT -> {
            val curve = Path().apply {
                moveTo(s * 0.20f, s * 0.91f)
                quadraticTo(s * 0.50f, s * 0.86f, s * 0.80f, s * 0.91f)
            }
            drawPath(curve, bg, style = Stroke(s * 0.016f, cap = StrokeCap.Round))
        }
        FrameStyle.CURVED_ARROW -> {
            val arrow = Path().apply {
                moveTo(s * 0.17f, s * 0.80f)
                quadraticTo(s * 0.05f, s * 0.56f, s * 0.15f, s * 0.31f)
                moveTo(s * 0.09f, s * 0.36f); lineTo(s * 0.15f, s * 0.30f); lineTo(s * 0.19f, s * 0.38f)
            }
            drawPath(arrow, bg, style = Stroke(s * 0.018f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        FrameStyle.PLAIN_BOTTOM -> {
            drawRoundRect(bg, Offset(s * 0.15f, s * 0.06f), Size(s * 0.70f, s * 0.70f), CornerRadius(s * 0.04f), style = Stroke(sw))
        }
        FrameStyle.SHOPPING_BAG -> {
            val handle = Path().apply {
                moveTo(s * 0.36f, s * 0.21f)
                cubicTo(s * 0.36f, s * 0.05f, s * 0.64f, s * 0.05f, s * 0.64f, s * 0.21f)
            }
            drawPath(handle, bg, style = Stroke(s * 0.026f, cap = StrokeCap.Round))
            drawRoundRect(bg, Offset(s * 0.19f, s * 0.20f), Size(s * 0.62f, s * 0.74f), CornerRadius(s * 0.04f), style = Stroke(sw))
            drawRect(bg, Offset(s * 0.19f, s * 0.79f), Size(s * 0.62f, s * 0.15f))
        }
        FrameStyle.SPEED_LINES -> {
            val rays = listOf(
                0.04f to 0.28f to (0.12f to 0.20f),
                0.03f to 0.50f to (0.11f to 0.42f),
                0.05f to 0.72f to (0.12f to 0.64f),
                0.88f to 0.26f to (0.96f to 0.18f),
                0.89f to 0.50f to (0.97f to 0.42f),
                0.88f to 0.74f to (0.95f to 0.66f)
            )
            rays.forEach { (start, end) ->
                drawLine(bg, Offset(s * start.first, s * start.second), Offset(s * end.first, s * end.second), s * 0.015f, cap = StrokeCap.Round)
            }
            drawRoundRect(bg, Offset(s * 0.18f, s * 0.08f), Size(s * 0.64f, s * 0.82f), CornerRadius(s * 0.04f), style = Stroke(sw))
            drawRect(bg, Offset(s * 0.18f, s * 0.75f), Size(s * 0.64f, s * 0.15f))
        }
        FrameStyle.TAKEAWAY_BAG -> {
            drawRoundRect(bg, Offset(s * 0.06f, s * 0.56f), Size(s * 0.12f, s * 0.32f), CornerRadius(s * 0.02f), style = Stroke(sw * 0.85f))
            drawRoundRect(bg, Offset(s * 0.045f, s * 0.51f), Size(s * 0.15f, s * 0.05f), CornerRadius(s * 0.015f))
            drawRoundRect(bg, Offset(s * 0.23f, s * 0.20f), Size(s * 0.54f, s * 0.70f), CornerRadius(s * 0.03f), style = Stroke(sw))
            drawRect(bg, Offset(s * 0.23f, s * 0.20f), Size(s * 0.54f, s * 0.07f))
            drawRect(bg, Offset(s * 0.23f, s * 0.76f), Size(s * 0.54f, s * 0.14f))
        }
        FrameStyle.GIFT_BOX -> {
            drawOval(bg, Offset(s * 0.29f, s * 0.08f), Size(s * 0.20f, s * 0.12f))
            drawOval(bg, Offset(s * 0.51f, s * 0.08f), Size(s * 0.20f, s * 0.12f))
            drawCircle(accent, radius = s * 0.034f, center = Offset(s * 0.50f, s * 0.14f))
            drawRoundRect(bg, Offset(s * 0.14f, s * 0.21f), Size(s * 0.72f, s * 0.14f), CornerRadius(s * 0.03f))
            drawRoundRect(bg, Offset(s * 0.20f, s * 0.35f), Size(s * 0.60f, s * 0.56f), CornerRadius(s * 0.035f), style = Stroke(sw))
        }
        FrameStyle.COFFEE_CUP -> {
            listOf(0.40f, 0.50f, 0.60f).forEach { sx ->
                val steam = Path().apply {
                    moveTo(s * sx, s * 0.21f)
                    cubicTo(s * (sx - 0.025f), s * 0.16f, s * (sx + 0.025f), s * 0.11f, s * sx, s * 0.06f)
                }
                drawPath(steam, bg, style = Stroke(s * 0.015f, cap = StrokeCap.Round))
            }
            drawRoundRect(bg, Offset(s * 0.23f, s * 0.25f), Size(s * 0.54f, s * 0.50f), CornerRadius(s * 0.08f), style = Stroke(sw))
            drawArc(bg, -85f, 170f, false, Offset(s * 0.73f, s * 0.34f), Size(s * 0.16f, s * 0.28f), style = Stroke(sw * 1.25f, cap = StrokeCap.Round))
            drawRoundRect(bg, Offset(s * 0.16f, s * 0.75f), Size(s * 0.68f, s * 0.06f), CornerRadius(s * 0.03f))
        }
        FrameStyle.DELIVERY_SCOOTER -> {
            drawRoundRect(bg, Offset(s * 0.24f, s * 0.10f), Size(s * 0.52f, s * 0.57f), CornerRadius(s * 0.035f), style = Stroke(sw))
            drawRect(bg, Offset(s * 0.24f, s * 0.55f), Size(s * 0.52f, s * 0.12f))
            drawRoundRect(bg, Offset(s * 0.22f, s * 0.71f), Size(s * 0.56f, s * 0.05f), CornerRadius(s * 0.025f))
            drawCircle(bg, radius = s * 0.065f, center = Offset(s * 0.33f, s * 0.84f))
            drawCircle(bg, radius = s * 0.065f, center = Offset(s * 0.67f, s * 0.84f))
        }
        FrameStyle.CHEF_HAT -> {
            drawCircle(bg, radius = s * 0.075f, center = Offset(s * 0.37f, s * 0.18f), style = Stroke(sw * 0.85f))
            drawCircle(bg, radius = s * 0.085f, center = Offset(s * 0.50f, s * 0.14f), style = Stroke(sw * 0.85f))
            drawCircle(bg, radius = s * 0.075f, center = Offset(s * 0.63f, s * 0.18f), style = Stroke(sw * 0.85f))
            drawRect(bg, Offset(s * 0.28f, s * 0.23f), Size(s * 0.44f, s * 0.08f))
            drawRoundRect(bg, Offset(s * 0.20f, s * 0.31f), Size(s * 0.60f, s * 0.62f), CornerRadius(s * 0.04f), style = Stroke(sw))
            drawRect(bg, Offset(s * 0.20f, s * 0.80f), Size(s * 0.60f, s * 0.13f))
        }
        FrameStyle.NOTCH_BAR -> {
            val tri = Path().apply { moveTo(s * 0.50f, s * 0.73f); lineTo(s * 0.44f, s * 0.78f); lineTo(s * 0.56f, s * 0.78f); close() }
            drawPath(tri, bg)
            drawRoundRect(bg, Offset(s * 0.13f, s * 0.78f), Size(s * 0.74f, s * 0.15f), CornerRadius(s * 0.03f))
        }
    }

    val text = frame.text.trim()
    if (textMeasurer != null && text.isNotEmpty()) {
        val fontSizePx = s * slot.textSizeRatio
        val style = TextStyle(
            color = fg,
            fontSize = fontSizePx.toSp(),
            fontWeight = FontWeight.Bold,
            fontFamily = if (slot.italicSerif) FontFamily.Serif else FontFamily.SansSerif,
            fontStyle = if (slot.italicSerif) FontStyle.Italic else FontStyle.Normal
        )
        val result = textMeasurer.measure(
            text = text,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val textWidth = result.size.width.toFloat()
        val maxWidth = s * slot.textMaxWidth
        val fitScale = if (textWidth > maxWidth && textWidth > 0f) maxWidth / textWidth else 1f
        val centerX = s / 2f
        val centerY = s * slot.textCenterY
        scale(scaleX = fitScale, scaleY = fitScale, pivot = Offset(centerX, centerY)) {
            drawText(
                textLayoutResult = result,
                topLeft = Offset(
                    x = centerX - result.size.width / 2f,
                    y = centerY - result.size.height / 2f
                )
            )
        }
    }
}

private fun DrawScope.drawLogo(spec: QrDrawSpec, bounds: QrRect, padding: Float, bgColor: Color?) {
    val image = spec.logo as? ImageBitmap ?: return
    val style = spec.style
    val corner = when (style.logo.shape) {
        LogoShape.SQUARE -> 0f
        LogoShape.ROUNDED -> min(bounds.width, bounds.height) * 0.18f
        LogoShape.SQUIRCLE -> min(bounds.width, bounds.height) * 0.30f
        LogoShape.CIRCLE -> min(bounds.width, bounds.height) / 2f
    }
    if (padding > 0f && bgColor != null && !style.transparentBackground) {
        drawRoundRect(
            color = bgColor,
            topLeft = Offset(bounds.left - padding, bounds.top - padding),
            size = Size(bounds.width + padding * 2, bounds.height + padding * 2),
            cornerRadius = CornerRadius(corner + padding * 0.5f)
        )
    }
    val clip = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(bounds.left, bounds.top, bounds.right, bounds.bottom),
                cornerRadius = CornerRadius(corner)
            )
        )
    }
    clipPath(clip) {
        val srcSize = IntSize(spec.logoPixelWidth, spec.logoPixelHeight)
        val side = min(spec.logoPixelWidth, spec.logoPixelHeight)
        val srcOffset = IntOffset((spec.logoPixelWidth - side) / 2, (spec.logoPixelHeight - side) / 2)
        drawImage(
            image = image,
            srcOffset = srcOffset,
            srcSize = if (srcSize.width > 0 && srcSize.height > 0) IntSize(side, side) else srcSize,
            dstOffset = IntOffset(bounds.left.toInt(), bounds.top.toInt()),
            dstSize = IntSize(bounds.width.toInt().coerceAtLeast(1), bounds.height.toInt().coerceAtLeast(1))
        )
    }
}
