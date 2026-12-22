package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Plays [TOTAL_MOVES] random valid moves over many games and levels. Every move is checked by
 * [checkMove]: the events replay exactly to the new board, falls never collide, no cell stays
 * empty, ids stay unique, no match is left and a move exists while the level runs. A crash or
 * an endless loop would fail or hang the test.
 */
class EngineStressTest {

    private val levels = listOf(
        Level(9, 9, 6, 30, listOf(LevelGoal.ReachScore(9_000)), StarScores(2_000, 5_000, 9_000)),
        Level(
            rows = 8,
            columns = 8,
            colorCount = 5,
            moveLimit = 35,
            goals = listOf(LevelGoal.ClearIce(4), LevelGoal.BreakCrates(2)),
            starScores = StarScores(1_000, 3_000, 6_000),
            holes = setOf(p(0, 0), p(0, 7), p(4, 3), p(4, 4)),
            ice = mapOf(p(6, 1) to 1, p(6, 2) to 2, p(7, 3) to 1, p(7, 4) to 2, p(6, 6) to 1),
            crates = mapOf(p(3, 1) to 2, p(3, 6) to 3, p(5, 3) to 1),
            chains = setOf(p(2, 2), p(2, 5), p(6, 0)),
        ),
        Level(
            rows = 6,
            columns = 5,
            colorCount = 4,
            moveLimit = 25,
            goals = listOf(LevelGoal.Collect(PieceType.LEMON, 25)),
            starScores = StarScores(500, 1_500, 3_000),
            holes = setOf(p(2, 2)),
        ),
        Level(
            rows = 6,
            columns = 6,
            colorCount = 6,
            moveLimit = 30,
            goals = listOf(LevelGoal.ReachScore(4_000)),
            starScores = StarScores(1_000, 2_000, 4_000),
            holes = setOf(p(0, 0), p(0, 5), p(5, 0), p(5, 5)),
        ),
    )

    @Test
    fun tenThousandRandomMovesKeepEveryRule() {
        val chooser = SeededRandom(STRESS_SEED)
        val seen = Coverage()
        var moves = 0
        var game = 0
        while (moves < TOTAL_MOVES) {
            val level = levels[game % levels.size]
            val engine = GameEngine(level)
            var state = engine.newGame(seed = game.toLong())
            assertStable(state.board, level, needsMove = true)
            while (state.progress.status == LevelStatus.IN_PROGRESS && moves < TOTAL_MOVES) {
                val swaps = MoveFinder.validSwaps(state.board.toMutable())
                val swap = swaps[chooser.nextInt(swaps.size)]
                val result = engine.swap(state, swap.first, swap.second)
                assertTrue(result.isAccepted, "a valid swap must be accepted")
                checkMove(level, state, result)
                seen.record(result)
                state = result.state
                moves++
            }
            game++
        }

        println("Stress run: $moves moves in $game games; $seen")
        Special.entries.filter { it != Special.NONE }.forEach { special ->
            assertTrue((seen.created[special] ?: 0) > 0, "no $special was created")
        }
        assertTrue(seen.combinations > 0, "no combination was played")
        assertTrue(seen.chainReactions > 0, "no special set off another")
        Blocker.entries.forEach { assertTrue((seen.blockerHits[it] ?: 0) > 0, "no $it was hit") }
        assertTrue(seen.diagonalFalls > 0, "no piece slid diagonally")
        assertTrue(seen.wins > 0 && seen.losses > 0, "levels must be both won and lost")
        assertTrue(seen.shuffles > 0, "no board was shuffled")
    }

    private class Coverage {
        val created = mutableMapOf<Special, Int>()
        val blockerHits = mutableMapOf<Blocker, Int>()
        var combinations = 0
        var chainReactions = 0
        var diagonalFalls = 0
        var shuffles = 0
        var wins = 0
        var losses = 0

        fun record(result: MoveResult) {
            // Ids removed by an explosion; such a special going off later is a chain reaction.
            val blownUp = mutableSetOf<Int>()
            for (step in result.steps) {
                for (event in step.events) {
                    when (event) {
                        is GameEvent.SpecialCreated -> created.increment(event.piece.piece.special)
                        is GameEvent.SpecialActivated -> {
                            if (event.partner != null) combinations++
                            if (event.special.piece.id in blownUp) chainReactions++
                            event.cleared.forEach { blownUp += it.piece.id }
                        }
                        is GameEvent.BlockerHit -> blockerHits.increment(event.blocker)
                        is GameEvent.Fell -> diagonalFalls += event.falls.count { it.from.column != it.to.column }
                        is GameEvent.Shuffled -> shuffles++
                        is GameEvent.Won -> wins++
                        is GameEvent.Lost -> losses++
                        else -> Unit
                    }
                }
            }
        }

        private fun <K> MutableMap<K, Int>.increment(key: K) {
            this[key] = (this[key] ?: 0) + 1
        }

        override fun toString(): String =
            "created=$created, combinations=$combinations, chainReactions=$chainReactions, " +
                "blockerHits=$blockerHits, diagonalFalls=$diagonalFalls, shuffles=$shuffles, wins=$wins, losses=$losses"
    }

    private companion object {
        const val TOTAL_MOVES = 10_000
        const val STRESS_SEED = 2026L
    }
}

/** Same seed, same moves: the whole run, events included, is identical. */
class DeterminismTest {

    @Test
    fun replayingAGameGivesIdenticalResults() {
        val level = Level(8, 8, 5, 40, listOf(LevelGoal.ReachScore(1_000_000)), TEST_STARS, holes = setOf(p(3, 3)))

        fun run(): List<MoveResult> {
            val engine = GameEngine(level)
            val chooser = SeededRandom(99L)
            var state = engine.newGame(seed = 1234L)
            return List(40) {
                val swaps = MoveFinder.validSwaps(state.board.toMutable())
                val swap = swaps[chooser.nextInt(swaps.size)]
                engine.swap(state, swap.first, swap.second).also { state = it.state }
            }
        }

        assertEquals(run(), run())
    }
}
