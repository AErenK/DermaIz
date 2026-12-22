import SwiftUI
import PhotosUI
import Shared

struct PatientTabView: View {
    @EnvironmentObject var appState: DermaAppState

    @State private var selectedTab = 0
    @State private var doctors: [IosDoctorItem] = []
    @State private var records: [IosLesionItem] = []
    @State private var isLoadingDoctors = true
    @State private var isLoadingRecords = true

    @State private var showAnalysisSheet = false
    @State private var preselectedDoctor: IosDoctorItem? = nil

    var body: some View {
        TabView(selection: $selectedTab) {
            patientHomeTab
                .tabItem { Label("Ana Sayfa", systemImage: "house.fill") }
                .tag(0)

            doctorsTab
                .tabItem { Label("Hekimler", systemImage: "stethoscope") }
                .tag(1)

            recordsTab
                .tabItem { Label("Analizlerim", systemImage: "doc.text.magnifyingglass") }
                .tag(2)

            profileTab
                .tabItem { Label("Profil", systemImage: "person.crop.circle.fill") }
                .tag(3)
        }
        .tint(DermaColors.secondaryAzure)
        .onAppear { loadAll() }
        .sheet(isPresented: $showAnalysisSheet, onDismiss: {
            preselectedDoctor = nil
            loadRecords()
        }) {
            AnalysisFlowSheet(
                doctors: doctors,
                preselectedDoctor: preselectedDoctor,
                patientCity: appState.session.city,
                existingRecords: records
            )
        }
    }

    private var patientHomeTab: some View {
        NavigationStack {
            DermaHeroSheetScaffold(
                title: "Merhaba, \(appState.session.fullName.isEmpty ? "Hasta" : appState.session.fullName)",
                subtitle: "Fotoğraf yükleyin, saniyeler içinde klinik ön değerlendirme alın.",
                badgeText: "19 Sınıf • Hibrit v5 AI",
                onBack: nil,
                trailingAction: {
                    Button { loadAll() } label: {
                        Image(systemName: "arrow.clockwise")
                            .font(.system(size: 14, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(width: 36, height: 36)
                            .background(Color.white.opacity(0.18), in: Circle())
                    }
                    .buttonStyle(DermaSpringButtonStyle())
                }
            ) {
                // Quick Stats Row
                HStack(spacing: 10) {
                    miniStat("Toplam", "\(records.count)", DermaColors.primaryNavy)
                    miniStat("Bekleyen", "\(records.filter { $0.status != "reviewed" }.count)", DermaColors.warning)
                    miniStat("İncelenen", "\(records.filter { $0.status == "reviewed" }.count)", DermaColors.success)
                }

                // Primary Action Card
                GlassCard(cornerRadius: 22) {
                    VStack(alignment: .leading, spacing: 14) {
                        HStack(spacing: 12) {
                            ZStack {
                                Circle()
                                    .fill(DermaColors.secondaryAzure.opacity(0.14))
                                    .frame(width: 48, height: 48)
                                Image(systemName: "camera.viewfinder")
                                    .font(.title2)
                                    .foregroundStyle(DermaColors.secondaryAzure)
                            }
                            VStack(alignment: .leading, spacing: 2) {
                                Text("Yeni Cilt Analizi")
                                    .font(.headline)
                                    .foregroundStyle(DermaColors.primaryNavy)
                                Text("Kamera veya galeriden fotoğraf yükleyin")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            Spacer()
                        }

                        DermaGradientPillButton(title: "Analizi Başlat") {
                            preselectedDoctor = nil
                            showAnalysisSheet = true
                        }
                    }
                }

                // Prototype Info
                GlassCard(cornerRadius: 18) {
                    HStack(alignment: .top, spacing: 12) {
                        Image(systemName: "info.circle.fill")
                            .font(.title3)
                            .foregroundStyle(DermaColors.secondaryAzure)
                        VStack(alignment: .leading, spacing: 3) {
                            Text("Ön Değerlendirme Prototipi")
                                .font(.subheadline.weight(.bold))
                                .foregroundStyle(DermaColors.primaryNavy)
                            Text("Dermaİz kesin tanı koymaz; lezyon fotoğrafınızı ve belirtilerinizi seçtiğiniz hekime öncelik sıralamasıyla iletir.")
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                        }
                    }
                }

                // ABCDE Guide
                GlassCard(cornerRadius: 18) {
                    VStack(alignment: .leading, spacing: 10) {
                        Text("ABCDE Kontrol Rehberi")
                            .font(.subheadline.weight(.bold))
                            .foregroundStyle(DermaColors.primaryNavy)
                        abcdeRow("A", "Asimetri", "Benin iki yarısının şekil olarak birbirine benzememesi")
                        abcdeRow("B", "Sınır (Border)", "Kenarların girintili çıkıntılı veya belirsiz olması")
                        abcdeRow("C", "Renk (Color)", "Tek bir ben içinde birden fazla renk tonu bulunması")
                        abcdeRow("D", "Çap (Diameter)", "6 mm'den büyük olması veya giderek genişlemesi")
                        abcdeRow("E", "Değişim (Evolving)", "Boyut, şekil, renk değişimi veya kanama/kaşıntı")
                    }
                }

                // Academic Model Card
                GlassCard(cornerRadius: 18) {
                    HStack {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("Akademik AI Modeli")
                                .font(.caption.weight(.bold))
                                .foregroundStyle(DermaColors.primaryNavy)
                            Text("ConvNeXt-Tiny (Hibrit v5 • 19 Sınıf) • %83.68 Test Doğruluğu")
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                        }
                        Spacer()
                        Image(systemName: "cpu")
                            .foregroundStyle(DermaColors.secondaryAzure)
                    }
                }
            }
            .navigationBarHidden(true)
        }
    }

    private func abcdeRow(_ letter: String, _ title: String, _ desc: String) -> some View {
        HStack(alignment: .top, spacing: 10) {
            Text(letter)
                .font(.caption.weight(.bold))
                .frame(width: 24, height: 24)
                .background(DermaColors.secondaryAzure.opacity(0.14), in: Circle())
                .foregroundStyle(DermaColors.secondaryAzure)
            VStack(alignment: .leading, spacing: 1) {
                Text(title).font(.caption.weight(.semibold)).foregroundStyle(DermaColors.primaryNavy)
                Text(desc).font(.caption2).foregroundStyle(.secondary)
            }
        }
    }

    @State private var doctorSearch = ""

    private var doctorsTab: some View {
        let city = appState.session.city
        let sorted = doctors.sorted {
            let l1 = $0.city.caseInsensitiveCompare(city) == .orderedSame
            let l2 = $1.city.caseInsensitiveCompare(city) == .orderedSame
            return l1 && !l2
        }
        let q = doctorSearch.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let filtered = q.isEmpty ? sorted : sorted.filter {
            $0.fullName.lowercased().contains(q) ||
            $0.hospitalName.lowercased().contains(q) ||
            $0.city.lowercased().contains(q)
        }

        return NavigationStack {
            List {
                if isLoadingDoctors {
                    ProgressView("Hekimler yükleniyor...")
                } else if filtered.isEmpty {
                    ContentUnavailableView("Hekim Bulunamadı", systemImage: "stethoscope", description: Text("Henüz kayıtlı hekim yok veya aramanızla eşleşmedi."))
                } else {
                    ForEach(filtered, id: \.userId) { doc in
                        HStack(spacing: 12) {
                            Image(systemName: "person.crop.circle.badge.checkmark")
                                .font(.title2)
                                .foregroundStyle(DermaColors.secondaryAzure)
                            VStack(alignment: .leading, spacing: 3) {
                                Text(doc.fullName)
                                    .font(.subheadline.weight(.semibold))
                                    .lineLimit(2)
                                if !city.isEmpty && doc.city.caseInsensitiveCompare(city) == .orderedSame {
                                    Text("Şehrinizde")
                                        .font(.caption2.weight(.bold))
                                        .fixedSize()
                                        .padding(.horizontal, 8)
                                        .padding(.vertical, 2)
                                        .background(DermaColors.success.opacity(0.15), in: Capsule())
                                        .foregroundStyle(DermaColors.success)
                                }
                                Text("\(doc.hospitalName) • \(doc.city)")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                                Text(doc.specialty)
                                    .font(.caption2)
                                    .foregroundStyle(.tertiary)
                            }
                            Spacer()
                            Button("Analiz Gönder") {
                                preselectedDoctor = doc
                                showAnalysisSheet = true
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(DermaColors.buttonBg)
                            .controlSize(.small)
                            .fixedSize()
                        }
                        .padding(.vertical, 4)
                    }
                }
            }
            .searchable(text: $doctorSearch, prompt: "Hekim, hastane veya şehir ara...")
            .navigationTitle("Hekimler")
            .refreshable { loadDoctors() }
        }
    }

    private var recordsTab: some View {
        NavigationStack {
            List {
                if isLoadingRecords {
                    ProgressView("Analiz geçmişi yükleniyor...")
                } else if records.isEmpty {
                    ContentUnavailableView("Henüz Analiz Yok", systemImage: "doc.text.magnifyingglass", description: Text("Ana sayfadan ilk cilt analizinizi başlatabilirsiniz."))
                } else {
                    ForEach(records, id: \.id) { item in
                        let info = IosDermaBridge.shared.getPatientExplanation(code: item.hasAiResult ? item.aiPrediction : nil)
                        NavigationLink {
                            PatientRecordDetailView(record: item, allRecords: records)
                        } label: {
                            HStack(alignment: .top, spacing: 12) {
                                AsyncImage(url: URL(string: item.imageUrl)) { phase in
                                    if let img = phase.image {
                                        img.resizable().scaledToFill()
                                    } else {
                                        Color.gray.opacity(0.15)
                                    }
                                }
                                .frame(width: 56, height: 56)
                                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))

                                VStack(alignment: .leading, spacing: 6) {
                                    HStack {
                                        Text(info.title)
                                            .font(.subheadline.weight(.bold))
                                            .foregroundStyle(DermaColors.primaryNavy)
                                            .lineLimit(2)
                                        Spacer()
                                        PriorityBadge(priority: item.doctorPriority.isEmpty ? item.systemPriority : item.doctorPriority)
                                    }
                                    if !item.doctorName.isEmpty {
                                        Label("\(item.doctorName) (\(item.hospitalName))", systemImage: "building.2")
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                            .lineLimit(1)
                                    }
                                    HStack {
                                        Text(item.status == "reviewed" ? "Hekim İnceledi" : "Değerlendirme Bekliyor")
                                            .font(.caption2.weight(.semibold))
                                            .foregroundStyle(item.status == "reviewed" ? DermaColors.success : DermaColors.warning)
                                        Spacer()
                                        if !item.bodyLocation.isEmpty {
                                            Text(item.bodyLocation).font(.caption2).foregroundStyle(.tertiary)
                                        }
                                    }
                                }
                            }
                            .padding(.vertical, 4)
                        }
                    }
                }
            }
            .navigationTitle("Analizlerim")
            .refreshable { loadRecords() }
        }
    }

    @State private var showCitySheet = false
    @State private var profileMessage: String?

    private var profileTab: some View {
        let totalCount = records.count
        let reviewedCount = records.filter { $0.status == "reviewed" }.count
        let highCount = records.filter { ($0.doctorPriority.isEmpty ? $0.systemPriority : $0.doctorPriority) == "Yüksek" }.count
        let hp = appState.healthProfile

        return NavigationStack {
            Form {
                Section("Sağlık & Analiz Özeti") {
                    HStack(spacing: 12) {
                        miniStat("Toplam", "\(totalCount)", DermaColors.primaryNavy)
                        miniStat("İncelenen", "\(reviewedCount)", DermaColors.success)
                        miniStat("Yüksek Risk", "\(highCount)", DermaColors.danger)
                    }
                    .padding(.vertical, 4)
                }

                Section("Cilt Risk Farkındalık Özeti") {
                    let riskPoints = (hp.sunExposure == "Yüksek" ? 2 : (hp.sunExposure == "Orta" ? 1 : 0))
                        + (hp.usesSunscreen ? 0 : 1)
                        + (hp.familySkinCancer ? 2 : 0)
                        + (hp.previousLesionRemoval ? 2 : 0)
                        + (hp.skinType.contains("Tip I") || hp.skinType.contains("Tip II") ? 1 : 0)
                    let level: (String, Color, String) = riskPoints >= 5
                        ? ("Yüksek Farkındalık", DermaColors.danger, "Düzenli güneş koruması ve yılda en az 1 dermatoloji kontrolü önerilir.")
                        : (riskPoints >= 3
                           ? ("Orta Farkındalık", DermaColors.warning, "Güneş koruyucu alışkanlığınızı sürdürün ve benlerinizi ABCDE ile takip edin.")
                           : ("Düşük Farkındalık", DermaColors.success, "Mevcut koruma alışkanlıklarınız iyi görünüyor; şüpheli değişimlerde analiz oluşturun."))
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text(level.0)
                                .font(.subheadline.weight(.bold))
                                .foregroundStyle(level.1)
                            Spacer()
                            Text("Skor: \(riskPoints)/8")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(.secondary)
                        }
                        Text(level.2)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    .padding(.vertical, 2)
                }

                Section("Kişisel Bilgiler") {
                    LabeledContent("Ad Soyad", value: appState.session.fullName.isEmpty ? "-" : appState.session.fullName)
                    LabeledContent("E-Posta", value: appState.session.email)
                    LabeledContent("Yaş", value: appState.session.age.isEmpty ? "-" : appState.session.age)
                    LabeledContent("Cinsiyet", value: appState.session.gender.isEmpty ? "-" : appState.session.gender)
                    Button {
                        showCitySheet = true
                    } label: {
                        HStack {
                            Text("Şehir").foregroundStyle(.primary)
                            Spacer()
                            Text(appState.session.city.isEmpty ? "Seçiniz" : appState.session.city)
                                .foregroundStyle(DermaColors.secondaryAzure)
                        }
                    }
                    if let profileMessage {
                        Text(profileMessage).font(.caption).foregroundStyle(DermaColors.success)
                    }
                }

                Section {
                    LabeledContent("Cilt Tipi", value: hp.skinType)
                    LabeledContent("Güneş Maruziyeti", value: hp.sunExposure)
                    LabeledContent("Güneş Koruyucu", value: hp.usesSunscreen ? "Düzenli kullanıyor" : "Düzenli değil")
                    LabeledContent("Ailede Cilt Kanseri", value: hp.familySkinCancer ? "Var" : "Yok")
                    LabeledContent("Geçmiş Ben Operasyonu", value: hp.previousLesionRemoval ? "Var" : "Yok")
                    if !hp.chronicConditions.isEmpty {
                        LabeledContent("Kronik Rahatsızlık", value: hp.chronicConditions)
                    }
                    if hp.bloodType != "Belirtilmedi" {
                        LabeledContent("Kan Grubu", value: hp.bloodType)
                    }
                    if !hp.allergiesAndMeds.isEmpty {
                        LabeledContent("Alerji / İlaçlar", value: hp.allergiesAndMeds)
                    }
                    if !hp.emergencyContact.isEmpty {
                        LabeledContent("Acil İletişim", value: hp.emergencyContact)
                    }

                    NavigationLink {
                        PatientHealthProfileEditorView()
                    } label: {
                        Label("Sağlık Bilgilerini Düzenle", systemImage: "heart.text.square.fill")
                            .foregroundStyle(DermaColors.secondaryAzure)
                            .fontWeight(.semibold)
                    }
                } header: {
                    Text("Dermatolojik & Sağlık Profili")
                }

                Section("Görünüm & Ayarlar") {
                    Picker("Tema", selection: $appState.themeMode) {
                        ForEach(DermaThemeMode.allCases) { mode in
                            Text(mode.title).tag(mode)
                        }
                    }
                    .pickerStyle(.segmented)

                    NavigationLink {
                        DermaSettingsView()
                    } label: {
                        Label("Tüm Ayarlar, Gizlilik & AI Altyapısı", systemImage: "gearshape.fill")
                    }
                }

                Section {
                    Button("Çıkış Yap", role: .destructive) {
                        appState.signOut()
                    }
                }
            }
            .navigationTitle("Sağlık Profili")
            .sheet(isPresented: $showCitySheet) {
                CityPickerSheet(selectedCity: Binding(
                    get: { appState.session.city },
                    set: { newCity in
                        IosDermaBridge.shared.updatePatientCity(
                            city: newCity,
                            onSuccess: { updated in
                                appState.updateSession(updated)
                                profileMessage = "Şehir '\(newCity)' olarak güncellendi."
                            },
                            onError: { err in
                                profileMessage = err
                            }
                        )
                    }
                ))
            }
        }
    }

    private func miniStat(_ title: String, _ value: String, _ color: Color) -> some View {
        VStack(spacing: 2) {
            Text(value)
                .font(.title3.bold())
                .foregroundStyle(color)
            Text(title)
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 6)
        .background(Color.gray.opacity(0.08), in: RoundedRectangle(cornerRadius: 10, style: .continuous))
    }

    private func loadAll() {
        loadDoctors()
        loadRecords()
    }

    private func loadDoctors() {
        isLoadingDoctors = true
        IosDermaBridge.shared.fetchDoctors(
            onResult: { list in
                isLoadingDoctors = false
                doctors = list
            },
            onError: { _ in isLoadingDoctors = false }
        )
    }

    private func loadRecords() {
        let uid = appState.session.userId
        guard !uid.isEmpty else { isLoadingRecords = false; return }
        isLoadingRecords = true
        IosDermaBridge.shared.fetchPatientRecords(
            patientId: uid,
            onResult: { list in
                isLoadingRecords = false
                records = list
            },
            onError: { _ in isLoadingRecords = false }
        )
    }
}

// MARK: - Analiz Akışı (Fotoğraf -> Form -> Sonuç)

struct AnalysisFlowSheet: View {
    let doctors: [IosDoctorItem]
    let preselectedDoctor: IosDoctorItem?
    let patientCity: String
    let existingRecords: [IosLesionItem]

    @Environment(\.dismiss) private var dismiss

    @State private var step = 1
    @State private var selectedUIImage: UIImage?
    @State private var rawImageForCrop: UIImage?
    @State private var pickerItem: PhotosPickerItem?
    @State private var showCamera = false

    @State private var isFollowUp = false
    @State private var selectedFollowUpId: String = ""

    @State private var selectedDoctorId: String = ""
    @State private var bodyLocation = "Baş / Yüz"
    @State private var duration = "1 aydan az"
    @State private var hasBleeding = false
    @State private var hasItching = false
    @State private var familyHistory = false
    @State private var selectedChanges: Set<String> = ["Belirgin değişim yok"]
    @State private var extraNote = ""

    @State private var isSubmitting = false
    @State private var errorMessage: String?
    @State private var outcome: IosTriageOutcome?

    private let locations = ["Baş / Yüz", "Boyun", "Gövde / Sırt", "Kol / El", "Bacak / Ayak", "Diğer"]
    private let durations = ["1 aydan az", "1–6 ay", "6–12 ay", "1 yıldan fazla"]
    private let changeOptions = [
        "Boyut artışı / büyüme",
        "Renk koyulaşması / değişimi",
        "Şekil asimetrisi / kabuklanma",
        "Sınır düzensizliği",
        "Belirgin değişim yok"
    ]

    var body: some View {
        NavigationStack {
            Group {
                if step == 1 {
                    photoStep
                } else if step == 2 {
                    symptomStep
                } else if let outcome {
                    resultStep(outcome)
                }
            }
            .navigationTitle(step == 1 ? "Fotoğraf Seçimi" : (step == 2 ? "Klinik Anamnez" : "Ön Değerlendirme"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    if step < 3 {
                        Button("Kapat") { dismiss() }
                    }
                }
            }
            .onAppear {
                if let pre = preselectedDoctor {
                    selectedDoctorId = pre.userId
                } else if let local = doctors.first(where: { $0.city.caseInsensitiveCompare(patientCity) == .orderedSame }) ?? doctors.first {
                    selectedDoctorId = local.userId
                }
            }
        }
    }

    private var photoStep: some View {
        DermaBackdrop {
            VStack(spacing: 20) {
                GlassCard {
                    VStack(spacing: 12) {
                        if let img = selectedUIImage {
                            Image(uiImage: img)
                                .resizable()
                                .scaledToFill()
                                .frame(height: 220)
                                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                        } else {
                            VStack(spacing: 10) {
                                Image(systemName: "camera.metering.center.weighted")
                                    .font(.system(size: 46))
                                    .foregroundStyle(DermaColors.secondaryAzure)
                                Text("Net ve aydınlık bir lezyon fotoğrafı çekin veya galeriden seçin")
                                    .font(.subheadline)
                                    .multilineTextAlignment(.center)
                                    .foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity)
                            .frame(height: 200)
                        }
                    }
                }

                HStack(spacing: 12) {
                    Button {
                        showCamera = true
                    } label: {
                        Label("Kamera ile Çek", systemImage: "camera.fill")
                            .frame(maxWidth: .infinity)
                            .frame(height: 48)
                            .background(DermaColors.buttonBg, in: RoundedRectangle(cornerRadius: 14))
                            .foregroundStyle(.white)
                    }

                    PhotosPicker(selection: $pickerItem, matching: .images) {
                        Label("Galeriden Seç", systemImage: "photo.on.rectangle")
                            .frame(maxWidth: .infinity)
                            .frame(height: 48)
                            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 14))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(DermaColors.secondaryAzure.opacity(0.4)))
                            .foregroundStyle(DermaColors.primaryNavy)
                    }
                }
                .onChange(of: pickerItem) { _, newItem in
                    Task {
                        if let data = try? await newItem?.loadTransferable(type: Data.self),
                           let uiImg = UIImage(data: data) {
                            rawImageForCrop = uiImg
                        }
                    }
                }

                if selectedUIImage != nil {
                    Button {
                        if let current = selectedUIImage {
                            rawImageForCrop = current
                        }
                    } label: {
                        Label("Lezyonu Kırp / Yakınlaştır", systemImage: "crop")
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .frame(height: 44)
                            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 12))
                            .foregroundStyle(DermaColors.secondaryAzure)
                    }

                    Button {
                        DermaHaptics.light()
                        step = 2
                    } label: {
                        Text("Klinik Bilgilere Geç →")
                            .font(.headline)
                            .frame(maxWidth: .infinity)
                            .frame(height: 50)
                            .background(DermaColors.secondaryAzure, in: RoundedRectangle(cornerRadius: 14))
                            .foregroundStyle(.white)
                    }
                }

                GlassCard(cornerRadius: 16) {
                    VStack(alignment: .leading, spacing: 6) {
                        Label("Net Çekim İpuçları", systemImage: "sparkles")
                            .font(.caption.weight(.bold))
                            .foregroundStyle(DermaColors.secondaryAzure)
                        Text("• Doğal ışıkta, 10–15 cm mesafeden odaklayın.\n• Flaş yansımasından ve gölgeden kaçının.")
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                Spacer()
            }
            .padding(20)
            .fullScreenCover(isPresented: $showCamera) {
                CameraImagePicker { img in
                    if let img { rawImageForCrop = img }
                }
                .ignoresSafeArea()
            }
            .fullScreenCover(item: Binding(
                get: { rawImageForCrop.map { CropImageWrapper(image: $0) } },
                set: { if $0 == nil { rawImageForCrop = nil } }
            )) { wrapper in
                ImageCropSheet(image: wrapper.image) { cropped in
                    selectedUIImage = cropped
                }
            }
        }
    }

    private var symptomStep: some View {
        Form {
            if !existingRecords.isEmpty {
                Section("Başvuru Türü") {
                    Picker("Bu fotoğraf ne ile ilgili?", selection: $isFollowUp) {
                        Text("Yeni Şikâyet").tag(false)
                        Text("Önceki Kaydın Takibi").tag(true)
                    }
                    .pickerStyle(.segmented)
                    .onChange(of: isFollowUp) { _, newVal in
                        if newVal && selectedFollowUpId.isEmpty, let first = existingRecords.first {
                            selectedFollowUpId = first.id
                            if locations.contains(first.bodyLocation) {
                                bodyLocation = first.bodyLocation
                            }
                        }
                    }

                    if isFollowUp {
                        Text("Hangi önceki şikâyetinizin güncel halini gönderiyorsunuz?")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        ForEach(existingRecords, id: \.id) { rec in
                            let info = IosDermaBridge.shared.getPatientExplanation(code: rec.hasAiResult ? rec.aiPrediction : nil)
                            Button {
                                selectedFollowUpId = rec.id
                                if locations.contains(rec.bodyLocation) {
                                    bodyLocation = rec.bodyLocation
                                }
                                DermaHaptics.light()
                            } label: {
                                HStack(spacing: 10) {
                                    AsyncImage(url: URL(string: rec.imageUrl)) { phase in
                                        if let img = phase.image {
                                            img.resizable().scaledToFill()
                                        } else {
                                            Color.gray.opacity(0.15)
                                        }
                                    }
                                    .frame(width: 44, height: 44)
                                    .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))

                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(info.title)
                                            .font(.caption.weight(.semibold))
                                            .foregroundStyle(.primary)
                                            .lineLimit(1)
                                        Text("\(rec.bodyLocation.isEmpty ? "Bölge belirtilmedi" : rec.bodyLocation) • \(rec.duration)")
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                    Spacer()
                                    if selectedFollowUpId == rec.id {
                                        Image(systemName: "checkmark.circle.fill")
                                            .foregroundStyle(DermaColors.secondaryAzure)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Section("Hekim Seçimi") {
                if doctors.isEmpty {
                    Text("Kayıtlı hekim bulunamadı.").foregroundStyle(DermaColors.danger).font(.footnote)
                } else {
                    Picker("Atanacak Hekim", selection: $selectedDoctorId) {
                        ForEach(doctors, id: \.userId) { doc in
                            Text("\(doc.fullName) (\(doc.city))").tag(doc.userId)
                        }
                    }
                }
            }

            Section("Lezyon Detayları") {
                Picker("Vücut Bölgesi", selection: $bodyLocation) {
                    ForEach(locations, id: \.self) { Text($0) }
                }
                Picker("Şikâyet Süresi", selection: $duration) {
                    ForEach(durations, id: \.self) { Text($0) }
                }
            }

            Section("Klinik Risk Faktörleri") {
                Toggle("Kanama veya sızıntı var", isOn: $hasBleeding)
                Toggle("Kaşıntı, yanma veya ağrı var", isOn: $hasItching)
                Toggle("Ailede cilt kanseri öyküsü mevcut", isOn: $familyHistory)
            }

            Section("Gözlenen Değişimler") {
                ForEach(changeOptions, id: \.self) { option in
                    Button {
                        if option == "Belirgin değişim yok" {
                            selectedChanges = [option]
                        } else {
                            selectedChanges.remove("Belirgin değişim yok")
                            if selectedChanges.contains(option) {
                                selectedChanges.remove(option)
                            } else {
                                selectedChanges.insert(option)
                            }
                        }
                    } label: {
                        HStack {
                            Text(option).foregroundStyle(.primary)
                            Spacer()
                            if selectedChanges.contains(option) {
                                Image(systemName: "checkmark").foregroundStyle(DermaColors.secondaryAzure)
                            }
                        }
                    }
                }
                TextField("Ek açıklama (isteğe bağlı)", text: $extraNote)
            }

            if let errorMessage {
                Section {
                    Text(errorMessage).foregroundStyle(DermaColors.danger).font(.footnote)
                }
            }

            Section {
                Button {
                    submitAnalysis()
                } label: {
                    HStack {
                        Spacer()
                        if isSubmitting {
                            ProgressView("Analiz ediliyor ve kaydediliyor...")
                        } else {
                            Text("Analizi Başlat ve Gönder").fontWeight(.semibold)
                        }
                        Spacer()
                    }
                }
                .disabled(isSubmitting)
            }
        }
    }

    private func resultStep(_ res: IosTriageOutcome) -> some View {
        let info = IosDermaBridge.shared.getPatientExplanation(code: res.hasAiResult ? res.aiPrediction : nil)
        return ScrollView {
            VStack(spacing: 16) {
                GlassCard {
                    VStack(alignment: .leading, spacing: 10) {
                        HStack {
                            Text("Görüntünüz Ne Anlama Geliyor?")
                                .font(.headline)
                                .foregroundStyle(DermaColors.primaryNavy)
                            Spacer()
                            PriorityBadge(priority: res.combinedPriority)
                        }
                        Text(info.title)
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(DermaColors.secondaryAzure)
                        Text(info.plainExplanation)
                            .font(.subheadline)
                            .foregroundStyle(.primary)
                        Text(info.whatToWatchFor)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                }

                GlassCard {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Triyaj Değerlendirmesi")
                            .font(.subheadline.weight(.bold))
                            .foregroundStyle(DermaColors.primaryNavy)
                        LabeledContent("1. Yaklaşım (Görüntü)", value: res.imageOnlyPriority)
                        LabeledContent("2. Yaklaşım (Görüntü + Belirti)", value: res.combinedPriority)
                        Text(res.urgencyAdvice)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                            .padding(.top, 4)
                    }
                }

                if let url = URL(string: "https://www.mhrs.gov.tr") {
                    Link(destination: url) {
                        Label("MHRS Randevu Portalına Git", systemImage: "calendar.badge.plus")
                            .font(.headline)
                            .frame(maxWidth: .infinity)
                            .frame(height: 50)
                            .background(DermaColors.secondaryAzure, in: RoundedRectangle(cornerRadius: 14))
                            .foregroundStyle(.white)
                    }
                }

                Button("Tamam") {
                    dismiss()
                }
                .frame(maxWidth: .infinity)
                .frame(height: 48)
                .background(DermaColors.buttonBg, in: RoundedRectangle(cornerRadius: 14))
                .foregroundStyle(.white)
            }
            .padding(20)
        }
    }

    private func submitAnalysis() {
        guard let img = selectedUIImage, let data = img.dermaUploadData() else {
            errorMessage = "Fotoğraf hazırlanamadı."
            return
        }
        let chosenDoc = doctors.first(where: { $0.userId == selectedDoctorId })
        var parts = Array(selectedChanges)
        let trimmedNote = extraNote.trimmingCharacters(in: .whitespacesAndNewlines)
        if !trimmedNote.isEmpty { parts.append(trimmedNote) }
        var changesStr = parts.isEmpty ? "Belirti belirtilmedi" : parts.joined(separator: ", ")
        if isFollowUp && !selectedFollowUpId.isEmpty {
            changesStr += " [TakipRef:\(selectedFollowUpId)]"
        }

        isSubmitting = true
        errorMessage = nil
        IosDermaBridge.shared.submitAnalysisAndRecord(
            imageData: data,
            duration: duration,
            bodyLocation: bodyLocation,
            hasBleeding: hasBleeding,
            hasItching: hasItching,
            familyHistory: familyHistory,
            doctorId: chosenDoc?.userId,
            doctorName: chosenDoc?.fullName,
            hospitalName: chosenDoc?.hospitalName,
            changes: changesStr,
            onSuccess: { res in
                isSubmitting = false
                DermaHaptics.success()
                outcome = res
                step = 3
            },
            onError: { err in
                isSubmitting = false
                DermaHaptics.error()
                errorMessage = err
            }
        )
    }
}

struct PatientRecordDetailView: View {
    let record: IosLesionItem
    let allRecords: [IosLesionItem]

    @EnvironmentObject var appState: DermaAppState
    @State private var reminderStatus: String?

    private var followUpParentId: String? {
        guard let start = record.changes.range(of: "[TakipRef:"),
              let end = record.changes[start.upperBound...].firstIndex(of: "]") else {
            return nil
        }
        let id = String(record.changes[start.upperBound..<end]).trimmingCharacters(in: .whitespaces)
        return id.isEmpty ? nil : id
    }

    var body: some View {
        let info = IosDermaBridge.shared.getPatientExplanation(code: record.hasAiResult ? record.aiPrediction : nil)
        let effectivePriority = record.doctorPriority.isEmpty ? record.systemPriority : record.doctorPriority
        let pdfUrl = DermaPdfExporter.createSummaryPdf(
            title: info.title,
            bodyLocation: record.bodyLocation,
            duration: record.duration,
            priority: effectivePriority,
            statusText: record.status == "reviewed" ? "Hekim İnceledi" : "Değerlendirme Bekliyor",
            explanation: info.plainExplanation,
            doctorName: record.doctorName,
            doctorNotes: record.doctorNotes
        )

        DermaBackdrop {
            ScrollView {
                VStack(spacing: 16) {
                    GlassCard {
                        VStack(alignment: .leading, spacing: 10) {
                            Text("Değerlendirme Süreci")
                                .font(.caption.weight(.bold))
                                .foregroundStyle(DermaColors.primaryNavy)
                            HStack(spacing: 8) {
                                timelinePill("1. Kayıt Alındı", done: true)
                                timelinePill("2. AI Ön Analiz", done: record.hasAiResult)
                                timelinePill("3. Hekim İnceledi", done: record.status == "reviewed")
                            }
                        }
                    }

                    GlassCard {
                        VStack(alignment: .leading, spacing: 12) {
                            AsyncImage(url: URL(string: record.imageUrl)) { phase in
                                if let img = phase.image {
                                    img.resizable().scaledToFill()
                                } else {
                                    ProgressView()
                                }
                            }
                            .frame(maxWidth: .infinity)
                            .frame(height: 220)
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))

                            HStack {
                                Text(info.title)
                                    .font(.headline)
                                    .foregroundStyle(DermaColors.primaryNavy)
                                Spacer()
                                PriorityBadge(priority: effectivePriority)
                            }

                            Text(info.plainExplanation)
                                .font(.subheadline)
                                .foregroundStyle(.primary)
                            Text(info.whatToWatchFor)
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                        }
                    }

                    if let pid = followUpParentId, let previous = allRecords.first(where: { $0.id == pid && $0.id != record.id }) {
                        GlassCard {
                            VStack(alignment: .leading, spacing: 8) {
                                Text("Gelişim Zaman Çizelgesi")
                                    .font(.subheadline.weight(.bold))
                                    .foregroundStyle(DermaColors.primaryNavy)
                                DermaBeforeAfterSlider(
                                    beforeUrl: previous.imageUrl,
                                    afterUrl: record.imageUrl,
                                    beforeLabel: "Önceki (\(previous.duration))",
                                    afterLabel: "Güncel (\(record.duration))"
                                )
                            }
                        }
                    }

                    GlassCard {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Klinik Özet")
                                .font(.subheadline.weight(.bold))
                                .foregroundStyle(DermaColors.primaryNavy)
                            if !record.doctorName.isEmpty {
                                LabeledContent("Atanan Hekim", value: record.doctorName)
                                LabeledContent("Hastane", value: record.hospitalName)
                            }
                            LabeledContent("Bölge", value: record.bodyLocation.isEmpty ? "-" : record.bodyLocation)
                            LabeledContent("Süre", value: record.duration)
                            LabeledContent("Durum", value: record.status == "reviewed" ? "Hekim İnceledi" : "Değerlendirme Bekliyor")
                            if !record.doctorNotes.isEmpty {
                                Divider()
                                Text("Hekim Notu")
                                    .font(.caption.weight(.bold))
                                    .foregroundStyle(DermaColors.secondaryAzure)
                                Text(record.doctorNotes)
                                    .font(.subheadline)
                            }
                        }
                    }

                    if let pdfUrl {
                        ShareLink(item: pdfUrl) {
                            Label("PDF Klinik Özet Raporu Paylaş", systemImage: "square.and.arrow.up")
                                .font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity)
                                .frame(height: 48)
                                .background(DermaColors.buttonBg, in: RoundedRectangle(cornerRadius: 14))
                                .foregroundStyle(.white)
                        }
                    }

                    if appState.settings.remindersEnabled {
                        Button {
                            DermaReminderScheduler.scheduleFollowUpReminder(days: 14) { ok in
                                reminderStatus = ok ? "14 gün sonrası için kontrol hatırlatıcısı kuruldu." : "Bildirim izni verilmedi."
                                if ok && appState.settings.hapticsEnabled { DermaHaptics.success() }
                            }
                        } label: {
                            Label("14 Gün Sonra Kontrol Hatırlat", systemImage: "bell.badge.fill")
                                .font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity)
                                .frame(height: 46)
                                .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 14))
                                .overlay(RoundedRectangle(cornerRadius: 14).stroke(DermaColors.secondaryAzure.opacity(0.4)))
                                .foregroundStyle(DermaColors.secondaryAzure)
                        }
                    }

                    if let reminderStatus {
                        Text(reminderStatus).font(.caption).foregroundStyle(DermaColors.success)
                    }

                    if let url = URL(string: "https://www.mhrs.gov.tr") {
                        Link(destination: url) {
                            Label("MHRS Randevu Portalına Git", systemImage: "calendar.badge.plus")
                                .font(.headline)
                                .frame(maxWidth: .infinity)
                                .frame(height: 50)
                                .background(DermaColors.secondaryAzure, in: RoundedRectangle(cornerRadius: 14))
                                .foregroundStyle(.white)
                        }
                    }
                }
                .padding(16)
            }
        }
        .navigationTitle("Analiz Detayı")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func timelinePill(_ text: String, done: Bool) -> some View {
        HStack(spacing: 4) {
            Image(systemName: done ? "checkmark.circle.fill" : "clock")
                .font(.caption2)
            Text(text)
                .font(.caption2.weight(.semibold))
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 6)
        .padding(.horizontal, 6)
        .background((done ? DermaColors.success : Color.gray).opacity(0.14), in: RoundedRectangle(cornerRadius: 8))
        .foregroundStyle(done ? DermaColors.success : .secondary)
    }
}
