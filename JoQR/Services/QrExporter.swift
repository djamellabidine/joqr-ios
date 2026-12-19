// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI
import UIKit

enum QrExporter {
    @MainActor
    static func renderImage(
        matrix: QrMatrix,
        style: QrStyle,
        logoImage: UIImage?,
        resolution: Int,
        includeFrame: Bool = true
    ) -> UIImage? {
        let showFrame = includeFrame && style.frameStyle != .none
        let width = CGFloat(max(256, min(resolution, 4096)))
        let height = showFrame ? (width * 1.18).rounded() : width

        let view = QrCanvasView(
            matrix: matrix,
            style: style,
            logoImage: logoImage,
            showFrame: showFrame,
            size: width
        )
        .frame(width: width, height: height)

        let renderer = ImageRenderer(content: view)
        renderer.scale = 1.0
        renderer.isOpaque = !style.transparentBackground
        return renderer.uiImage
    }

    @MainActor
    static func exportData(
        format: ExportFormat,
        matrix: QrMatrix,
        style: QrStyle,
        logoImage: UIImage?,
        resolution: Int
    ) -> Data? {
        switch format {
        case .png:
            return renderImage(matrix: matrix, style: style, logoImage: logoImage, resolution: resolution)?.pngData()
        case .jpg:
            var opaqueStyle = style
            opaqueStyle.transparentBackground = false
            return renderImage(matrix: matrix, style: opaqueStyle, logoImage: logoImage, resolution: resolution)?.jpegData(compressionQuality: 0.94)
        case .svg:
            return buildSvgString(matrix: matrix, style: style, size: resolution).data(using: .utf8)
        case .pdf:
            guard let image = renderImage(matrix: matrix, style: style, logoImage: logoImage, resolution: min(resolution, 2048)) else {
                return nil
            }
            let pageRect = CGRect(origin: .zero, size: image.size)
            let pdfRenderer = UIGraphicsPDFRenderer(bounds: pageRect)
            return pdfRenderer.pdfData { ctx in
                ctx.beginPage()
                image.draw(in: pageRect)
            }
        }
    }

    @MainActor
    static func exportTempFileURL(
        format: ExportFormat,
        matrix: QrMatrix,
        style: QrStyle,
        logoImage: UIImage?,
        resolution: Int
    ) -> URL? {
        guard let data = exportData(format: format, matrix: matrix, style: style, logoImage: logoImage, resolution: resolution) else {
            return nil
        }
        let ext = format.rawValue.lowercased()
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("JoQR-\(Int(Date().timeIntervalSince1970)).\(ext)")
        do {
            try data.write(to: url, options: .atomic)
            return url
        } catch {
            return nil
        }
    }

    @MainActor
    static func saveToPhotos(
        matrix: QrMatrix,
        style: QrStyle,
        logoImage: UIImage?,
        resolution: Int
    ) -> Bool {
        guard let img = renderImage(matrix: matrix, style: style, logoImage: logoImage, resolution: resolution) else {
            return false
        }
        UIImageWriteToSavedPhotosAlbum(img, nil, nil, nil)
        return true
    }

    static func buildSvgString(matrix: QrMatrix, style: QrStyle, size: Int) -> String {
        let dim = max(matrix.dimension, 1)
        let qz = max(0, style.quietZone)
        let total = dim + qz * 2
        let bg = style.transparentBackground ? "none" : svgHex(style.backgroundHex)
        let fg = svgHex(style.foregroundHex)
        let eyeOuter = svgHex(style.eyeOuterHex ?? style.foregroundHex)
        let eyeInner = svgHex(style.eyeInnerHex ?? style.eyeOuterHex ?? style.foregroundHex)

        var lines: [String] = []
        lines.append(#"<?xml version="1.0" encoding="UTF-8"?>"#)
        lines.append(#"<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 \#(total) \#(total)" width="\#(size)" height="\#(size)">"#)
        if bg != "none" {
            lines.append(#"  <rect width="\#(total)" height="\#(total)" fill="\#(bg)"/>"#)
        }

        // Data modules
        var paths: [String] = []
        for r in 0..<dim {
            for c in 0..<dim where matrix.isDataModule(c, r) {
                let x = c + qz
                let y = r + qz
                if style.moduleShape == .dots || style.moduleShape == .microDots {
                    let rad = style.moduleShape == .microDots ? 0.30 : 0.44
                    paths.append(String(format: #"<circle cx="%d.5" cy="%d.5" r="%.2f" fill="%@"/>"#, x, y, rad, fg))
                } else if style.moduleShape == .rounded || style.moduleShape == .classy {
                    paths.append(#"<rect x="\#(x)" y="\#(y)" width="1" height="1" rx="0.28" fill="\#(fg)"/>"#)
                } else {
                    paths.append(#"<rect x="\#(x)" y="\#(y)" width="1" height="1" fill="\#(fg)"/>"#)
                }
            }
        }
        lines.append("  " + paths.joined(separator: "\n  "))

        // Finder eyes
        let eyes = [(0, 0), (dim - 7, 0), (0, dim - 7)]
        for (ex, ey) in eyes {
            let x = ex + qz
            let y = ey + qz
            let rx = style.eyeStyle == .square ? 0.0 : (style.eyeStyle == .circle ? 3.0 : 1.6)
            lines.append(String(format: #"  <rect x="%.1f" y="%.1f" width="6" height="6" rx="%.2f" fill="none" stroke="%@" stroke-width="1"/>"#, Double(x) + 0.5, Double(y) + 0.5, rx, eyeOuter))
            lines.append(String(format: #"  <rect x="%d" y="%d" width="3" height="3" rx="%.2f" fill="%@"/>"#, x + 2, y + 2, style.eyeStyle == .square ? 0.0 : 0.9, eyeInner))
        }

        lines.append("</svg>")
        return lines.joined(separator: "\n")
    }

    private static func svgHex(_ argbHex: String) -> String {
        let clean = argbHex.replacingOccurrences(of: "#", with: "")
        if clean.count == 8 { return "#" + String(clean.suffix(6)) }
        if clean.count == 6 { return "#" + clean }
        return "#0F172A"
    }
}
