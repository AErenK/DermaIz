import SwiftUI
import PhotosUI
import UserNotifications
import Shared

// MARK: - iOS Liquid Glass Design System

enum DermaColors {
    static let primaryNavy = Color(UIColor { traits in
        traits.userInterfaceStyle == .dark
            ? UIColor(red: 241/255, green: 245/255, blue: 249/255, alpha: 1)
            : UIColor(red: 15/255, green: 23/255, blue: 42/255, alpha: 1)
    })
    static let buttonBg = Color(UIColor { traits in
        traits.userInterfaceStyle == .dark
            ? UIColor(red: 2/255, green: 132/255, blue: 199/255, alpha: 1)
            : UIColor(red: 15/255, green: 23/255, blue: 42/255, alpha: 1)
    })
    static let secondaryAzure = Color(UIColor { traits in
        traits.userInterfaceStyle == .dark
            ? UIColor(red: 56/255, green: 189/255, blue: 248/255, alpha: 1)
            : UIColor(red: 2/255, green: 132/255, blue: 199/255, alpha: 1)
    })
    static let success = Color(red: 34/255, green: 197/255, blue: 94/255)
    static let warning = Color(red: 245/255, green: 158/255, blue: 11/255)
    static let danger = Color(red: 239/255, green: 68/255, blue: 68/255)
}

struct DermaBackdrop<Content: View>: View {
    @Environment(\.colorScheme) private var colorScheme
    @ViewBuilder let content: () -> Content

    var body: some View {
        ZStack {
            LinearGradient(
                colors: colorScheme == .dark
                    ? [
                        Color(red: 9/255, green: 15/255, blue: 26/255),
                        Color(red: 15/255, green: 23/255, blue: 42/255),
                        Color(red: 17/255, green: 28/255, blue: 46/255)
                    ]
                    : [
                        Color(red: 234/255, green: 242/255, blue: 252/255),
                        Color(red: 244/255, green: 247/255, blue: 251/255),
                        Color(red: 239/255, green: 244/255, blue: 250/255)
                    ],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            Circle()
                .fill(
                    colorScheme == .dark
                        ? Color(red: 2/255, green: 132/255, blue: 199/255).opacity(0.20)
                        : Color(red: 186/255, green: 230/255, blue: 253/255).opacity(0.42)
                )
                .frame(width: 280, height: 280)
                .blur(radius: 45)
                .offset(x: 130, y: -260)
                .ignoresSafeArea()

            Circle()
                .fill(
                    colorScheme == .dark
                        ? Color(red: 99/255, green: 102/255, blue: 241/255).opacity(0.16)
                        : Color(red: 199/255, green: 210/255, blue: 254/255).opacity(0.32)
                )
                .frame(width: 260, height: 260)
                .blur(radius: 45)
                .offset(x: -140, y: 240)
                .ignoresSafeArea()

            content()
        }
    }
}

struct GlassCard<Content: View>: View {
    @Environment(\.colorScheme) private var colorScheme
    var cornerRadius: CGFloat = 20
    @ViewBuilder let content: () -> Content

    var body: some View {
        content()
            .padding(16)
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(
                        LinearGradient(
                            colors: colorScheme == .dark
                                ? [Color.white.opacity(0.22), Color.white.opacity(0.06)]
                                : [.white.opacity(0.9), Color.gray.opacity(0.22)],
                            startPoint: .top,
                            endPoint: .bottom
                        ),
                        lineWidth: 1
                    )
            )
            .shadow(color: Color.black.opacity(colorScheme == .dark ? 0.25 : 0.05), radius: 10, x: 0, y: 4)
    }
}

struct PriorityBadge: View {
    let priority: String

    private var style: (bg: Color, fg: Color) {
        switch priority {
        case "Yüksek":
            return (DermaColors.danger.opacity(0.14), DermaColors.danger)
        case "Orta":
            return (DermaColors.warning.opacity(0.15), DermaColors.warning)
        default:
            return (DermaColors.success.opacity(0.14), DermaColors.success)
        }
    }

    var body: some View {
        Text(priority)
            .font(.caption.weight(.bold))
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .background(style.bg, in: Capsule())
            .foregroundStyle(style.fg)
    }
}

struct CityPickerSheet: View {
    @Binding var selectedCity: String
    @Environment(\.dismiss) private var dismiss
    @State private var searchText = ""

    private var cities: [String] {
        let all = IosDermaBridge.shared.getTurkishCities()
        let q = searchText.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if q.isEmpty { return all }
        return all.filter { $0.lowercased().contains(q) }
    }

    var body: some View {
        NavigationStack {
            List(cities, id: \.self) { city in
                Button {
                    selectedCity = city
                    dismiss()
                } label: {
                    HStack {
                        Text(city)
                            .foregroundStyle(.primary)
                        Spacer()
                        if city == selectedCity {
                            Image(systemName: "checkmark.circle.fill")
                                .foregroundStyle(DermaColors.secondaryAzure)
                        }
                    }
                }
            }
            .searchable(text: $searchText, prompt: "Şehir ara...")
            .navigationTitle("Şehir Seçin")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Kapat") { dismiss() }
                }
            }
        }
    }
}

struct CameraImagePicker: UIViewControllerRepresentable {
    var onPicked: (UIImage?) -> Void
    @Environment(\.dismiss) private var dismiss

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        let useCamera = UIImagePickerController.isSourceTypeAvailable(.camera)
        picker.sourceType = useCamera ? .camera : .photoLibrary
        picker.delegate = context.coordinator
        if useCamera {
            picker.cameraOverlayView = makeLesionReticleOverlay()
        }
        return picker
    }

    private func makeLesionReticleOverlay() -> UIView {
        let bounds = UIScreen.main.bounds
        let container = UIView(frame: bounds)
        container.isUserInteractionEnabled = false
        container.backgroundColor = .clear

        let ringDiameter: CGFloat = min(bounds.width, bounds.height) * 0.56
        let ringFrame = CGRect(x: (bounds.width - ringDiameter) / 2, y: (bounds.height - ringDiameter) / 2 - 20, width: ringDiameter, height: ringDiameter)
        let ringLayer = CAShapeLayer()
        ringLayer.path = UIBezierPath(ovalIn: ringFrame).cgPath
        ringLayer.fillColor = UIColor.clear.cgColor
        ringLayer.strokeColor = UIColor(red: 56/255, green: 189/255, blue: 248/255, alpha: 0.92).cgColor
        ringLayer.lineWidth = 2.5
        ringLayer.lineDashPattern = [8, 6]
        container.layer.addSublayer(ringLayer)

        let label = UILabel()
        label.text = "  Lezyonu daire içine alın • 10–15 cm  "
        label.font = .systemFont(ofSize: 13, weight: .semibold)
        label.textColor = .white
        label.backgroundColor = UIColor.black.withAlphaComponent(0.62)
        label.layer.cornerRadius = 14
        label.layer.masksToBounds = true
        label.textAlignment = .center
        label.sizeToFit()
        label.frame = CGRect(x: (bounds.width - label.frame.width - 12) / 2, y: ringFrame.minY - 40, width: label.frame.width + 12, height: 28)
        container.addSubview(label)
        return container
    }

    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}

    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        let parent: CameraImagePicker
        init(_ parent: CameraImagePicker) { self.parent = parent }

        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            let image = info[.originalImage] as? UIImage
            parent.onPicked(image)
            parent.dismiss()
        }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            parent.onPicked(nil)
            parent.dismiss()
        }
    }
}

extension UIImage {
    func dermaUploadData(maxDimension: CGFloat = 1024, quality: CGFloat = 0.72) -> Data? {
        let longest = max(size.width, size.height)
        let targetImage: UIImage
        if longest > maxDimension && longest > 0 {
            let scale = maxDimension / longest
            let newSize = CGSize(width: size.width * scale, height: size.height * scale)
            let renderer = UIGraphicsImageRenderer(size: newSize)
            targetImage = renderer.image { _ in
                self.draw(in: CGRect(origin: .zero, size: newSize))
            }
        } else {
            targetImage = self
        }
        return targetImage.jpegData(compressionQuality: quality)
    }
}

enum DermaHaptics {
    static func light() {
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
    }

    static func success() {
        UINotificationFeedbackGenerator().notificationOccurred(.success)
    }

    static func error() {
        UINotificationFeedbackGenerator().notificationOccurred(.error)
    }
}

struct CropImageWrapper: Identifiable {
    let id = UUID()
    let image: UIImage
}

struct ImageCropSheet: View {
    let image: UIImage
    let onCropped: (UIImage) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var scale: CGFloat = 1.0
    @State private var lastScale: CGFloat = 1.0
    @State private var offset: CGSize = .zero
    @State private var lastOffset: CGSize = .zero

    var body: some View {
        NavigationStack {
            GeometryReader { geo in
                let cropSize = min(geo.size.width - 40, 320)
                ZStack {
                    Color.black.ignoresSafeArea()

                    Image(uiImage: image)
                        .resizable()
                        .scaledToFill()
                        .frame(width: cropSize, height: cropSize)
                        .scaleEffect(scale)
                        .offset(offset)
                        .frame(width: cropSize, height: cropSize)
                        .clipped()
                        .overlay(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(DermaColors.secondaryAzure, lineWidth: 2.5)
                        )
                        .contentShape(Rectangle())
                        .gesture(
                            SimultaneousGesture(
                                DragGesture()
                                    .onChanged { val in
                                        offset = CGSize(
                                            width: lastOffset.width + val.translation.width,
                                            height: lastOffset.height + val.translation.height
                                        )
                                    }
                                    .onEnded { _ in lastOffset = offset },
                                MagnificationGesture()
                                    .onChanged { val in
                                        scale = max(1.0, min(5.0, lastScale * val))
                                    }
                                    .onEnded { _ in lastScale = scale }
                            )
                        )

                    VStack {
                        Text("Lezyonu karenin içine yakınlaştırın")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 14)
                            .padding(.vertical, 8)
                            .background(.ultraThinMaterial, in: Capsule())
                            .padding(.top, 16)
                        Spacer()
                        HStack(spacing: 12) {
                            Button("Sıfırla") {
                                withAnimation {
                                    scale = 1.0
                                    lastScale = 1.0
                                    offset = .zero
                                    lastOffset = .zero
                                }
                            }
                            .frame(maxWidth: .infinity)
                            .frame(height: 46)
                            .background(Color.white.opacity(0.16), in: RoundedRectangle(cornerRadius: 12))
                            .foregroundStyle(.white)

                            Button("Kırp ve Kullan") {
                                DermaHaptics.light()
                                let cropped = renderCroppedImage(cropSize: cropSize)
                                onCropped(cropped)
                                dismiss()
                            }
                            .font(.headline)
                            .frame(maxWidth: .infinity)
                            .frame(height: 46)
                            .background(DermaColors.secondaryAzure, in: RoundedRectangle(cornerRadius: 12))
                            .foregroundStyle(.white)
                        }
                        .padding(20)
                    }
                }
                .frame(width: geo.size.width, height: geo.size.height)
            }
            .navigationTitle("Lezyonu Odakla")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarColorScheme(.dark, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("İptal") { dismiss() }
                        .foregroundStyle(.white)
                }
            }
        }
    }

    private func renderCroppedImage(cropSize: CGFloat) -> UIImage {
        let outputSide: CGFloat = 1024
        let ratio = outputSide / cropSize
        let imgSize = image.size
        let fillScale = max(cropSize / imgSize.width, cropSize / imgSize.height)
        let drawWidth = imgSize.width * fillScale * scale * ratio
        let drawHeight = imgSize.height * fillScale * scale * ratio
        let drawX = (outputSide - drawWidth) / 2.0 + offset.width * ratio
        let drawY = (outputSide - drawHeight) / 2.0 + offset.height * ratio

        let renderer = UIGraphicsImageRenderer(size: CGSize(width: outputSide, height: outputSide))
        return renderer.image { _ in
            image.draw(in: CGRect(x: drawX, y: drawY, width: drawWidth, height: drawHeight))
        }
    }
}

enum DermaPdfExporter {
    static func createSummaryPdf(
        title: String,
        bodyLocation: String,
        duration: String,
        priority: String,
        statusText: String,
        explanation: String,
        doctorName: String,
        doctorNotes: String
    ) -> URL? {
        let pageRect = CGRect(x: 0, y: 0, width: 595.2, height: 841.8)
        let renderer = UIGraphicsPDFRenderer(bounds: pageRect)
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("DermaIz_On_Degerlendirme.pdf")

        let lines = [
            ("Dermaİz Klinik Ön Değerlendirme Özeti", UIFont.boldSystemFont(ofSize: 20), UIColor(red: 15/255, green: 23/255, blue: 42/255, alpha: 1)),
            ("Oluşturma Tarihi: \(DateFormatter.localizedString(from: Date(), dateStyle: .medium, timeStyle: .short))", UIFont.systemFont(ofSize: 11), UIColor.darkGray),
            ("Ön Değerlendirme: \(title)", UIFont.boldSystemFont(ofSize: 14), UIColor(red: 2/255, green: 132/255, blue: 199/255, alpha: 1)),
            ("Triyaj Önceliği: \(priority)  |  Durum: \(statusText)", UIFont.boldSystemFont(ofSize: 12), UIColor.black),
            ("Vücut Bölgesi: \(bodyLocation.isEmpty ? "-" : bodyLocation)  |  Süre: \(duration)", UIFont.systemFont(ofSize: 12), UIColor.black),
            ("Atanan Hekim: \(doctorName.isEmpty ? "Genel Triyaj Havuzu" : doctorName)", UIFont.systemFont(ofSize: 12), UIColor.black),
            ("Açıklama:\n\(explanation)", UIFont.systemFont(ofSize: 12), UIColor.darkGray),
            ("Hekim Notu:\n\(doctorNotes.isEmpty ? "Henüz hekim notu eklenmedi." : doctorNotes)", UIFont.systemFont(ofSize: 12), UIColor.black),
            ("Yasal & Klinik Uyarı: Bu belge bir teletriyaj ve ön değerlendirme destek çıktısıdır; kesin tıbbi tanı yerine geçmez.", UIFont.italicSystemFont(ofSize: 10), UIColor.gray)
        ]

        do {
            try renderer.writePDF(to: url) { ctx in
                ctx.beginPage()
                var y: CGFloat = 48
                for (text, font, color) in lines {
                    let attrs: [NSAttributedString.Key: Any] = [.font: font, .foregroundColor: color]
                    let maxRect = CGRect(x: 44, y: y, width: pageRect.width - 88, height: 220)
                    let bounding = (text as NSString).boundingRect(with: maxRect.size, options: [.usesLineFragmentOrigin, .usesFontLeading], attributes: attrs, context: nil)
                    (text as NSString).draw(in: CGRect(x: 44, y: y, width: pageRect.width - 88, height: bounding.height + 4), withAttributes: attrs)
                    y += bounding.height + 16
                }
            }
            return url
        } catch {
            return nil
        }
    }
}

enum DermaReminderScheduler {
    static func scheduleFollowUpReminder(days: Int = 14, completion: @escaping (Bool) -> Void) {
        let center = UNUserNotificationCenter.current()
        center.requestAuthorization(options: [.alert, .sound, .badge]) { granted, _ in
            guard granted else {
                DispatchQueue.main.async { completion(false) }
                return
            }
            let content = UNMutableNotificationContent()
            content.title = "Dermaİz Kontrol Zamanı"
            content.body = "Lezyonunuzda boyut, renk veya şekil değişimi olup olmadığını kontrol etmek için yeni bir fotoğraf yükleyebilirsiniz."
            content.sound = .default

            let trigger = UNTimeIntervalNotificationTrigger(timeInterval: TimeInterval(days * 86400), repeats: false)
            let req = UNNotificationRequest(identifier: "dermaiz_followup_\(UUID().uuidString)", content: content, trigger: trigger)
            center.add(req) { err in
                DispatchQueue.main.async { completion(err == nil) }
            }
        }
    }
}
