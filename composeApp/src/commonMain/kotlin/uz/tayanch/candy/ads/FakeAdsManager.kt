package uz.tayanch.candy.ads

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * An [AdsManager] without an SDK, for tests and previews: ads are "shown" at once and every
 * call is counted.
 */
class FakeAdsManager(
    rewardedReady: Boolean = true,
    var interstitialReady: Boolean = true,
    var rewardEarned: Boolean = true,
) : AdsManager {

    override val isReady = MutableStateFlow(true)
    override val isRewardedReady = MutableStateFlow(rewardedReady)
    override val isPrivacyOptionsRequired = MutableStateFlow(false)
    override val isInterstitialReady: Boolean get() = interstitialReady

    var initializeCalls = 0
        private set
    var preloadCalls = 0
        private set
    var rewardedShown = 0
        private set
    var interstitialsShown = 0
        private set
    var privacyOptionsShown = 0
        private set

    override fun initialize() {
        initializeCalls++
    }

    override fun preload() {
        preloadCalls++
    }

    override suspend fun showRewarded(): RewardedResult {
        if (!isRewardedReady.value) return RewardedResult.NOT_READY
        rewardedShown++
        return if (rewardEarned) RewardedResult.EARNED else RewardedResult.NOT_EARNED
    }

    override suspend fun showInterstitial(): Boolean {
        if (!interstitialReady) return false
        interstitialsShown++
        return true
    }

    override fun showPrivacyOptions() {
        privacyOptionsShown++
    }
}
