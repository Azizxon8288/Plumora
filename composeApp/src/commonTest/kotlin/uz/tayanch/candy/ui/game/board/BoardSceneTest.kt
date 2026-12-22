package uz.tayanch.candy.ui.game.board

import uz.tayanch.candy.TestLevels
import uz.tayanch.candy.engine.Blocker
import uz.tayanch.candy.engine.Board
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEngine
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.GameState
import uz.tayanch.candy.engine.GameStep
import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.engine.LevelGoal
import uz.tayanch.candy.engine.LevelStatus
import uz.tayanch.candy.engine.MoveResult
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.PlacedPiece
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.Special
import uz.tayanch.candy.engine.StarScores
import uz.tayanch.candy.engine.Swap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The board shows the engine's events step by step. These tests play many real games and
 * check that after every move the scene equals the engine's board, piece for piece, and that
 * no two pieces ever share a cell between steps.
 */
class BoardSceneTest {

    @Test
    fun sceneEndsEveryMoveOnTheEngineBoard() {
        val stats = GameStats()
        for (level in testLevels()) {
            repeat(GAMES_PER_LEVEL) { game -> playGame(level, seed = game.toLong() * SEED_STRIDE + level.rows, stats) }
        }
        println("BoardSceneTest: $stats")
        assertTrue(stats.acceptedMoves > MIN_ACCEPTED_MOVES, "too few moves were played: $stats")
        assertTrue(stats.rejectedMoves > 0, "no rejected swap was animated: $stats")
        assertTrue(stats.falls > 0 && stats.spawns > 0, "nothing fell: $stats")
        assertTrue(stats.activations > 0, "no special went off: $stats")
        assertTrue(stats.blockerHits.keys.containsAll(Blocker.entries), "not every blocker was hit: $stats")
    }

    @Test
    fun rejectedSwapLeavesTheBoardAsItWas() {
        val engine = GameEngine(TestLevels.garden)
        val state = engine.newGame(seed = 3)
        val scene = BoardScene(state.board.rows, state.board.columns).apply { snapTo(state.board) }
        val swap = findRejectedSwap(engine, state) ?: fail("the test board has no rejected swap")
        val result = engine.swap(state, swap.first, swap.second)

        assertTrue(!result.isAccepted)
        playSteps(scene, result, RecordingEffects())
        assertTrue(scene.matches(state.board))
    }

    @Test
    fun spritesMoveSmoothlyAndRestOnWholeCells() {
        val engine = GameEngine(TestLevels.garden)
        val state = engine.newGame(seed = 11)
        val hint = engine.findHint(state) ?: fail("a new game always has a move")
        val scene = BoardScene(state.board.rows, state.board.columns).apply { snapTo(state.board) }
        val swapStep = engine.swap(state, hint.first, hint.second).steps.first()
        val moving = scene.spriteAt(hint.first.row, hint.first.column) ?: fail("no piece at the hint")

        val duration = scene.begin(swapStep, RecordingEffects())
        assertEquals(BoardConfig.SWAP_MILLIS, duration)
        scene.advance(duration / 2)
        val halfway = (hint.first.row + hint.second.row) / 2f to (hint.first.column + hint.second.column) / 2f
        assertEquals(halfway, moving.row to moving.column)
        scene.end()
        assertEquals(hint.second.row.toFloat() to hint.second.column.toFloat(), moving.row to moving.column)
        assertEquals(hint.second.row to hint.second.column, moving.cellRow to moving.cellColumn)
    }

    @Test
    fun pieceTurnedIntoASpecialKeepsItsSprite() {
        val state = GameEngine(TestLevels.garden).newGame(seed = 5)
        val scene = BoardScene(state.board.rows, state.board.columns).apply { snapTo(state.board) }
        val position = firstPiecePosition(state)
        val piece = checkNotNull(state.board[position])
        val sprite = scene.spriteAt(position.row, position.column)

        playStep(scene, GameEvent.SpecialCreated(GameConfig.FIRST_CASCADE, PlacedPiece(piece.copy(special = Special.ROCKET_V), position)))

        assertEquals(sprite, scene.spriteAt(position.row, position.column))
        assertEquals(Special.ROCKET_V, sprite?.special)
        assertEquals(piece.id, sprite?.pieceId)
    }

    @Test
    fun shuffleWithNewPiecesReplacesTheOldOnes() {
        val state = GameEngine(TestLevels.garden).newGame(seed = 8)
        val scene = BoardScene(state.board.rows, state.board.columns).apply { snapTo(state.board) }
        val removed = (0 until state.board.columns).mapNotNull { column ->
            val position = Position(ROW_TO_RENEW, column)
            state.board[position]?.let { PlacedPiece(it, position) }
        }
        val added = removed.mapIndexed { index, old ->
            PlacedPiece(old.piece.copy(id = state.nextPieceId + index, type = PieceType.LEMON), old.position)
        }

        playStep(scene, GameEvent.Shuffled(moves = emptyList(), removed = removed, added = added))

        for (piece in added) {
            val sprite = scene.spriteAt(piece.position.row, piece.position.column)
            assertEquals(piece.piece.id, sprite?.pieceId)
            assertEquals(PieceType.LEMON, sprite?.type)
        }
        assertNoSharedCells(scene)
    }

    @Test
    fun fallClockAcceleratesAndRunsBothWays() {
        var previousSpeed = 0f
        var previousTick = 0f
        for (millis in 0..FALL_CHECK_MILLIS step FALL_CHECK_STEP) {
            val tick = FallClock.tickAt(millis.toFloat())
            val speed = tick - previousTick
            assertTrue(speed >= previousSpeed - EPSILON, "the fall slowed down at $millis ms")
            assertEquals(millis.toFloat(), FallClock.millisAtTick(tick), absoluteTolerance = EPSILON_MILLIS)
            previousSpeed = speed
            previousTick = tick
        }
    }

    private fun playGame(level: Level, seed: Long, stats: GameStats) {
        val engine = GameEngine(level)
        var state = engine.newGame(seed)
        val scene = BoardScene(level.rows, level.columns).apply { snapTo(state.board) }
        val random = Random(seed)
        val effects = RecordingEffects()
        var activationEvents = 0
        while (state.progress.status == LevelStatus.IN_PROGRESS) {
            val result = when (random.nextInt(ACTION_KINDS)) {
                HAMMER_ACTION -> {
                    val targets = state.board.cells().filter { engine.canUseHammer(state, it) }
                    engine.useHammer(state, targets.random(random)).also { stats.hammers++ }
                }
                SHUFFLE_ACTION -> engine.shuffle(state)
                EXTRA_MOVES_ACTION -> engine.addMoves(state, GameConfig.BOOSTER_EXTRA_MOVES)
                else -> {
                    val swap = if (random.nextInt(REJECTION_EVERY) == 0) {
                        findRejectedSwap(engine, state) ?: engine.findHint(state)
                    } else {
                        engine.findHint(state)
                    } ?: fail("the engine left a running game without a move")
                    engine.swap(state, swap.first, swap.second)
                }
            }
            playSteps(scene, result, effects)
            if (!scene.matches(result.state.board)) {
                fail("scene differs from the engine after a move (seed $seed)\n${result.state.board}")
            }
            stats.count(result)
            activationEvents += result.steps.sumOf { step -> step.events.count { it is GameEvent.SpecialActivated } }
            state = result.state
        }
        stats.finish(state)
        assertEquals(activationEvents, effects.activations, "every activation reaches the effects")
    }

    private fun playSteps(scene: BoardScene, result: MoveResult, effects: SceneEffects) {
        for (step in result.steps) {
            val duration = scene.begin(step, effects)
            for (share in ADVANCE_SHARES) scene.advance(duration * share)
            scene.end()
            assertNoSharedCells(scene)
        }
    }

    private fun playStep(scene: BoardScene, event: GameEvent) {
        val duration = scene.begin(GameStep(listOf(event)), RecordingEffects())
        scene.advance(duration)
        scene.end()
    }

    private fun firstPiecePosition(state: GameState): Position {
        for (row in 0 until state.board.rows) {
            for (column in 0 until state.board.columns) {
                if (state.board[row, column] != null) return Position(row, column)
            }
        }
        fail("the board has no piece")
    }

    private fun Board.cells(): List<Position> = buildList {
        for (row in 0 until rows) for (column in 0 until columns) add(Position(row, column))
    }

    private fun assertNoSharedCells(scene: BoardScene) {
        val seen = mutableSetOf<Pair<Int, Int>>()
        for (sprite in scene.sprites) {
            if (!sprite.isActive) continue
            assertTrue(seen.add(sprite.cellRow to sprite.cellColumn), "two pieces in cell ${sprite.cellRow}, ${sprite.cellColumn}")
            assertEquals(sprite.cellRow.toFloat(), sprite.row)
            assertEquals(sprite.cellColumn.toFloat(), sprite.column)
            assertEquals(1f, sprite.scale)
        }
    }

    /** A swap of two neighbouring movable pieces that makes no match. */
    private fun findRejectedSwap(engine: GameEngine, state: GameState): Swap? {
        val board = state.board
        for (row in 0 until board.rows) {
            for (column in 0 until board.columns - 1) {
                val first = Position(row, column)
                val second = Position(row, column + 1)
                if (board[first] == null || board[second] == null) continue
                if (board.isChained(first) || board.isChained(second)) continue
                if (!engine.swap(state, first, second).isAccepted) return Swap(first, second)
            }
        }
        return null
    }

    private fun testLevels(): List<Level> = listOf(
        TestLevels.garden,
        // A small, tight board makes shuffles and long cascades common.
        Level(
            rows = 5,
            columns = 5,
            colorCount = 4,
            moveLimit = 25,
            goals = listOf(LevelGoal.Collect(PieceType.GRAPE, target = 40)),
            starScores = StarScores(oneStar = 1_000, twoStars = 2_000, threeStars = 3_000),
            holes = setOf(Position(2, 2)),
            chains = setOf(Position(0, 0), Position(4, 4)),
        ),
    )

    private class RecordingEffects : SceneEffects {
        var activations = 0

        override fun pieceCleared(type: PieceType, special: Special, row: Int, column: Int, delayMillis: Float) = Unit

        override fun specialActivated(special: PlacedPiece, partner: PlacedPiece?, cleared: List<PlacedPiece>) {
            activations++
        }

        override fun blockerHit(blocker: Blocker, row: Int, column: Int, layersLeft: Int) = Unit

        override fun scoreAdded(points: Int, row: Int, column: Int) = Unit

        override fun hammerHit(row: Int, column: Int) = Unit
    }

    private class GameStats {
        var acceptedMoves = 0
        var rejectedMoves = 0
        var falls = 0
        var spawns = 0
        var activations = 0
        var shuffles = 0
        var wins = 0
        var losses = 0
        var hammers = 0
        val blockerHits = mutableMapOf<Blocker, Int>()

        fun count(result: MoveResult) {
            if (result.isAccepted) acceptedMoves++ else rejectedMoves++
            for (event in result.steps.flatMap { it.events }) {
                when (event) {
                    is GameEvent.Fell -> falls += event.falls.size
                    is GameEvent.Spawned -> spawns += event.spawns.size
                    is GameEvent.SpecialActivated -> activations++
                    is GameEvent.BlockerHit -> blockerHits[event.blocker] = (blockerHits[event.blocker] ?: 0) + 1
                    is GameEvent.Shuffled -> shuffles++
                    else -> Unit
                }
            }
        }

        fun finish(state: GameState) {
            if (state.progress.status == LevelStatus.WON) wins++ else losses++
        }

        override fun toString(): String =
            "accepted=$acceptedMoves rejected=$rejectedMoves falls=$falls spawns=$spawns " +
                "activations=$activations shuffles=$shuffles hammers=$hammers blockerHits=$blockerHits wins=$wins losses=$losses"
    }

    private companion object {
        const val GAMES_PER_LEVEL = 60
        const val SEED_STRIDE = 7_919L
        const val REJECTION_EVERY = 6

        // One action in ACTION_KINDS is a booster of each kind; the rest are swaps.
        const val ACTION_KINDS = 20
        const val HAMMER_ACTION = 0
        const val SHUFFLE_ACTION = 1
        const val EXTRA_MOVES_ACTION = 2
        const val MIN_ACCEPTED_MOVES = 1_000
        val ADVANCE_SHARES = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        const val FALL_CHECK_MILLIS = 2_000
        const val FALL_CHECK_STEP = 10
        const val EPSILON = 1e-4f
        const val EPSILON_MILLIS = 0.01f
        const val ROW_TO_RENEW = 5
    }
}
