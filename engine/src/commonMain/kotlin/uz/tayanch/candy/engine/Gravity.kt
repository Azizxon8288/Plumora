package uz.tayanch.candy.engine

internal class FallResult(val falls: List<PieceFall>, val spawns: List<PieceFall>)

/**
 * Lets pieces fall and new ones enter, one cell per tick, until nothing can move.
 *
 * Every tick moves pieces from the bottom row up, so a whole column falls together.
 * A piece falls straight down when the cell below is free. Otherwise it slides diagonally
 * down (left side first), but only into a cell that nothing can reach from straight above:
 * that is how cells below holes, crates and chained pieces are filled. New pieces appear in
 * the empty cells of the top row. [LevelValidator] makes sure this fills every cell.
 */
internal object Gravity {

    fun settle(
        board: MutableBoard,
        colors: List<PieceType>,
        random: SeededRandom,
        ids: PieceIdGenerator,
    ): FallResult {
        val records = LinkedHashMap<Int, FallRecord>()
        var tick = 0
        do {
            tick++
            val moved = moveOneCell(board, records, tick)
            val spawned = spawnNewPieces(board, records, tick, colors, random, ids)
        } while (moved || spawned)
        val (spawns, falls) = records.values.partition { it.isSpawn }
        return FallResult(falls.map { it.toFall() }, spawns.map { it.toFall() })
    }

    private fun moveOneCell(board: MutableBoard, records: MutableMap<Int, FallRecord>, tick: Int): Boolean {
        var moved = false
        // The bottom row cannot fall any further.
        for (row in board.rows - 2 downTo 0) {
            for (column in 0 until board.columns) {
                val piece = board[row, column] ?: continue
                if (board.isChained(row, column)) continue
                val target = fallTarget(board, row, column) ?: continue
                board[target] = piece
                board[row, column] = null
                records.getOrPut(piece.id) {
                    FallRecord(piece, startTick = tick - 1, isSpawn = false, start = Position(row, column))
                }.moveTo(target, tick)
                moved = true
            }
        }
        return moved
    }

    private fun spawnNewPieces(
        board: MutableBoard,
        records: MutableMap<Int, FallRecord>,
        tick: Int,
        colors: List<PieceType>,
        random: SeededRandom,
        ids: PieceIdGenerator,
    ): Boolean {
        var spawned = false
        for (column in 0 until board.columns) {
            if (!board.canHoldPiece(TOP_ROW, column) || board[TOP_ROW, column] != null) continue
            val piece = Piece(ids.nextId(), colors[random.nextInt(colors.size)])
            board[TOP_ROW, column] = piece
            val record = FallRecord(piece, startTick = tick - 1, isSpawn = true, start = Position(TOP_ROW - 1, column))
            record.moveTo(Position(TOP_ROW, column), tick)
            records[piece.id] = record
            spawned = true
        }
        return spawned
    }

    private fun fallTarget(board: MutableBoard, row: Int, column: Int): Position? {
        val below = row + 1
        if (board.canHoldPiece(below, column) && board[below, column] == null) return Position(below, column)
        for (side in DIAGONAL_SIDES) {
            val target = column + side
            if (!board.contains(below, target)) continue
            if (!board.canHoldPiece(below, target) || board[below, target] != null) continue
            if (hasSupplyFromAbove(board, below, target)) continue
            return Position(below, target)
        }
        return null
    }

    /**
     * True when a piece will reach the cell from straight above: there is a movable piece
     * higher up in the same column, or the column is open up to the top row, where new pieces
     * enter. A hole, crate or chained piece in between cuts the supply.
     */
    private fun hasSupplyFromAbove(board: MutableBoard, row: Int, column: Int): Boolean {
        var above = row - 1
        while (above >= TOP_ROW) {
            if (board.blocksFall(above, column)) return false
            if (board[above, column] != null) return true
            above--
        }
        return true
    }

    /** The cells one piece passes through, one entry per tick from [startTick]. */
    private class FallRecord(val piece: Piece, val startTick: Int, val isSpawn: Boolean, start: Position) {
        private val path = mutableListOf(start)

        fun moveTo(target: Position, tick: Int) {
            // The piece stood still since its last move: repeat its cell for those ticks.
            while (startTick + path.size < tick) path += path.last()
            path += target
        }

        fun toFall(): PieceFall = PieceFall(piece, startTick, path.toList())
    }

    private const val TOP_ROW = 0
    private val DIAGONAL_SIDES = intArrayOf(-1, 1)
}
