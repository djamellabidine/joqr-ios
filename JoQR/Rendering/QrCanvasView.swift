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

            var path = Path()
            for row in 0..<dim {
                for col in 0..<dim {
                    guard matrix.isDataModule(col, row) else { continue }
                    let cell = CGRect(
                        x: startX + CGFloat(col) * modSize,
                        y: startY + CGFloat(row) * modSize,
                        width: modSize,
                        height: modSize
                    )
                    if let hole = logoHole, hole.intersects(cell) { continue }
                    addModule(to: &path, rect: cell, col: col, row: row)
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

    private func addModule(to path: inout Path, rect: CGRect, col: Int, row: Int) {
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
            let right = matrix.isDataModule(col + 1, row)
            let left = matrix.isDataModule(col - 1, row)
            let down = matrix.isDataModule(col, row + 1)
            let up = matrix.isDataModule(col, row - 1)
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

    // MARK: - Frames & CTA Badges

    @ViewBuilder
    private func framedContent(frame: FrameStyle) -> some View {
        let primary = Color(argbHex: style.framePrimaryHex)
        let accent = Color(argbHex: style.frameAccentHex)
        let textCol = Color(argbHex: style.frameTextHex)
        let cta = style.frameText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "SCAN ME" : style.frameText
        let qrScale = CGFloat(min(max(style.frameQrScale, 0.55), 1.0))

        GeometryReader { geo in
            let w = geo.size.width
            let h = geo.size.height
            let pad = w * 0.06
            let maxQrSide = min(w - pad * 2.4, h * 0.72) * qrScale

            ZStack {
                switch frame {
                case .none:
                    EmptyView()
                case .simple:
                    RoundedRectangle(cornerRadius: w * 0.07)
                        .fill(Color(argbHex: style.backgroundHex))
                        .overlay(
                            RoundedRectangle(cornerRadius: w * 0.07)
                                .stroke(primary, lineWidth: max(2, w * 0.012))
                        )
                    VStack(spacing: w * 0.03) {
                        Spacer(minLength: pad)
                        qrMatrixCanvas
                            .frame(width: maxQrSide, height: maxQrSide)
                        Text(cta)
                            .font(.system(size: max(10, w * 0.058), weight: .heavy, design: .rounded))
                            .tracking(1.2)
                            .foregroundStyle(textCol)
                            .lineLimit(1)
                            .minimumScaleFactor(0.5)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, w * 0.04)
                            .background(primary)
                    }
                    .clipShape(RoundedRectangle(cornerRadius: w * 0.07))

                case .pillBadge:
                    RoundedRectangle(cornerRadius: w * 0.08)
                        .fill(Color(argbHex: style.backgroundHex))
                        .overlay(
                            RoundedRectangle(cornerRadius: w * 0.08)
                                .stroke(primary.opacity(0.28), lineWidth: max(1.5, w * 0.008))
                        )
                        .shadow(color: primary.opacity(0.16), radius: w * 0.04, y: w * 0.02)
                    VStack(spacing: w * 0.04) {
                        Spacer(minLength: pad)
                        qrMatrixCanvas
                            .frame(width: maxQrSide, height: maxQrSide)
                        Text(cta)
                            .font(.system(size: max(10, w * 0.052), weight: .bold, design: .rounded))
                            .tracking(1.1)
                            .foregroundStyle(textCol)
                            .lineLimit(1)
                            .minimumScaleFactor(0.5)
                            .padding(.horizontal, w * 0.10)
                            .padding(.vertical, w * 0.032)
                            .background(Capsule().fill(primary))
                        Spacer(minLength: w * 0.04)
                    }

                case .cornerBrackets:
                    RoundedRectangle(cornerRadius: w * 0.08)
                        .fill(Color(argbHex: style.backgroundHex))
                        .shadow(color: .black.opacity(0.08), radius: w * 0.04, y: w * 0.015)
                    VStack(spacing: w * 0.04) {
                        Spacer(minLength: pad)
                        ZStack {
                            qrMatrixCanvas
                                .frame(width: maxQrSide, height: maxQrSide)
                            CornerBracketShape()
                                .stroke(
                                    LinearGradient(colors: [primary, accent], startPoint: .topLeading, endPoint: .bottomTrailing),
                                    style: StrokeStyle(lineWidth: max(3, w * 0.018), lineCap: .round, lineJoin: .round)
                                )
                                .frame(width: maxQrSide + w * 0.05, height: maxQrSide + w * 0.05)
                        }
                        Text(cta)
                            .font(.system(size: max(10, w * 0.052), weight: .heavy, design: .rounded))
                            .tracking(1.4)
                            .foregroundStyle(textCol)
                            .lineLimit(1)
                            .minimumScaleFactor(0.5)
                            .padding(.horizontal, w * 0.09)
                            .padding(.vertical, w * 0.028)
                            .background(Capsule().fill(accent.opacity(0.22)))
                        Spacer(minLength: w * 0.04)
                    }

                case .minimalCard:
                    RoundedRectangle(cornerRadius: w * 0.09)
                        .fill(primary)
                        .shadow(color: primary.opacity(0.22), radius: w * 0.05, y: w * 0.02)
                    VStack(spacing: w * 0.035) {
                        RoundedRectangle(cornerRadius: w * 0.06)
                            .fill(Color(argbHex: style.backgroundHex))
                            .overlay(
                                qrMatrixCanvas
                                    .frame(width: maxQrSide * 0.94, height: maxQrSide * 0.94)
                            )
                            .padding(w * 0.05)
                        Text(cta)
                            .font(.system(size: max(10, w * 0.058), weight: .bold, design: .rounded))
                            .tracking(1.2)
                            .foregroundStyle(textCol)
                            .lineLimit(1)
                            .minimumScaleFactor(0.5)
                            .padding(.bottom, w * 0.05)
                    }

                case .gradientBorder:
                    RoundedRectangle(cornerRadius: w * 0.085)
                        .fill(LinearGradient(colors: [primary, accent], startPoint: .topLeading, endPoint: .bottomTrailing))
                    VStack(spacing: w * 0.03) {
                        RoundedRectangle(cornerRadius: w * 0.06)
                            .fill(Color(argbHex: style.backgroundHex))
                            .overlay(
                                qrMatrixCanvas
                                    .frame(width: maxQrSide * 0.94, height: maxQrSide * 0.94)
                            )
                            .padding(.horizontal, w * 0.045)
                            .padding(.top, w * 0.045)
                        Text(cta)
                            .font(.system(size: max(10, w * 0.054), weight: .heavy, design: .rounded))
                            .tracking(1.2)
                            .foregroundStyle(textCol)
                            .lineLimit(1)
                            .minimumScaleFactor(0.5)
                            .padding(.bottom, w * 0.045)
                    }

                case .speechBubble:
                    VStack(spacing: w * 0.025) {
                        RoundedRectangle(cornerRadius: w * 0.08)
                            .fill(Color(argbHex: style.backgroundHex))
                            .overlay(
                                RoundedRectangle(cornerRadius: w * 0.08)
                                    .stroke(primary, lineWidth: max(2.5, w * 0.015))
                            )
                            .overlay(
                                qrMatrixCanvas
                                    .frame(width: maxQrSide * 0.95, height: maxQrSide * 0.95)
                            )
                        Text(cta)
                            .font(.system(size: max(10, w * 0.052), weight: .heavy, design: .rounded))
                            .tracking(1.2)
                            .foregroundStyle(textCol)
                            .lineLimit(1)
                            .minimumScaleFactor(0.5)
                            .padding(.horizontal, w * 0.11)
                            .padding(.vertical, w * 0.032)
                            .background(Capsule().fill(primary))
                    }
                    .padding(w * 0.02)

                case .ribbonTag:
                    RoundedRectangle(cornerRadius: w * 0.08)
                        .fill(Color(argbHex: style.backgroundHex))
                        .overlay(
                            RoundedRectangle(cornerRadius: w * 0.08)
                                .stroke(primary.opacity(0.35), lineWidth: max(2, w * 0.01))
                        )
                    VStack(spacing: w * 0.03) {
                        Spacer(minLength: pad)
                        qrMatrixCanvas
                            .frame(width: maxQrSide, height: maxQrSide)
                        Text(cta)
                            .font(.system(size: max(10, w * 0.054), weight: .heavy, design: .rounded))
                            .tracking(1.3)
                            .foregroundStyle(textCol)
                            .lineLimit(1)
                            .minimumScaleFactor(0.5)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, w * 0.032)
                            .background(
                                LinearGradient(colors: [primary, accent], startPoint: .leading, endPoint: .trailing)
                            )
                            .padding(.horizontal, w * 0.03)
                        Spacer(minLength: w * 0.04)
                    }

                case .doubleBorder:
                    RoundedRectangle(cornerRadius: w * 0.08)
                        .fill(primary)
                        .overlay(
                            RoundedRectangle(cornerRadius: w * 0.065)
                                .stroke(accent, lineWidth: max(1.5, w * 0.008))
                                .padding(w * 0.025)
                        )
                    VStack(spacing: w * 0.035) {
                        Spacer(minLength: pad * 1.1)
                        RoundedRectangle(cornerRadius: w * 0.04)
                            .fill(Color(argbHex: style.backgroundHex))
                            .frame(width: maxQrSide, height: maxQrSide)
                            .overlay(qrMatrixCanvas.frame(width: maxQrSide * 0.96, height: maxQrSide * 0.96))
                        Text(cta)
                            .font(.system(size: max(10, w * 0.054), weight: .bold, design: .serif))
                            .tracking(2.0)
                            .foregroundStyle(textCol)
                            .lineLimit(1)
                            .minimumScaleFactor(0.5)
                        Spacer(minLength: w * 0.045)
                    }

                case .neonGlow:
                    RoundedRectangle(cornerRadius: w * 0.08)
                        .fill(primary)
                        .overlay(
                            RoundedRectangle(cornerRadius: w * 0.08)
                                .stroke(accent, lineWidth: max(2.5, w * 0.015))
                        )
                        .shadow(color: accent.opacity(0.55), radius: w * 0.05)
                    VStack(spacing: w * 0.035) {
                        Spacer(minLength: pad)
                        RoundedRectangle(cornerRadius: w * 0.05)
                            .fill(Color(argbHex: style.backgroundHex))
                            .frame(width: maxQrSide, height: maxQrSide)
                            .overlay(qrMatrixCanvas.frame(width: maxQrSide * 0.96, height: maxQrSide * 0.96))
                        Text(cta)
                            .font(.system(size: max(10, w * 0.054), weight: .heavy, design: .rounded))
                            .tracking(1.6)
                            .foregroundStyle(textCol)
                            .lineLimit(1)
                            .minimumScaleFactor(0.5)
                        Spacer(minLength: w * 0.04)
                    }
                }
            }
            .frame(width: w, height: h)
        }
    }
}

private struct CornerBracketShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        let len = min(rect.width, rect.height) * 0.20
        // Top-left
        p.move(to: CGPoint(x: rect.minX, y: rect.minY + len))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.minX + len, y: rect.minY))
        // Top-right
        p.move(to: CGPoint(x: rect.maxX - len, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY + len))
        // Bottom-right
        p.move(to: CGPoint(x: rect.maxX, y: rect.maxY - len))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.maxX - len, y: rect.maxY))
        // Bottom-left
        p.move(to: CGPoint(x: rect.minX + len, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.maxY - len))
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
            RoundedRectangle(cornerRadius: 5)
                .fill(Color(.systemBackground))
                .overlay(RoundedRectangle(cornerRadius: 5).stroke(style == .none ? Color.secondary.opacity(0.4) : primary, lineWidth: 1.5))
            if style == .none {
                Image(systemName: "qrcode").font(.system(size: 13))
            } else if style == .cornerBrackets {
                CornerBracketShape().stroke(accent, lineWidth: 1.6).padding(4)
                Image(systemName: "qrcode").font(.system(size: 9))
            } else {
                VStack(spacing: 2) {
                    Image(systemName: "qrcode").font(.system(size: 10))
                    Capsule().fill(style == .gradientBorder ? accent : primary).frame(width: 16, height: 4)
                }
            }
        }
        .frame(width: 26, height: 30)
    }
}
