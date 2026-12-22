package uz.tayanch.candy.engine

/**
 * Everything needed to continue a game. [randomState] and [nextPieceId] make the rest of the
 * game deterministic: the same state and the same swaps always give the same results.
 */
data class GameState(
    val board: Board,
    val progress: LevelProgress,
    val randomState: Long,
    val nextPieceId: Int,
)

enum class LevelStatus { IN_PROGRESS, WON, LOST }

data class GoalState(val goal: LevelGoal, val current: Int) {
    val isComplete: Boolean get() = current >= goal.target
}

/** Score, moves and goals of the level being played. [stars] are 0 until the level is won. */
data class LevelProgress(
    val score: Int,
    val movesLeft: Int,
    val goals: List<GoalState>,
    val status: LevelStatus,
    val stars: Int,
) {
    val allGoalsComplete: Boolean get() = goals.all { it.isComplete }

    companion object {
        fun initial(level: Level): LevelProgress = LevelProgress(
            score = 0,
            movesLeft = level.moveLimit,
            goals = level.goals.map { GoalState(it, current = 0) },
            status = LevelStatus.IN_PROGRESS,
            stars = 0,
        )
    }
}

enum class RejectReason {
    LEVEL_FINISHED,
    OUT_OF_BOUNDS,
    NOT_ADJACENT,

    /** One of the cells is empty, a hole, a crate or a chained piece. */
    NOT_MOVABLE,

    /** The swap neither makes a match nor combines specials. */
    NO_MATCH,
}

enum class LossReason {
    OUT_OF_MOVES,

    /** No move was left and neither shuffling nor new pieces could make one. */
    NO_MOVES_LEFT,
}

/** The state after a swap and the steps that lead to it. A rejected swap returns the old state. */
data class MoveResult(val state: GameState, val steps: List<GameStep>) {
    /** `false` only for a rejected swap, which changes nothing. */
    val isAccepted: Boolean get() = steps.first().events.first() !is GameEvent.SwapRejected
}
