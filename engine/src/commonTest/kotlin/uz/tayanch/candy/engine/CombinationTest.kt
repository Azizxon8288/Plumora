package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Swapping two specials, or a rainbow with anything. Boards are the move-less pattern plus the specials. */
class CombinationTest {

    private fun combine(rows: Array<String>, first: Position, second: Position, level: Level? = null): MoveResult {
        val board = boardOf(*rows)
        return Fixture(board, level ?: levelFor(board)).swap(first, second)
    }

    private fun MoveResult.combination(): GameEvent.SpecialActivated =
        eventsOf<GameEvent.SpecialActivated>().first { it.partner != null }

    /** Pieces removed in the first cascade, before anything fell. */
    private fun MoveResult.clearedBeforeFirstFall(): List<PlacedPiece> {
        val firstFall = steps.indexOfFirst { step -> step.events.any { it is GameEvent.Spawned } }
        return steps.take(firstFall).flatMap { it.events }.flatMap { event ->
            when (event) {
                is GameEvent.Matched -> event.cleared
                is GameEvent.SpecialActivated -> event.cleared
                else -> emptyList()
            }
        }
    }

    @Test
    fun twoRocketsClearOneRowAndOneColumn() {
        val result = combine(patternRows(5, 5, p(2, 1) to "O-", p(2, 2) to "P|"), p(2, 1), p(2, 2))

        val combination = result.combination()
        assertEquals(PlacedPiece(Piece(11, PieceType.PLUM, Special.ROCKET_H), p(2, 2)), combination.special)
        assertEquals(PlacedPiece(Piece(12, PieceType.POMEGRANATE, Special.ROCKET_V), p(2, 1)), combination.partner)
        assertEquals(listOf(11, 12, 2, 7, 10, 13, 14, 17, 22), combination.cleared.map { it.piece.id })
        assertEquals(GameEvent.ScoreAdded(180, 180, p(2, 2)), result.steps[1].events[1])
        assertEquals(9, result.clearedBeforeFirstFall().size, "consumed rockets do not go off again")
    }

    @Test
    fun rocketAndBombClearThreeRowsAndThreeColumns() {
        val result = combine(patternRows(5, 5, p(2, 1) to "O-", p(2, 2) to "P*"), p(2, 1), p(2, 2))

        val cleared = result.combination().cleared.map { it.position }.toSet()
        assertEquals(21, cleared.size)
        assertTrue(cleared.all { it.row in 1..3 || it.column in 1..3 })
    }

    @Test
    fun twoBombsClearAFiveByFiveSquare() {
        val result = combine(patternRows(7, 7, p(3, 2) to "A*", p(3, 3) to "L*"), p(3, 2), p(3, 3))

        val cleared = result.combination().cleared.map { it.position }.toSet()
        assertEquals((1..5).flatMap { row -> (1..5).map { p(row, it) } }.toSet(), cleared)
    }

    @Test
    fun rainbowWithAPlainPieceTakesEveryPieceOfItsColour() {
        val rows = patternRows(5, 5, p(2, 1) to "R")
        val board = boardOf(*rows)
        val level = levelFor(board, goals = listOf(LevelGoal.Collect(PieceType.POMEGRANATE, 50), UNREACHABLE_SCORE))

        val result = combine(rows, p(2, 1), p(2, 2), level)

        val combination = result.combination()
        assertEquals(Special.RAINBOW, combination.special.piece.special)
        assertEquals(listOf(11, 0, 9, 12, 15, 24), combination.cleared.map { it.piece.id })
        assertEquals(
            GameEvent.GoalProgress(0, LevelGoal.Collect(PieceType.POMEGRANATE, 50), 5),
            result.steps[1].events.filterIsInstance<GameEvent.GoalProgress>().first(),
            "the rainbow itself does not count as a colour",
        )
    }

    @Test
    fun rainbowWithARocketTurnsTheColourIntoRocketsThatAllGoOff() {
        val result = combine(patternRows(5, 5, p(2, 1) to "R", p(2, 2) to "P-"), p(2, 1), p(2, 2))

        val converted = result.steps[1].events.filterIsInstance<GameEvent.SpecialCreated>()
        assertEquals(listOf(0, 9, 15, 24), converted.map { it.piece.piece.id })
        assertTrue(converted.all { it.piece.piece.special == Special.ROCKET_H })
        assertEquals(listOf(11, 0, 9, 12, 15, 24), result.combination().cleared.map { it.piece.id })
        val wave = result.steps[3].events.filterIsInstance<GameEvent.SpecialActivated>()
        assertEquals(listOf(0, 9, 12, 15, 24), wave.map { it.special.piece.id })
        assertEquals(25, result.clearedBeforeFirstFall().size, "five row rockets clear the whole board")
    }

    @Test
    fun rainbowWithABombTurnsTheColourIntoBombs() {
        val result = combine(patternRows(5, 5, p(2, 1) to "R", p(2, 2) to "P*"), p(2, 1), p(2, 2))

        val converted = result.steps[1].events.filterIsInstance<GameEvent.SpecialCreated>()
        assertTrue(converted.isNotEmpty() && converted.all { it.piece.piece.special == Special.BOMB })
        assertEquals(5, result.steps[3].events.count { it is GameEvent.SpecialActivated })
    }

    @Test
    fun twoRainbowsClearTheWholeBoard() {
        val result = combine(patternRows(5, 5, p(2, 1) to "R", p(2, 2) to "R"), p(2, 1), p(2, 2))

        assertEquals(25, result.combination().cleared.size)
        assertEquals(25, result.clearedBeforeFirstFall().size)
    }

    @Test
    fun combinationAreaCrossesCratesAndBreaksChains() {
        val result = combine(
            patternRows(5, 5, p(2, 1) to "O-", p(2, 2) to "P|", p(0, 2) to "#2", p(2, 4) to "A&"),
            p(2, 1),
            p(2, 2),
        )

        val hits = result.eventsOf<GameEvent.BlockerHit>().take(2)
        assertEquals(
            listOf(GameEvent.BlockerHit(p(0, 2), Blocker.CRATE, 1), GameEvent.BlockerHit(p(2, 4), Blocker.CHAIN, 0)),
            hits,
        )
        assertTrue(result.combination().cleared.none { it.position == p(2, 4) }, "a chained piece only loses its chain")
    }
}
