import Foundation

/// The ad unit IDs of the build, read from Info.plist: Google's test IDs in Debug, the real
/// ones from AdMob.release.xcconfig in Release (Configuration/Config.xcconfig).
struct AppleAdUnits {
    let banner: String
    let interstitial: String
    let rewarded: String

    static func fromInfoPlist(_ bundle: Bundle = .main) -> AppleAdUnits {
        func value(_ key: String) -> String {
            bundle.object(forInfoDictionaryKey: key) as? String ?? ""
        }
        return AppleAdUnits(
            banner: value("PlumoraBannerAdUnitID"),
            interstitial: value("PlumoraInterstitialAdUnitID"),
            rewarded: value("PlumoraRewardedAdUnitID")
        )
    }
}
