// Copyright © 2026 Djamel Labidine. All rights reserved.

import AVFoundation
import Foundation
import UIKit

/// Centralized tactile haptics and subtle UI sound cues for JoQR.
final class HapticsAndSound {
    static let shared = HapticsAndSound()

    private var scanPlayer: AVAudioPlayer?
    private var savePlayer: AVAudioPlayer?

    private init() {
        scanPlayer = loadPlayer(resource: "scan_chime", ext: "wav")
        savePlayer = loadPlayer(resource: "save_chime", ext: "wav")
    }

    private func loadPlayer(resource: String, ext: String) -> AVAudioPlayer? {
        guard let url = Bundle.main.url(forResource: resource, withExtension: ext) else {
            return nil
        }
        let player = try? AVAudioPlayer(contentsOf: url)
        player?.volume = 0.45
        player?.prepareToPlay()
        return player
    }

    func tap(enabled: Bool) {
        guard enabled else { return }
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
    }

    func successScan(haptics: Bool, sound: Bool) {
        if haptics {
            UINotificationFeedbackGenerator().notificationOccurred(.success)
        }
        if sound {
            scanPlayer?.currentTime = 0
            scanPlayer?.play()
        }
    }

    func successSave(haptics: Bool, sound: Bool) {
        if haptics {
            UINotificationFeedbackGenerator().notificationOccurred(.success)
        }
        if sound {
            savePlayer?.currentTime = 0
            savePlayer?.play()
        }
    }
}
