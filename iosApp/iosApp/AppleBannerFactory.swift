import ComposeApp
import GoogleMobileAds
import UIKit

/// Makes the large anchored adaptive banners of the iOS guide; handed to Kotlin as its
/// `IosBannerFactory` at start.
final class AppleBannerFactory: NSObject, IosBannerFactory {
    private let unitID: String

    init(unitID: String) {
        self.unitID = unitID
        super.init()
    }

    func adaptiveHeight(width: Double) -> Double {
        Double(largeAnchoredAdaptiveBanner(width: CGFloat(width)).size.height)
    }

    func createBanner(width: Double, onLoaded: @escaping () -> Void, onFailed: @escaping () -> Void) -> UIView {
        BannerContainer(
            adSize: largeAnchoredAdaptiveBanner(width: CGFloat(width)),
            unitID: unitID,
            onLoaded: onLoaded,
            onFailed: onFailed
        )
    }

    func load(banner: UIView) {
        (banner as? BannerContainer)?.load()
    }
}

/// Holds one banner view and is its delegate, which the SDK holds only weakly.
private final class BannerContainer: UIView, BannerViewDelegate {
    private let banner: BannerView
    private let onLoaded: () -> Void
    private let onFailed: () -> Void

    init(adSize: AdSize, unitID: String, onLoaded: @escaping () -> Void, onFailed: @escaping () -> Void) {
        banner = BannerView(adSize: adSize)
        self.onLoaded = onLoaded
        self.onFailed = onFailed
        super.init(frame: CGRect(origin: .zero, size: adSize.size))
        banner.adUnitID = unitID
        banner.delegate = self
        banner.translatesAutoresizingMaskIntoConstraints = false
        addSubview(banner)
        NSLayoutConstraint.activate([
            banner.centerXAnchor.constraint(equalTo: centerXAnchor),
            banner.centerYAnchor.constraint(equalTo: centerYAnchor),
        ])
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("BannerContainer is made in code only")
    }

    func load() {
        banner.load(Request())
    }

    func bannerViewDidReceiveAd(_ bannerView: BannerView) {
        onLoaded()
    }

    func bannerView(_ bannerView: BannerView, didFailToReceiveAdWithError error: Error) {
        onFailed()
    }
}
