package uz.tayanch.candy.ads

import kotlinx.coroutines.test.runTest
import uz.tayanch.candy.audio.AudioPlayer
import uz.tayanch.candy.audio.GameAudio
import uz.tayanch.candy.audio.Haptics
import uz.tayanch.candy.data.progress.Clock
import uz.tayanch.candy.data.settings.GameSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdServiceTest {

    private val ads = FakeAdsManager()
    private val player = CountingPlayer()
    private val clock = TestClock()
    private val audio = GameAudio(player, NoHaptics).apply {
        load { it }
        applySettings(GameSettings.Default)
    }
    private val service = AdService(ads, audio, clock)
    private val adLevel = AdConfig.INTERSTITIAL_FIRST_LEVEL

    @Test
    fun anEarnedRewardIsReportedAndTheGameIsSilentMeanwhile() = runTest {
        assertTrue(service.watchRewarded())
        assertEquals(1, ads.rewardedShown)
        assertEquals(1, player.effectStops, "effects cut when the ad opens")
        assertTrue(player.musicPlaying, "music back after the ad")
        assertEquals(2, player.musicStarts)
    }

    @Test
    fun noRewardWithoutTheEarnedCallbackOrALoadedAd() = runTest {
        ads.rewardEarned = false
        assertFalse(service.watchRewarded())
        ads.isRewardedReady.value = false
        assertFalse(service.watchRewarded())
        assertEquals(1, ads.rewardedShown)
    }

    @Test
    fun interstitialsFollowThePolicy() = runTest {
        repeat(AdConfig.INTERSTITIAL_EVERY_FINISHED_LEVELS - 1) { service.levelFinished(adLevel) }
        assertEquals(0, ads.interstitialsShown)
        service.levelFinished(adLevel)
        assertEquals(1, ads.interstitialsShown)

        repeat(AdConfig.INTERSTITIAL_EVERY_FINISHED_LEVELS) { service.levelFinished(adLevel) }
        assertEquals(1, ads.interstitialsShown, "too soon after the last one")
        clock.now += AdConfig.INTERSTITIAL_MIN_GAP_MILLIS
        service.levelFinished(adLevel)
        assertEquals(2, ads.interstitialsShown)
    }

    @Test
    fun aRewardedAdKeepsInterstitialsAwayForAWhile() = runTest {
        service.watchRewarded()
        repeat(AdConfig.INTERSTITIAL_EVERY_FINISHED_LEVELS) { service.levelFinished(adLevel) }
        assertEquals(0, ads.interstitialsShown)
        clock.now += AdConfig.QUIET_AFTER_REWARDED_MILLIS
        service.levelFinished(adLevel)
        assertEquals(1, ads.interstitialsShown)
    }

    @Test
    fun earlyLevelsAndMissingAdsLeaveTheSoundAlone() = runTest {
        repeat(AdConfig.INTERSTITIAL_EVERY_FINISHED_LEVELS) { service.levelFinished(adLevel - 1) }
        ads.interstitialReady = false
        repeat(AdConfig.INTERSTITIAL_EVERY_FINISHED_LEVELS) { service.levelFinished(adLevel) }
        assertEquals(0, ads.interstitialsShown)
        assertEquals(0, player.effectStops)
        assertEquals(1, player.musicStarts)
    }

    private class TestClock : Clock {
        var now = START

        override fun nowMillis(): Long = now

        override fun utcOffsetMillis(atMillis: Long): Long = 0
    }

    private class CountingPlayer : AudioPlayer {
        var effectStops = 0
        var musicStarts = 0
        var musicPlaying = false

        override fun loadEffect(sound: Int, uri: String, voices: Int) = Unit

        override fun playEffect(sound: Int) = Unit

        override fun stopEffects() {
            effectStops++
        }

        override fun loadMusic(uri: String, volume: Float) = Unit

        override fun playMusic() {
            musicStarts++
            musicPlaying = true
        }

        override fun pauseMusic() {
            musicPlaying = false
        }
    }

    private object NoHaptics : Haptics {
        override fun light() = Unit

        override fun success() = Unit
    }

    private companion object {
        const val START = 1_000_000_000L
    }
}
