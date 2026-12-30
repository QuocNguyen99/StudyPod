import Foundation
import DeviceActivity
import ManagedSettings

/// What the app and its two extensions share. They run in separate processes.
enum LockStore {
    static let activity = DeviceActivityName("study")

    /// Settings in this store stay active until someone clears them, even when the app is closed.
    static var settings: ManagedSettingsStore {
        ManagedSettingsStore(named: ManagedSettingsStore.Name("study"))
    }

    private static let endKey = "sessionEndsAt"

    static var defaults: UserDefaults? {
        guard let group = Bundle.main.object(forInfoDictionaryKey: "StudyPodAppGroup") as? String else { return nil }
        return UserDefaults(suiteName: group)
    }

    /// Shown on the screen that covers a blocked app.
    static var endsAt: Date? {
        get { defaults?.object(forKey: endKey) as? Date }
        set { defaults?.set(newValue, forKey: endKey) }
    }

    static func unlock() {
        settings.clearAllSettings()
        endsAt = nil
    }
}
