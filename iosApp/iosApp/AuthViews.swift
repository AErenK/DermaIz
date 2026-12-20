import SwiftUI
import Shared

struct LoginView: View {
    @EnvironmentObject var appState: DermaAppState
    @Environment(\.colorScheme) private var colorScheme

    @State private var selectedRole = "patient"
    @State private var email = ""
    @State private var password = ""
    @State private var showPassword = false
    @State private var isLoading = false
    @State private var errorMessage: String?
    @State private var showRegister = false
    @State private var haloPulse = false

    @FocusState private var focusedField: Field?
    @Namespace private var roleNamespace

    private enum Field {
        case email
        case password
    }

    var body: some View {
        NavigationStack {
            DermaBackdrop {
                ScrollView(showsIndicators: false) {
                    VStack(spacing: 24) {
                        // Brand Emblem & Wordmark
                        VStack(spacing: 12) {
                            ZStack {
                                // Outer soft breathing halo
                                Circle()
                                    .fill(
                                        RadialGradient(
                                            colors: [
                                                Color(red: 56/255, green: 189/255, blue: 248/255).opacity(colorScheme == .dark ? 0.34 : 0.28),
                                                .clear
                                            ],
                                            center: .center,
                                            startRadius: 16,
                                            endRadius: 64
                                        )
                                    )
                                    .frame(width: 118, height: 118)
                                    .scaleEffect(haloPulse ? 1.12 : 0.94)

                                // Specular glass badge
                                RoundedRectangle(cornerRadius: 26, style: .continuous)
                                    .fill(
                                        LinearGradient(
                                            colors: [
                                                Color(red: 14/255, green: 165/255, blue: 233/255),
                                                Color(red: 2/255, green: 102/255, blue: 199/255)
                                            ],
                                            startPoint: .topLeading,
                                            endPoint: .bottomTrailing
                                        )
                                    )
                                    .frame(width: 76, height: 76)
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 26, style: .continuous)
                                            .strokeBorder(
                                                LinearGradient(
                                                    colors: [.white.opacity(0.65), .white.opacity(0.10)],
                                                    startPoint: .topLeading,
                                                    endPoint: .bottomTrailing
                                                ),
                                                lineWidth: 1.2
                                            )
                                    )
                                    .shadow(color: Color(red: 2/255, green: 132/255, blue: 199/255).opacity(0.45), radius: 22, y: 10)

                                Image(systemName: "waveform.path.ecg")
                                    .font(.system(size: 30, weight: .semibold))
                                    .foregroundStyle(.white)
                            }
                            .frame(height: 92)

                            HStack(spacing: 6) {
                                Circle()
                                    .fill(Color(red: 56/255, green: 189/255, blue: 248/255))
                                    .frame(width: 6, height: 6)
                                Text("13 Sınıf • Hibrit Ensemble AI")
                                    .font(.caption2.weight(.semibold))
                                    .tracking(0.4)
                                    .foregroundStyle(DermaColors.secondaryAzure)
                            }
                            .padding(.horizontal, 12)
                            .padding(.vertical, 5)
                            .background(DermaColors.secondaryAzure.opacity(colorScheme == .dark ? 0.14 : 0.10), in: Capsule())
                            .overlay(
                                Capsule().strokeBorder(DermaColors.secondaryAzure.opacity(0.24), lineWidth: 0.75)
                            )

                            VStack(spacing: 6) {
                                Text("Dermaİz")
                                    .font(.system(size: 38, weight: .bold, design: .default))
                                    .tracking(-0.8)
                                    .foregroundStyle(DermaColors.primaryNavy)
                                Text("Klinik Teletriyaj & Ön Değerlendirme")
                                    .font(.subheadline.weight(.medium))
                                    .foregroundStyle(.secondary)
                            }
                        }
                        .padding(.top, 26)
                        .dermaAppear(delay: 0.04)

                        // Custom Liquid Glass Role Switcher
                        HStack(spacing: 4) {
                            roleTabButton(id: "patient", title: "Hasta Girişi", icon: "person.fill")
                            roleTabButton(id: "doctor", title: "Hekim Girişi", icon: "stethoscope")
                        }
                        .padding(4)
                        .background(.ultraThinMaterial, in: Capsule())
                        .overlay(
                            Capsule().strokeBorder(
                                colorScheme == .dark ? Color.white.opacity(0.14) : Color.black.opacity(0.06),
                                lineWidth: 1
                            )
                        )
                        .shadow(color: Color.black.opacity(colorScheme == .dark ? 0.25 : 0.04), radius: 12, y: 4)
                        .dermaAppear(delay: 0.12)

                        // Frosted Auth Card
                        GlassCard(cornerRadius: 26) {
                            VStack(spacing: 16) {
                                // Email Field
                                HStack(spacing: 11) {
                                    Image(systemName: "envelope")
                                        .font(.system(size: 15, weight: .medium))
                                        .foregroundStyle(focusedField == .email ? DermaColors.secondaryAzure : .secondary)
                                        .frame(width: 20)

                                    TextField(
                                        "",
                                        text: $email,
                                        prompt: Text(selectedRole == "patient" ? "E-Posta Adresi" : "Kurum E-Postası")
                                            .foregroundColor(colorScheme == .dark ? Color.white.opacity(0.45) : Color.black.opacity(0.38))
                                    )
                                    .textInputAutocapitalization(.never)
                                    .keyboardType(.emailAddress)
                                    .autocorrectionDisabled()
                                    .focused($focusedField, equals: .email)
                                    .submitLabel(.next)
                                    .onSubmit { focusedField = .password }
                                }
                                .padding(.horizontal, 14)
                                .frame(height: 52)
                                .background(inputBackground, in: RoundedRectangle(cornerRadius: 15, style: .continuous))
                                .overlay(
                                    RoundedRectangle(cornerRadius: 15, style: .continuous)
                                        .strokeBorder(
                                            focusedField == .email
                                                ? DermaColors.secondaryAzure.opacity(0.85)
                                                : (colorScheme == .dark ? Color.white.opacity(0.10) : Color.black.opacity(0.08)),
                                            lineWidth: focusedField == .email ? 1.5 : 1
                                        )
                                )
                                .animation(.easeOut(duration: 0.2), value: focusedField == .email)

                                // Password Field
                                HStack(spacing: 11) {
                                    Image(systemName: "lock")
                                        .font(.system(size: 15, weight: .medium))
                                        .foregroundStyle(focusedField == .password ? DermaColors.secondaryAzure : .secondary)
                                        .frame(width: 20)

                                    Group {
                                        if showPassword {
                                            TextField(
                                                "",
                                                text: $password,
                                                prompt: Text("Şifre")
                                                    .foregroundColor(colorScheme == .dark ? Color.white.opacity(0.45) : Color.black.opacity(0.38))
                                            )
                                            .textInputAutocapitalization(.never)
                                            .autocorrectionDisabled()
                                        } else {
                                            SecureField(
                                                "",
                                                text: $password,
                                                prompt: Text("Şifre")
                                                    .foregroundColor(colorScheme == .dark ? Color.white.opacity(0.45) : Color.black.opacity(0.38))
                                            )
                                        }
                                    }
                                    .focused($focusedField, equals: .password)
                                    .submitLabel(.go)
                                    .onSubmit { signIn() }

                                    Button {
                                        DermaHaptics.light()
                                        withAnimation(.easeInOut(duration: 0.18)) {
                                            showPassword.toggle()
                                        }
                                    } label: {
                                        Image(systemName: showPassword ? "eye.slash.fill" : "eye.fill")
                                            .font(.system(size: 15))
                                            .foregroundStyle(DermaColors.secondaryAzure.opacity(0.9))
                                    }
                                }
                                .padding(.horizontal, 14)
                                .frame(height: 52)
                                .background(inputBackground, in: RoundedRectangle(cornerRadius: 15, style: .continuous))
                                .overlay(
                                    RoundedRectangle(cornerRadius: 15, style: .continuous)
                                        .strokeBorder(
                                            focusedField == .password
                                                ? DermaColors.secondaryAzure.opacity(0.85)
                                                : (colorScheme == .dark ? Color.white.opacity(0.10) : Color.black.opacity(0.08)),
                                            lineWidth: focusedField == .password ? 1.5 : 1
                                        )
                                )
                                .animation(.easeOut(duration: 0.2), value: focusedField == .password)

                                if let errorMessage {
                                    HStack(spacing: 8) {
                                        Image(systemName: "exclamationmark.triangle.fill")
                                            .font(.caption)
                                        Text(errorMessage)
                                            .font(.footnote.weight(.medium))
                                    }
                                    .foregroundStyle(DermaColors.danger)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .padding(11)
                                    .background(DermaColors.danger.opacity(0.12), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                                            .strokeBorder(DermaColors.danger.opacity(0.25), lineWidth: 0.75)
                                    )
                                    .transition(.opacity.combined(with: .move(edge: .top)))
                                }

                                // Primary Sign In CTA
                                Button {
                                    focusedField = nil
                                    signIn()
                                } label: {
                                    HStack(spacing: 8) {
                                        if isLoading {
                                            ProgressView().tint(.white)
                                        } else {
                                            Text("Giriş Yap")
                                                .font(.headline.weight(.semibold))
                                            Image(systemName: "arrow.right")
                                                .font(.subheadline.weight(.bold))
                                        }
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 52)
                                    .background(
                                        LinearGradient(
                                            colors: [
                                                Color(red: 14/255, green: 165/255, blue: 233/255),
                                                Color(red: 2/255, green: 112/255, blue: 204/255)
                                            ],
                                            startPoint: .topLeading,
                                            endPoint: .bottomTrailing
                                        ),
                                        in: RoundedRectangle(cornerRadius: 16, style: .continuous)
                                    )
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                                            .strokeBorder(Color.white.opacity(0.22), lineWidth: 0.75)
                                    )
                                    .shadow(color: Color(red: 2/255, green: 132/255, blue: 199/255).opacity(0.38), radius: 14, y: 7)
                                    .foregroundStyle(.white)
                                }
                                .buttonStyle(DermaSpringButtonStyle())
                                .disabled(isLoading)
                                .padding(.top, 2)

                                HStack(spacing: 12) {
                                    Rectangle()
                                        .fill(colorScheme == .dark ? Color.white.opacity(0.10) : Color.black.opacity(0.08))
                                        .frame(height: 1)
                                    Text("veya")
                                        .font(.caption.weight(.medium))
                                        .foregroundStyle(.secondary)
                                    Rectangle()
                                        .fill(colorScheme == .dark ? Color.white.opacity(0.10) : Color.black.opacity(0.08))
                                        .frame(height: 1)
                                }
                                .padding(.vertical, 2)

                                // Google Sign In
                                Button {
                                    focusedField = nil
                                    errorMessage = nil
                                    IosDermaBridge.shared.signInWithGoogle { err in
                                        self.errorMessage = err
                                    }
                                } label: {
                                    HStack(spacing: 9) {
                                        Image(systemName: "g.circle.fill")
                                            .font(.title3)
                                            .foregroundStyle(DermaColors.secondaryAzure)
                                        Text("Google ile Devam Et")
                                            .font(.subheadline.weight(.semibold))
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 48)
                                    .background(
                                        colorScheme == .dark ? Color.white.opacity(0.06) : Color.white.opacity(0.85),
                                        in: RoundedRectangle(cornerRadius: 15, style: .continuous)
                                    )
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 15, style: .continuous)
                                            .strokeBorder(
                                                colorScheme == .dark ? Color.white.opacity(0.14) : Color.black.opacity(0.10),
                                                lineWidth: 1
                                            )
                                    )
                                    .foregroundStyle(.primary)
                                }
                                .buttonStyle(DermaSpringButtonStyle())
                                .disabled(isLoading)
                            }
                            .padding(.vertical, 4)
                        }
                        .dermaAppear(delay: 0.20)

                        // Register Prompt
                        HStack(spacing: 5) {
                            Text("Hesabınız yok mu?")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                            Button("Yeni Hesap Oluştur") {
                                DermaHaptics.light()
                                showRegister = true
                            }
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(DermaColors.secondaryAzure)
                        }
                        .dermaAppear(delay: 0.28)

                        // Minimal Clinical Trust Footer
                        HStack(spacing: 6) {
                            Image(systemName: "checkmark.shield.fill")
                                .font(.caption2)
                                .foregroundStyle(DermaColors.secondaryAzure.opacity(0.85))
                            Text("Güvenli Oturum • Kesin tıbbi tanı yerine geçmez")
                                .font(.caption2)
                                .foregroundStyle(.secondary.opacity(0.85))
                        }
                        .padding(.top, 6)
                        .padding(.bottom, 16)
                        .dermaAppear(delay: 0.34)
                    }
                    .padding(.horizontal, 22)
                }
                .scrollDismissesKeyboard(.interactively)
                .contentShape(Rectangle())
                .onTapGesture {
                    focusedField = nil
                }
            }
            .navigationBarHidden(true)
            .sheet(isPresented: $showRegister) {
                RegisterView()
            }
            .onAppear {
                withAnimation(.easeInOut(duration: 2.8).repeatForever(autoreverses: true)) {
                    haloPulse = true
                }
            }
        }
    }

    private var inputBackground: Color {
        colorScheme == .dark ? Color.white.opacity(0.065) : Color.white.opacity(0.90)
    }

    @ViewBuilder
    private func roleTabButton(id: String, title: String, icon: String) -> some View {
        let isSelected = selectedRole == id
        Button {
            guard selectedRole != id else { return }
            DermaHaptics.light()
            withAnimation(.spring(response: 0.34, dampingFraction: 0.78)) {
                selectedRole = id
                errorMessage = nil
            }
        } label: {
            HStack(spacing: 6) {
                Image(systemName: icon)
                    .font(.caption.weight(.semibold))
                Text(title)
                    .font(.subheadline.weight(isSelected ? .semibold : .medium))
            }
            .foregroundStyle(isSelected ? (colorScheme == .dark ? .white : DermaColors.primaryNavy) : .secondary)
            .frame(maxWidth: .infinity)
            .frame(height: 40)
            .background {
                if isSelected {
                    Capsule()
                        .fill(colorScheme == .dark ? Color.white.opacity(0.16) : Color.white)
                        .overlay(
                            Capsule().strokeBorder(
                                colorScheme == .dark ? Color.white.opacity(0.20) : Color.black.opacity(0.05),
                                lineWidth: 0.75
                            )
                        )
                        .shadow(color: Color.black.opacity(colorScheme == .dark ? 0.28 : 0.08), radius: 8, y: 2)
                        .matchedGeometryEffect(id: "rolePill", in: roleNamespace)
                }
            }
        }
        .buttonStyle(.plain)
    }

    private func signIn() {
        let clean = email.trimmingCharacters(in: .whitespacesAndNewlines)
        guard clean.contains("@"), clean.contains(".") else {
            DermaHaptics.error()
            withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
                errorMessage = "Lütfen geçerli bir e-posta adresi giriniz."
            }
            return
        }
        guard password.count >= 6 else {
            DermaHaptics.error()
            withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
                errorMessage = "Şifreniz en az 6 karakter olmalıdır."
            }
            return
        }
        isLoading = true
        errorMessage = nil
        IosDermaBridge.shared.signInWithEmail(
            email: clean,
            password: password,
            expectedRole: selectedRole,
            onSuccess: { state in
                DermaHaptics.success()
                isLoading = false
                appState.updateSession(state)
            },
            onError: { err in
                DermaHaptics.error()
                isLoading = false
                withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
                    errorMessage = err
                }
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
