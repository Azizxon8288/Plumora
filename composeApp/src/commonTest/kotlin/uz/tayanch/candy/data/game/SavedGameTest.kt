package uz.tayanch.candy.data.game

import kotlinx.serialization.json.Json
import uz.tayanch.candy.TestLevels
import uz.tayanch.candy.ads.AdConfig
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEngine
import uz.tayanch.candy.engine.GameState
import uz.tayanch.candy.engine.LevelGoal
import uz.tayanch.candy.engine.LevelStatus
import uz.tayanch.candy.engine.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SavedGameTest {

    private val engine = GameEngine(TestLevels.garden)

    @Test
    fun replayingSwapsAndBoostersRebuildsTheSameState() {
        var saved = SavedGame(GameConfig.FIRST_LEVEL_NUMBER, seed = SEED)
        var state = engine.newGame(saved.seed)
        repeat(MOVES) { turn ->
            if (state.progress.status != LevelStatus.IN_PROGRESS) return@repeat
            val action = when (turn % BOOSTER_EVERY) {
                HAMMER_TURN -> SavedAction.Hammer(firstPiece(state))
                SHUFFLE_TURN -> SavedAction.Shuffle
                EXTRA_MOVES_TURN -> SavedAction.ExtraMoves(GameConfig.BOOSTER_EXTRA_MOVES)
                else -> checkNotNull(engine.findHint(state)).let { SavedAction.Swap(it.first, it.second) }
            }
            state = checkNotNull(action.applyTo(engine, state)).state
            saved += action
        }

        val stored = Json.encodeToString(SavedGame.serializer(), saved)
        val loaded = Json.decodeFromString(SavedGame.serializer(), stored)

        assertEquals(saved, loaded)
        assertEquals(state, loaded.restore(engine))
    }

    @Test
    fun onlySwapsCountAsMoves() {
        val saved = SavedGame(GameConfig.FIRST_LEVEL_NUMBER, seed = SEED) +
            SavedAction.Shuffle +
            SavedAction.Swap(Position(0, 0), Position(0, 1)) +
            SavedAction.ExtraMoves(GameConfig.BOOSTER_EXTRA_MOVES) +
            SavedAction.Hammer(Position(1, 1))

        assertEquals(1, saved.movesMade)
    }

    @Test
    fun aMoveTheEngineNoLongerAcceptsDropsTheSave() {
        val saved = SavedGame(GameConfig.FIRST_LEVEL_NUMBER, seed = SEED) + SavedAction.Swap(Position(0, 1), Position(5, 5))

        assertNull(saved.restore(engine))
    }

    @Test
    fun damagedActionsDropTheSaveInsteadOfCrashing() {
        val start = SavedGame(GameConfig.FIRST_LEVEL_NUMBER, seed = SEED)
        val damaged = listOf(
            SavedAction.Hammer(row = -3, column = 99),
            SavedAction.Swap(fromRow = 40, fromColumn = 0, toRow = 41, toColumn = 0),
            SavedAction.ExtraMoves(count = Int.MAX_VALUE),
            SavedAction.ExtraMoves(count = -1),
        )

        damaged.forEach { action -> assertNull((start + action).restore(engine), "$action") }
        assertNotNull(start.restore(engine))
    }

    @Test
    fun aSecondChanceIsReplayedOnlyAfterTheMovesRanOut() {
        // A short level that cannot be won, so the moves always run out.
        val engine = GameEngine(TestLevels.garden.copy(moveLimit = SHORT_LEVEL_MOVES, goals = listOf(LevelGoal.ReachScore(UNREACHABLE_SCORE))))
        var saved = SavedGame(GameConfig.FIRST_LEVEL_NUMBER, seed = SEED)
        var state = engine.newGame(saved.seed)
        while (state.progress.status == LevelStatus.IN_PROGRESS) {
            val move = checkNotNull(engine.findHint(state))
            saved += SavedAction.Swap(move.first, move.second)
            state = engine.swap(state, move.first, move.second).state
        }
        assertEquals(LevelStatus.LOST, state.progress.status)
        val secondChance = SavedAction.SecondChance(AdConfig.REWARDED_EXTRA_MOVES)
        saved += secondChance

        val restored = assertNotNull(saved.restore(engine))
        assertEquals(LevelStatus.IN_PROGRESS, restored.progress.status)
        assertEquals(AdConfig.REWARDED_EXTRA_MOVES, restored.progress.movesLeft)
        assertTrue(saved.usedSecondChance)

        val start = SavedGame(GameConfig.FIRST_LEVEL_NUMBER, seed = SEED)
        assertNull((start + secondChance).restore(engine), "a running level gets no second chance")
        assertNull((saved + secondChance).restore(engine), "only one per attempt")
        assertNull((saved.copy(actions = saved.actions.dropLast(1)) + SavedAction.SecondChance(count = 99)).restore(engine))
    }

    private fun firstPiece(state: GameState): Position {
        for (row in 0 until state.board.rows) {
            for (column in 0 until state.board.columns) {
                val position = Position(row, column)
                if (engine.canUseHammer(state, position)) return position
            }
        }
        error("no cell for the hammer")
    }

    private companion object {
        const val SHORT_LEVEL_MOVES = 3
        const val UNREACHABLE_SCORE = 10_000_000
        const val SEED = 2_024L
        const val MOVES = 16
        const val BOOSTER_EVERY = 5
        const val HAMMER_TURN = 1
        const val SHUFFLE_TURN = 2
        const val EXTRA_MOVES_TURN = 3
    }
}
