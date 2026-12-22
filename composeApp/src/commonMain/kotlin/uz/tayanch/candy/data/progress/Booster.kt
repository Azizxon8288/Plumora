package uz.tayanch.candy.data.progress

import kotlinx.serialization.Serializable

/** Helpers bought with coins or won as daily rewards. */
@Serializable
enum class Booster {
    /** Hits one cell. */
    HAMMER,

    /** Rearranges the board. */
    SHUFFLE,

    /** Adds [uz.tayanch.candy.engine.GameConfig.BOOSTER_EXTRA_MOVES] moves. */
    EXTRA_MOVES,
}

/** Coins and boosters given at once, for example by a daily reward. */
data class Reward(
    val coins: Int = 0,
    val boosters: Map<Booster, Int> = emptyMap(),
)
