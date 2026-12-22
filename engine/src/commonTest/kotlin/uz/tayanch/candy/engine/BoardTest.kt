package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardTest {

    private val board = boardOf(
        "P~2 #3 .",
        "G& A- R",
        "_~ C* O|",
    )

    @Test
    fun readsPiecesAndBlockers() {
        assertEquals(Piece(0, PieceType.POMEGRANATE), board[0, 0])
        assertEquals(2, board.iceAt(0, 0))
        assertEquals(3, board.crateAt(0, 1))
        assertNull(board[0, 1])
        assertTrue(board.isHole(0, 2))
        assertTrue(board.isChained(1, 0))
        assertEquals(Piece(4, PieceType.APRICOT, Special.ROCKET_H), board[1, 1])
        assertEquals(Special.RAINBOW, board[1, 2]?.special)
        assertNull(board[2, 0])
        assertEquals(1, board.iceAt(p(2, 0)))
        assertEquals(Special.BOMB, board[p(2, 1)]?.special)
        assertEquals(Special.ROCKET_V, board[2, 2]?.special)
        assertFalse(board.isChained(p(2, 2)))
    }

    @Test
    fun rejectsCellsOutsideTheBoard() {
        assertFalse(board.contains(-1, 0))
        assertFalse(board.contains(p(0, 3)))
        assertFailsWith<IllegalArgumentException> { board[-1, 0] }
        assertFailsWith<IllegalArgumentException> { board.iceAt(3, 0) }
    }

    @Test
    fun mutableCopyDoesNotChangeTheSnapshot() {
        val mutable = board.toMutable()
        mutable[0, 0] = null
        mutable.setIce(p(0, 0), 0)
        mutable.setChained(p(1, 0), chained = false)

        assertEquals(Piece(0, PieceType.POMEGRANATE), board[0, 0])
        assertEquals(2, board.iceAt(0, 0))
        assertTrue(board.isChained(1, 0))
        assertEquals(board, board.toMutable().toBoard())
    }

    @Test
    fun equalityIncludesBlockers() {
        val withoutIce = boardOf("P G", "A L")
        val withIce = boardOf("P~ G", "A L")

        assertNotEquals(withoutIce, withIce)
        assertEquals(withIce, boardOf("P~ G", "A L"))
        assertEquals(withIce.hashCode(), boardOf("P~ G", "A L").hashCode())
    }

    @Test
    fun levelLayoutHasBlockersButNoPieces() {
        val level = Level(
            rows = 3,
            columns = 3,
            colorCount = 3,
            moveLimit = 5,
            goals = listOf(LevelGoal.ReachScore(100)),
            starScores = TEST_STARS,
            holes = setOf(p(0, 2)),
            ice = mapOf(p(2, 2) to 2),
            crates = mapOf(p(1, 1) to 1),
            chains = setOf(p(2, 0)),
        )

        val layout = MutableBoard.forLevel(level)

        assertTrue(layout.isHole(p(0, 2)))
        assertEquals(2, layout.iceAt(p(2, 2)))
        assertEquals(1, layout.crateAt(p(1, 1)))
        assertTrue(layout.isChained(p(2, 0)))
        assertTrue(layout.toBoard().pieces().isEmpty())
    }

    @Test
    fun cellPredicatesDescribeWhatCanHoldAndPassPieces() {
        val mutable = board.toMutable()

        assertTrue(mutable.canHoldPiece(0, 0))
        assertFalse(mutable.canHoldPiece(0, 1))
        assertFalse(mutable.canHoldPiece(0, 2))
        assertTrue(mutable.blocksFall(1, 0))
        assertFalse(mutable.blocksFall(1, 1))
        assertFalse(mutable.isMovable(p(1, 0)))
        assertTrue(mutable.isMovable(p(1, 1)))
        assertFalse(mutable.isMovable(p(2, 0)))
        assertFalse(mutable.isMovable(p(5, 5)))
    }
}
