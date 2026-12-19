// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

struct SettingsView: View {
    @EnvironmentObject private var store: JoQrStore

    var body: some View {
        NavigationStack {
            List {
                Section(store.copy.appearance) {
                    ForEach(AppAppearance.allCases) { item in
                        Button {
                            store.appearance = item
                        } label: {
                            HStack(spacing: 12) {
                                Image(systemName: item.icon)
                                    .foregroundStyle(Color.accentColor)
                                    .frame(width: 24)
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(item.label)
                                        .foregroundStyle(.primary)
                                    Text(item.subtitle)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                Spacer()
                                if store.appearance == item {
                                    Image(systemName: "checkmark")
                                        .foregroundStyle(Color.accentColor)
                                        .fontWeight(.semibold)
                                }
                            }
                        }
                    }
                }

                Section(store.copy.language) {
                    ForEach(AppLanguage.allCases) { lang in
                        Button {
                            store.language = lang
                        } label: {
                            HStack(spacing: 12) {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(lang.nativeName)
                                        .foregroundStyle(.primary)
                                    Text(lang.subtitle)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                Spacer()
                                if store.language == lang {
                                    Image(systemName: "checkmark")
                                        .foregroundStyle(Color.accentColor)
                                        .fontWeight(.semibold)
                                }
                            }
                        }
                    }
                }

                Section("Export defaults") {
                    Picker("Default export size", selection: $store.defaultExportSize) {
                        Text("512 px").tag(512)
                        Text("1024 px").tag(1024)
                        Text("2048 px").tag(2048)
                        Text("4096 px").tag(4096)
                    }
                    Picker("Default error correction", selection: $store.defaultErrorCorrection) {
                        ForEach(ErrorCorrectionLevel.allCases) { level in
                            Text("\(level.label) (\(level.recovery))").tag(level)
                        }
                    }
                }

                Section("Feedback") {
                    Toggle("Haptic feedback", isOn: $store.hapticsEnabled)
                    Toggle("Sound chimes", isOn: $store.soundEnabled)
                }

                Section("Feedback") {
                    Toggle("Haptic feedback", isOn: $store.hapticsEnabled)
                    Toggle("Subtle sound effects", isOn: $store.soundEnabled)
                }

                Section(store.copy.aboutTitle) {
                    HStack(spacing: 14) {
                        Image("BrandLogo")
                            .resizable()
                            .scaledToFit()
                            .frame(width: 56, height: 56)
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                        VStack(alignment: .leading, spacing: 4) {
                            Text("JoQR")
                                .font(.title3.weight(.bold))
                            Text("Version 1.0.0")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                            Text(store.copy.createdBy)
                                .font(.caption.weight(.semibold))
                        }
                    }
                    .padding(.vertical, 6)

                    Text(store.copy.copyNotice)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
            .scrollContentBackground(store.appearance == .amoled ? .hidden : .visible)
            .background(store.appearance == .amoled ? Color.black : Color(.systemGroupedBackground))
            .navigationTitle(store.copy.settings)
        }
    }
}
