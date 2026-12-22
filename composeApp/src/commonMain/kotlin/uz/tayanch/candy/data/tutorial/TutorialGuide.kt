package uz.tayanch.candy.data.tutorial

import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEngine
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.GameState
import uz.tayanch.candy.engine.MoveResult
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.Swap

/**
 * The move a tutorial step shows: [swap] and the [cells] to light up, as they stand before
 * the swap (the two swapped pieces and the pieces they line up with or set off).
 */
data class TutorialHint(val step: TutorialStep, val swap: Swap, val cells: Set<Position>)

/**
 * Finds the move that teaches a step on the current board. The engine plays every valid swap
 * on a copy and the first one whose own result (its first cascade) does what the step teaches
 * is chosen; a plain match takes the engine's hint. Pure and deterministic: the same board
 * always gives the same hint.
 */
class TutorialGuide(private val engine: GameEngine) {

    /** The hint for [step] on [state], or `null` when no move on this board teaches it. */
    fun hint(step: TutorialStep, state: GameState): TutorialHint? {
        val candidates = if (step == TutorialStep.MATCH) listOfNotNull(engine.findHint(state)) else engine.validMoves(state)
        for (swap in candidates) {
            val result = engine.swap(state, swap.first, swap.second)
            if (result.isAccepted && teaches(step, swap, result)) return TutorialHint(step, swap, cells(swap, result))
        }
        return null
    }

    private fun teaches(step: TutorialStep, swap: Swap, result: MoveResult): Boolean {
        val events = firstCascade(result)
        return when (step) {
            TutorialStep.MATCH -> events.any { it is GameEvent.Matched }
            TutorialStep.ROCKET, TutorialStep.BOMB, TutorialStep.RAINBOW ->
                events.any { it is GameEvent.SpecialCreated && it.piece.piece.special in step.creates }
            TutorialStep.LAUNCH -> events.any {
                it is GameEvent.SpecialActivated && it.partner == null && before(it.special.position, swap) in setOf(swap.first, swap.second)
            }
            TutorialStep.COMBINE -> events.any { it is GameEvent.SpecialActivated && it.partner != null }
        }
    }

    /** Swapped pieces, matched pieces and specials set off by the swap itself, before the swap. */
    private fun cells(swap: Swap, result: MoveResult): Set<Position> {
        val cells = linkedSetOf(swap.first, swap.second)
        for (event in firstCascade(result)) {
            when (event) {
                is GameEvent.Matched -> event.matches.forEach { match -> match.pieces.forEach { cells += before(it.position, swap) } }
                is GameEvent.SpecialActivated -> {
                    cells += before(event.special.position, swap)
                    event.partner?.let { cells += before(it.position, swap) }
                }
                else -> Unit
            }
        }
        return cells
    }

    /** Events the swap caused directly, before anything fell into place. */
    private fun firstCascade(result: MoveResult): List<GameEvent> = result.steps
        .flatMap { it.events }
        .filter { event ->
            when (event) {
                is GameEvent.Matched -> event.cascade == GameConfig.FIRST_CASCADE
                is GameEvent.SpecialCreated -> event.cascade == GameConfig.FIRST_CASCADE
                is GameEvent.SpecialActivated -> event.cascade == GameConfig.FIRST_CASCADE
                else -> false
            }
        }

    /** Where a piece seen at [position] after the swap stood before it. */
    private fun before(position: Position, swap: Swap): Position = when (position) {
        swap.first -> swap.second
        swap.second -> swap.first
        else -> position
    }
}
