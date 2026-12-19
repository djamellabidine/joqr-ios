// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app

import com.google.common.truth.Truth.assertThat
import com.joqr.app.domain.model.QrContent
import com.joqr.app.domain.model.WifiEncryption
import com.joqr.app.domain.usecase.BuildQrPayloadUseCase
import org.junit.Test

class QrPayloadTest {
    private val builder = BuildQrPayloadUseCase()

    @Test
    fun url_is_passed_through() {
        assertThat(builder(QrContent.Url("https://joqr.app"))).isEqualTo("https://joqr.app")
    }

    @Test
    fun wifi_escapes_special_characters_and_includes_encryption() {
        val payload = builder(QrContent.Wifi("My;Network", "p:a,ss\\word", WifiEncryption.WPA, true))
        assertThat(payload).isEqualTo("WIFI:T:WPA;S:My\\;Network;P:p\\:a\\,ss\\\\word;H:true;;")
    }

    @Test
    fun open_wifi_allows_empty_password() {
        val wifi = QrContent.Wifi("Guest", "", WifiEncryption.NONE, false)
        assertThat(builder.isValid(wifi)).isTrue()
        assertThat(builder(wifi)).isEqualTo("WIFI:T:nopass;S:Guest;;")
    }

    @Test
    fun secured_wifi_requires_password() {
        val wifi = QrContent.Wifi("Home", "", WifiEncryption.WPA, false)
        assertThat(builder.isValid(wifi)).isFalse()
    }

    @Test
    fun vcard_contains_required_fields() {
        val payload = builder(QrContent.VCard("Ada Lovelace", "Analytical Engines", title = "Engineer", phone = "+441234567890"))
        assertThat(payload).startsWith("BEGIN:VCARD\nVERSION:3.0")
        assertThat(payload).contains("FN:Ada Lovelace")
        assertThat(payload).contains("ORG:Analytical Engines")
        assertThat(payload).endsWith("END:VCARD")
    }

    @Test
    fun email_phone_sms_and_geo_formats() {
        assertThat(builder(QrContent.Email("a@b.com", "Hi there", "Hello")))
            .isEqualTo("mailto:a@b.com?subject=Hi%20there&body=Hello")
        assertThat(builder(QrContent.Email("a@b.com", "", "")))
            .isEqualTo("mailto:a@b.com")
        assertThat(builder(QrContent.Phone("+1 (555) 123-4567"))).isEqualTo("tel:+15551234567")
        assertThat(builder(QrContent.Sms("+15551234567", "Hi"))).isEqualTo("SMSTO:+15551234567:Hi")
        assertThat(builder(QrContent.Geo(51.5, -0.12))).isEqualTo("geo:51.5000000,-0.1200000")
    }

    @Test
    fun event_contains_iso_dates() {
        val payload = builder(QrContent.Event("Standup", "20261225T090000Z", "20261225T093000Z", "Room 1"))
        assertThat(payload).contains("DTSTART:20261225T090000Z")
        assertThat(payload).contains("LOCATION:Room 1")
    }

    @Test
    fun validation_rejects_bad_values() {
        assertThat(builder.isValid(QrContent.Url("ftp://x"))).isFalse()
        assertThat(builder.isValid(QrContent.Url("https://"))).isFalse()
        assertThat(builder.isValid(QrContent.Url("https://example.com"))).isTrue()
        assertThat(builder.isValid(QrContent.Email("nope", "", ""))).isFalse()
        assertThat(builder.isValid(QrContent.Email("a.b@nodot", "", ""))).isFalse()
        assertThat(builder.isValid(QrContent.Email("user@example.com", "", ""))).isTrue()
        assertThat(builder.isValid(QrContent.Geo(91.0, 0.0))).isFalse()
        assertThat(builder.isValid(QrContent.Geo(Double.NaN, 0.0))).isFalse()
        assertThat(builder.isValid(QrContent.Text("مرحبا JoQR"))).isTrue()
    }
}
