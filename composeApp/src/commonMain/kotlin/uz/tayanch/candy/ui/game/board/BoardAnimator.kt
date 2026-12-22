package uz.tayanch.candy.ui.game.board

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.GameState
import uz.tayanch.candy.engine.GameStep
import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.engine.LevelProgress
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.Swap
import uz.tayanch.candy.ui.game.PlayedMove
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Score, moves and goals as the player sees them: they change step by step while a move is
 * animated, and equal the engine's numbers once it is over.
 */
class HudState(goalCount: Int) {
    val score = mutableIntStateOf(0)
    val movesLeft = mutableIntStateOf(0)
    val goals = mutableStateListOf<Int>().apply { repeat(goalCount) { add(0) } }

    fun show(progress: LevelProgress) {
        score.intValue = progress.score
        movesLeft.intValue = progress.movesLeft
        progress.goals.forEachIndexed { index, goal -> goals[index] = goal.current }
    }
}

/**
 * Plays the steps of each move on [scene], one after another, and drives [effects]. As each
 * step starts it is handed to [onStepStarted] (sounds and vibration go with the picture).
 *
 * The engine has already computed the result; this class only shows the way there. Input is
 * blocked from the moment a swap is sent until its last step has played. When nothing happens
 * for [BoardConfig.HINT_DELAY_MILLIS], the two pieces of the hint start to wiggle.
 * The board's draw block reads [observeFrames], so a frame only redraws the canvas and never
 * recomposes the screen.
 */
class BoardAnimator(
    level: Level,
    val effects: BoardEffects,
    private val onStepStarted: (GameStep) -> Unit,
) {

    val scene = BoardScene(level.rows, level.columns)
    val hud = HudState(level.goals.size)

    /** True from the start of a move's animation until its last step has played. */
    var isAnimating: Boolean by mutableStateOf(false)
        private set

    /** The last move handed to [play] or [snap]; older moves are never played again. */
    var playedMoveId: Int = NO_MOVE
        private set

    var selectedRow: Int = NO_CELL
        private set
    var selectedColumn: Int = NO_CELL
        private set

    private val frames = mutableLongStateOf(0L)
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val pending = ArrayDeque<PendingMove>()
    private var steps: List<GameStep> = emptyList()
    private var finalState: GameState? = null
    private var stepIndex = 0
    private var stepActive = false
    private var stepElapsed = 0f
    private var stepDuration = 0f
    private var clockMillis = 0f
    private var inputLocked = false
    private var hint: Swap? = null
    private var guide: Swap? = null
    private val spotlight = BooleanArray(level.rows * level.columns)
    private var hintAllowed = false
    private var hintVisible = false

    // Time the player has left a tutorial move alone; its frames keep running, so it is counted per frame.
    private var guideIdleMillis = 0f
    private var lastFrameNanos = NO_FRAME

    /** The player may start a swap now. */
    val acceptsInput: Boolean get() = !isAnimating && !inputLocked

    /** True while a tutorial step lights up its cells and allows only its own move. */
    val isGuiding: Boolean get() = guide != null

    /** Read in a draw block to redraw it on every animation frame. */
    fun observeFrames(): Long = frames.longValue

    /** Shows [state] at once, for a new game or a screen that was created again. */
    fun snap(state: GameState, moveId: Int?) {
        pending.clear()
        steps = emptyList()
        finalState = null
        stepActive = false
        scene.snapTo(state.board)
        hud.show(state.progress)
        playedMoveId = moveId ?: NO_MOVE
        isAnimating = false
        inputLocked = false
        clearSelection()
        invalidate()
    }

    /** Animates [move], whose result is [state]. */
    fun play(move: PlayedMove, state: GameState) {
        playedMoveId = move.id
        pending.addLast(PendingMove(move.steps, state))
        isAnimating = true
        hideHint()
        clearSelection()
        wake.trySend(Unit)
    }

    /** The current hint, and whether one may be shown now (level running, no dialog open). */
    fun updateHint(newHint: Swap?, allowed: Boolean) {
        if (newHint == hint && allowed == hintAllowed) return
        hint = newHint
        hintAllowed = allowed
        hideHint()
        wake.trySend(Unit)
    }

    /**
     * The move of a tutorial step and the [cells] it lights up, or `null` once the tutorial is
     * over. While it is set only that move is accepted and its pieces wiggle almost at once.
     */
    fun updateGuide(swap: Swap?, cells: Set<Position>) {
        if (swap == guide) return
        guide = swap
        spotlight.fill(false)
        if (swap != null) {
            for (cell in cells) if (scene.contains(cell.row, cell.column)) spotlight[cell.row * scene.columns + cell.column] = true
        }
        hideHint()
        invalidate()
        wake.trySend(Unit)
    }

    /** The tutorial step needs this cell (always true when no step is running). */
    fun isLit(row: Int, column: Int): Boolean = guide == null || spotlight[row * scene.columns + column]

    /** One of the two cells of the tutorial step's move. */
    fun isGuideCell(row: Int, column: Int): Boolean {
        val current = guide ?: return false
        return (current.first.row == row && current.first.column == column) ||
            (current.second.row == row && current.second.column == column)
    }

    /** Glow of the ring around the tutorial move, between 0 and 1. */
    fun guidePulse(): Float = (1 + sin(FULL_TURN * clockMillis / BoardConfig.GUIDE_PULSE_MILLIS)) / 2

    /** Any touch on the board hides the hint and starts its waiting time again. */
    fun onUserActivity() {
        hideHint()
        wake.trySend(Unit)
    }

    /**
     * A tap on a cell: the first tap selects a piece, a tap on a neighbour swaps the two, a tap
     * on the same piece or on an empty cell cancels. Returns the swap to send, if any.
     */
    fun tap(row: Int, column: Int): Swap? {
        if (!scene.isMovable(row, column) || (guide != null && !isGuideCell(row, column))) {
            clearSelection()
            showGuideNow()
            return null
        }
        val selected = selectedRow != NO_CELL
        val sameCell = row == selectedRow && column == selectedColumn
        val neighbour = selected && abs(row - selectedRow) + abs(column - selectedColumn) == 1
        return when {
            sameCell -> {
                clearSelection()
                null
            }
            neighbour -> {
                val swap = Swap(Position(selectedRow, selectedColumn), Position(row, column))
                clearSelection()
                if (guideAllows(swap)) startSwap(swap) else null
            }
            else -> {
                select(row, column)
                null
            }
        }
    }

    /**
     * A tap while a booster waits for its target cell. Returns the cell to send, if it is on
     * the board. The booster's result is computed at once and arrives as the next move.
     */
    fun target(row: Int, column: Int): Position? {
        clearSelection()
        if (!acceptsInput || !scene.contains(row, column) || scene.isHole(row, column)) return null
        hideHint()
        return Position(row, column)
    }

    /** A swipe from one cell towards a neighbour. Returns the swap to send, if any. */
    fun swipe(fromRow: Int, fromColumn: Int, toRow: Int, toColumn: Int): Swap? {
        clearSelection()
        if (!scene.isMovable(fromRow, fromColumn) || !scene.isMovable(toRow, toColumn)) return null
        val swap = Swap(Position(fromRow, fromColumn), Position(toRow, toColumn))
        if (!guideAllows(swap)) {
            showGuideNow()
            return null
        }
        return startSwap(swap)
    }

    fun isSelected(sprite: PieceSprite): Boolean =
        sprite.motion == Motion.NONE && sprite.cellRow == selectedRow && sprite.cellColumn == selectedColumn

    /** Extra rotation of a sprite: the hint pieces wiggle, all others stay still. */
    fun hintRotation(sprite: PieceSprite): Float {
        val current = hint
        if (!hintVisible || current == null || sprite.motion != Motion.NONE) return 0f
        val isHintPiece = (sprite.cellRow == current.first.row && sprite.cellColumn == current.first.column) ||
            (sprite.cellRow == current.second.row && sprite.cellColumn == current.second.column)
        if (!isHintPiece) return 0f
        return BoardConfig.HINT_ANGLE_DEGREES * sin(FULL_TURN * clockMillis / BoardConfig.HINT_PERIOD_MILLIS)
    }

    /** Runs for as long as the board is on screen: plays moves, effects and the hint. */
    suspend fun run() {
        while (true) {
            if (!needsFrames()) {
                lastFrameNanos = NO_FRAME
                val woken = if (canShowHint()) {
                    withTimeoutOrNull(BoardConfig.HINT_DELAY_MILLIS) { wake.receive() }
                } else {
                    wake.receive()
                }
                // Nobody touched the board for the whole delay.
                if (woken == null) hintVisible = true
            }
            withFrameNanos(frameCallback)
        }
    }

    /** One callback object for every frame, so the frame loop does not allocate. */
    private val frameCallback: (Long) -> Unit = { now ->
        val delta = if (lastFrameNanos == NO_FRAME) 0f else (now - lastFrameNanos) / NANOS_PER_MILLI
        lastFrameNanos = now
        onFrame(min(delta, BoardConfig.MAX_FRAME_MILLIS))
    }

    private fun onFrame(deltaMillis: Float) {
        clockMillis += deltaMillis
        if (stepActive) {
            stepElapsed += deltaMillis
            scene.advance(stepElapsed)
            if (stepElapsed >= stepDuration) {
                scene.end()
                stepActive = false
            }
        }
        while (!stepActive && startNextStep()) {
            // Steps without anything to animate are finished at once; keep going.
        }
        effects.update(deltaMillis)
        if (guide != null && canShowHint()) {
            guideIdleMillis += deltaMillis
            if (guideIdleMillis >= BoardConfig.GUIDE_HINT_DELAY_MILLIS) hintVisible = true
        }
        invalidate()
    }

    /** Starts the next step; returns false when there is nothing more to play. */
    private fun startNextStep(): Boolean {
        val state = finalState
        if (state == null) {
            val next = pending.removeFirstOrNull() ?: return false
            steps = next.steps
            finalState = next.state
            stepIndex = 0
            return true
        }
        if (stepIndex == steps.size) {
            finishMove(state)
            return true
        }
        val step = steps[stepIndex++]
        showOnHud(step)
        stepDuration = scene.begin(step, effects)
        onStepStarted(step)
        stepElapsed = 0f
        if (stepDuration > 0f) {
            stepActive = true
            scene.advance(0f)
        } else {
            scene.end()
        }
        return true
    }

    private fun finishMove(state: GameState) {
        // The scene follows the events exactly, so this only differs if the events and the
        // state ever disagreed; the engine's state always wins.
        if (!scene.matches(state.board)) scene.snapTo(state.board)
        hud.show(state.progress)
        finalState = null
        steps = emptyList()
        if (pending.isEmpty()) {
            isAnimating = false
            inputLocked = false
        }
    }

    private fun showOnHud(step: GameStep) {
        for (event in step.events) {
            when (event) {
                is GameEvent.Swapped -> hud.movesLeft.intValue = max(0, hud.movesLeft.intValue - 1)
                is GameEvent.MovesAdded -> hud.movesLeft.intValue = event.movesLeft
                is GameEvent.ScoreAdded -> hud.score.intValue = event.total
                is GameEvent.GoalProgress -> hud.goals[event.goalIndex] = event.current
                else -> Unit
            }
        }
    }

    private fun startSwap(swap: Swap): Swap {
        inputLocked = true
        hideHint()
        return swap
    }

    // A tutorial step keeps its ring glowing, so it needs frames while it waits for the move.
    private fun needsFrames(): Boolean =
        stepActive || finalState != null || pending.isNotEmpty() || effects.isActive || hintVisible || guide != null

    /** Only the tutorial step's move, in either direction, may be played while it runs. */
    private fun guideAllows(swap: Swap): Boolean {
        val current = guide ?: return true
        return swap == current || (swap.first == current.second && swap.second == current.first)
    }

    /** A try outside the tutorial move shows its pieces wiggling at once. */
    private fun showGuideNow() {
        if (guide == null || !canShowHint()) return
        hintVisible = true
        invalidate()
        wake.trySend(Unit)
    }

    private fun canShowHint(): Boolean = hint != null && hintAllowed && !hintVisible && acceptsInput

    private fun hideHint() {
        guideIdleMillis = 0f
        if (!hintVisible) return
        hintVisible = false
        invalidate()
    }

    private fun select(row: Int, column: Int) {
        selectedRow = row
        selectedColumn = column
        invalidate()
    }

    private fun clearSelection() {
        if (selectedRow == NO_CELL) return
        selectedRow = NO_CELL
        selectedColumn = NO_CELL
        invalidate()
    }

    private fun invalidate() {
        frames.longValue++
    }

    private class PendingMove(val steps: List<GameStep>, val state: GameState)

    private companion object {
        const val NO_MOVE = -1
        const val NO_CELL = -1
        const val NO_FRAME = -1L
        const val NANOS_PER_MILLI = 1_000_000f
        val FULL_TURN = (2 * PI).toFloat()
    }
}
