package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShufflerTest {

    private fun reshuffle(board: MutableBoard): GameEvent.Shuffled? = Shuffler.reshuffle(
        board,
        PieceType.entries,
        SeededRandom(TEST_RANDOM_STATE),
        PieceIdGenerator(board.rows * board.columns),
    )

    @Test
    fun deadBoardIsRearrangedKeepingChainsAndSpecials() {
        val rows = patternRows(5, 5, p(1, 1) to "L&", p(3, 3) to "L-")
        val before = boardOf(*rows)
        val board = before.toMutable()

        val event = assertNotNull(reshuffle(board))

        assertTrue(event.moves.isNotEmpty())
        assertTrue(event.removed.isEmpty() && event.added.isEmpty())
        assertTrue(BoardGenerator.isPlayable(board))
        assertEquals(before[1, 1], board[1, 1], "a chained piece never moves")
        assertTrue(board.cellsWhere { row, column -> board[row, column]?.special == Special.ROCKET_H }.size == 1)
        assertEquals(before.pieces().map { it.id }.sorted(), board.toBoard().pieces().map { it.id }.sorted())
        assertEquals(board.toBoard(), replay(before, listOf(GameStep(listOf(event)))))
    }

    @Test
    fun newPiecesReplaceAnArrangementThatCanNeverWork() {
        // No colour appears three times, so no arrangement holds a move.
        val before = boardOf(
            "P G A",
            "L C O",
            "P G A",
        )
        val board = before.toMutable()

        val event = assertNotNull(reshuffle(board))

        assertTrue(event.moves.isEmpty())
        assertEquals(before.pieces().map { it.id }, event.removed.map { it.piece.id })
        assertEquals(9, event.added.size)
        assertTrue(event.added.all { it.piece.id >= 9 })
        assertTrue(BoardGenerator.isPlayable(board))
        assertEquals(board.toBoard(), replay(before, listOf(GameStep(listOf(event)))))
    }

    @Test
    fun givesUpAndLeavesTheBoardWhenNothingCanWork() {
        val before = boardOf(
            "P G .",
            ". . .",
            ". . .",
        )
        val board = before.toMutable()

        assertNull(reshuffle(board))
        assertEquals(before, board.toBoard())
    }
}
