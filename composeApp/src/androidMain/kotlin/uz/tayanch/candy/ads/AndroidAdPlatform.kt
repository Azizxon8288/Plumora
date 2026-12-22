package uz.tayanch.candy.ads

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * Google Mobile Ads and the User Messaging Platform on Android, as the official guides
 * (developers.google.com/admob/android) describe them. Every callback reaches Kotlin on the
 * main thread. Without an activity on screen, consent and full-screen ads report that
 * nothing happened instead of waiting.
 */
class AndroidAdPlatform(
    private val context: Context,
    private val units: AndroidAdUnits,
    private val activities: ForegroundActivity,
) : AdPlatform {

    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)
    private val mainThread = Handler(Looper.getMainLooper())
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null

    override fun gatherConsent(onDone: () -> Unit) {
        val activity = activities.current ?: return onDone()
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            { UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { onDone() } },
            // Offline or a failed update: the consent stored earlier still decides.
            { onDone() },
        )
    }

    override fun canRequestAds(): Boolean = consent.canRequestAds()

    override fun isPrivacyOptionsRequired(): Boolean =
        consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    override fun showPrivacyOptions(onDone: () -> Unit) {
        val activity = activities.current ?: return onDone()
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { onDone() }
    }

    override fun startSdk(onDone: () -> Unit) {
        // The guide starts the SDK on a background thread; the game hears back on the main one.
        Thread { MobileAds.initialize(context) { mainThread.post { onDone() } } }.start()
    }

    override fun loadInterstitial(onLoaded: () -> Unit, onFailed: () -> Unit) {
        InterstitialAd.load(
            context,
            units.interstitial,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    onLoaded()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    onFailed()
                }
            },
        )
    }

    override fun showInterstitial(onDismissed: () -> Unit, onFailed: () -> Unit) {
        val ad = interstitial
        val activity = activities.current
        if (ad == null || activity == null) return onFailed()
        interstitial = null
        ad.fullScreenContentCallback = closingCallback(onDismissed, onFailed)
        ad.show(activity)
    }

    override fun loadRewarded(onLoaded: () -> Unit, onFailed: () -> Unit) {
        RewardedAd.load(
            context,
            units.rewarded,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad
                    onLoaded()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewarded = null
                    onFailed()
                }
            },
        )
    }

    override fun showRewarded(onEarned: () -> Unit, onDismissed: () -> Unit, onFailed: () -> Unit) {
        val ad = rewarded
        val activity = activities.current
        if (ad == null || activity == null) return onFailed()
        rewarded = null
        ad.fullScreenContentCallback = closingCallback(onDismissed, onFailed)
        // The reward exists only through this listener: the SDK calls it when the reward is earned.
        ad.show(activity) { onEarned() }
    }

    private fun closingCallback(onDismissed: () -> Unit, onFailed: () -> Unit) = object : FullScreenContentCallback() {
        override fun onAdDismissedFullScreenContent() = onDismissed()

        override fun onAdFailedToShowFullScreenContent(error: AdError) = onFailed()
    }
}
