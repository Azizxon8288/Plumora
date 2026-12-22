package uz.tayanch.candy.ads

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SdkAdsManagerTest {

    private val platform = FakeAdPlatform()

    @Test
    fun consentComesFirstThenTheSdkStartsAndAdsLoad() = runTest {
        val ads = SdkAdsManager(platform, backgroundScope)
        ads.initialize()
        ads.initialize()
        runCurrent()
        assertEquals(listOf("consent", "start", "load interstitial", "load rewarded"), platform.calls)
        assertTrue(ads.isReady.value)
        assertTrue(ads.isRewardedReady.value)
        assertTrue(ads.isInterstitialReady)
    }

    @Test
    fun withoutConsentTheSdkNeverStarts() = runTest {
        platform.consentAllowsAds = false
        val ads = SdkAdsManager(platform, backgroundScope)
        ads.initialize()
        runCurrent()
        ads.preload()
        runCurrent()
        assertEquals(listOf("consent"), platform.calls)
        assertFalse(ads.isReady.value)
        assertEquals(RewardedResult.NOT_READY, ads.showRewarded())
        assertFalse(ads.showInterstitial())
    }

    @Test
    fun aFailedLoadIsTriedAgainAfterEachWaitThenWaitsForTheNextPreload() = runTest {
        platform.loadsSucceed = false
        val ads = SdkAdsManager(platform, backgroundScope)
        ads.initialize()
        runCurrent()
        assertEquals(1, platform.rewardedLoads)
        for ((index, wait) in AdConfig.RETRY_DELAYS_MILLIS.withIndex()) {
            advanceTimeBy(wait - 1)
            runCurrent()
            assertEquals(index + 1, platform.rewardedLoads, "not before ${wait}ms")
            advanceTimeBy(1)
            runCurrent()
            assertEquals(index + 2, platform.rewardedLoads, "again after ${wait}ms")
        }
        advanceTimeBy(LONG_WAIT)
        runCurrent()
        assertEquals(AdConfig.RETRY_DELAYS_MILLIS.size + 1, platform.rewardedLoads, "loading stopped")
        assertFalse(ads.isRewardedReady.value)

        platform.loadsSucceed = true
        ads.preload()
        runCurrent()
        assertTrue(ads.isRewardedReady.value)
        assertTrue(ads.isInterstitialReady)
    }

    @Test
    fun theRewardComesOnlyFromTheEarnedCallbackAndOnlyOnce() = runTest {
        val ads = started()
        platform.duplicateCallbacks = true
        assertEquals(RewardedResult.EARNED, ads.showRewarded())
        runCurrent()
        platform.earnReward = false
        assertEquals(RewardedResult.NOT_EARNED, ads.showRewarded(), "closed before the reward")
        runCurrent()
        platform.showFails = true
        assertEquals(RewardedResult.FAILED, ads.showRewarded())
        assertEquals(3, platform.rewardedShows)
    }

    @Test
    fun aShownAdIsReplacedByANewOne() = runTest {
        val ads = started()
        assertTrue(ads.showInterstitial())
        assertFalse(ads.isInterstitialReady, "a shown ad is used up")
        runCurrent()
        assertTrue(ads.isInterstitialReady)
        assertEquals(2, platform.interstitialLoads)
        ads.showRewarded()
        runCurrent()
        assertEquals(2, platform.rewardedLoads)
    }

    @Test
    fun aRewardedAdThatIsNotLoadedIsNotShown() = runTest {
        platform.loadsSucceed = false
        val ads = SdkAdsManager(platform, backgroundScope)
        ads.initialize()
        runCurrent()
        assertEquals(RewardedResult.NOT_READY, ads.showRewarded())
        assertEquals(0, platform.rewardedShows)
    }

    @Test
    fun privacyOptionsCanAllowAdsLater() = runTest {
        platform.consentAllowsAds = false
        platform.privacyRequired = true
        val ads = SdkAdsManager(platform, backgroundScope)
        ads.initialize()
        runCurrent()
        assertTrue(ads.isPrivacyOptionsRequired.value)
        assertFalse(ads.isReady.value)

        platform.consentAllowsAds = true
        platform.privacyRequired = false
        ads.showPrivacyOptions()
        runCurrent()
        assertEquals(listOf("consent", "privacy options", "start", "load interstitial", "load rewarded"), platform.calls)
        assertTrue(ads.isReady.value)
        assertFalse(ads.isPrivacyOptionsRequired.value)
    }

    private fun TestScope.started(): SdkAdsManager {
        val ads = SdkAdsManager(platform, backgroundScope)
        ads.initialize()
        runCurrent()
        return ads
    }

    private class FakeAdPlatform : AdPlatform {
        val calls = mutableListOf<String>()
        var consentAllowsAds = true
        var privacyRequired = false
        var loadsSucceed = true
        var earnReward = true
        var showFails = false

        /** Calls every callback twice, as a faulty SDK might. */
        var duplicateCallbacks = false
        var interstitialLoads = 0
        var rewardedLoads = 0
        var rewardedShows = 0

        override fun gatherConsent(onDone: () -> Unit) {
            calls += "consent"
            onDone()
        }

        override fun canRequestAds(): Boolean = consentAllowsAds

        override fun isPrivacyOptionsRequired(): Boolean = privacyRequired

        override fun showPrivacyOptions(onDone: () -> Unit) {
            calls += "privacy options"
            onDone()
        }

        override fun startSdk(onDone: () -> Unit) {
            calls += "start"
            onDone()
        }

        override fun loadInterstitial(onLoaded: () -> Unit, onFailed: () -> Unit) {
            calls += "load interstitial"
            interstitialLoads++
            if (loadsSucceed) onLoaded() else onFailed()
        }

        override fun showInterstitial(onDismissed: () -> Unit, onFailed: () -> Unit) {
            calls += "show interstitial"
            if (showFails) onFailed() else onDismissed()
        }

        override fun loadRewarded(onLoaded: () -> Unit, onFailed: () -> Unit) {
            calls += "load rewarded"
            rewardedLoads++
            if (loadsSucceed) onLoaded() else onFailed()
        }

        override fun showRewarded(onEarned: () -> Unit, onDismissed: () -> Unit, onFailed: () -> Unit) {
            calls += "show rewarded"
            rewardedShows++
            val times = if (duplicateCallbacks) 2 else 1
            repeat(times) {
                when {
                    showFails -> onFailed()
                    else -> {
                        if (earnReward) onEarned()
                        onDismissed()
                    }
                }
            }
        }
    }

    private companion object {
        const val LONG_WAIT = 3_600_000L
    }
}
