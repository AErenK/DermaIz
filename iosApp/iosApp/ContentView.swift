import SwiftUI
import Shared

struct ContentView: View {
    @StateObject private var appState = DermaAppState()

    private var rootRouteId: String {
        if !appState.session.isAuthenticated { return "login" }
        if appState.session.needsProfileCompletion { return "complete_profile" }
        return appState.session.role == "doctor" ? "doctor" : "patient"
    }

    var body: some View {
        ZStack {
            if !appState.session.isAuthenticated {
                LoginView()
                    .transition(.asymmetric(
                        insertion: .opacity.combined(with: .scale(scale: 0.985)),
                        removal: .opacity
                    ))
            } else if appState.session.needsProfileCompletion {
                CompleteProfileView()
                    .transition(.asymmetric(
                        insertion: .opacity.combined(with: .move(edge: .trailing)),
                        removal: .opacity.combined(with: .move(edge: .leading))
                    ))
            } else if appState.session.role == "doctor" {
                DoctorTabView()
                    .transition(.asymmetric(
                        insertion: .opacity.combined(with: .scale(scale: 0.99)),
                        removal: .opacity
                    ))
            } else {
                PatientTabView()
                    .transition(.asymmetric(
                        insertion: .opacity.combined(with: .scale(scale: 0.99)),
                        removal: .opacity
                    ))
            }
        }
        .animation(.spring(response: 0.46, dampingFraction: 0.86), value: rootRouteId)
        .animation(.easeInOut(duration: 0.3), value: appState.themeMode)
        .preferredColorScheme(appState.themeMode.colorScheme)
        .environmentObject(appState)
    }
}
