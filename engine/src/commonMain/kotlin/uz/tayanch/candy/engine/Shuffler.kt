package uz.tayanch.candy.engine

internal object Shuffler {

    /**
     * Makes a board without moves playable again: no ready-made match and at least one move.
     * First the movable pieces (specials included) are rearranged, up to
     * [GameConfig.SHUFFLE_ATTEMPTS] times. If no arrangement works, the plain movable pieces are
     * replaced by new ones, up to [GameConfig.REGENERATION_ATTEMPTS] times. Specials and chained
     * pieces are never removed, so no goal progress is lost.
     *
     * @return the event describing the change, or `null` (board unchanged) when nothing worked.
     */
    fun reshuffle(
        board: MutableBoard,
        colors: List<PieceType>,
        random: SeededRandom,
        ids: PieceIdGenerator,
    ): GameEvent.Shuffled? {
        val cells = board.cellsWhere { row, column -> board[row, column] != null && !board.isChained(row, column) }
        val original = cells.map { checkNotNull(board[it]) }
        rearrange(board, cells, original, random)?.let { return it }
        restore(board, cells, original)
        regenerate(board, cells, colors, random, ids)?.let { return it }
        restore(board, cells, original)
        return null
    }

    private fun rearrange(
        board: MutableBoard,
        cells: List<Position>,
        original: List<Piece>,
        random: SeededRandom,
    ): GameEvent.Shuffled? {
        val order = original.toMutableList()
        repeat(GameConfig.SHUFFLE_ATTEMPTS) {
            random.shuffle(order)
            restore(board, cells, order)
            if (BoardGenerator.isPlayable(board)) {
                val startOf = original.indices.associate { original[it].id to cells[it] }
                val moves = cells.indices.mapNotNull { index ->
                    val piece = order[index]
                    val start = startOf.getValue(piece.id)
                    if (start == cells[index]) null else PieceMove(piece.id, start, cells[index])
                }
                return GameEvent.Shuffled(moves, removed = emptyList(), added = emptyList())
            }
        }
        return null
    }

    private fun regenerate(
        board: MutableBoard,
        cells: List<Position>,
        colors: List<PieceType>,
        random: SeededRandom,
        ids: PieceIdGenerator,
    ): GameEvent.Shuffled? {
        val renewable = cells.filter { !checkNotNull(board[it]).isSpecial }
        val removed = renewable.map { PlacedPiece(checkNotNull(board[it]), it) }
        repeat(GameConfig.REGENERATION_ATTEMPTS) {
            renewable.forEach { board[it] = null }
            BoardGenerator.fill(board, renewable, colors, random, ids)
            if (BoardGenerator.isPlayable(board)) {
                val added = renewable.map { PlacedPiece(checkNotNull(board[it]), it) }
                return GameEvent.Shuffled(moves = emptyList(), removed = removed, added = added)
            }
        }
        return null
    }

    private fun restore(board: MutableBoard, cells: List<Position>, pieces: List<Piece>) {
        cells.forEachIndexed { index, cell -> board[cell] = pieces[index] }
    }
}
