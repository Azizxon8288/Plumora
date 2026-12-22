package uz.tayanch.candy.engine

internal object MoveFinder {

    /** The first valid swap (row-major, right neighbour before lower neighbour), or `null`. */
    fun findValidMove(board: MutableBoard): Swap? {
        forEachNeighbourPair(board) { first, second ->
            if (isValidSwap(board, first, second)) return Swap(first, second)
        }
        return null
    }

    /** Every valid swap, in the same order as [findValidMove] looks for them. */
    fun validSwaps(board: MutableBoard): List<Swap> = buildList {
        forEachNeighbourPair(board) { first, second ->
            if (isValidSwap(board, first, second)) add(Swap(first, second))
        }
    }

    /**
     * Both cells hold movable pieces and the swap either combines specials (see
     * [isCombination]) or makes a match. The board is unchanged afterwards.
     */
    fun isValidSwap(board: MutableBoard, first: Position, second: Position): Boolean {
        if (!board.isMovable(first) || !board.isMovable(second)) return false
        return isCombination(checkNotNull(board[first]), checkNotNull(board[second])) ||
            createsMatch(board, first, second)
    }

    /** Two specials, or a rainbow with any piece, go off together when swapped. */
    fun isCombination(first: Piece, second: Piece): Boolean =
        first.special == Special.RAINBOW ||
            second.special == Special.RAINBOW ||
            (first.isSpecial && second.isSpecial)

    fun createsMatch(board: MutableBoard, first: Position, second: Position): Boolean {
        board.swap(first, second)
        val matched = MatchFinder.hasMatchAt(board, first) || MatchFinder.hasMatchAt(board, second)
        board.swap(first, second)
        return matched
    }

    private inline fun forEachNeighbourPair(board: MutableBoard, action: (Position, Position) -> Unit) {
        for (row in 0 until board.rows) {
            for (column in 0 until board.columns) {
                val here = Position(row, column)
                if (column + 1 < board.columns) action(here, Position(row, column + 1))
                if (row + 1 < board.rows) action(here, Position(row + 1, column))
            }
        }
    }
}
