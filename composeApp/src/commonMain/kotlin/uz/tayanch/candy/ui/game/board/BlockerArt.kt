package uz.tayanch.candy.ui.game.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

/**
 * Blockers drawn with code. Ice lies under the piece and gets frostier with a second layer;
 * a crate fills its cell and shows its layers as planks (an X, one plank, then bare boards);
 * a chain crosses over the piece. Coordinates are fractions of the cell square.
 */
internal object BlockerArt {

    fun DrawScope.drawIce(layers: Int) {
        val thick = layers > 1
        val inset = length(ICE_INSET)
        val cellSize = Size(size.width - inset * 2, size.height - inset * 2)
        val corner = CornerRadius(length(ICE_CORNER))
        drawRoundRect(
            Brush.linearGradient(listOf(BoardPalette.IceEdge, BoardPalette.Ice), point(0f, 0f), point(1f, 1f)),
            topLeft = Offset(inset, inset),
            size = cellSize,
            cornerRadius = corner,
            alpha = if (thick) THICK_ICE_ALPHA else THIN_ICE_ALPHA,
        )
        drawRoundRect(
            BoardPalette.IceEdge,
            topLeft = Offset(inset, inset),
            size = cellSize,
            cornerRadius = corner,
            style = Stroke(length(ICE_EDGE_WIDTH)),
        )
        drawStreak(0.2f, 0.6f, 0.42f, 0.22f)
        drawStreak(0.34f, 0.8f, 0.52f, 0.48f)
        if (thick) {
            val innerInset = length(ICE_INNER_INSET)
            drawRoundRect(
                BoardPalette.IceEdge,
                topLeft = Offset(innerInset, innerInset),
                size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                cornerRadius = corner,
                style = Stroke(length(ICE_EDGE_WIDTH * 0.7f)),
            )
            drawStreak(0.6f, 0.82f, 0.8f, 0.46f)
        }
    }

    fun DrawScope.drawCrate(layers: Int) {
        val inset = length(CRATE_INSET)
        val boxSize = Size(size.width - inset * 2, size.height - inset * 2)
        val corner = CornerRadius(length(CRATE_CORNER))
        drawRoundRect(
            Brush.verticalGradient(listOf(BoardPalette.CrateLight, BoardPalette.Crate)),
            topLeft = Offset(inset, inset),
            size = boxSize,
            cornerRadius = corner,
        )
        val frame = length(CRATE_FRAME_WIDTH)
        drawRoundRect(
            BoardPalette.CrateDark,
            topLeft = Offset(inset + frame / 2, inset + frame / 2),
            size = Size(boxSize.width - frame, boxSize.height - frame),
            cornerRadius = corner,
            style = Stroke(frame),
        )
        when {
            layers >= THREE_LAYERS -> {
                drawPlank(0.18f, 0.18f, 0.82f, 0.82f)
                drawPlank(0.82f, 0.18f, 0.18f, 0.82f)
            }
            layers == 2 -> drawPlank(0.18f, 0.82f, 0.82f, 0.18f)
            else -> {
                drawLine(BoardPalette.CrateDark, point(0.3f, 0.32f), point(0.45f, 0.5f), length(CRACK_WIDTH), StrokeCap.Round)
                drawLine(BoardPalette.CrateDark, point(0.45f, 0.5f), point(0.4f, 0.7f), length(CRACK_WIDTH), StrokeCap.Round)
            }
        }
        for (index in 0 until NAILS.size / 2) {
            drawCircle(BoardPalette.Nail, length(NAIL_RADIUS), point(NAILS[index * 2], NAILS[index * 2 + 1]))
        }
    }

    fun DrawScope.drawChain() {
        drawChainLine(fromX = CHAIN_START, fromY = CHAIN_START, toX = CHAIN_END, toY = CHAIN_END)
        drawChainLine(fromX = CHAIN_END, fromY = CHAIN_START, toX = CHAIN_START, toY = CHAIN_END)
    }

    private fun DrawScope.drawChainLine(fromX: Float, fromY: Float, toX: Float, toY: Float) {
        val degrees = if ((toX - fromX) * (toY - fromY) > 0) DIAGONAL_DEGREES else -DIAGONAL_DEGREES
        for (link in 0 until CHAIN_LINKS) {
            val share = (link + 0.5f) / CHAIN_LINKS
            val center = point(fromX + (toX - fromX) * share, fromY + (toY - fromY) * share)
            // Every second link is seen from the side, so it looks thinner.
            val height = length(if (link % 2 == 0) LINK_HEIGHT else LINK_SIDE_HEIGHT)
            val width = length(LINK_WIDTH)
            rotate(degrees, pivot = center) {
                val topLeft = Offset(center.x - width / 2, center.y - height / 2)
                val linkSize = Size(width, height)
                val corner = CornerRadius(height / 2)
                drawRoundRect(BoardPalette.ChainDark, topLeft, linkSize, corner, style = Stroke(length(LINK_STROKE * 1.8f)))
                drawRoundRect(BoardPalette.Chain, topLeft, linkSize, corner, style = Stroke(length(LINK_STROKE)))
            }
        }
    }

    private fun DrawScope.drawPlank(fromX: Float, fromY: Float, toX: Float, toY: Float) {
        drawLine(BoardPalette.CrateDark, point(fromX, fromY), point(toX, toY), length(PLANK_WIDTH), StrokeCap.Round)
        drawLine(BoardPalette.CrateLight, point(fromX, fromY), point(toX, toY), length(PLANK_WIDTH * 0.55f), StrokeCap.Round)
    }

    private fun DrawScope.drawStreak(fromX: Float, fromY: Float, toX: Float, toY: Float) {
        drawLine(
            BoardPalette.IceEdge,
            point(fromX, fromY),
            point(toX, toY),
            strokeWidth = length(ICE_STREAK_WIDTH),
            cap = StrokeCap.Round,
            alpha = ICE_STREAK_ALPHA,
        )
    }

    private fun DrawScope.point(x: Float, y: Float): Offset = Offset(length(x), length(y))

    private fun DrawScope.length(fraction: Float): Float = fraction * size.minDimension

    private const val ICE_INSET = 0.05f
    private const val ICE_INNER_INSET = 0.14f
    private const val ICE_CORNER = 0.16f
    private const val ICE_EDGE_WIDTH = 0.035f
    private const val ICE_STREAK_WIDTH = 0.04f
    private const val ICE_STREAK_ALPHA = 0.8f
    private const val THIN_ICE_ALPHA = 0.5f
    private const val THICK_ICE_ALPHA = 0.8f
    private const val CRATE_INSET = 0.04f
    private const val CRATE_CORNER = 0.1f
    private const val CRATE_FRAME_WIDTH = 0.09f
    private const val PLANK_WIDTH = 0.15f
    private const val CRACK_WIDTH = 0.03f
    private const val NAIL_RADIUS = 0.035f
    private const val THREE_LAYERS = 3
    private val NAILS = floatArrayOf(0.16f, 0.16f, 0.84f, 0.16f, 0.16f, 0.84f, 0.84f, 0.84f)
    private const val CHAIN_START = 0.08f
    private const val CHAIN_END = 0.92f
    private const val CHAIN_LINKS = 5
    private const val DIAGONAL_DEGREES = 45f
    private const val LINK_WIDTH = 0.22f
    private const val LINK_HEIGHT = 0.13f
    private const val LINK_SIDE_HEIGHT = 0.05f
    private const val LINK_STROKE = 0.035f
}
