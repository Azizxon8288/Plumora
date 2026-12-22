package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpecialEffectsTest {

    private val board = mutableBoardOf(*patternRows(5, 5))

    @Test
    fun rocketsClearTheirRowOrColumn() {
        assertEquals(
            (0 until 5).map { p(1, it) },
            SpecialEffects.activationArea(board, Special.ROCKET_H, p(1, 3)),
        )
        assertEquals(
            (0 until 5).map { p(it, 3) },
            SpecialEffects.activationArea(board, Special.ROCKET_V, p(1, 3)),
        )
    }

    @Test
    fun bombClearsASquareCutByTheEdges() {
        assertEquals(9, SpecialEffects.activationArea(board, Special.BOMB, p(2, 2)).size)
        assertEquals(
            listOf(p(0, 0), p(0, 1), p(1, 0), p(1, 1)),
            SpecialEffects.activationArea(board, Special.BOMB, p(0, 0)),
        )
    }

    @Test
    fun rainbowSetOffTakesTheMostCommonColour() {
        val mixed = mutableBoardOf(
            "G L G",
            "L G R",
            "C C C",
        )

        // Grape and cherry both appear three times: the earlier kind wins.
        assertEquals(PieceType.GRAPE, SpecialEffects.mostCommonType(mixed))
        assertEquals(
            listOf(p(0, 0), p(0, 2), p(1, 1)),
            SpecialEffects.activationArea(mixed, Special.RAINBOW, p(1, 2)),
        )
    }

    @Test
    fun rainbowFindsNothingOnABoardWithoutColours() {
        val empty = mutableBoardOf("R _ _", "_ _ _", "_ _ _")

        assertNull(SpecialEffects.mostCommonType(empty))
        assertTrue(SpecialEffects.activationArea(empty, Special.RAINBOW, p(0, 0)).isEmpty())
    }

    @Test
    fun combinationShapesHaveTheExpectedSize() {
        assertEquals(9, SpecialEffects.cross(board, p(2, 2), GameConfig.ROCKET_PAIR_HALF_WIDTH).size)
        assertEquals(21, SpecialEffects.cross(board, p(2, 2), GameConfig.ROCKET_BOMB_HALF_WIDTH).size)
        assertEquals(25, SpecialEffects.square(board, p(2, 2), GameConfig.BOMB_PAIR_RADIUS).size)
        assertEquals(25, SpecialEffects.allCells(board).size)
    }
}
