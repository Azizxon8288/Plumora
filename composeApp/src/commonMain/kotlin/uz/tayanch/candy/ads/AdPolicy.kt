package uz.tayanch.candy.ads

/**
 * When an interstitial may appear. Pure: every rule is a function of this value and a time
 * given from outside, and each change returns a new value.
 *
 * Only after a finished level (its result dialog closed), from [AdConfig.INTERSTITIAL_FIRST_LEVEL]
 * on, once for every [AdConfig.INTERSTITIAL_EVERY_FINISHED_LEVELS] finished levels, at least
 * [AdConfig.INTERSTITIAL_MIN_GAP_MILLIS] apart and never within
 * [AdConfig.QUIET_AFTER_REWARDED_MILLIS] of a rewarded ad. A clock moved back counts as no
 * time passed, so it never brings an ad sooner.
 */
data class AdPolicy(
    val finishedLevels: Int = 0,
    val lastInterstitialAt: Long? = null,
    val lastRewardedAt: Long? = null,
) {
    /** A level's result dialog was closed; only levels where interstitials may appear count. */
    fun levelFinished(levelNumber: Int): AdPolicy =
        if (levelNumber >= AdConfig.INTERSTITIAL_FIRST_LEVEL) copy(finishedLevels = finishedLevels + 1) else this

    fun shouldShowInterstitial(levelNumber: Int, now: Long): Boolean =
        levelNumber >= AdConfig.INTERSTITIAL_FIRST_LEVEL &&
            finishedLevels >= AdConfig.INTERSTITIAL_EVERY_FINISHED_LEVELS &&
            waited(lastInterstitialAt, now, AdConfig.INTERSTITIAL_MIN_GAP_MILLIS) &&
            waited(lastRewardedAt, now, AdConfig.QUIET_AFTER_REWARDED_MILLIS)

    fun interstitialShown(now: Long): AdPolicy = copy(finishedLevels = 0, lastInterstitialAt = now)

    fun rewardedShown(now: Long): AdPolicy = copy(lastRewardedAt = now)

    private fun waited(since: Long?, now: Long, gap: Long): Boolean = since == null || now - since >= gap
}

/** How long to wait before loading an ad again after it failed [failures] times in a row. */
object AdRetry {
    /** `null` once every wait of [AdConfig.RETRY_DELAYS_MILLIS] was used: stop trying for now. */
    fun delayAfter(failures: Int): Long? = AdConfig.RETRY_DELAYS_MILLIS.getOrNull(failures - 1)
}
