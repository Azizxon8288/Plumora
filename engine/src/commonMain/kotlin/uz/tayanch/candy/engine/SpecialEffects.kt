package uz.tayanch.candy.engine

import kotlin.math.abs

/** Which cells specials and combinations clear. Every result is in row-major order. */
internal object SpecialEffects {

    /** Cells cleared when the [special] at [position] goes off on its own. */
    fun activationArea(board: MutableBoard, special: Special, position: Position): List<Position> = when (special) {
        Special.NONE -> emptyList()
        Special.ROCKET_H -> board.cellsWhere { row, _ -> row == position.row }
        Special.ROCKET_V -> board.cellsWhere { _, column -> column == position.column }
        Special.BOMB -> square(board, position, GameConfig.BOMB_RADIUS)
        // Set off by another special, a rainbow takes the colour the board holds most of.
        Special.RAINBOW -> mostCommonType(board)?.let { cellsOfType(board, it) }.orEmpty()
    }

    /** The colour with the most pieces on the board; ties go to the earlier kind. */
    fun mostCommonType(board: MutableBoard): PieceType? {
        val counts = IntArray(PieceType.entries.size)
        for (row in 0 until board.rows) {
            for (column in 0 until board.columns) {
                board[row, column]?.matchType?.let { counts[it.ordinal]++ }
            }
        }
        val best = counts.indices.maxBy { counts[it] }
        return if (counts[best] == 0) null else PieceType.entries[best]
    }

    fun cellsOfType(board: MutableBoard, type: PieceType): List<Position> =
        board.cellsWhere { row, column -> board[row, column]?.matchType == type }

    fun allCells(board: MutableBoard): List<Position> = board.cellsWhere { _, _ -> true }

    fun square(board: MutableBoard, center: Position, radius: Int): List<Position> =
        board.cellsWhere { row, column ->
            abs(row - center.row) <= radius && abs(column - center.column) <= radius
        }

    /** Rows and columns within [halfWidth] of [center]: a plus sign as wide as the board. */
    fun cross(board: MutableBoard, center: Position, halfWidth: Int): List<Position> =
        board.cellsWhere { row, column ->
            abs(row - center.row) <= halfWidth || abs(column - center.column) <= halfWidth
        }
}
