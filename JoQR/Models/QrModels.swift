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
        case .system: "Matches device appearance"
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
    var url: String = ""
    var text: String = ""
    var wifiSsid: String = ""
    var wifiPassword: String = ""
    var wifiEncryption: String = "WPA"
    var wifiHidden: Bool = false
    var vcardName: String = ""
    var vcardPhone: String = ""
    var vcardEmail: String = ""
    var vcardOrg: String = ""
    var vcardWebsite: String = ""
    var emailTo: String = ""
    var emailSubject: String = ""
    var emailBody: String = ""
    var phone: String = ""
    var smsNumber: String = ""
    var smsMessage: String = ""
    var geoLat: String = ""
    var geoLon: String = ""
    var geoLabel: String = ""
    var eventTitle: String = ""
    var eventStart: String = ""
    var eventEnd: String = ""
    var eventLocation: String = ""
    var eventDescription: String = ""

    func payload(for type: QrContentType) -> String {
        switch type {
        case .url:
            let trimmed = url.trimmingCharacters(in: .whitespacesAndNewlines)
            return trimmed.isEmpty ? "https://joqr.app" : trimmed
        case .text:
            return text.isEmpty ? "JoQR" : text
        case .wifi:
            let hiddenFlag = wifiHidden ? "H:true;" : ""
            return "WIFI:T:\(wifiEncryption);S:\(wifiSsid);P:\(wifiPassword);\(hiddenFlag);"
        case .vcard:
            var lines = ["BEGIN:VCARD", "VERSION:3.0", "FN:\(vcardName)"]
            if !vcardOrg.isEmpty { lines.append("ORG:\(vcardOrg)") }
            if !vcardPhone.isEmpty { lines.append("TEL:\(vcardPhone)") }
            if !vcardEmail.isEmpty { lines.append("EMAIL:\(vcardEmail)") }
            if !vcardWebsite.isEmpty { lines.append("URL:\(vcardWebsite)") }
            lines.append("END:VCARD")
            return lines.joined(separator: "\n")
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
            let query = geoLabel.trimmingCharacters(in: .whitespacesAndNewlines)
            if !query.isEmpty, let enc = query.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) {
                return "geo:\(geoLat),\(geoLon)?q=\(geoLat),\(geoLon)(\(enc))"
            }
            return "geo:\(geoLat),\(geoLon)"
        case .event:
            var lines = ["BEGIN:VEVENT", "SUMMARY:\(eventTitle)"]
            if !eventStart.isEmpty { lines.append("DTSTART:\(eventStart)") }
            if !eventEnd.isEmpty { lines.append("DTEND:\(eventEnd)") }
            if !eventLocation.isEmpty { lines.append("LOCATION:\(eventLocation)") }
            if !eventDescription.isEmpty { lines.append("DESCRIPTION:\(eventDescription)") }
            lines.append("END:VEVENT")
            return lines.joined(separator: "\n")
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
    case none
    case simple
    case topBubble
    case bottomBubble
    case pillBadge
    case envelope
    case scriptText
    case curvedArrow
    case plainBottom
    case shoppingBag
    case speedLines
    case takeawayBag
    case giftBox
    case coffeeCup
    case deliveryScooter
    case chefHat
    case notchBar
    var id: String { rawValue }

    var label: String {
        switch self {
        case .none: "None"
        case .simple: "Solid Bar"
        case .topBubble: "Top Bubble"
        case .bottomBubble: "Bottom Bubble"
        case .pillBadge: "Badge Pill"
        case .envelope: "Envelope"
        case .scriptText: "Script"
        case .curvedArrow: "Curved Arrow"
        case .plainBottom: "Minimal"
        case .shoppingBag: "Shopping Bag"
        case .speedLines: "Action Lines"
        case .takeawayBag: "Takeaway"
        case .giftBox: "Gift Box"
        case .coffeeCup: "Coffee Cup"
        case .deliveryScooter: "Delivery"
        case .chefHat: "Chef Hat"
        case .notchBar: "Notch Bar"
        }
    }

    var description: String {
        switch self {
        case .none: "No frame"
        case .simple: "Bordered box + bottom bar"
        case .topBubble: "Pointer bubble above QR"
        case .bottomBubble: "Pointer bubble below QR"
        case .pillBadge: "Icon capsule under QR"
        case .envelope: "Open mail envelope"
        case .scriptText: "Brush script + underline"
        case .curvedArrow: "Curved arrow + script"
        case .plainBottom: "Clean box + bold text"
        case .shoppingBag: "Tote bag with handles"
        case .speedLines: "Dynamic speed rays"
        case .takeawayBag: "Cup & paper food bag"
        case .giftBox: "Ribbon bow gift box"
        case .coffeeCup: "Steaming mug & saucer"
        case .deliveryScooter: "Scooter delivery box"
        case .chefHat: "Toque chef hat frame"
        case .notchBar: "Pointed footer bar"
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

    var frameStyle: FrameStyle = .none
    var frameText: String = "SCAN ME"
    var framePrimaryHex: String = "#FF4F46E5"
    var frameAccentHex: String = "#FF22D3EE"
    var frameTextHex: String = "#FF0F172A"
    var frameQrScale: Double = 1.0
    var qrPreviewScale: Double = 1.0
    var elevatedCardPreview: Bool = true

    var effectiveErrorCorrection: ErrorCorrectionLevel {
        (logoEnabled && autoRaiseErrorCorrection) ? .h : errorCorrection
    }
}

// MARK: - Presets & Palettes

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
        .init(id: "cafe_cup", title: "Coffee Menu", subtitle: "Espresso · Cup", style: .coffeeCup, text: "SCAN ME", primaryHex: "#FF0F172A", accentHex: "#FF10B981", textHex: "#FF0F172A"),
        .init(id: "chef_menu", title: "Restaurant", subtitle: "Chef Hat · Menu", style: .chefHat, text: "SCAN ME", primaryHex: "#FF0F172A", accentHex: "#FFF59E0B", textHex: "#FFFFFFFF"),
        .init(id: "takeaway", title: "Order Food", subtitle: "Takeaway · Bag", style: .takeawayBag, text: "SCAN ME", primaryHex: "#FF0F172A", accentHex: "#FF059669", textHex: "#FFFFFFFF"),
        .init(id: "delivery", title: "Delivery", subtitle: "Scooter · Express", style: .deliveryScooter, text: "SCAN ME", primaryHex: "#FF0F172A", accentHex: "#FF4F46E5", textHex: "#FFFFFFFF"),
        .init(id: "shop_bag", title: "Retail Bag", subtitle: "Tote · Store", style: .shoppingBag, text: "SCAN ME", primaryHex: "#FF0F172A", accentHex: "#FF0891B2", textHex: "#FFFFFFFF"),
        .init(id: "gift_bow", title: "Gift Card", subtitle: "Ribbon · Bow", style: .giftBox, text: "SCAN ME", primaryHex: "#FF0F172A", accentHex: "#FFE11D48", textHex: "#FFFFFFFF"),
        .init(id: "mail_env", title: "Contact Mail", subtitle: "Open Envelope", style: .envelope, text: "SCAN ME", primaryHex: "#FF0F172A", accentHex: "#FF2563EB", textHex: "#FFFFFFFF"),
        .init(id: "action_qr", title: "Scan Fast", subtitle: "Speed Lines", style: .speedLines, text: "SCAN ME", primaryHex: "#FF0F172A", accentHex: "#FF10B981", textHex: "#FFFFFFFF")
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
