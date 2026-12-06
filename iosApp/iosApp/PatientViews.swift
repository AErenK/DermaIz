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
                patientCity: appState.session.city
            )
        }
    }

    private var patientHomeTab: some View {
        NavigationStack {
            DermaBackdrop {
                ScrollView {
                    VStack(spacing: 16) {
                        GlassCard {
                            HStack(alignment: .top, spacing: 12) {
                                Image(systemName: "info.circle.fill")
                                    .font(.title3)
                                    .foregroundStyle(DermaColors.secondaryAzure)
                                VStack(alignment: .leading, spacing: 4) {
                                    Text("Ön Değerlendirme Prototipi")
                                        .font(.subheadline.weight(.bold))
                                        .foregroundStyle(DermaColors.primaryNavy)
                                    Text("Dermaİz kesin tanı koymaz; lezyon fotoğrafınızı ve klinik belirtilerinizi seçtiğiniz hekime öncelik sıralamasıyla iletir.")
                                        .font(.footnote)
                                        .foregroundStyle(.secondary)
                                }
                            }
                        }

                        GlassCard {
                            VStack(alignment: .leading, spacing: 14) {
                                HStack {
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

                                Button {
                                    preselectedDoctor = nil
                                    showAnalysisSheet = true
                                } label: {
                                    HStack {
                                        Image(systemName: "plus.circle.fill")
                                        Text("Analizi Başlat")
                                            .font(.headline)
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 48)
                                    .background(DermaColors.buttonBg, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                                    .foregroundStyle(.white)
                                }
                            }
                        }

                        GlassCard {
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

                        GlassCard {
                            HStack {
                                VStack(alignment: .leading, spacing: 4) {
                                    Text("Akademik AI Modeli")
                                        .font(.caption.weight(.bold))
                                        .foregroundStyle(DermaColors.primaryNavy)
                                    Text("EfficientNet-B0 (HAM10000 • 7 Sınıf) • %80.46 Test Doğruluğu")
                                        .font(.caption2)
                                        .foregroundStyle(.secondary)
                                }
                                Spacer()
                                Image(systemName: "cpu")
                                    .foregroundStyle(DermaColors.secondaryAzure)
                            }
                        }
                    }
                    .padding(16)
                }
            }
            .navigationTitle("Merhaba, \(appState.session.fullName.isEmpty ? "Hasta" : appState.session.fullName)")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { loadAll() } label: {
                        Image(systemName: "arrow.clockwise")
                    }
                }
            }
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
                            PatientRecordDetailView(record: item)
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
        NavigationStack {
            Form {
                Section("Hasta Bilgileri") {
                    LabeledContent("Ad Soyad", value: appState.session.fullName.isEmpty ? "-" : appState.session.fullName)
                    LabeledContent("E-Posta", value: appState.session.email)
                    LabeledContent("Yaş", value: appState.session.age.isEmpty ? "-" : appState.session.age)
                    LabeledContent("Cinsiyet", value: appState.session.gender.isEmpty ? "-" : appState.session.gender)
                }

                Section("Konum") {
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
                    Button("Çıkış Yap", role: .destructive) {
                        appState.signOut()
                    }
                }
            }
            .navigationTitle("Profil")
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

    @Environment(\.dismiss) private var dismiss

    @State private var step = 1
    @State private var selectedUIImage: UIImage?
    @State private var rawImageForCrop: UIImage?
    @State private var pickerItem: PhotosPickerItem?
    @State private var showCamera = false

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
        let changesStr = parts.isEmpty ? "Belirti belirtilmedi" : parts.joined(separator: ", ")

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

    var body: some View {
        let info = IosDermaBridge.shared.getPatientExplanation(code: record.hasAiResult ? record.aiPrediction : nil)
        DermaBackdrop {
            ScrollView {
                VStack(spacing: 16) {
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
                                PriorityBadge(priority: record.doctorPriority.isEmpty ? record.systemPriority : record.doctorPriority)
                            }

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
}
