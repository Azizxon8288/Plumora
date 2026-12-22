package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GravityTest {

    private fun settle(board: MutableBoard, colors: List<PieceType> = PieceType.entries): FallResult =
        Gravity.settle(board, colors, SeededRandom(TEST_RANDOM_STATE), PieceIdGenerator(board.rows * board.columns))

    private fun pathOf(result: FallResult, id: Int): Pair<Int, List<Position>> {
        val fall = (result.falls + result.spawns).single { it.piece.id == id }
        return fall.startTick to fall.path
    }

    private fun assertFull(board: MutableBoard) {
        for (row in 0 until board.rows) {
            for (column in 0 until board.columns) {
                val canHold = board.canHoldPiece(row, column)
                assertEquals(canHold, board[row, column] != null, "cell ($row, $column)\n$board")
            }
        }
    }

    @Test
    fun columnFallsTogetherAndNewPiecesQueueAboveTheBoard() {
        val board = mutableBoardOf("P", "A", "_", "_")

        val result = settle(board)

        assertEquals(listOf(1, 0), result.falls.map { it.piece.id })
        assertEquals(0 to listOf(p(1, 0), p(2, 0), p(3, 0)), pathOf(result, 1))
        assertEquals(0 to listOf(p(0, 0), p(1, 0), p(2, 0)), pathOf(result, 0))
        assertEquals(listOf(4, 5), result.spawns.map { it.piece.id })
        assertEquals(0 to listOf(p(-1, 0), p(0, 0), p(1, 0)), pathOf(result, 4))
        assertEquals(1 to listOf(p(-1, 0), p(0, 0)), pathOf(result, 5))
        assertFull(board)
    }

    @Test
    fun cellBelowAHoleOrACrateIsFilledDiagonally() {
        for (blocker in listOf(".", "#1")) {
            val board = mutableBoardOf(
                "P G A",
                "L $blocker C",
                "A _ P",
                "G O L",
            )

            val result = settle(board)

            assertEquals(listOf(3, 0), result.falls.map { it.piece.id }, "blocker $blocker")
            assertEquals(0 to listOf(p(1, 0), p(2, 1)), pathOf(result, 3))
            assertEquals(0 to listOf(p(0, 0), p(1, 0)), pathOf(result, 0))
            assertEquals(listOf(12), result.spawns.map { it.piece.id })
            assertEquals(0 to listOf(p(-1, 0), p(0, 0)), pathOf(result, 12))
            assertFull(board)
        }
    }

    @Test
    fun chainedPieceStaysAndBlocksTheColumn() {
        // The chained cherry is reached first in the bottom-up, left-to-right pass, so only
        // its chain keeps it from dropping into the empty cell below.
        val board = mutableBoardOf(
            "P G",
            "C& A",
            "_ L",
        )

        val result = settle(board)

        assertEquals(Piece(2, PieceType.CHERRY), board[1, 0])
        assertTrue(board.isChained(1, 0))
        assertEquals(listOf(3, 1), result.falls.map { it.piece.id })
        assertEquals(0 to listOf(p(1, 1), p(2, 0)), pathOf(result, 3))
        assertEquals(0 to listOf(p(0, 1), p(1, 1)), pathOf(result, 1))
        assertEquals(0 to listOf(p(-1, 1), p(0, 1)), pathOf(result, 6))
        assertFull(board)
    }

    @Test
    fun cellsUnderACrateAreFedFromBothSides() {
        val board = mutableBoardOf(
            "P G A",
            "L #1 C",
            "A _ P",
            "G _ L",
        )

        val result = settle(board)

        assertEquals(listOf(6, 3, 5, 0, 2), result.falls.map { it.piece.id })
        assertEquals(0 to listOf(p(2, 0), p(3, 1)), pathOf(result, 6))
        assertEquals(0 to listOf(p(1, 2), p(2, 1)), pathOf(result, 5))
        assertEquals(listOf(12, 13), result.spawns.map { it.piece.id })
        assertTrue(result.spawns.all { it.startTick == 0 })
        assertFull(board)
    }

    @Test
    fun newPiecesUseOnlyTheGivenColours() {
        val board = mutableBoardOf("_ _ _", "_ _ _", "_ _ _")

        val result = settle(board, colors = listOf(PieceType.LEMON))

        assertEquals(9, result.spawns.size)
        assertTrue(result.spawns.all { it.piece.type == PieceType.LEMON && !it.piece.isSpecial })
        assertTrue(result.falls.isEmpty())
        assertFull(board)
    }

    @Test
    fun fullBoardDoesNotMove() {
        val board = mutableBoardOf(*Boards.THREE_MATCH)

        val result = settle(board)

        assertTrue(result.falls.isEmpty() && result.spawns.isEmpty())
        assertEquals(boardOf(*Boards.THREE_MATCH), board.toBoard())
    }
}
