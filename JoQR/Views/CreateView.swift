// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

struct CreateView: View {
    @EnvironmentObject private var store: JoQrStore
    @State private var showSaveAlert = false
    @State private var draftName = ""
    @State private var showFullscreenPreview = false
    @State private var showTemplatesSheet = false

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                stepBar
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)

                Group {
                    switch store.createStep {
                    case 0:
                        stepTypeSelection
                    case 1:
                        stepContentInput
                    default:
                        stepDesignStudio
                    }
                }
                .animation(.spring(response: 0.34, dampingFraction: 0.86), value: store.createStep)
            }
            .background(store.appearance == .amoled ? Color.black : Color(.systemGroupedBackground))
            .navigationTitle("JoQR")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    JoQrLogoMark(size: 28)
                }
                ToolbarItem(placement: .topBarTrailing) {
                    if store.createStep == 2 {
                        HStack(spacing: 12) {
                            Button {
                                showTemplatesSheet = true
                            } label: {
                                Image(systemName: "sparkles")
                                    .font(.body.weight(.semibold))
                            }
                            .accessibilityLabel("Style templates")

                            Button {
                                draftName = store.editingName.isEmpty ? "\(store.contentType.label) QR" : store.editingName
                                showSaveAlert = true
                            } label: {
                                Image(systemName: "bookmark.fill")
                                    .font(.body.weight(.semibold))
                            }
                            .accessibilityLabel(store.copy.saveDesign)
                        }
                    }
                }
            }
            .alert(store.copy.saveDesign, isPresented: $showSaveAlert) {
                TextField("Design name", text: $draftName)
                Button("Save") {
                    store.saveCurrentDesign(name: draftName)
                }
                Button("Cancel", role: .cancel) {}
            }
            .sheet(isPresented: $showFullscreenPreview) {
                FullscreenQrSheet(
                    matrix: store.currentMatrix,
                    style: store.style,
                    logoImage: store.activeLogoImage
                )
            }
            .sheet(isPresented: $showTemplatesSheet) {
                TemplatesSheetView()
            }
        }
    }

    // MARK: - Stepper Header

    private var stepBar: some View {
        HStack(spacing: 8) {
            stepChip(index: 0, title: store.copy.stepType, icon: "square.grid.2x2.fill")
            stepChip(index: 1, title: store.copy.stepContent, icon: "square.and.pencil")
            stepChip(index: 2, title: store.copy.stepDesign, icon: "paintpalette.fill")
        }
        .padding(4)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(Color(.secondarySystemGroupedBackground))
        )
    }

    private func stepChip(index: Int, title: String, icon: String) -> some View {
        let active = store.createStep == index
        let locked = index == 2 && !store.fields.isValid(for: store.contentType)
        return Button {
            if locked {
                store.showToast("Please enter your content first")
                return
            }
            withAnimation(.spring(response: 0.3, dampingFraction: 0.85)) {
                store.createStep = index
            }
        } label: {
            HStack(spacing: 6) {
                Image(systemName: icon)
                    .font(.caption.weight(.semibold))
                Text(title)
                    .font(.subheadline.weight(.semibold))
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 9)
            .foregroundStyle(active ? .white : .secondary)
            .opacity(locked ? 0.45 : 1.0)
            .background(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(active ? Color.accentColor : Color.clear)
            )
        }
        .buttonStyle(.plain)
    }

    // MARK: - Step 1: Content Type Selection (centered)

    private var stepTypeSelection: some View {
        ScrollView {
            VStack(spacing: 18) {
                VStack(spacing: 6) {
                    Text(store.copy.chooseTitle)
                        .font(.title3.weight(.bold))
                        .multilineTextAlignment(.center)
                    Text(store.copy.chooseSub)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                }
                .padding(.top, 14)

                let columns = [
                    GridItem(.adaptive(minimum: 102, maximum: 150), spacing: 12)
                ]
                LazyVGrid(columns: columns, spacing: 12) {
                    ForEach(QrContentType.allCases) { type in
                        let selected = store.contentType == type
                        let accent = Color(argbHex: type.accentHex)
                        Button {
                            UIImpactFeedbackGenerator(style: .light).impactOccurred()
                            store.contentType = type
                            withAnimation {
                                store.createStep = 1
                            }
                        } label: {
                            VStack(spacing: 8) {
                                ZStack {
                                    Circle()
                                        .fill(accent.opacity(selected ? 0.22 : 0.12))
                                        .frame(width: 48, height: 48)
                                    Image(systemName: type.icon)
                                        .font(.title3.weight(.semibold))
                                        .foregroundStyle(accent)
                                }
                                Text(type.label)
                                    .font(.subheadline.weight(.semibold))
                                    .foregroundStyle(.primary)
                                Text(type.hint)
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 16)
                            .background(
                                RoundedRectangle(cornerRadius: 20, style: .continuous)
                                    .fill(Color(.secondarySystemGroupedBackground))
                            )
                            .overlay(
                                RoundedRectangle(cornerRadius: 20, style: .continuous)
                                    .stroke(selected ? accent : Color.clear, lineWidth: 2)
                            )
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .padding(16)
        }
    }

    // MARK: - Step 2: Content Input (centered card)

    private var stepContentInput: some View {
        ScrollView {
            VStack(spacing: 16) {
                let accent = Color(argbHex: store.contentType.accentHex)
                VStack(spacing: 10) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 18, style: .continuous)
                            .fill(accent.opacity(0.14))
                            .frame(width: 56, height: 56)
                        Image(systemName: store.contentType.icon)
                            .font(.title2.weight(.bold))
                            .foregroundStyle(accent)
                    }
                    Text(store.contentType.label)
                        .font(.title3.weight(.bold))
                    Text(store.copy.contentSub)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                }
                .padding(.top, 8)

                VStack(spacing: 12) {
                    contentFieldsEditor
                }
                .padding(18)
                .background(
                    RoundedRectangle(cornerRadius: 24, style: .continuous)
                        .fill(store.appearance == .amoled ? Color(white: 0.06) : Color(.systemBackground))
                        .overlay(
                            RoundedRectangle(cornerRadius: 24, style: .continuous)
                                .stroke(Color.primary.opacity(0.08), lineWidth: 1)
                        )
                )

                HStack(spacing: 12) {
                    Button {
                        store.createStep = 0
                    } label: {
                        Text(store.copy.backLabel)
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 14)
                            .background(
                                RoundedRectangle(cornerRadius: 16, style: .continuous)
                                    .fill(Color(.secondarySystemGroupedBackground))
                            )
                    }
                    .buttonStyle(.plain)

                    Button {
                        guard store.fields.isValid(for: store.contentType) else {
                            store.showToast("Please enter your content first")
                            return
                        }
                        store.createStep = 2
                    } label: {
                        HStack(spacing: 6) {
                            Text(store.copy.continueLabel)
                            Image(systemName: "arrow.right")
                        }
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .background(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .fill(Color.accentColor.opacity(store.fields.isValid(for: store.contentType) ? 1.0 : 0.45))
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(16)
            .frame(maxWidth: 560)
            .frame(maxWidth: .infinity)
        }
    }

    @ViewBuilder
    private var contentFieldsEditor: some View {
        switch store.contentType {
        case .url:
            labeledField("Website URL", placeholder: "https://example.com", text: $store.fields.url, keyboard: .URL)
        case .text:
            VStack(alignment: .leading, spacing: 6) {
                Text("Text content").font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                TextEditor(text: $store.fields.text)
                    .scrollContentBackground(.hidden)
                    .frame(minHeight: 110)
                    .padding(8)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(store.appearance == .amoled ? Color(white: 0.08) : Color(.systemBackground))
                            .overlay(
                                RoundedRectangle(cornerRadius: 14, style: .continuous)
                                    .stroke(Color.primary.opacity(0.12), lineWidth: 1)
                            )
                    )
            }
        case .wifi:
            labeledField("Network Name (SSID)", placeholder: "MyWiFi", text: $store.fields.wifiSsid)
            labeledField("Password", placeholder: "Optional password", text: $store.fields.wifiPassword)
            Picker("Encryption", selection: $store.fields.wifiEncryption) {
                Text("WPA/WPA2").tag("WPA")
                Text("WEP").tag("WEP")
                Text("None").tag("nopass")
            }
            .pickerStyle(.segmented)
            Toggle("Hidden network", isOn: $store.fields.wifiHidden)
                .font(.subheadline)
        case .vcard:
            labeledField("Full Name", placeholder: "Full name", text: $store.fields.vcardName)
            labeledField("Organization", placeholder: "Company (optional)", text: $store.fields.vcardOrg)
            labeledField("Phone", placeholder: "+1234567890", text: $store.fields.vcardPhone, keyboard: .phonePad)
            labeledField("Email", placeholder: "name@example.com", text: $store.fields.vcardEmail, keyboard: .emailAddress)
            labeledField("Website", placeholder: "https://example.com", text: $store.fields.vcardWebsite, keyboard: .URL)
        case .email:
            labeledField("Recipient Email", placeholder: "hello@example.com", text: $store.fields.emailTo, keyboard: .emailAddress)
            labeledField("Subject", placeholder: "Subject", text: $store.fields.emailSubject)
            labeledField("Message", placeholder: "Body text", text: $store.fields.emailBody)
        case .phone:
            labeledField("Phone Number", placeholder: "+1234567890", text: $store.fields.phone, keyboard: .phonePad)
        case .sms:
            labeledField("Phone Number", placeholder: "+1234567890", text: $store.fields.smsNumber, keyboard: .phonePad)
            labeledField("Message", placeholder: "SMS text", text: $store.fields.smsMessage)
        case .geo:
            labeledField("Latitude", placeholder: "36.7538", text: $store.fields.geoLat, keyboard: .decimalPad)
            labeledField("Longitude", placeholder: "3.0588", text: $store.fields.geoLon, keyboard: .decimalPad)
            labeledField("Place Label (optional)", placeholder: "Office / Café", text: $store.fields.geoLabel)
        case .event:
            labeledField("Event Title", placeholder: "Launch Event", text: $store.fields.eventTitle)
            labeledField("Start (UTC)", placeholder: "20261225T090000Z", text: $store.fields.eventStart)
            labeledField("End (UTC)", placeholder: "20261225T100000Z", text: $store.fields.eventEnd)
            labeledField("Location (optional)", placeholder: "Conference Room", text: $store.fields.eventLocation)
            labeledField("Description (optional)", placeholder: "Notes or agenda", text: $store.fields.eventDescription)
        }
    }

    private func labeledField(
        _ label: String,
        placeholder: String,
        text: Binding<String>,
        keyboard: UIKeyboardType = .default
    ) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .font(.caption.weight(.semibold))
                .foregroundStyle(.secondary)
            TextField(placeholder, text: text)
                .keyboardType(keyboard)
                .textInputAutocapitalization(keyboard == .URL || keyboard == .emailAddress ? .never : .sentences)
                .autocorrectionDisabled(keyboard == .URL || keyboard == .emailAddress)
                .padding(.horizontal, 12)
                .padding(.vertical, 11)
                .background(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(store.appearance == .amoled ? Color(white: 0.08) : Color(.systemBackground))
                        .overlay(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .stroke(Color.primary.opacity(0.12), lineWidth: 1)
                        )
                )
        }
    }

    // MARK: - Step 3: Pinned QR-Only Preview + Design Studio Tabs

    private var stepDesignStudio: some View {
        GeometryReader { geo in
            let previewHeight = min(max(geo.size.height * 0.34, 190), 280)
            VStack(spacing: 0) {
                // Clean QR-only preview (opaque backing so scrolled controls never show behind it)
                VStack(spacing: 0) {
                    Button {
                        showFullscreenPreview = true
                    } label: {
                        QrCanvasView(
                            matrix: store.currentMatrix,
                            style: store.style,
                            logoImage: store.activeLogoImage,
                            showFrame: true
                        )
                        .frame(height: previewHeight * CGFloat(min(max(store.style.qrPreviewScale, 0.50), 1.0)))
                        .padding(store.style.elevatedCardPreview ? 12 : 0)
                        .background(
                            RoundedRectangle(cornerRadius: 22, style: .continuous)
                                .fill(store.style.elevatedCardPreview ? (store.appearance == .amoled ? Color.black : Color(.systemBackground)) : Color.clear)
                                .shadow(color: store.style.elevatedCardPreview ? Color.black.opacity(0.06) : .clear, radius: 10, y: 4)
                        )
                        .padding(.vertical, 10)
                        .padding(.horizontal, 24)
                        .frame(maxWidth: .infinity, minHeight: previewHeight)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("QR code preview. Tap to expand.")

                    studioTabBar
                        .padding(.horizontal, 12)
                        .padding(.bottom, 8)

                    Divider()
                        .opacity(0.5)
                }
                .background(store.appearance == .amoled ? Color.black : Color(.systemBackground))
                .zIndex(2)

                ScrollView {
                    Group {
                        switch store.studioTab {
                        case 0: ShapeTabView()
                        case 1: ColorTabView()
                        case 2: LogoTabView()
                        case 3: FrameTabView()
                        default: ExportTabView()
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 10)
                    .padding(.bottom, 28)
                }
                .clipped()
            }
            .frame(width: geo.size.width, height: geo.size.height, alignment: .top)
            .background(store.appearance == .amoled ? Color.black : Color(.systemGroupedBackground))
        }
    }

    private var studioTabBar: some View {
        let tabs: [(Int, String, String)] = [
            (0, "Shape", "square.on.circle"),
            (1, "Color", "paintpalette.fill"),
            (2, "Logo", "photo.badge.plus"),
            (3, "Frame", "viewfinder"),
            (4, "Export", "square.and.arrow.up")
        ]
        return ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(tabs, id: \.0) { idx, title, icon in
                    let active = store.studioTab == idx
                    Button {
                        withAnimation(.spring(response: 0.28, dampingFraction: 0.85)) {
                            store.studioTab = idx
                        }
                    } label: {
                        HStack(spacing: 6) {
                            Image(systemName: icon).font(.caption.weight(.semibold))
                            Text(title).font(.caption.weight(.semibold))
                        }
                        .padding(.horizontal, 14)
                        .padding(.vertical, 9)
                        .foregroundStyle(active ? .white : .primary)
                        .background(
                            Capsule()
                                .fill(active ? Color.accentColor : Color(.secondarySystemGroupedBackground))
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 4)
        }
    }
}

struct FullscreenQrSheet: View {
    let matrix: QrMatrix
    let style: QrStyle
    let logoImage: UIImage?
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            VStack {
                Spacer()
                QrCanvasView(matrix: matrix, style: style, logoImage: logoImage, showFrame: true)
                    .padding(24)
                Spacer()
            }
            .background(Color(.systemGroupedBackground))
            .navigationTitle("QR Preview")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Done") { dismiss() }
                }
            }
        }
    }
}
