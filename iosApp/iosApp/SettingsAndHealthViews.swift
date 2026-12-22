import SwiftUI
import LocalAuthentication
import Shared

struct DermaSettingsView: View {
    @EnvironmentObject var appState: DermaAppState

    @State private var showPrivacySheet = false
    @State private var serverCheckStatus: String?
    @State private var isCheckingServer = false
    @State private var cacheClearedMessage: String?
    @State private var showDeleteConfirm = false
    @State private var deleteStatusMessage: String?
    @State private var isDeletingAccount = false
    @AppStorage("derma_biometric_lock_enabled") private var biometricLockEnabled = false
    @State private var biometricMessage: String?

    var body: some View {
        Form {
            Section {
                Picker("Tema Modu", selection: $appState.themeMode) {
                    ForEach(DermaThemeMode.allCases) { mode in
                        Text(mode.title).tag(mode)
                    }
                }
                .pickerStyle(.segmented)

                Toggle(isOn: $appState.settings.hapticsEnabled) {
                    Label("Dokunsal Geri Bildirim (Haptics)", systemImage: "iphone.radiowaves.left.and.right")
                }

                Toggle(isOn: Binding(
                    get: { biometricLockEnabled },
                    set: { newValue in
                        if newValue {
                            let ctx = LAContext()
                            var err: NSError?
                            if ctx.canEvaluatePolicy(.deviceOwnerAuthenticationWithBiometrics, error: &err) {
                                ctx.evaluatePolicy(.deviceOwnerAuthenticationWithBiometrics, localizedReason: "Dermaİz biyometrik kilidini etkinleştirmek için doğrulayın") { ok, _ in
                                    DispatchQueue.main.async {
                                        biometricLockEnabled = ok
                                        biometricMessage = ok ? "Face ID / Touch ID kilidi etkinleştirildi." : "Doğrulama iptal edildi."
                                    }
                                }
                            } else {
                                biometricLockEnabled = false
                                biometricMessage = "Bu cihazda biyometrik doğrulama kullanılamıyor."
                            }
                        } else {
                            biometricLockEnabled = false
                            biometricMessage = "Biyometrik kilit kapatıldı."
                        }
                    }
                )) {
                    Label("Biyometrik Kilit (Face ID / Touch ID)", systemImage: "faceid")
                }

                if let biometricMessage {
                    Text(biometricMessage)
                        .font(.caption)
                        .foregroundStyle(DermaColors.secondaryAzure)
                }
            } header: {
                Text("Görünüm & Deneyim")
            } footer: {
                Text("Sistem seçeneği iPhone'unuzun güncel Açık/Koyu modunu otomatik takip eder.")
            }

            if appState.session.role != "doctor" {
                Section {
                    Toggle(isOn: $appState.settings.autoCropOnPick) {
                        Label("Fotoğraf Seçiminde Otomatik Kırpma", systemImage: "crop")
                    }
                    Toggle(isOn: $appState.settings.showCaptureTips) {
                        Label("Net Çekim İpuçlarını Göster", systemImage: "sparkles")
                    }
                    Toggle(isOn: $appState.settings.highQualityUpload) {
                        Label("Yüksek Çözünürlüklü Yükleme", systemImage: "photo.badge.checkmark")
                    }
                    Toggle(isOn: $appState.settings.remindersEnabled) {
                        Label("Takip & Kontrol Hatırlatıcıları", systemImage: "bell.badge")
                    }
                } header: {
                    Text("Kamera & Analiz Tercihleri")
                } footer: {
                    Text("Otomatik kırpma, yapay zekânın arka plan yerine doğrudan lezyona odaklanmasını sağlar.")
                }
            }

            Section("Yapay Zekâ & Sunucu Altyapısı") {
                LabeledContent("Aktif Omurga", value: "ConvNeXt-Tiny (288×288 • Hibrit v5 • 19 Sınıf)")
                LabeledContent("Kalibrasyon", value: "Temp. Scaling (T=1.5) + TTA")
                LabeledContent("Açıklanabilirlik", value: "Grad-CAM Isı Haritası")
                LabeledContent("Kalite Filtresi", value: "OpenCV Bulanıklık & Işık")

                Button {
                    checkServerHealth()
                } label: {
                    HStack {
                        Label("AI Sunucu Bağlantısını Test Et", systemImage: "network")
                        Spacer()
                        if isCheckingServer {
                            ProgressView()
                        }
                    }
                }
                .disabled(isCheckingServer)

                if let serverCheckStatus {
                    Text(serverCheckStatus)
                        .font(.caption)
                        .foregroundStyle(serverCheckStatus.contains("Bağlantı başarılı") ? DermaColors.success : DermaColors.danger)
                }
            }

            Section("Gizlilik, KVKK & Veri") {
                Button {
                    showPrivacySheet = true
                } label: {
                    Label("KVKK & Akademik Bilgilendirme Metni", systemImage: "hand.raised.fill")
                }

                Button {
                    URLCache.shared.removeAllCachedResponses()
                    cacheClearedMessage = "Görsel önbelleği temizlendi."
                    if appState.settings.hapticsEnabled { DermaHaptics.light() }
                } label: {
                    Label("Görsel Önbelleğini Temizle", systemImage: "trash")
                        .foregroundStyle(DermaColors.primaryNavy)
                }

                if let cacheClearedMessage {
                    Text(cacheClearedMessage)
                        .font(.caption)
                        .foregroundStyle(DermaColors.success)
                }

                Button(role: .destructive) {
                    showDeleteConfirm = true
                } label: {
                    HStack {
                        Label("Hesabımı ve Tüm Verilerimi Kalıcı Sil", systemImage: "person.crop.circle.badge.xmark")
                        Spacer()
                        if isDeletingAccount { ProgressView() }
                    }
                }
                .disabled(isDeletingAccount)

                if let deleteStatusMessage {
                    Text(deleteStatusMessage)
                        .font(.caption)
                        .foregroundStyle(DermaColors.warning)
                }
            }

            Section("Uygulama Hakkında") {
                LabeledContent("Uygulama", value: "Dermaİz Teletriyaj")
                LabeledContent("Sürüm", value: "1.0.0 (Bitirme Prototipi)")
                LabeledContent("Klinik Sorumluluk", value: "Kesin tanı koymaz, ön triyaj sağlar")
            }

            Section {
                Button("Oturumu Kapat", role: .destructive) {
                    appState.signOut()
                }
            }
        }
        .navigationTitle("Ayarlar")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $showPrivacySheet) {
            PrivacyNoticeSheet()
        }
        .confirmationDialog(
            "Hesabı Kalıcı Olarak Sil",
            isPresented: $showDeleteConfirm,
            titleVisibility: .visible
        ) {
            Button("Hesabımı ve Tüm Verilerimi Sil", role: .destructive) {
                isDeletingAccount = true
                deleteStatusMessage = nil
                appState.deleteAccountAndData { err in
                    isDeletingAccount = false
                    if let err {
                        deleteStatusMessage = err
                        if appState.settings.hapticsEnabled { DermaHaptics.error() }
                    } else {
                        if appState.settings.hapticsEnabled { DermaHaptics.success() }
                    }
                }
            }
            Button("Vazgeç", role: .cancel) {}
        } message: {
            Text("Bu işlem geri alınamaz. Supabase üzerindeki hesabınız, lezyon fotoğraflarınız, analiz kayıtlarınız ve cihazdaki sağlık profiliniz kalıcı olarak silinir.")
        }
    }

    private func checkServerHealth() {
        guard let url = URL(string: "\(AnalysisApiClient.shared.baseUrl)/docs") else { return }
        isCheckingServer = true
        serverCheckStatus = nil
        var req = URLRequest(url: url)
        req.timeoutInterval = 6
        req.setValue("true", forHTTPHeaderField: "ngrok-skip-browser-warning")
        Task {
            do {
                let (_, resp) = try await URLSession.shared.data(for: req)
                let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
                await MainActor.run {
                    isCheckingServer = false
                    if (200...399).contains(code) {
                        serverCheckStatus = "Bağlantı başarılı (HTTP \(code))."
                        if appState.settings.hapticsEnabled { DermaHaptics.success() }
                    } else {
                        serverCheckStatus = "Sunucu yanıt verdi ancak durum kodu: HTTP \(code)"
                    }
                }
            } catch {
                await MainActor.run {
                    isCheckingServer = false
                    serverCheckStatus = "Sunucuya erişilemedi: \(error.localizedDescription)"
                    if appState.settings.hapticsEnabled { DermaHaptics.error() }
                }
            }
        }
    }
}

struct PatientHealthProfileEditorView: View {
    @EnvironmentObject var appState: DermaAppState
    @Environment(\.dismiss) private var dismiss

    @State private var draft: PatientHealthProfile = PatientHealthProfile()
    @State private var savedNotice = false

    private let skinTypes = [
        "Tip I (Çok Açık / Çabuk Yanar)",
        "Tip II (Açık / Zor Bronzlaşır)",
        "Tip III (Orta / Buğday)",
        "Tip IV (Esmer / Kolay Bronzlaşır)",
        "Tip V (Koyu Esmer)",
        "Tip VI (Çok Koyu)"
    ]
    private let sunLevels = ["Düşük", "Orta", "Yüksek"]
    private let bloodTypes = ["Belirtilmedi", "A Rh+", "A Rh-", "B Rh+", "B Rh-", "AB Rh+", "AB Rh-", "0 Rh+", "0 Rh-"]

    var body: some View {
        Form {
            Section {
                Picker("Fitzpatrick Cilt Tipi", selection: $draft.skinType) {
                    ForEach(skinTypes, id: \.self) { Text($0) }
                }
                Picker("Güneş Maruziyeti", selection: $draft.sunExposure) {
                    ForEach(sunLevels, id: \.self) { Text($0) }
                }
                Toggle("Düzenli güneş koruyucu kullanıyorum", isOn: $draft.usesSunscreen)
            } header: {
                Text("Cilt Yapısı & Güneş Alışkanlığı")
            }

            Section("Dermatolojik Özgeçmiş") {
                Toggle("Ailede cilt kanseri / melanom öyküsü", isOn: $draft.familySkinCancer)
                Toggle("Daha önce ben / lezyon alımı yapıldı", isOn: $draft.previousLesionRemoval)
                TextField("Bilinen cilt rahatsızlığı (ör. Egzama, Akne, Sedef)", text: $draft.chronicConditions)
            }

            Section("Genel Sağlık & Acil Durum") {
                Picker("Kan Grubu", selection: $draft.bloodType) {
                    ForEach(bloodTypes, id: \.self) { Text($0) }
                }
                TextField("Alerji veya düzenli kullanılan ilaçlar", text: $draft.allergiesAndMeds, axis: .vertical)
                    .lineLimit(2...4)
                TextField("Acil durum iletişim (Ad / Telefon)", text: $draft.emergencyContact)
            }

            if savedNotice {
                Section {
                    Text("Sağlık profiliniz kaydedildi.")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(DermaColors.success)
                }
            }

            Section {
                Button {
                    appState.healthProfile = draft
                    savedNotice = true
                    if appState.settings.hapticsEnabled { DermaHaptics.success() }
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.6) {
                        dismiss()
                    }
                } label: {
                    HStack {
                        Spacer()
                        Text("Sağlık Bilgilerini Kaydet").fontWeight(.semibold)
                        Spacer()
                    }
                }
            }
        }
        .navigationTitle("Sağlık Profilini Düzenle")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            draft = appState.healthProfile
        }
    }
}

private struct PrivacyNoticeSheet: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("Dermaİz Gizlilik ve Akademik Kullanım Bildirimi")
                        .font(.headline)
                        .foregroundStyle(DermaColors.primaryNavy)
                    Text("1. Klinik Sorumluluk Sınırı: Dermaİz bir bitirme projesi prototipidir; kesin tıbbi tanı koymaz. Yapay zekâ çıktıları yalnızca hekime iletilen ön değerlendirme ve triyaj önceliklendirmesi için karar destek niteliğindedir.")
                        .font(.subheadline)
                    Text("2. Veri Gizliliği: Yüklediğiniz lezyon fotoğrafları ve klinik anamnez bilgileri yalnızca seçtiğiniz dermatoloji hekiminin inceleyebilmesi amacıyla şifreli bağlantı üzerinden saklanır.")
                        .font(.subheadline)
                    Text("3. Yerel Sağlık Profili: Cilt tipi, güneş alışkanlığı ve alerji gibi kişisel sağlık verileriniz cihazınızda yerel olarak saklanır ve yalnızca sizin kontrolünüzdedir.")
                        .font(.subheadline)
                }
                .padding(20)
            }
            .navigationTitle("KVKK & Bilgilendirme")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Anladım") { dismiss() }
                }
            }
        }
    }
}
