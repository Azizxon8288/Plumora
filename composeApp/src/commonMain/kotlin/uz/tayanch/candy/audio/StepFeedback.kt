package uz.tayanch.candy.audio

import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.GameStep
import uz.tayanch.candy.engine.Special

/**
 * What one animated step sounds and feels like. The board calls this as each step starts, so
 * the sounds go with what the player sees.
 */
object StepFeedback {

    /** The effects of [step], each once, in the order their events come. */
    fun sounds(step: GameStep): List<SoundEffect> {
        val sounds = LinkedHashSet<SoundEffect>()
        for (event in step.events) {
            when (event) {
                is GameEvent.Swapped -> sounds += SoundEffect.SWAP
                is GameEvent.SwapRejected -> sounds += SoundEffect.REJECT
                is GameEvent.Matched -> sounds += SoundEffect.match(event.cascade)
                is GameEvent.SpecialActivated -> specialSound(event.special.piece.special)?.let { sounds += it }
                is GameEvent.HammerUsed -> sounds += SoundEffect.HAMMER
                is GameEvent.Won -> sounds += SoundEffect.WIN
                is GameEvent.Lost -> sounds += SoundEffect.LOSE
                else -> Unit
            }
        }
        return sounds.toList()
    }

    /** A win gets the success pattern; a step where specials go off, a light tap. */
    fun haptic(step: GameStep): HapticEffect? = when {
        step.events.any { it is GameEvent.Won } -> HapticEffect.SUCCESS
        step.events.any { it is GameEvent.SpecialActivated } -> HapticEffect.LIGHT
        else -> null
    }

    private fun specialSound(special: Special): SoundEffect? = when (special) {
        Special.ROCKET_H, Special.ROCKET_V -> SoundEffect.ROCKET
        Special.BOMB -> SoundEffect.BOMB
        Special.RAINBOW -> SoundEffect.RAINBOW
        Special.NONE -> null
    }
}
