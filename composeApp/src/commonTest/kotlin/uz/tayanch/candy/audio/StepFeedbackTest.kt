package uz.tayanch.candy.audio

import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.GameStep
import uz.tayanch.candy.engine.LossReason
import uz.tayanch.candy.engine.Match
import uz.tayanch.candy.engine.Piece
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.PlacedPiece
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.RejectReason
import uz.tayanch.candy.engine.Special
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StepFeedbackTest {

    @Test
    fun eachCascadeSoundsHigherUntilTheLastTone() {
        val tones = (GameConfig.FIRST_CASCADE until GameConfig.FIRST_CASCADE + MATCH_TONES).map { SoundEffect.match(it) }
        assertEquals(MATCH_TONES, tones.toSet().size, "every cascade up to the last tone has its own tone")
        assertTrue(tones.zipWithNext().all { (lower, higher) -> lower.ordinal < higher.ordinal }, "tones rise: $tones")
        assertEquals(tones.last(), SoundEffect.match(GameConfig.FIRST_CASCADE + MATCH_TONES + LONG_CASCADE))
        assertEquals(tones.first(), SoundEffect.match(GameConfig.FIRST_CASCADE - 1))
    }

    @Test
    fun aMatchStepPlaysTheToneOfItsCascadeOnce() {
        val step = GameStep(listOf(matched(cascade = 3), matched(cascade = 3)))
        assertEquals(listOf(SoundEffect.match(3)), StepFeedback.sounds(step))
        assertNull(StepFeedback.haptic(step))
    }

    @Test
    fun swapsAndRejectedSwapsHaveTheirOwnSounds() {
        val swapped = GameEvent.Swapped(placed(0, 0), placed(0, 1))
        val rejected = GameEvent.SwapRejected(Position(0, 0), Position(0, 1), RejectReason.NO_MATCH)
        assertEquals(listOf(SoundEffect.SWAP), StepFeedback.sounds(GameStep(listOf(swapped))))
        assertEquals(listOf(SoundEffect.REJECT), StepFeedback.sounds(GameStep(listOf(rejected))))
    }

    @Test
    fun everySpecialHasItsSoundAndATap() {
        val step = GameStep(
            listOf(
                activated(Special.ROCKET_H),
                activated(Special.ROCKET_V),
                activated(Special.BOMB),
                activated(Special.RAINBOW),
            ),
        )
        assertEquals(listOf(SoundEffect.ROCKET, SoundEffect.BOMB, SoundEffect.RAINBOW), StepFeedback.sounds(step))
        assertEquals(HapticEffect.LIGHT, StepFeedback.haptic(step))
    }

    @Test
    fun theHammerWinAndLossSoundDifferent() {
        val hammer = GameEvent.HammerUsed(Position(2, 2), listOf(placed(2, 2)))
        assertEquals(listOf(SoundEffect.HAMMER), StepFeedback.sounds(GameStep(listOf(hammer))))
        assertEquals(listOf(SoundEffect.LOSE), StepFeedback.sounds(GameStep(listOf(GameEvent.Lost(LossReason.OUT_OF_MOVES)))))
        assertNull(StepFeedback.haptic(GameStep(listOf(GameEvent.Lost(LossReason.OUT_OF_MOVES)))))
    }

    @Test
    fun aWinGetsTheSuccessPatternEvenWithSpecials() {
        val step = GameStep(listOf(activated(Special.BOMB), GameEvent.Won(stars = 2, score = WIN_SCORE)))
        assertEquals(listOf(SoundEffect.BOMB, SoundEffect.WIN), StepFeedback.sounds(step))
        assertEquals(HapticEffect.SUCCESS, StepFeedback.haptic(step))
    }

    @Test
    fun stepsWithoutAnythingToHearAreSilent() {
        val step = GameStep(listOf(GameEvent.MovesAdded(added = 5, movesLeft = 9)))
        assertTrue(StepFeedback.sounds(step).isEmpty())
        assertNull(StepFeedback.haptic(step))
    }

    private fun matched(cascade: Int): GameEvent.Matched {
        val pieces = (0..2).map { placed(0, it) }
        return GameEvent.Matched(cascade, listOf(Match(PieceType.LEMON, pieces)), pieces)
    }

    private fun activated(special: Special): GameEvent.SpecialActivated {
        val piece = PlacedPiece(Piece(id = special.ordinal, type = PieceType.GRAPE, special = special), Position(1, 1))
        return GameEvent.SpecialActivated(GameConfig.FIRST_CASCADE, piece, partner = null, cleared = listOf(piece))
    }

    private fun placed(row: Int, column: Int) = PlacedPiece(Piece(id = row * BOARD_WIDTH + column, type = PieceType.LEMON), Position(row, column))

    private companion object {
        const val MATCH_TONES = 6
        const val LONG_CASCADE = 10
        const val WIN_SCORE = 5_000
        const val BOARD_WIDTH = 9
    }
}
