package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HintTest {

    /**
     * Lemons: (0, 0)↔(1, 0) or (0, 2)↔(1, 2) each line up three. Grapes: (2, 2)↔(3, 2) lines up
     * five and makes a rainbow, worth the most points.
     */
    private val twoChoices = arrayOf(
        "L L A O C",
        "A L L O P",
        "G G P G G",
        "P G G L C",
        "A L C O P",
    )

    private fun hint(goals: List<LevelGoal>): Swap? {
        val board = boardOf(*twoChoices)
        val level = levelFor(board, goals = goals)
        return GameEngine(level).findHint(stateOf(board, level))
    }

    @Test
    fun hintPrefersTheHighestScoreWhenOnlyScoreCounts() {
        assertEquals(Swap(p(2, 2), p(3, 2)), hint(listOf(UNREACHABLE_SCORE)))
    }

    @Test
    fun hintPrefersGoalProgressOverScoreAndTakesTheFirstOfEqualMoves() {
        assertEquals(Swap(p(0, 0), p(1, 0)), hint(listOf(LevelGoal.Collect(PieceType.LEMON, 30), UNREACHABLE_SCORE)))
    }

    @Test
    fun hintCountsOnlyWhatThePlayerCanSee() {
        // Whatever falls in afterwards is random, so the hint does not depend on the seed.
        val board = boardOf(*twoChoices)
        val level = levelFor(board)
        val engine = GameEngine(level)
        val hints = (0L until 20L).map { seed -> engine.findHint(stateOf(board, level, randomState = seed)) }.toSet()
        assertEquals(setOf(Swap(p(2, 2), p(3, 2))), hints)
    }

    @Test
    fun hintIsAlwaysAValidMoveAndChangesNothing() {
        val level = Level(9, 9, 6, 30, listOf(LevelGoal.ReachScore(100_000)), TEST_STARS)
        val engine = GameEngine(level)
        for (seed in 0L until 10L) {
            val state = engine.newGame(seed)
            val hint = assertNotNull(engine.findHint(state))
            assertTrue(MoveFinder.isValidSwap(state.board.toMutable(), hint.first, hint.second))
            assertEquals(engine.newGame(seed), state, "the hint must not touch the state")
        }
    }

    @Test
    fun validMovesAreExactlyTheSwapsTheEngineAccepts() {
        val level = Level(8, 8, 5, 30, listOf(LevelGoal.ReachScore(100_000)), TEST_STARS, chains = setOf(p(3, 3)))
        val engine = GameEngine(level)
        for (seed in 0L until 10L) {
            val state = engine.newGame(seed)
            val accepted = buildList {
                for (row in 0 until level.rows) {
                    for (column in 0 until level.columns) {
                        val here = p(row, column)
                        for (other in listOf(p(row, column + 1), p(row + 1, column))) {
                            if (engine.swap(state, here, other).isAccepted) add(Swap(here, other))
                        }
                    }
                }
            }
            assertEquals(accepted.toSet(), engine.validMoves(state).toSet())
            assertTrue(engine.validMoves(state).isNotEmpty())
        }
    }

    @Test
    fun aFinishedLevelHasNoValidMoves() {
        val level = Level(5, 5, 4, 1, listOf(LevelGoal.ReachScore(100_000)), TEST_STARS)
        val engine = GameEngine(level)
        val state = engine.newGame(SEED)
        val hint = assertNotNull(engine.findHint(state))
        val finished = engine.swap(state, hint.first, hint.second).state
        assertEquals(LevelStatus.LOST, finished.progress.status)
        assertEquals(emptyList(), engine.validMoves(finished))
    }

    private companion object {
        const val SEED = 7L
    }
}
