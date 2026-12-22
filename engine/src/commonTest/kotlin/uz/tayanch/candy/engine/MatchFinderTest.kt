package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MatchFinderTest {

    private fun matches(vararg rows: String) = MatchFinder.findMatches(mutableBoardOf(*rows))

    @Test
    fun findsHorizontalAndVerticalLines() {
        val found = matches(
            "G G G L",
            "A L C L",
            "C O P L",
        )

        assertEquals(2, found.size)
        assertEquals(PieceType.GRAPE, found[0].type)
        assertEquals(listOf(p(0, 0), p(0, 1), p(0, 2)), found[0].positions)
        assertEquals(PieceType.LEMON, found[1].type)
        assertEquals(listOf(p(0, 3), p(1, 3), p(2, 3)), found[1].positions)
        assertTrue(found[1].runs.single().let { !it.isHorizontal && it.length == 3 })
    }

    @Test
    fun crossingLinesFormOneGroupAndShareTheirCorner() {
        val group = matches(
            "G A L",
            "G L C",
            "G G G",
        ).single()

        assertEquals(5, group.pieces.size)
        assertEquals(2, group.runs.size)
        assertTrue(group.isCrossing)
    }

    @Test
    fun rainbowsHolesAndCratesBreakLines() {
        assertTrue(matches("G G R G G", "A L C O P").isEmpty())
        assertTrue(matches("G G . G G", "A L C O P").isEmpty())
        assertTrue(matches("G G #1 G G", "A L C O P").isEmpty())
    }

    @Test
    fun chainedPiecesStillMatch() {
        val group = matches("G& G G", "A L C").single()

        assertEquals(listOf(p(0, 0), p(0, 1), p(0, 2)), group.positions)
    }

    @Test
    fun longestRunIsReported() {
        val group = matches(
            "G G G G",
            "A L C G",
            "C O P G",
        ).single()

        assertEquals(4, group.longestRun.length)
        assertTrue(group.longestRun.isHorizontal)
        assertEquals(6, group.pieces.size)
    }

    @Test
    fun hasMatchAtChecksBothDirections() {
        val board = mutableBoardOf(
            "G A L",
            "G L C",
            "G C L",
        )

        assertTrue(MatchFinder.hasMatchAt(board, p(1, 0)))
        assertFalse(MatchFinder.hasMatchAt(board, p(1, 1)))
        assertEquals(3, MatchFinder.lineLength(board, p(0, 0), PieceType.GRAPE, isHorizontal = false))
        assertEquals(2, MatchFinder.lineLength(board, p(0, 1), PieceType.GRAPE, isHorizontal = true))
    }
}
