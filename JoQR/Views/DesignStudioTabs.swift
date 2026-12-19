// Copyright © 2026 Djamel Labidine. All rights reserved.

import PhotosUI
import SwiftUI
import UIKit

// MARK: - Shape Tab

struct ShapeTabView: View {
    @EnvironmentObject private var store: JoQrStore

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            SectionCard(title: store.copy.moduleTitle, description: store.copy.moduleDesc) {
                let columns = [GridItem(.adaptive(minimum: 98, maximum: 150), spacing: 10)]
                LazyVGrid(columns: columns, spacing: 10) {
                    ForEach(ModuleShape.allCases) { shape in
                        let selected = store.style.moduleShape == shape
                        Button {
                            store.style.moduleShape = shape
                        } label: {
                            VStack(spacing: 6) {
                                ModuleShapeIcon(shape: shape, color: selected ? .accentColor : .primary)
                                Text(shape.label)
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(.primary)
                                Text(shape.description)
                                    .font(.system(size: 10))
                                    .foregroundStyle(.secondary)
                                    .lineLimit(1)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .padding(.horizontal, 6)
                            .background(RoundedRectangle(cornerRadius: 14).fill(Color(.tertiarySystemGroupedBackground)))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(selected ? Color.accentColor : .clear, lineWidth: 2))
                        }
                        .buttonStyle(.plain)
                    }
                }
            }

            SectionCard(title: store.copy.eyeTitle, description: store.copy.eyeDesc) {
                let columns = [GridItem(.adaptive(minimum: 98, maximum: 150), spacing: 10)]
                LazyVGrid(columns: columns, spacing: 10) {
                    ForEach(EyeStyle.allCases) { eye in
                        let selected = store.style.eyeStyle == eye
                        Button {
                            store.style.eyeStyle = eye
                        } label: {
                            VStack(spacing: 6) {
                                EyeStyleIcon(style: eye, color: selected ? .accentColor : .primary)
                                Text(eye.label)
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(.primary)
                                Text(eye.description)
                                    .font(.system(size: 10))
                                    .foregroundStyle(.secondary)
                                    .lineLimit(1)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .padding(.horizontal, 6)
                            .background(RoundedRectangle(cornerRadius: 14).fill(Color(.tertiarySystemGroupedBackground)))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(selected ? Color.accentColor : .clear, lineWidth: 2))
                        }
                        .buttonStyle(.plain)
                    }
                }
            }

            SectionCard(title: "Quiet zone & error correction", description: "Higher error correction keeps your QR readable even with a center logo.") {
                VStack(spacing: 12) {
                    HStack {
                        Text("QR code size")
                            .font(.subheadline)
                        Spacer()
                        Text("\(Int((store.style.qrPreviewScale * 100).rounded()))%")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(.secondary)
                    }
                    Slider(value: $store.style.qrPreviewScale, in: 0.50...1.0, step: 0.02)

                    HStack {
                        Text("Margin (quiet zone)")
                            .font(.subheadline)
                        Spacer()
                        Text("\(store.style.quietZone) modules")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(.secondary)
                    }
                    Slider(
                        value: Binding(
                            get: { Double(store.style.quietZone) },
                            set: { store.style.quietZone = Int($0.rounded()) }
                        ),
                        in: 1...8,
                        step: 1
                    )

                    Picker("Error correction", selection: $store.style.errorCorrection) {
                        ForEach(ErrorCorrectionLevel.allCases) { level in
                            Text("\(level.label) (\(level.recovery))").tag(level)
                        }
                    }
                    .pickerStyle(.segmented)

                    Toggle("Elevated card preview", isOn: $store.style.elevatedCardPreview)
                        .font(.subheadline)
                }
            }
        }
    }
}

// MARK: - Color Tab

struct ColorTabView: View {
    @EnvironmentObject private var store: JoQrStore

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            SectionCard(title: "Curated palettes") {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 10) {
                        ForEach(DuotonePalette.all) { palette in
                            Button {
                                store.style.gradientType = .none
                                store.style.foregroundHex = palette.fg
                                store.style.backgroundHex = palette.bg
                                store.style.eyeOuterHex = palette.eye
                                store.style.eyeInnerHex = palette.eye
                                store.style.transparentBackground = false
                            } label: {
                                VStack(spacing: 6) {
                                    HStack(spacing: 0) {
                                        Color(argbHex: palette.fg)
                                        Color(argbHex: palette.eye)
                                        Color(argbHex: palette.bg)
                                    }
                                    .frame(width: 66, height: 28)
                                    .clipShape(RoundedRectangle(cornerRadius: 8))
                                    .overlay(RoundedRectangle(cornerRadius: 8).stroke(.black.opacity(0.08), lineWidth: 1))
                                    Text(palette.name)
                                        .font(.caption2.weight(.semibold))
                                        .foregroundStyle(.primary)
                                }
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }

            SectionCard(title: store.copy.gradTitle, description: store.copy.gradDesc) {
                VStack(spacing: 12) {
                    let columns = [GridItem(.adaptive(minimum: 74, maximum: 110), spacing: 8)]
                    LazyVGrid(columns: columns, spacing: 8) {
                        ForEach(GradientType.allCases) { g in
                            let selected = store.style.gradientType == g
                            Button {
                                store.style.gradientType = g
                            } label: {
                                VStack(spacing: 6) {
                                    GradientTypeIcon(
                                        type: g,
                                        start: Color(argbHex: store.style.gradientStartHex),
                                        end: Color(argbHex: store.style.gradientEndHex)
                                    )
                                    Text(g.label)
                                        .font(.caption2.weight(.semibold))
                                        .foregroundStyle(.primary)
                                }
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 10)
                                .background(RoundedRectangle(cornerRadius: 12).fill(Color(.tertiarySystemGroupedBackground)))
                                .overlay(RoundedRectangle(cornerRadius: 12).stroke(selected ? Color.accentColor : .clear, lineWidth: 2))
                            }
                            .buttonStyle(.plain)
                        }
                    }

                    if store.style.gradientType == .none {
                        colorRow("Module color", hex: $store.style.foregroundHex)
                    } else {
                        colorRow("Start color", hex: $store.style.gradientStartHex)
                        Toggle("3-stop middle color", isOn: Binding(
                            get: { store.style.gradientMidHex != nil },
                            set: { store.style.gradientMidHex = $0 ? "#FF0891B2" : nil }
                        ))
                        .font(.subheadline)
                        if store.style.gradientMidHex != nil {
                            colorRow("Middle color", hex: Binding(
                                get: { store.style.gradientMidHex ?? "#FF0891B2" },
                                set: { store.style.gradientMidHex = $0 }
                            ))
                        }
                        colorRow("End color", hex: $store.style.gradientEndHex)
                        if store.style.gradientType == .linear || store.style.gradientType == .sweep {
                            VStack(alignment: .leading, spacing: 4) {
                                HStack {
                                    Text("Gradient angle").font(.subheadline)
                                    Spacer()
                                    Text("\(Int(store.style.gradientAngle))°")
                                        .font(.caption.weight(.semibold))
                                        .foregroundStyle(.secondary)
                                }
                                Slider(value: $store.style.gradientAngle, in: 0...360, step: 5)
                            }
                        }
                    }
                }
            }

            SectionCard(title: "Background & eye colors") {
                VStack(spacing: 12) {
                    colorRow("Background", hex: $store.style.backgroundHex)
                    Toggle("Transparent background", isOn: $store.style.transparentBackground)
                    Divider()
                    colorRow("Outer eye color", hex: Binding(
                        get: { store.style.eyeOuterHex ?? store.style.foregroundHex },
                        set: { store.style.eyeOuterHex = $0 }
                    ))
                    colorRow("Inner eye color", hex: Binding(
                        get: { store.style.eyeInnerHex ?? store.style.eyeOuterHex ?? store.style.foregroundHex },
                        set: { store.style.eyeInnerHex = $0 }
                    ))
                    Button("Reset eye colors to match modules") {
                        store.style.eyeOuterHex = nil
                        store.style.eyeInnerHex = nil
                    }
                    .font(.caption.weight(.semibold))
                }
            }
        }
    }

    private func colorRow(_ title: String, hex: Binding<String>) -> some View {
        ColorPicker(
            title,
            selection: Binding(
                get: { Color(argbHex: hex.wrappedValue) },
                set: { hex.wrappedValue = $0.toArgbHex() }
            ),
            supportsOpacity: false
        )
        .font(.subheadline)
    }
}

// MARK: - Logo Tab (Native PhotosPicker)

struct LogoTabView: View {
    @EnvironmentObject private var store: JoQrStore
    @State private var pickerItem: PhotosPickerItem? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            SectionCard(title: "Center logo") {
                VStack(alignment: .leading, spacing: 12) {
                    Toggle("Enable center logo", isOn: $store.style.logoEnabled)
                    Toggle("Auto-boost error correction to H", isOn: $store.style.autoRaiseErrorCorrection)
                }
            }

            SectionCard(title: store.copy.externalLogo, description: "Pick any PNG, JPG, HEIC, or WebP image from your Photos library.") {
                VStack(spacing: 12) {
                    HStack(spacing: 10) {
                        PhotosPicker(selection: $pickerItem, matching: .images, photoLibrary: .shared()) {
                            HStack(spacing: 8) {
                                Image(systemName: "photo.on.rectangle.angled")
                                Text(store.copy.choosePhoto)
                            }
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(.white)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(RoundedRectangle(cornerRadius: 14).fill(Color.accentColor))
                        }
                        .onChange(of: pickerItem) { newItem in
                            guard let newItem else { return }
                            Task {
                                if let data = try? await newItem.loadTransferable(type: Data.self) {
                                    await MainActor.run {
                                        store.setExternalLogo(from: data)
                                    }
                                }
                            }
                        }

                        if store.externalLogoImage != nil || store.style.logoFileName != nil {
                            Button(role: .destructive) {
                                store.clearExternalLogo()
                            } label: {
                                Text(store.copy.removeLogo)
                                    .font(.subheadline.weight(.semibold))
                                    .padding(.horizontal, 16)
                                    .padding(.vertical, 12)
                                    .background(RoundedRectangle(cornerRadius: 14).fill(Color(.tertiarySystemGroupedBackground)))
                            }
                        }
                    }

                    if let img = store.activeLogoImage {
                        HStack(spacing: 12) {
                            Image(uiImage: img)
                                .resizable()
                                .scaledToFill()
                                .frame(width: 48, height: 48)
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                            Text("Custom image active")
                                .font(.subheadline.weight(.medium))
                            Spacer()
                        }
                        .padding(10)
                        .background(RoundedRectangle(cornerRadius: 14).fill(Color(.tertiarySystemGroupedBackground)))
                    }
                }
            }

            SectionCard(title: "Built-in icon presets") {
                let columns = [GridItem(.adaptive(minimum: 68, maximum: 92), spacing: 8)]
                LazyVGrid(columns: columns, spacing: 8) {
                    ForEach(LogoPreset.all) { preset in
                        let selected = store.style.logoEnabled && store.externalLogoImage == nil && store.style.logoPresetId == preset.id
                        Button {
                            store.externalLogoImage = nil
                            store.style.logoFileName = nil
                            store.style.logoPresetId = preset.id
                            store.style.logoEnabled = true
                        } label: {
                            VStack(spacing: 6) {
                                Image(systemName: preset.systemName)
                                    .font(.title3)
                                    .foregroundStyle(Color(argbHex: preset.tintHex))
                                    .frame(width: 34, height: 34)
                                Text(preset.label)
                                    .font(.caption2.weight(.semibold))
                                    .foregroundStyle(.primary)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 8)
                            .background(RoundedRectangle(cornerRadius: 12).fill(Color(.tertiarySystemGroupedBackground)))
                            .overlay(RoundedRectangle(cornerRadius: 12).stroke(selected ? Color.accentColor : .clear, lineWidth: 2))
                        }
                        .buttonStyle(.plain)
                    }
                }
            }

            SectionCard(title: "Logo styling") {
                VStack(spacing: 12) {
                    Picker("Crop shape", selection: $store.style.logoShape) {
                        ForEach(LogoCropShape.allCases) { shape in
                            Text(shape.label).tag(shape)
                        }
                    }
                    .pickerStyle(.segmented)

                    Picker("Backdrop", selection: $store.style.logoBackdrop) {
                        ForEach(LogoBackdropMode.allCases) { mode in
                            Text(mode.label).tag(mode)
                        }
                    }
                    .pickerStyle(.segmented)

                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            Text("Logo size").font(.subheadline)
                            Spacer()
                            Text("\(Int((store.style.logoSizeFraction * 100).rounded()))%")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(.secondary)
                        }
                        Slider(value: $store.style.logoSizeFraction, in: 0.12...0.32, step: 0.01)
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            Text("Padding").font(.subheadline)
                            Spacer()
                            Text("\(Int(store.style.logoPadding.rounded())) pt")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(.secondary)
                        }
                        Slider(value: $store.style.logoPadding, in: 0...18, step: 1)
                    }

                    if store.style.logoSizeFraction > 0.28 {
                        Label("Large logos may reduce scan speed on older phones.", systemImage: "exclamationmark.triangle.fill")
                            .font(.caption)
                            .foregroundStyle(.orange)
                    }
                }
            }
        }
    }
}

// MARK: - Frame Tab

struct FrameTabView: View {
    @EnvironmentObject private var store: JoQrStore

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            SectionCard(title: store.copy.frameExamples) {
                let exampleColumns = [GridItem(.adaptive(minimum: 135, maximum: 220), spacing: 10)]
                LazyVGrid(columns: exampleColumns, spacing: 10) {
                    ForEach(FrameExample.all) { ex in
                        let selected = store.style.frameStyle == ex.style && store.style.frameText == ex.text
                        Button {
                            store.style.frameStyle = ex.style
                            store.style.frameText = ex.text
                            store.style.framePrimaryHex = ex.primaryHex
                            store.style.frameAccentHex = ex.accentHex
                            store.style.frameTextHex = ex.textHex
                        } label: {
                            VStack(spacing: 6) {
                                FrameStyleIcon(
                                    style: ex.style,
                                    primary: Color(argbHex: ex.primaryHex),
                                    accent: Color(argbHex: ex.accentHex)
                                )
                                Text(ex.title)
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(.primary)
                                Text(ex.subtitle)
                                    .font(.system(size: 10))
                                    .foregroundStyle(.secondary)
                                    .lineLimit(1)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 10)
                            .background(RoundedRectangle(cornerRadius: 14).fill(Color(.tertiarySystemGroupedBackground)))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(selected ? Color.accentColor : .clear, lineWidth: 2))
                        }
                        .buttonStyle(.plain)
                    }
                }
            }

            SectionCard(title: store.copy.frameTitle, description: store.copy.frameDesc) {
                let columns = [GridItem(.adaptive(minimum: 98, maximum: 145), spacing: 8)]
                LazyVGrid(columns: columns, spacing: 8) {
                    ForEach(FrameStyle.allCases) { f in
                        let selected = store.style.frameStyle == f
                        Button {
                            store.style.frameStyle = f
                        } label: {
                            VStack(spacing: 6) {
                                FrameStyleIcon(
                                    style: f,
                                    primary: Color(argbHex: store.style.framePrimaryHex),
                                    accent: Color(argbHex: store.style.frameAccentHex)
                                )
                                Text(f.label)
                                    .font(.caption2.weight(.semibold))
                                    .foregroundStyle(.primary)
                                    .lineLimit(1)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .background(RoundedRectangle(cornerRadius: 12).fill(Color(.tertiarySystemGroupedBackground)))
                            .overlay(RoundedRectangle(cornerRadius: 12).stroke(selected ? Color.accentColor : .clear, lineWidth: 2))
                        }
                        .buttonStyle(.plain)
                    }
                }
            }

            if store.style.frameStyle != .none {
                SectionCard(title: "Frame customization") {
                    VStack(spacing: 12) {
                        TextField("Call to action (e.g. SCAN ME)", text: $store.style.frameText)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 10)
                            .background(RoundedRectangle(cornerRadius: 12).fill(Color(.tertiarySystemGroupedBackground)))

                        VStack(alignment: .leading, spacing: 4) {
                            HStack {
                                Text(store.copy.frameQrSize).font(.subheadline)
                                Spacer()
                                Text("\(Int((store.style.frameQrScale * 100).rounded()))%")
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(.secondary)
                            }
                            Slider(value: $store.style.frameQrScale, in: 0.60...1.0, step: 0.02)
                        }

                        ColorPicker("Frame primary", selection: Binding(
                            get: { Color(argbHex: store.style.framePrimaryHex) },
                            set: { store.style.framePrimaryHex = $0.toArgbHex() }
                        ), supportsOpacity: false)
                        ColorPicker("Frame accent", selection: Binding(
                            get: { Color(argbHex: store.style.frameAccentHex) },
                            set: { store.style.frameAccentHex = $0.toArgbHex() }
                        ), supportsOpacity: false)
                        ColorPicker("CTA text color", selection: Binding(
                            get: { Color(argbHex: store.style.frameTextHex) },
                            set: { store.style.frameTextHex = $0.toArgbHex() }
                        ), supportsOpacity: false)
                    }
                }
            }
        }
    }
}

// MARK: - Export Tab

struct ExportTabView: View {
    @EnvironmentObject private var store: JoQrStore
    @State private var format: ExportFormat = .png
    @State private var resolution: Int = 1024
    @State private var shareURL: URL? = nil
    @State private var showShareSheet = false
    @State private var showBatchSheet = false

    private let resolutions = [512, 1024, 2048, 4096]

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            SectionCard(title: "Export settings") {
                VStack(spacing: 14) {
                    Picker("Format", selection: $format) {
                        ForEach(ExportFormat.allCases) { f in
                            Text(f.rawValue).tag(f)
                        }
                    }
                    .pickerStyle(.segmented)

                    Picker("Resolution", selection: $resolution) {
                        ForEach(resolutions, id: \.self) { res in
                            Text("\(res) px").tag(res)
                        }
                    }
                    .pickerStyle(.segmented)
                }
            }

            VStack(spacing: 10) {
                Button {
                    let ok = QrExporter.saveToPhotos(
                        matrix: store.currentMatrix,
                        style: store.style,
                        logoImage: store.activeLogoImage,
                        resolution: resolution
                    )
                    store.showToast(ok ? "Saved to Photos" : "Export failed")
                } label: {
                    Label("Save to Photos (\(resolution) px)", systemImage: "square.and.arrow.down.fill")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .background(RoundedRectangle(cornerRadius: 16).fill(Color.accentColor))
                }
                .buttonStyle(.plain)

                Button {
                    if let url = QrExporter.exportTempFileURL(
                        format: format,
                        matrix: store.currentMatrix,
                        style: store.style,
                        logoImage: store.activeLogoImage,
                        resolution: resolution
                    ) {
                        shareURL = url
                        showShareSheet = true
                    } else {
                        store.showToast("Could not prepare share file")
                    }
                } label: {
                    Label("Share \(format.rawValue) file", systemImage: "square.and.arrow.up")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .background(RoundedRectangle(cornerRadius: 16).fill(Color(.secondarySystemGroupedBackground)))
                }
                .buttonStyle(.plain)

                HStack(spacing: 10) {
                    Button {
                        if let img = QrExporter.renderImage(
                            matrix: store.currentMatrix,
                            style: store.style,
                            logoImage: store.activeLogoImage,
                            resolution: 1024
                        ) {
                            UIPasteboard.general.image = img
                            store.showToast("QR image copied")
                        }
                    } label: {
                        Label("Copy Image", systemImage: "doc.on.doc")
                            .font(.caption.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(RoundedRectangle(cornerRadius: 14).fill(Color(.secondarySystemGroupedBackground)))
                    }
                    .buttonStyle(.plain)

                    Button {
                        UIPasteboard.general.string = store.currentPayload
                        store.showToast("Payload copied")
                    } label: {
                        Label("Copy Content", systemImage: "link")
                            .font(.caption.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(RoundedRectangle(cornerRadius: 14).fill(Color(.secondarySystemGroupedBackground)))
                    }
                    .buttonStyle(.plain)
                }

                Button {
                    showBatchSheet = true
                } label: {
                    Label("Batch CSV Generator", systemImage: "tablecells.badge.ellipsis")
                        .font(.subheadline.weight(.semibold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 13)
                        .background(RoundedRectangle(cornerRadius: 16).fill(Color(.secondarySystemGroupedBackground)))
                }
                .buttonStyle(.plain)
            }
        }
        .onAppear {
            resolution = store.defaultExportSize
        }
        .sheet(isPresented: $showShareSheet) {
            if let shareURL {
                ActivityShareSheet(items: [shareURL])
            }
        }
        .sheet(isPresented: $showBatchSheet) {
            BatchCsvSheetView()
        }
    }
}

struct SectionCard<Content: View>: View {
    let title: String
    var description: String? = nil
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(title)
                .font(.subheadline.weight(.bold))
            if let description, !description.isEmpty {
                Text(description)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            content
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .fill(Color(.secondarySystemGroupedBackground))
        )
    }
}

struct ActivityShareSheet: UIViewControllerRepresentable {
    let items: [Any]
    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: items, applicationActivities: nil)
    }
    func updateUIViewController(_ uiViewController: UIActivityViewController, context: Context) {}
}
