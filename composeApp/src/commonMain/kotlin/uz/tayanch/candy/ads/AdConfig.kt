package uz.tayanch.candy.ads

/** Every rule of when ads appear and what watching one gives. */
object AdConfig {

    private const val MILLIS_PER_SECOND = 1_000L

    /** Interstitials start after this level; earlier levels never show one. */
    const val INTERSTITIAL_FIRST_LEVEL: Int = 8

    /** One interstitial at most for this many finished levels. */
    const val INTERSTITIAL_EVERY_FINISHED_LEVELS: Int = 3

    private const val INTERSTITIAL_GAP_SECONDS = 150L
    private const val QUIET_AFTER_REWARDED_SECONDS = 150L

    /** The shortest time between two interstitials. */
    const val INTERSTITIAL_MIN_GAP_MILLIS: Long = INTERSTITIAL_GAP_SECONDS * MILLIS_PER_SECOND

    /** No interstitial this soon after the player watched a rewarded ad. */
    const val QUIET_AFTER_REWARDED_MILLIS: Long = QUIET_AFTER_REWARDED_SECONDS * MILLIS_PER_SECOND

    /** Moves a rewarded ad adds when the moves ran out, once per attempt. */
    const val REWARDED_EXTRA_MOVES: Int = 5

    /** The win's coins are multiplied by this after a rewarded ad. */
    const val WIN_COINS_MULTIPLIER: Int = 2

    /** Waits before each new try after an ad failed to load; after the last one loading stops until the app asks again. */
    val RETRY_DELAYS_MILLIS: List<Long> = listOf(5L, 15L, 45L, 120L).map { it * MILLIS_PER_SECOND }
}
