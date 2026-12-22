package uz.tayanch.candy.ads

import kotlinx.coroutines.flow.StateFlow

/** How a rewarded ad ended. Only [EARNED] gives the reward. */
enum class RewardedResult {
    /** The SDK reported the reward as earned. */
    EARNED,

    /** The ad was shown but closed before the reward was earned. */
    NOT_EARNED,

    /** No ad was ready, or another ad is on screen. */
    NOT_READY,

    /** The SDK could not show the ad. */
    FAILED,
}

/**
 * The game's ads: rewarded and interstitial ads, the consent the law asks for, and whether a
 * banner may load. Nothing here ever throws or blocks the game: without consent, network or a
 * loaded ad the calls simply do nothing or report that no ad was shown.
 */
interface AdsManager {

    /** True once consent allows ads and the SDK has started; banners load only then. */
    val isReady: StateFlow<Boolean>

    val isRewardedReady: StateFlow<Boolean>

    val isInterstitialReady: Boolean

    /** The consent rules ask for a way to change the choice later (the settings button). */
    val isPrivacyOptionsRequired: StateFlow<Boolean>

    /** Asks for consent if needed, then starts the SDK and loads ads. Later calls do nothing. */
    fun initialize()

    /** Loads the ads that are not loaded yet, for example when the app comes back. */
    fun preload()

    suspend fun showRewarded(): RewardedResult

    /** Shows the loaded interstitial; returns whether one was shown. */
    suspend fun showInterstitial(): Boolean

    /** Opens the form where the player changes their consent. */
    fun showPrivacyOptions()
}
