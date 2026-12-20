// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

struct RootView: View {
    @EnvironmentObject private var store: JoQrStore
    @State private var showWelcome = true
    private let accentEmerald = Color(red: 0.063, green: 0.725, blue: 0.506)

    var body: some View {
        ZStack(alignment: .bottom) {
            if showWelcome {
                WelcomeView {
                    guard showWelcome else { return }
                    withAnimation(.easeInOut(duration: 0.30)) {
                        showWelcome = false
                    }
                }
                .transition(.opacity)
                .zIndex(10)
            } else {
                TabView(selection: $store.selectedTab) {
                    CreateView()
                        .tabItem {
                            Label(store.copy.create, systemImage: "qrcode.viewfinder")
                        }
                        .tag(0)

                    TemplatesView()
                        .tabItem {
                            Label("Templates", systemImage: "sparkles.rectangle.stack.fill")
                        }
                        .tag(4)

                    LibraryView()
                        .tabItem {
                            Label(store.copy.library, systemImage: "square.grid.2x2.fill")
                        }
                        .tag(1)

                    ScannerView()
                        .tabItem {
                            Label(store.copy.scan, systemImage: "camera.viewfinder")
                        }
                        .tag(2)

                    SettingsView()
                        .tabItem {
                            Label(store.copy.settings, systemImage: "slider.horizontal.3")
                        }
                        .tag(3)
                }
                .tint(accentEmerald)
                .transition(.opacity)
            }

            if !showWelcome, let message = store.toastMessage {
                Text(message)
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(Capsule().fill(Color.black.opacity(0.82)))
                    .padding(.bottom, 68)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .animation(.spring(response: 0.3, dampingFraction: 0.85), value: store.toastMessage)
        .preferredColorScheme(store.appearance.colorScheme)
        .environment(\.layoutDirection, store.language.isRTL ? .rightToLeft : .leftToRight)
    }
}
