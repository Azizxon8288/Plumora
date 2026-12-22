package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class GameEngineTest {

    private val openLevel = Level(9, 9, 6, 30, listOf(LevelGoal.ReachScore(1_000_000)), TEST_STARS)

    @Test
    fun newGameStartsWithAPlayableBoardAndFullMoves() {
        val state = GameEngine(openLevel).newGame(seed = 11L)

        assertStable(state.board, openLevel, needsMove = true)
        assertEquals(LevelProgress.initial(openLevel), state.progress)
        assertEquals(81, state.nextPieceId)
    }

    @Test
    fun plainMatchClearsThreePiecesForTwentyPointsEach() {
        val fixture = Fixture(boardOf(*Boards.THREE_MATCH))

        val result = fixture.swap(p(3, 2), p(2, 2))

        assertTrue(result.isAccepted)
        assertEquals(
            GameEvent.Swapped(PlacedPiece(Piece(17, PieceType.GRAPE), p(3, 2)), PlacedPiece(Piece(12, PieceType.POMEGRANATE), p(2, 2))),
            result.steps[0].events.single(),
        )
        val clearStep = result.steps[1].events
        val matched = clearStep[0] as GameEvent.Matched
        assertEquals(GameConfig.FIRST_CASCADE, matched.cascade)
        assertEquals(listOf(10, 11, 17), matched.cleared.map { it.piece.id })
        assertEquals(PieceType.GRAPE, matched.matches.single().type)
        assertEquals(GameEvent.ScoreAdded(points = 60, total = 60, position = p(2, 1)), clearStep[1])
        assertEquals(GameEvent.GoalProgress(0, UNREACHABLE_SCORE, 60), clearStep[2])
        assertTrue(result.eventsOf<GameEvent.SpecialCreated>().none { it.cascade == GameConfig.FIRST_CASCADE })
        assertEquals(ENDLESS_MOVES - 1, result.state.progress.movesLeft)
    }

    @Test
    fun piecesAboveTheMatchFallOneCellAndNewOnesEnter() {
        val result = Fixture(boardOf(*Boards.THREE_MATCH)).swap(p(3, 2), p(2, 2))

        val fallStep = result.steps[2]
        val falls = (fallStep.events[0] as GameEvent.Fell).falls
        val spawns = (fallStep.events[1] as GameEvent.Spawned).spawns
        assertEquals(setOf(0, 1, 2, 5, 6, 7), falls.map { it.piece.id }.toSet())
        assertTrue(falls.all { it.to == p(it.from.row + 1, it.from.column) && it.startTick == 0 })
        assertEquals(listOf(p(0, 0), p(0, 1), p(0, 2)), spawns.map { it.to })
        assertEquals(listOf(25, 26, 27), spawns.map { it.piece.id })
    }

    @Test
    fun laterCascadesCountDouble() {
        // Seeds are tried until refilling makes a second cascade; its pieces are worth 2 x 20.
        val board = boardOf(*Boards.THREE_MATCH)
        val level = levelFor(board)
        val cascading = (0L until 200L).asSequence()
            .map { seed -> Fixture(board, level, randomState = seed).swap(p(3, 2), p(2, 2)) }
            .first { result -> result.eventsOf<GameEvent.Matched>().any { it.cascade == GameConfig.FIRST_CASCADE + 1 } }

        val second = cascading.eventsOf<GameEvent.Matched>().first { it.cascade == GameConfig.FIRST_CASCADE + 1 }
        val step = cascading.steps.first { it.events.first() == second }
        val points = step.events.filterIsInstance<GameEvent.ScoreAdded>().sumOf { it.points }
        assertEquals(GameConfig.piecePoints(second.cleared.size, cascade = 2), points)
    }

    @Test
    fun swapWithoutMatchIsRejectedAndCostsNoMove() {
        val fixture = Fixture(boardOf(*Boards.THREE_MATCH))

        val result = fixture.swap(p(0, 0), p(0, 1))

        assertEquals(fixture.state, result.state)
        assertEquals(
            listOf(GameStep(listOf(GameEvent.SwapRejected(p(0, 0), p(0, 1), RejectReason.NO_MATCH)))),
            result.steps,
        )
    }

    @Test
    fun everyRejectionHasItsReason() {
        val fixture = Fixture(
            boardOf(
                "P G A L C",
                "A L C O P",
                "G G P L A",
                "P G& G L C",
                "A . C #1 P",
            ),
        )

        fun reason(first: Position, second: Position) =
            (fixture.swap(first, second).events.single() as GameEvent.SwapRejected).reason

        assertEquals(RejectReason.OUT_OF_BOUNDS, reason(p(0, 0), p(-1, 0)))
        assertEquals(RejectReason.NOT_ADJACENT, reason(p(0, 0), p(1, 1)))
        assertEquals(RejectReason.NOT_ADJACENT, reason(p(0, 0), p(0, 0)))
        assertEquals(RejectReason.NOT_MOVABLE, reason(p(3, 1), p(2, 1)))
        assertEquals(RejectReason.NOT_MOVABLE, reason(p(4, 1), p(4, 0)))
        assertEquals(RejectReason.NOT_MOVABLE, reason(p(4, 3), p(4, 4)))
        assertEquals(RejectReason.NO_MATCH, reason(p(0, 0), p(0, 1)))
    }

    @Test
    fun sameSeedAndSameMovesGiveTheSameGame() {
        fun play(seed: Long): List<MoveResult> {
            val engine = GameEngine(openLevel)
            var state = engine.newGame(seed)
            return List(20) {
                val swap = assertNotNullSwap(MoveFinder.findValidMove(state.board.toMutable()))
                engine.swap(state, swap.first, swap.second).also { state = it.state }
            }
        }

        assertEquals(play(5L), play(5L))
        assertNotEquals(play(5L).last().state, play(6L).last().state)
    }

    @Test
    fun stateOfAnotherSizeIsRefused() {
        val engine = GameEngine(openLevel)
        val small = stateOf(boardOf(*Boards.THREE_MATCH), levelFor(boardOf(*Boards.THREE_MATCH)))

        assertFailsWith<IllegalArgumentException> { engine.swap(small, p(3, 2), p(2, 2)) }
    }

    private fun assertNotNullSwap(swap: Swap?): Swap = kotlin.test.assertNotNull(swap, "every stable board has a move")
}
