package uz.tayanch.candy.engine

/**
 * Resolves one accepted swap, or the bonus rockets of a won level, on a working board.
 *
 * Each cascade runs in this order: clearing and chain explosions, then blocker damage, then
 * new specials, then falling and new pieces; new matches start the next cascade, until the
 * board is stable. Events that happen at the same moment are grouped into one [GameStep].
 * One instance is used for one move only.
 */
internal class MoveResolver(
    private val board: MutableBoard,
    private val colors: List<PieceType>,
    private val random: SeededRandom,
    private val ids: PieceIdGenerator,
    private val tracker: ProgressTracker,
) {
    private val recordedSteps = mutableListOf<GameStep>()
    private val currentStep = mutableListOf<GameEvent>()
    private var firstCascadeOnly = false

    val steps: List<GameStep> get() = recordedSteps

    /**
     * [first] holds the piece the player drags onto [second]; the swap is known to be valid.
     * With [firstCascadeOnly] the move stops before anything falls: only what the player can
     * foresee is resolved, because new pieces are random.
     */
    fun resolveSwap(first: Position, second: Position, firstCascadeOnly: Boolean = false) {
        this.firstCascadeOnly = firstCascadeOnly
        val dragged = PlacedPiece(checkNotNull(board[first]), first)
        val other = PlacedPiece(checkNotNull(board[second]), second)
        addStep(GameEvent.Swapped(dragged, other))
        board.swap(first, second)

        val moved = PlacedPiece(dragged.piece, second)
        val partner = PlacedPiece(other.piece, first)
        if (MoveFinder.isCombination(moved.piece, partner.piece)) {
            val round = Round(GameConfig.FIRST_CASCADE)
            combine(round, moved, partner)
            finishRound(round, creations = emptyList())
            if (!firstCascadeOnly) resolveCascades(GameConfig.FIRST_CASCADE + 1, swappedCells = emptySet())
        } else {
            resolveCascades(GameConfig.FIRST_CASCADE, swappedCells = setOf(first, second))
        }
    }

    /**
     * The hammer booster: [position] is hit the way an explosion hits it, so a piece is removed
     * (a special goes off), a crate loses a layer and a chain breaks. Then the board settles.
     */
    fun resolveHammer(position: Position) {
        val round = Round(GameConfig.FIRST_CASCADE)
        val cleared = listOfNotNull(hit(round, position))
        currentStep += GameEvent.HammerUsed(position, cleared)
        addScore(GameConfig.piecePoints(cleared.size, round.cascade), position)
        endStep()
        finishRound(round, creations = emptyList())
        resolveCascades(GameConfig.FIRST_CASCADE + 1, swappedCells = emptySet())
    }

    /**
     * Win bonus: [count] random plain pieces become rockets and go off, then the board settles.
     * Each rocket earns its creation bonus on top of the pieces it clears.
     */
    fun fireWinRockets(count: Int) {
        val candidates = board.cellsWhere { row, column ->
            board[row, column]?.isSpecial == false && !board.isChained(row, column)
        }.toMutableList()
        random.shuffle(candidates)
        val chosen = candidates.take(count).sortedWith(RowMajor)
        if (chosen.isEmpty()) return

        val round = Round(GameConfig.FIRST_CASCADE)
        for (position in chosen) {
            val special = WIN_ROCKETS[random.nextInt(WIN_ROCKETS.size)]
            val rocket = checkNotNull(board[position]).copy(special = special)
            board[position] = rocket
            val placed = PlacedPiece(rocket, position)
            currentStep += GameEvent.SpecialCreated(round.cascade, placed)
            addScore(GameConfig.creationBonus(special), position)
            round.queue(placed)
        }
        endStep()
        finishRound(round, creations = emptyList())
        resolveCascades(GameConfig.FIRST_CASCADE + 1, swappedCells = emptySet())
    }

    /** Records [event] as a step of its own. */
    fun addStep(event: GameEvent) {
        currentStep += event
        endStep()
    }

    private fun resolveCascades(firstCascade: Int, swappedCells: Set<Position>) {
        var cascade = firstCascade
        var preferredCells = swappedCells
        while (true) {
            val groups = MatchFinder.findMatches(board)
            if (groups.isEmpty()) return
            val round = Round(cascade)
            // Decided before clearing: the shape of each match picks the special and its cell.
            val creations = groups.mapNotNull { SpecialRules.creationFor(it, board, preferredCells) }
            clearMatches(round, groups)
            finishRound(round, creations)
            if (firstCascadeOnly) return
            preferredCells = emptySet()
            cascade++
        }
    }

    private fun clearMatches(round: Round, groups: List<MatchGroup>) {
        val cleared = mutableListOf<PlacedPiece>()
        val points = IntArray(groups.size)
        groups.forEachIndexed { index, group ->
            val removed = group.positions.mapNotNull { hit(round, it) }
            cleared += removed
            points[index] = GameConfig.piecePoints(removed.size, round.cascade)
            hitNeighbouringCrates(round, group)
        }
        currentStep += GameEvent.Matched(round.cascade, groups.map { it.toMatch() }, cleared)
        groups.forEachIndexed { index, group -> addScore(points[index], SpecialRules.centerOf(group)) }
        endStep()
    }

    /** A match damages the crates right next to it. */
    private fun hitNeighbouringCrates(round: Round, group: MatchGroup) {
        for (position in group.positions) {
            for (direction in ROW_STEPS.indices) {
                val row = position.row + ROW_STEPS[direction]
                val column = position.column + COLUMN_STEPS[direction]
                if (board.contains(row, column) && board.crateAt(row, column) > 0) {
                    round.crateHits += Position(row, column)
                }
            }
        }
    }

    private fun combine(round: Round, moved: PlacedPiece, partner: PlacedPiece) {
        val movedSpecial = moved.piece.special
        val partnerSpecial = partner.piece.special
        val center = moved.position
        val area: List<Position>
        val consumed: List<PlacedPiece>
        when {
            movedSpecial == Special.RAINBOW && partnerSpecial == Special.RAINBOW -> {
                area = SpecialEffects.allCells(board)
                consumed = listOf(moved, partner)
            }
            movedSpecial == Special.RAINBOW || partnerSpecial == Special.RAINBOW -> {
                val rainbow = if (movedSpecial == Special.RAINBOW) moved else partner
                val other = if (movedSpecial == Special.RAINBOW) partner else moved
                val color = other.piece.type
                // Every piece of the partner's colour becomes a special like the partner and goes off.
                if (other.piece.isSpecial) convertColor(round, color, other.piece.special)
                area = SpecialEffects.cellsOfType(board, color)
                consumed = listOf(rainbow)
            }
            movedSpecial == Special.BOMB && partnerSpecial == Special.BOMB -> {
                area = SpecialEffects.square(board, center, GameConfig.BOMB_PAIR_RADIUS)
                consumed = listOf(moved, partner)
            }
            movedSpecial == Special.BOMB || partnerSpecial == Special.BOMB -> {
                area = SpecialEffects.cross(board, center, GameConfig.ROCKET_BOMB_HALF_WIDTH)
                consumed = listOf(moved, partner)
            }
            else -> {
                area = SpecialEffects.cross(board, center, GameConfig.ROCKET_PAIR_HALF_WIDTH)
                consumed = listOf(moved, partner)
            }
        }

        val cleared = mutableListOf<PlacedPiece>()
        // Pieces used up by the combination are removed without going off a second time.
        consumed.forEach { piece -> hit(round, piece.position, goesOff = false)?.let(cleared::add) }
        area.forEach { position -> hit(round, position)?.let(cleared::add) }
        currentStep += GameEvent.SpecialActivated(round.cascade, moved, partner, cleared)
        addScore(GameConfig.piecePoints(cleared.size, round.cascade), center)
        endStep()
    }

    private fun convertColor(round: Round, color: PieceType, special: Special) {
        for (position in SpecialEffects.cellsOfType(board, color)) {
            val piece = checkNotNull(board[position])
            if (piece.isSpecial || board.isChained(position)) continue
            val converted = piece.copy(special = special)
            board[position] = converted
            currentStep += GameEvent.SpecialCreated(round.cascade, PlacedPiece(converted, position))
        }
        endStep()
    }

    private fun finishRound(round: Round, creations: List<SpecialCreation>) {
        goOff(round)
        damageBlockers(round)
        placeSpecials(round, creations)
        if (!firstCascadeOnly) dropAndRefill()
    }

    /** Sets off waiting specials wave by wave; specials a wave removes go off in the next one. */
    private fun goOff(round: Round) {
        while (round.pending.isNotEmpty()) {
            val wave = round.pending.toList()
            round.pending.clear()
            wave.forEach { activate(round, it) }
            endStep()
        }
    }

    private fun activate(round: Round, special: PlacedPiece) {
        val cleared = mutableListOf<PlacedPiece>()
        // Bonus rockets are still on the board when they go off; other specials were removed already.
        if (board[special.position]?.id == special.piece.id) {
            hit(round, special.position, goesOff = false)?.let(cleared::add)
        }
        SpecialEffects.activationArea(board, special.piece.special, special.position)
            .forEach { position -> hit(round, position)?.let(cleared::add) }
        currentStep += GameEvent.SpecialActivated(round.cascade, special, partner = null, cleared = cleared)
        addScore(GameConfig.piecePoints(cleared.size, round.cascade), special.position)
    }

    /**
     * Hits one cell. A crate or a chain takes the hit for the cell (damage is applied later,
     * once per cascade); otherwise the piece is removed, counted for goals and, if it is a
     * special and [goesOff], queued for the next wave.
     */
    private fun hit(round: Round, position: Position, goesOff: Boolean = true): PlacedPiece? {
        if (board.isHole(position)) return null
        if (board.crateAt(position) > 0) {
            round.crateHits += position
            return null
        }
        val piece = board[position] ?: return null
        if (board.isChained(position)) {
            round.chainHits += position
            return null
        }
        board[position] = null
        round.removedCells += position
        piece.matchType?.let(tracker::collected)
        val placed = PlacedPiece(piece, position)
        if (piece.isSpecial && goesOff) round.queue(placed)
        return placed
    }

    private fun damageBlockers(round: Round) {
        for (position in round.crateHits.sortedWith(RowMajor)) {
            val layersLeft = board.crateAt(position) - 1
            board.setCrate(position, layersLeft)
            currentStep += GameEvent.BlockerHit(position, Blocker.CRATE, layersLeft)
            if (layersLeft == 0) tracker.crateBroken()
        }
        for (position in round.chainHits.sortedWith(RowMajor)) {
            board.setChained(position, chained = false)
            currentStep += GameEvent.BlockerHit(position, Blocker.CHAIN, layersLeft = 0)
        }
        // Ice is damaged when the piece standing on it is removed.
        for (position in round.removedCells.sortedWith(RowMajor)) {
            val layers = board.iceAt(position)
            if (layers == 0) continue
            board.setIce(position, layers - 1)
            currentStep += GameEvent.BlockerHit(position, Blocker.ICE, layers - 1)
            if (layers == 1) tracker.iceCleared()
        }
        endStep()
    }

    private fun placeSpecials(round: Round, creations: List<SpecialCreation>) {
        for (creation in creations) {
            check(board[creation.position] == null) { "cell ${creation.position} for a new special is occupied" }
            val piece = Piece(ids.nextId(), creation.type, creation.special)
            board[creation.position] = piece
            currentStep += GameEvent.SpecialCreated(round.cascade, PlacedPiece(piece, creation.position))
            addScore(GameConfig.creationBonus(creation.special), creation.position)
        }
        endStep()
    }

    private fun dropAndRefill() {
        val result = Gravity.settle(board, colors, random, ids)
        if (result.falls.isNotEmpty()) currentStep += GameEvent.Fell(result.falls)
        if (result.spawns.isNotEmpty()) currentStep += GameEvent.Spawned(result.spawns)
        endStep()
    }

    private fun addScore(points: Int, position: Position) {
        if (points == 0) return
        tracker.addPoints(points)
        currentStep += GameEvent.ScoreAdded(points, tracker.score, position)
    }

    private fun endStep() {
        currentStep += tracker.drainChanges()
        if (currentStep.isEmpty()) return
        recordedSteps += GameStep(currentStep.toList())
        currentStep.clear()
    }

    private companion object {
        val WIN_ROCKETS = listOf(Special.ROCKET_H, Special.ROCKET_V)

        /** Up, down, left, right. */
        val ROW_STEPS = intArrayOf(-1, 1, 0, 0)
        val COLUMN_STEPS = intArrayOf(0, 0, -1, 1)
    }
}

/** Damage collected while one cascade is cleared; blockers take it all at once afterwards. */
private class Round(val cascade: Int) {
    val removedCells = mutableSetOf<Position>()
    val chainHits = mutableSetOf<Position>()
    val crateHits = mutableSetOf<Position>()

    /** Specials removed in the current wave, waiting to go off in the next one. */
    val pending = ArrayDeque<PlacedPiece>()
    private val queuedIds = mutableSetOf<Int>()

    /** Queues [special] unless it already went off or is waiting: every special goes off once. */
    fun queue(special: PlacedPiece) {
        if (queuedIds.add(special.piece.id)) pending.addLast(special)
    }
}
