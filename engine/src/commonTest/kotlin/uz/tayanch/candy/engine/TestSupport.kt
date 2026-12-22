package uz.tayanch.candy.engine

import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/*
 * Boards are drawn as rows of space-separated tokens:
 *   P G A L C O  pomegranate, grape, apricot, lemon, cherry, plum (olxo'ri),
 *                optionally followed by - (rocket clearing its row), | (rocket clearing its column) or * (bomb)
 *   R            rainbow
 *   _            empty cell
 *   .            hole
 *   #2           crate with 2 layers
 * and after a piece or `_`: ~ or ~2 for ice layers under it, & for a chain.
 * A piece's id is row * columns + column, so new pieces start at rows * columns.
 */

private val typeByLetter = mapOf(
    'P' to PieceType.POMEGRANATE,
    'G' to PieceType.GRAPE,
    'A' to PieceType.APRICOT,
    'L' to PieceType.LEMON,
    'C' to PieceType.CHERRY,
    'O' to PieceType.PLUM,
)

private val specialByMark = mapOf('-' to Special.ROCKET_H, '|' to Special.ROCKET_V, '*' to Special.BOMB)

private const val PATTERN_LETTERS = "PGALCO"

internal const val ENDLESS_MOVES = 1_000
internal val UNREACHABLE_SCORE = LevelGoal.ReachScore(1_000_000_000)
internal val TEST_STARS = StarScores(oneStar = 100, twoStars = 200, threeStars = 300)
internal const val TEST_RANDOM_STATE = 7L

internal fun p(row: Int, column: Int) = Position(row, column)

internal fun mutableBoardOf(vararg rows: String): MutableBoard {
    val tokens = rows.map { it.trim().split(Regex("\\s+")) }
    val columns = tokens.first().size
    require(tokens.all { it.size == columns }) { "all rows must have $columns cells" }
    val board = MutableBoard.empty(rows.size, columns)
    tokens.forEachIndexed { row, line ->
        line.forEachIndexed { column, token -> parseCell(board, p(row, column), row * columns + column, token) }
    }
    return board
}

internal fun boardOf(vararg rows: String): Board = mutableBoardOf(*rows).toBoard()

private fun parseCell(board: MutableBoard, position: Position, id: Int, token: String) {
    when {
        token == "." -> board.setHole(position, hole = true)
        token.startsWith("#") -> board.setCrate(position, token.drop(1).toInt())
        else -> {
            var index = 0
            val head = token[index++]
            var piece = when (head) {
                '_' -> null
                'R' -> Piece(id, PieceType.POMEGRANATE, Special.RAINBOW)
                else -> Piece(id, typeByLetter[head] ?: fail("unknown piece letter '$head' in '$token'"))
            }
            val special = token.getOrNull(index)?.let(specialByMark::get)
            if (special != null) {
                piece = assertNotNull(piece, "an empty cell cannot be special: '$token'").copy(special = special)
                index++
            }
            board[position] = piece
            while (index < token.length) {
                when (token[index++]) {
                    '~' -> {
                        val layers = token.getOrNull(index)?.takeIf { it.isDigit() }?.digitToInt()
                        if (layers != null) index++
                        board.setIce(position, layers ?: 1)
                    }
                    '&' -> board.setChained(position, chained = true)
                    else -> fail("unexpected '${token[index - 1]}' in '$token'")
                }
            }
        }
    }
}

/** A board with no match and no move: cell (r, c) holds kind (2r + c) mod 6. [overrides] replace whole tokens. */
internal fun patternRows(rows: Int, columns: Int, vararg overrides: Pair<Position, String>): Array<String> {
    val tokens = Array(rows) { row ->
        Array(columns) { column -> PATTERN_LETTERS[(2 * row + column) % PATTERN_LETTERS.length].toString() }
    }
    overrides.forEach { (position, token) -> tokens[position.row][position.column] = token }
    return Array(rows) { tokens[it].joinToString(separator = " ") }
}

internal fun Board.cells(): List<Position> = buildList {
    for (row in 0 until rows) for (column in 0 until columns) add(p(row, column))
}

internal fun Board.pieces(): List<Piece> = cells().mapNotNull { this[it] }

/** A level whose holes and blockers are exactly those drawn on [board]. */
internal fun levelFor(
    board: Board,
    colorCount: Int = PieceType.entries.size,
    moveLimit: Int = ENDLESS_MOVES,
    goals: List<LevelGoal> = listOf(UNREACHABLE_SCORE),
    starScores: StarScores = TEST_STARS,
): Level {
    val cells = board.cells()
    return Level(
        rows = board.rows,
        columns = board.columns,
        colorCount = colorCount,
        moveLimit = moveLimit,
        goals = goals,
        starScores = starScores,
        holes = cells.filter { board.isHole(it) }.toSet(),
        ice = cells.filter { board.iceAt(it) > 0 }.associateWith { board.iceAt(it) },
        crates = cells.filter { board.crateAt(it) > 0 }.associateWith { board.crateAt(it) },
        chains = cells.filter { board.isChained(it) }.toSet(),
    )
}

internal fun stateOf(board: Board, level: Level, randomState: Long = TEST_RANDOM_STATE): GameState =
    GameState(board, LevelProgress.initial(level), randomState, nextPieceId = board.rows * board.columns)

/** A drawn board, a level built around it, and a swap that checks every event it returns. */
internal class Fixture(
    val board: Board,
    val level: Level = levelFor(board),
    randomState: Long = TEST_RANDOM_STATE,
) {
    val engine = GameEngine(level)
    val state = stateOf(board, level, randomState)

    fun swap(first: Position, second: Position): MoveResult =
        engine.swap(state, first, second).also { checkMove(level, state, it) }
}

internal val MoveResult.events: List<GameEvent> get() = steps.flatMap { it.events }

internal inline fun <reified T : GameEvent> MoveResult.eventsOf(): List<T> = events.filterIsInstance<T>()

/** Steps of [result] that contain an event of type [T]. */
internal inline fun <reified T : GameEvent> MoveResult.stepsWith(): List<GameStep> =
    steps.filter { step -> step.events.any { it is T } }

/** What the player must always see between moves: full board, unique ids, no waiting match. */
internal fun assertStable(board: Board, level: Level, needsMove: Boolean) {
    val pieces = mutableListOf<Piece>()
    for (position in board.cells()) {
        val piece = board[position]
        if (board.isHole(position) || board.crateAt(position) > 0) {
            assertNull(piece, "hole or crate at $position must not hold a piece\n$board")
        } else {
            assertNotNull(piece, "cell $position must not stay empty\n$board")
            pieces += piece
        }
    }
    assertEquals(pieces.size, pieces.map { it.id }.toSet().size, "piece ids must be unique\n$board")
    assertTrue(
        pieces.all { it.special == Special.RAINBOW || it.type in level.colors },
        "only the level's colours may appear\n$board",
    )
    val mutable = board.toMutable()
    assertTrue(MatchFinder.findMatches(mutable).isEmpty(), "no match may be left\n$board")
    if (needsMove) assertNotNull(MoveFinder.findValidMove(mutable), "a move must exist\n$board")
}

/** Checks an engine answer against the state it started from. */
internal fun checkMove(level: Level, before: GameState, result: MoveResult) {
    if (!result.isAccepted) {
        assertEquals(before, result.state, "a rejected swap changes nothing")
        assertTrue(result.events.single() is GameEvent.SwapRejected)
        return
    }
    val after = result.state
    assertTrue(result.steps.all { it.events.isNotEmpty() }, "steps are never empty")
    assertEquals(after.board, replay(before.board, result.steps), "the events must lead exactly to the new board")

    val scores = result.eventsOf<GameEvent.ScoreAdded>()
    assertEquals(after.progress.score - before.progress.score, scores.sumOf { it.points })
    scores.lastOrNull()?.let { assertEquals(after.progress.score, it.total) }
    assertTrue(scores.all { it.points > 0 })

    val lastProgress = result.eventsOf<GameEvent.GoalProgress>().associateBy { it.goalIndex }
    after.progress.goals.forEachIndexed { index, goal ->
        val expected = lastProgress[index]?.current ?: before.progress.goals[index].current
        assertEquals(expected, goal.current, "goal $index must end where its last event says")
        assertTrue(goal.current <= goal.goal.target)
    }

    val ids = after.board.pieces().map { it.id }
    assertTrue(ids.all { it < after.nextPieceId }, "ids come from the id counter")
    assertStable(after.board, level, needsMove = after.progress.status == LevelStatus.IN_PROGRESS)

    val last = result.events.last()
    when (after.progress.status) {
        LevelStatus.IN_PROGRESS -> assertEquals(before.progress.movesLeft - 1, after.progress.movesLeft)
        LevelStatus.WON -> {
            assertEquals(0, after.progress.movesLeft)
            assertTrue(after.progress.allGoalsComplete)
            assertEquals(GameEvent.Won(after.progress.stars, after.progress.score), last)
            assertTrue(after.progress.stars >= GameConfig.MIN_STARS_ON_WIN)
        }
        LevelStatus.LOST -> {
            assertTrue(last is GameEvent.Lost)
            assertEquals(0, after.progress.stars)
        }
    }
}

/**
 * Applies [steps] to [before] the way the UI animates them and checks each one: every event
 * must find exactly the pieces and blockers it names where it says they are.
 */
internal fun replay(before: Board, steps: List<GameStep>): Board {
    val board = before.toMutable()
    for (step in steps) {
        val falls = step.events.filterIsInstance<GameEvent.Fell>().flatMap { it.falls }
        val spawns = step.events.filterIsInstance<GameEvent.Spawned>().flatMap { it.spawns }
        if (falls.isEmpty() && spawns.isEmpty()) {
            step.events.forEach { apply(board, it) }
            continue
        }
        assertTrue(
            step.events.all { it is GameEvent.Fell || it is GameEvent.Spawned },
            "falling has a step of its own: $step",
        )
        assertFallsAreConsistent(board, falls, spawns)
        falls.forEach { board[it.from] = null }
        for (fall in falls + spawns) {
            assertNull(board[fall.to], "two pieces end in ${fall.to}")
            board[fall.to] = fall.piece
        }
    }
    return board.toBoard()
}

private fun apply(board: MutableBoard, event: GameEvent) {
    when (event) {
        is GameEvent.Swapped -> {
            assertEquals(event.first.piece, board[event.first.position])
            assertEquals(event.second.piece, board[event.second.position])
            assertTrue(event.first.position.isAdjacentTo(event.second.position))
            board.swap(event.first.position, event.second.position)
        }
        is GameEvent.Matched -> {
            for (match in event.matches) {
                for (placed in match.pieces) {
                    assertEquals(match.type, placed.piece.type)
                    assertEquals(placed.piece, board[placed.position])
                }
            }
            assertTrue(event.matches.flatMap { it.pieces }.containsAll(event.cleared))
            remove(board, event.cleared)
        }
        is GameEvent.SpecialActivated -> remove(board, event.cleared)
        is GameEvent.HammerUsed -> {
            assertTrue(event.cleared.all { it.position == event.position }, "the hammer hits one cell")
            remove(board, event.cleared)
        }
        is GameEvent.SpecialCreated -> {
            val created = event.piece
            assertTrue(created.piece.isSpecial)
            val existing = board[created.position]
            if (existing != null) {
                assertEquals(Special.NONE, existing.special, "only a plain piece turns into a special")
                assertEquals(existing.copy(special = created.piece.special), created.piece)
            }
            board[created.position] = created.piece
        }
        is GameEvent.BlockerHit -> applyBlockerHit(board, event)
        is GameEvent.Shuffled -> {
            remove(board, event.removed)
            val moving = event.moves.map { move ->
                assertNotNull(board[move.from], "no piece to move at ${move.from}").also { assertEquals(move.pieceId, it.id) }
            }
            event.moves.forEach { board[it.from] = null }
            event.moves.forEachIndexed { index, move ->
                assertNull(board[move.to], "shuffle target ${move.to} must be free")
                board[move.to] = moving[index]
            }
            event.added.forEach {
                assertNull(board[it.position])
                board[it.position] = it.piece
            }
        }
        is GameEvent.SwapRejected -> fail("a rejected swap cannot be part of an accepted move")
        is GameEvent.Fell, is GameEvent.Spawned -> fail("falls are applied per step")
        is GameEvent.GoalProgress, is GameEvent.ScoreAdded, is GameEvent.Won, is GameEvent.Lost,
        is GameEvent.MovesAdded,
        -> Unit
    }
}

private fun applyBlockerHit(board: MutableBoard, event: GameEvent.BlockerHit) {
    val position = event.position
    when (event.blocker) {
        Blocker.ICE -> {
            assertEquals(event.layersLeft + 1, board.iceAt(position), "ice at $position")
            board.setIce(position, event.layersLeft)
        }
        Blocker.CRATE -> {
            assertEquals(event.layersLeft + 1, board.crateAt(position), "crate at $position")
            board.setCrate(position, event.layersLeft)
        }
        Blocker.CHAIN -> {
            assertTrue(board.isChained(position), "chain at $position")
            assertEquals(0, event.layersLeft)
            board.setChained(position, chained = false)
        }
    }
}

private fun remove(board: MutableBoard, pieces: List<PlacedPiece>) {
    for (placed in pieces) {
        assertEquals(placed.piece, board[placed.position], "removed piece must be at ${placed.position}")
        board[placed.position] = null
    }
}

/** Paths move one cell down per tick, and no two pieces ever share a cell on the same tick. */
private fun assertFallsAreConsistent(board: MutableBoard, falls: List<PieceFall>, spawns: List<PieceFall>) {
    for (fall in falls + spawns) {
        assertTrue(fall.path.size >= 2, "a fall moves at least one cell: $fall")
        for ((from, to) in fall.path.zipWithNext()) {
            val waits = from == to
            val oneDown = to.row == from.row + 1 && abs(to.column - from.column) <= 1
            assertTrue(waits || oneDown, "pieces move one cell straight or diagonally down per tick: $fall")
        }
    }
    falls.forEach { assertEquals(it.piece, board[it.from], "falling piece must start at ${it.from}") }
    spawns.forEach {
        assertEquals(-1, it.from.row, "new pieces enter from above the board: $it")
        assertEquals(p(0, it.from.column), it.path[1], "new pieces enter through the top row: $it")
    }
    val movingIds = falls.map { it.piece.id }.toSet()
    val standing = board.cellsWhere { row, column -> board[row, column]?.id?.let { it !in movingIds } == true }.toSet()
    val lastTick = (falls + spawns).maxOf { it.endTick }
    for (tick in 0..lastTick) {
        val occupied = HashSet<Position>()
        for (fall in falls + spawns) {
            if (tick < fall.startTick && fall in spawns) continue
            val at = fall.path[(tick - fall.startTick).coerceIn(0, fall.path.lastIndex)]
            if (at.row < 0) continue
            assertTrue(board.canHoldPiece(at.row, at.column), "piece ${fall.piece.id} passes through a blocked cell $at")
            assertTrue(at !in standing, "piece ${fall.piece.id} runs into a standing piece at $at on tick $tick")
            assertTrue(occupied.add(at), "two pieces share $at on tick $tick")
        }
    }
}
