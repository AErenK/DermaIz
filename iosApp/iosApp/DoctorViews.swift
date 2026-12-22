import SwiftUI
import Shared

struct DoctorTabView: View {
    @EnvironmentObject var appState: DermaAppState

    @State private var selectedTab = 0
    @State private var records: [IosLesionItem] = []
    @State private var isLoading = true
    @State private var searchText = ""

    var body: some View {
        TabView(selection: $selectedTab) {
            casesTab
                .tabItem { Label("Vakalar", systemImage: "tray.full.fill") }
                .tag(0)

            summaryTab
                .tabItem { Label("Özet", systemImage: "chart.bar.fill") }
                .tag(1)

            doctorProfileTab
                .tabItem { Label("Profil", systemImage: "person.text.rectangle.fill") }
                .tag(2)
        }
        .tint(DermaColors.secondaryAzure)
        .onAppear { loadCases() }
    }

    private func priorityWeight(_ p: String) -> Int {
        switch p {
        case "Yüksek": return 0
        case "Orta": return 1
        default: return 2
        }
    }

    private var sortedAndFiltered: [IosLesionItem] {
        let sorted = records.sorted { a, b in
            let r1 = a.status != "reviewed" ? 0 : 1
            let r2 = b.status != "reviewed" ? 0 : 1
            if r1 != r2 { return r1 < r2 }
            return priorityWeight(a.systemPriority) < priorityWeight(b.systemPriority)
        }
        let q = searchText.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if q.isEmpty { return sorted }
        return sorted.filter {
            $0.patientEmail.lowercased().contains(q) ||
            $0.bodyLocation.lowercased().contains(q) ||
            $0.aiPrediction.lowercased().contains(q) ||
            $0.systemPriority.lowercased().contains(q)
        }
    }

    private var casesTab: some View {
        NavigationStack {
            List {
                if isLoading {
                    ProgressView("Vakalar yükleniyor...")
                } else if sortedAndFiltered.isEmpty {
                    ContentUnavailableView("Vaka Bulunamadı", systemImage: "tray", description: Text("Size atanmış henüz bir hasta kaydı bulunmuyor."))
                } else {
                    ForEach(sortedAndFiltered, id: \.id) { item in
                        NavigationLink {
                            DoctorCaseDetailView(
                                record: item,
                                allPatientRecords: records.filter { $0.patientId == item.patientId && $0.id != item.id },
                                onSaved: { loadCases() }
                            )
                        } label: {
                            HStack(spacing: 12) {
                                AsyncImage(url: URL(string: item.imageUrl)) { phase in
                                    if let img = phase.image {
                                        img.resizable().scaledToFill()
                                    } else {
                                        Color.gray.opacity(0.15)
                                    }
                                }
                                .frame(width: 54, height: 54)
                                .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))

                                VStack(alignment: .leading, spacing: 4) {
                                    HStack {
                                        Text(item.patientEmail.isEmpty ? "Hasta" : item.patientEmail)
                                            .font(.subheadline.weight(.semibold))
                                            .lineLimit(1)
                                        Spacer()
                                        PriorityBadge(priority: item.systemPriority)
                                    }
                                    Text(item.hasAiResult ? IosDermaBridge.shared.getClassDisplayName(code: item.aiPrediction) : "Yapay Zekâ Analizi Yok")
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                    HStack {
                                        Text(item.status == "reviewed" ? "İncelendi" : "Bekliyor")
                                            .font(.caption2.weight(.bold))
                                            .foregroundStyle(item.status == "reviewed" ? DermaColors.success : DermaColors.warning)
                                        if !item.bodyLocation.isEmpty {
                                            Text("• \(item.bodyLocation)").font(.caption2).foregroundStyle(.tertiary)
                                        }
                                    }
                                }
                            }
                            .padding(.vertical, 4)
                        }
                    }
                }
            }
            .searchable(text: $searchText, prompt: "Hasta, bölge veya öncelik ara...")
            .navigationTitle("Hekim Triyaj Paneli")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { loadCases() } label: {
                        Image(systemName: "arrow.clockwise")
                    }
                }
            }
            .refreshable { loadCases() }
        }
    }

    private var summaryTab: some View {
        let total = records.count
        let pending = records.filter { $0.status != "reviewed" }.count
        let high = records.filter { $0.systemPriority == "Yüksek" }.count
        let reviewed = records.filter { $0.status == "reviewed" }.count

        return NavigationStack {
            DermaHeroSheetScaffold(
                title: "Klinik Özet",
                subtitle: "Triyaj havuzundaki aktif ve incelenmiş vakaların anlık dağılımı.",
                badgeText: "Hekim Paneli",
                onBack: nil,
                trailingAction: {
                    Button { loadCases() } label: {
                        Image(systemName: "arrow.clockwise")
                            .font(.system(size: 14, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(width: 36, height: 36)
                            .background(Color.white.opacity(0.18), in: Circle())
                    }
                    .buttonStyle(DermaSpringButtonStyle())
                }
            ) {
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 14) {
                    statCard("Toplam Vaka", value: "\(total)", icon: "folder.fill", color: DermaColors.primaryNavy)
                    statCard("Bekleyen", value: "\(pending)", icon: "clock.fill", color: DermaColors.warning)
                    statCard("Yüksek Öncelik", value: "\(high)", icon: "exclamationmark.triangle.fill", color: DermaColors.danger)
                    statCard("İncelenen", value: "\(reviewed)", icon: "checkmark.seal.fill", color: DermaColors.success)
                }
            }
            .navigationBarHidden(true)
        }
    }

    private func statCard(_ title: String, value: String, icon: String, color: Color) -> some View {
        GlassCard {
            VStack(alignment: .leading, spacing: 8) {
                Image(systemName: icon)
                    .font(.title2)
                    .foregroundStyle(color)
                Text(value)
                    .font(.largeTitle.bold())
                    .foregroundStyle(DermaColors.primaryNavy)
                Text(title)
                    .font(.caption.weight(.medium))
                    .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @State private var docName = ""
    @State private var docHospital = ""
    @State private var docCity = "Burdur"
    @State private var docSpecialty = "Dermatoloji"
    @State private var showCitySheet = false
    @State private var isSavingProfile = false
    @State private var profileStatus: String?

    private var doctorProfileTab: some View {
        NavigationStack {
            Form {
                Section("Hekim & Kurum Bilgileri") {
                    TextField("Unvan ve Ad Soyad", text: $docName)
                    TextField("Hastane / Kurum", text: $docHospital)
                    TextField("Uzmanlık", text: $docSpecialty)
                    Button { showCitySheet = true } label: {
                        HStack {
                            Text("Görev Şehri").foregroundStyle(.primary)
                            Spacer()
                            Text(docCity).foregroundStyle(DermaColors.secondaryAzure)
                        }
                    }
                }

                if let profileStatus {
                    Section { Text(profileStatus).font(.caption).foregroundStyle(DermaColors.secondaryAzure) }
                }

                Section {
                    Button {
                        saveDocProfile()
                    } label: {
                        HStack {
                            Spacer()
                            if isSavingProfile { ProgressView() }
                            else { Text("Kurum Bilgilerini Kaydet").fontWeight(.semibold) }
                            Spacer()
                        }
                    }
                    .disabled(isSavingProfile)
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
            .navigationTitle("Hekim Profili")
            .sheet(isPresented: $showCitySheet) {
                CityPickerSheet(selectedCity: $docCity)
            }
            .onAppear {
                let s = appState.session
                docName = s.fullName
                docHospital = s.hospitalName
                docCity = s.city.isEmpty ? "Burdur" : s.city
                docSpecialty = s.specialty.isEmpty ? "Dermatoloji" : s.specialty
                if !s.userId.isEmpty {
                    IosDermaBridge.shared.fetchDoctorProfile(userId: s.userId) { prof in
                        if let prof {
                            docName = prof.fullName
                            docHospital = prof.hospitalName
                            docCity = prof.city
                            docSpecialty = prof.specialty
                        }
                    }
                }
            }
        }
    }

    private func saveDocProfile() {
        let uid = appState.session.userId
        guard !uid.isEmpty else { return }
        isSavingProfile = true
        profileStatus = nil
        IosDermaBridge.shared.saveDoctorProfile(
            userId: uid,
            fullName: docName,
            hospitalName: docHospital,
            city: docCity,
            specialty: docSpecialty,
            onSuccess: {
                isSavingProfile = false
                profileStatus = "Hekim profili güncellendi."
            },
            onError: { err in
                isSavingProfile = false
                profileStatus = err
            }
        )
    }

    private func loadCases() {
        let uid = appState.session.userId
        guard !uid.isEmpty else { isLoading = false; return }
        isLoading = true
        IosDermaBridge.shared.fetchDoctorRecords(
            doctorUserId: uid,
            onResult: { list in
                isLoading = false
                records = list
            },
            onError: { _ in isLoading = false }
        )
    }
}

struct DoctorCaseDetailView: View {
    let record: IosLesionItem
    let allPatientRecords: [IosLesionItem]
    let onSaved: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var doctorPriority: String = "Orta"
    @State private var doctorNotes: String = ""
    @State private var gradcamOpacity: Double = 0.55
    private let quickNoteTemplates = [
        "Klinik muayene önerilir",
        "14 gün sonra kontrol fotoğrafı",
        "İyi huylu görünüm, takip yeterli",
        "Dermoskopi / biyopsi önerilir"
    ]
    @State private var isSaving = false
    @State private var saveError: String?
    @State private var zoomImageUrl: String?

    private var followUpParentId: String? {
        guard let start = record.changes.range(of: "[TakipRef:"),
              let end = record.changes[start.upperBound...].firstIndex(of: "]") else {
            return nil
        }
        let id = String(record.changes[start.upperBound..<end]).trimmingCharacters(in: .whitespaces)
        return id.isEmpty ? nil : id
    }

    private var cleanChanges: String {
        guard let start = record.changes.range(of: "[TakipRef:"),
              let end = record.changes[start.upperBound...].firstIndex(of: "]") else {
            return record.changes
        }
        var copy = record.changes
        copy.removeSubrange(start.lowerBound...end)
        return copy.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    var body: some View {
        DermaBackdrop {
        ScrollView {
            VStack(spacing: 16) {
                GlassCard {
                    VStack(alignment: .leading, spacing: 8) {
                        HStack {
                            Text(record.patientEmail.isEmpty ? "Hasta" : record.patientEmail)
                                .font(.headline)
                                .foregroundStyle(DermaColors.primaryNavy)
                            Spacer()
                            PriorityBadge(priority: record.systemPriority)
                        }
                        if followUpParentId != nil {
                            Label("Önceki Kaydın Takibi", systemImage: "arrow.triangle.2.circlepath")
                                .font(.caption2.weight(.bold))
                                .padding(.horizontal, 8)
                                .padding(.vertical, 3)
                                .background(DermaColors.secondaryAzure.opacity(0.14), in: Capsule())
                                .foregroundStyle(DermaColors.secondaryAzure)
                        }
                        if !record.doctorName.isEmpty {
                            Text("Atanan: \(record.doctorName) (\(record.hospitalName))")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(DermaColors.secondaryAzure)
                        }
                        Divider()
                        LabeledContent("Vücut Bölgesi", value: record.bodyLocation.isEmpty ? "-" : record.bodyLocation)
                        LabeledContent("Şikâyet Süresi", value: record.duration)
                        LabeledContent("Kanama / Sızıntı", value: record.hasBleeding ? "Var" : "Yok")
                        LabeledContent("Kaşıntı / Ağrı", value: record.hasItching ? "Var" : "Yok")
                        LabeledContent("Aile Öyküsü", value: record.familyHistory ? "Var" : "Yok")
                        Text("Değişim: \(cleanChanges.isEmpty ? "Belirti belirtilmedi" : cleanChanges)")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }

                GlassCard {
                    VStack(alignment: .leading, spacing: 10) {
                        Text("Görsel & Grad-CAM İncelemesi")
                            .font(.subheadline.weight(.bold))
                            .foregroundStyle(DermaColors.primaryNavy)

                        HStack(spacing: 12) {
                            imageBox(title: "Orijinal Lezyon", urlString: record.imageUrl)
                            if !record.gradcamUrl.isEmpty {
                                imageBox(title: "Grad-CAM Isı Haritası", urlString: record.gradcamUrl)
                            } else {
                                VStack {
                                    Text("Bu kayıt için Grad-CAM yok")
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                        .multilineTextAlignment(.center)
                                }
                                .frame(maxWidth: .infinity)
                                .frame(height: 150)
                                .background(Color.gray.opacity(0.08), in: RoundedRectangle(cornerRadius: 12))
                            }
                        }

                        if !record.gradcamUrl.isEmpty && !record.imageUrl.isEmpty {
                            VStack(alignment: .leading, spacing: 6) {
                                HStack {
                                    Text("Grad-CAM Bindirme & Opaklık")
                                        .font(.caption.weight(.bold))
                                        .foregroundStyle(DermaColors.primaryNavy)
                                    Spacer()
                                    Text("%\(Int(gradcamOpacity * 100))")
                                        .font(.caption.weight(.bold))
                                        .foregroundStyle(DermaColors.secondaryAzure)
                                }
                                ZStack {
                                    AsyncImage(url: URL(string: record.imageUrl)) { phase in
                                        if let img = phase.image { img.resizable().scaledToFill() } else { Color.gray.opacity(0.1) }
                                    }
                                    AsyncImage(url: URL(string: record.gradcamUrl)) { phase in
                                        if let img = phase.image { img.resizable().scaledToFill().opacity(gradcamOpacity) } else { Color.clear }
                                    }
                                }
                                .frame(maxWidth: .infinity)
                                .frame(height: 180)
                                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))

                                Slider(value: $gradcamOpacity, in: 0...1)
                                    .tint(DermaColors.secondaryAzure)
                            }
                            .padding(10)
                            .background(Color(.secondarySystemBackground).opacity(0.65), in: RoundedRectangle(cornerRadius: 12))
                        }

                        if record.hasAiResult {
                            let display = IosDermaBridge.shared.getClassDisplayName(code: record.aiPrediction)
                            let summary = IosDermaBridge.shared.getClassClinicalSummary(code: record.aiPrediction)
                            VStack(alignment: .leading, spacing: 4) {
                                Text("AI Tahmini: \(display) • %\(Int(record.aiConfidence * 100))")
                                    .font(.caption.weight(.bold))
                                    .foregroundStyle(DermaColors.secondaryAzure)
                                Text(summary)
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                            }
                            .padding(10)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(DermaColors.secondaryAzure.opacity(0.08), in: RoundedRectangle(cornerRadius: 10))
                        } else {
                            Text("Yapay Zekâ Analizi: Bağlanmadı (Sistem Önerisi: \(record.systemPriority))")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(DermaColors.warning)
                        }
                    }
                }

                if let pid = followUpParentId, let previous = allPatientRecords.first(where: { $0.id == pid }) {
                    GlassCard {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Zaman İçi Lezyon Takibi")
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
                    VStack(alignment: .leading, spacing: 12) {
                        Text("Hekim Değerlendirmesi")
                            .font(.subheadline.weight(.bold))
                            .foregroundStyle(DermaColors.primaryNavy)

                        Picker("Öncelik Kararı", selection: $doctorPriority) {
                            Text("Yüksek").tag("Yüksek")
                            Text("Orta").tag("Orta")
                            Text("Düşük").tag("Düşük")
                        }
                        .pickerStyle(.segmented)

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(quickNoteTemplates, id: \.self) { tpl in
                                    Button {
                                        DermaHaptics.light()
                                        if doctorNotes.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                                            doctorNotes = tpl
                                        } else if !doctorNotes.contains(tpl) {
                                            doctorNotes = doctorNotes.trimmingCharacters(in: .whitespacesAndNewlines) + ". " + tpl
                                        }
                                    } label: {
                                        Text(tpl)
                                            .font(.caption2.weight(.semibold))
                                            .padding(.horizontal, 10)
                                            .padding(.vertical, 6)
                                            .background(DermaColors.secondaryAzure.opacity(0.12), in: Capsule())
                                            .foregroundStyle(DermaColors.secondaryAzure)
                                    }
                                    .buttonStyle(DermaSpringButtonStyle())
                                }
                            }
                        }

                        TextField("Klinik değerlendirme notu...", text: $doctorNotes, axis: .vertical)
                            .lineLimit(3...6)
                            .padding(10)
                            .background(Color(.systemBackground).opacity(0.9), in: RoundedRectangle(cornerRadius: 10))

                        if let saveError {
                            Text(saveError).font(.caption).foregroundStyle(DermaColors.danger)
                        }

                        DermaGradientPillButton(
                            title: "Değerlendirmeyi Kaydet",
                            isLoading: isSaving,
                            showArrow: false
                        ) {
                            saveEvaluation()
                        }
                    }
                }
            }
            .padding(16)
        }
        }
        .navigationTitle("Vaka Detayı")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            doctorPriority = record.doctorPriority.isEmpty ? record.systemPriority : record.doctorPriority
            doctorNotes = record.doctorNotes
        }
        .sheet(item: Binding(
            get: { zoomImageUrl.map { IdentifiableURL(url: $0) } },
            set: { zoomImageUrl = $0?.url }
        )) { item in
            NavigationStack {
                AsyncImage(url: URL(string: item.url)) { phase in
                    if let img = phase.image {
                        img.resizable().scaledToFit()
                    } else {
                        ProgressView()
                    }
                }
                .padding()
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Kapat") { zoomImageUrl = nil }
                    }
                }
            }
        }
    }

    private func imageBox(title: String, urlString: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(.caption2.weight(.semibold)).foregroundStyle(.secondary)
            Button {
                zoomImageUrl = urlString
            } label: {
                AsyncImage(url: URL(string: urlString)) { phase in
                    if let img = phase.image {
                        img.resizable().scaledToFill()
                    } else {
                        ProgressView()
                    }
                }
                .frame(maxWidth: .infinity)
                .frame(height: 150)
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
            }
        }
    }

    private func saveEvaluation() {
        isSaving = true
        saveError = nil
        IosDermaBridge.shared.updateDoctorEvaluation(
            recordId: record.id,
            priority: doctorPriority,
            notes: doctorNotes,
            onSuccess: {
                isSaving = false
                DermaHaptics.success()
                onSaved()
                dismiss()
            },
            onError: { err in
                isSaving = false
                DermaHaptics.error()
                saveError = err
            }
        )
    }
}

private struct IdentifiableURL: Identifiable {
    let id = UUID()
    let url: String
}
