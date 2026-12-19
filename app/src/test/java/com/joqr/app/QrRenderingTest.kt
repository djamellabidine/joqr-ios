// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app

import com.google.common.truth.Truth.assertThat
import com.joqr.app.data.qr.CheckScannabilityUseCase
import com.joqr.app.data.qr.ImageData
import com.joqr.app.data.qr.QrDecoder
import com.joqr.app.data.qr.QrGeometry
import com.joqr.app.domain.model.ErrorCorrection
import com.joqr.app.domain.model.EyeStyle
import com.joqr.app.domain.model.FrameExamples
import com.joqr.app.domain.model.FrameStyle
import com.joqr.app.domain.model.LogoStyle
import com.joqr.app.domain.model.ModuleShape
import com.joqr.app.domain.model.QrStyle
import com.joqr.app.domain.usecase.GenerateQrMatrixUseCase
import org.junit.Test

class QrRenderingTest {
    private val generator = GenerateQrMatrixUseCase()

    @Test
    fun matrix_has_expected_dimensions_and_finder_patterns() {
        val matrix = generator("HELLO JoQR", ErrorCorrection.M)
        assertThat(matrix.dimension).isAtLeast(21)
        assertThat(matrix.modules.size).isEqualTo(matrix.dimension * matrix.dimension)
        assertThat(matrix.modules[0]).isTrue()
        assertThat(matrix.modules[matrix.dimension - 1]).isTrue()
        assertThat(matrix.modules[(matrix.dimension - 1) * matrix.dimension]).isTrue()
        assertThat(matrix.modules[7]).isFalse()
    }

    @Test
    fun higher_error_correction_yields_equal_or_larger_symbol() {
        val low = generator("https://joqr.app", ErrorCorrection.L)
        val high = generator("https://joqr.app", ErrorCorrection.H)
        assertThat(high.dimension).isAtLeast(low.dimension)
    }

    @Test(expected = IllegalArgumentException::class)
    fun empty_payload_is_rejected() {
        generator("", ErrorCorrection.M)
    }

    @Test
    fun geometry_accounts_for_quiet_zone_and_frame() {
        val matrix = generator("Geometry", ErrorCorrection.Q)
        val plain = QrGeometry(matrix.modules, matrix.dimension, 4, 1000f, false)
        assertThat(plain.totalModules).isEqualTo(matrix.dimension + 8)
        assertThat(plain.qrSize).isEqualTo(1000f)
        assertThat(plain.qrLeft).isEqualTo(0f)
        assertThat(plain.qrTop).isEqualTo(0f)

        val framed = QrGeometry(matrix.modules, matrix.dimension, 4, 1000f, true)
        assertThat(framed.frameHeight).isGreaterThan(0f)
        assertThat(framed.qrTop).isGreaterThan(0f)
        assertThat(framed.qrTop + framed.qrSize + framed.frameHeight).isWithin(0.01f).of(1000f)
        assertThat(framed.qrLeft).isWithin(0.01f).of((1000f - framed.qrSize) / 2f)
        assertThat(framed.qrCenterX).isWithin(0.01f).of(500f)
        assertThat(framed.logoBounds(0.2f).centerX).isWithin(0.01f).of(500f)
        assertThat(framed.frameTop).isWithin(0.01f).of(framed.qrTop + framed.qrSize)
    }

    @Test
    fun data_module_helper_excludes_finder_cells() {
        val matrix = generator("Liquid", ErrorCorrection.M)
        val g = QrGeometry(matrix.modules, matrix.dimension, 4, 1000f, false)
        assertThat(g.isDataModule(0, 0)).isFalse()
        assertThat(g.isDataModule(-1, 0)).isFalse()
        assertThat(g.isDataModule(matrix.dimension, 0)).isFalse()
    }

    @Test
    fun logo_padding_scales_proportionally_with_resolution() {
        val matrix = generator("Scale", ErrorCorrection.H)
        val small = QrGeometry(matrix.modules, matrix.dimension, 4, 360f, false)
        val large = QrGeometry(matrix.modules, matrix.dimension, 4, 4096f, false)
        val ratioSmall = small.scaledLogoPadding(12f) / small.qrSize
        val ratioLarge = large.scaledLogoPadding(12f) / large.qrSize
        assertThat(ratioLarge).isWithin(0.0001f).of(ratioSmall)
    }

    @Test
    fun logo_automatically_raises_effective_error_correction_to_high() {
        val style = QrStyle(
            errorCorrection = ErrorCorrection.L,
            logo = LogoStyle(enabled = true, autoRaiseErrorCorrection = true)
        )
        assertThat(style.effectiveErrorCorrection).isEqualTo(ErrorCorrection.H)
    }

    @Test
    fun all_module_shapes_eye_styles_and_frames_have_descriptions() {
        ModuleShape.entries.forEach { shape ->
            assertThat(shape.label).isNotEmpty()
            assertThat(shape.description).isNotEmpty()
        }
        EyeStyle.entries.forEach { eye ->
            assertThat(eye.label).isNotEmpty()
            assertThat(eye.description).isNotEmpty()
        }
        FrameStyle.entries.forEach { frame ->
            assertThat(frame.label).isNotEmpty()
            assertThat(frame.description).isNotEmpty()
        }
        assertThat(FrameStyle.entries.size).isAtLeast(10)
        assertThat(FrameExamples.all).isNotEmpty()
        assertThat(FrameExamples.all.map { it.id }.distinct().size).isEqualTo(FrameExamples.all.size)
        FrameExamples.all.forEach { ex ->
            assertThat(ex.title).isNotEmpty()
            assertThat(ex.config.text).isNotEmpty()
        }
    }

    @Test
    fun logo_bounds_are_centered_and_clamped() {
        val matrix = generator("Logo", ErrorCorrection.H)
        val g = QrGeometry(matrix.modules, matrix.dimension, 4, 1000f, false)
        val bounds = g.logoBounds(0.9f)
        assertThat(bounds.width).isEqualTo(1000f * 0.42f)
        assertThat(bounds.centerX).isEqualTo(500f)
        assertThat(bounds.centerY).isEqualTo(500f)
    }

    @Test
    fun scannability_requires_matching_payload() {
        val decoder = object : QrDecoder {
            override fun decode(image: ImageData): String? = if (image.width > 100) "expected" else null
        }
        val checker = CheckScannabilityUseCase(decoder)
        val image = ImageData(512, 512, IntArray(512 * 512))
        val ok = checker(image, "expected")
        val mismatch = checker(image, "other")
        val invalid = checker(ImageData(0, 0, IntArray(0)), "expected")

        assertThat(ok.scannable).isTrue()
        assertThat(ok.decodedPayload).isEqualTo("expected")
        assertThat(mismatch.scannable).isFalse()
        assertThat(mismatch.decodedPayload).isEqualTo("expected")
        assertThat(invalid.scannable).isFalse()
        assertThat(invalid.reason).isEqualTo("Invalid image data")
    }

    @Test
    fun frame_qr_scale_centers_qr_without_moving_frame_top() {
        val matrix = generator("FrameScale", ErrorCorrection.M)
        val full = QrGeometry(matrix.modules, matrix.dimension, 4, 1000f, true, 1.0f)
        val scaled = QrGeometry(matrix.modules, matrix.dimension, 4, 1000f, true, 0.80f)
        assertThat(scaled.frameTop).isWithin(0.01f).of(full.frameTop)
        assertThat(scaled.qrSize).isWithin(0.01f).of(full.qrSize * 0.80f)
        assertThat(scaled.qrCenterX).isWithin(0.01f).of(500f)
        assertThat(scaled.qrCenterY).isWithin(0.01f).of(full.qrCenterY)
    }

    @Test
    fun gradient_types_expose_descriptive_text() {
        assertThat(com.joqr.app.domain.model.GradientType.entries.all { it.description.isNotBlank() }).isTrue()
    }

    @Test
    fun undecodable_image_is_reported_as_risky() {
        val decoder = object : QrDecoder {
            override fun decode(image: ImageData): String? = null
        }
        val report = CheckScannabilityUseCase(decoder)(ImageData(256, 256, IntArray(256 * 256)), "payload")
        assertThat(report.scannable).isFalse()
        assertThat(report.decodedPayload).isNull()
    }
}
