import DeviceActivity

/// iOS starts this when the study time is over, so apps unlock even if StudyPod is no longer running.
final class StudyMonitor: DeviceActivityMonitor {
    override func intervalDidEnd(for activity: DeviceActivityName) {
        super.intervalDidEnd(for: activity)
        guard activity == LockStore.activity else { return }
        // Stopping or replacing a schedule also counts as its end, and this message can arrive late.
        // Without the check it would remove the lock of the session that came after.
        if let end = LockStore.endsAt, end.timeIntervalSinceNow > 5 { return }
        LockStore.unlock()
    }
}
