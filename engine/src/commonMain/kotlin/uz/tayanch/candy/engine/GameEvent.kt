package uz.tayanch.candy.engine

/** Events that happen at the same moment. The UI plays the steps of a move one after another. */
data class GameStep(val events: List<GameEvent>)

enum class Blocker { ICE, CRATE, CHAIN }

/**
 * What happened during a move, so the UI can animate it. The engine has already applied all
 * of it; the events only describe the way from the old state to the new one.
 *
 * Steps of an accepted move come in this order:
 * 1. [Swapped].
 * 2. For a combination of specials: [SpecialCreated] for the pieces a rainbow turns into
 *    specials (if any), then the combination itself as a [SpecialActivated] with a partner.
 *    Otherwise [Matched] for all matches of the cascade.
 * 3. One step per wave of chain explosions: [SpecialActivated] for every special removed in
 *    the step before; the specials they remove go off in the next wave.
 * 4. [BlockerHit] for every blocker the cascade damaged; each blocker is hit at most once.
 * 5. [SpecialCreated] for the specials the matches made.
 * 6. [Fell] and [Spawned] together.
 *
 * Steps 2 to 6 repeat for every new cascade. A hammer works the same way, with [HammerUsed]
 * in place of steps 1 and 2. Then comes [Shuffled] when no move was left, or,
 * when the level ends, the bonus rockets of a win (as [SpecialCreated], then the same steps
 * 3 to 6) and finally [Won] or [Lost]. [ScoreAdded] and [GoalProgress] belong to the step that
 * earned them. Every removed piece appears in exactly one `cleared` list.
 */
sealed interface GameEvent {

    /** The player's swap; positions are those before the swap. */
    data class Swapped(val first: PlacedPiece, val second: PlacedPiece) : GameEvent

    /** The swap was not accepted: nothing changed and no move was spent. */
    data class SwapRejected(val first: Position, val second: Position, val reason: RejectReason) : GameEvent

    /**
     * All matches of one cascade. [cleared] are the pieces removed; a chained piece of a
     * match stays where it is and only loses its chain (see [BlockerHit]).
     */
    data class Matched(val cascade: Int, val matches: List<Match>, val cleared: List<PlacedPiece>) : GameEvent

    /**
     * A special went off at [special]'s position. With a [partner] this is a combination of
     * the two swapped pieces. [cleared] are the pieces this event removed, including the
     * special itself when it was still on the board (combinations, bonus rockets).
     */
    data class SpecialActivated(
        val cascade: Int,
        val special: PlacedPiece,
        val partner: PlacedPiece?,
        val cleared: List<PlacedPiece>,
    ) : GameEvent

    /**
     * A special appeared. A new id means a new piece in an empty cell; an existing id means
     * that piece turned into a special in place (rainbow combination, win bonus).
     */
    data class SpecialCreated(val cascade: Int, val piece: PlacedPiece) : GameEvent

    /** A blocker lost a layer; 0 [layersLeft] means it is gone. A chain always breaks at once. */
    data class BlockerHit(val position: Position, val blocker: Blocker, val layersLeft: Int) : GameEvent

    data class Fell(val falls: List<PieceFall>) : GameEvent

    data class Spawned(val spawns: List<PieceFall>) : GameEvent

    /**
     * No move was left. Either the movable pieces were rearranged ([moves]), or, when no
     * arrangement worked, the plain ones were replaced by new pieces ([removed], [added]).
     * Specials and chained pieces always stay.
     */
    data class Shuffled(
        val moves: List<PieceMove>,
        val removed: List<PlacedPiece>,
        val added: List<PlacedPiece>,
    ) : GameEvent

    /**
     * The hammer booster hit [position]. [cleared] holds the piece it removed, if any: a crate
     * or a chain takes the hit instead (see [BlockerHit]). A special it removes goes off.
     */
    data class HammerUsed(val position: Position, val cleared: List<PlacedPiece>) : GameEvent

    /** A booster added [added] moves; [movesLeft] is the new count. */
    data class MovesAdded(val added: Int, val movesLeft: Int) : GameEvent

    /** Goal number [goalIndex] of the level now stands at [current]. */
    data class GoalProgress(val goalIndex: Int, val goal: LevelGoal, val current: Int) : GameEvent

    /** [points] earned at [position]; [total] is the score after adding them. */
    data class ScoreAdded(val points: Int, val total: Int, val position: Position) : GameEvent

    data class Won(val stars: Int, val score: Int) : GameEvent

    data class Lost(val reason: LossReason) : GameEvent
}
