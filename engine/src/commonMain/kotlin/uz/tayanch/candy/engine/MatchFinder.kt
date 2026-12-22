package uz.tayanch.candy.engine

/**
 * A group of equal pieces cleared together. Straight lines of at least
 * [GameConfig.MATCH_LENGTH] that share a cell (L, T and cross shapes) form one group, and a
 * piece in two lines is listed once. [pieces] are in row-major order.
 */
data class Match(val type: PieceType, val pieces: List<PlacedPiece>)

/** One straight line of equal pieces, ordered left to right or top to bottom. */
internal class Run(val positions: List<Position>, val isHorizontal: Boolean) {
    val length: Int get() = positions.size
}

/** A match together with the straight lines it is made of; the lines decide which special it creates. */
internal class MatchGroup(val type: PieceType, val pieces: List<PlacedPiece>, val runs: List<Run>) {
    val positions: List<Position> get() = pieces.map { it.position }

    val longestRun: Run get() = runs.maxBy { it.length }

    /** Lines in both directions share a cell: an L, T or cross shape. */
    val isCrossing: Boolean get() = runs.any { it.isHorizontal } && runs.any { !it.isHorizontal }

    fun toMatch(): Match = Match(type, pieces)
}

internal object MatchFinder {

    /** All matches on the board, ordered by their first cell in row-major order. Rainbows never match. */
    fun findMatches(board: MutableBoard): List<MatchGroup> {
        val runs = findRuns(board)
        if (runs.isEmpty()) return emptyList()

        val parent = IntArray(runs.size) { it }
        fun root(index: Int): Int {
            var current = index
            while (parent[current] != current) current = parent[current]
            return current
        }

        val ownerOfCell = HashMap<Position, Int>()
        runs.forEachIndexed { runIndex, run ->
            for (position in run.positions) {
                val owner = ownerOfCell.getOrPut(position) { runIndex }
                if (owner != runIndex) parent[root(runIndex)] = root(owner)
            }
        }

        return runs.indices
            .groupBy(::root)
            .values
            .map { runIndices -> toGroup(board, runIndices.map { runs[it] }) }
            .sortedWith(compareBy(RowMajor) { it.pieces.first().position })
    }

    /** True when [position] is part of a straight line of at least [GameConfig.MATCH_LENGTH]. */
    fun hasMatchAt(board: MutableBoard, position: Position): Boolean {
        val type = board[position]?.matchType ?: return false
        return lineLength(board, position, type, isHorizontal = true) >= GameConfig.MATCH_LENGTH ||
            lineLength(board, position, type, isHorizontal = false) >= GameConfig.MATCH_LENGTH
    }

    /** Length of the line of [type] through [position], counting [position] itself as [type]. */
    fun lineLength(board: MutableBoard, position: Position, type: PieceType, isHorizontal: Boolean): Int {
        val rowStep = if (isHorizontal) 0 else 1
        val columnStep = if (isHorizontal) 1 else 0
        return 1 +
            countSame(board, position, type, -rowStep, -columnStep) +
            countSame(board, position, type, rowStep, columnStep)
    }

    private fun countSame(
        board: MutableBoard,
        start: Position,
        type: PieceType,
        rowStep: Int,
        columnStep: Int,
    ): Int {
        var count = 0
        var row = start.row + rowStep
        var column = start.column + columnStep
        while (board.contains(row, column) && board[row, column]?.matchType == type) {
            count++
            row += rowStep
            column += columnStep
        }
        return count
    }

    private fun findRuns(board: MutableBoard): List<Run> = buildList {
        for (row in 0 until board.rows) {
            addRunsInLine(board, length = board.columns, isHorizontal = true) { index -> Position(row, index) }
        }
        for (column in 0 until board.columns) {
            addRunsInLine(board, length = board.rows, isHorizontal = false) { index -> Position(index, column) }
        }
    }

    private inline fun MutableList<Run>.addRunsInLine(
        board: MutableBoard,
        length: Int,
        isHorizontal: Boolean,
        positionAt: (Int) -> Position,
    ) {
        var start = 0
        while (start < length) {
            val type = board[positionAt(start)]?.matchType
            var end = start + 1
            while (end < length && type != null && board[positionAt(end)]?.matchType == type) end++
            if (type != null && end - start >= GameConfig.MATCH_LENGTH) {
                add(Run((start until end).map(positionAt), isHorizontal))
            }
            start = end
        }
    }

    private fun toGroup(board: MutableBoard, runs: List<Run>): MatchGroup {
        val ordered = runs.flatMap { it.positions }.distinct().sortedWith(RowMajor)
        val pieces = ordered.map { position ->
            PlacedPiece(checkNotNull(board[position]) { "matched cell $position is empty" }, position)
        }
        return MatchGroup(pieces.first().piece.type, pieces, runs)
    }
}
