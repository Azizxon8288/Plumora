package uz.tayanch.candy.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoosterTest {

    /** Checks a booster result: the events lead to the new board, which is stable, and no move was spent. */
    private fun checkBooster(level: Level, before: GameState, result: MoveResult) {
        assertTrue(result.isAccepted)
        assertEquals(result.state.board, replay(before.board, result.steps), "the events must lead exactly to the new board")
        assertStable(result.state.board, level, needsMove = result.state.progress.status == LevelStatus.IN_PROGRESS)
        if (result.state.progress.status == LevelStatus.IN_PROGRESS) {
            assertEquals(before.progress.movesLeft, result.state.progress.movesLeft, "a booster spends no move")
        }
    }

    private fun hammer(board: Board, target: Position, level: Level = levelFor(board)): MoveResult {
        val engine = GameEngine(level)
        val state = stateOf(board, level)
        return engine.useHammer(state, target).also { checkBooster(level, state, it) }
    }

    @Test
    fun hammerRemovesOnePieceAndCountsIt() {
        val board = boardOf(*patternRows(5, 5))
        val lemon = p(1, 1) // (2 * 1 + 1) mod 6 = 3: lemon
        val level = levelFor(board, goals = listOf(LevelGoal.Collect(PieceType.LEMON, 10), UNREACHABLE_SCORE))

        val result = hammer(board, lemon, level)

        val hit = result.events.first()
        assertEquals(GameEvent.HammerUsed(lemon, listOf(PlacedPiece(checkNotNull(board[lemon]), lemon))), hit)
        assertEquals(1, result.state.progress.goals[0].current)
        assertEquals(GameConfig.piecePoints(1, GameConfig.FIRST_CASCADE), result.eventsOf<GameEvent.ScoreAdded>().first().points)
    }

    @Test
    fun hammerSetsOffASpecial() {
        val board = boardOf(*patternRows(5, 5, p(2, 2) to "P-"))

        val result = hammer(board, p(2, 2))

        val rocket = result.eventsOf<GameEvent.SpecialActivated>().single()
        assertEquals(p(2, 2), rocket.special.position)
        assertEquals(4, rocket.cleared.size, "the rest of row 2")
    }

    @Test
    fun hammerDamagesACrateBreaksAChainAndCracksIce() {
        val board = boardOf(*patternRows(5, 5, p(1, 1) to "#2", p(2, 2) to "P&", p(3, 3) to "G~2"))

        val crate = hammer(board, p(1, 1))
        assertEquals(listOf(GameEvent.HammerUsed(p(1, 1), emptyList())), crate.steps.first().events)
        assertEquals(1, crate.state.board.crateAt(p(1, 1)))

        val chain = hammer(board, p(2, 2))
        assertEquals(GameEvent.HammerUsed(p(2, 2), emptyList()), chain.events.first())
        assertEquals(GameEvent.BlockerHit(p(2, 2), Blocker.CHAIN, 0), chain.eventsOf<GameEvent.BlockerHit>().single())
        // The board had no move left, so it was shuffled afterwards; the piece is still on it.
        val chained = checkNotNull(board[p(2, 2)])
        assertTrue(chain.state.board.pieces().any { it.id == chained.id }, "a chained piece only loses its chain")

        val ice = hammer(board, p(3, 3))
        assertEquals(1, ice.state.board.iceAt(p(3, 3)))
    }

    @Test
    fun hammerNeedsAPieceOrACrateAndARunningLevel() {
        val board = boardOf(*patternRows(4, 4, p(0, 0) to ".", p(0, 1) to "_"))
        val level = levelFor(board)
        val engine = GameEngine(level)
        val state = stateOf(board, level)
        assertFalse(engine.canUseHammer(state, p(0, 0)), "a hole")
        assertFalse(engine.canUseHammer(state, p(0, 1)), "an empty cell")
        assertFalse(engine.canUseHammer(state, p(4, 0)), "outside the board")
        assertTrue(engine.canUseHammer(state, p(1, 1)))
        assertFailsWith<IllegalArgumentException> { engine.useHammer(state, p(0, 0)) }

        val finished = state.copy(progress = state.progress.copy(status = LevelStatus.LOST))
        assertFalse(engine.canUseHammer(finished, p(1, 1)))
        assertFailsWith<IllegalArgumentException> { engine.shuffle(finished) }
        assertFailsWith<IllegalArgumentException> { engine.addMoves(finished, GameConfig.BOOSTER_EXTRA_MOVES) }
    }

    @Test
    fun hammerCanWinTheLevel() {
        val board = boardOf(*patternRows(5, 5))
        val level = levelFor(board, moveLimit = 3, goals = listOf(LevelGoal.Collect(PieceType.LEMON, 1)))

        val result = hammer(board, p(1, 1), level)

        assertEquals(LevelStatus.WON, result.state.progress.status)
        assertTrue(result.events.last() is GameEvent.Won)
    }

    @Test
    fun shuffleRearrangesThePiecesIntoAPlayableBoard() {
        val level = Level(7, 7, 5, 20, listOf(UNREACHABLE_SCORE), TEST_STARS, chains = setOf(p(3, 3)))
        val engine = GameEngine(level)
        val state = engine.newGame(SEED)

        val result = engine.shuffle(state)

        checkBooster(level, state, result)
        assertTrue(result.events.single() is GameEvent.Shuffled)
        assertEquals(state.board.pieces().map { it.id }.sorted(), result.state.board.pieces().map { it.id }.sorted())
        assertEquals(state.board[p(3, 3)], result.state.board[p(3, 3)], "a chained piece stays")
        assertEquals(state.progress, result.state.progress)
    }

    @Test
    fun extraMovesAreAdded() {
        val level = Level(6, 6, 4, 10, listOf(UNREACHABLE_SCORE), TEST_STARS)
        val engine = GameEngine(level)
        val state = engine.newGame(SEED)

        val result = engine.addMoves(state, GameConfig.BOOSTER_EXTRA_MOVES)

        assertEquals(level.moveLimit + GameConfig.BOOSTER_EXTRA_MOVES, result.state.progress.movesLeft)
        assertEquals(listOf(GameEvent.MovesAdded(GameConfig.BOOSTER_EXTRA_MOVES, result.state.progress.movesLeft)), result.events)
        assertEquals(state.board, result.state.board)
    }

    @Test
    fun boostersMixedIntoRandomGamesKeepEveryInvariant() {
        val level = Level(
            8, 8, 5, 40, listOf(LevelGoal.ClearIce(4), LevelGoal.BreakCrates(2), UNREACHABLE_SCORE), TEST_STARS,
            ice = mapOf(p(6, 1) to 2, p(6, 2) to 1, p(7, 5) to 2, p(7, 6) to 1),
            crates = mapOf(p(3, 0) to 2, p(3, 7) to 1),
            chains = setOf(p(2, 3), p(5, 5)),
        )
        val engine = GameEngine(level)
        val random = Random(SEED)
        repeat(GAMES) { game ->
            var state = engine.newGame(game.toLong())
            while (state.progress.status == LevelStatus.IN_PROGRESS) {
                val before = state
                val result = when (random.nextInt(ACTIONS)) {
                    0 -> engine.shuffle(state)
                    1 -> {
                        val targets = state.board.cells().filter { engine.canUseHammer(state, it) }
                        engine.useHammer(state, targets.random(random))
                    }
                    else -> {
                        val move = engine.validMoves(state).random(random)
                        engine.swap(state, move.first, move.second).also { checkMove(level, before, it) }
                    }
                }
                if (result.events.first() !is GameEvent.Swapped) checkBooster(level, before, result)
                state = result.state
            }
        }
    }

    private companion object {
        const val SEED = 11L
        const val GAMES = 15
        const val ACTIONS = 5
    }
}
