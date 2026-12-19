// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app

import com.google.common.truth.Truth.assertThat
import com.joqr.app.domain.model.ColorHex
import com.joqr.app.domain.usecase.ParseBatchCsvUseCase
import org.junit.Test

class BatchCsvAndColorTest {
    private val parser = ParseBatchCsvUseCase()

    @Test
    fun parses_header_and_quoted_csv_rows() {
        val csv = listOf(
            "name,content",
            "\"Main, Site\",\"https://joqr.app\"",
            "\"Quote \"\"Test\"\"\",Hello World",
            ",https://missing-name.test"
        ).joinToString("\n")

        val result = parser(csv)
        assertThat(result.skippedRows).isEqualTo(0)
        assertThat(result.entries).hasSize(3)
        assertThat(result.entries[0].name).isEqualTo("Main__Site")
        assertThat(result.entries[0].payload).isEqualTo("https://joqr.app")
        assertThat(result.entries[1].name).isEqualTo("Quote__Test")
        assertThat(result.entries[1].payload).isEqualTo("Hello World")
        assertThat(result.entries[2].name).isEqualTo("qr_3")
        assertThat(result.entries[2].payload).isEqualTo("https://missing-name.test")
    }

    @Test
    fun deduplicates_names_and_skips_empty_payloads() {
        val csv = """
            name,content
            badge,https://a.test
            badge,https://b.test
            empty,
        """.trimIndent()

        val result = parser(csv)
        assertThat(result.skippedRows).isEqualTo(1)
        assertThat(result.entries.map { it.name }).containsExactly("badge", "badge_2").inOrder()
    }

    @Test
    fun parses_six_and_eight_digit_hex_colors() {
        assertThat(ColorHex.parseArgb("#4F46E5")).isEqualTo(0xFF4F46E5L)
        assertThat(ColorHex.parseArgb("8022D3EE")).isEqualTo(0x8022D3EEL)
        assertThat(ColorHex.parseArgb("invalid")).isNull()
        assertThat(ColorHex.formatArgb(0xFF4F46E5L)).isEqualTo("FF4F46E5")
    }
}
