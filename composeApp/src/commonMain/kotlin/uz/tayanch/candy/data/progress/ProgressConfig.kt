package uz.tayanch.candy.data.progress

/** The meta game's numbers: lives, coins, booster prices and the daily rewards. */
object ProgressConfig {

    /** Version of the stored progress; raised whenever its shape changes. */
    const val CURRENT_VERSION: Int = 1

    const val MAX_LIVES: Int = 5
    private const val LIFE_REFILL_MINUTES = 30L
    private const val MILLIS_PER_MINUTE = 60_000L

    /** One life comes back after this long, also while the app is closed. */
    const val LIFE_REFILL_MILLIS: Long = LIFE_REFILL_MINUTES * MILLIS_PER_MINUTE

    private const val HOURS_PER_DAY = 24L
    private const val MINUTES_PER_HOUR = 60L
    const val MILLIS_PER_DAY: Long = HOURS_PER_DAY * MINUTES_PER_HOUR * MILLIS_PER_MINUTE

    /** Coins for each star of a won level. */
    const val COINS_PER_STAR: Int = 10

    /** What a new player starts with. */
    const val STARTING_COINS: Int = 50
    const val STARTING_BOOSTERS_EACH: Int = 1

    private const val HAMMER_PRICE = 60
    private const val SHUFFLE_PRICE = 40
    private const val EXTRA_MOVES_PRICE = 80

    fun price(booster: Booster): Int = when (booster) {
        Booster.HAMMER -> HAMMER_PRICE
        Booster.SHUFFLE -> SHUFFLE_PRICE
        Booster.EXTRA_MOVES -> EXTRA_MOVES_PRICE
    }

    /** One reward per day of the cycle; after the last day the cycle starts again. */
    val DAILY_REWARDS: List<Reward> = listOf(
        Reward(coins = 20),
        Reward(boosters = mapOf(Booster.SHUFFLE to 1)),
        Reward(coins = 40),
        Reward(boosters = mapOf(Booster.HAMMER to 1)),
        Reward(coins = 60),
        Reward(boosters = mapOf(Booster.EXTRA_MOVES to 1)),
        Reward(coins = 100, boosters = mapOf(Booster.HAMMER to 1, Booster.SHUFFLE to 1)),
    )
}
