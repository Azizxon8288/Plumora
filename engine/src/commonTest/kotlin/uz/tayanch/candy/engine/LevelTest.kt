package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LevelTest {

    private fun level(
        rows: Int = 9,
        columns: Int = 9,
        colorCount: Int = 6,
        moveLimit: Int = 20,
        goals: List<LevelGoal> = listOf(LevelGoal.ReachScore(1_000)),
        holes: Set<Position> = emptySet(),
        ice: Map<Position, Int> = emptyMap(),
        crates: Map<Position, Int> = emptyMap(),
        chains: Set<Position> = emptySet(),
    ) = Level(rows, columns, colorCount, moveLimit, goals, TEST_STARS, holes, ice, crates, chains)

    private fun assertInvalid(expectedText: String, build: () -> Level) {
        val error = assertFailsWith<IllegalArgumentException> { build() }
        assertTrue(expectedText in error.message.orEmpty(), "expected '$expectedText' in: ${error.message}")
    }

    @Test
    fun validLevelWithEveryBlockerIsAccepted() {
        val level = level(
            colorCount = 4,
            goals = listOf(LevelGoal.Collect(PieceType.LEMON, 10), LevelGoal.ClearIce(1), LevelGoal.BreakCrates(1)),
            holes = setOf(p(0, 0)),
            ice = mapOf(p(4, 4) to 2),
            crates = mapOf(p(5, 5) to 3),
            chains = setOf(p(6, 6)),
        )

        assertEquals(listOf(PieceType.POMEGRANATE, PieceType.GRAPE, PieceType.APRICOT, PieceType.LEMON), level.colors)
    }

    @Test
    fun boardSizeColoursAndMovesMustBeInRange() {
        assertInvalid("rows") { level(rows = 2) }
        assertInvalid("rows") { level(rows = 10) }
        assertInvalid("columns") { level(columns = 2) }
        assertInvalid("colorCount") { level(colorCount = 2) }
        assertInvalid("colorCount") { level(colorCount = 7) }
        assertInvalid("moveLimit") { level(moveLimit = 0) }
    }

    @Test
    fun goalsMustBeReachableAndUnique() {
        assertInvalid("at least one goal") { level(goals = emptyList()) }
        assertInvalid("positive target") { level(goals = listOf(LevelGoal.ReachScore(0))) }
        assertInvalid("does not appear") { level(colorCount = 5, goals = listOf(LevelGoal.Collect(PieceType.PLUM, 5))) }
        assertInvalid("more ice cells") { level(goals = listOf(LevelGoal.ClearIce(2)), ice = mapOf(p(3, 3) to 1)) }
        assertInvalid("more crates") { level(goals = listOf(LevelGoal.BreakCrates(1))) }
        assertInvalid("only one score goal") {
            level(goals = listOf(LevelGoal.ReachScore(10), LevelGoal.ReachScore(20)))
        }
        assertInvalid("only one GRAPE collection goal") {
            level(goals = listOf(LevelGoal.Collect(PieceType.GRAPE, 3), LevelGoal.Collect(PieceType.GRAPE, 4)))
        }
    }

    @Test
    fun blockersMustFitTheirCells() {
        assertInvalid("outside") { level(holes = setOf(p(9, 0))) }
        assertInvalid("ice at") { level(ice = mapOf(p(3, 3) to 3)) }
        assertInvalid("crate at") { level(crates = mapOf(p(3, 3) to 4)) }
        assertInvalid("cannot carry a blocker") { level(holes = setOf(p(3, 3)), chains = setOf(p(3, 3))) }
        assertInvalid("cannot share its cell") { level(crates = mapOf(p(3, 3) to 1), ice = mapOf(p(3, 3) to 1)) }
    }

    @Test
    fun everyCellMustBeRefillable() {
        val wallOfHoles = (0 until 9).map { p(4, it) }.toSet()
        assertInvalid("cell Position(row=5, column=0) can never be refilled") { level(holes = wallOfHoles) }

        // Crates open up one day, but until then nothing reaches the cells below a full row of them.
        val wallOfCrates = (0 until 9).associate { p(4, it) to 1 }
        assertInvalid("can never be refilled") { level(crates = wallOfCrates) }

        // A single hole is fine: the cell below it is filled diagonally.
        level(holes = setOf(p(4, 4)))
    }

    @Test
    fun messageListsEveryProblem() {
        val error = assertFailsWith<IllegalArgumentException> { level(rows = 2, moveLimit = 0) }

        val message = error.message.orEmpty()
        assertTrue("rows" in message && "moveLimit" in message, message)
    }

    @Test
    fun starScoresMustIncreaseAndCountStars() {
        assertFailsWith<IllegalArgumentException> { StarScores(0, 10, 20) }
        assertFailsWith<IllegalArgumentException> { StarScores(10, 10, 20) }
        assertFailsWith<IllegalArgumentException> { StarScores(10, 30, 20) }

        val stars = StarScores(100, 200, 300)
        assertEquals(listOf(0, 1, 1, 2, 3, 3), listOf(99, 100, 199, 200, 300, 5_000).map(stars::starsFor))
    }

    @Test
    fun initialProgressStartsEveryGoalAtZero() {
        val level = level(goals = listOf(LevelGoal.ReachScore(500), LevelGoal.Collect(PieceType.CHERRY, 7)))

        val progress = LevelProgress.initial(level)

        assertEquals(0, progress.score)
        assertEquals(level.moveLimit, progress.movesLeft)
        assertEquals(level.goals.map { GoalState(it, 0) }, progress.goals)
        assertEquals(LevelStatus.IN_PROGRESS, progress.status)
        assertEquals(0, progress.stars)
    }
}
