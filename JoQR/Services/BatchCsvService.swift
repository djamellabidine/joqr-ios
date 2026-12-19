// Copyright © 2026 Djamel Labidine. All rights reserved.

import Foundation
import SwiftUI
import UIKit

struct BatchEntry: Identifiable, Equatable {
    let id = UUID()
    let name: String
    let payload: String
}

struct BatchParseResult: Equatable {
    let entries: [BatchEntry]
    let skippedRows: Int
}

/// Exact Swift port of Android's ParseBatchCsvUseCase.
enum BatchCsvParser {
    private static let headerNameAliases: Set<String> = ["name", "title", "label", "id", "filename"]
    private static let headerContentAliases: Set<String> = ["content", "payload", "url", "text", "value", "data"]

    static func parse(_ csvText: String) -> BatchParseResult {
        let rows = parseCsvRows(csvText)
        guard !rows.isEmpty else { return BatchParseResult(entries: [], skippedRows: 0) }

        var startIndex = 0
        if let first = rows.first, first.count >= 2,
           headerNameAliases.contains(first[0].trimmingCharacters(in: .whitespacesAndNewlines).lowercased()),
           headerContentAliases.contains(first[1].trimmingCharacters(in: .whitespacesAndNewlines).lowercased()) {
            startIndex = 1
        }

        var entries: [BatchEntry] = []
        var usedNames = Set<String>()
        var skipped = 0

        for i in startIndex..<rows.count {
            let cols = rows[i]
            if cols.allSatisfy({ $0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }) {
                continue
            }

            let rawName: String
            let rawPayload: String
            if cols.count >= 2 {
                rawName = cols[0].trimmingCharacters(in: .whitespacesAndNewlines)
                rawPayload = cols[1].trimmingCharacters(in: .whitespacesAndNewlines)
            } else {
                rawName = ""
                rawPayload = cols[0].trimmingCharacters(in: .whitespacesAndNewlines)
            }

            if rawPayload.isEmpty {
                skipped += 1
                continue
            }

            let baseName = sanitizeFileName(rawName.isEmpty ? "qr_\(entries.count + 1)" : rawName)
            var uniqueName = baseName
            var suffix = 2
            while !usedNames.insert(uniqueName.lowercased()).inserted {
                uniqueName = "\(baseName)_\(suffix)"
                suffix += 1
            }
            entries.append(BatchEntry(name: uniqueName, payload: rawPayload))
        }

        return BatchParseResult(entries: entries, skippedRows: skipped)
    }

    private static func parseCsvRows(_ text: String) -> [[String]] {
        let normalized = text.hasPrefix("\u{FEFF}") ? String(text.dropFirst()) : text
        var rows: [[String]] = []
        var currentRow: [String] = []
        var currentCell = ""
        var inQuotes = false
        let chars = Array(normalized)
        var i = 0

        while i < chars.count {
            let ch = chars[i]
            if inQuotes {
                if ch == "\"" {
                    if i + 1 < chars.count && chars[i + 1] == "\"" {
                        currentCell.append("\"")
                        i += 1
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentCell.append(ch)
                }
            } else if ch == "\"" {
                inQuotes = true
            } else if ch == "," {
                currentRow.append(currentCell)
                currentCell = ""
            } else if ch == "\r" || ch == "\n" {
                if ch == "\r" && i + 1 < chars.count && chars[i + 1] == "\n" { i += 1 }
                currentRow.append(currentCell)
                currentCell = ""
                rows.append(currentRow)
                currentRow = []
            } else {
                currentCell.append(ch)
            }
            i += 1
        }

        if !currentCell.isEmpty || !currentRow.isEmpty {
            currentRow.append(currentCell)
            rows.append(currentRow)
        }
        return rows
    }

    private static func sanitizeFileName(_ name: String) -> String {
        let allowed = CharacterSet.alphanumerics.union(CharacterSet(charactersIn: "_-"))
        let cleaned = name.unicodeScalars.map { allowed.contains($0) ? Character($0) : "_" }
        let trimmed = String(cleaned).trimmingCharacters(in: CharacterSet(charactersIn: "_"))
        return trimmed.isEmpty ? "qr" : trimmed
    }

    /// Exports all parsed batch entries as a multi-page printable PDF (one labeled QR per page).
    @MainActor
    static func exportBatchPdfURL(entries: [BatchEntry], style: QrStyle, logoImage: UIImage?) -> URL? {
        guard !entries.isEmpty else { return nil }
        let pageRect = CGRect(x: 0, y: 0, width: 612, height: 792)
        let pdfRenderer = UIGraphicsPDFRenderer(bounds: pageRect)

        let data = pdfRenderer.pdfData { ctx in
            for entry in entries {
                ctx.beginPage()
                let matrix = QrMatrixGenerator.generate(payload: entry.payload, errorCorrection: style.effectiveErrorCorrection)
                if let img = QrExporter.renderImage(matrix: matrix, style: style, logoImage: logoImage, resolution: 1024) {
                    let qrSide: CGFloat = 420
                    let qrRect = CGRect(x: (pageRect.width - qrSide) / 2, y: 120, width: qrSide, height: qrSide * (style.frameStyle == .none ? 1.0 : 1.18))
                    img.draw(in: qrRect)
                }
                let titleAttrs: [NSAttributedString.Key: Any] = [
                    .font: UIFont.systemFont(ofSize: 22, weight: .bold),
                    .foregroundColor: UIColor.label
                ]
                let subAttrs: [NSAttributedString.Key: Any] = [
                    .font: UIFont.systemFont(ofSize: 12, weight: .regular),
                    .foregroundColor: UIColor.secondaryLabel
                ]
                let titleRect = CGRect(x: 48, y: 54, width: pageRect.width - 96, height: 34)
                (entry.name as NSString).draw(in: titleRect, withAttributes: titleAttrs)
                let subRect = CGRect(x: 48, y: pageRect.height - 84, width: pageRect.width - 96, height: 40)
                (entry.payload as NSString).draw(in: subRect, withAttributes: subAttrs)
            }
        }

        let url = FileManager.default.temporaryDirectory.appendingPathComponent("JoQR-Batch-\(Int(Date().timeIntervalSince1970)).pdf")
        do {
            try data.write(to: url, options: .atomic)
            return url
        } catch {
            return nil
        }
    }
}
