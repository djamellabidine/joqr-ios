// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

struct LibraryView: View {
    @EnvironmentObject private var store: JoQrStore
    @State private var searchText = ""
    @State private var favoritesOnly = false
    @State private var confirmClear = false
    @State private var shareURL: URL? = nil
    @State private var showShareSheet = false

    private var filteredDesigns: [SavedDesign] {
        store.savedDesigns.filter { item in
            let matchesFav = !favoritesOnly || item.isFavorite
            let q = searchText.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
            let matchesQuery = q.isEmpty
                || item.name.lowercased().contains(q)
                || item.payload.lowercased().contains(q)
                || item.contentType.label.lowercased().contains(q)
            return matchesFav && matchesQuery
        }
    }

    var body: some View {
        NavigationStack {
            Group {
                if filteredDesigns.isEmpty {
                    emptyState
                } else {
                    ScrollView {
                        let columns = [GridItem(.adaptive(minimum: 156, maximum: 220), spacing: 14)]
                        LazyVGrid(columns: columns, spacing: 14) {
                            ForEach(filteredDesigns) { design in
                                designCard(design)
                            }
                        }
                        .padding(16)
                    }
                }
            }
            .background(store.appearance == .amoled ? Color.black : Color(.systemGroupedBackground))
            .navigationTitle(store.copy.library)
            .searchable(text: $searchText, prompt: "Search saved QR codes")
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button {
                        favoritesOnly.toggle()
                    } label: {
                        Image(systemName: favoritesOnly ? "heart.fill" : "heart")
                            .foregroundStyle(favoritesOnly ? .red : .primary)
                    }
                    .accessibilityLabel("Filter favorites")
                }
                ToolbarItem(placement: .topBarTrailing) {
                    if !store.savedDesigns.isEmpty {
                        Button(role: .destructive) {
                            confirmClear = true
                        } label: {
                            Image(systemName: "trash")
                        }
                        .accessibilityLabel(store.copy.clearAll)
                    }
                }
            }
            .confirmationDialog(
                "Remove all saved QR codes?",
                isPresented: $confirmClear,
                titleVisibility: .visible
            ) {
                Button(store.copy.clearAll, role: .destructive) {
                    store.clearLibrary()
                }
                Button("Cancel", role: .cancel) {}
            }
            .sheet(isPresented: $showShareSheet) {
                if let shareURL {
                    ActivityShareSheet(items: [shareURL])
                }
            }
        }
    }

    private func designCard(_ design: SavedDesign) -> some View {
        let matrix = QrMatrixGenerator.generate(payload: design.payload, errorCorrection: design.style.effectiveErrorCorrection)
        let logo = design.style.logoFileName.flatMap { store.loadLogoImage(named: $0) }
        return VStack(alignment: .leading, spacing: 10) {
            Button {
                store.loadDesignForEditing(design)
            } label: {
                QrCanvasView(matrix: matrix, style: design.style, logoImage: logo, showFrame: false)
                    .frame(height: 132)
                    .padding(10)
                    .frame(maxWidth: .infinity)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(Color(.tertiarySystemGroupedBackground))
                    )
            }
            .buttonStyle(.plain)

            VStack(alignment: .leading, spacing: 3) {
                HStack {
                    Text(design.name)
                        .font(.subheadline.weight(.semibold))
                        .lineLimit(1)
                    Spacer()
                    Button {
                        store.toggleFavorite(design.id)
                    } label: {
                        Image(systemName: design.isFavorite ? "heart.fill" : "heart")
                            .font(.caption)
                            .foregroundStyle(design.isFavorite ? .red : .secondary)
                    }
                    .buttonStyle(.plain)
                }
                Text(design.contentType.label)
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }

            HStack(spacing: 6) {
                Button {
                    store.loadDesignForEditing(design)
                } label: {
                    Text("Edit")
                        .font(.caption2.weight(.semibold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 6)
                        .background(RoundedRectangle(cornerRadius: 8).fill(Color.accentColor.opacity(0.14)))
                }
                .buttonStyle(.plain)

                Button {
                    let matrix = QrMatrixGenerator.generate(payload: design.payload, errorCorrection: design.style.effectiveErrorCorrection)
                    let logo = design.style.logoFileName.flatMap { store.loadLogoImage(named: $0) }
                    if let url = QrExporter.exportTempFileURL(format: .png, matrix: matrix, style: design.style, logoImage: logo, resolution: store.defaultExportSize) {
                        shareURL = url
                        showShareSheet = true
                    }
                } label: {
                    Image(systemName: "square.and.arrow.up")
                        .font(.caption2)
                        .padding(6)
                        .background(RoundedRectangle(cornerRadius: 8).fill(Color(.tertiarySystemGroupedBackground)))
                }
                .buttonStyle(.plain)

                Button {
                    store.duplicateDesign(design)
                } label: {
                    Image(systemName: "plus.square.on.square")
                        .font(.caption2)
                        .padding(6)
                        .background(RoundedRectangle(cornerRadius: 8).fill(Color(.tertiarySystemGroupedBackground)))
                }
                .buttonStyle(.plain)

                Button(role: .destructive) {
                    store.deleteDesign(design.id)
                } label: {
                    Image(systemName: "trash")
                        .font(.caption2)
                        .foregroundStyle(.red)
                        .padding(6)
                        .background(RoundedRectangle(cornerRadius: 8).fill(Color.red.opacity(0.10)))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(12)
        .background(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .fill(Color(.secondarySystemGroupedBackground))
        )
    }

    private var emptyState: some View {
        VStack(spacing: 12) {
            Image(systemName: "square.stack.3d.up.slash")
                .font(.system(size: 40))
                .foregroundStyle(.secondary)
            Text(favoritesOnly ? "No favorites yet" : "Your library is empty")
                .font(.headline)
            Text("Save a design in the Create studio to find it here anytime.")
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 36)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}
