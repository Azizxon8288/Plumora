package uz.tayanch.candy.engine

/** A special the engine places at [position] once the match that made it is cleared. */
internal class SpecialCreation(val special: Special, val type: PieceType, val position: Position)

internal object SpecialRules {

    /**
     * The special [group] makes. A line of [GameConfig.RAINBOW_LINE_LENGTH] wins over an L, T or
     * cross shape (bomb), which wins over a line of [GameConfig.ROCKET_LINE_LENGTH]; a rocket
     * clears along the line that made it. Plain matches make nothing.
     */
    fun specialFor(group: MatchGroup): Special {
        val longest = group.longestRun
        return when {
            longest.length >= GameConfig.RAINBOW_LINE_LENGTH -> Special.RAINBOW
            group.isCrossing -> Special.BOMB
            longest.length >= GameConfig.ROCKET_LINE_LENGTH ->
                if (longest.isHorizontal) Special.ROCKET_H else Special.ROCKET_V
            else -> Special.NONE
        }
    }

    /**
     * Where [group]'s special goes: the swapped cell when the group contains one ([swappedCells],
     * only for the player's own swap), otherwise the group's centre. A chained cell keeps its
     * piece, so it is skipped in favour of the next cell of the group.
     */
    fun creationFor(group: MatchGroup, board: MutableBoard, swappedCells: Set<Position>): SpecialCreation? {
        val special = specialFor(group)
        if (special == Special.NONE) return null
        val candidates = group.positions.filter { it in swappedCells } + centerOf(group) + group.positions
        val position = candidates.firstOrNull { !board.isChained(it) } ?: return null
        return SpecialCreation(special, group.type, position)
    }

    /** The crossing cell of an L, T or cross shape, otherwise the middle of the longest line. */
    fun centerOf(group: MatchGroup): Position {
        if (group.isCrossing) {
            val horizontal = group.runs.filter { it.isHorizontal }.flatMap { it.positions }.toSet()
            val vertical = group.runs.filter { !it.isHorizontal }.flatMap { it.positions }.toSet()
            return group.positions.first { it in horizontal && it in vertical }
        }
        val longest = group.longestRun
        return longest.positions[(longest.length - 1) / 2]
    }
}
