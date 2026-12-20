// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.qr

import com.joqr.app.domain.model.FrameConfig
import com.joqr.app.domain.model.FrameStyle
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Pure normalized (0..1) inner QR slot + CTA label slot for a frame style.
 * Shared by QrGeometry, ComposeQrPainter, AndroidQrPainter, and SvgExporter
 * so the QR code is strictly centered inside every frame with zero overlap.
 */
data class FrameSlot(
    val innerLeft: Float,
    val innerTop: Float,
    val innerRight: Float,
    val innerBottom: Float,
    val textCenterY: Float,
    val textMaxWidth: Float,
    val textSizeRatio: Float,
    val italicSerif: Boolean = false,
    val textOnSolidBar: Boolean = true
) {
    val innerWidth: Float get() = innerRight - innerLeft
    val innerHeight: Float get() = innerBottom - innerTop
}

/**
 * Pure geometry for the styled QR renderer. Shared by the Compose preview,
 * Android Canvas/PDF renderer, and SVG exporter so all produce identical output.
 */
data class QrGeometry(
    val matrix: BooleanArray,
    val dimension: Int,
    val quietZone: Int,
    val canvasSize: Float,
    val hasFrame: Boolean,
    val frameQrScale: Float = 1.0f,
    val frameStyle: FrameStyle = if (hasFrame) FrameStyle.SIMPLE else FrameStyle.NONE
) {
    val slot: FrameSlot? = if (hasFrame) slotFor(frameStyle) else null

    val frameHeight: Float = if (hasFrame) canvasSize * FRAME_RATIO else 0f
    private val frameTopMargin: Float = if (hasFrame) canvasSize * FRAME_TOP_MARGIN_RATIO else 0f
    private val availableQrSize: Float = canvasSize - frameHeight - frameTopMargin

    val qrSize: Float = if (slot != null) {
        min(slot.innerWidth, slot.innerHeight) * canvasSize * frameQrScale.coerceIn(0.65f, 1.0f)
    } else if (hasFrame) {
        availableQrSize * frameQrScale.coerceIn(0.65f, 1.0f)
    } else {
        canvasSize
    }

    val qrLeft: Float = (canvasSize - qrSize) / 2f
    val qrTop: Float = if (slot != null) {
        ((slot.innerTop + slot.innerBottom) / 2f) * canvasSize - qrSize / 2f
    } else if (hasFrame) {
        frameTopMargin + (availableQrSize - qrSize) / 2f
    } else {
        0f
    }

    val qrCenterX: Float = qrLeft + qrSize / 2f
    val qrCenterY: Float = qrTop + qrSize / 2f
    val totalModules: Int = dimension + quietZone * 2
    val moduleSize: Float = qrSize / totalModules
    val frameTop: Float = canvasSize - frameHeight

    fun moduleLeft(col: Int): Float = qrLeft + (col + quietZone) * moduleSize
    fun moduleTop(row: Int): Float = qrTop + (row + quietZone) * moduleSize

    fun isDataModule(col: Int, row: Int): Boolean {
        if (col !in 0 until dimension || row !in 0 until dimension) return false
        if (isFinderCell(col, row)) return false
        return matrix[row * dimension + col]
    }

    fun isFinderCell(col: Int, row: Int): Boolean {
        val n = dimension
        fun inBlock(c: Int, r: Int, left: Int, top: Int) =
            c in (left - 1)..(left + 7) && r in (top - 1)..(top + 7)
        return inBlock(col, row, 0, 0) ||
            inBlock(col, row, n - 7, 0) ||
            inBlock(col, row, 0, n - 7)
    }

    fun logoBounds(sizeFraction: Float): QrRect {
        val size = min(qrSize * sizeFraction.coerceIn(0.05f, 0.42f), qrSize * 0.42f)
        val left = qrLeft + (qrSize - size) / 2f
        val top = qrTop + (qrSize - size) / 2f
        return QrRect(left, top, left + size, top + size)
    }

    fun scaledLogoPadding(paddingReferencePx: Float): Float =
        paddingReferencePx.coerceAtLeast(0f) * (qrSize / LOGO_PADDING_REFERENCE_PX)

    companion object {
        const val FRAME_RATIO = 0.17f
        const val FRAME_TOP_MARGIN_RATIO = 0.03f
        const val LOGO_PADDING_REFERENCE_PX = 360f

        /**
         * Symmetric, centered inner QR slots for every one of the 17 frames.
         * Guaranteed: (innerLeft + innerRight) / 2 == 0.5f, and generous padding
         * from all frame borders, bars, hats, bows, flaps, and labels.
         */
        fun slotFor(style: FrameStyle): FrameSlot = when (style) {
            FrameStyle.NONE -> FrameSlot(0f, 0f, 1f, 1f, 0.92f, 0.8f, 0.06f)
            // Box: x=0.14..0.86, y=0.06..0.94, bottom bar y=0.78..0.94
            FrameStyle.SIMPLE -> FrameSlot(0.18f, 0.10f, 0.82f, 0.74f, 0.86f, 0.64f, 0.068f)
            // Top bubble y=0.05..0.18 + tip 0.23; QR box x=0.15..0.85, y=0.25..0.93
            FrameStyle.TOP_BUBBLE -> FrameSlot(0.19f, 0.29f, 0.81f, 0.89f, 0.115f, 0.48f, 0.062f)
            // QR box x=0.15..0.85, y=0.06..0.72; bottom bubble y=0.79..0.93
            FrameStyle.BOTTOM_BUBBLE -> FrameSlot(0.19f, 0.10f, 0.81f, 0.68f, 0.86f, 0.52f, 0.062f)
            // QR box x=0.15..0.85, y=0.06..0.72; pill badge y=0.79..0.93
            FrameStyle.PILL_BADGE -> FrameSlot(0.19f, 0.10f, 0.81f, 0.68f, 0.86f, 0.44f, 0.056f)
            // QR card strictly above envelope V-flap (flap peaks at y=0.58)
            FrameStyle.ENVELOPE -> FrameSlot(0.24f, 0.07f, 0.76f, 0.55f, 0.80f, 0.62f, 0.066f)
            // Clean QR above serif script + curved underline
            FrameStyle.SCRIPT_TEXT -> FrameSlot(0.19f, 0.06f, 0.81f, 0.68f, 0.80f, 0.74f, 0.095f, italicSerif = true, textOnSolidBar = false)
            // Centered QR with curved arrow on left margin, script below
            FrameStyle.CURVED_ARROW -> FrameSlot(0.21f, 0.06f, 0.79f, 0.68f, 0.82f, 0.72f, 0.088f, italicSerif = true, textOnSolidBar = false)
            // Box x=0.15..0.85, y=0.06..0.76, plain bold text below
            FrameStyle.PLAIN_BOTTOM -> FrameSlot(0.19f, 0.10f, 0.81f, 0.72f, 0.875f, 0.70f, 0.074f, textOnSolidBar = false)
            // Handle y=0.05..0.21; bag x=0.19..0.81, y=0.20..0.94, bar y=0.79..0.94
            FrameStyle.SHOPPING_BAG -> FrameSlot(0.23f, 0.24f, 0.77f, 0.75f, 0.865f, 0.54f, 0.060f)
            // Rays outside; box x=0.18..0.82, y=0.08..0.90, bar y=0.75..0.90
            FrameStyle.SPEED_LINES -> FrameSlot(0.22f, 0.12f, 0.78f, 0.71f, 0.825f, 0.54f, 0.058f)
            // Side cup x=0.05..0.19; centered bag x=0.23..0.77, y=0.20..0.90, bar y=0.76..0.90
            FrameStyle.TAKEAWAY_BAG -> FrameSlot(0.27f, 0.30f, 0.73f, 0.73f, 0.83f, 0.46f, 0.052f)
            // Bow y=0.07..0.20; ribbon y=0.21..0.35; box x=0.20..0.80, y=0.35..0.91
            FrameStyle.GIFT_BOX -> FrameSlot(0.24f, 0.39f, 0.76f, 0.87f, 0.28f, 0.60f, 0.060f)
            // Steam y=0.06..0.21; cup x=0.23..0.77, y=0.25..0.75; saucer y=0.75..0.81; label y=0.90
            FrameStyle.COFFEE_CUP -> FrameSlot(0.27f, 0.29f, 0.73f, 0.71f, 0.90f, 0.66f, 0.070f, textOnSolidBar = false)
            // Cargo box x=0.24..0.76, y=0.10..0.67, bar y=0.55..0.67; scooter wheels below
            FrameStyle.DELIVERY_SCOOTER -> FrameSlot(0.28f, 0.14f, 0.72f, 0.52f, 0.61f, 0.44f, 0.048f)
            // Chef hat y=0.06..0.31; box x=0.20..0.80, y=0.31..0.93, bar y=0.80..0.93
            FrameStyle.CHEF_HAT -> FrameSlot(0.24f, 0.35f, 0.76f, 0.76f, 0.865f, 0.52f, 0.056f)
            // Clean QR above dark footer bar with upward notch
            FrameStyle.NOTCH_BAR -> FrameSlot(0.19f, 0.06f, 0.81f, 0.68f, 0.855f, 0.66f, 0.066f)
        }

        /** WCAG relative luminance (0.0 = black, 1.0 = white) for an ARGB color. */
        fun relativeLuminance(argb: Long): Double {
            fun channel(shift: Int): Double {
                val c = ((argb shr shift) and 0xFFL) / 255.0
                return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
        }

        /** WCAG contrast ratio between two ARGB colors (1.0 .. 21.0). */
        fun contrastRatio(a: Long, b: Long): Double {
            val l1 = relativeLuminance(a)
            val l2 = relativeLuminance(b)
            return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
        }

        /** Returns crisp black or white depending on which contrasts more with [backgroundArgb]. */
        fun highContrastColor(backgroundArgb: Long): Long {
            val lum = relativeLuminance(backgroundArgb)
            return if (lum > 0.42) 0xFF000000L else 0xFFFFFFFFL
        }

        /**
         * Resolves the readable "SCAN ME" color for any frame:
         * - Filled-bar frames use [FrameConfig.textColor] if readable against [FrameConfig.backgroundColor],
         *   otherwise adapt to black or white.
         * - Open-text frames (no bar behind text: SCRIPT_TEXT, CURVED_ARROW, PLAIN_BOTTOM, COFFEE_CUP)
         *   use [FrameConfig.backgroundColor] if readable against [canvasBackgroundColor], otherwise adapt.
         */
        fun resolveFrameTextColor(frame: FrameConfig, canvasBackgroundColor: Long): Long {
            val slot = slotFor(frame.style)
            return if (slot.textOnSolidBar) {
                if (contrastRatio(frame.textColor, frame.backgroundColor) >= 2.2) {
                    frame.textColor
                } else {
                    highContrastColor(frame.backgroundColor)
                }
            } else {
                if (contrastRatio(frame.backgroundColor, canvasBackgroundColor) >= 2.2) {
                    frame.backgroundColor
                } else {
                    highContrastColor(canvasBackgroundColor)
                }
            }
        }

        /** Resolves a frame accent/badge detail color so it always stands out against [frameBackground]. */
        fun resolveFrameAccentColor(frameAccent: Long, frameBackground: Long): Long =
            if (contrastRatio(frameAccent, frameBackground) >= 1.8) frameAccent else highContrastColor(frameBackground)
    }
}

data class QrRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

fun QrGeometry.isUnderLogo(col: Int, row: Int, logo: QrRect, paddingFraction: Float = 0f): Boolean {
    val left = moduleLeft(col) - paddingFraction * moduleSize
    val top = moduleTop(row) - paddingFraction * moduleSize
    val right = left + moduleSize * (1 + paddingFraction * 2)
    val bottom = top + moduleSize * (1 + paddingFraction * 2)
    return right > logo.left && left < logo.right && bottom > logo.top && top < logo.bottom
}
