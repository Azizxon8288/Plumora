package uz.tayanch.candy.engine

import kotlin.math.abs

/**
 * A cell coordinate. Row 0 is the top row; gravity pulls pieces towards larger rows.
 * Row -1, above the board, is used only to describe where new pieces enter from.
 */
data class Position(val row: Int, val column: Int) {

    /** True when the two cells share an edge (diagonals are not adjacent). */
    fun isAdjacentTo(other: Position): Boolean =
        abs(row - other.row) + abs(column - other.column) == ADJACENT_DISTANCE

    private companion object {
        const val ADJACENT_DISTANCE = 1
    }
}

/** Top to bottom, then left to right: the order in which the engine lists cells. */
internal val RowMajor: Comparator<Position> = compareBy<Position>({ it.row }, { it.column })
