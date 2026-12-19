// Copyright © 2026 Djamel Labidine. All rights reserved.

import Foundation
import SwiftUI

// MARK: - Appearance & Language

enum AppAppearance: String, CaseIterable, Codable, Identifiable {
    case system, light, dark, amoled
    var id: String { rawValue }

    var label: String {
        switch self {
        case .system: "System"
        case .light: "Light"
        case .dark: "Dark"
        case .amoled: "Pure Black"
        }
    }

    var subtitle: String {
        switch self {
        case .system: "Matches iPhone appearance"
        case .light: "Clean bright surfaces"
        case .dark: "Low-glare night theme"
        case .amoled: "OLED pure black contrast"
        }
    }

    var icon: String {
        switch self {
        case .system: "circle.lefthalf.filled"
        case .light: "sun.max.fill"
        case .dark: "moon.fill"
        case .amoled: "circle.fill"
        }
    }

    var colorScheme: ColorScheme? {
        switch self {
        case .system: nil
        case .light: .light
        case .dark, .amoled: .dark
        }
    }
}

enum AppLanguage: String, CaseIterable, Codable, Identifiable {
    case en, ar, es, fr, de
    var id: String { rawValue }

    var nativeName: String {
        switch self {
        case .en: "English"
        case .ar: "العربية"
        case .es: "Español"
        case .fr: "Français"
        case .de: "Deutsch"
        }
    }

    var subtitle: String {
        switch self {
        case .en: "English (LTR)"
        case .ar: "Arabic · RTL layout"
        case .es: "Spanish"
        case .fr: "French"
        case .de: "German"
        }
    }

    var isRTL: Bool { self == .ar }
}

// MARK: - Content Types & Payload

enum QrContentType: String, CaseIterable, Codable, Identifiable {
    case url, text, wifi, vcard, email, phone, sms, geo, event
    var id: String { rawValue }

    var label: String {
        switch self {
        case .url: "URL"
        case .text: "Text"
        case .wifi: "Wi-Fi"
        case .vcard: "Contact"
        case .email: "Email"
        case .phone: "Phone"
        case .sms: "SMS"
        case .geo: "Location"
        case .event: "Event"
        }
    }

    var hint: String {
        switch self {
        case .url: "Web link"
        case .text: "Plain note"
        case .wifi: "Quick join"
        case .vcard: "Contact card"
        case .email: "Mail draft"
        case .phone: "Direct call"
        case .sms: "Text SMS"
        case .geo: "Map pin"
        case .event: "Calendar"
        }
    }

    var icon: String {
        switch self {
        case .url: "globe"
        case .text: "text.alignleft"
        case .wifi: "wifi"
        case .vcard: "person.fill"
        case .email: "envelope.fill"
        case .phone: "phone.fill"
        case .sms: "message.fill"
        case .geo: "mappin.and.ellipse"
        case .event: "calendar"
        }
    }

    var accentHex: String {
        switch self {
        case .url: "#FF4F46E5"
        case .text: "#FF0284C7"
        case .wifi: "#FF0891B2"
        case .vcard: "#FF059669"
        case .email: "#FFE11D48"
        case .phone: "#FF0D9488"
        case .sms: "#FF7C3AED"
        case .geo: "#FFD97706"
        case .event: "#FFDB2777"
        }
    }
}

struct QrContentFields: Codable, Equatable {
    var url: String = "https://joqr.app"
    var text: String = "Hello from JoQR!"
    var wifiSsid: String = "StudioWiFi"
    var wifiPassword: String = "JoQR2026"
    var wifiEncryption: String = "WPA"
    var vcardName: String = "Djamel Labidine"
    var vcardPhone: String = "+1234567890"
    var vcardEmail: String = "contact@joqr.app"
    var emailTo: String = "contact@joqr.app"
    var emailSubject: String = "Hello JoQR"
    var emailBody: String = "Sent via QR code"
    var phone: String = "+1234567890"
    var smsNumber: String = "+1234567890"
    var smsMessage: String = "Hi there!"
    var geoLat: String = "36.7538"
    var geoLon: String = "3.0588"
    var eventTitle: String = "Launch Event"
    var eventStart: String = "20261225T090000Z"
    var eventEnd: String = "20261225T100000Z"

    func payload(for type: QrContentType) -> String {
        switch type {
        case .url:
            let trimmed = url.trimmingCharacters(in: .whitespacesAndNewlines)
            return trimmed.isEmpty ? "https://joqr.app" : trimmed
        case .text:
            return text.isEmpty ? "JoQR" : text
        case .wifi:
            return "WIFI:T:\(wifiEncryption);S:\(wifiSsid);P:\(wifiPassword);;"
        case .vcard:
            return "BEGIN:VCARD\nVERSION:3.0\nFN:\(vcardName)\nTEL:\(vcardPhone)\nEMAIL:\(vcardEmail)\nEND:VCARD"
        case .email:
            let subj = emailSubject.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? ""
            let body = emailBody.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? ""
            return "mailto:\(emailTo)?subject=\(subj)&body=\(body)"
        case .phone:
            let trimmed = phone.trimmingCharacters(in: .whitespacesAndNewlines)
            return "tel:\(trimmed.isEmpty ? "+1234567890" : trimmed)"
        case .sms:
            return "smsto:\(smsNumber):\(smsMessage)"
        case .geo:
            return "geo:\(geoLat),\(geoLon)"
        case .event:
            return "BEGIN:VEVENT\nSUMMARY:\(eventTitle)\nDTSTART:\(eventStart)\nDTEND:\(eventEnd)\nEND:VEVENT"
        }
    }

    func isValid(for type: QrContentType) -> Bool {
        switch type {
        case .url: !url.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        case .text: !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        case .wifi: !wifiSsid.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        case .vcard: !vcardName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        case .email: !emailTo.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        case .phone: !phone.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        case .sms: !smsNumber.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        case .geo: !geoLat.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && !geoLon.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        case .event: !eventTitle.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        }
    }
}

// MARK: - Design Style Enums

enum ErrorCorrectionLevel: String, CaseIterable, Codable, Identifiable {
    case l = "L", m = "M", q = "Q", h = "H"
    var id: String { rawValue }
    var label: String { rawValue }
    var recovery: String {
        switch self {
        case .l: "7%"
        case .m: "15%"
        case .q: "25%"
        case .h: "30%"
        }
    }
}

enum ModuleShape: String, CaseIterable, Codable, Identifiable {
    case square, rounded, dots, liquid, diamond, classy, microDots
    var id: String { rawValue }

    var label: String {
        switch self {
        case .square: "Square"
        case .rounded: "Rounded"
        case .dots: "Dots"
        case .liquid: "Liquid"
        case .diamond: "Diamond"
        case .classy: "Classy"
        case .microDots: "Micro Dots"
        }
    }

    var description: String {
        switch self {
        case .square: "Crisp classic blocks"
        case .rounded: "Soft modern corners"
        case .dots: "Circular airy cells"
        case .liquid: "Connected fluid blobs"
        case .diamond: "45° rotated gems"
        case .classy: "Sleek compact tiles"
        case .microDots: "Minimalist pinpoints"
        }
    }
}

enum EyeStyle: String, CaseIterable, Codable, Identifiable {
    case square, rounded, squircle, circle, leaf, dotRing
    var id: String { rawValue }

    var label: String {
        switch self {
        case .square: "Square"
        case .rounded: "Rounded"
        case .squircle: "Squircle"
        case .circle: "Circle"
        case .leaf: "Leaf"
        case .dotRing: "Dot Ring"
        }
    }

    var description: String {
        switch self {
        case .square: "Classic 90° corners"
        case .rounded: "Soft corners"
        case .squircle: "Smooth superellipse"
        case .circle: "Concentric ring"
        case .leaf: "Diagonal leaf curve"
        case .dotRing: "Rounded ring + dot"
        }
    }
}

enum GradientType: String, CaseIterable, Codable, Identifiable {
    case none, linear, radial, sweep
    var id: String { rawValue }

    var label: String {
        switch self {
        case .none: "Solid"
        case .linear: "Linear"
        case .radial: "Radial"
        case .sweep: "Sweep"
        }
    }

    var description: String {
        switch self {
        case .none: "Single crisp color"
        case .linear: "Angled directional blend"
        case .radial: "Center-out glow"
        case .sweep: "Circular spectrum sweep"
        }
    }
}

enum LogoCropShape: String, CaseIterable, Codable, Identifiable {
    case square, rounded, squircle, circle
    var id: String { rawValue }
    var label: String { rawValue.capitalized }
}

enum LogoBackdropMode: String, CaseIterable, Codable, Identifiable {
    case adaptive, white, none
    var id: String { rawValue }
    var label: String { rawValue.capitalized }
}

enum FrameStyle: String, CaseIterable, Codable, Identifiable {
    case none, simple, pillBadge, cornerBrackets, minimalCard, gradientBorder, speechBubble, ribbonTag, doubleBorder, neonGlow
    var id: String { rawValue }

    var label: String {
        switch self {
        case .none: "None"
        case .simple: "Simple"
        case .pillBadge: "Pill Badge"
        case .cornerBrackets: "Scan Brackets"
        case .minimalCard: "Minimal Card"
        case .gradientBorder: "Gradient Border"
        case .speechBubble: "Speech Bubble"
        case .ribbonTag: "Ribbon Banner"
        case .doubleBorder: "Double Border"
        case .neonGlow: "Neon Glow"
        }
    }

    var description: String {
        switch self {
        case .none: "Standalone QR code"
        case .simple: "Full-width CTA footer"
        case .pillBadge: "Floating CTA capsule"
        case .cornerBrackets: "Viewfinder brackets + pill"
        case .minimalCard: "Outline + soft card"
        case .gradientBorder: "Two-tone frame + pill"
        case .speechBubble: "Pointer arrow + bubble"
        case .ribbonTag: "Notched ribbon banner"
        case .doubleBorder: "Dual-line plaque"
        case .neonGlow: "Luminous glow frame"
        }
    }
}

enum ExportFormat: String, CaseIterable, Identifiable {
    case png = "PNG"
    case jpg = "JPG"
    case svg = "SVG"
    case pdf = "PDF"
    var id: String { rawValue }
}

// MARK: - Style Structs

struct QrStyle: Codable, Equatable {
    var moduleShape: ModuleShape = .rounded
    var eyeStyle: EyeStyle = .squircle
    var foregroundHex: String = "#FF0F172A"
    var backgroundHex: String = "#FFFFFFFF"
    var transparentBackground: Bool = false

    var gradientType: GradientType = .linear
    var gradientStartHex: String = "#FF10B981"
    var gradientMidHex: String? = "#FF0891B2"
    var gradientEndHex: String = "#FF4F46E5"
    var gradientAngle: Double = 45

    var eyeOuterHex: String? = nil
    var eyeInnerHex: String? = nil

    var quietZone: Int = 4
    var errorCorrection: ErrorCorrectionLevel = .m

    var logoEnabled: Bool = false
    var logoPresetId: String? = "link"
    var logoFileName: String? = nil
    var logoSizeFraction: Double = 0.22
    var logoShape: LogoCropShape = .squircle
    var logoBackdrop: LogoBackdropMode = .white
    var logoPadding: Double = 8
    var autoRaiseErrorCorrection: Bool = true

    var frameStyle: FrameStyle = .cornerBrackets
    var frameText: String = "SCAN ME"
    var framePrimaryHex: String = "#FF4F46E5"
    var frameAccentHex: String = "#FF22D3EE"
    var frameTextHex: String = "#FF0F172A"
    var frameQrScale: Double = 1.0

    var effectiveErrorCorrection: ErrorCorrectionLevel {
        (logoEnabled && autoRaiseErrorCorrection) ? .h : errorCorrection
    }
}

// MARK: - Presets & Palettes

struct QrTemplate: Identifiable, Codable, Equatable {
    let id: String
    let name: String
    let category: String
    let subtitle: String
    let moduleShape: ModuleShape
    let eyeStyle: EyeStyle
    let foregroundHex: String
    let backgroundHex: String
    let gradientType: GradientType
    let gradientStartHex: String
    let gradientEndHex: String
    let gradientAngle: Double
    let eyeOuterHex: String?
    let eyeInnerHex: String?
    let frameStyle: FrameStyle
    let frameText: String
    let framePrimaryHex: String
    let frameAccentHex: String
    let frameTextHex: String

    func apply(to current: QrStyle) -> QrStyle {
        var next = current
        next.moduleShape = moduleShape
        next.eyeStyle = eyeStyle
        next.foregroundHex = foregroundHex
        next.backgroundHex = backgroundHex
        next.transparentBackground = false
        next.gradientType = gradientType
        next.gradientStartHex = gradientStartHex
        next.gradientMidHex = nil
        next.gradientEndHex = gradientEndHex
        next.gradientAngle = gradientAngle
        next.eyeOuterHex = eyeOuterHex
        next.eyeInnerHex = eyeInnerHex
        next.frameStyle = frameStyle
        next.frameText = frameText
        next.framePrimaryHex = framePrimaryHex
        next.frameAccentHex = frameAccentHex
        next.frameTextHex = frameTextHex
        return next
    }
}

struct DuotonePalette: Identifiable {
    let name: String
    let fg: String
    let bg: String
    let eye: String
    var id: String { name }

    static let all: [DuotonePalette] = [
        .init(name: "Obsidian", fg: "#FF0F172A", bg: "#FFFFFFFF", eye: "#FF4F46E5"),
        .init(name: "Emerald Mint", fg: "#FF065F46", bg: "#FFECFDF5", eye: "#FF059669"),
        .init(name: "Indigo Cyan", fg: "#FF1E1B4B", bg: "#FFF0F9FF", eye: "#FF0284C7"),
        .init(name: "Rose Velvet", fg: "#FF9F1239", bg: "#FFFFF1F2", eye: "#FFE11D48"),
        .init(name: "Midnight Gold", fg: "#FF090D1A", bg: "#FFFFFBEB", eye: "#FFD97706")
    ]
}

struct FrameExample: Identifiable {
    let id: String
    let title: String
    let subtitle: String
    let style: FrameStyle
    let text: String
    let primaryHex: String
    let accentHex: String
    let textHex: String

    static let all: [FrameExample] = [
        .init(id: "scan_brackets", title: "Scan Me", subtitle: "Indigo · Brackets", style: .cornerBrackets, text: "SCAN ME", primaryHex: "#FF4F46E5", accentHex: "#FF22D3EE", textHex: "#FF0F172A"),
        .init(id: "wifi_pill", title: "Join Wi-Fi", subtitle: "Teal · Pill Badge", style: .pillBadge, text: "JOIN WI-FI", primaryHex: "#FF0E7490", accentHex: "#FF67E8F9", textHex: "#FFFFFFFF"),
        .init(id: "cafe_menu", title: "View Menu", subtitle: "Warm · Minimal Card", style: .minimalCard, text: "VIEW MENU", primaryHex: "#FF7C2D12", accentHex: "#FFF59E0B", textHex: "#FFFFFFFF"),
        .init(id: "vip_ribbon", title: "VIP Pass", subtitle: "Plum · Ribbon", style: .ribbonTag, text: "VIP ACCESS", primaryHex: "#FF7E22CE", accentHex: "#FFF472B6", textHex: "#FFFFFFFF"),
        .init(id: "social_bubble", title: "Follow Us", subtitle: "Cobalt · Bubble", style: .speechBubble, text: "FOLLOW US", primaryHex: "#FF1D4ED8", accentHex: "#FF60A5FA", textHex: "#FFFFFFFF"),
        .init(id: "pay_gradient", title: "Scan to Pay", subtitle: "Emerald · Gradient", style: .gradientBorder, text: "SCAN TO PAY", primaryHex: "#FF047857", accentHex: "#FF10B981", textHex: "#FFFFFFFF"),
        .init(id: "luxury_plaque", title: "Authentic", subtitle: "Gold · Double Line", style: .doubleBorder, text: "AUTHENTIC", primaryHex: "#FF1E293B", accentHex: "#FFD97706", textHex: "#FFFDE68A"),
        .init(id: "cyber_neon", title: "Open Link", subtitle: "Cyber · Neon Glow", style: .neonGlow, text: "OPEN LINK", primaryHex: "#FF090D1A", accentHex: "#FF22D3EE", textHex: "#FFFFFFFF")
    ]
}

struct LogoPreset: Identifiable {
    let id: String
    let label: String
    let systemName: String
    let tintHex: String

    static let all: [LogoPreset] = [
        .init(id: "link", label: "Link", systemName: "link", tintHex: "#FF2563EB"),
        .init(id: "wifi", label: "Wi-Fi", systemName: "wifi", tintHex: "#FF0891B2"),
        .init(id: "mail", label: "Mail", systemName: "envelope.fill", tintHex: "#FFDC2626"),
        .init(id: "phone", label: "Phone", systemName: "phone.fill", tintHex: "#FF059669"),
        .init(id: "person", label: "Contact", systemName: "person.fill", tintHex: "#FF0EA5E9"),
        .init(id: "star", label: "Favorite", systemName: "star.fill", tintHex: "#FFDB2777"),
        .init(id: "pin", label: "Location", systemName: "mappin.circle.fill", tintHex: "#FFD97706"),
        .init(id: "qr", label: "Brand", systemName: "qrcode", tintHex: "#FF0E3A33")
    ]

    static func find(_ id: String?) -> LogoPreset? {
        all.first { $0.id == id }
    }
}

// MARK: - Persistence Models

struct SavedDesign: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var name: String
    var contentType: QrContentType
    var fields: QrContentFields
    var style: QrStyle
    var isFavorite: Bool = false
    var createdAt: Date = Date()

    var payload: String { fields.payload(for: contentType) }
}

struct ScanRecord: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var value: String
    var format: String = "QR_CODE"
    var timestamp: Date = Date()
}

// MARK: - Color Hex Helpers

extension Color {
    /// Parses `#AARRGGBB` or `#RRGGBB` hex strings into a SwiftUI `Color`.
    init(argbHex: String) {
        let ui = UIColor(argbHex: argbHex)
        self.init(uiColor: ui)
    }

    func toArgbHex() -> String {
        UIColor(self).toArgbHex()
    }
}

extension UIColor {
    convenience init(argbHex: String) {
        var clean = argbHex.trimmingCharacters(in: .whitespacesAndNewlines).replacingOccurrences(of: "#", with: "")
        if clean.count == 6 { clean = "FF" + clean }
        guard clean.count == 8, let value = UInt64(clean, radix: 16) else {
            self.init(red: 0.06, green: 0.09, blue: 0.16, alpha: 1.0)
            return
        }
        let a = CGFloat((value >> 24) & 0xFF) / 255.0
        let r = CGFloat((value >> 16) & 0xFF) / 255.0
        let g = CGFloat((value >> 8) & 0xFF) / 255.0
        let b = CGFloat(value & 0xFF) / 255.0
        self.init(red: r, green: g, blue: b, alpha: a)
    }

    func toArgbHex() -> String {
        var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 1
        getRed(&r, green: &g, blue: &b, alpha: &a)
        let ai = Int((a * 255).rounded())
        let ri = Int((r * 255).rounded())
        let gi = Int((g * 255).rounded())
        let bi = Int((b * 255).rounded())
        return String(format: "#%02X%02X%02X%02X", ai, ri, gi, bi)
    }
}
