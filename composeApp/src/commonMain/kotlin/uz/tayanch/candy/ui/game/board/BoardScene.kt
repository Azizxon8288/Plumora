package uz.tayanch.candy.ui.game.board

import uz.tayanch.candy.engine.Blocker
import uz.tayanch.candy.engine.Board
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.GameStep
import uz.tayanch.candy.engine.PieceFall
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.PlacedPiece
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.RejectReason
import uz.tayanch.candy.engine.Special
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Visual reactions to a step; the scene reports them, [BoardEffects] draws them. */
interface SceneEffects {
    fun pieceCleared(type: PieceType, special: Special, row: Int, column: Int, delayMillis: Float)

    fun specialActivated(special: PlacedPiece, partner: PlacedPiece?, cleared: List<PlacedPiece>)

    fun blockerHit(blocker: Blocker, row: Int, column: Int, layersLeft: Int)

    fun scoreAdded(points: Int, row: Int, column: Int)

    fun hammerHit(row: Int, column: Int)
}

/** How a sprite changes during the step being played. */
internal enum class Motion { NONE, MOVE, NUDGE, VANISH, APPEAR, PULSE, FALL }

/**
 * One piece on screen. [cellRow] and [cellColumn] are where the piece stands once the current
 * step ends; [row] and [column] are where it is drawn now, in cells (fractions while moving).
 */
class PieceSprite internal constructor() {
    var isActive: Boolean = false
        internal set
    var pieceId: Int = NO_PIECE
        internal set
    var type: PieceType = PieceType.POMEGRANATE
        internal set
    var special: Special = Special.NONE
        internal set
    var cellRow: Int = 0
        internal set
    var cellColumn: Int = 0
        internal set
    var row: Float = 0f
        internal set
    var column: Float = 0f
        internal set
    var scale: Float = 1f
        internal set
    var alpha: Float = 1f
        internal set

    internal var motion = Motion.NONE
    internal var fromRow = 0f
    internal var fromColumn = 0f
    internal var toRow = 0f
    internal var toColumn = 0f
    internal var delayMillis = 0f
    internal var durationMillis = 0f
    internal var fall: PieceFall? = null

    internal companion object {
        const val NO_PIECE = -1
    }
}

/**
 * What the board shows, independent of Compose: the piece sprites and the blocker layers.
 *
 * A move is played step by step: [begin] reads the events of one [GameStep] and returns how
 * long they take, [advance] moves the sprites to a point in that time, and [end] puts every
 * sprite where the step leaves it. The scene never decides anything itself; it only follows
 * the events, so after the last step it must equal the engine's board ([matches]).
 * Sprites come from a fixed pool and frames do not allocate.
 */
class BoardScene(val rows: Int, val columns: Int) {

    /** Every sprite of the pool; only the active ones are on the board. */
    val sprites: Array<PieceSprite> = Array(rows * columns * SPRITES_PER_CELL) { PieceSprite() }

    private val byId = HashMap<Int, PieceSprite>()
    private val holes = BooleanArray(rows * columns)
    private val ice = IntArray(rows * columns)
    private val crates = IntArray(rows * columns)
    private val chains = BooleanArray(rows * columns)
    private val cellScratch = arrayOfNulls<PieceSprite>(rows * columns)

    fun contains(row: Int, column: Int): Boolean = row in 0 until rows && column in 0 until columns

    fun isHole(row: Int, column: Int): Boolean = holes[index(row, column)]

    fun iceAt(row: Int, column: Int): Int = ice[index(row, column)]

    fun crateAt(row: Int, column: Int): Int = crates[index(row, column)]

    fun isChained(row: Int, column: Int): Boolean = chains[index(row, column)]

    /** The piece standing in the cell once the current step ends, if any. */
    fun spriteAt(row: Int, column: Int): PieceSprite? {
        for (sprite in sprites) {
            if (sprite.isActive && sprite.motion != Motion.VANISH && sprite.cellRow == row && sprite.cellColumn == column) {
                return sprite
            }
        }
        return null
    }

    /** The player may pick up the piece in this cell. */
    fun isMovable(row: Int, column: Int): Boolean =
        contains(row, column) && !isChained(row, column) && crateAt(row, column) == 0 && spriteAt(row, column) != null

    /** Shows [board] as it is, without animation. */
    fun snapTo(board: Board) {
        require(board.rows == rows && board.columns == columns) { "the board does not fit this scene" }
        sprites.forEach { release(it) }
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val cell = index(row, column)
                holes[cell] = board.isHole(row, column)
                ice[cell] = board.iceAt(row, column)
                crates[cell] = board.crateAt(row, column)
                chains[cell] = board.isChained(row, column)
                val piece = board[row, column] ?: continue
                acquire(piece.id, piece.type, piece.special, row, column)
            }
        }
    }

    /** True when the scene shows exactly [board]: same pieces in the same cells, same blockers. */
    fun matches(board: Board): Boolean {
        if (board.rows != rows || board.columns != columns) return false
        cellScratch.fill(null)
        for (sprite in sprites) {
            if (!sprite.isActive) continue
            if (sprite.motion != Motion.NONE || !contains(sprite.cellRow, sprite.cellColumn)) return false
            val cell = index(sprite.cellRow, sprite.cellColumn)
            if (cellScratch[cell] != null) return false
            cellScratch[cell] = sprite
        }
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val cell = index(row, column)
                val sameLayers = holes[cell] == board.isHole(row, column) &&
                    ice[cell] == board.iceAt(row, column) &&
                    crates[cell] == board.crateAt(row, column) &&
                    chains[cell] == board.isChained(row, column)
                if (!sameLayers) return false
                val piece = board[row, column]
                val sprite = cellScratch[cell]
                if (piece == null || sprite == null) {
                    if (piece != null || sprite != null) return false
                } else if (sprite.pieceId != piece.id || sprite.type != piece.type || sprite.special != piece.special) {
                    return false
                }
            }
        }
        return true
    }

    /** Starts [step] and returns its length in milliseconds; 0 means it has nothing to animate. */
    fun begin(step: GameStep, effects: SceneEffects): Float {
        var duration = 0f
        for (event in step.events) duration = max(duration, beginEvent(event, effects))
        return duration
    }

    /** Moves every sprite to [elapsedMillis] after the start of the current step. */
    fun advance(elapsedMillis: Float) {
        for (sprite in sprites) {
            if (sprite.isActive && sprite.motion != Motion.NONE) animate(sprite, elapsedMillis)
        }
    }

    /** Finishes the current step: removed pieces go, the others rest in their cells. */
    fun end() {
        for (sprite in sprites) {
            if (!sprite.isActive || sprite.motion == Motion.NONE) continue
            if (sprite.motion == Motion.VANISH) {
                release(sprite)
            } else {
                settle(sprite)
            }
        }
    }

    private fun beginEvent(event: GameEvent, effects: SceneEffects): Float = when (event) {
        is GameEvent.Swapped -> {
            move(event.first.piece.id, event.second.position, BoardConfig.SWAP_MILLIS)
            move(event.second.piece.id, event.first.position, BoardConfig.SWAP_MILLIS)
            BoardConfig.SWAP_MILLIS
        }
        is GameEvent.SwapRejected -> beginRejection(event)
        is GameEvent.Matched -> {
            for (cleared in event.cleared) vanish(cleared, delayMillis = 0f, effects)
            BoardConfig.CLEAR_MILLIS
        }
        is GameEvent.SpecialActivated -> beginActivation(event, effects)
        is GameEvent.SpecialCreated -> beginCreation(event.piece)
        is GameEvent.BlockerHit -> {
            val cell = index(event.position.row, event.position.column)
            when (event.blocker) {
                Blocker.ICE -> ice[cell] = event.layersLeft
                Blocker.CRATE -> crates[cell] = event.layersLeft
                Blocker.CHAIN -> chains[cell] = false
            }
            effects.blockerHit(event.blocker, event.position.row, event.position.column, event.layersLeft)
            BoardConfig.BLOCKER_MILLIS
        }
        is GameEvent.Fell -> beginFalls(event.falls, spawned = false)
        is GameEvent.Spawned -> beginFalls(event.spawns, spawned = true)
        is GameEvent.Shuffled -> beginShuffle(event, effects)
        is GameEvent.HammerUsed -> {
            for (cleared in event.cleared) vanish(cleared, delayMillis = 0f, effects)
            effects.hammerHit(event.position.row, event.position.column)
            BoardConfig.CLEAR_MILLIS
        }
        is GameEvent.ScoreAdded -> {
            effects.scoreAdded(event.points, event.position.row, event.position.column)
            0f
        }
        is GameEvent.GoalProgress, is GameEvent.Won, is GameEvent.Lost, is GameEvent.MovesAdded -> 0f
    }

    private fun beginRejection(event: GameEvent.SwapRejected): Float {
        // Only a swap that was possible but made no match is shown as a try that bounces back.
        if (event.reason != RejectReason.NO_MATCH) return 0f
        val first = spriteAt(event.first.row, event.first.column) ?: return 0f
        val second = spriteAt(event.second.row, event.second.column) ?: return 0f
        startMotion(first, Motion.NUDGE, BoardConfig.REJECT_MILLIS)
        first.toRow = event.second.row.toFloat()
        first.toColumn = event.second.column.toFloat()
        startMotion(second, Motion.NUDGE, BoardConfig.REJECT_MILLIS)
        second.toRow = event.first.row.toFloat()
        second.toColumn = event.first.column.toFloat()
        return BoardConfig.REJECT_MILLIS
    }

    private fun beginActivation(event: GameEvent.SpecialActivated, effects: SceneEffects): Float {
        val origin = event.special.position
        var longestDelay = 0f
        for (cleared in event.cleared) {
            val distance = max(abs(cleared.position.row - origin.row), abs(cleared.position.column - origin.column))
            val delay = distance * BoardConfig.CLEAR_DELAY_PER_CELL_MILLIS
            longestDelay = max(longestDelay, delay)
            vanish(cleared, delay, effects)
        }
        effects.specialActivated(event.special, event.partner, event.cleared)
        return BoardConfig.CLEAR_MILLIS + longestDelay
    }

    private fun beginCreation(created: PlacedPiece): Float {
        val existing = byId[created.piece.id]
        if (existing != null) {
            // A piece turned into a special where it stands.
            existing.special = created.piece.special
            startMotion(existing, Motion.PULSE, BoardConfig.PULSE_MILLIS)
            return BoardConfig.PULSE_MILLIS
        }
        val sprite = acquire(created.piece.id, created.piece.type, created.piece.special, created.position.row, created.position.column)
        startMotion(sprite, Motion.APPEAR, BoardConfig.APPEAR_MILLIS)
        sprite.scale = 0f
        return BoardConfig.APPEAR_MILLIS
    }

    private fun beginFalls(falls: List<PieceFall>, spawned: Boolean): Float {
        var lastTick = 0
        for (fall in falls) {
            val sprite = if (spawned) {
                acquire(fall.piece.id, fall.piece.type, fall.piece.special, fall.from.row, fall.from.column)
            } else {
                byId[fall.piece.id] ?: continue
            }
            startMotion(sprite, Motion.FALL, durationMillis = 0f)
            sprite.fall = fall
            sprite.cellRow = fall.to.row
            sprite.cellColumn = fall.to.column
            lastTick = max(lastTick, fall.endTick)
        }
        return if (falls.isEmpty()) 0f else FallClock.millisAtTick(lastTick.toFloat()) + BoardConfig.LANDING_BOUNCE_MILLIS
    }

    private fun beginShuffle(event: GameEvent.Shuffled, effects: SceneEffects): Float {
        for (move in event.moves) move(move.pieceId, move.to, BoardConfig.SHUFFLE_MILLIS)
        for (removed in event.removed) vanish(removed, delayMillis = 0f, effects)
        for (added in event.added) {
            val sprite = acquire(added.piece.id, added.piece.type, added.piece.special, added.position.row, added.position.column)
            startMotion(sprite, Motion.APPEAR, BoardConfig.SHUFFLE_MILLIS)
            sprite.scale = 0f
        }
        return BoardConfig.SHUFFLE_MILLIS
    }

    private fun move(pieceId: Int, to: Position, durationMillis: Float) {
        val sprite = byId[pieceId] ?: return
        startMotion(sprite, Motion.MOVE, durationMillis)
        sprite.toRow = to.row.toFloat()
        sprite.toColumn = to.column.toFloat()
        sprite.cellRow = to.row
        sprite.cellColumn = to.column
    }

    private fun vanish(cleared: PlacedPiece, delayMillis: Float, effects: SceneEffects) {
        val sprite = byId[cleared.piece.id] ?: return
        startMotion(sprite, Motion.VANISH, BoardConfig.CLEAR_MILLIS)
        sprite.delayMillis = delayMillis
        effects.pieceCleared(sprite.type, sprite.special, cleared.position.row, cleared.position.column, delayMillis)
    }

    private fun startMotion(sprite: PieceSprite, motion: Motion, durationMillis: Float) {
        sprite.motion = motion
        sprite.fromRow = sprite.row
        sprite.fromColumn = sprite.column
        sprite.toRow = sprite.row
        sprite.toColumn = sprite.column
        sprite.delayMillis = 0f
        sprite.durationMillis = durationMillis
        sprite.fall = null
    }

    private fun animate(sprite: PieceSprite, elapsedMillis: Float) {
        val progress = if (sprite.durationMillis > 0f) {
            ((elapsedMillis - sprite.delayMillis) / sprite.durationMillis).coerceIn(0f, 1f)
        } else {
            1f
        }
        when (sprite.motion) {
            Motion.MOVE -> {
                val eased = Easing.inOutCubic(progress)
                sprite.row = lerp(sprite.fromRow, sprite.toRow, eased)
                sprite.column = lerp(sprite.fromColumn, sprite.toColumn, eased)
            }
            Motion.NUDGE -> {
                val reach = sin(PI.toFloat() * progress) * BoardConfig.REJECT_REACH_CELLS
                sprite.row = lerp(sprite.fromRow, sprite.toRow, reach)
                sprite.column = lerp(sprite.fromColumn, sprite.toColumn, reach)
            }
            Motion.VANISH -> {
                sprite.scale = 1f - Easing.inQuad(progress)
                sprite.alpha = 1f - progress
            }
            Motion.APPEAR -> {
                sprite.scale = Easing.outBack(progress)
                sprite.alpha = progress
            }
            Motion.PULSE -> sprite.scale = 1f + BoardConfig.PULSE_GROWTH * sin(PI.toFloat() * progress)
            Motion.FALL -> animateFall(sprite, elapsedMillis)
            Motion.NONE -> Unit
        }
    }

    private fun animateFall(sprite: PieceSprite, elapsedMillis: Float) {
        val fall = sprite.fall ?: return
        val step = FallClock.tickAt(elapsedMillis) - fall.startTick
        val path = fall.path
        if (step >= path.lastIndex) {
            val landed = path[path.lastIndex]
            val sinceLanding = elapsedMillis - FallClock.millisAtTick(fall.endTick.toFloat())
            val bounce = (sinceLanding / BoardConfig.LANDING_BOUNCE_MILLIS).coerceIn(0f, 1f)
            sprite.row = landed.row - BoardConfig.LANDING_BOUNCE_CELLS * sin(PI.toFloat() * bounce)
            sprite.column = landed.column.toFloat()
            return
        }
        val tick = if (step <= 0f) 0 else floor(step).toInt()
        val share = if (step <= 0f) 0f else step - tick
        val from = path[tick]
        val to = path[tick + 1]
        sprite.row = lerp(from.row.toFloat(), to.row.toFloat(), share)
        sprite.column = lerp(from.column.toFloat(), to.column.toFloat(), share)
    }

    private fun settle(sprite: PieceSprite) {
        sprite.motion = Motion.NONE
        sprite.row = sprite.cellRow.toFloat()
        sprite.column = sprite.cellColumn.toFloat()
        sprite.scale = 1f
        sprite.alpha = 1f
        sprite.fall = null
    }

    private fun acquire(pieceId: Int, type: PieceType, special: Special, row: Int, column: Int): PieceSprite {
        val sprite = checkNotNull(sprites.firstOrNull { !it.isActive }) { "all ${sprites.size} piece sprites are in use" }
        sprite.isActive = true
        sprite.pieceId = pieceId
        sprite.type = type
        sprite.special = special
        sprite.cellRow = row
        sprite.cellColumn = column
        settle(sprite)
        byId[pieceId] = sprite
        return sprite
    }

    private fun release(sprite: PieceSprite) {
        if (!sprite.isActive) return
        byId.remove(sprite.pieceId)
        sprite.isActive = false
        sprite.pieceId = PieceSprite.NO_PIECE
        sprite.motion = Motion.NONE
        sprite.fall = null
    }

    private fun index(row: Int, column: Int): Int {
        require(contains(row, column)) { "cell ($row, $column) is outside the ${rows}x$columns board" }
        return row * columns + column
    }

    private companion object {
        /** Removed and new pieces can be on screen together during a shuffle. */
        const val SPRITES_PER_CELL = 2
    }
}

/**
 * The gravity clock shared by all falls and spawns of a step: it starts slow and speeds up to
 * a top speed, so pieces accelerate like real objects but never take too long.
 * One engine tick moves a piece by one cell.
 */
internal object FallClock {
    private const val MILLIS_PER_SECOND = 1_000f
    private const val START = BoardConfig.FALL_START_SPEED_CELLS_PER_SECOND
    private const val ACCELERATION = BoardConfig.FALL_ACCELERATION_CELLS_PER_SECOND_SQUARED
    private const val TOP = BoardConfig.FALL_MAX_SPEED_CELLS_PER_SECOND
    private const val SECONDS_TO_TOP = (TOP - START) / ACCELERATION
    private const val TICKS_TO_TOP = START * SECONDS_TO_TOP + ACCELERATION * SECONDS_TO_TOP * SECONDS_TO_TOP / 2

    fun tickAt(millis: Float): Float {
        val seconds = millis / MILLIS_PER_SECOND
        return if (seconds <= SECONDS_TO_TOP) {
            START * seconds + ACCELERATION * seconds * seconds / 2
        } else {
            TICKS_TO_TOP + TOP * (seconds - SECONDS_TO_TOP)
        }
    }

    fun millisAtTick(tick: Float): Float {
        val seconds = if (tick <= TICKS_TO_TOP) {
            (sqrt(START * START + 2 * ACCELERATION * tick) - START) / ACCELERATION
        } else {
            SECONDS_TO_TOP + (tick - TICKS_TO_TOP) / TOP
        }
        return seconds * MILLIS_PER_SECOND
    }
}

/** Easing curves on 0..1. */
internal object Easing {
    fun inQuad(t: Float): Float = t * t

    fun inOutCubic(t: Float): Float =
        if (t < HALF) 4 * t * t * t else 1 - (-2 * t + 2).let { it * it * it } / 2

    fun outBack(t: Float): Float {
        val overshoot = BoardConfig.APPEAR_OVERSHOOT
        val shifted = t - 1
        return 1 + (overshoot + 1) * shifted * shifted * shifted + overshoot * shifted * shifted
    }

    private const val HALF = 0.5f
}

internal fun lerp(from: Float, to: Float, share: Float): Float = from + (to - from) * share
