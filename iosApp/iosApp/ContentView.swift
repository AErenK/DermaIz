import SwiftUI
import Shared

struct ContentView: View {
    @StateObject private var appState = DermaAppState()

    var body: some View {
        Group {
            if !appState.session.isAuthenticated {
                LoginView()
            } else if appState.session.needsProfileCompletion {
                CompleteProfileView()
            } else if appState.session.role == "doctor" {
                DoctorTabView()
            } else {
                PatientTabView()
            }
        }
        .preferredColorScheme(appState.themeMode.colorScheme)
        .environmentObject(appState)
    }
}
