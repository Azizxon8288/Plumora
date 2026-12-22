package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ContinueTest {

    private val level = Level(7, 7, 5, moveLimit = 1, goals = listOf(UNREACHABLE_SCORE), starScores = TEST_STARS)
    private val engine = GameEngine(level)

    /** A game whose only move was just played: lost because the moves ran out. */
    private fun outOfMoves(seed: Long): GameState {
        val start = engine.newGame(seed)
        val move = checkNotNull(engine.findHint(start))
        val lost = engine.swap(start, move.first, move.second)
        assertEquals(LossReason.OUT_OF_MOVES, lost.eventsOf<GameEvent.Lost>().single().reason)
        return lost.state
    }

    @Test
    fun aLevelOutOfMovesGoesOnWithTheAddedMoves() {
        for (seed in 0L until SEEDS) {
            val lost = outOfMoves(seed)
            val result = engine.continueAfterOutOfMoves(lost, EXTRA)
            val progress = result.state.progress
            assertEquals(LevelStatus.IN_PROGRESS, progress.status)
            assertEquals(EXTRA, progress.movesLeft)
            assertEquals(lost.progress.score, progress.score)
            assertEquals(lost.progress.goals, progress.goals)
            assertEquals(GameEvent.MovesAdded(EXTRA, EXTRA), result.events.first())
            assertEquals(result.state.board, replay(lost.board, result.steps), "the events lead to the new board")
            assertTrue(engine.validMoves(result.state).isNotEmpty(), "seed $seed: the board has a move")
        }
    }

    @Test
    fun aBoardWithoutAMoveIsShuffledWhenTheGameGoesOn() {
        val board = boardOf(*patternRows(5, 5))
        val stuckLevel = levelFor(board, moveLimit = 1)
        val stuckEngine = GameEngine(stuckLevel)
        val start = stateOf(board, stuckLevel)
        assertTrue(stuckEngine.validMoves(start).isEmpty(), "the drawn board has no move")
        val lost = start.copy(progress = start.progress.copy(movesLeft = 0, status = LevelStatus.LOST))

        val result = stuckEngine.continueAfterOutOfMoves(lost, EXTRA)

        assertEquals(LevelStatus.IN_PROGRESS, result.state.progress.status)
        assertTrue(result.events.any { it is GameEvent.Shuffled })
        assertEquals(result.state.board, replay(board, result.steps))
        assertTrue(stuckEngine.validMoves(result.state).isNotEmpty())
    }

    @Test
    fun theSameLostGameAlwaysGoesOnTheSameWay() {
        val lost = outOfMoves(SEED)
        assertEquals(engine.continueAfterOutOfMoves(lost, EXTRA), engine.continueAfterOutOfMoves(lost, EXTRA))
    }

    @Test
    fun onlyALevelWhoseMovesRanOutCanGoOn() {
        val start = engine.newGame(SEED)
        assertFailsWith<IllegalArgumentException>("in progress") { engine.continueAfterOutOfMoves(start, EXTRA) }
        val stuck = start.copy(progress = start.progress.copy(status = LevelStatus.LOST))
        assertFailsWith<IllegalArgumentException>("lost with moves left") { engine.continueAfterOutOfMoves(stuck, EXTRA) }
        val won = start.copy(progress = start.progress.copy(movesLeft = 0, status = LevelStatus.WON))
        assertFailsWith<IllegalArgumentException>("won") { engine.continueAfterOutOfMoves(won, EXTRA) }
        assertFailsWith<IllegalArgumentException>("no moves") { engine.continueAfterOutOfMoves(outOfMoves(SEED), 0) }
    }

    private companion object {
        const val EXTRA = 5
        const val SEEDS = 30L
        const val SEED = 7L
    }
}
