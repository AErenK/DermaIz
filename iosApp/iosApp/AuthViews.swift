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
    @State private var showForgotPassword = false
    @State private var resetEmail = ""
    @State private var resetStatus: String?
    @State private var isResetting = false

    @State private var sheetAppeared = false
    @State private var heroFloat = false
    @State private var orbDrift = false

    @FocusState private var focusedField: Field?
    @Namespace private var roleNamespace

    private enum Field {
        case email
        case password
    }

    var body: some View {
        NavigationStack {
            ZStack(alignment: .top) {
                heroBackground
                    .ignoresSafeArea()

                ScrollView(showsIndicators: false) {
                    VStack(spacing: 0) {
                        // Top Brand Hero
                        heroSection
                            .padding(.horizontal, 24)
                            .padding(.top, 18)
                            .padding(.bottom, 30)

                        // Overlapping Modern Bottom Sheet
                        VStack(spacing: 18) {
                            // Centered Title & Register Link
                            VStack(spacing: 6) {
                                Text("Giriş Yap")
                                    .font(.system(size: 28, weight: .bold))
                                    .tracking(-0.5)
                                    .foregroundStyle(colorScheme == .dark ? .white : DermaColors.primaryNavy)

                                HStack(spacing: 4) {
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
                            }
                            .padding(.top, 6)

                            // Animated Pill Role Switcher
                            HStack(spacing: 4) {
                                roleTabButton(id: "patient", title: "Hasta Girişi", icon: "person.fill")
                                roleTabButton(id: "doctor", title: "Hekim Girişi", icon: "stethoscope")
                            }
                            .padding(4)
                            .background(
                                colorScheme == .dark
                                    ? Color.white.opacity(0.08)
                                    : Color(red: 241/255, green: 245/255, blue: 249/255),
                                in: Capsule()
                            )

                            // Input Fields
                            VStack(spacing: 13) {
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
                                .padding(.horizontal, 16)
                                .frame(height: 54)
                                .background(inputBackground, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                                .overlay(
                                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                                        .strokeBorder(
                                            focusedField == .email
                                                ? DermaColors.secondaryAzure.opacity(0.85)
                                                : inputBorder,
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
                                .padding(.horizontal, 16)
                                .frame(height: 54)
                                .background(inputBackground, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                                .overlay(
                                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                                        .strokeBorder(
                                            focusedField == .password
                                                ? DermaColors.secondaryAzure.opacity(0.85)
                                                : inputBorder,
                                            lineWidth: focusedField == .password ? 1.5 : 1
                                        )
                                )
                                .animation(.easeOut(duration: 0.2), value: focusedField == .password)
                            }

                            if let errorMessage {
                                HStack(spacing: 8) {
                                    Image(systemName: "exclamationmark.triangle.fill")
                                        .font(.caption)
                                    Text(errorMessage)
                                        .font(.footnote.weight(.medium))
                                }
                                .foregroundStyle(DermaColors.danger)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(12)
                                .background(DermaColors.danger.opacity(0.12), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                                .overlay(
                                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                                        .strokeBorder(DermaColors.danger.opacity(0.25), lineWidth: 0.75)
                                )
                                .transition(.opacity.combined(with: .move(edge: .top)))
                            }

                            HStack {
                                Spacer()
                                Button("Şifremi Unuttum?") {
                                    DermaHaptics.light()
                                    resetEmail = email
                                    resetStatus = nil
                                    showForgotPassword = true
                                }
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(DermaColors.secondaryAzure)
                            }
                            .padding(.top, -4)

                            // Primary Gradient Button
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
                            .padding(.top, 2)

                            // Divider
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

                            // Google Sign In Button
                            Button {
                                focusedField = nil
                                errorMessage = nil
                                IosDermaBridge.shared.signInWithGoogle { err in
                                    self.errorMessage = err
                                }
                            } label: {
                                HStack(spacing: 10) {
                                    Image(systemName: "g.circle.fill")
                                        .font(.title3)
                                        .foregroundStyle(DermaColors.secondaryAzure)
                                    Text("Google ile Devam Et")
                                        .font(.subheadline.weight(.semibold))
                                }
                                .frame(maxWidth: .infinity)
                                .frame(height: 50)
                                .background(
                                    colorScheme == .dark ? Color.white.opacity(0.07) : Color.white,
                                    in: RoundedRectangle(cornerRadius: 25, style: .continuous)
                                )
                                .overlay(
                                    RoundedRectangle(cornerRadius: 25, style: .continuous)
                                        .strokeBorder(
                                            colorScheme == .dark ? Color.white.opacity(0.14) : Color.black.opacity(0.10),
                                            lineWidth: 1
                                        )
                                )
                                .foregroundStyle(.primary)
                            }
                            .buttonStyle(DermaSpringButtonStyle())
                            .disabled(isLoading)

                            // Minimal Clinical Trust Footer
                            HStack(spacing: 6) {
                                Image(systemName: "checkmark.shield.fill")
                                    .font(.caption2)
                                    .foregroundStyle(DermaColors.secondaryAzure.opacity(0.85))
                                Text("Güvenli Oturum • Kesin tıbbi tanı yerine geçmez")
                                    .font(.caption2)
                                    .foregroundStyle(.secondary.opacity(0.85))
                            }
                            .padding(.top, 8)
                            .padding(.bottom, 12)
                        }
                        .padding(.horizontal, 24)
                        .padding(.top, 26)
                        .padding(.bottom, 34)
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
                        .offset(y: sheetAppeared ? 0 : 48)
                        .opacity(sheetAppeared ? 1 : 0)
                    }
                    .frame(minHeight: UIScreen.main.bounds.height - 60, alignment: .bottom)
                }
                .scrollDismissesKeyboard(.interactively)
                .contentShape(Rectangle())
                .onTapGesture {
                    focusedField = nil
                }
                .ignoresSafeArea(edges: .bottom)
            }
            .navigationBarHidden(true)
            .sheet(isPresented: $showRegister) {
                RegisterView()
            }
            .sheet(isPresented: $showForgotPassword) {
                NavigationStack {
                    VStack(spacing: 16) {
                        Text("Kayıtlı e-posta adresinizi girin; şifre sıfırlama bağlantısını gönderelim.")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                            .frame(maxWidth: .infinity, alignment: .leading)

                        TextField("E-Posta Adresi", text: $resetEmail)
                            .textInputAutocapitalization(.never)
                            .keyboardType(.emailAddress)
                            .autocorrectionDisabled()
                            .padding(.horizontal, 16)
                            .frame(height: 52)
                            .background(inputBackground, in: RoundedRectangle(cornerRadius: 16, style: .continuous))

                        if let resetStatus {
                            Text(resetStatus)
                                .font(.footnote.weight(.medium))
                                .foregroundStyle(resetStatus.contains("gönderildi") ? DermaColors.success : DermaColors.danger)
                                .frame(maxWidth: .infinity, alignment: .leading)
                        }

                        DermaGradientPillButton(title: "Sıfırlama Bağlantısı Gönder", isLoading: isResetting, showArrow: false) {
                            isResetting = true
                            resetStatus = nil
                            IosDermaBridge.shared.sendPasswordReset(
                                email: resetEmail,
                                onSuccess: { msg in
                                    isResetting = false
                                    resetStatus = msg
                                    DermaHaptics.success()
                                },
                                onError: { err in
                                    isResetting = false
                                    resetStatus = err
                                    DermaHaptics.error()
                                }
                            )
                        }

                        Spacer()
                    }
                    .padding(24)
                    .navigationTitle("Şifre Sıfırlama")
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button("Kapat") { showForgotPassword = false }
                        }
                    }
                }
                .presentationDetents([.medium])
            }
            .onAppear {
                withAnimation(.spring(response: 0.62, dampingFraction: 0.84)) {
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

    private var heroBackground: some View {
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

            // Animated decorative circles & glow orbs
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

            // Solid lower fill behind sheet so bounce scroll never shows mismatch
            VStack {
                Spacer()
                sheetBackground
                    .frame(height: 220)
            }
        }
    }

    private var heroSection: some View {
        VStack(alignment: .leading, spacing: 18) {
            // Top bar: Brand + AI Badge
            HStack(spacing: 12) {
                Image("DermaIzLogo")
                    .resizable()
                    .scaledToFill()
                    .frame(width: 48, height: 48)
                    .clipShape(RoundedRectangle(cornerRadius: 15, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: 15, style: .continuous)
                            .strokeBorder(Color.white.opacity(0.45), lineWidth: 1)
                    )
                    .shadow(color: .black.opacity(0.20), radius: 10, y: 5)
                    .offset(y: heroFloat ? -3 : 3)

                VStack(alignment: .leading, spacing: 2) {
                    Text("Dermaİz")
                        .font(.system(size: 22, weight: .bold))
                        .tracking(-0.4)
                        .foregroundStyle(.white)
                    Text("Klinik Teletriyaj")
                        .font(.caption.weight(.medium))
                        .foregroundStyle(.white.opacity(0.80))
                }

                Spacer()

                HStack(spacing: 5) {
                    Circle()
                        .fill(Color(red: 125/255, green: 211/255, blue: 252/255))
                        .frame(width: 6, height: 6)
                    Text("19 Sınıf • v5 AI")
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(.white)
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(Color.white.opacity(0.16), in: Capsule())
                .overlay(Capsule().strokeBorder(Color.white.opacity(0.28), lineWidth: 0.75))
            }

            // Dynamic Role-based Headline
            VStack(alignment: .leading, spacing: 8) {
                Text(selectedRole == "patient"
                     ? "Cilt sağlığınız için\nakıllı ön değerlendirme."
                     : "Klinik triyaj ve vaka\nyönetimine hızla ulaşın.")
                    .font(.system(size: 26, weight: .bold))
                    .tracking(-0.5)
                    .lineSpacing(3)
                    .foregroundStyle(.white)
                    .id(selectedRole)
                    .transition(.opacity.combined(with: .offset(y: 6)))

                Text(selectedRole == "patient"
                     ? "Fotoğraf yükleyin, saniyeler içinde risk analizi alın."
                     : "Öncelikli vakaları inceleyin ve değerlendirme paylaşın.")
                    .font(.subheadline)
                    .foregroundStyle(.white.opacity(0.84))
            }
            .animation(.spring(response: 0.36, dampingFraction: 0.82), value: selectedRole)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var sheetBackground: Color {
        colorScheme == .dark
            ? Color(red: 15/255, green: 23/255, blue: 42/255)
            : .white
    }

    private var inputBackground: Color {
        colorScheme == .dark
            ? Color.white.opacity(0.07)
            : Color(red: 244/255, green: 246/255, blue: 250/255)
    }

    private var inputBorder: Color {
        colorScheme == .dark
            ? Color.white.opacity(0.10)
            : Color.black.opacity(0.05)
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
    @Environment(\.colorScheme) private var colorScheme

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
    @State private var showPassword = false
    @State private var acceptedTerms = false

    @State private var isLoading = false
    @State private var errorMessage: String?
    @State private var successMessage: String?

    @Namespace private var roleNamespace

    private let titles = ["Uzm. Dr.", "Dr. Öğr. Üyesi", "Doç. Dr.", "Prof. Dr.", "Asistan Dr."]
    private let specialties = ["Dermatoloji", "Aile Hekimliği", "Plastik Cerrahi"]
    private let genders = ["Kadın", "Erkek", "Belirtmek istemiyorum"]

    private var fieldBg: Color {
        colorScheme == .dark ? Color.white.opacity(0.07) : Color(red: 244/255, green: 246/255, blue: 250/255)
    }

    private var fieldBorder: Color {
        colorScheme == .dark ? Color.white.opacity(0.10) : Color.black.opacity(0.05)
    }

    var body: some View {
        NavigationStack {
            DermaHeroSheetScaffold(
                title: "Hesap Oluştur",
                subtitle: selectedRole == "patient"
                    ? "Hızlı ön değerlendirme ve şehir bazlı hekim eşleştirmesi için bilgilerinizi girin."
                    : "Triyaj havuzunda hastalar tarafından seçilebilmek için kurum bilgilerinizi ekleyin.",
                badgeText: "Yeni Kayıt",
                onBack: { dismiss() },
                trailingAction: { EmptyView() }
            ) {
                // Header link back to login
                HStack(spacing: 4) {
                    Text("Zaten hesabınız var mı?")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                    Button("Giriş yapın") {
                        DermaHaptics.light()
                        dismiss()
                    }
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(DermaColors.secondaryAzure)
                }

                // Pill Role Switcher
                HStack(spacing: 4) {
                    registerRoleTab(id: "patient", title: "Hasta Kaydı", icon: "person.fill")
                    registerRoleTab(id: "doctor", title: "Hekim Kaydı", icon: "stethoscope")
                }
                .padding(4)
                .background(
                    colorScheme == .dark
                        ? Color.white.opacity(0.08)
                        : Color(red: 241/255, green: 245/255, blue: 249/255),
                    in: Capsule()
                )

                // Section 1: Personal / Doctor Info
                VStack(alignment: .leading, spacing: 12) {
                    Text(selectedRole == "patient" ? "1. Kişisel Bilgiler" : "1. Hekim & Kurum Bilgileri")
                        .font(.subheadline.weight(.bold))
                        .foregroundStyle(DermaColors.primaryNavy)

                    if selectedRole == "doctor" {
                        VStack(alignment: .leading, spacing: 6) {
                            Text("Unvan").font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                            ScrollView(.horizontal, showsIndicators: false) {
                                HStack(spacing: 8) {
                                    ForEach(titles, id: \.self) { t in
                                        chipButton(label: t, isSelected: title == t) { title = t }
                                    }
                                }
                            }
                        }
                    }

                    styledField(icon: "person", placeholder: "Ad Soyad", text: $fullName)

                    Button {
                        DermaHaptics.light()
                        showCityPicker = true
                    } label: {
                        HStack(spacing: 11) {
                            Image(systemName: "mappin.and.ellipse")
                                .font(.system(size: 15, weight: .medium))
                                .foregroundStyle(.secondary)
                                .frame(width: 20)
                            Text(selectedRole == "doctor" ? "Görev Şehri" : "Şehir")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                            Spacer()
                            Text(city)
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(DermaColors.secondaryAzure)
                            Image(systemName: "chevron.right")
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(.secondary)
                        }
                        .padding(.horizontal, 16)
                        .frame(height: 52)
                        .background(fieldBg, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(fieldBorder, lineWidth: 1))
                    }
                    .buttonStyle(.plain)

                    if selectedRole == "patient" {
                        styledField(icon: "number", placeholder: "Yaş", text: $age, keyboard: .numberPad)

                        VStack(alignment: .leading, spacing: 6) {
                            Text("Cinsiyet").font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                            HStack(spacing: 8) {
                                ForEach(genders, id: \.self) { g in
                                    chipButton(label: g, isSelected: gender == g) { gender = g }
                                }
                            }
                        }
                    } else {
                        VStack(alignment: .leading, spacing: 6) {
                            Text("Uzmanlık Alanı").font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                            ScrollView(.horizontal, showsIndicators: false) {
                                HStack(spacing: 8) {
                                    ForEach(specialties, id: \.self) { sp in
                                        chipButton(label: sp, isSelected: specialty == sp) { specialty = sp }
                                    }
                                }
                            }
                        }
                        styledField(icon: "building.2", placeholder: "Hastane / Kurum Adı", text: $hospitalName)
                        styledField(icon: "checkmark.seal", placeholder: "Diploma / ÇKYS Tescil No", text: $licenseNo, keyboard: .numberPad)
                    }
                }

                // Section 2: Security
                VStack(alignment: .leading, spacing: 12) {
                    Text("2. Hesap Güvenliği")
                        .font(.subheadline.weight(.bold))
                        .foregroundStyle(DermaColors.primaryNavy)

                    styledField(
                        icon: "envelope",
                        placeholder: selectedRole == "patient" ? "E-Posta Adresi" : "Kurum E-Postası",
                        text: $email,
                        keyboard: .emailAddress,
                        autocap: .never
                    )

                    HStack(spacing: 11) {
                        Image(systemName: "lock")
                            .font(.system(size: 15, weight: .medium))
                            .foregroundStyle(.secondary)
                            .frame(width: 20)
                        Group {
                            if showPassword {
                                TextField("Şifre (En az 6 karakter)", text: $password)
                                    .textInputAutocapitalization(.never)
                                    .autocorrectionDisabled()
                            } else {
                                SecureField("Şifre (En az 6 karakter)", text: $password)
                            }
                        }
                        Button {
                            withAnimation(.easeInOut(duration: 0.16)) { showPassword.toggle() }
                        } label: {
                            Image(systemName: showPassword ? "eye.slash.fill" : "eye.fill")
                                .font(.system(size: 15))
                                .foregroundStyle(DermaColors.secondaryAzure)
                        }
                    }
                    .padding(.horizontal, 16)
                    .frame(height: 52)
                    .background(fieldBg, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(fieldBorder, lineWidth: 1))

                    HStack(spacing: 11) {
                        Image(systemName: "lock.shield")
                            .font(.system(size: 15, weight: .medium))
                            .foregroundStyle(.secondary)
                            .frame(width: 20)
                        if showPassword {
                            TextField("Şifre Tekrar", text: $confirmPassword)
                                .textInputAutocapitalization(.never)
                                .autocorrectionDisabled()
                        } else {
                            SecureField("Şifre Tekrar", text: $confirmPassword)
                        }
                    }
                    .padding(.horizontal, 16)
                    .frame(height: 52)
                    .background(fieldBg, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(fieldBorder, lineWidth: 1))
                }

                Toggle(isOn: $acceptedTerms) {
                    Text("Dermaİz'in kesin tanı koymadığını, ön triyaj destek sistemi olduğunu onaylıyorum.")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                .tint(DermaColors.secondaryAzure)

                if let errorMessage {
                    bannerView(text: errorMessage, color: DermaColors.danger, icon: "exclamationmark.triangle.fill")
                }

                if let successMessage {
                    bannerView(text: successMessage, color: DermaColors.success, icon: "checkmark.circle.fill")
                }

                DermaGradientPillButton(title: "Kayıt Ol", isLoading: isLoading) {
                    submit()
                }
                .padding(.top, 4)
            }
            .navigationBarHidden(true)
            .sheet(isPresented: $showCityPicker) {
                CityPickerSheet(selectedCity: $city)
            }
        }
    }

    private func registerRoleTab(id: String, title: String, icon: String) -> some View {
        let isSelected = selectedRole == id
        return Button {
            guard selectedRole != id else { return }
            DermaHaptics.light()
            withAnimation(.spring(response: 0.34, dampingFraction: 0.78)) {
                selectedRole = id
                errorMessage = nil
            }
        } label: {
            HStack(spacing: 6) {
                Image(systemName: icon).font(.caption.weight(.semibold))
                Text(title).font(.subheadline.weight(isSelected ? .semibold : .medium))
            }
            .foregroundStyle(isSelected ? (colorScheme == .dark ? .white : DermaColors.primaryNavy) : .secondary)
            .frame(maxWidth: .infinity)
            .frame(height: 40)
            .background {
                if isSelected {
                    Capsule()
                        .fill(colorScheme == .dark ? Color.white.opacity(0.16) : Color.white)
                        .shadow(color: Color.black.opacity(colorScheme == .dark ? 0.28 : 0.08), radius: 8, y: 2)
                        .matchedGeometryEffect(id: "regRolePill", in: roleNamespace)
                }
            }
        }
        .buttonStyle(.plain)
    }

    private func chipButton(label: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button {
            DermaHaptics.light()
            withAnimation(.spring(response: 0.26, dampingFraction: 0.8)) { action() }
        } label: {
            Text(label)
                .font(.caption.weight(.semibold))
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(
                    isSelected ? DermaColors.secondaryAzure : fieldBg,
                    in: Capsule()
                )
                .foregroundStyle(isSelected ? .white : DermaColors.primaryNavy)
        }
        .buttonStyle(.plain)
    }

    private func styledField(
        icon: String,
        placeholder: String,
        text: Binding<String>,
        keyboard: UIKeyboardType = .default,
        autocap: TextInputAutocapitalization = .words
    ) -> some View {
        HStack(spacing: 11) {
            Image(systemName: icon)
                .font(.system(size: 15, weight: .medium))
                .foregroundStyle(.secondary)
                .frame(width: 20)
            TextField(placeholder, text: text)
                .keyboardType(keyboard)
                .textInputAutocapitalization(autocap)
                .autocorrectionDisabled(keyboard == .emailAddress)
        }
        .padding(.horizontal, 16)
        .frame(height: 52)
        .background(fieldBg, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(fieldBorder, lineWidth: 1))
    }

    private func bannerView(text: String, color: Color, icon: String) -> some View {
        HStack(spacing: 8) {
            Image(systemName: icon).font(.caption)
            Text(text).font(.footnote.weight(.medium))
        }
        .foregroundStyle(color)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(12)
        .background(color.opacity(0.12), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).strokeBorder(color.opacity(0.25), lineWidth: 0.75))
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
                DermaHaptics.success()
                isLoading = false
                successMessage = msg
            },
            onError: { err in
                DermaHaptics.error()
                isLoading = false
                errorMessage = err
            }
        )
    }
}

struct CompleteProfileView: View {
    @EnvironmentObject var appState: DermaAppState
    @Environment(\.colorScheme) private var colorScheme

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

    @Namespace private var roleNamespace

    private let titles = ["Uzm. Dr.", "Dr. Öğr. Üyesi", "Doç. Dr.", "Prof. Dr.", "Asistan Dr."]
    private let specialties = ["Dermatoloji", "Aile Hekimliği", "Plastik Cerrahi"]
    private let genders = ["Kadın", "Erkek", "Belirtmek istemiyorum"]

    private var fieldBg: Color {
        colorScheme == .dark ? Color.white.opacity(0.07) : Color(red: 244/255, green: 246/255, blue: 250/255)
    }

    private var fieldBorder: Color {
        colorScheme == .dark ? Color.white.opacity(0.10) : Color.black.opacity(0.05)
    }

    var body: some View {
        NavigationStack {
            DermaHeroSheetScaffold(
                title: "Profili Tamamla",
                subtitle: "Google hesabınız doğrulandı (\(appState.session.email)). Devam etmek için rol ve şehir bilgilerinizi seçin.",
                badgeText: "Son Adım",
                onBack: nil,
                trailingAction: {
                    Button {
                        appState.signOut()
                    } label: {
                        Text("Çıkış")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 6)
                            .background(Color.white.opacity(0.18), in: Capsule())
                    }
                    .buttonStyle(DermaSpringButtonStyle())
                }
            ) {
                HStack(spacing: 4) {
                    profileRoleTab(id: "patient", title: "Hasta Hesabı", icon: "person.fill")
                    profileRoleTab(id: "doctor", title: "Hekim Hesabı", icon: "stethoscope")
                }
                .padding(4)
                .background(
                    colorScheme == .dark
                        ? Color.white.opacity(0.08)
                        : Color(red: 241/255, green: 245/255, blue: 249/255),
                    in: Capsule()
                )

                if selectedRole == "doctor" {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Unvan").font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(titles, id: \.self) { t in
                                    chipButton(label: t, isSelected: title == t) { title = t }
                                }
                            }
                        }
                    }
                }

                styledField(icon: "person", placeholder: "Ad Soyad", text: $fullName)

                Button {
                    DermaHaptics.light()
                    showCityPicker = true
                } label: {
                    HStack(spacing: 11) {
                        Image(systemName: "mappin.and.ellipse")
                            .font(.system(size: 15, weight: .medium))
                            .foregroundStyle(.secondary)
                            .frame(width: 20)
                        Text(selectedRole == "doctor" ? "Görev Şehri" : "Şehir")
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                        Spacer()
                        Text(city)
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(DermaColors.secondaryAzure)
                        Image(systemName: "chevron.right")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(.secondary)
                    }
                    .padding(.horizontal, 16)
                    .frame(height: 52)
                    .background(fieldBg, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(fieldBorder, lineWidth: 1))
                }
                .buttonStyle(.plain)

                if selectedRole == "patient" {
                    styledField(icon: "number", placeholder: "Yaş", text: $age, keyboard: .numberPad)
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Cinsiyet").font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                        HStack(spacing: 8) {
                            ForEach(genders, id: \.self) { g in
                                chipButton(label: g, isSelected: gender == g) { gender = g }
                            }
                        }
                    }
                } else {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Uzmanlık Alanı").font(.caption.weight(.semibold)).foregroundStyle(.secondary)
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(specialties, id: \.self) { sp in
                                    chipButton(label: sp, isSelected: specialty == sp) { specialty = sp }
                                }
                            }
                        }
                    }
                    styledField(icon: "building.2", placeholder: "Hastane / Kurum Adı", text: $hospitalName)
                    styledField(icon: "checkmark.seal", placeholder: "Diploma / ÇKYS Tescil No", text: $licenseNo, keyboard: .numberPad)
                }

                Toggle(isOn: $acceptedTerms) {
                    Text("Dermaİz'in kesin tanı koymadığını, ön triyaj destek sistemi olduğunu onaylıyorum.")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                .tint(DermaColors.secondaryAzure)

                if let errorMessage {
                    HStack(spacing: 8) {
                        Image(systemName: "exclamationmark.triangle.fill").font(.caption)
                        Text(errorMessage).font(.footnote.weight(.medium))
                    }
                    .foregroundStyle(DermaColors.danger)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(12)
                    .background(DermaColors.danger.opacity(0.12), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                }

                DermaGradientPillButton(title: "Kaydı Tamamla ve Devam Et", isLoading: isSaving) {
                    save()
                }
                .padding(.top, 4)
            }
            .navigationBarHidden(true)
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

    private func profileRoleTab(id: String, title: String, icon: String) -> some View {
        let isSelected = selectedRole == id
        return Button {
            guard selectedRole != id else { return }
            DermaHaptics.light()
            withAnimation(.spring(response: 0.34, dampingFraction: 0.78)) {
                selectedRole = id
                errorMessage = nil
            }
        } label: {
            HStack(spacing: 6) {
                Image(systemName: icon).font(.caption.weight(.semibold))
                Text(title).font(.subheadline.weight(isSelected ? .semibold : .medium))
            }
            .foregroundStyle(isSelected ? (colorScheme == .dark ? .white : DermaColors.primaryNavy) : .secondary)
            .frame(maxWidth: .infinity)
            .frame(height: 40)
            .background {
                if isSelected {
                    Capsule()
                        .fill(colorScheme == .dark ? Color.white.opacity(0.16) : Color.white)
                        .shadow(color: Color.black.opacity(colorScheme == .dark ? 0.28 : 0.08), radius: 8, y: 2)
                        .matchedGeometryEffect(id: "profileRolePill", in: roleNamespace)
                }
            }
        }
        .buttonStyle(.plain)
    }

    private func chipButton(label: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button {
            DermaHaptics.light()
            withAnimation(.spring(response: 0.26, dampingFraction: 0.8)) { action() }
        } label: {
            Text(label)
                .font(.caption.weight(.semibold))
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(
                    isSelected ? DermaColors.secondaryAzure : fieldBg,
                    in: Capsule()
                )
                .foregroundStyle(isSelected ? .white : DermaColors.primaryNavy)
        }
        .buttonStyle(.plain)
    }

    private func styledField(
        icon: String,
        placeholder: String,
        text: Binding<String>,
        keyboard: UIKeyboardType = .default
    ) -> some View {
        HStack(spacing: 11) {
            Image(systemName: icon)
                .font(.system(size: 15, weight: .medium))
                .foregroundStyle(.secondary)
                .frame(width: 20)
            TextField(placeholder, text: text)
                .keyboardType(keyboard)
        }
        .padding(.horizontal, 16)
        .frame(height: 52)
        .background(fieldBg, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(fieldBorder, lineWidth: 1))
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
                DermaHaptics.success()
                isSaving = false
                appState.updateSession(updated)
            },
            onError: { err in
                DermaHaptics.error()
                isSaving = false
                errorMessage = err
            }
        )
    }
}
