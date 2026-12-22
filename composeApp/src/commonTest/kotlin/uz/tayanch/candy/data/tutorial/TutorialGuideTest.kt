package uz.tayanch.candy.data.tutorial

import uz.tayanch.candy.TestLevels
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEngine
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.GameState
import uz.tayanch.candy.engine.MoveResult
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.Swap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TutorialGuideTest {

    private val engine = GameEngine(TestLevels.garden)
    private val guide = TutorialGuide(engine)
    private val boards: List<GameState> = (0L until BOARDS).map { engine.newGame(it) }

    @Test
    fun aPlainMatchShowsTheEnginesHintAndTheLineItMakes() {
        for (state in boards) {
            val hint = assertNotNull(guide.hint(TutorialStep.MATCH, state))
            assertEquals(engine.findHint(state), hint.swap)
            val matched = firstCascade(play(state, hint.swap)).filterIsInstance<GameEvent.Matched>()
            val type = matched.first().matches.first().type
            // Lit cells are where the pieces stand before the swap: the line's other pieces are already of its type.
            val line = hint.cells - setOf(hint.swap.first, hint.swap.second)
            assertTrue(line.isNotEmpty() && line.any { state.board[it]?.type == type }, "lit cells $line for $type")
        }
    }

    @Test
    fun aSpecialLessonIsFoundExactlyWhenSomeMoveMakesThatSpecial() {
        for (step in listOf(TutorialStep.ROCKET, TutorialStep.BOMB, TutorialStep.RAINBOW)) {
            var found = 0
            for (state in boards) {
                val possible = engine.validMoves(state).any { makes(step, play(state, it)) }
                val hint = guide.hint(step, state)
                assertEquals(possible, hint != null, "$step on a board where it is ${if (possible) "" else "not "}possible")
                if (hint != null) {
                    found++
                    assertTrue(makes(step, play(state, hint.swap)), "$step hint makes it")
                    assertTrue(hint.swap.first in hint.cells && hint.swap.second in hint.cells)
                }
            }
            if (step == TutorialStep.ROCKET) assertTrue(found > 0, "the test boards offer at least one rocket")
        }
    }

    @Test
    fun launchAndCombineNeedSpecialsOnTheBoard() {
        for (state in boards.filter { board -> board.board.let { b -> positions().none { b[it]?.isSpecial == true } } }) {
            assertNull(guide.hint(TutorialStep.LAUNCH, state))
            assertNull(guide.hint(TutorialStep.COMBINE, state))
        }
    }

    @Test
    fun aMadeSpecialCanBeLaunchedOnTheNextMove() {
        val start = boards.first { guide.hint(TutorialStep.ROCKET, it) != null && launchAfterRocket(it) != null }
        val after = play(start, assertNotNull(guide.hint(TutorialStep.ROCKET, start)).swap).state
        val launch = assertNotNull(guide.hint(TutorialStep.LAUNCH, after))
        val activated = firstCascade(play(after, launch.swap)).filterIsInstance<GameEvent.SpecialActivated>()
        assertTrue(activated.any { it.partner == null }, "the swapped special goes off on its own")
        val swapped = listOf(launch.swap.first, launch.swap.second)
        assertTrue(swapped.any { after.board[it]?.isSpecial == true }, "one of the two pieces to swap is the special")
    }

    @Test
    fun theSameBoardAlwaysGivesTheSameHint() {
        for (step in TutorialStep.entries) {
            for (state in boards) assertEquals(guide.hint(step, state), guide.hint(step, state))
        }
    }

    @Test
    fun stepsAreReadByTheirKeyInTheLevelFile() {
        for (step in TutorialStep.entries) assertEquals(step, TutorialStep.byKey(step.key))
        assertNull(TutorialStep.byKey("ROCKET"), "keys are lower case, as in the file")
    }

    private fun launchAfterRocket(start: GameState): TutorialHint? {
        val rocket = guide.hint(TutorialStep.ROCKET, start) ?: return null
        return guide.hint(TutorialStep.LAUNCH, play(start, rocket.swap).state)
    }

    private fun play(state: GameState, swap: Swap): MoveResult = engine.swap(state, swap.first, swap.second)

    private fun makes(step: TutorialStep, result: MoveResult): Boolean =
        firstCascade(result).any { it is GameEvent.SpecialCreated && it.piece.piece.special in step.creates }

    private fun firstCascade(result: MoveResult): List<GameEvent> = result.steps.flatMap { it.events }.filter {
        (it is GameEvent.Matched && it.cascade == GameConfig.FIRST_CASCADE) ||
            (it is GameEvent.SpecialCreated && it.cascade == GameConfig.FIRST_CASCADE) ||
            (it is GameEvent.SpecialActivated && it.cascade == GameConfig.FIRST_CASCADE)
    }

    private fun positions() = (0 until TestLevels.garden.rows).flatMap { row ->
        (0 until TestLevels.garden.columns).map { column -> Position(row, column) }
    }

    private companion object {
        const val BOARDS = 25L
    }
}
