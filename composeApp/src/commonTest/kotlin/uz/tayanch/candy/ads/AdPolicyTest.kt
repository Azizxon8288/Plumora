package uz.tayanch.candy.ads

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdPolicyTest {

    private val first = AdConfig.INTERSTITIAL_FIRST_LEVEL
    private val every = AdConfig.INTERSTITIAL_EVERY_FINISHED_LEVELS

    @Test
    fun earlyLevelsNeverShowAnInterstitialNorCount() {
        var policy = AdPolicy()
        for (level in 1 until first) {
            policy = policy.levelFinished(level)
            assertFalse(policy.shouldShowInterstitial(level, START))
        }
        assertEquals(0, policy.finishedLevels)
    }

    @Test
    fun oneInterstitialForEveryFewFinishedLevels() {
        var policy = AdPolicy()
        repeat(every - 1) { policy = policy.levelFinished(first + it) }
        assertFalse(policy.shouldShowInterstitial(first + every - 2, START), "too few levels finished")
        policy = policy.levelFinished(first + every - 1)
        assertTrue(policy.shouldShowInterstitial(first + every - 1, START))
        policy = policy.interstitialShown(START)
        assertEquals(0, policy.finishedLevels, "counting starts again after an interstitial")
    }

    @Test
    fun interstitialsKeepTheirDistance() {
        var policy = AdPolicy().interstitialShown(START)
        repeat(every) { policy = policy.levelFinished(first) }
        assertFalse(policy.shouldShowInterstitial(first, START + AdConfig.INTERSTITIAL_MIN_GAP_MILLIS - 1))
        assertTrue(policy.shouldShowInterstitial(first, START + AdConfig.INTERSTITIAL_MIN_GAP_MILLIS))
    }

    @Test
    fun noInterstitialSoonAfterARewardedAd() {
        var policy = AdPolicy()
        repeat(every) { policy = policy.levelFinished(first) }
        policy = policy.rewardedShown(START)
        assertFalse(policy.shouldShowInterstitial(first, START + AdConfig.QUIET_AFTER_REWARDED_MILLIS - 1))
        assertTrue(policy.shouldShowInterstitial(first, START + AdConfig.QUIET_AFTER_REWARDED_MILLIS))
    }

    @Test
    fun aLevelBeforeTheFirstAdLevelNeverShowsOneEvenWithEnoughFinishedLevels() {
        var policy = AdPolicy()
        repeat(every) { policy = policy.levelFinished(first) }
        assertFalse(policy.shouldShowInterstitial(first - 1, START), "replaying an early level")
    }

    @Test
    fun aClockMovedBackNeverBringsAnAdSooner() {
        var policy = AdPolicy().interstitialShown(START)
        repeat(every) { policy = policy.levelFinished(first) }
        assertFalse(policy.shouldShowInterstitial(first, START - AdConfig.INTERSTITIAL_MIN_GAP_MILLIS))
    }

    @Test
    fun failedLoadsWaitLongerEachTimeThenStop() {
        assertNull(AdRetry.delayAfter(0), "nothing failed yet")
        assertEquals(AdConfig.RETRY_DELAYS_MILLIS, (1..AdConfig.RETRY_DELAYS_MILLIS.size).map { AdRetry.delayAfter(it) })
        assertEquals(listOf(5_000L, 15_000L, 45_000L, 120_000L), AdConfig.RETRY_DELAYS_MILLIS)
        assertNull(AdRetry.delayAfter(AdConfig.RETRY_DELAYS_MILLIS.size + 1))
    }

    private companion object {
        const val START = 1_000_000_000L
    }
}
