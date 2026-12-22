package uz.tayanch.candy.ui.game.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import uz.tayanch.candy.engine.Position
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * The board: one canvas for tiles, blockers, pieces and effects. A swipe towards a neighbour
 * or two taps swap pieces; while [targeting] a booster, a tap picks its cell instead. While
 * [inputEnabled] is false or a move is animating, touches only hide the hint. Animation frames
 * redraw this canvas without recomposing anything.
 */
@Composable
fun GameBoard(
    animator: BoardAnimator,
    pieces: PieceRenderer,
    blockers: BlockerRenderer,
    inputEnabled: Boolean,
    targeting: Boolean,
    onSwap: (first: Position, second: Position) -> Unit,
    onTarget: (Position) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentInputEnabled by rememberUpdatedState(inputEnabled)
    val currentTargeting by rememberUpdatedState(targeting)
    val currentOnSwap by rememberUpdatedState(onSwap)
    val currentOnTarget by rememberUpdatedState(onTarget)
    val boardDrawer = remember(animator, pieces, blockers) { BoardDrawer(animator, pieces, blockers) }
    Canvas(
        modifier = modifier
            .aspectRatio(animator.scene.columns.toFloat() / animator.scene.rows)
            .pointerInput(animator) {
                detectBoardGestures(
                    animator = animator,
                    isEnabled = { currentInputEnabled },
                    isTargeting = { currentTargeting },
                    onSwap = { first, second -> currentOnSwap(first, second) },
                    onTarget = { currentOnTarget(it) },
                )
            },
    ) {
        with(boardDrawer) { drawBoard() }
    }
}

private suspend fun PointerInputScope.detectBoardGestures(
    animator: BoardAnimator,
    isEnabled: () -> Boolean,
    isTargeting: () -> Boolean,
    onSwap: (Position, Position) -> Unit,
    onTarget: (Position) -> Unit,
) {
    val scene = animator.scene
    awaitEachGesture {
        val down = awaitFirstDown()
        animator.onUserActivity()
        if (!isEnabled() || !animator.acceptsInput) return@awaitEachGesture
        val cell = size.width.toFloat() / scene.columns
        val row = (down.position.y / cell).toInt()
        val column = (down.position.x / cell).toInt()
        if (!scene.contains(row, column)) return@awaitEachGesture
        if (isTargeting()) {
            animator.target(row, column)?.let(onTarget)
            return@awaitEachGesture
        }
        val threshold = cell * BoardConfig.SWIPE_THRESHOLD_CELLS
        var swiped = false
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (swiped) continue
            val dx = change.position.x - down.position.x
            val dy = change.position.y - down.position.y
            if (abs(dx) < threshold && abs(dy) < threshold) continue
            swiped = true
            change.consume()
            val horizontal = abs(dx) >= abs(dy)
            val toRow = if (horizontal) row else row + sign(dy).toInt()
            val toColumn = if (horizontal) column + sign(dx).toInt() else column
            animator.swipe(row, column, toRow, toColumn)?.let { onSwap(it.first, it.second) }
        }
        if (!swiped) animator.tap(row, column)?.let { onSwap(it.first, it.second) }
    }
}

/** Draws one frame of the board. Reads only plain fields, so it allocates nothing per frame. */
private class BoardDrawer(
    private val animator: BoardAnimator,
    private val pieces: PieceRenderer,
    private val blockers: BlockerRenderer,
) {
    private var selectionStroke = Stroke()
    private var guideStroke = Stroke()
    private var strokeCell = 0f

    fun DrawScope.drawBoard() {
        animator.observeFrames()
        val scene = animator.scene
        val cell = size.width / scene.columns
        val cellPx = cell.roundToInt()
        if (strokeCell != cell) {
            selectionStroke = Stroke(cell * BoardConfig.SELECTION_STROKE)
            guideStroke = Stroke(cell * BoardConfig.GUIDE_STROKE)
            strokeCell = cell
        }
        val effects = animator.effects
        translate(effects.shakeX * cell, effects.shakeY * cell) {
            drawTiles(scene, cell, cellPx)
            // New pieces enter from above the board; they appear at its top edge.
            clipRect { drawPieces(scene, cell, cellPx) }
            drawChains(scene, cell, cellPx)
            if (animator.isGuiding && !animator.isAnimating) drawGuide(scene, cell)
            with(effects) { drawEffects(cell) }
        }
    }

    private fun DrawScope.drawTiles(scene: BoardScene, cell: Float, cellPx: Int) {
        val gap = cell * BoardConfig.TILE_GAP
        val corner = CornerRadius(cell * BoardConfig.TILE_CORNER)
        val tileSize = Size(cell - gap * 2, cell - gap * 2)
        for (row in 0 until scene.rows) {
            for (column in 0 until scene.columns) {
                if (scene.isHole(row, column)) continue
                val left = column * cell
                val top = row * cell
                drawRect(BoardPalette.TileFrame, Offset(left, top), Size(cell, cell))
                val tile = if ((row + column) % 2 == 0) BoardPalette.TileLight else BoardPalette.TileDark
                drawRoundRect(tile, Offset(left + gap, top + gap), tileSize, corner)
                if (row == animator.selectedRow && column == animator.selectedColumn) {
                    drawRoundRect(BoardPalette.Selection, Offset(left + gap, top + gap), tileSize, corner, style = selectionStroke)
                }
                val ice = scene.iceAt(row, column)
                if (ice > 0) with(blockers) { drawIce(ice, Offset(left, top), cellPx) }
                val crate = scene.crateAt(row, column)
                if (crate > 0) with(blockers) { drawCrate(crate, Offset(left, top), cellPx) }
            }
        }
    }

    private fun DrawScope.drawPieces(scene: BoardScene, cell: Float, cellPx: Int) {
        for (sprite in scene.sprites) {
            if (!sprite.isActive || sprite.alpha <= 0f || sprite.scale <= 0f) continue
            val topLeft = Offset(sprite.column * cell, sprite.row * cell)
            val scale = if (animator.isSelected(sprite)) sprite.scale * BoardConfig.SELECTED_SCALE else sprite.scale
            val rotation = animator.hintRotation(sprite)
            if (scale == 1f && rotation == 0f) {
                with(pieces) { drawPiece(sprite.type, sprite.special, topLeft, cellPx, sprite.alpha) }
            } else {
                val pivot = Offset(topLeft.x + cell / 2, topLeft.y + cell / 2)
                withTransform({
                    rotate(rotation, pivot)
                    scale(scale, scale, pivot)
                }) {
                    with(pieces) { drawPiece(sprite.type, sprite.special, topLeft, cellPx, sprite.alpha) }
                }
            }
        }
    }

    /** Dims every cell the tutorial step does not need and rings the two pieces to swap. */
    private fun DrawScope.drawGuide(scene: BoardScene, cell: Float) {
        val gap = cell * BoardConfig.TILE_GAP
        val corner = CornerRadius(cell * BoardConfig.TILE_CORNER)
        val tileSize = Size(cell - gap * 2, cell - gap * 2)
        val ringAlpha = BoardConfig.GUIDE_MIN_ALPHA + (1 - BoardConfig.GUIDE_MIN_ALPHA) * animator.guidePulse()
        for (row in 0 until scene.rows) {
            for (column in 0 until scene.columns) {
                if (scene.isHole(row, column)) continue
                val topLeft = Offset(column * cell, row * cell)
                if (!animator.isLit(row, column)) {
                    drawRect(BoardPalette.GuideDim, topLeft, Size(cell, cell))
                } else if (animator.isGuideCell(row, column)) {
                    val tileTopLeft = Offset(topLeft.x + gap, topLeft.y + gap)
                    drawRoundRect(BoardPalette.GuideRing, tileTopLeft, tileSize, corner, style = guideStroke, alpha = ringAlpha)
                }
            }
        }
    }

    private fun DrawScope.drawChains(scene: BoardScene, cell: Float, cellPx: Int) {
        for (row in 0 until scene.rows) {
            for (column in 0 until scene.columns) {
                if (scene.isChained(row, column)) with(blockers) { drawChain(Offset(column * cell, row * cell), cellPx) }
            }
        }
    }
}
