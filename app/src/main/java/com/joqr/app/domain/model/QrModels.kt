// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.domain.model

import kotlin.math.abs

enum class ContentType(val label: String) {
    URL("URL"),
    TEXT("Text"),
    WIFI("Wi-Fi"),
    VCARD("Contact"),
    EMAIL("Email"),
    PHONE("Phone"),
    SMS("SMS"),
    GEO("Location"),
    EVENT("Event")
}

enum class WifiEncryption(val label: String) { WPA("WPA/WPA2"), WEP("WEP"), NONE("None") }

sealed interface QrContent {
    data class Url(val url: String) : QrContent
    data class Text(val text: String) : QrContent
    data class Wifi(
        val ssid: String,
        val password: String,
        val encryption: WifiEncryption,
        val hidden: Boolean
    ) : QrContent

    data class VCard(
        val name: String,
        val organization: String = "",
        val title: String = "",
        val phone: String = "",
        val email: String = "",
        val website: String = "",
        val note: String = ""
    ) : QrContent

    data class Email(val address: String, val subject: String, val body: String) : QrContent
    data class Phone(val number: String) : QrContent
    data class Sms(val number: String, val message: String) : QrContent
    data class Geo(val latitude: Double, val longitude: Double, val label: String = "") : QrContent
    data class Event(
        val title: String,
        val startUtc: String,
        val endUtc: String,
        val location: String = "",
        val description: String = ""
    ) : QrContent

    val type: ContentType
        get() = when (this) {
            is Url -> ContentType.URL
            is Text -> ContentType.TEXT
            is Wifi -> ContentType.WIFI
            is VCard -> ContentType.VCARD
            is Email -> ContentType.EMAIL
            is Phone -> ContentType.PHONE
            is Sms -> ContentType.SMS
            is Geo -> ContentType.GEO
            is Event -> ContentType.EVENT
        }
}

enum class ErrorCorrection(val label: String, val zxingValue: Char) {
    L("L · Low", 'L'),
    M("M · Medium", 'M'),
    Q("Q · Quartile", 'Q'),
    H("H · High", 'H');

    companion object {
        fun from(value: String): ErrorCorrection = entries.find { it.name == value } ?: M
    }
}

enum class ModuleShape(val label: String, val description: String) {
    SQUARE("Square", "Crisp sharp blocks for classic scanner compatibility"),
    ROUNDED("Rounded", "Soft corners for a clean, friendly look"),
    DOTS("Dots", "Circular cells creating an airy matrix"),
    LIQUID("Liquid", "Connected organic blobs with fluid bridges"),
    DIAMOND("Diamond", "45-degree rotated gems for geometric flair"),
    CLASSY("Classy", "Sleek compact tiles with refined spacing"),
    MICRO_DOTS("Micro Dots", "Minimal pinpoints for a light aesthetic")
}

enum class EyeStyle(val label: String, val description: String) {
    SQUARE("Square", "Classic 90-degree corners for fastest lock-on"),
    ROUNDED("Rounded", "Softened corners matching rounded modules"),
    SQUIRCLE("Squircle", "Smooth superellipse curves for modern UI"),
    CIRCLE("Circle", "Concentric circular ring with radial balance"),
    LEAF("Leaf", "Diagonally sharp and curved organic frame"),
    DOT_RING("Dot Ring", "Rounded outer ring paired with a circular dot")
}

enum class GradientType(val label: String, val description: String) {
    NONE("Solid", "Single crisp color across all modules"),
    LINEAR("Linear", "Directional blend angled across the code"),
    RADIAL("Radial", "Smooth glow radiating from the center"),
    SWEEP("Sweep", "Circular spectrum rotating around center")
}

enum class LogoShape(val label: String) {
    SQUARE("Square"),
    ROUNDED("Rounded"),
    SQUIRCLE("Squircle"),
    CIRCLE("Circle")
}

enum class LogoBackgroundMode(val label: String) {
    ADAPTIVE("Adaptive"),
    WHITE("White"),
    NONE("None")
}

enum class FrameStyle(val label: String, val description: String) {
    NONE("None", "No frame"),
    SIMPLE("Solid Bar", "Bordered box + bottom bar"),
    TOP_BUBBLE("Top Bubble", "Pointer bubble above QR"),
    BOTTOM_BUBBLE("Bottom Bubble", "Pointer bubble below QR"),
    PILL_BADGE("Badge Pill", "Icon capsule under QR"),
    ENVELOPE("Envelope", "Open mail envelope"),
    SCRIPT_TEXT("Script", "Brush script + underline"),
    CURVED_ARROW("Curved Arrow", "Curved arrow + script"),
    PLAIN_BOTTOM("Minimal", "Clean box + bold text"),
    SHOPPING_BAG("Shopping Bag", "Tote bag with handles"),
    SPEED_LINES("Action Lines", "Dynamic speed rays"),
    TAKEAWAY_BAG("Takeaway", "Cup & paper food bag"),
    GIFT_BOX("Gift Box", "Ribbon bow gift box"),
    COFFEE_CUP("Coffee Cup", "Steaming mug & saucer"),
    DELIVERY_SCOOTER("Delivery", "Scooter delivery box"),
    CHEF_HAT("Chef Hat", "Toque chef hat frame"),
    NOTCH_BAR("Notch Bar", "Dark footer with notch")
}

data class GradientSpec(
    val type: GradientType = GradientType.NONE,
    val startColor: Long = 0xFF22D3EE,
    val midColor: Long? = null,
    val endColor: Long = 0xFF6366F1,
    val angleDegrees: Float = 45f
)

data class LogoStyle(
    val enabled: Boolean = false,
    val uri: String? = null,
    val presetId: String? = null,
    val sizeFraction: Float = 0.20f,
    val shape: LogoShape = LogoShape.SQUIRCLE,
    val paddingPx: Float = 8f,
    val backgroundMode: LogoBackgroundMode = LogoBackgroundMode.ADAPTIVE,
    val autoRaiseErrorCorrection: Boolean = true
)

data class FrameConfig(
    val style: FrameStyle = FrameStyle.NONE,
    val text: String = "Scan me",
    val textColor: Long = 0xFFFFFFFF,
    val backgroundColor: Long = 0xFF000000,
    val accentColor: Long = 0xFF10B981,
    val qrScale: Float = 1.0f
)

data class QrStyle(
    val moduleShape: ModuleShape = ModuleShape.SQUARE,
    val eyeStyle: EyeStyle = EyeStyle.SQUARE,
    val foregroundColor: Long = 0xFF000000,
    val backgroundColor: Long = 0xFFFFFFFF,
    val transparentBackground: Boolean = false,
    val foregroundGradient: GradientSpec = GradientSpec(),
    val eyeOuterColor: Long? = null,
    val eyeInnerColor: Long? = null,
    val errorCorrection: ErrorCorrection = ErrorCorrection.M,
    val quietZone: Int = 4,
    val sizeDp: Int = 280,
    val elevatedPreview: Boolean = true,
    val logo: LogoStyle = LogoStyle(),
    val frame: FrameConfig = FrameConfig()
) {
    val effectiveErrorCorrection: ErrorCorrection
        get() = if (logo.enabled && logo.autoRaiseErrorCorrection) ErrorCorrection.H else errorCorrection
}

data class Design(
    val id: Long = 0L,
    val name: String,
    val content: QrContent,
    val style: QrStyle,
    val thumbnailPath: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ScanRecord(
    val id: Long = 0L,
    val value: String,
    val format: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class DuotonePalette(
    val name: String,
    val foreground: Long,
    val background: Long,
    val eyeAccent: Long? = null
)

object DuotonePalettes {
    val all: List<DuotonePalette> = listOf(
        DuotonePalette("Obsidian", 0xFF0F172A, 0xFFFFFFFF, 0xFF4F46E5),
        DuotonePalette("Indigo Cyan", 0xFF1E1B4B, 0xFFF0F9FF, 0xFF0284C7),
        DuotonePalette("Emerald Mint", 0xFF065F46, 0xFFECFDF5, 0xFF059669),
        DuotonePalette("Rose Velvet", 0xFF9F1239, 0xFFFFF1F2, 0xFFE11D48),
        DuotonePalette("Cyber Night", 0xFF22D3EE, 0xFF090D1A, 0xFFA855F7),
        DuotonePalette("Pure Ink", 0xFF000000, 0xFFFFFFFF)
    )
}

data class QrRenderRequest(
    val payload: String,
    val style: QrStyle,
    val logoPixels: IntArray? = null,
    val logoWidth: Int = 0,
    val logoHeight: Int = 0
)

data class ScannabilityReport(
    val scannable: Boolean,
    val decodedPayload: String?,
    val reason: String? = null
)

fun Double.isValidLatitude(): Boolean = this in -90.0..90.0 && !isNaN() && abs(this) <= 90.0
fun Double.isValidLongitude(): Boolean = this in -180.0..180.0 && !isNaN() && abs(this) <= 180.0
