// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.joqr.app.domain.model.ScannabilityReport
import javax.inject.Inject

data class ImageData(val width: Int, val height: Int, val pixels: IntArray)

interface QrDecoder {
    fun decode(image: ImageData): String?
}

class ZxingQrDecoder @Inject constructor() : QrDecoder {
    override fun decode(image: ImageData): String? = try {
        val source = RGBLuminanceSource(image.width, image.height, image.pixels)
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
        )
        QRCodeReader().decode(bitmap, hints)?.text
    } catch (_: Exception) {
        try {
            @Suppress("DEPRECATION")
            MultiFormatReader().decode(
                BinaryBitmap(HybridBinarizer(RGBLuminanceSource(image.width, image.height, image.pixels)))
            )?.text
        } catch (_: Exception) {
            null
        }
    }
}

class CheckScannabilityUseCase @Inject constructor(private val decoder: QrDecoder) {
    operator fun invoke(image: ImageData, expectedPayload: String): ScannabilityReport {
        if (image.width <= 0 || image.height <= 0 || image.pixels.size != image.width * image.height) {
            return ScannabilityReport(false, null, "Invalid image data")
        }
        val decoded = decoder.decode(image)
            ?: return ScannabilityReport(false, null, "No QR code could be decoded")
        return if (decoded == expectedPayload) {
            ScannabilityReport(true, decoded)
        } else {
            ScannabilityReport(false, decoded, "Decoded content does not match")
        }
    }
}
