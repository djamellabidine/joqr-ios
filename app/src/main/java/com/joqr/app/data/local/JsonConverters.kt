// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.local

import com.joqr.app.domain.model.ContentType
import com.joqr.app.domain.model.ErrorCorrection
import com.joqr.app.domain.model.EyeStyle
import com.joqr.app.domain.model.FrameConfig
import com.joqr.app.domain.model.FrameStyle
import com.joqr.app.domain.model.GradientSpec
import com.joqr.app.domain.model.GradientType
import com.joqr.app.domain.model.LogoBackgroundMode
import com.joqr.app.domain.model.LogoShape
import com.joqr.app.domain.model.LogoStyle
import com.joqr.app.domain.model.ModuleShape
import com.joqr.app.domain.model.QrContent
import com.joqr.app.domain.model.QrStyle
import com.joqr.app.domain.model.WifiEncryption
import org.json.JSONObject
import javax.inject.Inject

class JsonConverters @Inject constructor() {
    fun contentToJson(content: QrContent): String = JSONObject().apply {
        put("type", content.type.name)
        when (content) {
            is QrContent.Url -> put("url", content.url)
            is QrContent.Text -> put("text", content.text)
            is QrContent.Wifi -> {
                put("ssid", content.ssid); put("password", content.password)
                put("encryption", content.encryption.name); put("hidden", content.hidden)
            }
            is QrContent.VCard -> {
                put("name", content.name); put("organization", content.organization)
                put("title", content.title); put("phone", content.phone)
                put("email", content.email); put("website", content.website); put("note", content.note)
            }
            is QrContent.Email -> {
                put("address", content.address); put("subject", content.subject); put("body", content.body)
            }
            is QrContent.Phone -> put("number", content.number)
            is QrContent.Sms -> { put("number", content.number); put("message", content.message) }
            is QrContent.Geo -> {
                put("latitude", content.latitude); put("longitude", content.longitude); put("label", content.label)
            }
            is QrContent.Event -> {
                put("title", content.title); put("startUtc", content.startUtc); put("endUtc", content.endUtc)
                put("location", content.location); put("description", content.description)
            }
        }
    }.toString()

    fun jsonToContent(json: String): QrContent {
        val o = JSONObject(json)
        return when (runCatching { ContentType.valueOf(o.getString("type")) }.getOrDefault(ContentType.TEXT)) {
            ContentType.URL -> QrContent.Url(o.optString("url"))
            ContentType.TEXT -> QrContent.Text(o.optString("text"))
            ContentType.WIFI -> QrContent.Wifi(
                o.optString("ssid"), o.optString("password"),
                runCatching { WifiEncryption.valueOf(o.optString("encryption", "WPA")) }.getOrDefault(WifiEncryption.WPA),
                o.optBoolean("hidden")
            )
            ContentType.VCARD -> QrContent.VCard(
                o.optString("name"), o.optString("organization"), o.optString("title"),
                o.optString("phone"), o.optString("email"), o.optString("website"), o.optString("note")
            )
            ContentType.EMAIL -> QrContent.Email(o.optString("address"), o.optString("subject"), o.optString("body"))
            ContentType.PHONE -> QrContent.Phone(o.optString("number"))
            ContentType.SMS -> QrContent.Sms(o.optString("number"), o.optString("message"))
            ContentType.GEO -> QrContent.Geo(o.optDouble("latitude"), o.optDouble("longitude"), o.optString("label"))
            ContentType.EVENT -> QrContent.Event(
                o.optString("title"), o.optString("startUtc"), o.optString("endUtc"),
                o.optString("location"), o.optString("description")
            )
        }
    }

    fun styleToJson(style: QrStyle): String = JSONObject().apply {
        put("moduleShape", style.moduleShape.name)
        put("eyeStyle", style.eyeStyle.name)
        put("foregroundColor", style.foregroundColor)
        put("backgroundColor", style.backgroundColor)
        put("transparentBackground", style.transparentBackground)
        put("errorCorrection", style.errorCorrection.name)
        put("quietZone", style.quietZone)
        put("sizeDp", style.sizeDp)
        put("elevatedPreview", style.elevatedPreview)
        put("gradient", JSONObject().apply {
            put("type", style.foregroundGradient.type.name)
            put("startColor", style.foregroundGradient.startColor)
            put("midColor", style.foregroundGradient.midColor ?: JSONObject.NULL)
            put("endColor", style.foregroundGradient.endColor)
            put("angle", style.foregroundGradient.angleDegrees.toDouble())
        })
        put("eyeOuterColor", style.eyeOuterColor ?: JSONObject.NULL)
        put("eyeInnerColor", style.eyeInnerColor ?: JSONObject.NULL)
        put("logo", JSONObject().apply {
            put("enabled", style.logo.enabled)
            put("uri", style.logo.uri ?: JSONObject.NULL)
            put("presetId", style.logo.presetId ?: JSONObject.NULL)
            put("sizeFraction", style.logo.sizeFraction.toDouble())
            put("shape", style.logo.shape.name)
            put("paddingPx", style.logo.paddingPx.toDouble())
            put("backgroundMode", style.logo.backgroundMode.name)
            put("autoRaise", style.logo.autoRaiseErrorCorrection)
        })
        put("frame", JSONObject().apply {
            put("style", style.frame.style.name)
            put("text", style.frame.text)
            put("textColor", style.frame.textColor)
            put("backgroundColor", style.frame.backgroundColor)
            put("accentColor", style.frame.accentColor)
            put("qrScale", style.frame.qrScale.toDouble())
        })
    }.toString()

    fun jsonToStyle(json: String): QrStyle {
        val o = JSONObject(json)
        val g = o.optJSONObject("gradient") ?: JSONObject()
        val l = o.optJSONObject("logo") ?: JSONObject()
        val f = o.optJSONObject("frame") ?: JSONObject()
        val rawFrame = f.optString("style")
        val frameStyle = when (rawFrame) {
            "RIBBON", "BADGE" -> FrameStyle.PILL_BADGE
            "CARD", "MINIMAL_CARD" -> FrameStyle.PLAIN_BOTTOM
            "CORNER_BRACKETS" -> FrameStyle.BOTTOM_BUBBLE
            "GRADIENT_BORDER" -> FrameStyle.SHOPPING_BAG
            "SPEECH_BUBBLE" -> FrameStyle.TOP_BUBBLE
            "RIBBON_TAG" -> FrameStyle.CHEF_HAT
            "DOUBLE_BORDER" -> FrameStyle.GIFT_BOX
            "NEON_GLOW" -> FrameStyle.SPEED_LINES
            else -> enumValue(rawFrame, FrameStyle.NONE)
        }
        return QrStyle(
            moduleShape = enumValue(o.optString("moduleShape"), ModuleShape.SQUARE),
            eyeStyle = enumValue(o.optString("eyeStyle"), EyeStyle.SQUARE),
            foregroundColor = o.optLong("foregroundColor", 0xFF000000),
            backgroundColor = o.optLong("backgroundColor", 0xFFFFFFFF),
            transparentBackground = o.optBoolean("transparentBackground"),
            foregroundGradient = GradientSpec(
                type = enumValue(g.optString("type"), GradientType.NONE),
                startColor = g.optLong("startColor", 0xFF22D3EE),
                midColor = nullableLong(g, "midColor"),
                endColor = g.optLong("endColor", 0xFF6366F1),
                angleDegrees = g.optDouble("angle", 45.0).toFloat()
            ),
            eyeOuterColor = nullableLong(o, "eyeOuterColor"),
            eyeInnerColor = nullableLong(o, "eyeInnerColor"),
            errorCorrection = enumValue(o.optString("errorCorrection"), ErrorCorrection.M),
            quietZone = o.optInt("quietZone", 4),
            sizeDp = o.optInt("sizeDp", 280),
            elevatedPreview = o.optBoolean("elevatedPreview", true),
            logo = LogoStyle(
                enabled = l.optBoolean("enabled"),
                uri = l.optString("uri").takeIf { it.isNotBlank() && it != "null" },
                presetId = l.optString("presetId").takeIf { it.isNotBlank() && it != "null" },
                sizeFraction = l.optDouble("sizeFraction", 0.20).toFloat(),
                shape = enumValue(l.optString("shape"), LogoShape.SQUIRCLE),
                paddingPx = l.optDouble("paddingPx", 8.0).toFloat(),
                backgroundMode = enumValue(l.optString("backgroundMode"), LogoBackgroundMode.ADAPTIVE),
                autoRaiseErrorCorrection = l.optBoolean("autoRaise", true)
            ),
            frame = FrameConfig(
                style = frameStyle,
                text = f.optString("text", "Scan me"),
                textColor = f.optLong("textColor", 0xFFFFFFFF),
                backgroundColor = f.optLong("backgroundColor", 0xFF000000),
                accentColor = f.optLong("accentColor", 0xFF10B981),
                qrScale = f.optDouble("qrScale", 1.0).toFloat().coerceIn(0.65f, 1.0f)
            )
        )
    }

    private inline fun <reified T : Enum<T>> enumValue(value: String, default: T): T =
        runCatching { enumValueOf<T>(value) }.getOrDefault(default)

    private fun nullableLong(o: JSONObject, key: String): Long? {
        val value = o.opt(key) ?: return null
        return if (value == JSONObject.NULL) null else (value as? Number)?.toLong()
    }
}
