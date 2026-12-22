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
    @State private var drift = false
    @ViewBuilder let content: () -> Content

    var body: some View {
        ZStack {
            LinearGradient(
                colors: colorScheme == .dark
                    ? [
                        Color(red: 7/255, green: 11/255, blue: 20/255),
                        Color(red: 12/255, green: 19/255, blue: 34/255),
                        Color(red: 15/255, green: 24/255, blue: 42/255)
                    ]
                    : [
                        Color(red: 238/255, green: 244/255, blue: 252/255),
                        Color(red: 246/255, green: 248/255, blue: 252/255),
                        Color(red: 241/255, green: 245/255, blue: 251/255)
                    ],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            .ignoresSafeArea()

            // Ambient slowly breathing azure orb
            Circle()
                .fill(
                    colorScheme == .dark
                        ? Color(red: 14/255, green: 165/255, blue: 233/255).opacity(0.22)
                        : Color(red: 125/255, green: 211/255, blue: 252/255).opacity(0.38)
                )
                .frame(width: 320, height: 320)
                .blur(radius: 64)
                .offset(x: drift ? 115 : 145, y: drift ? -235 : -275)
                .scaleEffect(drift ? 1.08 : 0.96)
                .ignoresSafeArea()

            // Ambient slowly breathing indigo orb
            Circle()
                .fill(
                    colorScheme == .dark
                        ? Color(red: 99/255, green: 102/255, blue: 241/255).opacity(0.18)
                        : Color(red: 199/255, green: 210/255, blue: 254/255).opacity(0.34)
                )
                .frame(width: 290, height: 290)
                .blur(radius: 60)
                .offset(x: drift ? -115 : -150, y: drift ? 215 : 255)
                .scaleEffect(drift ? 0.95 : 1.06)
                .ignoresSafeArea()

            content()
        }
        .onAppear {
            withAnimation(.easeInOut(duration: 9.0).repeatForever(autoreverses: true)) {
                drift = true
            }
        }
    }
}

struct GlassCard<Content: View>: View {
    @Environment(\.colorScheme) private var colorScheme
    var cornerRadius: CGFloat = 22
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
                                ? [Color.white.opacity(0.24), Color.white.opacity(0.08), Color.white.opacity(0.03)]
                                : [.white.opacity(0.96), Color.white.opacity(0.55), Color.gray.opacity(0.16)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: 1
                    )
            )
            .shadow(color: Color.black.opacity(colorScheme == .dark ? 0.30 : 0.055), radius: 16, x: 0, y: 8)
            .shadow(color: Color.black.opacity(colorScheme == .dark ? 0.14 : 0.025), radius: 3, x: 0, y: 1)
    }
}

struct PriorityBadge: View {
    let priority: String
    @State private var pulse = false

    private var style: (bg: Color, fg: Color, shouldPulse: Bool) {
        switch priority {
        case "Yüksek":
            return (DermaColors.danger.opacity(0.14), DermaColors.danger, true)
        case "Orta":
            return (DermaColors.warning.opacity(0.15), DermaColors.warning, false)
        default:
            return (DermaColors.success.opacity(0.14), DermaColors.success, false)
        }
    }

    var body: some View {
        HStack(spacing: 5) {
            Circle()
                .fill(style.fg)
                .frame(width: 6, height: 6)
                .scaleEffect(style.shouldPulse && pulse ? 1.35 : 1.0)
                .opacity(style.shouldPulse && pulse ? 0.55 : 1.0)
            Text(priority)
                .font(.caption.weight(.semibold))
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 5)
        .background(style.bg, in: Capsule())
        .overlay(Capsule().strokeBorder(style.fg.opacity(0.22), lineWidth: 0.75))
        .foregroundStyle(style.fg)
        .onAppear {
            if style.shouldPulse {
                withAnimation(.easeInOut(duration: 1.4).repeatForever(autoreverses: true)) {
                    pulse = true
                }
            }
        }
    }
}

// MARK: - Motion & Micro-Interaction Primitives

struct DermaSpringButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.965 : 1.0)
            .opacity(configuration.isPressed ? 0.92 : 1.0)
            .animation(.spring(response: 0.28, dampingFraction: 0.68), value: configuration.isPressed)
            .onChange(of: configuration.isPressed) { _, pressed in
                if pressed { DermaHaptics.light() }
            }
    }
}

struct DermaAppearModifier: ViewModifier {
    let delay: Double
    @State private var shown = false

    func body(content: Content) -> some View {
        content
            .opacity(shown ? 1 : 0)
            .offset(y: shown ? 0 : 14)
            .scaleEffect(shown ? 1 : 0.985)
            .onAppear {
                withAnimation(.spring(response: 0.52, dampingFraction: 0.84).delay(delay)) {
                    shown = true
                }
            }
    }
}

struct DermaShimmerModifier: ViewModifier {
    @State private var phase: CGFloat = -1

    func body(content: Content) -> some View {
        content
            .overlay(
                GeometryReader { geo in
                    LinearGradient(
                        colors: [.clear, Color.white.opacity(0.28), .clear],
                        startPoint: .leading,
                        endPoint: .trailing
                    )
                    .frame(width: geo.size.width * 0.7)
                    .offset(x: phase * geo.size.width * 1.4)
                }
                .allowsHitTesting(false)
            )
            .clipped()
            .onAppear {
                withAnimation(.linear(duration: 1.8).repeatForever(autoreverses: false)) {
                    phase = 1.2
                }
            }
    }
}

extension View {
    func dermaAppear(delay: Double = 0) -> some View {
        modifier(DermaAppearModifier(delay: delay))
    }

    func dermaShimmer() -> some View {
        modifier(DermaShimmerModifier())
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


// MARK: - Unified Split-Hero & Overlapping Bottom Sheet Design System

struct DermaHeroSheetScaffold<SheetContent: View, TrailingAction: View>: View {
    @Environment(\.colorScheme) private var colorScheme
    let title: String
    let subtitle: String
    var badgeText: String = "19 Sınıf • v5 AI"
    var onBack: (() -> Void)? = nil
    @ViewBuilder var trailingAction: () -> TrailingAction
    @ViewBuilder var sheetContent: () -> SheetContent

    @State private var sheetAppeared = false
    @State private var heroFloat = false
    @State private var orbDrift = false

    private var sheetBackground: Color {
        colorScheme == .dark
            ? Color(red: 15/255, green: 23/255, blue: 42/255)
            : .white
    }

    var body: some View {
        ZStack(alignment: .top) {
            // Animated Royal Blue / Navy Hero Background
            ZStack {
                LinearGradient(
                    colors: colorScheme == .dark
                        ? [
                            Color(red: 5/255, green: 18/255, blue: 42/255),
                            Color(red: 9/255, green: 42/255, blue: 88/255),
                            Color(red: 12/255, green: 74/255, blue: 110/255)
                        ]
                        : [
                            Color(red: 2/255, green: 84/255, blue: 170/255),
                            Color(red: 2/255, green: 132/255, blue: 199/255),
                            Color(red: 14/255, green: 165/255, blue: 233/255)
                        ],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )

                Circle()
                    .fill(Color.white.opacity(colorScheme == .dark ? 0.06 : 0.12))
                    .frame(width: 240, height: 240)
                    .offset(x: orbDrift ? 120 : 88, y: orbDrift ? -290 : -260)

                Circle()
                    .stroke(Color.white.opacity(0.14), lineWidth: 1.5)
                    .frame(width: 170, height: 170)
                    .offset(x: orbDrift ? 135 : 112, y: orbDrift ? -190 : -215)

                Circle()
                    .fill(Color(red: 56/255, green: 189/255, blue: 248/255).opacity(0.18))
                    .frame(width: 160, height: 160)
                    .blur(radius: 28)
                    .offset(x: orbDrift ? -110 : -85, y: orbDrift ? -240 : -205)

                VStack {
                    Spacer()
                    sheetBackground.frame(height: 220)
                }
            }
            .ignoresSafeArea()

            ScrollView(showsIndicators: false) {
                VStack(spacing: 0) {
                    // Top Hero Header
                    VStack(alignment: .leading, spacing: 14) {
                        HStack(spacing: 12) {
                            if let onBack {
                                Button(action: onBack) {
                                    Image(systemName: "chevron.left")
                                        .font(.system(size: 15, weight: .bold))
                                        .foregroundStyle(.white)
                                        .frame(width: 38, height: 38)
                                        .background(Color.white.opacity(0.18), in: Circle())
                                }
                                .buttonStyle(DermaSpringButtonStyle())
                            } else {
                                Image("DermaIzLogo")
                                    .resizable()
                                    .scaledToFill()
                                    .frame(width: 44, height: 44)
                                    .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                                            .strokeBorder(Color.white.opacity(0.45), lineWidth: 1)
                                    )
                                    .shadow(color: .black.opacity(0.20), radius: 10, y: 5)
                                    .offset(y: heroFloat ? -2.5 : 2.5)
                            }

                            VStack(alignment: .leading, spacing: 1) {
                                Text("Dermaİz")
                                    .font(.system(size: 20, weight: .bold))
                                    .tracking(-0.3)
                                    .foregroundStyle(.white)
                                Text(badgeText)
                                    .font(.caption2.weight(.medium))
                                    .foregroundStyle(.white.opacity(0.82))
                            }

                            Spacer()

                            trailingAction()
                        }

                        VStack(alignment: .leading, spacing: 6) {
                            Text(title)
                                .font(.system(size: 25, weight: .bold))
                                .tracking(-0.4)
                                .foregroundStyle(.white)
                            Text(subtitle)
                                .font(.subheadline)
                                .foregroundStyle(.white.opacity(0.85))
                        }
                    }
                    .padding(.horizontal, 24)
                    .padding(.top, 14)
                    .padding(.bottom, 24)
                    .frame(maxWidth: .infinity, alignment: .leading)

                    // Overlapping Rounded Bottom Sheet
                    VStack(spacing: 16) {
                        sheetContent()
                    }
                    .padding(.horizontal, 22)
                    .padding(.top, 24)
                    .padding(.bottom, 36)
                    .frame(maxWidth: .infinity)
                    .background(
                        sheetBackground,
                        in: UnevenRoundedRectangle(
                            topLeadingRadius: 34,
                            bottomLeadingRadius: 0,
                            bottomTrailingRadius: 0,
                            topTrailingRadius: 34,
                            style: .continuous
                        )
                    )
                    .shadow(color: Color.black.opacity(colorScheme == .dark ? 0.35 : 0.10), radius: 24, y: -6)
                    .offset(y: sheetAppeared ? 0 : 42)
                    .opacity(sheetAppeared ? 1 : 0)
                }
                .frame(minHeight: UIScreen.main.bounds.height - 60, alignment: .top)
            }
            .scrollDismissesKeyboard(.interactively)
            .ignoresSafeArea(edges: .bottom)
        }
        .onAppear {
            withAnimation(.spring(response: 0.58, dampingFraction: 0.84)) {
                sheetAppeared = true
            }
            withAnimation(.easeInOut(duration: 3.4).repeatForever(autoreverses: true)) {
                heroFloat = true
            }
            withAnimation(.easeInOut(duration: 7.0).repeatForever(autoreverses: true)) {
                orbDrift = true
            }
        }
    }
}

struct DermaGradientPillButton: View {
    let title: String
    var isLoading: Bool = false
    var showArrow: Bool = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                if isLoading {
                    ProgressView().tint(.white)
                } else {
                    Text(title)
                        .font(.headline.weight(.semibold))
                    if showArrow {
                        Image(systemName: "arrow.right")
                            .font(.subheadline.weight(.bold))
                    }
                }
            }
            .frame(maxWidth: .infinity)
            .frame(height: 54)
            .background(
                LinearGradient(
                    colors: [
                        Color(red: 14/255, green: 165/255, blue: 233/255),
                        Color(red: 2/255, green: 112/255, blue: 204/255)
                    ],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                ),
                in: RoundedRectangle(cornerRadius: 27, style: .continuous)
            )
            .shadow(color: Color(red: 2/255, green: 132/255, blue: 199/255).opacity(0.35), radius: 14, y: 7)
            .foregroundStyle(.white)
        }
        .buttonStyle(DermaSpringButtonStyle())
        .disabled(isLoading)
    }
}


// MARK: - Before / After Interactive Comparison Slider

struct DermaBeforeAfterSlider: View {
    let beforeUrl: String
    let afterUrl: String
    var beforeLabel: String = "Önceki"
    var afterLabel: String = "Güncel"

    @State private var splitRatio: CGFloat = 0.5

    var body: some View {
        VStack(spacing: 8) {
            GeometryReader { geo in
                let width = geo.size.width
                let splitX = max(0, min(width, width * splitRatio))

                ZStack(alignment: .leading) {
                    // After (base layer)
                    AsyncImage(url: URL(string: afterUrl)) { phase in
                        if let img = phase.image {
                            img.resizable().scaledToFill()
                        } else {
                            Color.gray.opacity(0.14)
                        }
                    }
                    .frame(width: width, height: geo.size.height)
                    .clipped()

                    // Before (clipped left layer)
                    AsyncImage(url: URL(string: beforeUrl)) { phase in
                        if let img = phase.image {
                            img.resizable().scaledToFill()
                        } else {
                            Color.gray.opacity(0.22)
                        }
                    }
                    .frame(width: width, height: geo.size.height)
                    .clipped()
                    .mask(alignment: .leading) {
                        Rectangle().frame(width: splitX, height: geo.size.height)
                    }

                    // Divider line + draggable handle
                    Rectangle()
                        .fill(Color.white)
                        .frame(width: 2.5, height: geo.size.height)
                        .shadow(color: .black.opacity(0.35), radius: 3)
                        .offset(x: splitX - 1.25)

                    Circle()
                        .fill(Color.white)
                        .frame(width: 32, height: 32)
                        .shadow(color: .black.opacity(0.28), radius: 5, y: 2)
                        .overlay(
                            Image(systemName: "arrow.left.and.right")
                                .font(.system(size: 12, weight: .bold))
                                .foregroundStyle(DermaColors.secondaryAzure)
                        )
                        .offset(x: splitX - 16)

                    // Labels
                    HStack {
                        Text(beforeLabel)
                            .font(.caption2.weight(.bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .background(Color.black.opacity(0.55), in: Capsule())
                        Spacer()
                        Text(afterLabel)
                            .font(.caption2.weight(.bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .background(DermaColors.secondaryAzure.opacity(0.85), in: Capsule())
                    }
                    .padding(10)
                    .frame(maxHeight: .infinity, alignment: .top)
                }
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .contentShape(Rectangle())
                .gesture(
                    DragGesture(minimumDistance: 0)
                        .onChanged { value in
                            splitRatio = max(0.05, min(0.95, value.location.x / max(width, 1)))
                        }
                )
            }
            .frame(height: 200)

            Text("Farkı görmek için çizgiyi sağa veya sola kaydırın")
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
    }
}
