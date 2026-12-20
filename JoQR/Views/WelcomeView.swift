// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

/// Minimal, fast Welcome screen showing the JoQR logo, app name, and Enter button.
struct WelcomeView: View {
    let onEnter: () -> Void
    @State private var appeared = false

    var body: some View {
        ZStack {
            Color(.systemBackground)
                .ignoresSafeArea()

            VStack(spacing: 24) {
                ZStack {
                    RoundedRectangle(cornerRadius: 30, style: .continuous)
                        .fill(
                            LinearGradient(
                                colors: [Color(red: 0.016, green: 0.067, blue: 0.063), Color(red: 0.024, green: 0.173, blue: 0.157)],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                        .shadow(color: Color.black.opacity(0.22), radius: 16, y: 8)

                    // Geometric minimalist QR-frame emblem (matches JoQR launcher icon)
                    JoQrWelcomeEmblem()
                        .frame(width: 68, height: 68)
                }
                .frame(width: 116, height: 116)

                Text("JoQR")
                    .font(.system(size: 40, weight: .heavy, design: .rounded))
                    .foregroundStyle(.primary)

                Button(action: onEnter) {
                    Text("Enter")
                        .font(.system(size: 16, weight: .bold, design: .rounded))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 42)
                        .padding(.vertical, 15)
                        .background(
                            Capsule()
                                .fill(
                                    LinearGradient(
                                        colors: [Color(red: 0.063, green: 0.725, blue: 0.506), Color(red: 0.024, green: 0.714, blue: 0.831)],
                                        startPoint: .leading,
                                        endPoint: .trailing
                                    )
                                )
                        )
                }
                .buttonStyle(.plain)
                .padding(.top, 16)
            }
            .padding(.horizontal, 32)
            .opacity(appeared ? 1 : 0)
            .scaleEffect(appeared ? 1 : 0.90)
        }
        .onAppear {
            withAnimation(.easeOut(duration: 0.36)) {
                appeared = true
            }
        }
    }
}

private struct JoQrWelcomeEmblem: View {
    private let grad = LinearGradient(
        colors: [Color(red: 0.204, green: 0.827, blue: 0.600), Color(red: 0.133, green: 0.827, blue: 0.933)],
        startPoint: .topLeading,
        endPoint: .bottomTrailing
    )

    var body: some View {
        GeometryReader { geo in
            let s = min(geo.size.width, geo.size.height)
            let box = s * 0.36
            let gap = s * 0.14
            ZStack {
                // Top-left finder
                finderSquare(size: box)
                    .position(x: box / 2, y: box / 2)
                // Top-right finder
                finderSquare(size: box)
                    .position(x: s - box / 2, y: box / 2)
                // Bottom-left finder
                finderSquare(size: box)
                    .position(x: box / 2, y: s - box / 2)
                // Bottom-right geometric accent dots
                RoundedRectangle(cornerRadius: s * 0.04)
                    .fill(grad)
                    .frame(width: box * 0.44, height: box * 0.44)
                    .position(x: s - box + box * 0.22, y: s - box + box * 0.22)
                RoundedRectangle(cornerRadius: s * 0.04)
                    .fill(Color.white.opacity(0.92))
                    .frame(width: box * 0.40, height: box * 0.40)
                    .position(x: s - box * 0.20, y: s - box * 0.20)
                RoundedRectangle(cornerRadius: s * 0.03)
                    .fill(grad.opacity(0.65))
                    .frame(width: box * 0.26, height: box * 0.26)
                    .position(x: s - box + box * 0.13, y: s - box * 0.20)
                // Center diamond spark
                RoundedRectangle(cornerRadius: s * 0.03)
                    .fill(Color.white.opacity(0.9))
                    .frame(width: gap * 0.72, height: gap * 0.72)
                    .rotationEffect(.degrees(45))
                    .position(x: s / 2, y: s / 2)
            }
            .frame(width: s, height: s)
        }
    }

    private func finderSquare(size: CGFloat) -> some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.26, style: .continuous)
                .stroke(grad, lineWidth: size * 0.16)
            RoundedRectangle(cornerRadius: size * 0.14, style: .continuous)
                .fill(Color.white.opacity(0.95))
                .frame(width: size * 0.38, height: size * 0.38)
        }
        .frame(width: size, height: size)
    }
}
