// Copyright © 2026 Djamel Labidine. All rights reserved.

import Foundation
import SwiftUI
import UIKit

@MainActor
final class JoQrStore: ObservableObject {
    @Published var selectedTab: Int = 0 // 0 Create, 1 Library, 2 Scan, 3 Settings
    @Published var createStep: Int = 0  // 0 Type, 1 Content, 2 Design
    @Published var studioTab: Int = 0   // 0 Shape, 1 Color, 2 Logo, 3 Frame, 4 Export

    @Published var contentType: QrContentType = .url
    @Published var fields: QrContentFields = QrContentFields()
    @Published var style: QrStyle = QrStyle()
    @Published var editingId: UUID? = nil
    @Published var editingName: String = ""

    @Published var externalLogoImage: UIImage? = nil
    @Published var savedDesigns: [SavedDesign] = []
    @Published var scanHistory: [ScanRecord] = []

    @Published var appearance: AppAppearance = .system {
        didSet { saveSettings() }
    }
    @Published var language: AppLanguage = .en {
        didSet { saveSettings() }
    }
    @Published var defaultExportSize: Int = 1024 {
        didSet { saveSettings() }
    }
    @Published var defaultErrorCorrection: ErrorCorrectionLevel = .m {
        didSet {
            style.errorCorrection = defaultErrorCorrection
            saveSettings()
        }
    }
    @Published var hapticsEnabled: Bool = true {
        didSet { saveSettings() }
    }
    @Published var soundEnabled: Bool = true {
        didSet { saveSettings() }
    }
    @Published var templates: [QrTemplate] = []

    @Published var toastMessage: String? = nil

    private let designsKey = "joqr_ios_designs_v1"
    private let scansKey = "joqr_ios_scans_v1"
    private let settingsKey = "joqr_ios_settings_v1"

    private struct StoredSettings: Codable {
        var appearance: AppAppearance
        var language: AppLanguage
        var defaultExportSize: Int
        var defaultErrorCorrection: ErrorCorrectionLevel
        var hapticsEnabled: Bool?
        var soundEnabled: Bool?
    }

    init() {
        loadTemplates()
        loadAll()
    }

    func applyTemplate(_ template: QrTemplate) {
        HapticsAndSound.shared.tap(enabled: hapticsEnabled)
        style = template.apply(to: style)
        createStep = 2
        selectedTab = 0
        showToast("Applied \(template.name)")
    }

    private func loadTemplates() {
        if let url = Bundle.main.url(forResource: "Templates", withExtension: "json"),
           let data = try? Data(contentsOf: url),
           let decoded = try? JSONDecoder().decode([QrTemplate].self, from: data),
           !decoded.isEmpty {
            templates = decoded
            return
        }
        templates = []
    }

    var copy: LocalizedCopy {
        LocalizedCopy.forLanguage(language)
    }

    var currentPayload: String {
        fields.payload(for: contentType)
    }

    var currentMatrix: QrMatrix {
        QrMatrixGenerator.generate(payload: currentPayload, errorCorrection: style.effectiveErrorCorrection)
    }

    var activeLogoImage: UIImage? {
        guard style.logoEnabled else { return nil }
        if let externalLogoImage { return externalLogoImage }
        if let fileName = style.logoFileName, let loaded = loadLogoImage(named: fileName) {
            return loaded
        }
        return nil
    }

    func showToast(_ text: String) {
        toastMessage = text
        Task { @MainActor in
            try? await Task.sleep(nanoseconds: 2_000_000_000)
            if self.toastMessage == text {
                self.toastMessage = nil
            }
        }
    }

    // MARK: - External Logo Persistence

    private var logosDirectory: URL {
        let docs = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        let dir = docs.appendingPathComponent("Logos", isDirectory: true)
        if !FileManager.default.fileExists(atPath: dir.path) {
            try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        }
        return dir
    }

    func setExternalLogo(from data: Data) {
        guard let image = UIImage(data: data) else {
            showToast("Could not read image")
            return
        }
        let normalized = normalizeImage(image, maxSide: 512)
        let fileName = "logo_\(UUID().uuidString).png"
        let url = logosDirectory.appendingPathComponent(fileName)
        if let pngData = normalized.pngData() {
            try? pngData.write(to: url, options: .atomic)
        }
        externalLogoImage = normalized
        style.logoFileName = fileName
        style.logoPresetId = nil
        style.logoEnabled = true
        showToast("Logo applied")
    }

    func clearExternalLogo() {
        externalLogoImage = nil
        style.logoFileName = nil
        if style.logoPresetId == nil {
            style.logoPresetId = "link"
        }
    }

    func loadLogoImage(named fileName: String) -> UIImage? {
        let url = logosDirectory.appendingPathComponent(fileName)
        guard let data = try? Data(contentsOf: url) else { return nil }
        return UIImage(data: data)
    }

    private func normalizeImage(_ image: UIImage, maxSide: CGFloat) -> UIImage {
        let size = image.size
        guard size.width > 0, size.height > 0 else { return image }
        let ratio = min(1, maxSide / max(size.width, size.height))
        let target = CGSize(width: (size.width * ratio).rounded(), height: (size.height * ratio).rounded())
        let renderer = UIGraphicsImageRenderer(size: target)
        return renderer.image { _ in
            image.draw(in: CGRect(origin: .zero, size: target))
        }
    }

    // MARK: - Library CRUD

    func saveCurrentDesign(name: String) {
        let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        let finalName = cleanName.isEmpty ? "\(contentType.label) QR" : cleanName
        if let id = editingId, let idx = savedDesigns.firstIndex(where: { $0.id == id }) {
            savedDesigns[idx].name = finalName
            savedDesigns[idx].contentType = contentType
            savedDesigns[idx].fields = fields
            savedDesigns[idx].style = style
        } else {
            let item = SavedDesign(name: finalName, contentType: contentType, fields: fields, style: style)
            savedDesigns.insert(item, at: 0)
            editingId = item.id
            editingName = finalName
        }
        saveDesigns()
        HapticsAndSound.shared.successSave(haptics: hapticsEnabled, sound: soundEnabled)
        showToast("Saved to library")
    }

    func loadDesignForEditing(_ design: SavedDesign) {
        editingId = design.id
        editingName = design.name
        contentType = design.contentType
        fields = design.fields
        style = design.style
        if let fileName = design.style.logoFileName {
            externalLogoImage = loadLogoImage(named: fileName)
        } else {
            externalLogoImage = nil
        }
        createStep = 2
        selectedTab = 0
    }

    func toggleFavorite(_ id: UUID) {
        guard let idx = savedDesigns.firstIndex(where: { $0.id == id }) else { return }
        savedDesigns[idx].isFavorite.toggle()
        saveDesigns()
    }

    func duplicateDesign(_ design: SavedDesign) {
        let copy = SavedDesign(
            name: "\(design.name) Copy",
            contentType: design.contentType,
            fields: design.fields,
            style: design.style,
            isFavorite: false
        )
        savedDesigns.insert(copy, at: 0)
        saveDesigns()
        showToast("Duplicated")
    }

    func deleteDesign(_ id: UUID) {
        savedDesigns.removeAll { $0.id == id }
        saveDesigns()
    }

    func clearLibrary() {
        savedDesigns.removeAll()
        saveDesigns()
    }

    // MARK: - Scan History CRUD

    func addScan(value: String, format: String = "QR_CODE") {
        let trimmed = value.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        if scanHistory.first?.value == trimmed { return }
        scanHistory.insert(ScanRecord(value: trimmed, format: format), at: 0)
        if scanHistory.count > 100 {
            scanHistory = Array(scanHistory.prefix(100))
        }
        saveScans()
        HapticsAndSound.shared.successScan(haptics: hapticsEnabled, sound: soundEnabled)
        showToast("Scanned QR code")
    }

    func deleteScan(_ id: UUID) {
        scanHistory.removeAll { $0.id == id }
        saveScans()
    }

    func clearScanHistory() {
        scanHistory.removeAll()
        saveScans()
    }

    func createQrFromScan(_ value: String) {
        editingId = nil
        editingName = ""
        if value.lowercased().hasPrefix("http://") || value.lowercased().hasPrefix("https://") {
            contentType = .url
            fields.url = value
        } else {
            contentType = .text
            fields.text = value
        }
        createStep = 2
        selectedTab = 0
    }

    // MARK: - Storage

    private func loadAll() {
        if let data = UserDefaults.standard.data(forKey: settingsKey),
           let s = try? JSONDecoder().decode(StoredSettings.self, from: data) {
            appearance = s.appearance
            language = s.language
            defaultExportSize = s.defaultExportSize
            defaultErrorCorrection = s.defaultErrorCorrection
            hapticsEnabled = s.hapticsEnabled ?? true
            soundEnabled = s.soundEnabled ?? true
            style.errorCorrection = s.defaultErrorCorrection
        }
        if let data = UserDefaults.standard.data(forKey: designsKey),
           let items = try? JSONDecoder().decode([SavedDesign].self, from: data) {
            savedDesigns = items
        } else {
            savedDesigns = [
                SavedDesign(name: "JoQR Website", contentType: .url, fields: QrContentFields(), style: QrStyle(), isFavorite: true),
                SavedDesign(name: "Studio Wi-Fi", contentType: .wifi, fields: QrContentFields(), style: QrStyle())
            ]
        }
        if let data = UserDefaults.standard.data(forKey: scansKey),
           let items = try? JSONDecoder().decode([ScanRecord].self, from: data) {
            scanHistory = items
        }
    }

    private func saveSettings() {
        let s = StoredSettings(
            appearance: appearance,
            language: language,
            defaultExportSize: defaultExportSize,
            defaultErrorCorrection: defaultErrorCorrection,
            hapticsEnabled: hapticsEnabled,
            soundEnabled: soundEnabled
        )
        if let data = try? JSONEncoder().encode(s) {
            UserDefaults.standard.set(data, forKey: settingsKey)
        }
    }

    private func saveDesigns() {
        if let data = try? JSONEncoder().encode(savedDesigns) {
            UserDefaults.standard.set(data, forKey: designsKey)
        }
    }

    private func saveScans() {
        if let data = try? JSONEncoder().encode(scanHistory) {
            UserDefaults.standard.set(data, forKey: scansKey)
        }
    }
}
