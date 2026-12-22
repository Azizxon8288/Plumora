package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlockerTest {

    private fun firstBlockerStep(result: MoveResult): List<GameEvent> =
        result.stepsWith<GameEvent.BlockerHit>().first().events

    @Test
    fun matchOnIceRemovesOneLayer() {
        val rows = Boards.THREE_MATCH.copyOf().also { it[2] = "G~ G~2 P L A" }
        val board = boardOf(*rows)
        val level = levelFor(board, goals = listOf(LevelGoal.ClearIce(2), UNREACHABLE_SCORE))

        val result = Fixture(board, level).swap(p(3, 2), p(2, 2))

        assertEquals(
            listOf(
                GameEvent.BlockerHit(p(2, 0), Blocker.ICE, 0),
                GameEvent.BlockerHit(p(2, 1), Blocker.ICE, 1),
                GameEvent.GoalProgress(0, LevelGoal.ClearIce(2), 1),
            ),
            firstBlockerStep(result),
        )
    }

    @Test
    fun matchNextToACrateHitsItOnceEvenWhenTouchingItTwice() {
        // The L shape touches the crate at (1, 1) from (1, 0) and from (2, 1).
        val rows = Boards.L_SHAPE.copyOf().also { it[1] = "G #2 C O P" }
        val result = Fixture(boardOf(*rows)).swap(p(3, 0), p(2, 0))

        assertEquals(listOf(GameEvent.BlockerHit(p(1, 1), Blocker.CRATE, 1)), firstBlockerStep(result))
    }

    @Test
    fun rocketBreaksACrateInItsRow() {
        val rows = Boards.ROCKET_IN_MATCH.copyOf().also { it[2] = "G- G P L #1" }
        val board = boardOf(*rows)
        val level = levelFor(board, goals = listOf(LevelGoal.BreakCrates(1), UNREACHABLE_SCORE))

        val result = Fixture(board, level).swap(p(3, 2), p(2, 2))

        val rocket = result.eventsOf<GameEvent.SpecialActivated>().first()
        assertEquals(listOf(13), rocket.cleared.map { it.piece.id })
        assertEquals(
            listOf(
                GameEvent.BlockerHit(p(2, 4), Blocker.CRATE, 0),
                GameEvent.GoalProgress(0, LevelGoal.BreakCrates(1), 1),
            ),
            firstBlockerStep(result),
        )
        assertEquals(0, result.state.board.crateAt(2, 4))
        assertTrue(result.state.board[2, 4] != null, "the opened cell is refilled")
    }

    @Test
    fun chainedPieceInAMatchStaysAndLosesItsChain() {
        val rows = Boards.THREE_MATCH.copyOf().also { it[2] = "G& G P L A" }
        val result = Fixture(boardOf(*rows)).swap(p(3, 2), p(2, 2))

        val matched = result.eventsOf<GameEvent.Matched>().first()
        assertEquals(3, matched.matches.single().pieces.size)
        assertEquals(listOf(11, 17), matched.cleared.map { it.piece.id })
        assertEquals(GameEvent.ScoreAdded(40, 40, p(2, 1)), result.steps[1].events[1])
        assertEquals(listOf(GameEvent.BlockerHit(p(2, 0), Blocker.CHAIN, 0)), firstBlockerStep(result).take(1))
    }

    @Test
    fun specialIsNotPlacedOnAChainedPiece() {
        // Four grapes; the swapped cell is free, so the rocket goes there and the chained grape stays.
        val rows = Boards.FOUR_IN_ROW.copyOf().also { it[2] = "G& G P G A" }
        val result = Fixture(boardOf(*rows)).swap(p(3, 2), p(2, 2))

        val created = result.eventsOf<GameEvent.SpecialCreated>().first()
        assertEquals(p(2, 2), created.piece.position)
        assertEquals(Special.ROCKET_H, created.piece.piece.special)
    }
}
