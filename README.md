# JoQR for iOS (Native SwiftUI)

**Copyright © 2026 Djamel Labidine. All rights reserved.**

Native **iOS 16+** equivalent of the **JoQR** Android app, built with **Swift 5.9**, **SwiftUI**, clean **MVVM**, **Core Image**, **PhotosUI**, **AVFoundation**, **Vision**, and bundled high-resolution `@2x`/`@3x` visual & audio assets.

## Feature Parity with Android

- **5-Tab HIG Navigation:** `Create`, `Templates`, `Library`, `Scan`, `Settings`.
- **9 QR Content Types:** URL, Plain Text, Wi-Fi, Contact (vCard), Email, Phone, SMS, Location (Geo), Calendar Event.
- **Design Studio (Clean QR-Only Live Preview — no status badges):**
  - **7 Module Shapes:** Square, Rounded, Dots, Liquid, Diamond, Classy, Micro Dots.
  - **6 Finder Eye Styles:** Square, Rounded, Squircle, Circle, Leaf, Dot Ring (with independent outer/inner eye colors).
  - **4 Color Modes:** Solid, Linear (angled), Radial, Sweep + curated duotone palettes + transparent background.
  - **Center Logo:** Native `PhotosPicker` for external images (persisted in `Documents/Logos/`), 8 built-in SF Symbol presets, crop shapes, backdrop mode, size & padding sliders, and auto-boost error correction to `H`.
  - **10 Frames & 8 Quick Examples:** Centered QR code with adjustable QR size slider inside the frame and custom CTA text/colors.
- **12 Offline Style Templates (`Templates.json`):** Ultra Minimal, Liquid Gradient, Cyber Neon, Monochrome Pro, Soft Glass, Executive Gold, Pastel Pop, Emerald Studio, Sunset Pulse, Arctic Clean, Cobalt Chat, Noir Diamond — filterable by category and applied in one tap.
- **Export & Share:** PNG, JPG, SVG, PDF (`512 / 1024 / 2048 / 4096 px`), Save to Photos, Share Sheet, Copy Image, Copy Payload.
- **Library:** Saved designs with search, favorites filter, duplicate, edit, delete, and clear all.
- **Built-in Scanner:** Live camera (`AVCaptureSession`) with monochrome corner-bracket reticle, flashlight toggle, Scan from Photo (`Vision`), and scan history.
- **Tactile & Audio Feedback:** Haptics + bundled `scan_chime.wav` and `save_chime.wav` chimes with Settings toggles.
- **Appearance & Languages:** System, Light, Dark, Pure Black (AMOLED) + English, Arabic (RTL), Spanish, French, German.
- **Unit Tests:** `JoQRTests/JoQrTests.swift` covering payload encoding, matrix generation, auto-boost EC, SVG export, and color hex round-trip.

## Bundled Assets & Footprint Note

- **`Assets.xcassets/AppIcon.appiconset/`** — `AppIcon-1024.png` + `AppIcon.svg` source.
- **`Assets.xcassets/BrandLogo.imageset/`** — `BrandLogo@2x.png` (256×256) & `BrandLogo@3x.png` (384×384).
- **`Assets.xcassets/StudioBanner.imageset/`** — `StudioBanner@2x.png` (640×220) & `StudioBanner@3x.png` (960×330).
- **`Resources/Templates.json`** — 12 offline curated QR style templates.
- **`Resources/scan_chime.wav` & `Resources/save_chime.wav`** — synthesized subtle UI chimes.

> **Why the source zip is much smaller than the 12.4 MB Android APK:**  
> Native SwiftUI uses Apple's built-in iOS frameworks (`SwiftUI`, `CoreImage`, `Vision`, `AVFoundation`, `PhotosUI`) instead of bundling Jetpack Compose, Material 3, ZXing, CameraX, and ML Kit inside the app package. I intentionally did **not** add fake padding bytes to inflate the archive — everything inside is real source code, vector/PNG assets, audio chimes, and offline JSON data.

## Build, Test on Simulator & Archive for TestFlight / App Store

### On a Mac (Xcode 15+)
1. Install [XcodeGen](https://github.com/yonaskolb/XcodeGen):
   ```bash
   brew install xcodegen
   ```
2. Generate the `.xcodeproj` and open it:
   ```bash
   cd JoQR-iOS
   xcodegen generate
   open JoQR.xcodeproj
   ```
3. **Run on Simulator / iPhone:**
   - Select the `JoQR` scheme and an iPhone Simulator (or your connected iPhone).
   - Under **Signing & Capabilities**, choose your Apple Developer Team.
   - Press **⌘R** to build and run, or **⌘U** to run `JoQRTests`.
4. **Archive for TestFlight / App Store:**
   - Set destination to **Any iOS Device (arm64)**.
   - Choose **Product → Archive**.
   - In the **Organizer** window, click **Distribute App → App Store Connect → Upload**.

### Without a Mac (GitHub Actions Cloud `.ipa`)
1. Push `JoQR-iOS/` to a GitHub repository.
2. Open **Actions → Build JoQR iOS (.ipa) → Run workflow**.
3. Download **`JoQR-iOS-unsigned.ipa`** from the run artifacts.
4. Sideload onto your iPhone from Windows using **Sideloadly** or **AltStore** (or re-sign for TestFlight/App Store).

## Project Structure

```
JoQR-iOS/
├── project.yml
├── .github/workflows/ios-build.yml
├── README.md
├── JoQR/
│   ├── JoQRApp.swift
│   ├── Info.plist
│   ├── Assets.xcassets/
│   │   ├── AccentColor.colorset/
│   │   ├── AppIcon.appiconset/ (AppIcon-1024.png, AppIcon.svg)
│   │   ├── BrandLogo.imageset/ (@2x, @3x)
│   │   └── StudioBanner.imageset/ (@2x, @3x)
│   ├── Resources/
│   │   ├── Templates.json
│   │   ├── scan_chime.wav
│   │   └── save_chime.wav
│   ├── Models/
│   │   ├── QrModels.swift
│   │   ├── Localization.swift
│   │   └── Typography.swift
│   ├── Services/
│   │   ├── QrMatrixGenerator.swift
│   │   ├── QrExporter.swift
│   │   ├── QrStore.swift
│   │   └── HapticsAndSound.swift
│   ├── Rendering/
│   │   └── QrCanvasView.swift
│   └── Views/
│       ├── RootView.swift
│       ├── CreateView.swift
│       ├── TemplatesView.swift
│       ├── DesignStudioTabs.swift
│       ├── LibraryView.swift
│       ├── ScannerView.swift
│       └── SettingsView.swift
└── JoQRTests/
    └── JoQrTests.swift
```

## License & Copyright

Created by **Djamel Labidine**.  
Copyright © 2026 Djamel Labidine. All rights reserved.
