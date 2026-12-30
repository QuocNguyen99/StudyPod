import ManagedSettings
import ManagedSettingsUI
import UIKit

/// The screen that covers a blocked app or website.
final class StudyShield: ShieldConfigurationDataSource {
    override func configuration(shielding application: Application) -> ShieldConfiguration {
        shield(for: application.localizedDisplayName)
    }

    override func configuration(shielding application: Application, in category: ActivityCategory) -> ShieldConfiguration {
        shield(for: application.localizedDisplayName)
    }

    override func configuration(shielding webDomain: WebDomain) -> ShieldConfiguration {
        shield(for: webDomain.domain)
    }

    override func configuration(shielding webDomain: WebDomain, in category: ActivityCategory) -> ShieldConfiguration {
        shield(for: webDomain.domain)
    }

    private func shield(for name: String?) -> ShieldConfiguration {
        let mat = UIColor(red: 0.07, green: 0.20, blue: 0.17, alpha: 1)
        let paper = UIColor(red: 0.98, green: 0.96, blue: 0.91, alpha: 1)
        let butter = UIColor(red: 1.00, green: 0.83, blue: 0.36, alpha: 1)
        // The time of day stays right however long iOS keeps this screen, minutes left would not.
        var detail = "Bạn đang trong phiên học."
        if let end = LockStore.endsAt {
            detail = "Bạn đang trong phiên học. App mở lại lúc \(end.formatted(date: .omitted, time: .shortened))."
        }
        return ShieldConfiguration(
            backgroundBlurStyle: .systemThickMaterialDark,
            backgroundColor: mat,
            icon: UIImage(systemName: "headphones")?.withTintColor(butter, renderingMode: .alwaysOriginal),
            title: ShieldConfiguration.Label(text: name.map { "\($0) đang khóa" } ?? "App này đang khóa", color: paper),
            subtitle: ShieldConfiguration.Label(text: detail, color: paper.withAlphaComponent(0.85)),
            primaryButtonLabel: ShieldConfiguration.Label(text: "Quay lại học", color: UIColor(red: 0.11, green: 0.14, blue: 0.13, alpha: 1)),
            primaryButtonBackgroundColor: butter
        )
    }
}
