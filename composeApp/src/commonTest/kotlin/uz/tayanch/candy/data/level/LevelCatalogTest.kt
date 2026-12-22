package uz.tayanch.candy.data.level

import uz.tayanch.candy.data.tutorial.TutorialStep
import uz.tayanch.candy.engine.LevelGoal
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.StarScores
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LevelCatalogTest {

    @Test
    fun everyFieldOfTheFileReachesTheLevel() {
        val level = LevelCatalog.parse(file(FULL_LEVEL)).single()
        assertEquals(1, level.number)
        assertEquals(SEED, level.seed)
        assertEquals(listOf(TutorialStep.ROCKET, TutorialStep.LAUNCH), level.tutorial)
        with(level.level) {
            assertEquals(7, rows)
            assertEquals(6, columns)
            assertEquals(5, colorCount)
            assertEquals(20, moveLimit)
            assertEquals(setOf(Position(0, 0)), holes)
            assertEquals(mapOf(Position(5, 1) to 2, Position(6, 1) to 1), ice)
            assertEquals(mapOf(Position(3, 2) to 3), crates)
            assertEquals(setOf(Position(2, 4), Position(5, 1)), chains)
            assertEquals(StarScores(1_000, 2_000, 3_000), starScores)
            assertEquals(
                listOf(
                    LevelGoal.Collect(PieceType.LEMON, 15),
                    LevelGoal.ReachScore(2_500),
                    LevelGoal.ClearIce(2),
                    LevelGoal.BreakCrates(1),
                ),
                goals,
            )
        }
    }

    @Test
    fun optionalFieldsMayBeLeftOut() {
        val level = LevelCatalog.parse(file(level(id = 1))).single()
        assertNull(level.seed)
        assertTrue(level.tutorial.isEmpty())
        assertTrue(level.level.holes.isEmpty() && level.level.ice.isEmpty() && level.level.crates.isEmpty())
    }

    @Test
    fun brokenJsonIsRejected() {
        assertProblems("""{ "version": 1, "levels": [ """, "the file is not valid level JSON")
    }

    @Test
    fun aMisspeltKeyIsAMistakeNotSomethingToSkip() {
        val misspelt = level(id = 1).replace("\"moves\"", "\"move\"")
        assertProblems(file(misspelt), "the file is not valid level JSON", "move")
    }

    @Test
    fun anUnknownVersionIsRejected() {
        assertProblems(file(level(id = 1), version = 2), "version 2 is not supported, expected 1")
    }

    @Test
    fun anEmptyFileIsRejected() {
        assertProblems(file(), "the file has no levels")
    }

    @Test
    fun idsMustCountUpWithoutGaps() {
        assertProblems(file(level(id = 1), level(id = 3)), "entry 2 has id 3, expected 2")
    }

    @Test
    fun goalsAreCheckedOneByOne() {
        val goals = """[{"type": "collect", "piece": "mango", "target": 5}, {"type": "lines", "target": 3}, """ +
            """{"type": "score", "piece": "lemon", "target": 900}]"""
        assertProblems(
            file(level(id = 1, goals = goals)),
            "level 1: goal 1 (collect) needs a piece, one of pomegranate, grape, apricot, lemon, cherry, plum; found mango",
            "level 1: goal 2 (lines) has an unknown type",
            "level 1: goal 3 (score) does not take a piece",
        )
    }

    @Test
    fun cellsMustHaveTheRightShapeAndAppearOnce() {
        val blockers = """{"ice": [[5, 1, 1], [5, 1, 2], [6, 2]], "chains": [[2, 4, 1]]}"""
        assertProblems(
            file(level(id = 1, blockers = blockers, holes = "[[0, 0], [0, 0]]")),
            "level 1: holes lists cell [0, 0] twice",
            "level 1: ice lists cell [5, 1] twice",
            "level 1: ice entry [6, 2] must be [row, column, layers]",
            "level 1: chains entry [2, 4, 1] must be [row, column]",
        )
    }

    @Test
    fun starsNeedExactlyThreeScores() {
        assertProblems(file(level(id = 1, stars = "[1000, 2000]")), "level 1: stars need exactly 3 scores, found 2")
    }

    @Test
    fun theEnginesOwnChecksNameTheLevel() {
        val blockers = """{"crates": [[9, 9, 1], [4, 4, 4]]}"""
        val goals = """[{"type": "ice", "target": 3}]"""
        assertProblems(
            file(level(id = 1, blockers = blockers, goals = goals)),
            "level 1: invalid level",
            "cell Position(row=9, column=9) is outside the 7x6 board",
            "crate at Position(row=4, column=4) must have 1..3 layers, has 4",
            "ClearIce(target=3) needs more ice cells than the level has (0)",
        )
    }

    @Test
    fun aCellNoFallingPieceCanReachIsRejected() {
        val blockers = """{"chains": [[1, 0], [1, 1], [1, 2], [1, 3], [1, 4], [1, 5]]}"""
        assertProblems(
            file(level(id = 1, blockers = blockers)),
            "level 1: invalid level: cell Position(row=2, column=0) can never be refilled",
        )
    }

    @Test
    fun everyBrokenLevelIsReportedAtOnce() {
        val problems = assertProblems(
            file(level(id = 1, colors = 9), level(id = 2), level(id = 3, moves = 0)),
            "level 1: invalid level: colorCount must be in 3..6, was 9",
            "level 3: invalid level: moveLimit must be positive, was 0",
        )
        assertEquals(2, problems.size)
    }

    @Test
    fun tutorialStepsMustBeKnownAndNeedAFixedSeed() {
        assertProblems(
            file(
                level(id = 1, extra = """, "seed": 3, "tutorial": ["match", "juggle"]"""),
                level(id = 2, extra = """, "tutorial": ["match"]"""),
            ),
            "level 1: unknown tutorial step 'juggle'",
            "level 2: a tutorial needs a fixed seed",
        )
    }

    /** Parses [text], expects it to be rejected and checks that each of [expected] is named. */
    private fun assertProblems(text: String, vararg expected: String): List<String> {
        val error = assertFailsWith<LevelFileException> { LevelCatalog.parse(text) }
        val message = error.message.orEmpty()
        for (part in expected) {
            assertTrue(part in message, "expected \"$part\" in:\n$message")
        }
        return error.problems
    }

    private fun file(vararg levels: String, version: Int = 1): String =
        """{ "version": $version, "levels": [${levels.joinToString()}] }"""

    private fun level(
        id: Int,
        colors: Int = 5,
        moves: Int = 20,
        goals: String = """[{"type": "score", "target": 1000}]""",
        blockers: String = "{}",
        holes: String = "[]",
        stars: String = "[1000, 2000, 3000]",
        extra: String = "",
    ): String = """
        {
          "id": $id, "size": {"rows": 7, "columns": 6}, "holes": $holes, "colors": $colors,
          "moves": $moves, "goals": $goals, "blockers": $blockers, "stars": $stars$extra
        }
    """

    private companion object {
        const val SEED = 42L

        val FULL_LEVEL = """
            {
              "id": 1,
              "size": {"rows": 7, "columns": 6},
              "holes": [[0, 0]],
              "colors": 5,
              "moves": 20,
              "goals": [
                {"type": "collect", "piece": "lemon", "target": 15},
                {"type": "score", "target": 2500},
                {"type": "ice", "target": 2},
                {"type": "crates", "target": 1}
              ],
              "blockers": {"ice": [[5, 1, 2], [6, 1, 1]], "crates": [[3, 2, 3]], "chains": [[2, 4], [5, 1]]},
              "stars": [1000, 2000, 3000],
              "seed": $SEED,
              "tutorial": ["rocket", "launch"]
            }
        """
    }
}
