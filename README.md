# JoQR

**Created by Djamel Labidine**  
**Copyright © 2026 Djamel Labidine. All rights reserved.**

Cross-platform QR code generator, design studio, scanner, and library for **iOS**, **Android**, and **Web**.

## Platforms & Downloads

| Platform | Branch / Source | Live / Release |
| --- | --- | --- |
| **Download Portal & iOS Web App** | [`web`](https://github.com/djamellabidineofficial-hub/joqr-ios/tree/web) | [joqr-app.vercel.app](https://joqr-app.vercel.app/) |
| **Android App (Kotlin / Jetpack Compose)** | [`android`](https://github.com/djamellabidineofficial-hub/joqr-ios/tree/android) | [Android v1.0.0 APK](https://github.com/djamellabidineofficial-hub/joqr-ios/releases/download/android-v1.0.0/JoQR-Android-v1.0.0.apk) |
| **iOS App (SwiftUI, iOS 16+)** | [`main`](https://github.com/djamellabidineofficial-hub/joqr-ios/tree/main) | [iOS v1.0.0 IPA (unsigned)](https://github.com/djamellabidineofficial-hub/joqr-ios/releases/download/v1.0.0/JoQR-iOS-unsigned.ipa) · [Simulator ZIP](https://github.com/djamellabidineofficial-hub/joqr-ios/releases/download/v1.0.0/JoQR-iOS-Simulator.zip) |

## Core Features

- **9 QR Content Types:** URL, Plain Text, Wi-Fi, Contact (vCard), Email, Phone, SMS, Location (Geo), Calendar Event (`VEVENT`).
- **Design Studio:**
  - **7 Module Shapes:** Square, Rounded, Dots, Micro Dots, Diamond, Classy, Liquid.
  - **6 Finder Eye Styles:** Square, Rounded, Squircle, Circle, Leaf, Dot Ring with independent outer/inner colors.
  - **Colors & Gradients:** Solid, Linear, Radial, Sweep gradients, curated duotone palettes, and custom/transparent backgrounds.
  - **Logo Support:** Gallery/file image picker + built-in presets, crop shapes, adaptive/white/none backdrop, automatic High (`H`) error correction.
  - **17 Illustrated Centered Frames:** Mathematically centered QR slot per frame with automatic WCAG contrast adaptation.
- **Library, Scanner & Settings:** Searchable offline library with favorites, camera & gallery QR scanner with history, System/Light/Dark/AMOLED themes, and multilingual RTL support (English, French, Arabic).
- **Export & Share:** PNG, JPG, SVG, and vector PDF (`512 / 1024 / 2048 / 4096 px`).

## Automated Builds (GitHub Actions)

- **iOS (`main`):** Builds unsigned `.ipa` and runs simulator tests.
- **Android (`android`):** Runs JVM unit tests (`QrRenderingTest`), builds APK & Google Play App Bundle (`.aab`) signed via GitHub Secrets (`ANDROID_KEYSTORE_*`), and falls back cleanly to a debug build when secrets are unset.

## Repository Branches

- **`main`** — Native iOS (SwiftUI) source code & XcodeGen configuration (`project.yml`).
- **`android`** — Native Android (Kotlin, Jetpack Compose, Material 3, Room, Hilt, CameraX, ML Kit).
- **`web`** — Download portal (`joqr-app.vercel.app`) & Android-style iOS web app (`/iphone/`).
