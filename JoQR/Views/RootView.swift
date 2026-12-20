// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

struct RootView: View {
    @EnvironmentObject private var store: JoQrStore
    @State private var showWelcome = true

    var body: some View {
        ZStack(alignment: .bottom) {
            if showWelcome {
                WelcomeView {
                    withAnimation(.easeInOut(duration: 0.28)) {
                        showWelcome = false
                    }
                }
                .transition(.opacity)
                .zIndex(10)
            } else {
                TabView(selection: $store.selectedTab) {
                    CreateView()
                        .tabItem {
                            Label(store.copy.create, systemImage: "qrcode")
                        }
                        .tag(0)

                    TemplatesView()
                        .tabItem {
                            Label("Templates", systemImage: "sparkles")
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
                            Label(store.copy.settings, systemImage: "gearshape.fill")
                        }
                        .tag(3)
                }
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
