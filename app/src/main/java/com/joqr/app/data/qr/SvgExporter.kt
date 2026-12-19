// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.qr

import android.graphics.Bitmap
import android.util.Base64
import com.joqr.app.domain.model.EyeStyle
import com.joqr.app.domain.model.FrameStyle
import com.joqr.app.domain.model.GradientType
import com.joqr.app.domain.model.LogoBackgroundMode
import com.joqr.app.domain.model.LogoShape
import com.joqr.app.domain.model.ModuleShape
import com.joqr.app.domain.model.QrRenderRequest
import java.io.ByteArrayOutputStream
import java.util.Locale
import javax.inject.Inject
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class SvgExporter @Inject constructor(private val engine: QrRenderEngine) {
    fun export(request: QrRenderRequest, sizePx: Int, logoBitmap: Bitmap? = null): String {
        val geometry = engine.geometryFor(request, sizePx)
        val style = request.style
        val out = StringBuilder()
        out.append("""<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="$sizePx" height="$sizePx" viewBox="0 0 $sizePx $sizePx">""")

        val g = style.foregroundGradient
        val hasGradient = g.type != GradientType.NONE
        if (hasGradient) {
            val cx = geometry.qrCenterX
            val cy = geometry.qrCenterY
            val stops = buildString {
                append("""<stop offset="0%" stop-color="${hex(g.startColor)}" stop-opacity="${alpha(g.startColor)}"/>""")
                if (g.midColor != null) {
                    append("""<stop offset="50%" stop-color="${hex(g.midColor)}" stop-opacity="${alpha(g.midColor)}"/>""")
                }
                append("""<stop offset="100%" stop-color="${hex(g.endColor)}" stop-opacity="${alpha(g.endColor)}"/>""")
            }
            if (g.type == GradientType.RADIAL) {
                out.append("""<defs><radialGradient id="fg" gradientUnits="userSpaceOnUse" cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(geometry.qrSize * 0.72f)}">$stops</radialGradient></defs>""")
            } else {
                val angleDeg = if (g.type == GradientType.SWEEP) 45.0 else g.angleDegrees.toDouble()
                val a = Math.toRadians(angleDeg)
                val dx = (cos(a) * geometry.qrSize / 2f).toFloat()
                val dy = (sin(a) * geometry.qrSize / 2f).toFloat()
                out.append("""<defs><linearGradient id="fg" gradientUnits="userSpaceOnUse" x1="${fmt(cx - dx)}" y1="${fmt(cy - dy)}" x2="${fmt(cx + dx)}" y2="${fmt(cy + dy)}">$stops</linearGradient></defs>""")
            }
        }
        if (!style.transparentBackground) {
            out.append("""<rect width="$sizePx" height="$sizePx" fill="${hex(style.backgroundColor)}" fill-opacity="${alpha(style.backgroundColor)}"/>""")
        }

        val fill = if (hasGradient) "url(#fg)" else hex(style.foregroundColor)
        val fillOpacity = if (hasGradient) "1.00" else alpha(style.foregroundColor)
        val logoBounds = if (style.logo.enabled) geometry.logoBounds(style.logo.sizeFraction) else null
        val scaledPadding = if (logoBounds != null) geometry.scaledLogoPadding(style.logo.paddingPx) else 0f
        val logoPadModules = if (logoBounds != null && scaledPadding > 0f) scaledPadding / geometry.moduleSize else 0f
        val logoCorner = when (style.logo.shape) {
            LogoShape.SQUARE -> 0f
            LogoShape.ROUNDED -> min(logoBounds?.width ?: 0f, logoBounds?.height ?: 0f) * 0.18f
            LogoShape.SQUIRCLE -> min(logoBounds?.width ?: 0f, logoBounds?.height ?: 0f) * 0.30f
            LogoShape.CIRCLE -> min(logoBounds?.width ?: 0f, logoBounds?.height ?: 0f) / 2f
        }

        fun isLiquidActive(c: Int, r: Int): Boolean {
            if (!geometry.isDataModule(c, r)) return false
            return logoBounds == null || !geometry.isUnderLogo(c, r, logoBounds, logoPadModules)
        }

        for (row in 0 until geometry.dimension) {
            for (col in 0 until geometry.dimension) {
                if (!isLiquidActive(col, row)) continue
                val x = geometry.moduleLeft(col)
                val y = geometry.moduleTop(row)
                val s = geometry.moduleSize
                when (style.moduleShape) {
                    ModuleShape.DOTS -> out.append("""<circle cx="${fmt(x + s / 2)}" cy="${fmt(y + s / 2)}" r="${fmt(s * .46f)}" fill="$fill" fill-opacity="$fillOpacity"/>""")
                    ModuleShape.MICRO_DOTS -> out.append("""<circle cx="${fmt(x + s / 2)}" cy="${fmt(y + s / 2)}" r="${fmt(s * .34f)}" fill="$fill" fill-opacity="$fillOpacity"/>""")
                    ModuleShape.DIAMOND -> {
                        val points = "${fmt(x + s / 2)},${fmt(y + s * .04f)} ${fmt(x + s * .96f)},${fmt(y + s / 2)} ${fmt(x + s / 2)},${fmt(y + s * .96f)} ${fmt(x + s * .04f)},${fmt(y + s / 2)}"
                        out.append("""<polygon points="$points" fill="$fill" fill-opacity="$fillOpacity"/>""")
                    }
                    ModuleShape.LIQUID -> {
                        val up = isLiquidActive(col, row - 1)
                        val down = isLiquidActive(col, row + 1)
                        val lft = isLiquidActive(col - 1, row)
                        val rgt = isLiquidActive(col + 1, row)
                        val r = s * 0.45f
                        val bleed = s * 0.015f
                        val rx = x - if (lft) bleed else 0f
                        val ry = y - if (up) bleed else 0f
                        val rw = s + (if (lft) bleed else 0f) + (if (rgt) bleed else 0f)
                        val rh = s + (if (up) bleed else 0f) + (if (down) bleed else 0f)
                        val d = roundedCornerSvgPath(
                            rx, ry, rw, rh,
                            tl = if (up || lft) 0f else r,
                            tr = if (up || rgt) 0f else r,
                            br = if (down || rgt) 0f else r,
                            bl = if (down || lft) 0f else r
                        )
                        out.append("""<path d="$d" fill="$fill" fill-opacity="$fillOpacity"/>""")
                    }
                    else -> {
                        val inset = when (style.moduleShape) {
                            ModuleShape.CLASSY -> .08f
                            ModuleShape.ROUNDED -> .03f
                            else -> .04f
                        }
                        val size = when (style.moduleShape) {
                            ModuleShape.CLASSY -> .84f
                            ModuleShape.ROUNDED -> .94f
                            else -> .92f
                        }
                        val rx = when (style.moduleShape) {
                            ModuleShape.ROUNDED -> s * .32f
                            ModuleShape.CLASSY -> s * .22f
                            else -> 0f
                        }
                        out.append("""<rect x="${fmt(x + s * inset)}" y="${fmt(y + s * inset)}" width="${fmt(s * size)}" height="${fmt(s * size)}" rx="${fmt(rx)}" fill="$fill" fill-opacity="$fillOpacity"/>""")
                    }
                }
            }
        }

        val outerFill = style.eyeOuterColor?.let { hex(it) } ?: fill
        val outerOpacity = style.eyeOuterColor?.let { alpha(it) } ?: fillOpacity
        val innerFill = style.eyeInnerColor?.let { hex(it) } ?: fill
        val innerOpacity = style.eyeInnerColor?.let { alpha(it) } ?: fillOpacity

        val n = geometry.dimension
        listOf(0 to 0, n - 7 to 0, 0 to n - 7).forEach { (col, row) ->
            val x = geometry.moduleLeft(col)
            val y = geometry.moduleTop(row)
            val s = geometry.moduleSize
            out.append("""<path d="${finderRingSvgPath(x, y, s, style.eyeStyle)}" fill="$outerFill" fill-opacity="$outerOpacity" fill-rule="evenodd"/>""")
            when (style.eyeStyle) {
                EyeStyle.SQUARE -> out.append("""<rect x="${fmt(x + 2 * s)}" y="${fmt(y + 2 * s)}" width="${fmt(3 * s)}" height="${fmt(3 * s)}" fill="$innerFill" fill-opacity="$innerOpacity"/>""")
                EyeStyle.ROUNDED -> out.append("""<rect x="${fmt(x + 2 * s)}" y="${fmt(y + 2 * s)}" width="${fmt(3 * s)}" height="${fmt(3 * s)}" rx="${fmt(0.8f * s)}" fill="$innerFill" fill-opacity="$innerOpacity"/>""")
                EyeStyle.SQUIRCLE -> out.append("""<rect x="${fmt(x + 2 * s)}" y="${fmt(y + 2 * s)}" width="${fmt(3 * s)}" height="${fmt(3 * s)}" rx="${fmt(1.05f * s)}" fill="$innerFill" fill-opacity="$innerOpacity"/>""")
                EyeStyle.CIRCLE -> out.append("""<circle cx="${fmt(x + 3.5f * s)}" cy="${fmt(y + 3.5f * s)}" r="${fmt(1.5f * s)}" fill="$innerFill" fill-opacity="$innerOpacity"/>""")
                EyeStyle.LEAF -> out.append("""<path d="${roundedCornerSvgPath(x + 2 * s, y + 2 * s, 3 * s, 3 * s, 1.2f * s, 0.2f * s, 1.2f * s, 0.2f * s)}" fill="$innerFill" fill-opacity="$innerOpacity"/>""")
                EyeStyle.DOT_RING -> out.append("""<circle cx="${fmt(x + 3.5f * s)}" cy="${fmt(y + 3.5f * s)}" r="${fmt(1.45f * s)}" fill="$innerFill" fill-opacity="$innerOpacity"/>""")
            }
        }

        if (logoBitmap != null && logoBounds != null) {
            val bytes = ByteArrayOutputStream().also { logoBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val padColor = when (style.logo.backgroundMode) {
                LogoBackgroundMode.ADAPTIVE -> style.backgroundColor
                LogoBackgroundMode.WHITE -> 0xFFFFFFFFL
                LogoBackgroundMode.NONE -> null
            }
            if (scaledPadding > 0f && padColor != null && !style.transparentBackground) {
                out.append("""<rect x="${fmt(logoBounds.left - scaledPadding)}" y="${fmt(logoBounds.top - scaledPadding)}" width="${fmt(logoBounds.width + scaledPadding * 2)}" height="${fmt(logoBounds.height + scaledPadding * 2)}" rx="${fmt(logoCorner + scaledPadding * 0.5f)}" fill="${hex(padColor)}" fill-opacity="${alpha(padColor)}"/>""")
            }
            out.append("""<defs><clipPath id="logoClip"><rect x="${fmt(logoBounds.left)}" y="${fmt(logoBounds.top)}" width="${fmt(logoBounds.width)}" height="${fmt(logoBounds.height)}" rx="${fmt(logoCorner)}"/></clipPath></defs>""")
            out.append("""<image x="${fmt(logoBounds.left)}" y="${fmt(logoBounds.top)}" width="${fmt(logoBounds.width)}" height="${fmt(logoBounds.height)}" preserveAspectRatio="xMidYMid slice" clip-path="url(#logoClip)" xlink:href="data:image/png;base64,$base64"/>""")
        }

        if (style.frame.style != FrameStyle.NONE) {
            val fBg = hex(style.frame.backgroundColor)
            val fBgOp = alpha(style.frame.backgroundColor)
            val fAc = hex(style.frame.accentColor)
            val fAcOp = alpha(style.frame.accentColor)
            val top = geometry.frameTop
            val fh = geometry.frameHeight
            val s = geometry.canvasSize
            val sw = fmt(s * 0.020f)
            val fTx = hex(style.frame.textColor)
            when (style.frame.style) {
                FrameStyle.NONE -> Unit
                FrameStyle.SIMPLE -> out.append("""<rect x="${fmt(s * 0.09f)}" y="${fmt(s * 0.04f)}" width="${fmt(s * 0.82f)}" height="${fmt(s * 0.92f)}" rx="${fmt(s * 0.04f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><rect x="${fmt(s * 0.09f)}" y="${fmt(top)}" width="${fmt(s * 0.82f)}" height="${fmt(s * 0.96f - top)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.TOP_BUBBLE -> out.append("""<rect x="${fmt(s * 0.22f)}" y="${fmt(s * 0.02f)}" width="${fmt(s * 0.56f)}" height="${fmt(fh * 0.68f)}" rx="${fmt(fh * 0.18f)}" fill="$fBg" fill-opacity="$fBgOp"/><polygon points="${fmt(s * 0.5f)},${fmt(fh * 0.88f)} ${fmt(s * 0.45f)},${fmt(fh * 0.68f)} ${fmt(s * 0.55f)},${fmt(fh * 0.68f)}" fill="$fBg" fill-opacity="$fBgOp"/><rect x="${fmt(s * 0.11f)}" y="${fmt(s * 0.17f)}" width="${fmt(s * 0.78f)}" height="${fmt(s * 0.78f)}" rx="${fmt(s * 0.04f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/>""")
                FrameStyle.BOTTOM_BUBBLE -> out.append("""<rect x="${fmt(s * 0.11f)}" y="${fmt(s * 0.03f)}" width="${fmt(s * 0.78f)}" height="${fmt(top - s * 0.06f)}" rx="${fmt(s * 0.04f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><polygon points="${fmt(s * 0.5f)},${fmt(top - fh * 0.02f)} ${fmt(s * 0.45f)},${fmt(top + fh * 0.18f)} ${fmt(s * 0.55f)},${fmt(top + fh * 0.18f)}" fill="$fBg" fill-opacity="$fBgOp"/><rect x="${fmt(s * 0.20f)}" y="${fmt(top + fh * 0.16f)}" width="${fmt(s * 0.60f)}" height="${fmt(fh * 0.72f)}" rx="${fmt(fh * 0.20f)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.PILL_BADGE -> out.append("""<rect x="${fmt(s * 0.11f)}" y="${fmt(s * 0.03f)}" width="${fmt(s * 0.78f)}" height="${fmt(top - s * 0.06f)}" rx="${fmt(s * 0.04f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><rect x="${fmt(s * 0.14f)}" y="${fmt(top + fh * 0.12f)}" width="${fmt(s * 0.72f)}" height="${fmt(fh * 0.74f)}" rx="${fmt(fh * 0.37f)}" fill="$fBg" fill-opacity="$fBgOp"/><circle cx="${fmt(s * 0.22f)}" cy="${fmt(top + fh * 0.49f)}" r="${fmt(fh * 0.24f)}" fill="$fTx"/>""")
                FrameStyle.ENVELOPE -> out.append("""<polygon points="${fmt(s * 0.08f)},${fmt(top - fh * 0.42f)} ${fmt(s * 0.5f)},${fmt(top + fh * 0.02f)} ${fmt(s * 0.92f)},${fmt(top - fh * 0.42f)} ${fmt(s * 0.92f)},${fmt(s * 0.97f)} ${fmt(s * 0.08f)},${fmt(s * 0.97f)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.SCRIPT_TEXT -> out.append("""<path d="M${fmt(s * 0.20f)},${fmt(s * 0.94f)} Q${fmt(s * 0.5f)},${fmt(s * 0.89f)} ${fmt(s * 0.80f)},${fmt(s * 0.94f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="${fmt(s * 0.016f)}" stroke-linecap="round"/>""")
                FrameStyle.CURVED_ARROW -> out.append("""<path d="M${fmt(s * 0.20f)},${fmt(top + fh * 0.32f)} Q${fmt(s * 0.05f)},${fmt(s * 0.56f)} ${fmt(s * 0.16f)},${fmt(s * 0.32f)} M${fmt(s * 0.10f)},${fmt(s * 0.37f)} L${fmt(s * 0.16f)},${fmt(s * 0.31f)} L${fmt(s * 0.21f)},${fmt(s * 0.39f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="${fmt(s * 0.018f)}" stroke-linecap="round" stroke-linejoin="round"/>""")
                FrameStyle.PLAIN_BOTTOM -> out.append("""<rect x="${fmt(s * 0.11f)}" y="${fmt(s * 0.03f)}" width="${fmt(s * 0.78f)}" height="${fmt(top - s * 0.04f)}" rx="${fmt(s * 0.04f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/>""")
                FrameStyle.SHOPPING_BAG -> out.append("""<path d="M${fmt(s * 0.36f)},${fmt(s * 0.14f)} C${fmt(s * 0.36f)},${fmt(s * 0.01f)} ${fmt(s * 0.64f)},${fmt(s * 0.01f)} ${fmt(s * 0.64f)},${fmt(s * 0.14f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="${fmt(s * 0.026f)}" stroke-linecap="round"/><rect x="${fmt(s * 0.14f)}" y="${fmt(s * 0.12f)}" width="${fmt(s * 0.72f)}" height="${fmt(s * 0.84f)}" rx="${fmt(s * 0.04f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><rect x="${fmt(s * 0.14f)}" y="${fmt(top)}" width="${fmt(s * 0.72f)}" height="${fmt(s * 0.96f - top)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.SPEED_LINES -> out.append("""<path d="M${fmt(s * 0.04f)},${fmt(s * 0.24f)} L${fmt(s * 0.11f)},${fmt(s * 0.17f)} M${fmt(s * 0.03f)},${fmt(s * 0.48f)} L${fmt(s * 0.10f)},${fmt(s * 0.41f)} M${fmt(s * 0.89f)},${fmt(s * 0.22f)} L${fmt(s * 0.96f)},${fmt(s * 0.15f)} M${fmt(s * 0.90f)},${fmt(s * 0.48f)} L${fmt(s * 0.97f)},${fmt(s * 0.41f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="${fmt(s * 0.015f)}" stroke-linecap="round"/><rect x="${fmt(s * 0.14f)}" y="${fmt(s * 0.05f)}" width="${fmt(s * 0.72f)}" height="${fmt(s * 0.90f)}" rx="${fmt(s * 0.04f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><rect x="${fmt(s * 0.14f)}" y="${fmt(top)}" width="${fmt(s * 0.72f)}" height="${fmt(s * 0.95f - top)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.TAKEAWAY_BAG -> out.append("""<rect x="${fmt(s * 0.05f)}" y="${fmt(s * 0.44f)}" width="${fmt(s * 0.13f)}" height="${fmt(s * 0.42f)}" rx="${fmt(s * 0.02f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="${fmt(s * 0.017f)}"/><rect x="${fmt(s * 0.035f)}" y="${fmt(s * 0.39f)}" width="${fmt(s * 0.16f)}" height="${fmt(s * 0.055f)}" rx="${fmt(s * 0.015f)}" fill="$fBg" fill-opacity="$fBgOp"/><rect x="${fmt(s * 0.21f)}" y="${fmt(s * 0.06f)}" width="${fmt(s * 0.58f)}" height="${fmt(s * 0.89f)}" rx="${fmt(s * 0.03f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><rect x="${fmt(s * 0.21f)}" y="${fmt(s * 0.06f)}" width="${fmt(s * 0.58f)}" height="${fmt(s * 0.06f)}" fill="$fBg" fill-opacity="$fBgOp"/><rect x="${fmt(s * 0.21f)}" y="${fmt(top)}" width="${fmt(s * 0.58f)}" height="${fmt(s * 0.95f - top)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.GIFT_BOX -> out.append("""<ellipse cx="${fmt(s * 0.38f)}" cy="${fmt(s * 0.055f)}" rx="${fmt(s * 0.10f)}" ry="${fmt(s * 0.045f)}" fill="$fBg" fill-opacity="$fBgOp"/><ellipse cx="${fmt(s * 0.62f)}" cy="${fmt(s * 0.055f)}" rx="${fmt(s * 0.10f)}" ry="${fmt(s * 0.045f)}" fill="$fBg" fill-opacity="$fBgOp"/><circle cx="${fmt(s * 0.5f)}" cy="${fmt(s * 0.06f)}" r="${fmt(s * 0.034f)}" fill="$fAc" fill-opacity="$fAcOp"/><rect x="${fmt(s * 0.14f)}" y="${fmt(s * 0.08f)}" width="${fmt(s * 0.72f)}" height="${fmt(s * 0.10f)}" rx="${fmt(s * 0.025f)}" fill="$fBg" fill-opacity="$fBgOp"/><rect x="${fmt(s * 0.18f)}" y="${fmt(s * 0.16f)}" width="${fmt(s * 0.64f)}" height="${fmt(top - s * 0.18f)}" rx="${fmt(s * 0.035f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><rect x="${fmt(s * 0.18f)}" y="${fmt(top + fh * 0.08f)}" width="${fmt(s * 0.64f)}" height="${fmt(fh * 0.78f)}" rx="${fmt(s * 0.03f)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.COFFEE_CUP -> out.append("""<rect x="${fmt(s * 0.20f)}" y="${fmt(s * 0.08f)}" width="${fmt(s * 0.60f)}" height="${fmt(top - s * 0.12f)}" rx="${fmt(s * 0.08f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><rect x="${fmt(s * 0.14f)}" y="${fmt(top - s * 0.045f)}" width="${fmt(s * 0.72f)}" height="${fmt(s * 0.048f)}" rx="${fmt(s * 0.024f)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.DELIVERY_SCOOTER -> out.append("""<rect x="${fmt(s * 0.20f)}" y="${fmt(s * 0.04f)}" width="${fmt(s * 0.60f)}" height="${fmt(top - s * 0.06f)}" rx="${fmt(s * 0.035f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><rect x="${fmt(s * 0.20f)}" y="${fmt(top - fh * 0.04f)}" width="${fmt(s * 0.60f)}" height="${fmt(fh * 0.68f)}" fill="$fBg" fill-opacity="$fBgOp"/><circle cx="${fmt(s * 0.30f)}" cy="${fmt(s * 0.94f)}" r="${fmt(s * 0.07f)}" fill="$fBg" fill-opacity="$fBgOp"/><circle cx="${fmt(s * 0.70f)}" cy="${fmt(s * 0.94f)}" r="${fmt(s * 0.07f)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.CHEF_HAT -> out.append("""<circle cx="${fmt(s * 0.38f)}" cy="${fmt(s * 0.09f)}" r="${fmt(s * 0.08f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="${fmt(s * 0.017f)}"/><circle cx="${fmt(s * 0.50f)}" cy="${fmt(s * 0.06f)}" r="${fmt(s * 0.09f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="${fmt(s * 0.017f)}"/><circle cx="${fmt(s * 0.62f)}" cy="${fmt(s * 0.09f)}" r="${fmt(s * 0.08f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="${fmt(s * 0.017f)}"/><rect x="${fmt(s * 0.18f)}" y="${fmt(s * 0.12f)}" width="${fmt(s * 0.64f)}" height="${fmt(s * 0.82f)}" rx="${fmt(s * 0.04f)}" fill="none" stroke="$fBg" stroke-opacity="$fBgOp" stroke-width="$sw"/><rect x="${fmt(s * 0.18f)}" y="${fmt(top)}" width="${fmt(s * 0.64f)}" height="${fmt(s * 0.94f - top)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
                FrameStyle.NOTCH_BAR -> out.append("""<polygon points="${fmt(s * 0.5f)},${fmt(top - fh * 0.06f)} ${fmt(s * 0.44f)},${fmt(top + fh * 0.14f)} ${fmt(s * 0.56f)},${fmt(top + fh * 0.14f)}" fill="$fBg" fill-opacity="$fBgOp"/><rect x="${fmt(s * 0.12f)}" y="${fmt(top + fh * 0.10f)}" width="${fmt(s * 0.76f)}" height="${fmt(fh * 0.80f)}" rx="${fmt(s * 0.03f)}" fill="$fBg" fill-opacity="$fBgOp"/>""")
            }
            val frameText = style.frame.text.trim()
            if (frameText.isNotEmpty()) {
                out.append("""<text x="${fmt(sizePx / 2f)}" y="${fmt(top + fh * 0.5f)}" fill="${hex(style.frame.textColor)}" fill-opacity="${alpha(style.frame.textColor)}" font-family="'Plus Jakarta Sans', 'Inter', sans-serif" font-size="${fmt(fh * 0.40f)}" font-weight="700" text-anchor="middle" dominant-baseline="central">${escapeXml(frameText)}</text>""")
            }
        }
        out.append("</svg>")
        return out.toString()
    }

    private fun finderRingSvgPath(x: Float, y: Float, s: Float, eyeStyle: EyeStyle): String = when (eyeStyle) {
        EyeStyle.SQUARE ->
            "${rectSvgPath(x, y, 7 * s, 7 * s)} ${rectSvgPath(x + s, y + s, 5 * s, 5 * s)}"
        EyeStyle.ROUNDED ->
            "${roundedCornerSvgPath(x, y, 7 * s, 7 * s, 1.8f * s, 1.8f * s, 1.8f * s, 1.8f * s)} ${roundedCornerSvgPath(x + s, y + s, 5 * s, 5 * s, 1.1f * s, 1.1f * s, 1.1f * s, 1.1f * s)}"
        EyeStyle.SQUIRCLE ->
            "${roundedCornerSvgPath(x, y, 7 * s, 7 * s, 2.55f * s, 2.55f * s, 2.55f * s, 2.55f * s)} ${roundedCornerSvgPath(x + s, y + s, 5 * s, 5 * s, 1.7f * s, 1.7f * s, 1.7f * s, 1.7f * s)}"
        EyeStyle.CIRCLE -> {
            val cx = x + 3.5f * s
            val cy = y + 3.5f * s
            "${circleSvgPath(cx, cy, 3.5f * s)} ${circleSvgPath(cx, cy, 2.5f * s)}"
        }
        EyeStyle.LEAF ->
            "${roundedCornerSvgPath(x, y, 7 * s, 7 * s, 2.8f * s, 0.4f * s, 2.8f * s, 0.4f * s)} ${roundedCornerSvgPath(x + s, y + s, 5 * s, 5 * s, 1.9f * s, 0.25f * s, 1.9f * s, 0.25f * s)}"
        EyeStyle.DOT_RING ->
            "${roundedCornerSvgPath(x, y, 7 * s, 7 * s, 2.1f * s, 2.1f * s, 2.1f * s, 2.1f * s)} ${roundedCornerSvgPath(x + s, y + s, 5 * s, 5 * s, 1.4f * s, 1.4f * s, 1.4f * s, 1.4f * s)}"
    }

    private fun rectSvgPath(x: Float, y: Float, w: Float, h: Float): String =
        "M${fmt(x)},${fmt(y)} h${fmt(w)} v${fmt(h)} h${fmt(-w)} Z"

    private fun circleSvgPath(cx: Float, cy: Float, r: Float): String =
        "M${fmt(cx - r)},${fmt(cy)} a${fmt(r)},${fmt(r)} 0 1,0 ${fmt(2 * r)},0 a${fmt(r)},${fmt(r)} 0 1,0 ${fmt(-2 * r)},0 Z"

    private fun roundedCornerSvgPath(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        tl: Float,
        tr: Float,
        br: Float,
        bl: Float
    ): String = buildString {
        append("M${fmt(x + tl)},${fmt(y)} ")
        append("L${fmt(x + w - tr)},${fmt(y)} ")
        if (tr > 0f) append("A${fmt(tr)},${fmt(tr)} 0 0 1 ${fmt(x + w)},${fmt(y + tr)} ")
        append("L${fmt(x + w)},${fmt(y + h - br)} ")
        if (br > 0f) append("A${fmt(br)},${fmt(br)} 0 0 1 ${fmt(x + w - br)},${fmt(y + h)} ")
        append("L${fmt(x + bl)},${fmt(y + h)} ")
        if (bl > 0f) append("A${fmt(bl)},${fmt(bl)} 0 0 1 ${fmt(x)},${fmt(y + h - bl)} ")
        append("L${fmt(x)},${fmt(y + tl)} ")
        if (tl > 0f) append("A${fmt(tl)},${fmt(tl)} 0 0 1 ${fmt(x + tl)},${fmt(y)} ")
        append("Z")
    }

    private fun fmt(value: Float) = String.format(Locale.US, "%.2f", value)
    private fun hex(argb: Long) = "#%06X".format(Locale.US, argb.toInt() and 0xFFFFFF)
    private fun alpha(argb: Long) = String.format(Locale.US, "%.2f", ((argb shr 24) and 0xFF) / 255f)
    private fun escapeXml(value: String) = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
