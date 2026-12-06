import Foundation
import SwiftUI
import Shared

@MainActor
final class DermaAppState: ObservableObject {
    @Published var session: IosSessionState = IosDermaBridge.shared.getCurrentSessionState()
    @Published var isCheckingAuth: Bool = false

    init() {
        IosDermaBridge.shared.startObservingAuth { [weak self] newState in
            Task { @MainActor in
                self?.session = newState
            }
        }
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
}
