// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI
import UIKit

/// Renders the styled QR code (modules, finder eyes, gradients, center logo, and optional frame).
/// Intentionally renders ONLY the QR code (and optional frame) with no status badge overlay.
struct QrCanvasView: View {
    let matrix: QrMatrix
    let style: QrStyle
    var logoImage: UIImage? = nil
    var showFrame: Bool = true
    var size: CGFloat? = nil

    var body: some View {
        let effectiveFrame: FrameStyle = showFrame ? style.frameStyle : .none
        let content = Group {
            if effectiveFrame == .none {
                qrMatrixCanvas
            } else {
                framedContent(frame: effectiveFrame)
            }
        }
        if let size {
            content.frame(width: size, height: effectiveFrame == .none ? size : size * 1.18)
        } else {
            content.aspectRatio(effectiveFrame == .none ? 1.0 : 0.84, contentMode: .fit)
        }
    }

    // MARK: - Core QR Canvas

    private var qrMatrixCanvas: some View {
        Canvas { ctx, canvasSize in
            let side = min(canvasSize.width, canvasSize.height)
            let origin = CGPoint(x: (canvasSize.width - side) / 2, y: (canvasSize.height - side) / 2)
            let rect = CGRect(origin: origin, size: CGSize(width: side, height: side))

            // Background
            if !style.transparentBackground {
                ctx.fill(Path(rect), with: .color(Color(argbHex: style.backgroundHex)))
            }

            let dim = max(matrix.dimension, 1)
            let qz = max(0, style.quietZone)
            let totalModules = CGFloat(dim + qz * 2)
            let modSize = side / totalModules
            let startX = origin.x + CGFloat(qz) * modSize
            let startY = origin.y + CGFloat(qz) * modSize
            let qrInnerRect = CGRect(x: startX, y: startY, width: CGFloat(dim) * modSize, height: CGFloat(dim) * modSize)

            let shading = moduleShading(in: qrInnerRect)

            // Draw data modules
            var logoHole: CGRect? = nil
            if style.logoEnabled && (logoImage != nil || style.logoPresetId != nil) {
                let frac = CGFloat(min(max(style.logoSizeFraction, 0.10), 0.34))
                let holeSide = side * frac
                let pad = CGFloat(style.logoPadding) * (side / 360.0) * 1.6
                let outer = holeSide + pad
                logoHole = CGRect(
                    x: origin.x + (side - outer) / 2,
                    y: origin.y + (side - outer) / 2,
                    width: outer,
                    height: outer
                )
            }

            // Precompute active module mask once for O(1) neighbor lookups (faster .liquid rendering)
            var activeMask = [Bool](repeating: false, count: dim * dim)
            for row in 0..<dim {
                let rowOff = row * dim
                let y = startY + CGFloat(row) * modSize
                for col in 0..<dim {
                    guard matrix.isDataModule(col, row) else { continue }
                    if let hole = logoHole {
                        let cell = CGRect(x: startX + CGFloat(col) * modSize, y: y, width: modSize, height: modSize)
                        if hole.intersects(cell) { continue }
                    }
                    activeMask[rowOff + col] = true
                }
            }

            var path = Path()
            for row in 0..<dim {
                let rowOff = row * dim
                let y = startY + CGFloat(row) * modSize
                for col in 0..<dim {
                    guard activeMask[rowOff + col] else { continue }
                    let cell = CGRect(
                        x: startX + CGFloat(col) * modSize,
                        y: y,
                        width: modSize,
                        height: modSize
                    )
                    addModule(to: &path, rect: cell, col: col, row: row, dim: dim, activeMask: activeMask)
                }
            }
            ctx.fill(path, with: shading)

            // Draw three finder eyes
            let outerShading: GraphicsContext.Shading = style.eyeOuterHex.map { .color(Color(argbHex: $0)) } ?? shading
            let innerShading: GraphicsContext.Shading = style.eyeInnerHex.map { .color(Color(argbHex: $0)) } ?? outerShading

            let eyeCoords: [(Int, Int)] = [(0, 0), (dim - 7, 0), (0, dim - 7)]
            for (c, r) in eyeCoords {
                let eyeRect = CGRect(
                    x: startX + CGFloat(c) * modSize,
                    y: startY + CGFloat(r) * modSize,
                    width: modSize * 7,
                    height: modSize * 7
                )
                drawEye(ctx: &ctx, rect: eyeRect, modSize: modSize, outer: outerShading, inner: innerShading)
            }

            // Logo backdrop & image/preset drawn inside Canvas so ImageRenderer exports identically
            if style.logoEnabled, let logoSide = Optional(side * CGFloat(min(max(style.logoSizeFraction, 0.10), 0.34))) {
                let pad = CGFloat(style.logoPadding) * (side / 360.0)
                let bgRect = CGRect(
                    x: origin.x + (side - logoSide) / 2 - pad,
                    y: origin.y + (side - logoSide) / 2 - pad,
                    width: logoSide + pad * 2,
                    height: logoSide + pad * 2
                )
                let imgRect = CGRect(
                    x: origin.x + (side - logoSide) / 2,
                    y: origin.y + (side - logoSide) / 2,
                    width: logoSide,
                    height: logoSide
                )

                if style.logoBackdrop != .none {
                    let bgColor: Color = style.logoBackdrop == .white
                        ? .white
                        : Color(argbHex: style.backgroundHex)
                    let bgPath = logoShapePath(in: bgRect, shape: style.logoShape)
                    ctx.fill(bgPath, with: .color(bgColor))
                }

                let clipPath = logoShapePath(in: imgRect, shape: style.logoShape)
                ctx.drawLayer { layer in
                    layer.clip(to: clipPath)
                    if let uiImage = logoImage {
                        let resolved = Image(uiImage: uiImage)
                        layer.draw(resolved, in: aspectFillRect(for: uiImage.size, inside: imgRect))
                    } else if let preset = LogoPreset.find(style.logoPresetId) {
                        layer.fill(Path(imgRect), with: .color(Color(argbHex: preset.tintHex).opacity(0.14)))
                        let config = UIImage.SymbolConfiguration(pointSize: max(32, imgRect.width * 0.6), weight: .semibold)
                        if let symImg = UIImage(systemName: preset.systemName, withConfiguration: config)?
                            .withTintColor(UIColor(argbHex: preset.tintHex), renderingMode: .alwaysOriginal) {
                            let inset = imgRect.insetBy(dx: imgRect.width * 0.22, dy: imgRect.height * 0.22)
                            layer.draw(Image(uiImage: symImg), in: aspectFillRect(for: symImg.size, inside: inset))
                        }
                    }
                }
            }
        }
    }

    // MARK: - Module Geometry

    private func addModule(to path: inout Path, rect: CGRect, col: Int, row: Int, dim: Int, activeMask: [Bool]) {
        let w = rect.width
        let h = rect.height
        switch style.moduleShape {
        case .square:
            path.addRect(rect.insetBy(dx: -0.05, dy: -0.05))
        case .rounded:
            let inset = rect.insetBy(dx: w * 0.04, dy: h * 0.04)
            path.addRoundedRect(in: inset, cornerSize: CGSize(width: w * 0.28, height: h * 0.28))
        case .dots:
            let inset = rect.insetBy(dx: w * 0.06, dy: h * 0.06)
            path.addEllipse(in: inset)
        case .microDots:
            let inset = rect.insetBy(dx: w * 0.20, dy: h * 0.20)
            path.addEllipse(in: inset)
        case .diamond:
            path.move(to: CGPoint(x: rect.midX, y: rect.minY))
            path.addLine(to: CGPoint(x: rect.maxX, y: rect.midY))
            path.addLine(to: CGPoint(x: rect.midX, y: rect.maxY))
            path.addLine(to: CGPoint(x: rect.minX, y: rect.midY))
            path.closeSubpath()
        case .classy:
            let inset = rect.insetBy(dx: w * 0.07, dy: h * 0.07)
            path.addRoundedRect(in: inset, cornerSize: CGSize(width: w * 0.14, height: h * 0.14))
        case .liquid:
            let r = min(w, h) * 0.45
            let right = col + 1 < dim && activeMask[row * dim + col + 1]
            let left = col - 1 >= 0 && activeMask[row * dim + col - 1]
            let down = row + 1 < dim && activeMask[(row + 1) * dim + col]
            let up = row - 1 >= 0 && activeMask[(row - 1) * dim + col]
            path.addPath(perCornerRoundedRect(
                in: rect.insetBy(dx: -0.05, dy: -0.05),
                topLeft: (up || left) ? 0 : r,
                topRight: (up || right) ? 0 : r,
                bottomRight: (down || right) ? 0 : r,
                bottomLeft: (down || left) ? 0 : r
            ))
        }
    }

    // MARK: - Eye Geometry

    private func drawEye(
        ctx: inout GraphicsContext,
        rect: CGRect,
        modSize: CGFloat,
        outer: GraphicsContext.Shading,
        inner: GraphicsContext.Shading
    ) {
        let outerInset = rect.insetBy(dx: modSize * 0.5, dy: modSize * 0.5)
        let innerRect = rect.insetBy(dx: modSize * 2.0, dy: modSize * 2.0)

        let outerPath = eyePath(in: outerInset, style: style.eyeStyle, isInner: false)
        ctx.stroke(outerPath, with: outer, lineWidth: modSize)

        let innerPath = eyePath(in: innerRect, style: style.eyeStyle, isInner: true)
        ctx.fill(innerPath, with: inner)
    }

    private func eyePath(in rect: CGRect, style: EyeStyle, isInner: Bool) -> Path {
        let s = min(rect.width, rect.height)
        switch style {
        case .square:
            return Path(rect)
        case .rounded:
            let r = s * (isInner ? 0.24 : 0.22)
            return Path(roundedRect: rect, cornerRadius: r)
        case .squircle:
            let r = s * (isInner ? 0.36 : 0.30)
            return Path(roundedRect: rect, cornerRadius: r)
        case .circle:
            return Path(ellipseIn: rect)
        case .dotRing:
            return isInner ? Path(ellipseIn: rect) : Path(roundedRect: rect, cornerRadius: s * 0.34)
        case .leaf:
            let r = s * (isInner ? 0.44 : 0.40)
            return perCornerRoundedRect(in: rect, topLeft: r, topRight: 0, bottomRight: r, bottomLeft: 0)
        }
    }

    /// iOS 16-compatible rounded rectangle with independent corner radii.
    private func perCornerRoundedRect(
        in rect: CGRect,
        topLeft: CGFloat,
        topRight: CGFloat,
        bottomRight: CGFloat,
        bottomLeft: CGFloat
    ) -> Path {
        let maxR = min(rect.width, rect.height) * 0.5
        let tl = min(max(topLeft, 0), maxR)
        let tr = min(max(topRight, 0), maxR)
        let br = min(max(bottomRight, 0), maxR)
        let bl = min(max(bottomLeft, 0), maxR)
        var p = Path()
        p.move(to: CGPoint(x: rect.minX + tl, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX - tr, y: rect.minY))
        if tr > 0 { p.addArc(center: CGPoint(x: rect.maxX - tr, y: rect.minY + tr), radius: tr, startAngle: .degrees(-90), endAngle: .degrees(0), clockwise: false) }
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY - br))
        if br > 0 { p.addArc(center: CGPoint(x: rect.maxX - br, y: rect.maxY - br), radius: br, startAngle: .degrees(0), endAngle: .degrees(90), clockwise: false) }
        p.addLine(to: CGPoint(x: rect.minX + bl, y: rect.maxY))
        if bl > 0 { p.addArc(center: CGPoint(x: rect.minX + bl, y: rect.maxY - bl), radius: bl, startAngle: .degrees(90), endAngle: .degrees(180), clockwise: false) }
        p.addLine(to: CGPoint(x: rect.minX, y: rect.minY + tl))
        if tl > 0 { p.addArc(center: CGPoint(x: rect.minX + tl, y: rect.minY + tl), radius: tl, startAngle: .degrees(180), endAngle: .degrees(270), clockwise: false) }
        p.closeSubpath()
        return p
    }

    private func logoShapePath(in rect: CGRect, shape: LogoCropShape) -> Path {
        let s = min(rect.width, rect.height)
        switch shape {
        case .square: return Path(rect)
        case .rounded: return Path(roundedRect: rect, cornerRadius: s * 0.20)
        case .squircle: return Path(roundedRect: rect, cornerRadius: s * 0.34)
        case .circle: return Path(ellipseIn: rect)
        }
    }

    private func aspectFillRect(for imageSize: CGSize, inside rect: CGRect) -> CGRect {
        guard imageSize.width > 0, imageSize.height > 0 else { return rect }
        let scale = max(rect.width / imageSize.width, rect.height / imageSize.height)
        let w = imageSize.width * scale
        let h = imageSize.height * scale
        return CGRect(x: rect.midX - w / 2, y: rect.midY - h / 2, width: w, height: h)
    }

    // MARK: - Gradient Shading

    private func moduleShading(in rect: CGRect) -> GraphicsContext.Shading {
        if style.gradientType == .none {
            return .color(Color(argbHex: style.foregroundHex))
        }
        var stops: [Color] = [Color(argbHex: style.gradientStartHex)]
        if let mid = style.gradientMidHex, !mid.isEmpty {
            stops.append(Color(argbHex: mid))
        }
        stops.append(Color(argbHex: style.gradientEndHex))
        let gradient = Gradient(colors: stops)

        switch style.gradientType {
        case .none:
            return .color(Color(argbHex: style.foregroundHex))
        case .linear:
            let rad = style.gradientAngle * .pi / 180.0
            let dx = cos(rad) * rect.width * 0.5
            let dy = sin(rad) * rect.height * 0.5
            return .linearGradient(
                gradient,
                startPoint: CGPoint(x: rect.midX - dx, y: rect.midY - dy),
                endPoint: CGPoint(x: rect.midX + dx, y: rect.midY + dy)
            )
        case .radial:
            return .radialGradient(
                gradient,
                center: CGPoint(x: rect.midX, y: rect.midY),
                startRadius: 0,
                endRadius: max(rect.width, rect.height) * 0.65
            )
        case .sweep:
            return .conicGradient(
                gradient,
                center: CGPoint(x: rect.midX, y: rect.midY),
                angle: .degrees(style.gradientAngle)
            )
        }
    }

    // MARK: - Frames & CTA Badges (17 illustrated styles)

    /// Computes a strictly contained QR side length centered inside the given inner box.
    private func fitQrSide(boxW: CGFloat, boxH: CGFloat, qrScale: CGFloat, padRatio: CGFloat = 0.84) -> CGFloat {
        max(1, min(boxW, boxH) * padRatio * qrScale)
    }

    /// Parses an ARGB/RGB hex string into (r, g, b) in 0...1.
    private func rgbComponents(from hex: String) -> (Double, Double, Double) {
        let clean = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var value: UInt64 = 0
        Scanner(string: clean).scanHexInt64(&value)
        if clean.count == 8 {
            return (
                Double((value >> 16) & 0xFF) / 255.0,
                Double((value >> 8) & 0xFF) / 255.0,
                Double(value & 0xFF) / 255.0
            )
        }
        return (
            Double((value >> 16) & 0xFF) / 255.0,
            Double((value >> 8) & 0xFF) / 255.0,
            Double(value & 0xFF) / 255.0
        )
    }

    private func relativeLuminance(hex: String) -> Double {
        let (r, g, b) = rgbComponents(from: hex)
        func chan(_ c: Double) -> Double { c <= 0.03928 ? c / 12.92 : pow((c + 0.055) / 1.055, 2.4) }
        return 0.2126 * chan(r) + 0.7152 * chan(g) + 0.0722 * chan(b)
    }

    private func contrastRatio(_ hexA: String, _ hexB: String) -> Double {
        let l1 = relativeLuminance(hex: hexA)
        let l2 = relativeLuminance(hex: hexB)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private func highContrastHex(for backgroundHex: String) -> String {
        relativeLuminance(hex: backgroundHex) > 0.42 ? "#FF000000" : "#FFFFFFFF"
    }

    private func resolvedBarTextColor(textHex: String, framePrimaryHex: String) -> Color {
        contrastRatio(textHex, framePrimaryHex) >= 2.2
            ? Color(argbHex: textHex)
            : Color(argbHex: highContrastHex(for: framePrimaryHex))
    }

    private func resolvedOpenTextColor(framePrimaryHex: String, canvasBgHex: String) -> Color {
        contrastRatio(framePrimaryHex, canvasBgHex) >= 2.2
            ? Color(argbHex: framePrimaryHex)
            : Color(argbHex: highContrastHex(for: canvasBgHex))
    }

    private func resolvedAccentColor(accentHex: String, framePrimaryHex: String) -> Color {
        contrastRatio(accentHex, framePrimaryHex) >= 1.8
            ? Color(argbHex: accentHex)
            : Color(argbHex: highContrastHex(for: framePrimaryHex))
    }

    @ViewBuilder
    private func framedContent(frame: FrameStyle) -> some View {
        let primary = Color(argbHex: style.framePrimaryHex)
        let accent = resolvedAccentColor(accentHex: style.frameAccentHex, framePrimaryHex: style.framePrimaryHex)
        let textCol = resolvedBarTextColor(textHex: style.frameTextHex, framePrimaryHex: style.framePrimaryHex)
        let openTextCol = resolvedOpenTextColor(framePrimaryHex: style.framePrimaryHex, canvasBgHex: style.backgroundHex)
        let badgeCircleHex = highContrastHex(for: style.framePrimaryHex)
        let badgeCircleCol = Color(argbHex: badgeCircleHex)
        let badgeIconCol = Color(argbHex: highContrastHex(for: badgeCircleHex))
        let bgCol = Color(argbHex: style.backgroundHex)
        let cta = style.frameText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "SCAN ME" : style.frameText
        let qrScale = CGFloat(min(max(style.frameQrScale, 0.55), 1.0))

        GeometryReader { geo in
            let w = geo.size.width
            let h = geo.size.height
            let strokeW = max(2, w * 0.018)

            ZStack {
                switch frame {
                case .none:
                    EmptyView()

                case .simple:
                    let boxW = w * 0.82
                    let boxH = h * 0.86
                    let barH = h * 0.13
                    let side = fitQrSide(boxW: boxW, boxH: boxH - barH, qrScale: qrScale, padRatio: 0.86)
                    VStack(spacing: 0) {
                        ZStack {
                            bgCol
                            qrMatrixCanvas.frame(width: side, height: side)
                        }
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        Text(cta)
                            .font(.system(size: max(10, w * 0.068), weight: .heavy, design: .rounded))
                            .tracking(1.0)
                            .foregroundStyle(textCol)
                            .lineLimit(1).minimumScaleFactor(0.45)
                            .frame(maxWidth: .infinity)
                            .frame(height: barH)
                            .background(primary)
                    }
                    .frame(width: boxW, height: boxH)
                    .clipShape(RoundedRectangle(cornerRadius: w * 0.05))
                    .overlay(RoundedRectangle(cornerRadius: w * 0.05).stroke(primary, lineWidth: strokeW))

                case .topBubble:
                    let boxW = w * 0.78
                    let boxH = min(boxW, h * 0.68)
                    let side = fitQrSide(boxW: boxW, boxH: boxH, qrScale: qrScale, padRatio: 0.86)
                    VStack(spacing: h * 0.024) {
                        VStack(spacing: 0) {
                            Text(cta)
                                .font(.system(size: max(9, w * 0.06), weight: .heavy, design: .rounded))
                                .foregroundStyle(textCol)
                                .lineLimit(1).minimumScaleFactor(0.45)
                                .padding(.horizontal, w * 0.10)
                                .padding(.vertical, h * 0.026)
                                .background(RoundedRectangle(cornerRadius: w * 0.04).fill(primary))
                            TriangleDown().fill(primary).frame(width: w * 0.09, height: h * 0.032)
                        }
                        RoundedRectangle(cornerRadius: w * 0.05)
                            .fill(bgCol)
                            .overlay(RoundedRectangle(cornerRadius: w * 0.05).stroke(primary, lineWidth: strokeW))
                            .overlay(qrMatrixCanvas.frame(width: side, height: side))
                            .frame(width: boxW, height: boxH)
                    }

                case .bottomBubble:
                    let boxW = w * 0.78
                    let boxH = min(boxW, h * 0.68)
                    let side = fitQrSide(boxW: boxW, boxH: boxH, qrScale: qrScale, padRatio: 0.86)
                    VStack(spacing: h * 0.024) {
                        RoundedRectangle(cornerRadius: w * 0.05)
                            .fill(bgCol)
                            .overlay(RoundedRectangle(cornerRadius: w * 0.05).stroke(primary, lineWidth: strokeW))
                            .overlay(qrMatrixCanvas.frame(width: side, height: side))
                            .frame(width: boxW, height: boxH)
                        VStack(spacing: 0) {
                            TriangleUp().fill(primary).frame(width: w * 0.09, height: h * 0.032)
                            Text(cta)
                                .font(.system(size: max(9, w * 0.06), weight: .heavy, design: .rounded))
                                .foregroundStyle(textCol)
                                .lineLimit(1).minimumScaleFactor(0.45)
                                .padding(.horizontal, w * 0.10)
                                .padding(.vertical, h * 0.026)
                                .background(RoundedRectangle(cornerRadius: w * 0.04).fill(primary))
                        }
                    }

                case .pillBadge:
                    let boxW = w * 0.78
                    let boxH = min(boxW, h * 0.68)
                    let side = fitQrSide(boxW: boxW, boxH: boxH, qrScale: qrScale, padRatio: 0.86)
                    VStack(spacing: h * 0.032) {
                        RoundedRectangle(cornerRadius: w * 0.05)
                            .fill(bgCol)
                            .overlay(RoundedRectangle(cornerRadius: w * 0.05).stroke(primary, lineWidth: strokeW))
                            .overlay(qrMatrixCanvas.frame(width: side, height: side))
                            .frame(width: boxW, height: boxH)
                        HStack(spacing: w * 0.028) {
                            Circle()
                                .fill(badgeCircleCol)
                                .frame(width: h * 0.06, height: h * 0.06)
                                .overlay(Image(systemName: "qrcode").font(.system(size: h * 0.032, weight: .bold)).foregroundStyle(badgeIconCol))
                            Text(cta)
                                .font(.system(size: max(9, w * 0.056), weight: .heavy, design: .rounded))
                                .foregroundStyle(textCol)
                                .lineLimit(1).minimumScaleFactor(0.45)
                        }
                        .padding(.leading, w * 0.022)
                        .padding(.trailing, w * 0.075)
                        .padding(.vertical, h * 0.018)
                        .background(Capsule().fill(primary))
                    }

                case .envelope:
                    let envW = w * 0.84
                    let envH = h * 0.42
                    let side = fitQrSide(boxW: w * 0.56, boxH: h * 0.46, qrScale: qrScale, padRatio: 0.94)
                    VStack(spacing: 0) {
                        qrMatrixCanvas
                            .frame(width: side, height: side)
                            .padding(w * 0.03)
                            .background(RoundedRectangle(cornerRadius: w * 0.035).fill(bgCol))
                            .padding(.top, h * 0.05)
                        Spacer(minLength: h * 0.01)
                        EnvelopeFrontShape()
                            .fill(primary)
                            .frame(width: envW, height: envH)
                            .overlay(
                                Text(cta)
                                    .font(.system(size: max(9, w * 0.064), weight: .heavy, design: .rounded))
                                    .tracking(1.0)
                                    .foregroundStyle(textCol)
                                    .lineLimit(1).minimumScaleFactor(0.45)
                                    .padding(.bottom, h * 0.05),
                                alignment: .bottom
                            )
                    }
                    .padding(.bottom, h * 0.04)

                case .scriptText:
                    let side = fitQrSide(boxW: w * 0.72, boxH: h * 0.66, qrScale: qrScale, padRatio: 0.92)
                    VStack(spacing: h * 0.024) {
                        qrMatrixCanvas
                            .frame(width: side, height: side)
                            .padding(w * 0.025)
                            .background(RoundedRectangle(cornerRadius: w * 0.04).fill(bgCol))
                        VStack(spacing: 2) {
                            Text(cta)
                                .font(.system(size: max(13, w * 0.105), weight: .bold, design: .serif))
                                .italic()
                                .foregroundStyle(openTextCol)
                                .lineLimit(1).minimumScaleFactor(0.45)
                            ScriptUnderline()
                                .stroke(primary, style: StrokeStyle(lineWidth: max(2, w * 0.014), lineCap: .round))
                                .frame(width: w * 0.56, height: h * 0.028)
                        }
                    }

                case .curvedArrow:
                    let side = fitQrSide(boxW: w * 0.64, boxH: h * 0.66, qrScale: qrScale, padRatio: 0.92)
                    VStack(spacing: h * 0.024) {
                        qrMatrixCanvas
                            .frame(width: side, height: side)
                            .padding(w * 0.025)
                            .background(RoundedRectangle(cornerRadius: w * 0.04).fill(bgCol))
                            .overlay(alignment: .bottomLeading) {
                                CurvedUpArrow()
                                    .stroke(primary, style: StrokeStyle(lineWidth: max(2, w * 0.015), lineCap: .round, lineJoin: .round))
                                    .frame(width: w * 0.11, height: side * 0.72)
                                    .offset(x: -w * 0.125, y: h * 0.04)
                            }
                        Text(cta)
                            .font(.system(size: max(12, w * 0.095), weight: .bold, design: .serif))
                            .italic()
                            .foregroundStyle(openTextCol)
                            .lineLimit(1).minimumScaleFactor(0.45)
                    }

                case .plainBottom:
                    let boxW = w * 0.78
                    let boxH = min(boxW, h * 0.70)
                    let side = fitQrSide(boxW: boxW, boxH: boxH, qrScale: qrScale, padRatio: 0.86)
                    VStack(spacing: h * 0.032) {
                        RoundedRectangle(cornerRadius: w * 0.05)
                            .fill(bgCol)
                            .overlay(RoundedRectangle(cornerRadius: w * 0.05).stroke(primary, lineWidth: strokeW))
                            .overlay(qrMatrixCanvas.frame(width: side, height: side))
                            .frame(width: boxW, height: boxH)
                        Text(cta)
                            .font(.system(size: max(11, w * 0.082), weight: .heavy, design: .rounded))
                            .tracking(1.1)
                            .foregroundStyle(openTextCol)
                            .lineLimit(1).minimumScaleFactor(0.45)
                    }

                case .shoppingBag:
                    let bagW = w * 0.72
                    let bagH = h * 0.70
                    let barH = h * 0.12
                    let side = fitQrSide(boxW: bagW, boxH: bagH - barH, qrScale: qrScale, padRatio: 0.86)
                    VStack(spacing: -h * 0.01) {
                        BagHandleShape()
                            .stroke(primary, style: StrokeStyle(lineWidth: max(3, w * 0.030), lineCap: .round))
                            .frame(width: w * 0.32, height: h * 0.14)
                        VStack(spacing: 0) {
                            ZStack {
                                bgCol
                                qrMatrixCanvas.frame(width: side, height: side)
                            }
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                            Text(cta)
                                .font(.system(size: max(10, w * 0.064), weight: .heavy, design: .rounded))
                                .foregroundStyle(textCol)
                                .lineLimit(1).minimumScaleFactor(0.45)
                                .frame(maxWidth: .infinity)
                                .frame(height: barH)
                                .background(primary)
                        }
                        .clipShape(RoundedRectangle(cornerRadius: w * 0.05))
                        .overlay(RoundedRectangle(cornerRadius: w * 0.05).stroke(primary, lineWidth: strokeW * 1.3))
                        .frame(width: bagW, height: bagH)
                    }

                case .speedLines:
                    let boxW = w * 0.70
                    let boxH = h * 0.74
                    let barH = h * 0.12
                    let side = fitQrSide(boxW: boxW, boxH: boxH - barH, qrScale: qrScale, padRatio: 0.86)
                    ZStack {
                        SpeedLinesShape()
                            .stroke(primary, style: StrokeStyle(lineWidth: max(2, w * 0.014), lineCap: .round))
                            .frame(width: w * 0.94, height: h * 0.84)
                        VStack(spacing: 0) {
                            ZStack {
                                bgCol
                                qrMatrixCanvas.frame(width: side, height: side)
                            }
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                            Text(cta)
                                .font(.system(size: max(10, w * 0.062), weight: .heavy, design: .rounded))
                                .foregroundStyle(textCol)
                                .lineLimit(1).minimumScaleFactor(0.45)
                                .frame(maxWidth: .infinity)
                                .frame(height: barH)
                                .background(primary)
                        }
                        .clipShape(RoundedRectangle(cornerRadius: w * 0.05))
                        .overlay(RoundedRectangle(cornerRadius: w * 0.05).stroke(primary, lineWidth: strokeW * 1.25))
                        .frame(width: boxW, height: boxH)
                    }

                case .takeawayBag:
                    // Centered paper bag with strictly contained QR; side cup tucked cleanly outside left edge
                    let bagW = w * 0.56
                    let bagH = h * 0.74
                    let zigH = h * 0.065
                    let barH = h * 0.12
                    let side = fitQrSide(boxW: bagW, boxH: bagH - zigH - barH, qrScale: qrScale, padRatio: 0.84)
                    VStack(spacing: 0) {
                        BagTopZigzag()
                            .fill(primary)
                            .frame(width: bagW, height: zigH)
                        ZStack {
                            bgCol
                            qrMatrixCanvas.frame(width: side, height: side)
                        }
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        Text(cta)
                            .font(.system(size: max(9, w * 0.054), weight: .heavy, design: .rounded))
                            .foregroundStyle(textCol)
                            .lineLimit(1).minimumScaleFactor(0.45)
                            .frame(maxWidth: .infinity)
                            .frame(height: barH)
                            .background(primary)
                    }
                    .clipShape(RoundedRectangle(cornerRadius: w * 0.04))
                    .overlay(RoundedRectangle(cornerRadius: w * 0.04).stroke(primary, lineWidth: strokeW * 1.2))
                    .frame(width: bagW, height: bagH)
                    .overlay(alignment: .bottomLeading) {
                        VStack(spacing: 2) {
                            RoundedRectangle(cornerRadius: 2).fill(primary).frame(width: w * 0.11, height: h * 0.026)
                            RoundedRectangle(cornerRadius: 3).stroke(primary, lineWidth: max(1.6, strokeW * 0.75)).frame(width: w * 0.14, height: h * 0.03)
                            TakeawayCupShape()
                                .stroke(primary, lineWidth: max(1.8, strokeW * 0.9))
                                .frame(width: w * 0.12, height: h * 0.28)
                        }
                        .offset(x: -w * 0.165, y: -h * 0.02)
                    }

                case .giftBox:
                    let boxW = w * 0.68
                    let boxH = h * 0.56
                    let side = fitQrSide(boxW: boxW, boxH: boxH, qrScale: qrScale, padRatio: 0.85)
                    VStack(spacing: -h * 0.008) {
                        GiftBowShape()
                            .fill(primary)
                            .frame(width: w * 0.46, height: h * 0.13)
                        Text(cta)
                            .font(.system(size: max(9, w * 0.060), weight: .heavy, design: .rounded))
                            .foregroundStyle(textCol)
                            .lineLimit(1).minimumScaleFactor(0.45)
                            .frame(width: w * 0.80)
                            .padding(.vertical, h * 0.034)
                            .background(RoundedRectangle(cornerRadius: w * 0.03).fill(primary))
                        RoundedRectangle(cornerRadius: w * 0.04)
                            .fill(bgCol)
                            .overlay(RoundedRectangle(cornerRadius: w * 0.04).stroke(primary, lineWidth: strokeW))
                            .overlay(qrMatrixCanvas.frame(width: side, height: side))
                            .frame(width: boxW, height: boxH)
                    }

                case .coffeeCup:
                    let cupW = w * 0.60
                    let cupH = h * 0.52
                    let side = fitQrSide(boxW: cupW, boxH: cupH, qrScale: qrScale, padRatio: 0.83)
                    VStack(spacing: h * 0.016) {
                        SteamWavesShape()
                            .stroke(primary, style: StrokeStyle(lineWidth: max(2.2, w * 0.02), lineCap: .round))
                            .frame(width: w * 0.34, height: h * 0.11)
                        RoundedRectangle(cornerRadius: w * 0.06)
                            .fill(bgCol)
                            .overlay(RoundedRectangle(cornerRadius: w * 0.06).stroke(primary, lineWidth: strokeW * 1.3))
                            .overlay(qrMatrixCanvas.frame(width: side, height: side))
                            .frame(width: cupW, height: cupH)
                            .overlay(alignment: .trailing) {
                                CupHandleShape()
                                    .stroke(primary, style: StrokeStyle(lineWidth: max(3, w * 0.028), lineCap: .round))
                                    .frame(width: w * 0.12, height: h * 0.26)
                                    .offset(x: w * 0.115)
                            }
                        Capsule().fill(primary).frame(width: w * 0.68, height: max(4, h * 0.025))
                        Text(cta)
                            .font(.system(size: max(10, w * 0.072), weight: .heavy, design: .rounded))
                            .foregroundStyle(openTextCol)
                            .lineLimit(1).minimumScaleFactor(0.45)
                    }

                case .deliveryScooter:
                    let boxW = w * 0.56
                    let boxH = h * 0.54
                    let barH = h * 0.11
                    let side = fitQrSide(boxW: boxW, boxH: boxH - barH, qrScale: qrScale, padRatio: 0.84)
                    VStack(spacing: -h * 0.012) {
                        VStack(spacing: 0) {
                            ZStack {
                                bgCol
                                qrMatrixCanvas.frame(width: side, height: side)
                            }
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                            Text(cta)
                                .font(.system(size: max(8, w * 0.050), weight: .heavy, design: .rounded))
                                .foregroundStyle(textCol)
                                .lineLimit(1).minimumScaleFactor(0.45)
                                .frame(maxWidth: .infinity)
                                .frame(height: barH)
                                .background(primary)
                        }
                        .clipShape(RoundedRectangle(cornerRadius: w * 0.03))
                        .overlay(RoundedRectangle(cornerRadius: w * 0.03).stroke(primary, lineWidth: strokeW))
                        .frame(width: boxW, height: boxH)
                        .overlay(alignment: .bottomTrailing) {
                            Image(systemName: "scooter")
                                .resizable()
                                .scaledToFit()
                                .foregroundStyle(primary)
                                .frame(width: w * 0.20, height: h * 0.19)
                                .offset(x: w * 0.18, y: h * 0.08)
                        }
                        Capsule().fill(primary).frame(width: w * 0.58, height: max(4, h * 0.028))
                            .padding(.top, h * 0.035)
                        HStack(spacing: w * 0.30) {
                            Circle().fill(primary).frame(width: w * 0.125, height: w * 0.125)
                            Circle().fill(primary).frame(width: w * 0.125, height: w * 0.125)
                        }
                        .padding(.top, h * 0.024)
                    }

                case .chefHat:
                    let boxW = w * 0.68
                    let boxH = h * 0.60
                    let barH = h * 0.12
                    let side = fitQrSide(boxW: boxW, boxH: boxH - barH, qrScale: qrScale, padRatio: 0.85)
                    VStack(spacing: -h * 0.015) {
                        ChefHatShape()
                            .stroke(primary, style: StrokeStyle(lineWidth: max(2.2, strokeW * 1.1), lineCap: .round, lineJoin: .round))
                            .background(ChefHatShape().fill(bgCol))
                            .frame(width: w * 0.64, height: h * 0.24)
                        VStack(spacing: 0) {
                            ZStack {
                                bgCol
                                qrMatrixCanvas.frame(width: side, height: side)
                            }
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                            Text(cta)
                                .font(.system(size: max(9, w * 0.060), weight: .heavy, design: .rounded))
                                .foregroundStyle(textCol)
                                .lineLimit(1).minimumScaleFactor(0.45)
                                .frame(maxWidth: .infinity)
                                .frame(height: barH)
                                .background(primary)
                        }
                        .clipShape(RoundedRectangle(cornerRadius: w * 0.04))
                        .overlay(RoundedRectangle(cornerRadius: w * 0.04).stroke(primary, lineWidth: strokeW * 1.2))
                        .frame(width: boxW, height: boxH)
                    }

                case .notchBar:
                    let side = fitQrSide(boxW: w * 0.72, boxH: h * 0.66, qrScale: qrScale, padRatio: 0.90)
                    VStack(spacing: h * 0.018) {
                        qrMatrixCanvas
                            .frame(width: side, height: side)
                            .padding(w * 0.025)
                            .background(RoundedRectangle(cornerRadius: w * 0.04).fill(bgCol))
                        VStack(spacing: 0) {
                            TriangleUp().fill(primary).frame(width: w * 0.10, height: h * 0.032)
                            Text(cta)
                                .font(.system(size: max(10, w * 0.068), weight: .heavy, design: .rounded))
                                .tracking(1.0)
                                .foregroundStyle(textCol)
                                .lineLimit(1).minimumScaleFactor(0.45)
                                .frame(width: w * 0.78)
                                .padding(.vertical, h * 0.040)
                                .background(RoundedRectangle(cornerRadius: w * 0.025).fill(primary))
                        }
                    }
                }
            }
            .frame(width: w, height: h)
        }
    }
}

private struct TriangleUp: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.midX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.maxY))
        p.closeSubpath()
        return p
    }
}

private struct TriangleDown: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.midX, y: rect.maxY))
        p.closeSubpath()
        return p
    }
}

private struct EnvelopeFrontShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.midX, y: rect.height * 0.42))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.maxY))
        p.closeSubpath()
        return p
    }
}

private struct BagHandleShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX + rect.width * 0.12, y: rect.maxY))
        p.addCurve(to: CGPoint(x: rect.maxX - rect.width * 0.12, y: rect.maxY),
                   control1: CGPoint(x: rect.minX, y: rect.minY - rect.height * 0.2),
                   control2: CGPoint(x: rect.maxX, y: rect.minY - rect.height * 0.2))
        return p
    }
}

private struct BagTopZigzag: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        let teeth = 7
        let tw = rect.width / CGFloat(teeth)
        p.move(to: CGPoint(x: rect.minX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.height * 0.35))
        for i in 0..<teeth {
            let x = rect.minX + CGFloat(i) * tw
            p.addLine(to: CGPoint(x: x + tw * 0.5, y: rect.minY))
            p.addLine(to: CGPoint(x: x + tw, y: rect.height * 0.35))
        }
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY))
        p.closeSubpath()
        return p
    }
}

private struct TakeawayCupShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX - rect.width * 0.16, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX + rect.width * 0.16, y: rect.maxY))
        p.closeSubpath()
        return p
    }
}

private struct GiftBowShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        let cx = rect.midX
        let by = rect.maxY
        p.move(to: CGPoint(x: cx, y: by))
        p.addCurve(to: CGPoint(x: rect.minX + rect.width * 0.1, y: rect.minY + rect.height * 0.2),
                   control1: CGPoint(x: cx - rect.width * 0.15, y: rect.minY),
                   control2: CGPoint(x: rect.minX, y: rect.minY))
        p.addCurve(to: CGPoint(x: cx, y: by),
                   control1: CGPoint(x: rect.minX + rect.width * 0.2, y: by),
                   control2: CGPoint(x: cx - rect.width * 0.1, y: by))
        p.move(to: CGPoint(x: cx, y: by))
        p.addCurve(to: CGPoint(x: rect.maxX - rect.width * 0.1, y: rect.minY + rect.height * 0.2),
                   control1: CGPoint(x: cx + rect.width * 0.15, y: rect.minY),
                   control2: CGPoint(x: rect.maxX, y: rect.minY))
        p.addCurve(to: CGPoint(x: cx, y: by),
                   control1: CGPoint(x: rect.maxX - rect.width * 0.2, y: by),
                   control2: CGPoint(x: cx + rect.width * 0.1, y: by))
        return p
    }
}

private struct SteamWavesShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        for idx in 0..<3 {
            let x = rect.minX + rect.width * (0.18 + CGFloat(idx) * 0.32)
            p.move(to: CGPoint(x: x, y: rect.maxY))
            p.addCurve(to: CGPoint(x: x, y: rect.minY),
                       control1: CGPoint(x: x - rect.width * 0.12, y: rect.height * 0.6),
                       control2: CGPoint(x: x + rect.width * 0.12, y: rect.height * 0.3))
        }
        return p
    }
}

private struct CupHandleShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX, y: rect.minY + rect.height * 0.1))
        p.addCurve(to: CGPoint(x: rect.minX, y: rect.maxY - rect.height * 0.1),
                   control1: CGPoint(x: rect.maxX, y: rect.minY),
                   control2: CGPoint(x: rect.maxX, y: rect.maxY))
        return p
    }
}

private struct ChefHatShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX + rect.width * 0.16, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX + rect.width * 0.16, y: rect.height * 0.65))
        p.addCurve(to: CGPoint(x: rect.minX + rect.width * 0.25, y: rect.height * 0.25),
                   control1: CGPoint(x: rect.minX - rect.width * 0.05, y: rect.height * 0.50),
                   control2: CGPoint(x: rect.minX + rect.width * 0.05, y: rect.height * 0.22))
        p.addCurve(to: CGPoint(x: rect.maxX - rect.width * 0.25, y: rect.height * 0.25),
                   control1: CGPoint(x: rect.midX - rect.width * 0.18, y: rect.minY - rect.height * 0.1),
                   control2: CGPoint(x: rect.midX + rect.width * 0.18, y: rect.minY - rect.height * 0.1))
        p.addCurve(to: CGPoint(x: rect.maxX - rect.width * 0.16, y: rect.height * 0.65),
                   control1: CGPoint(x: rect.maxX - rect.width * 0.05, y: rect.height * 0.22),
                   control2: CGPoint(x: rect.maxX + rect.width * 0.05, y: rect.height * 0.50))
        p.addLine(to: CGPoint(x: rect.maxX - rect.width * 0.16, y: rect.maxY))
        p.closeSubpath()
        return p
    }
}

private struct SpeedLinesShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        // Diagonal action lines around frame
        let segments: [(CGFloat, CGFloat, CGFloat, CGFloat)] = [
            (0.06, 0.22, 0.12, 0.14), (0.03, 0.42, 0.10, 0.34), (0.05, 0.66, 0.12, 0.58),
            (0.88, 0.20, 0.95, 0.12), (0.90, 0.45, 0.97, 0.37), (0.87, 0.72, 0.94, 0.64),
            (0.22, 0.05, 0.30, 0.02), (0.68, 0.05, 0.76, 0.02),
            (0.18, 0.96, 0.28, 0.92), (0.72, 0.96, 0.82, 0.92)
        ]
        for (x1, y1, x2, y2) in segments {
            p.move(to: CGPoint(x: rect.minX + rect.width * x1, y: rect.minY + rect.height * y1))
            p.addLine(to: CGPoint(x: rect.minX + rect.width * x2, y: rect.minY + rect.height * y2))
        }
        return p
    }
}

private struct ScriptUnderline: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX, y: rect.maxY))
        p.addQuadCurve(to: CGPoint(x: rect.maxX, y: rect.minY + rect.height * 0.4),
                       control: CGPoint(x: rect.midX, y: rect.minY))
        return p
    }
}

private struct CurvedUpArrow: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.maxX * 0.8, y: rect.maxY))
        p.addQuadCurve(to: CGPoint(x: rect.midX, y: rect.minY),
                       control: CGPoint(x: rect.minX - rect.width * 0.1, y: rect.midY))
        p.move(to: CGPoint(x: rect.midX - rect.width * 0.35, y: rect.minY + rect.height * 0.14))
        p.addLine(to: CGPoint(x: rect.midX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.midX + rect.width * 0.32, y: rect.minY + rect.height * 0.15))
        return p
    }
}

// MARK: - Brand Logo & Descriptive Icons

/// Modern JoQR vector logo mark (no "J" letter — emerald-to-indigo scan-frame motif).
struct JoQrLogoMark: View {
    var size: CGFloat = 56

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.26, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [Color(argbHex: "#FF0E3A33"), Color(argbHex: "#FF1E1B4B")],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
            Canvas { ctx, s in
                let w = s.width
                let h = s.height
                let pad = w * 0.18
                let len = w * 0.20
                let lw = max(2.2, w * 0.068)
                let grad = GraphicsContext.Shading.linearGradient(
                    Gradient(colors: [Color(argbHex: "#FF10B981"), Color(argbHex: "#FF22D3EE")]),
                    startPoint: CGPoint(x: pad, y: pad),
                    endPoint: CGPoint(x: w - pad, y: h - pad)
                )

                var b = Path()
                b.move(to: CGPoint(x: pad, y: pad + len))
                b.addLine(to: CGPoint(x: pad, y: pad))
                b.addLine(to: CGPoint(x: pad + len, y: pad))
                b.move(to: CGPoint(x: w - pad - len, y: pad))
                b.addLine(to: CGPoint(x: w - pad, y: pad))
                b.addLine(to: CGPoint(x: w - pad, y: pad + len))
                b.move(to: CGPoint(x: w - pad, y: h - pad - len))
                b.addLine(to: CGPoint(x: w - pad, y: h - pad))
                b.addLine(to: CGPoint(x: w - pad - len, y: h - pad))
                b.move(to: CGPoint(x: pad + len, y: h - pad))
                b.addLine(to: CGPoint(x: pad, y: h - pad))
                b.addLine(to: CGPoint(x: pad, y: h - pad - len))
                ctx.stroke(b, with: grad, style: StrokeStyle(lineWidth: lw, lineCap: .round, lineJoin: .round))

                // Stylized 2x2 QR finder cluster inside
                let sq = w * 0.15
                let gap = w * 0.06
                let cx = w / 2
                let cy = h / 2
                let rects = [
                    CGRect(x: cx - sq - gap / 2, y: cy - sq - gap / 2, width: sq, height: sq),
                    CGRect(x: cx + gap / 2, y: cy - sq - gap / 2, width: sq, height: sq),
                    CGRect(x: cx - sq - gap / 2, y: cy + gap / 2, width: sq, height: sq)
                ]
                for r in rects {
                    ctx.fill(Path(roundedRect: r, cornerRadius: sq * 0.25), with: .color(.white))
                }
                let dot = CGRect(x: cx + gap / 2, y: cy + gap / 2, width: sq, height: sq)
                ctx.fill(Path(ellipseIn: dot), with: grad)
            }
        }
        .frame(width: size, height: size)
    }
}

struct ModuleShapeIcon: View {
    let shape: ModuleShape
    let color: Color

    var body: some View {
        Canvas { ctx, size in
            let cell = min(size.width, size.height) / 3.4
            let gap = cell * 0.16
            let originX = (size.width - (cell * 3 + gap * 2)) / 2
            let originY = (size.height - (cell * 3 + gap * 2)) / 2
            let pattern = [(0, 0), (1, 0), (2, 1), (0, 2), (1, 1), (2, 2)]
            var p = Path()
            for (c, r) in pattern {
                let rect = CGRect(x: originX + CGFloat(c) * (cell + gap), y: originY + CGFloat(r) * (cell + gap), width: cell, height: cell)
                switch shape {
                case .square: p.addRect(rect)
                case .rounded: p.addRoundedRect(in: rect, cornerSize: CGSize(width: cell * 0.28, height: cell * 0.28))
                case .dots: p.addEllipse(in: rect)
                case .microDots: p.addEllipse(in: rect.insetBy(dx: cell * 0.22, dy: cell * 0.22))
                case .diamond:
                    p.move(to: CGPoint(x: rect.midX, y: rect.minY))
                    p.addLine(to: CGPoint(x: rect.maxX, y: rect.midY))
                    p.addLine(to: CGPoint(x: rect.midX, y: rect.maxY))
                    p.addLine(to: CGPoint(x: rect.minX, y: rect.midY))
                    p.closeSubpath()
                case .classy: p.addRoundedRect(in: rect.insetBy(dx: cell * 0.08, dy: cell * 0.08), cornerSize: CGSize(width: cell * 0.16, height: cell * 0.16))
                case .liquid:
                    let wide = (c == 0 && r == 0) ? rect.union(CGRect(x: originX + (cell + gap), y: originY, width: cell, height: cell)) : rect
                    p.addRoundedRect(in: wide, cornerSize: CGSize(width: cell * 0.45, height: cell * 0.45))
                }
            }
            ctx.fill(p, with: .color(color))
        }
        .frame(width: 28, height: 28)
    }
}

struct EyeStyleIcon: View {
    let style: EyeStyle
    let color: Color

    var body: some View {
        Canvas { ctx, size in
            let s = min(size.width, size.height) * 0.80
            let outer = CGRect(x: (size.width - s) / 2, y: (size.height - s) / 2, width: s, height: s)
            let inner = outer.insetBy(dx: s * 0.27, dy: s * 0.27)
            let lw = max(2.2, s * 0.16)
            switch style {
            case .square:
                ctx.stroke(Path(outer), with: .color(color), lineWidth: lw)
                ctx.fill(Path(inner), with: .color(color))
            case .rounded:
                ctx.stroke(Path(roundedRect: outer, cornerRadius: s * 0.22), with: .color(color), lineWidth: lw)
                ctx.fill(Path(roundedRect: inner, cornerRadius: inner.width * 0.24), with: .color(color))
            case .squircle:
                ctx.stroke(Path(roundedRect: outer, cornerRadius: s * 0.32), with: .color(color), lineWidth: lw)
                ctx.fill(Path(roundedRect: inner, cornerRadius: inner.width * 0.36), with: .color(color))
            case .circle:
                ctx.stroke(Path(ellipseIn: outer), with: .color(color), lineWidth: lw)
                ctx.fill(Path(ellipseIn: inner), with: .color(color))
            case .dotRing:
                ctx.stroke(Path(roundedRect: outer, cornerRadius: s * 0.34), with: .color(color), lineWidth: lw)
                ctx.fill(Path(ellipseIn: inner), with: .color(color))
            case .leaf:
                let r = s * 0.40
                let op = leafPath(in: outer, radius: r)
                let ir = inner.width * 0.40
                let ip = leafPath(in: inner, radius: ir)
                ctx.stroke(op, with: .color(color), lineWidth: lw)
                ctx.fill(ip, with: .color(color))
            }
        }
        .frame(width: 28, height: 28)
    }

    private func leafPath(in rect: CGRect, radius: CGFloat) -> Path {
        let r = min(radius, min(rect.width, rect.height) * 0.5)
        var p = Path()
        p.move(to: CGPoint(x: rect.minX + r, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY - r))
        p.addArc(center: CGPoint(x: rect.maxX - r, y: rect.maxY - r), radius: r, startAngle: .degrees(0), endAngle: .degrees(90), clockwise: false)
        p.addLine(to: CGPoint(x: rect.minX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.minY + r))
        p.addArc(center: CGPoint(x: rect.minX + r, y: rect.minY + r), radius: r, startAngle: .degrees(180), endAngle: .degrees(270), clockwise: false)
        p.closeSubpath()
        return p
    }
}

struct GradientTypeIcon: View {
    let type: GradientType
    let start: Color
    let end: Color

    var body: some View {
        Group {
            switch type {
            case .none:
                RoundedRectangle(cornerRadius: 7).fill(start)
            case .linear:
                RoundedRectangle(cornerRadius: 7)
                    .fill(LinearGradient(colors: [start, end], startPoint: .topLeading, endPoint: .bottomTrailing))
            case .radial:
                RoundedRectangle(cornerRadius: 7)
                    .fill(RadialGradient(colors: [start, end], center: .center, startRadius: 2, endRadius: 16))
            case .sweep:
                RoundedRectangle(cornerRadius: 7)
                    .fill(AngularGradient(colors: [start, end, start], center: .center))
            }
        }
        .frame(width: 26, height: 26)
        .overlay(RoundedRectangle(cornerRadius: 7).stroke(.black.opacity(0.08), lineWidth: 1))
    }
}

struct FrameStyleIcon: View {
    let style: FrameStyle
    let primary: Color
    let accent: Color

    var body: some View {
        ZStack {
            switch style {
            case .none:
                Image(systemName: "nosign")
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(.secondary)
            case .simple:
                VStack(spacing: 0) {
                    Image(systemName: "qrcode").font(.system(size: 12)).frame(maxWidth: .infinity, maxHeight: .infinity)
                    Rectangle().fill(primary).frame(height: 6)
                }
                .background(Color(.systemBackground))
                .clipShape(RoundedRectangle(cornerRadius: 4))
                .overlay(RoundedRectangle(cornerRadius: 4).stroke(primary, lineWidth: 1.4))
            case .topBubble:
                VStack(spacing: 1.5) {
                    Capsule().fill(primary).frame(width: 20, height: 5)
                    RoundedRectangle(cornerRadius: 3).stroke(primary, lineWidth: 1.3)
                        .overlay(Image(systemName: "qrcode").font(.system(size: 10)))
                }
            case .bottomBubble:
                VStack(spacing: 1.5) {
                    RoundedRectangle(cornerRadius: 3).stroke(primary, lineWidth: 1.3)
                        .overlay(Image(systemName: "qrcode").font(.system(size: 10)))
                    Capsule().fill(primary).frame(width: 20, height: 5)
                }
            case .pillBadge:
                VStack(spacing: 2) {
                    RoundedRectangle(cornerRadius: 3).stroke(primary, lineWidth: 1.3)
                        .overlay(Image(systemName: "qrcode").font(.system(size: 10)))
                    Capsule().fill(primary).frame(width: 22, height: 6)
                        .overlay(Circle().fill(.white).frame(width: 4, height: 4).padding(.leading, 2), alignment: .leading)
                }
            case .envelope:
                Image(systemName: "envelope.open.fill")
                    .font(.system(size: 19)).foregroundStyle(primary)
            case .scriptText:
                VStack(spacing: 1) {
                    Image(systemName: "qrcode").font(.system(size: 13))
                    Text("Scan").font(.system(size: 7, weight: .bold, design: .serif)).italic().foregroundStyle(primary)
                }
            case .curvedArrow:
                HStack(spacing: 1) {
                    Image(systemName: "arrow.turn.right.up").font(.system(size: 8, weight: .bold)).foregroundStyle(primary)
                    Image(systemName: "qrcode").font(.system(size: 12))
                }
            case .plainBottom:
                VStack(spacing: 1) {
                    RoundedRectangle(cornerRadius: 3).stroke(primary, lineWidth: 1.2)
                        .overlay(Image(systemName: "qrcode").font(.system(size: 10)))
                    Text("SCAN").font(.system(size: 5, weight: .heavy)).foregroundStyle(primary)
                }
            case .shoppingBag:
                Image(systemName: "bag.fill").font(.system(size: 20)).foregroundStyle(primary)
            case .speedLines:
                ZStack {
                    Image(systemName: "sparkles").font(.system(size: 22)).foregroundStyle(primary.opacity(0.45))
                    Image(systemName: "qrcode").font(.system(size: 11)).foregroundStyle(primary)
                }
            case .takeawayBag:
                Image(systemName: "takeoutbag.and.cup.and.straw.fill").font(.system(size: 19)).foregroundStyle(primary)
            case .giftBox:
                Image(systemName: "gift.fill").font(.system(size: 20)).foregroundStyle(primary)
            case .coffeeCup:
                Image(systemName: "cup.and.saucer.fill").font(.system(size: 19)).foregroundStyle(primary)
            case .deliveryScooter:
                Image(systemName: "scooter").font(.system(size: 19)).foregroundStyle(primary)
            case .chefHat:
                VStack(spacing: 0) {
                    ChefHatShape().fill(primary).frame(width: 18, height: 8)
                    RoundedRectangle(cornerRadius: 2).stroke(primary, lineWidth: 1.2)
                        .overlay(Image(systemName: "qrcode").font(.system(size: 9)))
                }
            case .notchBar:
                VStack(spacing: 0) {
                    Image(systemName: "qrcode").font(.system(size: 12))
                    TriangleUp().fill(primary).frame(width: 5, height: 3)
                    Rectangle().fill(primary).frame(width: 22, height: 5)
                }
            }
        }
        .frame(width: 28, height: 30)
    }
}
