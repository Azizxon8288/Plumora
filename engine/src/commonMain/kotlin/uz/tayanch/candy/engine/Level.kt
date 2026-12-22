package uz.tayanch.candy.engine

/** What the player must achieve on a level. A level can combine several goals. */
sealed interface LevelGoal {
    val target: Int

    /** Reach [target] points. */
    data class ReachScore(override val target: Int) : LevelGoal

    /** Remove [target] pieces of [type]. */
    data class Collect(val type: PieceType, override val target: Int) : LevelGoal

    /** Clear the ice completely from [target] cells. */
    data class ClearIce(override val target: Int) : LevelGoal

    /** Break [target] crates completely. */
    data class BreakCrates(override val target: Int) : LevelGoal
}

/** Scores needed for one, two and three stars. */
data class StarScores(val oneStar: Int, val twoStars: Int, val threeStars: Int) {
    init {
        require(oneStar > 0) { "the one-star score must be positive, was $oneStar" }
        require(oneStar < twoStars && twoStars < threeStars) {
            "star scores must increase, were $oneStar, $twoStars, $threeStars"
        }
    }

    /** Stars that [score] reaches on its own, from none to three. */
    fun starsFor(score: Int): Int = listOf(oneStar, twoStars, threeStars).count { score >= it }
}

/**
 * Everything that makes one level: board shape, colours, moves, goals and blockers.
 * Positions are rows and columns of a [rows] x [columns] board. An invalid level is rejected
 * on construction, with every problem listed in the message.
 */
data class Level(
    val rows: Int,
    val columns: Int,
    val colorCount: Int,
    val moveLimit: Int,
    val goals: List<LevelGoal>,
    val starScores: StarScores,
    val holes: Set<Position> = emptySet(),
    val ice: Map<Position, Int> = emptyMap(),
    val crates: Map<Position, Int> = emptyMap(),
    val chains: Set<Position> = emptySet(),
) {
    init {
        val problems = LevelValidator.problems(this)
        require(problems.isEmpty()) { "invalid level: ${problems.joinToString(separator = "; ")}" }
    }

    /** The colours that appear on this level: the first [colorCount] kinds. */
    val colors: List<PieceType> = PieceType.entries.take(colorCount)
}

internal object LevelValidator {

    fun problems(level: Level): List<String> = buildList {
        addSizeProblems(level)
        addGoalProblems(level)
        addCellProblems(level)
        // Refilling can only be judged on a board whose shape is valid.
        if (isEmpty()) addRefillProblems(level)
    }

    private fun MutableList<String>.addSizeProblems(level: Level) {
        val sides = GameConfig.MIN_BOARD_SIDE..GameConfig.MAX_BOARD_SIDE
        if (level.rows !in sides) add("rows must be in $sides, was ${level.rows}")
        if (level.columns !in sides) add("columns must be in $sides, was ${level.columns}")
        val colorCounts = GameConfig.MIN_COLORS..PieceType.entries.size
        if (level.colorCount !in colorCounts) add("colorCount must be in $colorCounts, was ${level.colorCount}")
        if (level.moveLimit <= 0) add("moveLimit must be positive, was ${level.moveLimit}")
    }

    private fun MutableList<String>.addGoalProblems(level: Level) {
        if (level.goals.isEmpty()) add("a level needs at least one goal")
        for (goal in level.goals) {
            if (goal.target <= 0) add("$goal needs a positive target")
            when (goal) {
                is LevelGoal.Collect -> if (goal.type.ordinal >= level.colorCount) {
                    add("$goal collects a colour that does not appear on this level")
                }
                is LevelGoal.ClearIce -> if (goal.target > level.ice.size) {
                    add("$goal needs more ice cells than the level has (${level.ice.size})")
                }
                is LevelGoal.BreakCrates -> if (goal.target > level.crates.size) {
                    add("$goal needs more crates than the level has (${level.crates.size})")
                }
                is LevelGoal.ReachScore -> Unit
            }
        }
        level.goals.groupBy(::goalKind).filterValues { it.size > 1 }.keys.forEach { kind ->
            add("a level can have only one $kind goal")
        }
    }

    private fun MutableList<String>.addCellProblems(level: Level) {
        val blockerCells = level.ice.keys + level.crates.keys + level.chains
        (level.holes + blockerCells)
            .filterNot { it.row in 0 until level.rows && it.column in 0 until level.columns }
            .forEach { add("cell $it is outside the ${level.rows}x${level.columns} board") }
        level.ice.filterValues { it !in MIN_LAYERS..GameConfig.MAX_ICE_LAYERS }.forEach { (position, layers) ->
            add("ice at $position must have $MIN_LAYERS..${GameConfig.MAX_ICE_LAYERS} layers, has $layers")
        }
        level.crates.filterValues { it !in MIN_LAYERS..GameConfig.MAX_CRATE_LAYERS }.forEach { (position, layers) ->
            add("crate at $position must have $MIN_LAYERS..${GameConfig.MAX_CRATE_LAYERS} layers, has $layers")
        }
        (level.holes intersect blockerCells).forEach { add("hole $it cannot carry a blocker") }
        (level.crates.keys intersect (level.ice.keys + level.chains)).forEach {
            add("crate $it cannot share its cell with ice or a chain")
        }
        if (level.holes.size >= level.rows * level.columns) add("the board has no playable cells")
    }

    /**
     * Every playable cell must be reachable by falling pieces: from the top row, straight or
     * diagonally down, through cells that never block (no crate, no chain). A crate or chain
     * cell needs such a cell right above it or diagonally above it, for when it opens up.
     * Under this condition gravity always fills the whole board.
     */
    private fun MutableList<String>.addRefillProblems(level: Level) {
        val reachable = Array(level.rows) { BooleanArray(level.columns) }
        for (row in 0 until level.rows) {
            for (column in 0 until level.columns) {
                val position = Position(row, column)
                if (position in level.holes) continue
                val fed = row == 0 || ((column - SIDE_STEP)..(column + SIDE_STEP)).any { source ->
                    source in 0 until level.columns && reachable[row - 1][source]
                }
                val blocked = position in level.crates || position in level.chains
                if (!blocked) reachable[row][column] = fed
                if (!fed) add("cell $position can never be refilled: no open path leads to it from the top row")
            }
        }
    }

    private fun goalKind(goal: LevelGoal): String = when (goal) {
        is LevelGoal.ReachScore -> "score"
        is LevelGoal.Collect -> "${goal.type} collection"
        is LevelGoal.ClearIce -> "ice"
        is LevelGoal.BreakCrates -> "crate"
    }

    private const val MIN_LAYERS = 1

    /** Pieces fall straight down or one column to the side. */
    private const val SIDE_STEP = 1
}
