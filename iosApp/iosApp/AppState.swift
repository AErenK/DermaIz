import Foundation
import SwiftUI
import Shared

enum DermaThemeMode: String, CaseIterable, Identifiable {
    case system = "system"
    case light = "light"
    case dark = "dark"

    var id: String { rawValue }

    var title: String {
        switch self {
        case .system: return "Sistem"
        case .light: return "Açık"
        case .dark: return "Koyu"
        }
    }

    var colorScheme: ColorScheme? {
        switch self {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}

struct PatientHealthProfile: Codable, Equatable {
    var skinType: String = "Tip III (Orta / Buğday)"
    var sunExposure: String = "Orta"
    var usesSunscreen: Bool = false
    var familySkinCancer: Bool = false
    var previousLesionRemoval: Bool = false
    var chronicConditions: String = ""
    var allergiesAndMeds: String = ""
    var bloodType: String = "Belirtilmedi"
    var emergencyContact: String = ""
}

struct DermaAppSettings: Codable, Equatable {
    var hapticsEnabled: Bool = true
    var autoCropOnPick: Bool = true
    var showCaptureTips: Bool = true
    var highQualityUpload: Bool = false
    var remindersEnabled: Bool = true
}

@MainActor
final class DermaAppState: ObservableObject {
    @Published var session: IosSessionState = IosDermaBridge.shared.getCurrentSessionState()
    @Published var isCheckingAuth: Bool = false

    @Published var themeMode: DermaThemeMode {
        didSet {
            UserDefaults.standard.set(themeMode.rawValue, forKey: "derma_theme_mode")
        }
    }

    @Published var healthProfile: PatientHealthProfile {
        didSet {
            if let data = try? JSONEncoder().encode(healthProfile) {
                UserDefaults.standard.set(data, forKey: "derma_health_profile_\(session.userId)")
            }
        }
    }

    @Published var settings: DermaAppSettings {
        didSet {
            if let data = try? JSONEncoder().encode(settings) {
                UserDefaults.standard.set(data, forKey: "derma_app_settings")
            }
        }
    }

    init() {
        let savedTheme = UserDefaults.standard.string(forKey: "derma_theme_mode") ?? "system"
        self.themeMode = DermaThemeMode(rawValue: savedTheme) ?? .system

        if let sData = UserDefaults.standard.data(forKey: "derma_app_settings"),
           let decodedSettings = try? JSONDecoder().decode(DermaAppSettings.self, from: sData) {
            self.settings = decodedSettings
        } else {
            self.settings = DermaAppSettings()
        }

        let initialSession = IosDermaBridge.shared.getCurrentSessionState()
        self.session = initialSession
        self.healthProfile = Self.loadHealthProfile(for: initialSession.userId)

        IosDermaBridge.shared.startObservingAuth { [weak self] newState in
            Task { @MainActor in
                self?.session = newState
                self?.healthProfile = Self.loadHealthProfile(for: newState.userId)
            }
        }
    }

    private static func loadHealthProfile(for userId: String) -> PatientHealthProfile {
        let key = "derma_health_profile_\(userId)"
        if let data = UserDefaults.standard.data(forKey: key),
           let decoded = try? JSONDecoder().decode(PatientHealthProfile.self, from: data) {
            return decoded
        }
        return PatientHealthProfile()
    }

    func updateSession(_ newState: IosSessionState) {
        self.session = newState
    }

    func signOut() {
        IosDermaBridge.shared.signOut { [weak self] in
            Task { @MainActor in
                self?.session = IosDermaBridge.shared.getCurrentSessionState()
            }
        }
    }

    func deleteAccountAndData(completion: @escaping (String?) -> Void) {
        let userId = session.userId
        IosDermaBridge.shared.deleteAccountAndData(
            onSuccess: { [weak self] in
                Task { @MainActor in
                    URLCache.shared.removeAllCachedResponses()
                    if !userId.isEmpty {
                        UserDefaults.standard.removeObject(forKey: "derma_health_profile_\(userId)")
                    }
                    self?.healthProfile = PatientHealthProfile()
                    self?.session = IosDermaBridge.shared.getCurrentSessionState()
                    completion(nil)
                }
            },
            onError: { err in
                Task { @MainActor in
                    completion(err)
                }
            }
        )
    }
}
