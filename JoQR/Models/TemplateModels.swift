// Copyright © 2026 Djamel Labidine. All rights reserved.

import Foundation

struct QrTemplateStylePatch: Codable, Equatable {
    var moduleShape: ModuleShape?
    var eyeStyle: EyeStyle?
    var foregroundHex: String?
    var backgroundHex: String?
    var transparentBackground: Bool?
    var gradientType: GradientType?
    var gradientStartHex: String?
    var gradientMidHex: String?
    var gradientEndHex: String?
    var gradientAngle: Double?
    var eyeOuterHex: String?
    var eyeInnerHex: String?
    var quietZone: Int?
    var errorCorrection: ErrorCorrectionLevel?
    var frameStyle: FrameStyle?
    var frameText: String?
    var framePrimaryHex: String?
    var frameAccentHex: String?
    var frameTextHex: String?
    var frameQrScale: Double?

    func applied(to base: QrStyle) -> QrStyle {
        var next = base
        if let v = moduleShape { next.moduleShape = v }
        if let v = eyeStyle { next.eyeStyle = v }
        if let v = foregroundHex { next.foregroundHex = v }
        if let v = backgroundHex { next.backgroundHex = v }
        if let v = transparentBackground { next.transparentBackground = v }
        if let v = gradientType { next.gradientType = v }
        if let v = gradientStartHex { next.gradientStartHex = v }
        next.gradientMidHex = gradientMidHex
        if let v = gradientEndHex { next.gradientEndHex = v }
        if let v = gradientAngle { next.gradientAngle = v }
        next.eyeOuterHex = eyeOuterHex
        next.eyeInnerHex = eyeInnerHex
        if let v = quietZone { next.quietZone = v }
        if let v = errorCorrection { next.errorCorrection = v }
        if let v = frameStyle { next.frameStyle = v }
        if let v = frameText { next.frameText = v }
        if let v = framePrimaryHex { next.framePrimaryHex = v }
        if let v = frameAccentHex { next.frameAccentHex = v }
        if let v = frameTextHex { next.frameTextHex = v }
        if let v = frameQrScale { next.frameQrScale = v }
        return next
    }
}

struct QrTemplate: Identifiable, Codable, Equatable {
    let id: String
    let name: String
    let category: String
    let description: String
    let style: QrTemplateStylePatch

    func apply(to base: QrStyle) -> QrStyle {
        style.applied(to: base)
    }
}

enum TemplateCatalog {
    static let all: [QrTemplate] = loadBundledTemplates()

    static var categories: [String] {
        var seen = Set<String>()
        var result = ["All"]
        for item in all where seen.insert(item.category).inserted {
            result.append(item.category)
        }
        return result
    }

    private static func loadBundledTemplates() -> [QrTemplate] {
        if let url = Bundle.main.url(forResource: "Templates", withExtension: "json"),
           let data = try? Data(contentsOf: url),
           let decoded = try? JSONDecoder().decode([QrTemplate].self, from: data),
           !decoded.isEmpty {
            return decoded
        }
        return [
            QrTemplate(
                id: "ultra_minimal",
                name: "Ultra Minimal",
                category: "Clean",
                description: "Balanced monochrome rounded blocks with clean squircle eyes.",
                style: QrTemplateStylePatch(
                    moduleShape: .rounded,
                    eyeStyle: .squircle,
                    foregroundHex: "#FF0F172A",
                    backgroundHex: "#FFFFFFFF",
                    gradientType: .none,
                    frameStyle: .cornerBrackets,
                    frameText: "SCAN ME",
                    framePrimaryHex: "#FF0F172A",
                    frameAccentHex: "#FF64748B",
                    frameTextHex: "#FF0F172A",
                    frameQrScale: 0.96
                )
            )
        ]
    }
}
