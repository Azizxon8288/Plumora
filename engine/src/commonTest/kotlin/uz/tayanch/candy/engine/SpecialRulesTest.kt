package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SpecialRulesTest {

    private fun creation(vararg rows: String, swapped: Set<Position> = emptySet()): SpecialCreation? {
        val board = mutableBoardOf(*rows)
        return SpecialRules.creationFor(MatchFinder.findMatches(board).single(), board, swapped)
    }

    private fun assertCreates(special: Special, position: Position, created: SpecialCreation?) {
        assertNotNull(created)
        assertEquals(special, created.special)
        assertEquals(position, created.position)
        assertEquals(PieceType.GRAPE, created.type)
    }

    @Test
    fun threeInARowMakesNothing() {
        assertNull(creation("G G G L", "A L C O"))
    }

    @Test
    fun fourInARowMakesARocketAlongTheLine() {
        assertCreates(Special.ROCKET_H, p(0, 1), creation("G G G G", "A L C O"))
        assertCreates(
            Special.ROCKET_V,
            p(1, 0),
            creation(
                "G A",
                "G L",
                "G C",
                "G O",
            ),
        )
    }

    @Test
    fun lShapeTShapeAndCrossMakeABombOnTheCrossing() {
        assertCreates(Special.BOMB, p(2, 0), creation("G A L", "G L C", "G G G"))
        assertCreates(Special.BOMB, p(0, 1), creation("G G G", "A G L", "C G O"))
        assertCreates(Special.BOMB, p(1, 1), creation("A G L", "G G G", "C G O"))
    }

    @Test
    fun fiveInARowMakesARainbowEvenWhenItAlsoCrosses() {
        assertCreates(Special.RAINBOW, p(0, 2), creation("G G G G G", "A L C O P"))
        assertCreates(
            Special.RAINBOW,
            p(0, 2),
            creation(
                "G G G G G",
                "A L G O P",
                "C O G A L",
            ),
        )
        assertCreates(Special.RAINBOW, p(0, 2), creation("G G G G G G", "A L C O P A"))
    }

    @Test
    fun theSwappedCellWinsOverTheCentre() {
        assertCreates(Special.ROCKET_H, p(0, 3), creation("G G G G", "A L C O", swapped = setOf(p(0, 3), p(1, 3))))
    }

    @Test
    fun aChainedCellIsSkippedBecauseItsPieceStays() {
        assertCreates(Special.ROCKET_H, p(0, 0), creation("G G& G G", "A L C O"))
    }

    @Test
    fun centreIsTheCrossingOrTheMiddleOfTheLongestLine() {
        val line = MatchFinder.findMatches(mutableBoardOf("L G G G G G", "A L C O P A")).single()
        val tShape = MatchFinder.findMatches(mutableBoardOf("G G G", "A G L", "C G O")).single()

        assertEquals(p(0, 3), SpecialRules.centerOf(line))
        assertEquals(p(0, 1), SpecialRules.centerOf(tShape))
    }
}
