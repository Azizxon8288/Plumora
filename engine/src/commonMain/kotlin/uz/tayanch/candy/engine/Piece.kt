package uz.tayanch.candy.engine

/** Special pieces. Long or crossing matches create them; they go off when cleared or combined. */
enum class Special {
    NONE,

    /** Clears its whole row. */
    ROCKET_H,

    /** Clears its whole column. */
    ROCKET_V,

    /** Clears the 3x3 square around it. */
    BOMB,

    /** Has no colour of its own: swapped with a piece, it takes every piece of that colour. */
    RAINBOW,
    ;

    val isRocket: Boolean get() = this == ROCKET_H || this == ROCKET_V
}

/**
 * One piece. [id] is unique for the whole game, so the UI can follow a piece through swaps,
 * falls and shuffles. A rainbow keeps the [type] of the line that made it, but has no colour
 * in play: it never matches and does not count for colour goals.
 */
data class Piece(val id: Int, val type: PieceType, val special: Special = Special.NONE) {

    val isSpecial: Boolean get() = special != Special.NONE

    /** The colour this piece matches with, or `null` for a rainbow. */
    internal val matchType: PieceType? get() = if (special == Special.RAINBOW) null else type
}

data class PlacedPiece(val piece: Piece, val position: Position)

/** Two adjacent cells; [first] holds the piece the player drags onto [second]. */
data class Swap(val first: Position, val second: Position)

/** A piece moving from one cell to another in a single step, as in a shuffle. */
data class PieceMove(val pieceId: Int, val from: Position, val to: Position)

/**
 * How one piece falls. [path] holds the cell the piece is in at each gravity tick, starting at
 * tick [startTick]; a repeated cell means the piece waits there. Each step move is straight
 * down or diagonally down. All falls and spawns of one step share the same tick clock.
 * A new piece starts one row above the board.
 */
data class PieceFall(val piece: Piece, val startTick: Int, val path: List<Position>) {
    val from: Position get() = path.first()
    val to: Position get() = path.last()
    val endTick: Int get() = startTick + path.lastIndex
}
