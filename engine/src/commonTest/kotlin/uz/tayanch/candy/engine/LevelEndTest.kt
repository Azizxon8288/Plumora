package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LevelEndTest {

    private val board = boardOf(*Boards.THREE_MATCH)

    private fun play(moveLimit: Int, goals: List<LevelGoal>, stars: StarScores = TEST_STARS): MoveResult =
        Fixture(board, levelFor(board, moveLimit = moveLimit, goals = goals, starScores = stars)).swap(p(3, 2), p(2, 2))

    @Test
    fun completingTheGoalsWinsAndTurnsLeftMovesIntoRockets() {
        val result = play(moveLimit = 5, goals = listOf(LevelGoal.Collect(PieceType.GRAPE, 3)))

        val progress = result.state.progress
        assertEquals(LevelStatus.WON, progress.status)
        assertEquals(0, progress.movesLeft)
        val bonusStep = result.steps.single { step ->
            val created = step.events.filterIsInstance<GameEvent.SpecialCreated>()
            created.size == 4 && created.all { it.piece.piece.special.isRocket }
        }
        assertEquals(
            List(4) { GameConfig.ROCKET_CREATION_BONUS },
            bonusStep.events.filterIsInstance<GameEvent.ScoreAdded>().map { it.points },
        )
        assertEquals(listOf(GameEvent.Won(progress.stars, progress.score)), result.steps.last().events)
        assertTrue(result.eventsOf<GameEvent.Shuffled>().isEmpty())
    }

    @Test
    fun aWinOnTheLastMoveIsAWinNotALoss() {
        val result = play(moveLimit = 1, goals = listOf(LevelGoal.Collect(PieceType.GRAPE, 3)))

        val progress = result.state.progress
        assertEquals(LevelStatus.WON, progress.status)
        assertEquals(0, progress.movesLeft)
        assertTrue(result.eventsOf<GameEvent.Lost>().isEmpty())
        // No move is left over, so no bonus rocket is made.
        assertTrue(result.eventsOf<GameEvent.SpecialCreated>().none { it.piece.piece.special.isRocket })
        assertEquals(listOf(GameEvent.Won(progress.stars, progress.score)), result.steps.last().events)
    }

    @Test
    fun winIsWorthAtLeastOneStar() {
        val low = play(moveLimit = 1, goals = listOf(LevelGoal.Collect(PieceType.GRAPE, 3)), stars = StarScores(10, 20, 30))
        val high = play(
            moveLimit = 1,
            goals = listOf(LevelGoal.Collect(PieceType.GRAPE, 3)),
            stars = StarScores(1_000_000, 2_000_000, 3_000_000),
        )

        assertEquals(3, low.state.progress.stars)
        assertEquals(GameConfig.MIN_STARS_ON_WIN, high.state.progress.stars)
    }

    @Test
    fun runningOutOfMovesLosesAndLaterSwapsAreRejected() {
        val goals = listOf(LevelGoal.Collect(PieceType.GRAPE, 100))
        val level = levelFor(board, moveLimit = 1, goals = goals)
        val fixture = Fixture(board, level)

        val result = fixture.swap(p(3, 2), p(2, 2))

        assertEquals(LevelStatus.LOST, result.state.progress.status)
        assertEquals(0, result.state.progress.movesLeft)
        assertEquals(listOf(GameEvent.Lost(LossReason.OUT_OF_MOVES)), result.steps.last().events)
        val afterEnd = fixture.engine.swap(result.state, p(0, 0), p(0, 1))
        assertEquals(result.state, afterEnd.state)
        assertEquals(GameEvent.SwapRejected(p(0, 0), p(0, 1), RejectReason.LEVEL_FINISHED), afterEnd.events.single())
        assertEquals(null, fixture.engine.findHint(result.state))
    }

    @Test
    fun boardWithoutMovesIsShuffledWithoutSpendingGoals() {
        // Many colours on a tiny board run out of moves quickly; find a seed where that happens.
        val level = Level(
            rows = 4,
            columns = 4,
            colorCount = 6,
            moveLimit = ENDLESS_MOVES,
            goals = listOf(UNREACHABLE_SCORE),
            starScores = TEST_STARS,
        )
        val engine = GameEngine(level)
        val shuffled = (0L until 300L).asSequence().mapNotNull { seed ->
            var state = engine.newGame(seed)
            repeat(20) {
                val swap = MoveFinder.findValidMove(state.board.toMutable()) ?: return@mapNotNull null
                val result = engine.swap(state, swap.first, swap.second)
                checkMove(level, state, result)
                if (result.eventsOf<GameEvent.Shuffled>().isNotEmpty()) return@mapNotNull result
                if (result.state.progress.status != LevelStatus.IN_PROGRESS) return@mapNotNull null
                state = result.state
            }
            null
        }.first()

        assertEquals(LevelStatus.IN_PROGRESS, shuffled.state.progress.status)
        assertTrue(shuffled.steps.last().events.single() is GameEvent.Shuffled)
    }
}
