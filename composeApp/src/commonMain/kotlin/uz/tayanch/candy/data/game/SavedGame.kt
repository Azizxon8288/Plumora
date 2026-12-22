package uz.tayanch.candy.data.game

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import uz.tayanch.candy.ads.AdConfig
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEngine
import uz.tayanch.candy.engine.GameState
import uz.tayanch.candy.engine.LevelStatus
import uz.tayanch.candy.engine.MoveResult
import uz.tayanch.candy.engine.Position

/**
 * The level in progress, stored as its seed and everything the player did: swaps, boosters
 * and a second chance after a rewarded ad. The engine is deterministic, so replaying them rebuilds exactly the same board,
 * score and goals; nothing about the board itself has to be stored.
 */
@Serializable
data class SavedGame(
    val levelNumber: Int,
    val seed: Long,
    val actions: List<SavedAction> = emptyList(),
) {
    /** Swaps made so far; boosters do not count as moves. */
    val movesMade: Int get() = actions.count { it is SavedAction.Swap }

    operator fun plus(action: SavedAction): SavedGame = copy(actions = actions + action)

    /** The attempt already went on once after its moves ran out (one second chance each). */
    val usedSecondChance: Boolean get() = actions.any { it is SavedAction.SecondChance }

    /**
     * Replays the game on [engine]. Returns `null` when a stored action no longer applies, for
     * example because the level was changed by an app update or the stored data is damaged.
     */
    fun restore(engine: GameEngine): GameState? {
        var state = engine.newGame(seed)
        for (action in actions) {
            state = try {
                action.applyTo(engine, state)?.state
            } catch (_: IllegalArgumentException) {
                // The engine refuses arguments that make no sense, such as a cell off the board.
                null
            } ?: return null
        }
        return state
    }
}

/** One thing the player did during a level. */
@Serializable
sealed interface SavedAction {

    /** The result of this action on [state], or `null` when it does not apply there. */
    fun applyTo(engine: GameEngine, state: GameState): MoveResult?

    @Serializable
    @SerialName("swap")
    data class Swap(val fromRow: Int, val fromColumn: Int, val toRow: Int, val toColumn: Int) : SavedAction {
        constructor(first: Position, second: Position) : this(first.row, first.column, second.row, second.column)

        override fun applyTo(engine: GameEngine, state: GameState): MoveResult? =
            engine.swap(state, Position(fromRow, fromColumn), Position(toRow, toColumn)).takeIf { it.isAccepted }
    }

    @Serializable
    @SerialName("hammer")
    data class Hammer(val row: Int, val column: Int) : SavedAction {
        constructor(position: Position) : this(position.row, position.column)

        override fun applyTo(engine: GameEngine, state: GameState): MoveResult? {
            val target = Position(row, column)
            return if (engine.canUseHammer(state, target)) engine.useHammer(state, target) else null
        }
    }

    @Serializable
    @SerialName("shuffle")
    data object Shuffle : SavedAction {
        override fun applyTo(engine: GameEngine, state: GameState): MoveResult? =
            if (state.progress.status == LevelStatus.IN_PROGRESS) engine.shuffle(state) else null
    }

    @Serializable
    @SerialName("extra_moves")
    data class ExtraMoves(val count: Int) : SavedAction {
        override fun applyTo(engine: GameEngine, state: GameState): MoveResult? =
            if (state.progress.status == LevelStatus.IN_PROGRESS && count == GameConfig.BOOSTER_EXTRA_MOVES) {
                engine.addMoves(state, count)
            } else {
                null
            }
    }

    /** More moves after the moves ran out, for watching a rewarded ad. */
    @Serializable
    @SerialName("second_chance")
    data class SecondChance(val count: Int) : SavedAction {
        override fun applyTo(engine: GameEngine, state: GameState): MoveResult? {
            val progress = state.progress
            val ranOut = progress.status == LevelStatus.LOST && progress.movesLeft == 0
            return if (ranOut && count == AdConfig.REWARDED_EXTRA_MOVES) engine.continueAfterOutOfMoves(state, count) else null
        }
    }
}
