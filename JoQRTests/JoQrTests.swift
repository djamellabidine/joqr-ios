// Copyright © 2026 Djamel Labidine. All rights reserved.

import XCTest
@testable import JoQR

final class JoQRTests: XCTestCase {
    func testPayloadFormattingAllTypes() {
        let fields = QrContentFields()
        XCTAssertEqual(fields.payload(for: .url), "https://joqr.app")
        XCTAssertTrue(fields.payload(for: .wifi).hasPrefix("WIFI:T:"))
        XCTAssertTrue(fields.payload(for: .vcard).contains("BEGIN:VCARD"))
        XCTAssertTrue(fields.payload(for: .email).hasPrefix("mailto:"))
        XCTAssertTrue(fields.payload(for: .phone).hasPrefix("tel:"))
        XCTAssertTrue(fields.payload(for: .sms).hasPrefix("smsto:"))
        XCTAssertTrue(fields.payload(for: .geo).hasPrefix("geo:"))
        XCTAssertTrue(fields.payload(for: .event).contains("BEGIN:VEVENT"))
        XCTAssertFalse(fields.payload(for: .text).isEmpty)
    }

    func testMatrixGenerationAndFinderZones() {
        let matrix = QrMatrixGenerator.generate(payload: "https://joqr.app", errorCorrection: .h)
        XCTAssertGreaterThanOrEqual(matrix.dimension, 21)
        XCTAssertTrue(matrix.isFinderZone(0, 0))
        XCTAssertTrue(matrix.isFinderZone(matrix.dimension - 1, 0))
        XCTAssertTrue(matrix.isFinderZone(0, matrix.dimension - 1))
    }

    func testSvgExportContainsSvgHeaderAndElements() {
        let matrix = QrMatrixGenerator.generate(payload: "https://joqr.app", errorCorrection: .m)
        let style = QrStyle()
        let svg = QrExporter.buildSvgString(matrix: matrix, style: style, size: 1024)
        XCTAssertTrue(svg.contains("<svg"))
        XCTAssertTrue(svg.contains("</svg>"))
        XCTAssertTrue(svg.contains("width=\"1024\""))
    }

    func testAutoErrorCorrectionBoostWithLogo() {
        var style = QrStyle()
        style.errorCorrection = .l
        style.logoEnabled = true
        style.autoRaiseErrorCorrection = true
        XCTAssertEqual(style.effectiveErrorCorrection, .h)
    }

    func testTemplateCatalogHasPresets() {
        XCTAssertGreaterThanOrEqual(TemplateCatalog.all.count, 1)
        let first = TemplateCatalog.all[0]
        let patched = first.style.applied(to: QrStyle())
        XCTAssertFalse(patched.frameText.isEmpty)
    }
}
