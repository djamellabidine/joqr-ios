// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.qr

import kotlin.math.min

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
    val frameQrScale: Float = 1.0f
) {
    val frameHeight: Float = if (hasFrame) canvasSize * FRAME_RATIO else 0f
    private val frameTopMargin: Float = if (hasFrame) canvasSize * FRAME_TOP_MARGIN_RATIO else 0f
    private val availableQrSize: Float = canvasSize - frameHeight - frameTopMargin
    val qrSize: Float = if (hasFrame) availableQrSize * frameQrScale.coerceIn(0.65f, 1.0f) else canvasSize
    val qrLeft: Float = (canvasSize - qrSize) / 2f
    val qrTop: Float = if (hasFrame) frameTopMargin + (availableQrSize - qrSize) / 2f else 0f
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
