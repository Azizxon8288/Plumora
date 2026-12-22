package uz.tayanch.candy.engine

internal object BoardGenerator {

    /**
     * A starting board for [level]: blockers as the level places them, a piece in every cell
     * that can hold one, no ready-made match and at least one valid move.
     *
     * @throws IllegalStateException when [GameConfig.GENERATION_ATTEMPTS] random boards all
     * lack a move; that is a level design error (too few free cells).
     */
    fun generate(level: Level, random: SeededRandom, ids: PieceIdGenerator): MutableBoard {
        repeat(GameConfig.GENERATION_ATTEMPTS) {
            val board = MutableBoard.forLevel(level)
            val cells = board.cellsWhere { row, column -> board.canHoldPiece(row, column) }
            fill(board, cells, level.colors, random, ids)
            if (isPlayable(board)) return board
        }
        error("no board with a valid move found for this level in ${GameConfig.GENERATION_ATTEMPTS} attempts")
    }

    /**
     * Puts a new random piece into each of [cells], in order, avoiding colours that would
     * complete a line with the pieces already on the board. When every colour would, any is
     * taken; callers check the result with [isPlayable].
     */
    fun fill(
        board: MutableBoard,
        cells: List<Position>,
        colors: List<PieceType>,
        random: SeededRandom,
        ids: PieceIdGenerator,
    ) {
        for (position in cells) {
            val allowed = colors.filterNot { completesLine(board, position, it) }.ifEmpty { colors }
            board[position] = Piece(ids.nextId(), allowed[random.nextInt(allowed.size)])
        }
    }

    /** No match is waiting on the board and the player has at least one move. */
    fun isPlayable(board: MutableBoard): Boolean =
        MatchFinder.findMatches(board).isEmpty() && MoveFinder.findValidMove(board) != null

    private fun completesLine(board: MutableBoard, position: Position, type: PieceType): Boolean =
        MatchFinder.lineLength(board, position, type, isHorizontal = true) >= GameConfig.MATCH_LENGTH ||
            MatchFinder.lineLength(board, position, type, isHorizontal = false) >= GameConfig.MATCH_LENGTH
}
