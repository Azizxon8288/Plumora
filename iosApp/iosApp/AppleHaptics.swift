import UIKit
import ComposeApp

/// Light taps for specials and a success pattern for a win; handed to Kotlin as its `Haptics`.
final class AppleHaptics: NSObject, Haptics {
    private let impact = UIImpactFeedbackGenerator(style: .light)
    private let notification = UINotificationFeedbackGenerator()

    override init() {
        super.init()
        impact.prepare()
        notification.prepare()
    }

    func light() {
        impact.impactOccurred()
        impact.prepare()
    }

    func success() {
        notification.notificationOccurred(.success)
        notification.prepare()
    }
}
