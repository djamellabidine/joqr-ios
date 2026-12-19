// Copyright © 2026 Djamel Labidine. All rights reserved.

import AVFoundation
import PhotosUI
import SwiftUI
import UIKit
import Vision

struct ScannerView: View {
    @EnvironmentObject private var store: JoQrStore
    @State private var torchOn = false
    @State private var photoItem: PhotosPickerItem? = nil
    @State private var scanBeamOffset: CGFloat = -90

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    // Clean, modern camera viewport with simple white corner-bracket reticle
                    ZStack {
                        CameraQrPreview(torchOn: torchOn) { code in
                            store.addScan(value: code)
                        }
                        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))

                        // Subtle vignette border
                        RoundedRectangle(cornerRadius: 28, style: .continuous)
                            .stroke(Color.white.opacity(0.18), lineWidth: 1)

                        // Simple monochrome reticle
                        ZStack {
                            ScannerBracketsShape()
                                .stroke(Color.white, style: StrokeStyle(lineWidth: 4, lineCap: .round, lineJoin: .round))
                                .frame(width: 210, height: 210)
                            Capsule()
                                .fill(Color.white.opacity(0.85))
                                .frame(width: 176, height: 2.5)
                                .offset(y: scanBeamOffset)
                        }

                        // Prompt + controls overlay
                        VStack {
                            Spacer()
                            HStack(spacing: 12) {
                                Button {
                                    torchOn.toggle()
                                } label: {
                                    Label(torchOn ? "Flash On" : "Flash", systemImage: torchOn ? "flashlight.on.fill" : "flashlight.off.fill")
                                        .font(.caption.weight(.semibold))
                                        .foregroundStyle(.white)
                                        .padding(.horizontal, 14)
                                        .padding(.vertical, 9)
                                        .background(Capsule().fill(.ultraThinMaterial.opacity(0.85)))
                                }

                                PhotosPicker(selection: $photoItem, matching: .images) {
                                    Label("Scan Photo", systemImage: "photo.fill")
                                        .font(.caption.weight(.semibold))
                                        .foregroundStyle(.white)
                                        .padding(.horizontal, 14)
                                        .padding(.vertical, 9)
                                        .background(Capsule().fill(.ultraThinMaterial.opacity(0.85)))
                                }
                            }
                            .padding(.bottom, 16)
                        }
                    }
                    .frame(height: 360)
                    .padding(.horizontal, 16)
                    .onAppear {
                        withAnimation(.easeInOut(duration: 1.8).repeatForever(autoreverses: true)) {
                            scanBeamOffset = 90
                        }
                    }
                    .onChange(of: photoItem) { newItem in
                        guard let newItem else { return }
                        Task {
                            if let data = try? await newItem.loadTransferable(type: Data.self),
                               let uiImage = UIImage(data: data) {
                                detectQrFromImage(uiImage)
                            }
                        }
                    }

                    Text(store.copy.scanPrompt)
                        .font(.footnote)
                        .foregroundStyle(.secondary)

                    // Scan history list
                    VStack(alignment: .leading, spacing: 10) {
                        HStack {
                            Text("Scan History")
                                .font(.headline)
                            Spacer()
                            if !store.scanHistory.isEmpty {
                                Button(store.copy.clearAll, role: .destructive) {
                                    store.clearScanHistory()
                                }
                                .font(.caption.weight(.semibold))
                            }
                        }

                        if store.scanHistory.isEmpty {
                            Text("Scanned QR codes will appear here.")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                                .frame(maxWidth: .infinity, alignment: .center)
                                .padding(.vertical, 20)
                                .background(RoundedRectangle(cornerRadius: 18).fill(Color(.secondarySystemGroupedBackground)))
                        } else {
                            ForEach(store.scanHistory) { record in
                                VStack(alignment: .leading, spacing: 8) {
                                    Text(record.value)
                                        .font(.subheadline.weight(.medium))
                                        .lineLimit(2)
                                    HStack(spacing: 8) {
                                        Button("Create QR") {
                                            store.createQrFromScan(record.value)
                                        }
                                        .font(.caption.weight(.semibold))
                                        .buttonStyle(.borderedProminent)
                                        .controlSize(.small)

                                        Button("Copy") {
                                            UIPasteboard.general.string = record.value
                                            store.showToast("Copied")
                                        }
                                        .font(.caption.weight(.semibold))
                                        .buttonStyle(.bordered)
                                        .controlSize(.small)

                                        Spacer()

                                        Button(role: .destructive) {
                                            store.deleteScan(record.id)
                                        } label: {
                                            Image(systemName: "trash")
                                                .font(.caption)
                                                .foregroundStyle(.red)
                                        }
                                    }
                                }
                                .padding(14)
                                .background(RoundedRectangle(cornerRadius: 18).fill(Color(.secondarySystemGroupedBackground)))
                            }
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 24)
                }
                .padding(.top, 8)
            }
            .background(store.appearance == .amoled ? Color.black : Color(.systemGroupedBackground))
            .navigationTitle(store.copy.scan)
        }
    }

    private func detectQrFromImage(_ image: UIImage) {
        guard let cgImage = image.cgImage else {
            store.showToast("Could not read photo")
            return
        }
        let request = VNDetectBarcodesRequest { req, _ in
            let results = (req.results as? [VNBarcodeObservation]) ?? []
            if let payload = results.first?.payloadStringValue, !payload.isEmpty {
                Task { @MainActor in
                    store.addScan(value: payload)
                }
            } else {
                Task { @MainActor in
                    store.showToast("No QR code found in photo")
                }
            }
        }
        let handler = VNImageRequestHandler(cgImage: cgImage, options: [:])
        DispatchQueue.global(qos: .userInitiated).async {
            try? handler.perform([request])
        }
    }
}

private struct ScannerBracketsShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        let len = min(rect.width, rect.height) * 0.22
        p.move(to: CGPoint(x: rect.minX, y: rect.minY + len))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.minX + len, y: rect.minY))
        p.move(to: CGPoint(x: rect.maxX - len, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.minY + len))
        p.move(to: CGPoint(x: rect.maxX, y: rect.maxY - len))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.maxX - len, y: rect.maxY))
        p.move(to: CGPoint(x: rect.minX + len, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.maxY))
        p.addLine(to: CGPoint(x: rect.minX, y: rect.maxY - len))
        return p
    }
}

struct CameraQrPreview: UIViewControllerRepresentable {
    var torchOn: Bool
    var onDetect: (String) -> Void

    func makeUIViewController(context: Context) -> CameraScannerVC {
        let vc = CameraScannerVC()
        vc.onDetect = onDetect
        return vc
    }

    func updateUIViewController(_ uiViewController: CameraScannerVC, context: Context) {
        uiViewController.setTorch(on: torchOn)
    }
}

final class CameraScannerVC: UIViewController, AVCaptureMetadataOutputObjectsDelegate {
    var onDetect: ((String) -> Void)?
    private let session = AVCaptureSession()
    private var previewLayer: AVCaptureVideoPreviewLayer?
    private var lastDetectedValue: String?
    private var lastDetectedTime: Date = .distantPast

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .black
        configureCamera()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        previewLayer?.frame = view.bounds
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            if self?.session.isRunning == false {
                self?.session.startRunning()
            }
        }
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            if self?.session.isRunning == true {
                self?.session.stopRunning()
            }
        }
    }

    private func configureCamera() {
        guard let device = AVCaptureDevice.default(for: .video),
              let input = try? AVCaptureDeviceInput(device: device),
              session.canAddInput(input) else {
            showFallbackLabel("Camera unavailable on this device.\nUse Scan Photo below.")
            return
        }
        session.addInput(input)

        let output = AVCaptureMetadataOutput()
        if session.canAddOutput(output) {
            session.addOutput(output)
            output.setMetadataObjectsDelegate(self, queue: .main)
            output.metadataObjectTypes = [.qr, .ean13, .ean8, .code128]
        }

        let layer = AVCaptureVideoPreviewLayer(session: session)
        layer.videoGravity = .resizeAspectFill
        layer.frame = view.bounds
        view.layer.addSublayer(layer)
        previewLayer = layer
    }

    func setTorch(on: Bool) {
        guard let device = AVCaptureDevice.default(for: .video), device.hasTorch else { return }
        try? device.lockForConfiguration()
        device.torchMode = on ? .on : .off
        device.unlockForConfiguration()
    }

    func metadataOutput(_ output: AVCaptureMetadataOutput, didOutput metadataObjects: [AVMetadataObject], from connection: AVCaptureConnection) {
        guard let obj = metadataObjects.first as? AVMetadataMachineReadableCodeObject,
              let value = obj.stringValue, !value.isEmpty else { return }
        let now = Date()
        if value == lastDetectedValue && now.timeIntervalSince(lastDetectedTime) < 2.5 { return }
        lastDetectedValue = value
        lastDetectedTime = now
        UINotificationFeedbackGenerator().notificationOccurred(.success)
        onDetect?(value)
    }

    private func showFallbackLabel(_ text: String) {
        let label = UILabel()
        label.text = text
        label.textColor = .white
        label.numberOfLines = 0
        label.textAlignment = .center
        label.font = .preferredFont(forTextStyle: .footnote)
        label.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(label)
        NSLayoutConstraint.activate([
            label.centerXAnchor.constraint(equalTo: view.centerXAnchor),
            label.centerYAnchor.constraint(equalTo: view.centerYAnchor),
            label.leadingAnchor.constraint(greaterThanOrEqualTo: view.leadingAnchor, constant: 24),
            label.trailingAnchor.constraint(lessThanOrEqualTo: view.trailingAnchor, constant: -24)
        ])
    }
}
