import SwiftUI
import Shared

struct LoginView: View {
    @EnvironmentObject var appState: DermaAppState

    @State private var selectedRole = "patient"
    @State private var email = ""
    @State private var password = ""
    @State private var showPassword = false
    @State private var isLoading = false
    @State private var errorMessage: String?
    @State private var showRegister = false

    var body: some View {
        NavigationStack {
            DermaBackdrop {
                ScrollView {
                    VStack(spacing: 20) {
                        VStack(spacing: 8) {
                            ZStack {
                                RoundedRectangle(cornerRadius: 18, style: .continuous)
                                    .fill(DermaColors.buttonBg)
                                    .frame(width: 64, height: 64)
                                    .shadow(color: Color.black.opacity(0.20), radius: 10, y: 4)
                                Image(systemName: "cross.case.fill")
                                    .font(.system(size: 28, weight: .semibold))
                                    .foregroundStyle(.white)
                            }
                            Text("Dermaİz")
                                .font(.largeTitle.bold())
                                .foregroundStyle(DermaColors.primaryNavy)
                            Text("Klinik Teletriyaj & Ön Değerlendirme")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                        .padding(.top, 16)

                        Picker("Rol", selection: $selectedRole) {
                            Text("Hasta Girişi").tag("patient")
                            Text("Hekim Girişi").tag("doctor")
                        }
                        .pickerStyle(.segmented)
                        .padding(4)
                        .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .onChange(of: selectedRole) { _, _ in
                            errorMessage = nil
                        }

                        GlassCard {
                            VStack(spacing: 14) {
                                TextField(
                                    selectedRole == "patient" ? "E-Posta Adresi" : "Kurum E-Postası",
                                    text: $email
                                )
                                .textInputAutocapitalization(.never)
                                .keyboardType(.emailAddress)
                                .autocorrectionDisabled()
                                .padding(12)
                                .background(Color(.systemBackground).opacity(0.9), in: RoundedRectangle(cornerRadius: 12))

                                HStack {
                                    if showPassword {
                                        TextField("Şifre", text: $password)
                                            .textInputAutocapitalization(.never)
                                            .autocorrectionDisabled()
                                    } else {
                                        SecureField("Şifre", text: $password)
                                    }
                                    Button {
                                        showPassword.toggle()
                                    } label: {
                                        Image(systemName: showPassword ? "eye.slash.fill" : "eye.fill")
                                            .foregroundStyle(.secondary)
                                    }
                                }
                                .padding(12)
                                .background(Color(.systemBackground).opacity(0.9), in: RoundedRectangle(cornerRadius: 12))

                                if let errorMessage {
                                    Text(errorMessage)
                                        .font(.footnote)
                                        .foregroundStyle(DermaColors.danger)
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                        .padding(10)
                                        .background(DermaColors.danger.opacity(0.1), in: RoundedRectangle(cornerRadius: 10))
                                }

                                Button {
                                    signIn()
                                } label: {
                                    HStack {
                                        if isLoading {
                                            ProgressView().tint(.white)
                                        } else {
                                            Text("Giriş Yap")
                                                .font(.headline)
                                        }
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 48)
                                    .background(DermaColors.buttonBg, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                                    .foregroundStyle(.white)
                                }
                                .disabled(isLoading)

                                HStack {
                                    Rectangle().fill(Color.gray.opacity(0.25)).frame(height: 1)
                                    Text("veya")
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                    Rectangle().fill(Color.gray.opacity(0.25)).frame(height: 1)
                                }

                                Button {
                                    errorMessage = nil
                                    IosDermaBridge.shared.signInWithGoogle { err in
                                        self.errorMessage = err
                                    }
                                } label: {
                                    HStack(spacing: 8) {
                                        Image(systemName: "g.circle.fill")
                                            .font(.title3)
                                        Text("Google ile Devam Et")
                                            .font(.subheadline.weight(.semibold))
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 46)
                                    .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                                            .stroke(Color.gray.opacity(0.3), lineWidth: 1)
                                    )
                                    .foregroundStyle(.primary)
                                }
                                .disabled(isLoading)
                            }
                        }

                        HStack(spacing: 4) {
                            Text("Hesabınız yok mu?")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                            Button("Yeni Hesap Oluştur") {
                                showRegister = true
                            }
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(DermaColors.secondaryAzure)
                        }
                    }
                    .padding(20)
                }
            }
            .navigationBarHidden(true)
            .sheet(isPresented: $showRegister) {
                RegisterView()
            }
        }
    }

    private func signIn() {
        let clean = email.trimmingCharacters(in: .whitespacesAndNewlines)
        guard clean.contains("@"), clean.contains(".") else {
            errorMessage = "Lütfen geçerli bir e-posta adresi giriniz."
            return
        }
        guard password.count >= 6 else {
            errorMessage = "Şifreniz en az 6 karakter olmalıdır."
            return
        }
        isLoading = true
        errorMessage = nil
        IosDermaBridge.shared.signInWithEmail(
            email: clean,
            password: password,
            expectedRole: selectedRole,
            onSuccess: { state in
                isLoading = false
                appState.updateSession(state)
            },
            onError: { err in
                isLoading = false
                errorMessage = err
            }
        )
    }
}

struct RegisterView: View {
    @Environment(\.dismiss) private var dismiss

    @State private var selectedRole = "patient"
    @State private var fullName = ""
    @State private var city = "Burdur"
    @State private var showCityPicker = false

    @State private var age = ""
    @State private var gender = "Belirtmek istemiyorum"

    @State private var title = "Uzm. Dr."
    @State private var specialty = "Dermatoloji"
    @State private var hospitalName = ""
    @State private var licenseNo = ""

    @State private var email = ""
    @State private var password = ""
    @State private var confirmPassword = ""
    @State private var acceptedTerms = false

    @State private var isLoading = false
    @State private var errorMessage: String?
    @State private var successMessage: String?

    private let titles = ["Uzm. Dr.", "Dr. Öğr. Üyesi", "Doç. Dr.", "Prof. Dr.", "Asistan Dr."]
    private let specialties = ["Dermatoloji", "Aile Hekimliği", "Plastik Cerrahi"]
    private let genders = ["Kadın", "Erkek", "Belirtmek istemiyorum"]

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Picker("Hesap Türü", selection: $selectedRole) {
                        Text("Hasta Hesabı").tag("patient")
                        Text("Hekim Hesabı").tag("doctor")
                    }
                    .pickerStyle(.segmented)
                }

                Section(selectedRole == "doctor" ? "Hekim ve Kurum Bilgileri" : "Kişisel Bilgiler") {
                    if selectedRole == "doctor" {
                        Picker("Unvan", selection: $title) {
                            ForEach(titles, id: \.self) { Text($0) }
                        }
                    }

                    TextField("Ad Soyad", text: $fullName)

                    Button {
                        showCityPicker = true
                    } label: {
                        HStack {
                            Text(selectedRole == "doctor" ? "Görev Şehri" : "Bulunduğunuz Şehir")
                                .foregroundStyle(.primary)
                            Spacer()
                            Text(city)
                                .foregroundStyle(DermaColors.secondaryAzure)
                        }
                    }

                    if selectedRole == "patient" {
                        TextField("Yaş", text: $age)
                            .keyboardType(.numberPad)
                        Picker("Cinsiyet", selection: $gender) {
                            ForEach(genders, id: \.self) { Text($0) }
                        }
                    } else {
                        Picker("Uzmanlık", selection: $specialty) {
                            ForEach(specialties, id: \.self) { Text($0) }
                        }
                        TextField("Hastane / Kurum Adı", text: $hospitalName)
                        TextField("Diploma / ÇKYS Tescil No", text: $licenseNo)
                            .keyboardType(.numberPad)
                    }
                }

                Section("Hesap Güvenliği") {
                    TextField("E-Posta Adresi", text: $email)
                        .textInputAutocapitalization(.never)
                        .keyboardType(.emailAddress)
                        .autocorrectionDisabled()
                    SecureField("Şifre (En az 6 karakter)", text: $password)
                    SecureField("Şifre Tekrar", text: $confirmPassword)
                }

                Section {
                    Toggle("Dermaİz'in kesin tanı koymadığını, ön triyaj destek sistemi olduğunu onaylıyorum.", isOn: $acceptedTerms)
                        .font(.footnote)
                }

                if let errorMessage {
                    Section {
                        Text(errorMessage).foregroundStyle(DermaColors.danger).font(.footnote)
                    }
                }

                if let successMessage {
                    Section {
                        Text(successMessage).foregroundStyle(DermaColors.success).font(.footnote)
                    }
                }

                Section {
                    Button {
                        submit()
                    } label: {
                        HStack {
                            Spacer()
                            if isLoading { ProgressView() }
                            else { Text("Kayıt Ol").fontWeight(.semibold) }
                            Spacer()
                        }
                    }
                    .disabled(isLoading)
                }
            }
            .navigationTitle("Yeni Hesap")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Kapat") { dismiss() }
                }
            }
            .sheet(isPresented: $showCityPicker) {
                CityPickerSheet(selectedCity: $city)
            }
        }
    }

    private func submit() {
        let cleanName = fullName.trimmingCharacters(in: .whitespacesAndNewlines)
        let cleanEmail = email.trimmingCharacters(in: .whitespacesAndNewlines)
        guard cleanName.count >= 3 else { errorMessage = "Lütfen ad ve soyadınızı giriniz."; return }
        if selectedRole == "patient" {
            guard let ageVal = Int(age), ageVal >= 1, ageVal <= 120 else {
                errorMessage = "Lütfen geçerli bir yaş giriniz."
                return
            }
        } else {
            guard !hospitalName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, licenseNo.count >= 5 else {
                errorMessage = "Hastane adı ve en az 5 haneli tescil numarası zorunludur."
                return
            }
        }
        guard cleanEmail.contains("@"), cleanEmail.contains(".") else {
            errorMessage = "Geçerli bir e-posta adresi giriniz."
            return
        }
        guard password.count >= 6 else { errorMessage = "Şifre en az 6 karakter olmalıdır."; return }
        guard password == confirmPassword else { errorMessage = "Şifreler eşleşmiyor."; return }
        guard acceptedTerms else { errorMessage = "Bilgilendirme onayını işaretleyin."; return }

        isLoading = true
        errorMessage = nil
        IosDermaBridge.shared.registerUser(
            email: cleanEmail,
            password: password,
            role: selectedRole,
            city: city,
            fullName: cleanName,
            age: age,
            gender: gender,
            title: title,
            specialty: specialty,
            hospitalName: hospitalName,
            licenseNo: licenseNo,
            onSuccess: { msg in
                isLoading = false
                successMessage = msg
            },
            onError: { err in
                isLoading = false
                errorMessage = err
            }
        )
    }
}

struct CompleteProfileView: View {
    @EnvironmentObject var appState: DermaAppState

    @State private var selectedRole = "patient"
    @State private var fullName = ""
    @State private var city = "Burdur"
    @State private var showCityPicker = false
    @State private var age = ""
    @State private var gender = "Belirtmek istemiyorum"
    @State private var title = "Uzm. Dr."
    @State private var specialty = "Dermatoloji"
    @State private var hospitalName = ""
    @State private var licenseNo = ""
    @State private var acceptedTerms = false
    @State private var isSaving = false
    @State private var errorMessage: String?

    private let titles = ["Uzm. Dr.", "Dr. Öğr. Üyesi", "Doç. Dr.", "Prof. Dr.", "Asistan Dr."]
    private let specialties = ["Dermatoloji", "Aile Hekimliği", "Plastik Cerrahi"]
    private let genders = ["Kadın", "Erkek", "Belirtmek istemiyorum"]

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text("Google hesabınız doğrulandı (\(appState.session.email)). Devam etmek için rolünüzü ve şehir bilgilerinizi tamamlayın.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                    Picker("Hesap Türü", selection: $selectedRole) {
                        Text("Hasta Hesabı").tag("patient")
                        Text("Hekim Hesabı").tag("doctor")
                    }
                    .pickerStyle(.segmented)
                }

                Section("Profil Bilgileri") {
                    if selectedRole == "doctor" {
                        Picker("Unvan", selection: $title) {
                            ForEach(titles, id: \.self) { Text($0) }
                        }
                    }
                    TextField("Ad Soyad", text: $fullName)
                    Button { showCityPicker = true } label: {
                        HStack {
                            Text(selectedRole == "doctor" ? "Görev Şehri" : "Şehir").foregroundStyle(.primary)
                            Spacer()
                            Text(city).foregroundStyle(DermaColors.secondaryAzure)
                        }
                    }
                    if selectedRole == "patient" {
                        TextField("Yaş", text: $age).keyboardType(.numberPad)
                        Picker("Cinsiyet", selection: $gender) {
                            ForEach(genders, id: \.self) { Text($0) }
                        }
                    } else {
                        Picker("Uzmanlık", selection: $specialty) {
                            ForEach(specialties, id: \.self) { Text($0) }
                        }
                        TextField("Hastane / Kurum Adı", text: $hospitalName)
                        TextField("Diploma / ÇKYS Tescil No", text: $licenseNo).keyboardType(.numberPad)
                    }
                }

                Section {
                    Toggle("Dermaİz'in kesin tanı koymadığını, ön triyaj destek sistemi olduğunu onaylıyorum.", isOn: $acceptedTerms)
                        .font(.footnote)
                }

                if let errorMessage {
                    Section { Text(errorMessage).foregroundStyle(DermaColors.danger).font(.footnote) }
                }

                Section {
                    Button {
                        save()
                    } label: {
                        HStack {
                            Spacer()
                            if isSaving { ProgressView() }
                            else { Text("Kaydı Tamamla ve Devam Et").fontWeight(.semibold) }
                            Spacer()
                        }
                    }
                    .disabled(isSaving)
                }
            }
            .navigationTitle("Profili Tamamla")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Çıkış", role: .destructive) { appState.signOut() }
                }
            }
            .sheet(isPresented: $showCityPicker) {
                CityPickerSheet(selectedCity: $city)
            }
            .onAppear {
                let s = appState.session
                if !s.role.isEmpty { selectedRole = s.role }
                if !s.fullName.isEmpty { fullName = s.fullName }
                if !s.city.isEmpty { city = s.city }
                if !s.age.isEmpty { age = s.age }
                if !s.gender.isEmpty { gender = s.gender }
                if !s.specialty.isEmpty { specialty = s.specialty }
                if !s.hospitalName.isEmpty { hospitalName = s.hospitalName }
                if !s.licenseNo.isEmpty { licenseNo = s.licenseNo }
            }
        }
    }

    private func save() {
        let cleanName = fullName.trimmingCharacters(in: .whitespacesAndNewlines)
        guard cleanName.count >= 3 else { errorMessage = "Lütfen ad ve soyadınızı giriniz."; return }
        if selectedRole == "patient" {
            guard let ageVal = Int(age), ageVal >= 1, ageVal <= 120 else {
                errorMessage = "Lütfen geçerli bir yaş giriniz."
                return
            }
        } else {
            guard !hospitalName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, licenseNo.count >= 5 else {
                errorMessage = "Hastane adı ve en az 5 haneli tescil numarası zorunludur."
                return
            }
        }
        guard acceptedTerms else { errorMessage = "Bilgilendirme onayını işaretleyin."; return }

        isSaving = true
        errorMessage = nil
        IosDermaBridge.shared.completeProfile(
            role: selectedRole,
            city: city,
            fullName: cleanName,
            age: age,
            gender: gender,
            title: title,
            specialty: specialty,
            hospitalName: hospitalName,
            licenseNo: licenseNo,
            onSuccess: { updated in
                isSaving = false
                appState.updateSession(updated)
            },
            onError: { err in
                isSaving = false
                errorMessage = err
            }
        )
    }
}
