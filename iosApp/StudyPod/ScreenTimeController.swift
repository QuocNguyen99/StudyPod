import Combine
import DeviceActivity
import FamilyControls
import Foundation
import ManagedSettings
import Shared

/// Blocks the apps the user picked, using Apple's Screen Time frameworks.
final class ScreenTimeController: ObservableObject, ScreenTimeBridge {
    @Published var pickerOpen = false
    @Published var tooManyApps = false
    @Published var selection: FamilyActivitySelection {
        didSet { save() }
    }

    /// Runs when the system reports a new permission. Set by the owner.
    var onPermissionChanged: () -> Void = {}

    private var pickerDone: (() -> Void)?
    private var watcher: AnyCancellable?
    private static let selectionKey = "selection"
    private static let approvedKey = "wasApproved"

    /// Apple blocks at most this many single apps, and as many websites. Whole categories do not count.
    private static let tokenLimit = 50

    /// iOS refuses to watch an interval shorter than 15 minutes.
    private static let shortestInterval: TimeInterval = 16 * 60

    init() {
        let saved = LockStore.defaults?.data(forKey: Self.selectionKey)
        selection = saved.flatMap { try? PropertyListDecoder().decode(FamilyActivitySelection.self, from: $0) }
            ?? FamilyActivitySelection()
        watcher = AuthorizationCenter.shared.$authorizationStatus
            .receive(on: DispatchQueue.main)
            .sink { [weak self] _ in self?.onPermissionChanged() }
        // Apple only fills in the status after a request. Asking again shows nothing when it was given before.
        if LockStore.defaults?.bool(forKey: Self.approvedKey) == true {
            requestAuthorization { [weak self] in self?.onPermissionChanged() }
        }
    }

    var isSupported: Bool {
        #if targetEnvironment(simulator)
        return false
        #else
        return true
        #endif
    }

    var isAuthorized: Bool {
        AuthorizationCenter.shared.authorizationStatus == .approved
    }

    var selectedCount: Int32 {
        Int32(selection.applicationTokens.count + selection.categoryTokens.count + selection.webDomainTokens.count)
    }

    func requestAuthorization(onDone: @escaping () -> Void) {
        Task { @MainActor in
            do {
                try await AuthorizationCenter.shared.requestAuthorization(for: .individual)
                LockStore.defaults?.set(true, forKey: Self.approvedKey)
            } catch {
                LockStore.defaults?.set(false, forKey: Self.approvedKey)
                NSLog("StudyPod: Screen Time permission was not given: \(error)")
            }
            onDone()
        }
    }

    func openPicker(onDone: @escaping () -> Void) {
        pickerDone = onDone
        pickerOpen = true
    }

    func pickerClosed() {
        tooManyApps = selection.applicationTokens.count > Self.tokenLimit || selection.webDomainTokens.count > Self.tokenLimit
        pickerDone?()
        pickerDone = nil
    }

    func block(endsAtMs: Int64) -> Bool {
        let end = Date(timeIntervalSince1970: TimeInterval(endsAtMs) / 1000)
        // A start in the past is allowed, and keeps the interval long enough when a session is resumed.
        let start = min(Date(), end.addingTimeInterval(-Self.shortestInterval))
        let parts: Set<Calendar.Component> = [.hour, .minute, .second]
        let schedule = DeviceActivitySchedule(
            intervalStart: Calendar.current.dateComponents(parts, from: start),
            intervalEnd: Calendar.current.dateComponents(parts, from: end),
            repeats: false
        )
        let previousEnd = LockStore.endsAt
        // The monitor reads this to tell the real end from that of a replaced schedule.
        LockStore.endsAt = end
        do {
            // Before the lock itself: without this nothing would unlock the apps if StudyPod were closed.
            try DeviceActivityCenter().startMonitoring(LockStore.activity, during: schedule)
        } catch {
            NSLog("StudyPod: cannot schedule the unlock: \(error)")
            LockStore.endsAt = previousEnd
            return false
        }
        let store = LockStore.settings
        store.shield.applications = selection.applicationTokens.isEmpty
            ? nil : Set(selection.applicationTokens.prefix(Self.tokenLimit))
        store.shield.applicationCategories = selection.categoryTokens.isEmpty
            ? nil : ShieldSettings.ActivityCategoryPolicy.specific(selection.categoryTokens)
        store.shield.webDomains = selection.webDomainTokens.isEmpty
            ? nil : Set(selection.webDomainTokens.prefix(Self.tokenLimit))
        store.shield.webDomainCategories = selection.categoryTokens.isEmpty
            ? nil : ShieldSettings.ActivityCategoryPolicy.specific(selection.categoryTokens)
        return true
    }

    func unblock() {
        LockStore.unlock()
        DeviceActivityCenter().stopMonitoring([LockStore.activity])
    }

    private func save() {
        guard let data = try? PropertyListEncoder().encode(selection) else { return }
        LockStore.defaults?.set(data, forKey: Self.selectionKey)
    }
}
