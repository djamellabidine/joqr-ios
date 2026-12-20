// Copyright © 2026 Djamel Labidine. All rights reserved.

import SwiftUI

/// Auto-advancing Welcome screen with subtle floating ambient glow orbs,
/// the JoQR emblem, and app name. No Enter button — glides straight in.
struct WelcomeView: View {
    let onEnter: () -> Void
    @State private var appeared = false
    @State private var drift = false

    var body: some View {
        ZStack {
            Color(.systemBackground)
                .ignoresSafeArea()

            // Lightweight GPU-friendly drifting ambient glow orbs
            GeometryReader { geo in
                let w = geo.size.width
                let h = geo.size.height
                ZStack {
                    Circle()
                        .fill(
                            RadialGradient(
                                colors: [Color(red: 0.063, green: 0.725, blue: 0.506).opacity(0.24), .clear],
                                center: .center,
                                startRadius: 0,
                                endRadius: w * 0.58
                            )
                        )
                        .frame(width: w * 1.16, height: w * 1.16)
                        .position(
                            x: w * (drift ? 0.34 : 0.20),
                            y: h * (drift ? 0.34 : 0.24)
                        )

                    Circle()
                        .fill(
                            RadialGradient(
                                colors: [Color(red: 0.024, green: 0.714, blue: 0.831).opacity(0.20), .clear],
                                center: .center,
                                startRadius: 0,
                                endRadius: w * 0.54
                            )
                        )
                        .frame(width: w * 1.08, height: w * 1.08)
                        .position(
                            x: w * (drift ? 0.66 : 0.80),
                            y: h * (drift ? 0.66 : 0.76)
                        )
                }
            }
            .ignoresSafeArea()

            VStack(spacing: 22) {
                ZStack {
                    RoundedRectangle(cornerRadius: 32, style: .continuous)
                        .fill(
                            LinearGradient(
                                colors: [Color(red: 0.016, green: 0.067, blue: 0.063), Color(red: 0.024, green: 0.200, blue: 0.180)],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                        .shadow(color: Color(red: 0.063, green: 0.725, blue: 0.506).opacity(0.25), radius: 22, y: 10)

                    JoQrWelcomeEmblem()
                        .frame(width: 72, height: 72)
                }
                .frame(width: 124, height: 124)

                Text("JoQR")
                    .font(.system(size: 40, weight: .heavy, design: .rounded))
                    .foregroundStyle(.primary)
            }
            .opacity(appeared ? 1 : 0)
            .scaleEffect(appeared ? 1 : 0.88)
        }
        .contentShape(Rectangle())
        .onTapGesture {
            onEnter()
        }
        .onAppear {
            withAnimation(.easeOut(duration: 0.42)) {
                appeared = true
            }
            withAnimation(.easeInOut(duration: 3.4).repeatForever(autoreverses: true)) {
                drift = true
            }
            DispatchQueue.main.asyncAfter(deadline: .now() + 1.45) {
                onEnter()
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
                finderSquare(size: box).position(x: box / 2, y: box / 2)
                finderSquare(size: box).position(x: s - box / 2, y: box / 2)
                finderSquare(size: box).position(x: box / 2, y: s - box / 2)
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
