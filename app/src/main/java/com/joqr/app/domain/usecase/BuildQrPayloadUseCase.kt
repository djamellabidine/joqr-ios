// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.domain.usecase

import com.joqr.app.domain.model.QrContent
import com.joqr.app.domain.model.WifiEncryption
import com.joqr.app.domain.model.isValidLatitude
import com.joqr.app.domain.model.isValidLongitude
import java.util.Locale
import javax.inject.Inject

class BuildQrPayloadUseCase @Inject constructor() {
    operator fun invoke(content: QrContent): String = when (content) {
        is QrContent.Url -> content.url.trim()
        is QrContent.Text -> content.text
        is QrContent.Wifi -> buildList {
            add("WIFI:")
            val auth = if (content.encryption == WifiEncryption.NONE) "nopass" else content.encryption.name
            add("T:$auth;")
            add("S:${escape(content.ssid)};")
            if (content.encryption != WifiEncryption.NONE) add("P:${escape(content.password)};")
            if (content.hidden) add("H:true;")
            add(";")
        }.joinToString("")
        is QrContent.VCard -> buildList {
            add("BEGIN:VCARD")
            add("VERSION:3.0")
            add("N:${escape(content.name)}")
            add("FN:${escape(content.name)}")
            if (content.organization.isNotBlank()) add("ORG:${escape(content.organization)}")
            if (content.title.isNotBlank()) add("TITLE:${escape(content.title)}")
            if (content.phone.isNotBlank()) add("TEL:${escape(content.phone)}")
            if (content.email.isNotBlank()) add("EMAIL:${escape(content.email)}")
            if (content.website.isNotBlank()) add("URL:${escape(content.website)}")
            if (content.note.isNotBlank()) add("NOTE:${escape(content.note)}")
            add("END:VCARD")
        }.joinToString("\n")
        is QrContent.Email -> buildString {
            append("mailto:")
            append(content.address.trim())
            val params = buildList {
                if (content.subject.isNotBlank()) add("subject=${encode(content.subject)}")
                if (content.body.isNotBlank()) add("body=${encode(content.body)}")
            }
            if (params.isNotEmpty()) {
                append('?')
                append(params.joinToString("&"))
            }
        }
        is QrContent.Phone -> "tel:${content.number.filter { it.isDigit() || it == '+' }}"
        is QrContent.Sms -> "SMSTO:${content.number}:${content.message}"
        is QrContent.Geo -> "geo:${String.format(Locale.US, "%.7f", content.latitude)},${String.format(Locale.US, "%.7f", content.longitude)}${if (content.label.isBlank()) "" else "?q=${encode(content.label)}"}"
        is QrContent.Event -> buildList {
            add("BEGIN:VEVENT")
            add("SUMMARY:${escape(content.title)}")
            add("DTSTART:${content.startUtc}")
            add("DTEND:${content.endUtc}")
            if (content.location.isNotBlank()) add("LOCATION:${escape(content.location)}")
            if (content.description.isNotBlank()) add("DESCRIPTION:${escape(content.description)}")
            add("END:VEVENT")
        }.joinToString("\n")
    }

    fun isValid(content: QrContent): Boolean = when (content) {
        is QrContent.Url -> content.url.trim().let {
            val rest = when {
                it.startsWith("https://", true) -> it.drop(8)
                it.startsWith("http://", true) -> it.drop(7)
                else -> ""
            }
            rest.isNotBlank() && !rest.contains(' ')
        }
        is QrContent.Text -> content.text.isNotBlank()
        is QrContent.Wifi -> content.ssid.isNotBlank() && (content.encryption == WifiEncryption.NONE || content.password.isNotBlank())
        is QrContent.VCard -> content.name.isNotBlank()
        is QrContent.Email -> content.address.trim().let { email ->
            val parts = email.split('@')
            parts.size == 2 &&
                parts[0].isNotBlank() &&
                parts[1].contains('.') &&
                !parts[1].startsWith('.') &&
                !parts[1].endsWith('.') &&
                !email.contains(' ')
        }
        is QrContent.Phone -> content.number.filter { it.isDigit() }.length >= 5
        is QrContent.Sms -> content.number.filter { it.isDigit() }.length >= 5
        is QrContent.Geo -> content.latitude.isValidLatitude() && content.longitude.isValidLongitude()
        is QrContent.Event -> content.title.isNotBlank() && content.startUtc.isNotBlank() && content.endUtc.isNotBlank()
    }

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace(":", "\\:")
        .replace("\n", "\\n")

    private fun encode(value: String): String = java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
