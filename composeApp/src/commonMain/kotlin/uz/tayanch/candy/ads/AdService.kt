package uz.tayanch.candy.ads

import kotlinx.coroutines.flow.StateFlow
import uz.tayanch.candy.audio.AudioInterruption
import uz.tayanch.candy.audio.GameAudio
import uz.tayanch.candy.data.progress.Clock

/**
 * What the screens ask of ads: a rewarded ad the player chose to watch, and the interstitial
 * check after a finished level. Applies [AdPolicy] and keeps the game silent while an ad is on
 * screen. The policy lives as long as the app process: a restarted app starts counting again.
 *
 * Every call comes from the main thread.
 */
class AdService(
    private val ads: AdsManager,
    private val audio: GameAudio,
    private val clock: Clock,
) {
    private var policy = AdPolicy()

    /** Consent allows ads and the SDK has started: the banner may load. */
    val isReady: StateFlow<Boolean> get() = ads.isReady

    val isRewardedReady: StateFlow<Boolean> get() = ads.isRewardedReady

    /** Shows a rewarded ad; `true` only when the SDK reported the reward as earned. */
    suspend fun watchRewarded(): Boolean {
        if (!ads.isRewardedReady.value) return false
        audio.interrupt(AudioInterruption.AD)
        val result = try {
            ads.showRewarded()
        } finally {
            audio.endInterruption(AudioInterruption.AD)
        }
        if (result == RewardedResult.EARNED || result == RewardedResult.NOT_EARNED) {
            policy = policy.rewardedShown(clock.nowMillis())
        }
        return result == RewardedResult.EARNED
    }

    /** The result dialog of [levelNumber] was closed: an interstitial follows when the policy allows one. */
    suspend fun levelFinished(levelNumber: Int) {
        policy = policy.levelFinished(levelNumber)
        if (!policy.shouldShowInterstitial(levelNumber, clock.nowMillis()) || !ads.isInterstitialReady) return
        audio.interrupt(AudioInterruption.AD)
        val shown = try {
            ads.showInterstitial()
        } finally {
            audio.endInterruption(AudioInterruption.AD)
        }
        if (shown) policy = policy.interstitialShown(clock.nowMillis())
    }
}
