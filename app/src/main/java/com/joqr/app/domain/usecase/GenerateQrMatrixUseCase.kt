// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.domain.usecase

import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import com.joqr.app.domain.model.ErrorCorrection
import java.nio.charset.StandardCharsets
import javax.inject.Inject

data class QrMatrix(val modules: BooleanArray, val dimension: Int)

class GenerateQrMatrixUseCase @Inject constructor() {
    operator fun invoke(payload: String, errorCorrection: ErrorCorrection): QrMatrix {
        require(payload.isNotEmpty()) { "QR payload must not be empty" }
        val level = when (errorCorrection) {
            ErrorCorrection.L -> ErrorCorrectionLevel.L
            ErrorCorrection.M -> ErrorCorrectionLevel.M
            ErrorCorrection.Q -> ErrorCorrectionLevel.Q
            ErrorCorrection.H -> ErrorCorrectionLevel.H
        }
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to StandardCharsets.UTF_8.name(),
            EncodeHintType.ERROR_CORRECTION to level,
            EncodeHintType.MARGIN to 0
        )
        val bitMatrix = try {
            Encoder.encode(payload, level, hints).matrix
        } catch (e: WriterException) {
            throw IllegalArgumentException("Unable to encode payload: ${e.message}", e)
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("Payload is too large for a QR code", e)
        }
        val size = bitMatrix.width
        val modules = BooleanArray(size * size) { index -> bitMatrix[index % size, index / size].toInt() == 1 }
        return QrMatrix(modules, size)
    }
}
