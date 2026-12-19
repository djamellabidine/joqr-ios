// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

@main
struct JoQRApp: App {
    @StateObject private var store = JoQrStore()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(store)
                .onOpenURL { url in
                    store.createQrFromScan(url.absoluteString)
                }
        }
    }
}
