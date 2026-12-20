// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import com.joqr.app.domain.model.FrameStyle
import com.joqr.app.domain.model.QrRenderRequest
import com.joqr.app.domain.usecase.GenerateQrMatrixUseCase
import javax.inject.Inject

class QrRenderEngine @Inject constructor(
    private val generateQrMatrix: GenerateQrMatrixUseCase
) {
    fun geometryFor(request: QrRenderRequest, resolutionPx: Int): QrGeometry {
        val matrix = generateQrMatrix(request.payload, request.style.effectiveErrorCorrection)
        return QrGeometry(
            matrix = matrix.modules,
            dimension = matrix.dimension,
            quietZone = request.style.quietZone.coerceIn(0, 12),
            canvasSize = resolutionPx.toFloat(),
            hasFrame = request.style.frame.style != FrameStyle.NONE,
            frameQrScale = request.style.frame.qrScale,
            frameStyle = request.style.frame.style
        )
    }

    fun render(request: QrRenderRequest, resolutionPx: Int, logoBitmap: Bitmap? = null): Bitmap {
        val geometry = geometryFor(request, resolutionPx)
        val bitmap = Bitmap.createBitmap(resolutionPx, resolutionPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (request.style.transparentBackground) bitmap.eraseColor(Color.TRANSPARENT)
        canvas.drawStyledQr(
            QrDrawSpec(
                style = request.style,
                logo = logoBitmap,
                logoPixelWidth = logoBitmap?.width ?: 0,
                logoPixelHeight = logoBitmap?.height ?: 0
            ),
            geometry
        )
        return bitmap
    }
}

fun bitmapToImageData(bitmap: Bitmap): ImageData {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    return ImageData(bitmap.width, bitmap.height, pixels)
}
