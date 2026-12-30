import FamilyControls
import Shared
import SwiftUI

@main
struct MainApp: App {
    @StateObject private var model = AppModel()

    var body: some Scene {
        WindowGroup {
            RootView(model: model, lock: model.lock)
        }
    }
}

/// Owns the shared Kotlin app for the life of the process.
final class AppModel: ObservableObject {
    /// The status bar has no colour of its own in SwiftUI. It follows the colour scheme.
    @Published var lightStatusText = true

    let lock = ScreenTimeController()
    private(set) lazy var app = StudyPodApp(bridge: lock) { [weak self] light in
        self?.lightStatusText = light.boolValue
    }

    init() {
        lock.onPermissionChanged = { [weak self] in self?.app.refreshLock() }
    }
}

private struct RootView: View {
    @ObservedObject var model: AppModel
    @ObservedObject var lock: ScreenTimeController
    @Environment(\.scenePhase) private var phase

    var body: some View {
        SharedScreen(app: model.app)
            .ignoresSafeArea()
            .preferredColorScheme(model.lightStatusText ? .dark : .light)
            .familyActivityPicker(isPresented: $lock.pickerOpen, selection: $lock.selection)
            .onChange(of: lock.pickerOpen) { open in
                if !open { lock.pickerClosed() }
            }
            .alert("Bạn chọn hơi nhiều", isPresented: $lock.tooManyApps) {
                Button("Đã hiểu", role: .cancel) {}
            } message: {
                Text("iPhone chỉ khóa được 50 app riêng lẻ cùng lúc. Hãy chọn cả nhóm, ví dụ Mạng xã hội hoặc Trò chơi.")
            }
            .onChange(of: phase) { phase in
                if phase == .active { model.app.refreshLock() }
            }
    }
}

private struct SharedScreen: UIViewControllerRepresentable {
    let app: StudyPodApp

    func makeUIViewController(context: Context) -> UIViewController {
        app.viewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
