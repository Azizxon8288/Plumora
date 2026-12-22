package uz.tayanch.candy.engine

/**
 * Immutable snapshot of the board, stored row by row.
 *
 * Besides its piece, a cell can be a hole (never playable), hold a crate (which fills the cell
 * instead of a piece), have ice under its piece, or chain its piece in place. Boards handed
 * out by [GameEngine] have a piece in every cell that can hold one.
 * The accessors do not allocate, so the renderer can call them every frame.
 */
class Board internal constructor(
    val rows: Int,
    val columns: Int,
    private val pieces: Array<Piece?>,
    private val holes: BooleanArray,
    private val ice: IntArray,
    private val crates: IntArray,
    private val chains: BooleanArray,
) {
    init {
        val cellCount = rows * columns
        require(
            pieces.size == cellCount && holes.size == cellCount && ice.size == cellCount &&
                crates.size == cellCount && chains.size == cellCount,
        ) { "every layer of a ${rows}x$columns board must have $cellCount cells" }
    }

    fun contains(row: Int, column: Int): Boolean = row in 0 until rows && column in 0 until columns

    fun contains(position: Position): Boolean = contains(position.row, position.column)

    operator fun get(row: Int, column: Int): Piece? = pieces[index(row, column)]

    operator fun get(position: Position): Piece? = get(position.row, position.column)

    fun isHole(row: Int, column: Int): Boolean = holes[index(row, column)]

    fun isHole(position: Position): Boolean = isHole(position.row, position.column)

    /** Ice layers under the piece, from 0 to [GameConfig.MAX_ICE_LAYERS]. */
    fun iceAt(row: Int, column: Int): Int = ice[index(row, column)]

    fun iceAt(position: Position): Int = iceAt(position.row, position.column)

    /** Crate layers left, from 0 to [GameConfig.MAX_CRATE_LAYERS]. A crate cell holds no piece. */
    fun crateAt(row: Int, column: Int): Int = crates[index(row, column)]

    fun crateAt(position: Position): Int = crateAt(position.row, position.column)

    /** A chained piece cannot be swapped and does not fall. */
    fun isChained(row: Int, column: Int): Boolean = chains[index(row, column)]

    fun isChained(position: Position): Boolean = isChained(position.row, position.column)

    internal fun toMutable(): MutableBoard =
        MutableBoard(rows, columns, pieces.copyOf(), holes.copyOf(), ice.copyOf(), crates.copyOf(), chains.copyOf())

    override fun equals(other: Any?): Boolean =
        other is Board &&
            rows == other.rows &&
            columns == other.columns &&
            pieces.contentEquals(other.pieces) &&
            holes.contentEquals(other.holes) &&
            ice.contentEquals(other.ice) &&
            crates.contentEquals(other.crates) &&
            chains.contentEquals(other.chains)

    override fun hashCode(): Int {
        var result = rows * HASH_MULTIPLIER + columns
        result = result * HASH_MULTIPLIER + pieces.contentHashCode()
        result = result * HASH_MULTIPLIER + holes.contentHashCode()
        result = result * HASH_MULTIPLIER + ice.contentHashCode()
        result = result * HASH_MULTIPLIER + crates.contentHashCode()
        return result * HASH_MULTIPLIER + chains.contentHashCode()
    }

    override fun toString(): String =
        (0 until rows).joinToString(separator = "\n", prefix = "Board(${rows}x$columns)\n") { row ->
            (0 until columns).joinToString(separator = " | ") { column -> describeCell(row, column) }
        }

    private fun describeCell(row: Int, column: Int): String = when {
        isHole(row, column) -> "hole"
        crateAt(row, column) > 0 -> "crate${crateAt(row, column)}"
        else -> buildString {
            val piece = this@Board[row, column]
            append(if (piece == null) "empty" else "${piece.type}#${piece.id}")
            if (piece != null && piece.isSpecial) append(" ${piece.special}")
            if (iceAt(row, column) > 0) append(" ice${iceAt(row, column)}")
            if (isChained(row, column)) append(" chained")
        }
    }

    private fun index(row: Int, column: Int): Int {
        require(contains(row, column)) { "cell ($row, $column) is outside a ${rows}x$columns board" }
        return row * columns + column
    }

    private companion object {
        const val HASH_MULTIPLIER = 31
    }
}

/** Working copy used by the engine while it resolves a move. Never leaves the engine. */
internal class MutableBoard(
    val rows: Int,
    val columns: Int,
    private val pieces: Array<Piece?>,
    private val holes: BooleanArray,
    private val ice: IntArray,
    private val crates: IntArray,
    private val chains: BooleanArray,
) {
    fun contains(row: Int, column: Int): Boolean = row in 0 until rows && column in 0 until columns

    fun contains(position: Position): Boolean = contains(position.row, position.column)

    operator fun get(row: Int, column: Int): Piece? = pieces[index(row, column)]

    operator fun get(position: Position): Piece? = get(position.row, position.column)

    operator fun set(row: Int, column: Int, piece: Piece?) {
        pieces[index(row, column)] = piece
    }

    operator fun set(position: Position, piece: Piece?) = set(position.row, position.column, piece)

    fun isHole(row: Int, column: Int): Boolean = holes[index(row, column)]

    fun isHole(position: Position): Boolean = isHole(position.row, position.column)

    fun setHole(position: Position, hole: Boolean) {
        holes[index(position.row, position.column)] = hole
    }

    fun iceAt(position: Position): Int = ice[index(position.row, position.column)]

    fun setIce(position: Position, layers: Int) {
        ice[index(position.row, position.column)] = layers
    }

    fun crateAt(row: Int, column: Int): Int = crates[index(row, column)]

    fun crateAt(position: Position): Int = crateAt(position.row, position.column)

    fun setCrate(position: Position, layers: Int) {
        crates[index(position.row, position.column)] = layers
    }

    fun isChained(row: Int, column: Int): Boolean = chains[index(row, column)]

    fun isChained(position: Position): Boolean = isChained(position.row, position.column)

    fun setChained(position: Position, chained: Boolean) {
        chains[index(position.row, position.column)] = chained
    }

    /** A piece may stand here: the cell is neither a hole nor a crate. */
    fun canHoldPiece(row: Int, column: Int): Boolean = !isHole(row, column) && crateAt(row, column) == 0

    /** Nothing falls through this cell: it is a hole, a crate or a chained piece. */
    fun blocksFall(row: Int, column: Int): Boolean =
        isHole(row, column) || crateAt(row, column) > 0 || isChained(row, column)

    /** The cell holds a piece the player can swap. */
    fun isMovable(position: Position): Boolean =
        contains(position) && this[position] != null && !isChained(position)

    fun swap(first: Position, second: Position) {
        val piece = this[first]
        this[first] = this[second]
        this[second] = piece
    }

    /** Cells for which [predicate] holds, in row-major order. */
    inline fun cellsWhere(predicate: (row: Int, column: Int) -> Boolean): List<Position> = buildList {
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                if (predicate(row, column)) add(Position(row, column))
            }
        }
    }

    fun copy(): MutableBoard =
        MutableBoard(rows, columns, pieces.copyOf(), holes.copyOf(), ice.copyOf(), crates.copyOf(), chains.copyOf())

    fun toBoard(): Board =
        Board(rows, columns, pieces.copyOf(), holes.copyOf(), ice.copyOf(), crates.copyOf(), chains.copyOf())

    override fun toString(): String = toBoard().toString()

    private fun index(row: Int, column: Int): Int {
        require(contains(row, column)) { "cell ($row, $column) is outside a ${rows}x$columns board" }
        return row * columns + column
    }

    companion object {
        fun empty(rows: Int, columns: Int): MutableBoard {
            val cellCount = rows * columns
            return MutableBoard(
                rows,
                columns,
                arrayOfNulls(cellCount),
                BooleanArray(cellCount),
                IntArray(cellCount),
                IntArray(cellCount),
                BooleanArray(cellCount),
            )
        }

        /** The level's cells and blockers, still without pieces. */
        fun forLevel(level: Level): MutableBoard = empty(level.rows, level.columns).apply {
            level.holes.forEach { setHole(it, hole = true) }
            level.ice.forEach { (position, layers) -> setIce(position, layers) }
            level.crates.forEach { (position, layers) -> setCrate(position, layers) }
            level.chains.forEach { setChained(it, chained = true) }
        }
    }
}
