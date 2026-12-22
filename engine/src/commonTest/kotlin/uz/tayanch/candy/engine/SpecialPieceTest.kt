package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpecialPieceTest {

    private fun firstCreated(result: MoveResult): GameEvent.SpecialCreated =
        result.eventsOf<GameEvent.SpecialCreated>().first()

    /** Steps of the first cascade only, from the match to the new specials. */
    private fun creationStep(result: MoveResult): List<GameEvent> =
        result.stepsWith<GameEvent.SpecialCreated>().first().events

    @Test
    fun fourInARowMakesARowRocketWhereThePieceWasDragged() {
        val result = Fixture(boardOf(*Boards.FOUR_IN_ROW)).swap(p(3, 2), p(2, 2))

        assertEquals(4, result.eventsOf<GameEvent.Matched>().first().cleared.size)
        assertEquals(
            GameEvent.SpecialCreated(1, PlacedPiece(Piece(25, PieceType.GRAPE, Special.ROCKET_H), p(2, 2))),
            firstCreated(result),
        )
        assertEquals(
            GameEvent.ScoreAdded(GameConfig.ROCKET_CREATION_BONUS, total = 80 + 60, position = p(2, 2)),
            creationStep(result)[1],
        )
    }

    @Test
    fun fourInAColumnMakesAColumnRocket() {
        val result = Fixture(boardOf(*Boards.FOUR_IN_COLUMN)).swap(p(2, 3), p(2, 2))

        assertEquals(
            GameEvent.SpecialCreated(1, PlacedPiece(Piece(25, PieceType.GRAPE, Special.ROCKET_V), p(2, 2))),
            firstCreated(result),
        )
    }

    @Test
    fun lShapeMakesABombAndCountsTheCornerOnce() {
        val result = Fixture(boardOf(*Boards.L_SHAPE)).swap(p(3, 0), p(2, 0))

        val matched = result.eventsOf<GameEvent.Matched>().first()
        assertEquals(listOf(0, 5, 15, 11, 12), matched.cleared.map { it.piece.id })
        assertEquals(GameEvent.ScoreAdded(100, 100, p(2, 0)), result.steps[1].events[1])
        assertEquals(
            GameEvent.SpecialCreated(1, PlacedPiece(Piece(25, PieceType.GRAPE, Special.BOMB), p(2, 0))),
            firstCreated(result),
        )
    }

    @Test
    fun fiveInARowMakesARainbow() {
        val result = Fixture(boardOf(*Boards.FIVE_IN_ROW)).swap(p(3, 2), p(2, 2))

        assertEquals(5, result.eventsOf<GameEvent.Matched>().first().cleared.size)
        assertEquals(
            GameEvent.SpecialCreated(1, PlacedPiece(Piece(25, PieceType.GRAPE, Special.RAINBOW), p(2, 2))),
            firstCreated(result),
        )
        assertEquals(GameConfig.RAINBOW_CREATION_BONUS, (creationStep(result)[1] as GameEvent.ScoreAdded).points)
    }

    @Test
    fun rocketInAMatchClearsItsRow() {
        val result = Fixture(boardOf(*Boards.ROCKET_IN_MATCH)).swap(p(3, 2), p(2, 2))

        val wave = result.steps[2].events
        val activated = wave[0] as GameEvent.SpecialActivated
        assertEquals(PlacedPiece(Piece(10, PieceType.GRAPE, Special.ROCKET_H), p(2, 0)), activated.special)
        assertNull(activated.partner)
        assertEquals(listOf(13, 14), activated.cleared.map { it.piece.id })
        assertEquals(GameEvent.ScoreAdded(40, 60 + 40, p(2, 0)), wave[1])
    }

    @Test
    fun specialsHitByAnExplosionGoOffInTheNextWave() {
        val result = Fixture(boardOf(*Boards.ROCKET_THEN_BOMB)).swap(p(3, 2), p(2, 2))

        val rocket = result.steps[2].events[0] as GameEvent.SpecialActivated
        val bomb = result.steps[3].events[0] as GameEvent.SpecialActivated
        assertEquals(listOf(13, 14), rocket.cleared.map { it.piece.id })
        assertEquals(Special.BOMB, bomb.special.piece.special)
        assertEquals(p(2, 4), bomb.special.position)
        assertEquals(listOf(8, 9, 18, 19), bomb.cleared.map { it.piece.id })
        assertEquals(GameEvent.ScoreAdded(80, 60 + 40 + 80, p(2, 4)), result.steps[3].events[1])
    }

    @Test
    fun rainbowHitByAnExplosionTakesTheMostCommonColour() {
        val rows = Boards.ROCKET_IN_MATCH.copyOf().also { it[2] = "G- G P L R" }
        val board = boardOf(*rows)
        val mostCommon = SpecialEffects.mostCommonType(
            board.toMutable().apply {
                // The board as the rainbow sees it: the match and the rocket's row are gone.
                for (column in 0 until 5) this[2, column] = null
                this[3, 2] = Piece(12, PieceType.POMEGRANATE)
            },
        )

        val result = Fixture(board).swap(p(3, 2), p(2, 2))

        val rainbow = result.steps[3].events[0] as GameEvent.SpecialActivated
        assertEquals(Special.RAINBOW, rainbow.special.piece.special)
        assertTrue(rainbow.cleared.isNotEmpty())
        assertTrue(rainbow.cleared.all { it.piece.type == mostCommon })
    }
}
