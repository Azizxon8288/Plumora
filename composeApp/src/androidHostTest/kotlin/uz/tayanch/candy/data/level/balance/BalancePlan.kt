package uz.tayanch.candy.data.level.balance

/** Win rates the bot should reach on a group of levels, from [minWinRate] to [maxWinRate]. */
internal data class DifficultyBand(val levels: IntRange, val name: String, val minWinRate: Double, val maxWinRate: Double)

/**
 * The difficulty curve of the game, measured with [BalanceBot]. Inside a band the levels get
 * harder step by step; from level 46 every fifth level is a boss and the one after it is a rest.
 */
internal object BalancePlan {

    val bands: List<DifficultyBand> = listOf(
        DifficultyBand(1..5, "tutorial", 0.95, 1.0),
        DifficultyBand(6..15, "easy", 0.75, 0.90),
        DifficultyBand(16..30, "medium", 0.55, 0.75),
        DifficultyBand(31..45, "chains", 0.35, 0.60),
        DifficultyBand(46..60, "hard", 0.35, 0.60),
    )

    private val BOSS_LEVELS = 46..60
    private const val BOSS_EVERY = 5
    private const val TUTORIAL_TARGET = 0.98
    private const val BOSS_TARGET = 0.40
    private const val REST_TARGET = 0.56

    /** Targets at the first and last level of each band; the levels between fall on a line. */
    private val curve: Map<String, Pair<Double, Double>> = mapOf(
        "easy" to (0.87 to 0.79),
        "medium" to (0.71 to 0.59),
        "chains" to (0.57 to 0.45),
        "hard" to (0.50 to 0.44),
    )

    fun bandOf(level: Int): DifficultyBand = bands.first { level in it.levels }

    fun isBoss(level: Int): Boolean = level in BOSS_LEVELS && level % BOSS_EVERY == 0

    private fun isRest(level: Int): Boolean = level in BOSS_LEVELS && isBoss(level - 1)

    /** The win rate the moves of [level] are tuned for. */
    fun targetWinRate(level: Int): Double {
        val band = bandOf(level)
        return when {
            band.name == "tutorial" -> TUTORIAL_TARGET
            isBoss(level) -> BOSS_TARGET
            isRest(level) -> REST_TARGET
            else -> {
                val (first, last) = curve.getValue(band.name)
                val span = band.levels.last - band.levels.first
                first + (last - first) * (level - band.levels.first) / span
            }
        }
    }
}
