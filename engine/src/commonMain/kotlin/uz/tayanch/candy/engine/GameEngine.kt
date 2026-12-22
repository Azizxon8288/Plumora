package uz.tayanch.candy.engine

/**
 * Pure game logic for one [level]. Every call computes its full result immediately and returns
 * a new immutable state plus the steps that led to it; nothing here waits, animates or reads
 * the clock. Randomness comes only from the seed given to [newGame], carried in [GameState].
 */
class GameEngine(val level: Level) {

    /** A fresh game: a playable starting board and the level's full move budget. */
    fun newGame(seed: Long): GameState {
        val random = SeededRandom(seed)
        val ids = PieceIdGenerator(FIRST_PIECE_ID)
        val board = BoardGenerator.generate(level, random, ids)
        return GameState(board.toBoard(), LevelProgress.initial(level), random.state, ids.next)
    }

    /**
     * The player drags the piece at [first] onto [second]. A swap that neither matches nor
     * combines specials is rejected: the state stays the same and no move is spent.
     * After the last move, or when all goals are complete, the level ends.
     */
    fun swap(state: GameState, first: Position, second: Position): MoveResult {
        requireMatchingBoard(state.board)
        val board = state.board.toMutable()
        rejectionReason(state, board, first, second)?.let { reason ->
            return MoveResult(state, listOf(GameStep(listOf(GameEvent.SwapRejected(first, second, reason)))))
        }

        return resolve(state, board, movesSpent = 1) { resolveSwap(first, second) }
    }

    /**
     * Whether the hammer booster can hit [position] now: the level is in progress and the cell
     * holds a piece or a crate.
     */
    fun canUseHammer(state: GameState, position: Position): Boolean {
        requireMatchingBoard(state.board)
        val board = state.board
        return state.progress.status == LevelStatus.IN_PROGRESS &&
            board.contains(position) &&
            !board.isHole(position) &&
            (board[position] != null || board.crateAt(position) > 0)
    }

    /**
     * Hammer booster: hits the one cell at [position] (see [canUseHammer]) and lets the board
     * settle. It spends no move and can win the level.
     */
    fun useHammer(state: GameState, position: Position): MoveResult {
        require(canUseHammer(state, position)) { "the hammer cannot hit $position now" }
        return resolve(state, state.board.toMutable(), movesSpent = 0) { resolveHammer(position) }
    }

    /**
     * Shuffle booster: rearranges the movable pieces into a board with no match and at least
     * one move, like the automatic shuffle. It spends no move.
     */
    fun shuffle(state: GameState): MoveResult {
        requireInProgress(state)
        val board = state.board.toMutable()
        val random = SeededRandom(state.randomState)
        val ids = PieceIdGenerator(state.nextPieceId)
        // Rearranging a board that already has a move practically always works; if it ever
        // does not, the board stays as it was, which is still playable.
        val shuffled = Shuffler.reshuffle(board, level.colors, random, ids)
            ?: GameEvent.Shuffled(moves = emptyList(), removed = emptyList(), added = emptyList())
        val after = GameState(board.toBoard(), state.progress, random.state, ids.next)
        return MoveResult(after, listOf(GameStep(listOf(shuffled))))
    }

    /** Extra-moves booster: [count] more moves for the level in progress. */
    fun addMoves(state: GameState, count: Int): MoveResult {
        requireInProgress(state)
        require(count > 0) { "a booster must add at least one move, was $count" }
        val movesLeft = state.progress.movesLeft + count
        val after = state.copy(progress = state.progress.copy(movesLeft = movesLeft))
        return MoveResult(after, listOf(GameStep(listOf(GameEvent.MovesAdded(count, movesLeft)))))
    }

    /**
     * A second chance (a rewarded ad in the app): a level lost because its moves ran out goes
     * on with [count] more moves. The last move skipped the search for a possible move, so a
     * board without one is shuffled now, as after any move; if even that fails, the level
     * stays lost, with no move left on the board.
     */
    fun continueAfterOutOfMoves(state: GameState, count: Int): MoveResult {
        requireMatchingBoard(state.board)
        require(state.progress.status == LevelStatus.LOST && state.progress.movesLeft == 0) {
            "only a level lost because its moves ran out can go on"
        }
        require(count > 0) { "a second chance must add at least one move, was $count" }
        val board = state.board.toMutable()
        val random = SeededRandom(state.randomState)
        val ids = PieceIdGenerator(state.nextPieceId)
        val steps = mutableListOf(GameStep(listOf(GameEvent.MovesAdded(count, count))))
        val status = if (MoveFinder.findValidMove(board) != null) {
            LevelStatus.IN_PROGRESS
        } else {
            val shuffle = Shuffler.reshuffle(board, level.colors, random, ids)
            steps += GameStep(listOf(shuffle ?: GameEvent.Lost(LossReason.NO_MOVES_LEFT)))
            if (shuffle != null) LevelStatus.IN_PROGRESS else LevelStatus.LOST
        }
        val progress = state.progress.copy(movesLeft = count, status = status)
        return MoveResult(GameState(board.toBoard(), progress, random.state, ids.next), steps)
    }

    /**
     * Runs [action] on [board], then ends the move: [movesSpent] moves are taken, and the level
     * is won, lost, or shuffled when no move is left.
     */
    private inline fun resolve(
        state: GameState,
        board: MutableBoard,
        movesSpent: Int,
        action: MoveResolver.() -> Unit,
    ): MoveResult {
        val random = SeededRandom(state.randomState)
        val ids = PieceIdGenerator(state.nextPieceId)
        val tracker = ProgressTracker(state.progress)
        val resolver = MoveResolver(board, level.colors, random, ids, tracker)
        resolver.action()

        var movesLeft = state.progress.movesLeft - movesSpent
        var stars = 0
        // A win counts first, even on the last move.
        val status = when {
            tracker.allGoalsComplete -> {
                resolver.fireWinRockets(movesLeft)
                movesLeft = 0
                stars = maxOf(GameConfig.MIN_STARS_ON_WIN, level.starScores.starsFor(tracker.score))
                resolver.addStep(GameEvent.Won(stars, tracker.score))
                LevelStatus.WON
            }
            movesLeft == 0 -> {
                resolver.addStep(GameEvent.Lost(LossReason.OUT_OF_MOVES))
                LevelStatus.LOST
            }
            MoveFinder.findValidMove(board) != null -> LevelStatus.IN_PROGRESS
            else -> {
                val shuffle = Shuffler.reshuffle(board, level.colors, random, ids)
                if (shuffle != null) {
                    resolver.addStep(shuffle)
                    LevelStatus.IN_PROGRESS
                } else {
                    resolver.addStep(GameEvent.Lost(LossReason.NO_MOVES_LEFT))
                    LevelStatus.LOST
                }
            }
        }

        val progress = LevelProgress(tracker.score, movesLeft, tracker.goalStates(), status, stars)
        return MoveResult(GameState(board.toBoard(), progress, random.state, ids.next), resolver.steps)
    }

    /** Every swap the player can make now, in row-major order; empty when the level is over. */
    fun validMoves(state: GameState): List<Swap> {
        requireMatchingBoard(state.board)
        if (state.progress.status != LevelStatus.IN_PROGRESS) return emptyList()
        return MoveFinder.validSwaps(state.board.toMutable())
    }

    /**
     * The best move, or `null` when the level is over. Every valid swap is played on a copy of
     * the board up to the end of its first clear (matches, explosions, blockers, new specials);
     * what falls in afterwards is random, so it is not counted. The swap that advances the
     * colour, ice and crate goals most wins, then the one that scores most, then the first in
     * row-major order.
     */
    fun findHint(state: GameState): Swap? {
        requireMatchingBoard(state.board)
        if (state.progress.status != LevelStatus.IN_PROGRESS) return null
        val board = state.board.toMutable()
        var best: Swap? = null
        var bestGoalUnits = -1
        var bestPoints = -1
        for (swap in MoveFinder.validSwaps(board)) {
            val tracker = ProgressTracker(state.progress)
            MoveResolver(
                board.copy(),
                level.colors,
                SeededRandom(state.randomState),
                PieceIdGenerator(state.nextPieceId),
                tracker,
            ).resolveSwap(swap.first, swap.second, firstCascadeOnly = true)
            val goalUnits = tracker.goalUnitsGained()
            val points = tracker.score - state.progress.score
            if (goalUnits > bestGoalUnits || (goalUnits == bestGoalUnits && points > bestPoints)) {
                best = swap
                bestGoalUnits = goalUnits
                bestPoints = points
            }
        }
        return best
    }

    private fun rejectionReason(
        state: GameState,
        board: MutableBoard,
        first: Position,
        second: Position,
    ): RejectReason? = when {
        state.progress.status != LevelStatus.IN_PROGRESS -> RejectReason.LEVEL_FINISHED
        !board.contains(first) || !board.contains(second) -> RejectReason.OUT_OF_BOUNDS
        !first.isAdjacentTo(second) -> RejectReason.NOT_ADJACENT
        !board.isMovable(first) || !board.isMovable(second) -> RejectReason.NOT_MOVABLE
        !MoveFinder.isValidSwap(board, first, second) -> RejectReason.NO_MATCH
        else -> null
    }

    private fun requireInProgress(state: GameState) {
        requireMatchingBoard(state.board)
        require(state.progress.status == LevelStatus.IN_PROGRESS) { "the level is already over" }
    }

    private fun requireMatchingBoard(board: Board) {
        require(board.rows == level.rows && board.columns == level.columns) {
            "a ${board.rows}x${board.columns} board does not belong to a ${level.rows}x${level.columns} level"
        }
    }

    private companion object {
        const val FIRST_PIECE_ID = 0
    }
}
