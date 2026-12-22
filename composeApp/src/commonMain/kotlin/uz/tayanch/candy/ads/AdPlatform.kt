package uz.tayanch.candy.ads

/**
 * The native ad SDK and consent platform of one OS: Google Mobile Ads and the User Messaging
 * Platform; on iOS also App Tracking Transparency. Android implements it in Kotlin, iOS in
 * Swift (handed to Kotlin when the app starts).
 *
 * Every callback is called exactly once, on the main thread. The platform never retries on
 * its own: [SdkAdsManager] decides when to try again.
 */
interface AdPlatform {

    /** Updates consent information and shows the consent form when required (then, on iOS, the tracking request). */
    fun gatherConsent(onDone: () -> Unit)

    fun canRequestAds(): Boolean

    fun isPrivacyOptionsRequired(): Boolean

    fun showPrivacyOptions(onDone: () -> Unit)

    fun startSdk(onDone: () -> Unit)

    fun loadInterstitial(onLoaded: () -> Unit, onFailed: () -> Unit)

    /** [onDismissed] after the ad was shown and closed; [onFailed] when it could not be shown. */
    fun showInterstitial(onDismissed: () -> Unit, onFailed: () -> Unit)

    fun loadRewarded(onLoaded: () -> Unit, onFailed: () -> Unit)

    /** [onEarned] when the SDK grants the reward, before [onDismissed]; [onFailed] when it could not be shown. */
    fun showRewarded(onEarned: () -> Unit, onDismissed: () -> Unit, onFailed: () -> Unit)
}
