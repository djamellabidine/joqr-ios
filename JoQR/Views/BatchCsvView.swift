// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI
import UniformTypeIdentifiers

struct BatchCsvSheetView: View {
    @EnvironmentObject private var store: JoQrStore
    @Environment(\.dismiss) private var dismiss

    @State private var csvText = ""
    @State private var showFileImporter = false
    @State private var shareURL: URL? = nil
    @State private var showShareSheet = false

    private var parsed: BatchParseResult {
        BatchCsvParser.parse(csvText)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    SectionCard(
                        title: "Batch CSV Import",
                        description: "Paste rows as name,content (or import a .csv file) to generate styled QR codes using your current design."
                    ) {
                        VStack(spacing: 10) {
                            TextEditor(text: $csvText)
                                .font(.system(.caption, design: .monospaced))
                                .frame(minHeight: 130)
                                .padding(8)
                                .background(RoundedRectangle(cornerRadius: 12).fill(Color(.tertiarySystemGroupedBackground)))
                                .overlay(
                                    Group {
                                        if csvText.isEmpty {
                                            Text("name,content\nWebsite,https://example.com\nMenu,https://menu.example.com")
                                                .font(.system(.caption, design: .monospaced))
                                                .foregroundStyle(.tertiary)
                                                .padding(14)
                                                .allowsHitTesting(false)
                                        }
                                    },
                                    alignment: .topLeading
                                )

                            Button {
                                showFileImporter = true
                            } label: {
                                Label("Import CSV File", systemImage: "doc.badge.plus")
                                    .font(.subheadline.weight(.semibold))
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 11)
                                    .background(RoundedRectangle(cornerRadius: 12).fill(Color(.tertiarySystemGroupedBackground)))
                            }
                            .buttonStyle(.plain)
                        }
                    }

                    if !parsed.entries.isEmpty {
                        SectionCard(
                            title: "Ready: \(parsed.entries.count) QR code\(parsed.entries.count == 1 ? "" : "s")",
                            description: parsed.skippedRows > 0 ? "Skipped \(parsed.skippedRows) empty row(s)." : nil
                        ) {
                            VStack(spacing: 8) {
                                ForEach(parsed.entries.prefix(10)) { entry in
                                    HStack(spacing: 10) {
                                        Image(systemName: "qrcode")
                                            .foregroundStyle(Color.accentColor)
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(entry.name)
                                                .font(.caption.weight(.bold))
                                            Text(entry.payload)
                                                .font(.caption2)
                                                .foregroundStyle(.secondary)
                                                .lineLimit(1)
                                        }
                                        Spacer()
                                    }
                                    .padding(8)
                                    .background(RoundedRectangle(cornerRadius: 10).fill(Color(.tertiarySystemGroupedBackground)))
                                }
                                if parsed.entries.count > 10 {
                                    Text("+ \(parsed.entries.count - 10) more entries")
                                        .font(.caption2)
                                        .foregroundStyle(.secondary)
                                }
                            }
                        }

                        Button {
                            if let url = BatchCsvParser.exportBatchPdfURL(
                                entries: parsed.entries,
                                style: store.style,
                                logoImage: store.activeLogoImage
                            ) {
                                shareURL = url
                                showShareSheet = true
                                HapticsAndSound.shared.successSave(haptics: store.hapticsEnabled, sound: store.soundEnabled)
                            } else {
                                store.showToast("Could not generate batch PDF")
                            }
                        } label: {
                            Label("Export All as Printable PDF", systemImage: "doc.richtext.fill")
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 14)
                                .background(RoundedRectangle(cornerRadius: 16).fill(Color.accentColor))
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(16)
            }
            .background(store.appearance == .amoled ? Color.black : Color(.systemGroupedBackground))
            .navigationTitle("Batch CSV")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Done") { dismiss() }
                }
            }
            .fileImporter(
                isPresented: $showFileImporter,
                allowedContentTypes: [.commaSeparatedText, .plainText],
                allowsMultipleSelection: false
            ) { result in
                if case .success(let urls) = result, let url = urls.first {
                    let accessing = url.startAccessingSecurityScopedResource()
                    defer { if accessing { url.stopAccessingSecurityScopedResource() } }
                    if let content = try? String(contentsOf: url, encoding: .utf8) {
                        csvText = content
                    } else {
                        store.showToast("Could not read CSV file")
                    }
                }
            }
            .sheet(isPresented: $showShareSheet) {
                if let shareURL {
                    ActivityShareSheet(items: [shareURL])
                }
            }
        }
    }
}
