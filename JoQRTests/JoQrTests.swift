// Copyright © 2026 Djamel Labidine. All rights reserved.

import XCTest
@testable import JoQR

final class JoQRTests: XCTestCase {
    func testPayloadFormattingAllTypes() {
        var fields = QrContentFields()
        fields.url = "https://joqr.app"
        fields.text = "Hello from JoQR!"
        fields.wifiSsid = "StudioWiFi"
        fields.wifiPassword = "secret"
        fields.vcardName = "Djamel Labidine"
        fields.emailTo = "contact@joqr.app"
        fields.phone = "+1234567890"
        fields.smsNumber = "+1234567890"
        fields.geoLat = "36.7538"
        fields.geoLon = "3.0588"
        fields.eventTitle = "Launch Event"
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

    func testEmptyContentIsInvalidByDefault() {
        let fields = QrContentFields()
        for type in QrContentType.allCases {
            XCTAssertFalse(fields.isValid(for: type))
        }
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

    func testBatchCsvParserHandlesHeadersQuotesAndDuplicates() {
        let csv = """
        name,content
        Site,"https://joqr.app"
        Site,https://example.com
        EmptyRow,
        OnlyPayload
        """
        let result = BatchCsvParser.parse(csv)
        XCTAssertEqual(result.entries.count, 3)
        XCTAssertEqual(result.skippedRows, 1)
        XCTAssertEqual(result.entries[0].name, "Site")
        XCTAssertEqual(result.entries[1].name, "Site_2")
        XCTAssertEqual(result.entries[2].payload, "OnlyPayload")
    }

    func testExtendedAndroidParityContentFields() {
        var fields = QrContentFields()
        fields.wifiSsid = "Office"
        fields.wifiPassword = "pass"
        fields.wifiHidden = true
        XCTAssertTrue(fields.payload(for: .wifi).contains("H:true;"))

        fields.vcardName = "Djamel"
        fields.vcardOrg = "JoQR"
        fields.vcardWebsite = "https://joqr.app"
        let vcard = fields.payload(for: .vcard)
        XCTAssertTrue(vcard.contains("ORG:JoQR"))
        XCTAssertTrue(vcard.contains("URL:https://joqr.app"))

        fields.geoLat = "36.7538"
        fields.geoLon = "3.0588"
        fields.geoLabel = "Algiers"
        XCTAssertTrue(fields.payload(for: .geo).contains("Algiers"))

        fields.eventTitle = "Launch"
        fields.eventLocation = "HQ"
        fields.eventDescription = "Demo"
        let ev = fields.payload(for: .event)
        XCTAssertTrue(ev.contains("LOCATION:HQ"))
        XCTAssertTrue(ev.contains("DESCRIPTION:Demo"))
    }
}
