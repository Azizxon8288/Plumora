import AppTrackingTransparency
import ComposeApp
import GoogleMobileAds
import UIKit
import UserMessagingPlatform

/// Google Mobile Ads, the User Messaging Platform and App Tracking Transparency, as the
/// official guides (developers.google.com/admob/ios) describe them; handed to Kotlin as its
/// `AdPlatform` at start. Every callback reaches Kotlin once, on the main thread.
final class AppleAdPlatform: NSObject, AdPlatform {
    private let units: AppleAdUnits
    private var interstitial: InterstitialAd?
    private var rewarded: RewardedAd?
    /// The ad on screen and its delegate, which the SDK holds only weakly.
    private var presenting: (ad: FullScreenPresentingAd, callbacks: FullScreenCallbacks)?

    init(units: AppleAdUnits) {
        self.units = units
        super.init()
    }

    func gatherConsent(onDone: @escaping () -> Void) {
        ConsentInformation.shared.requestConsentInfoUpdate(with: RequestParameters()) { [weak self] error in
            Task { @MainActor in
                // Offline or a failed update: the consent stored earlier still decides.
                if error == nil {
                    _ = try? await ConsentForm.loadAndPresentIfRequired(from: nil)
                }
                await self?.requestTracking()
                onDone()
            }
        }
    }

    func canRequestAds() -> Bool {
        ConsentInformation.shared.canRequestAds
    }

    func isPrivacyOptionsRequired() -> Bool {
        ConsentInformation.shared.privacyOptionsRequirementStatus == .required
    }

    func showPrivacyOptions(onDone: @escaping () -> Void) {
        Task { @MainActor in
            _ = try? await ConsentForm.presentPrivacyOptionsForm(from: nil)
            onDone()
        }
    }

    func startSdk(onDone: @escaping () -> Void) {
        MobileAds.shared.start { _ in
            DispatchQueue.main.async { onDone() }
        }
    }

    func loadInterstitial(onLoaded: @escaping () -> Void, onFailed: @escaping () -> Void) {
        Task { @MainActor in
            do {
                interstitial = try await InterstitialAd.load(with: units.interstitial, request: Request())
                onLoaded()
            } catch {
                interstitial = nil
                onFailed()
            }
        }
    }

    func showInterstitial(onDismissed: @escaping () -> Void, onFailed: @escaping () -> Void) {
        guard let ad = interstitial else { return onFailed() }
        interstitial = nil
        ad.fullScreenContentDelegate = present(ad, onDismissed: onDismissed, onFailed: onFailed)
        ad.present(from: nil)
    }

    func loadRewarded(onLoaded: @escaping () -> Void, onFailed: @escaping () -> Void) {
        Task { @MainActor in
            do {
                rewarded = try await RewardedAd.load(with: units.rewarded, request: Request())
                onLoaded()
            } catch {
                rewarded = nil
                onFailed()
            }
        }
    }

    func showRewarded(onEarned: @escaping () -> Void, onDismissed: @escaping () -> Void, onFailed: @escaping () -> Void) {
        guard let ad = rewarded else { return onFailed() }
        rewarded = nil
        ad.fullScreenContentDelegate = present(ad, onDismissed: onDismissed, onFailed: onFailed)
        // The reward exists only through this handler: the SDK calls it when the reward is earned.
        ad.present(from: nil) { onEarned() }
    }

    private func present(
        _ ad: FullScreenPresentingAd,
        onDismissed: @escaping () -> Void,
        onFailed: @escaping () -> Void
    ) -> FullScreenCallbacks {
        let callbacks = FullScreenCallbacks(onDismissed: onDismissed, onFailed: onFailed) { [weak self] in
            self?.presenting = nil
        }
        presenting = (ad, callbacks)
        return callbacks
    }

    /// The tracking request, once, after the consent form. iOS shows it only while the app is active.
    @MainActor
    private func requestTracking() async {
        guard ATTrackingManager.trackingAuthorizationStatus == .notDetermined else { return }
        if UIApplication.shared.applicationState != .active {
            for await _ in NotificationCenter.default.notifications(named: UIApplication.didBecomeActiveNotification) {
                break
            }
        }
        _ = await ATTrackingManager.requestTrackingAuthorization()
    }
}

/// Ends a full-screen ad exactly once: dismissed after it was shown, or failed to show.
private final class FullScreenCallbacks: NSObject, FullScreenContentDelegate {
    private var onDismissed: (() -> Void)?
    private var onFailed: (() -> Void)?
    private let onFinished: () -> Void

    init(onDismissed: @escaping () -> Void, onFailed: @escaping () -> Void, onFinished: @escaping () -> Void) {
        self.onDismissed = onDismissed
        self.onFailed = onFailed
        self.onFinished = onFinished
    }

    func adDidDismissFullScreenContent(_ ad: FullScreenPresentingAd) {
        finish(with: onDismissed)
    }

    func ad(_ ad: FullScreenPresentingAd, didFailToPresentFullScreenContentWithError error: Error) {
        finish(with: onFailed)
    }

    private func finish(with callback: (() -> Void)?) {
        onDismissed = nil
        onFailed = nil
        callback?()
        onFinished()
    }
}
