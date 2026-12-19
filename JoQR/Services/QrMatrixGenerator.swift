// Copyright © 2026 Djamel Labidine. All rights reserved.

import CoreImage
import Foundation

struct QrMatrix: Equatable {
    let dimension: Int
    let modules: [Bool] // row-major, true = dark

    func isDark(_ col: Int, _ row: Int) -> Bool {
        guard col >= 0, col < dimension, row >= 0, row < dimension else { return false }
        return modules[row * dimension + col]
    }

    func isFinderZone(_ col: Int, _ row: Int) -> Bool {
        func inside(_ c: Int, _ r: Int, left: Int, top: Int) -> Bool {
            c >= left - 1 && c <= left + 7 && r >= top - 1 && r <= top + 7
        }
        return inside(col, row, left: 0, top: 0)
            || inside(col, row, left: dimension - 7, top: 0)
            || inside(col, row, left: 0, top: dimension - 7)
    }

    func isDataModule(_ col: Int, _ row: Int) -> Bool {
        isDark(col, row) && !isFinderZone(col, row)
    }
}

enum QrMatrixGenerator {
    private static let context = CIContext(options: [.useSoftwareRenderer: false])

    static func generate(payload: String, errorCorrection: ErrorCorrectionLevel) -> QrMatrix {
        let text = payload.isEmpty ? "https://joqr.app" : payload
        guard let data = text.data(using: .utf8),
              let filter = CIFilter(name: "CIQRCodeGenerator") else {
            return fallbackMatrix()
        }
        filter.setValue(data, forKey: "inputMessage")
        filter.setValue(errorCorrection.rawValue, forKey: "inputCorrectionLevel")

        guard let outputImage = filter.outputImage,
              let cgImage = context.createCGImage(outputImage, from: outputImage.extent) else {
            return fallbackMatrix()
        }

        let width = cgImage.width
        let height = cgImage.height
        guard width > 0, height > 0 else { return fallbackMatrix() }

        let bytesPerPixel = 4
        let bytesPerRow = bytesPerPixel * width
        var raw = [UInt8](repeating: 255, count: height * bytesPerRow)
        let colorSpace = CGColorSpaceCreateDeviceRGB()
        guard let bitmapCtx = CGContext(
            data: &raw,
            width: width,
            height: height,
            bitsPerComponent: 8,
            bytesPerRow: bytesPerRow,
            space: colorSpace,
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        ) else {
            return fallbackMatrix()
        }
        bitmapCtx.draw(cgImage, in: CGRect(x: 0, y: 0, width: width, height: height))

        // CoreImage adds a 1-module quiet zone on each side; trim it so our renderer controls quiet zone precisely.
        let trim = (width >= 23 && isWhiteBorder(raw, width: width, height: height, bytesPerRow: bytesPerRow)) ? 1 : 0
        let dim = width - trim * 2
        guard dim > 0 else { return fallbackMatrix() }

        var modules = [Bool](repeating: false, count: dim * dim)
        for r in 0..<dim {
            for c in 0..<dim {
                let offset = (r + trim) * bytesPerRow + (c + trim) * bytesPerPixel
                let luminance = Int(raw[offset]) + Int(raw[offset + 1]) + Int(raw[offset + 2])
                modules[r * dim + c] = luminance < 384
            }
        }
        return QrMatrix(dimension: dim, modules: modules)
    }

    private static func isWhiteBorder(_ raw: [UInt8], width: Int, height: Int, bytesPerRow: Int) -> Bool {
        for c in 0..<width {
            let top = c * 4
            let bot = (height - 1) * bytesPerRow + c * 4
            if raw[top] < 200 || raw[bot] < 200 { return false }
        }
        for r in 0..<height {
            let left = r * bytesPerRow
            let right = r * bytesPerRow + (width - 1) * 4
            if raw[left] < 200 || raw[right] < 200 { return false }
        }
        return true
    }

    private static func fallbackMatrix() -> QrMatrix {
        let dim = 21
        return QrMatrix(dimension: dim, modules: [Bool](repeating: false, count: dim * dim))
    }
}
