package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoveFinderTest {

    @Test
    fun swapThatMakesALineIsValid() {
        val board = mutableBoardOf(*Boards.THREE_MATCH)

        assertTrue(MoveFinder.isValidSwap(board, p(3, 2), p(2, 2)))
        assertTrue(Swap(p(2, 2), p(3, 2)) in MoveFinder.validSwaps(board))
        assertNotNull(MoveFinder.findValidMove(board))
        assertEquals(boardOf(*Boards.THREE_MATCH), board.toBoard(), "checking moves must not change the board")
    }

    @Test
    fun patternBoardHasNoMove() {
        val board = mutableBoardOf(*patternRows(5, 5))

        assertNull(MoveFinder.findValidMove(board))
        assertTrue(MoveFinder.validSwaps(board).isEmpty())
    }

    @Test
    fun chainedHolesCratesAndEmptyCellsCannotBeSwapped() {
        val chained = Boards.THREE_MATCH.copyOf().also { it[3] = "P G G& L C" }
        assertFalse(MoveFinder.isValidSwap(mutableBoardOf(*chained), p(3, 2), p(2, 2)))

        val blocked = mutableBoardOf("G . G", "A G #1", "_ L C")
        assertFalse(MoveFinder.isValidSwap(blocked, p(0, 0), p(0, 1)))
        assertFalse(MoveFinder.isValidSwap(blocked, p(1, 1), p(1, 2)))
        assertFalse(MoveFinder.isValidSwap(blocked, p(2, 0), p(2, 1)))
    }

    @Test
    fun rainbowSwapsWithAnyPiece() {
        val board = mutableBoardOf(*patternRows(5, 5, p(2, 1) to "R"))

        assertTrue(MoveFinder.isValidSwap(board, p(2, 1), p(2, 2)))
        assertTrue(MoveFinder.isValidSwap(board, p(1, 1), p(2, 1)))
    }

    @Test
    fun twoSpecialsSwapWithoutAMatchButASpecialAndAPlainPieceDoNot() {
        val board = mutableBoardOf(*patternRows(5, 5, p(2, 1) to "O-", p(2, 2) to "P*"))

        assertTrue(MoveFinder.isValidSwap(board, p(2, 1), p(2, 2)))
        assertFalse(MoveFinder.isValidSwap(board, p(2, 2), p(2, 3)))
    }
}
