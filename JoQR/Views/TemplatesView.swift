// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

struct TemplatesView: View {
    var body: some View {
        TemplatesSheetView(showCloseButton: false)
    }
}

struct TemplatesSheetView: View {
    var showCloseButton: Bool = true
    @EnvironmentObject private var store: JoQrStore
    @Environment(\.dismiss) private var dismiss
    @State private var selectedCategory = "All"

    private var templates: [QrTemplate] {
        if selectedCategory == "All" { return TemplateCatalog.all }
        return TemplateCatalog.all.filter { $0.category == selectedCategory }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 12) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(TemplateCatalog.categories, id: \.self) { category in
                            let active = selectedCategory == category
                            Button {
                                HapticsAndSound.shared.tap(enabled: store.hapticsEnabled)
                                selectedCategory = category
                            } label: {
                                Text(category)
                                    .font(.caption.weight(.semibold))
                                    .padding(.horizontal, 14)
                                    .padding(.vertical, 8)
                                    .foregroundStyle(active ? .white : .primary)
                                    .background(
                                        Capsule()
                                            .fill(active ? Color.accentColor : Color(.secondarySystemGroupedBackground))
                                    )
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 16)
                }

                ScrollView {
                    let columns = [GridItem(.adaptive(minimum: 156, maximum: 220), spacing: 14)]
                    LazyVGrid(columns: columns, spacing: 14) {
                        ForEach(templates) { template in
                            let previewStyle = template.style.applied(to: QrStyle())
                            let matrix = QrMatrixGenerator.generate(
                                payload: store.currentPayload,
                                errorCorrection: previewStyle.effectiveErrorCorrection
                            )
                            Button {
                                store.style = template.style.applied(to: store.style)
                                HapticsAndSound.shared.tap(enabled: store.hapticsEnabled)
                                store.showToast("Applied \(template.name)")
                                if showCloseButton {
                                    dismiss()
                                } else {
                                    store.createStep = 2
                                    store.selectedTab = 0
                                }
                            } label: {
                                VStack(alignment: .leading, spacing: 8) {
                                    QrCanvasView(
                                        matrix: matrix,
                                        style: previewStyle,
                                        showFrame: true
                                    )
                                    .frame(height: 142)
                                    .padding(8)
                                    .frame(maxWidth: .infinity)
                                    .background(
                                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                                            .fill(Color(.tertiarySystemGroupedBackground))
                                    )

                                    Text(template.name)
                                        .font(.subheadline.weight(.bold))
                                        .foregroundStyle(.primary)
                                        .lineLimit(1)

                                    Text(template.description)
                                        .font(.caption2)
                                        .foregroundStyle(.secondary)
                                        .lineLimit(2)
                                        .multilineTextAlignment(.leading)
                                }
                                .padding(12)
                                .background(
                                    RoundedRectangle(cornerRadius: 20, style: .continuous)
                                        .fill(Color(.secondarySystemGroupedBackground))
                                )
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 24)
                }
            }
            .padding(.top, 8)
            .background(store.appearance == .amoled ? Color.black : Color(.systemGroupedBackground))
            .navigationTitle("Style Templates")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                if showCloseButton {
                    ToolbarItem(placement: .topBarTrailing) {
                        Button("Close") { dismiss() }
                    }
                }
            }
        }
    }
}
