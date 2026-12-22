package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameConfigTest {

    @Test
    fun eachPieceIsWorthTwentyTimesTheCascadeNumber() {
        assertEquals(60, GameConfig.piecePoints(pieceCount = 3, cascade = GameConfig.FIRST_CASCADE))
        assertEquals(120, GameConfig.piecePoints(pieceCount = 3, cascade = GameConfig.FIRST_CASCADE + 1))
        assertEquals(0, GameConfig.piecePoints(pieceCount = 0, cascade = 4))
    }

    @Test
    fun strongerSpecialsNeedLongerLinesAndGiveBiggerBonuses() {
        assertTrue(GameConfig.MATCH_LENGTH < GameConfig.ROCKET_LINE_LENGTH)
        assertTrue(GameConfig.ROCKET_LINE_LENGTH < GameConfig.RAINBOW_LINE_LENGTH)
        assertEquals(0, GameConfig.creationBonus(Special.NONE))
        assertEquals(GameConfig.creationBonus(Special.ROCKET_H), GameConfig.creationBonus(Special.ROCKET_V))
        assertTrue(GameConfig.creationBonus(Special.ROCKET_H) < GameConfig.creationBonus(Special.BOMB))
        assertTrue(GameConfig.creationBonus(Special.BOMB) < GameConfig.creationBonus(Special.RAINBOW))
    }
}
