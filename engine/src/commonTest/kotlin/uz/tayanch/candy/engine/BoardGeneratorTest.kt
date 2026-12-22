package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardGeneratorTest {

    private val openLevel = Level(9, 9, 6, 20, listOf(LevelGoal.ReachScore(1_000)), TEST_STARS)

    private val blockerLevel = Level(
        rows = 8,
        columns = 7,
        colorCount = 4,
        moveLimit = 20,
        goals = listOf(LevelGoal.ClearIce(2), LevelGoal.BreakCrates(1)),
        starScores = TEST_STARS,
        holes = setOf(p(0, 0), p(4, 3)),
        ice = mapOf(p(6, 1) to 1, p(7, 5) to 2),
        crates = mapOf(p(3, 5) to 3),
        chains = setOf(p(2, 2), p(5, 0)),
    )

    private fun generate(level: Level, seed: Long): Board =
        BoardGenerator.generate(level, SeededRandom(seed), PieceIdGenerator(0)).toBoard()

    @Test
    fun startingBoardsArePlayable() {
        for (seed in 0L until 30L) {
            assertStable(generate(openLevel, seed), openLevel, needsMove = true)
            assertStable(generate(blockerLevel, seed), blockerLevel, needsMove = true)
        }
    }

    @Test
    fun boardFollowsTheLevelLayout() {
        val board = generate(blockerLevel, seed = 3L)

        assertTrue(board.isHole(0, 0) && board.isHole(4, 3))
        assertNull(board[0, 0])
        assertEquals(3, board.crateAt(3, 5))
        assertNull(board[3, 5])
        assertEquals(1, board.iceAt(6, 1))
        assertEquals(2, board.iceAt(7, 5))
        assertTrue(board.isChained(2, 2) && board[2, 2] != null)
        assertTrue(board.pieces().all { it.type in blockerLevel.colors && !it.isSpecial })
    }

    @Test
    fun sameSeedGivesTheSameBoard() {
        assertEquals(generate(openLevel, 42L), generate(openLevel, 42L))
        assertNotEquals(generate(openLevel, 42L), generate(openLevel, 43L))
    }

    @Test
    fun levelWithoutRoomForAMoveIsRejected() {
        val tooSmall = Level(
            rows = 3,
            columns = 3,
            colorCount = 3,
            moveLimit = 5,
            goals = listOf(LevelGoal.ReachScore(100)),
            starScores = TEST_STARS,
            holes = setOf(p(0, 2), p(1, 0), p(1, 1), p(1, 2), p(2, 0), p(2, 1), p(2, 2)),
        )

        assertFailsWith<IllegalStateException> { generate(tooSmall, seed = 1L) }
    }
}
