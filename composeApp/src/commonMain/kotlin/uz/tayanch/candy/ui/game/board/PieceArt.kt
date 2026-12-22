package uz.tayanch.candy.ui.game.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.Special

/**
 * The garden pieces drawn with code: gradient body, shine and a soft shadow. Every fruit has
 * its own silhouette: pomegranate with a crown, a bunch of grapes, a cleft apricot, a pointed
 * lemon, a pair of cherries and a tall plum. Specials add white marks: stripes and arrows for
 * rockets, a ring for the bomb; the rainbow is a striped orb of its own.
 *
 * Coordinates are fractions of the piece square, like path data in a vector file. This code
 * allocates paths and brushes, so it only runs when [SpriteCache] paints an image.
 */
internal object PieceArt {

    fun DrawScope.drawPiece(type: PieceType, special: Special) {
        if (special == Special.RAINBOW) {
            drawRainbow()
            return
        }
        val colors = BoardPalette.fruit(type)
        when (type) {
            PieceType.POMEGRANATE -> drawPomegranate(colors)
            PieceType.GRAPE -> drawGrape(colors)
            PieceType.APRICOT -> drawApricot(colors)
            PieceType.LEMON -> drawLemon(colors)
            PieceType.CHERRY -> drawCherry(colors)
            PieceType.PLUM -> drawPlum(colors)
        }
        when (special) {
            Special.ROCKET_H -> drawRocketMarks(vertical = false)
            Special.ROCKET_V -> drawRocketMarks(vertical = true)
            Special.BOMB -> drawBombMarks()
            Special.NONE, Special.RAINBOW -> Unit
        }
    }

    private fun DrawScope.drawPomegranate(colors: FruitColors) {
        drawGroundShadow(centerX = 0.5f, width = 0.6f)
        val crown = polygon(0.38f, 0.29f, 0.35f, 0.11f, 0.43f, 0.18f, 0.5f, 0.07f, 0.57f, 0.18f, 0.65f, 0.11f, 0.62f, 0.29f)
        fillBody(crown, colors, light = point(0.45f, 0.12f), radius = 0.25f)
        val body = Path().apply { addOval(Rect(center = point(0.5f, 0.57f), radius = length(0.33f))) }
        fillBody(body, colors, light = point(0.38f, 0.43f), radius = 0.5f)
        drawShine(left = 0.26f, top = 0.37f, width = 0.18f, height = 0.1f, degrees = -35f)
    }

    private fun DrawScope.drawGrape(colors: FruitColors) {
        drawGroundShadow(centerX = 0.5f, width = 0.36f)
        drawLine(
            color = BoardPalette.Stem,
            start = point(0.5f, 0.26f),
            end = point(0.56f, 0.08f),
            strokeWidth = length(STEM_WIDTH),
            cap = StrokeCap.Round,
        )
        drawLeaf(startX = 0.53f, startY = 0.17f, endX = 0.8f, endY = 0.11f)
        for (index in 0 until GRAPE_BERRIES.size / 2) {
            val center = point(GRAPE_BERRIES[index * 2], GRAPE_BERRIES[index * 2 + 1])
            val berry = Path().apply { addOval(Rect(center = center, radius = length(GRAPE_RADIUS))) }
            val light = Offset(center.x - length(GRAPE_RADIUS) * 0.4f, center.y - length(GRAPE_RADIUS) * 0.4f)
            fillBody(berry, colors, light = light, radius = GRAPE_RADIUS * 1.6f)
            drawCircle(
                color = BoardPalette.Shine,
                radius = length(GRAPE_RADIUS * 0.28f),
                center = Offset(center.x - length(GRAPE_RADIUS) * 0.35f, center.y - length(GRAPE_RADIUS) * 0.4f),
            )
        }
    }

    private fun DrawScope.drawApricot(colors: FruitColors) {
        drawGroundShadow(centerX = 0.5f, width = 0.62f)
        val s = size.minDimension
        val body = Path().apply {
            moveTo(s * 0.5f, s * 0.3f)
            cubicTo(s * 0.42f, s * 0.17f, s * 0.13f, s * 0.2f, s * 0.13f, s * 0.52f)
            cubicTo(s * 0.13f, s * 0.76f, s * 0.31f, s * 0.89f, s * 0.5f, s * 0.89f)
            cubicTo(s * 0.69f, s * 0.89f, s * 0.87f, s * 0.76f, s * 0.87f, s * 0.52f)
            cubicTo(s * 0.87f, s * 0.2f, s * 0.58f, s * 0.17f, s * 0.5f, s * 0.3f)
            close()
        }
        fillBody(body, colors, light = point(0.36f, 0.4f), radius = 0.55f)
        val crease = Path().apply {
            moveTo(s * 0.5f, s * 0.31f)
            cubicTo(s * 0.43f, s * 0.45f, s * 0.43f, s * 0.68f, s * 0.5f, s * 0.86f)
        }
        drawPath(crease, colors.dark.copy(alpha = DETAIL_ALPHA), style = Stroke(length(DETAIL_WIDTH), cap = StrokeCap.Round))
        drawLeaf(startX = 0.52f, startY = 0.27f, endX = 0.74f, endY = 0.1f)
        drawShine(left = 0.21f, top = 0.41f, width = 0.15f, height = 0.1f, degrees = -55f)
    }

    private fun DrawScope.drawLemon(colors: FruitColors) {
        drawGroundShadow(centerX = 0.5f, width = 0.66f)
        val s = size.minDimension
        rotate(LEMON_TILT_DEGREES, pivot = point(0.5f, 0.5f)) {
            val tips = Path().apply {
                addOval(Rect(center = point(0.08f, 0.5f), radius = length(LEMON_TIP_RADIUS)))
                addOval(Rect(center = point(0.92f, 0.5f), radius = length(LEMON_TIP_RADIUS)))
            }
            fillBody(tips, colors, light = point(0.3f, 0.4f), radius = 0.7f)
            val body = Path().apply {
                moveTo(s * 0.09f, s * 0.5f)
                cubicTo(s * 0.21f, s * 0.16f, s * 0.79f, s * 0.16f, s * 0.91f, s * 0.5f)
                cubicTo(s * 0.79f, s * 0.84f, s * 0.21f, s * 0.84f, s * 0.09f, s * 0.5f)
                close()
            }
            fillBody(body, colors, light = point(0.4f, 0.36f), radius = 0.5f)
            drawShine(left = 0.3f, top = 0.32f, width = 0.24f, height = 0.08f, degrees = -6f)
        }
    }

    private fun DrawScope.drawCherry(colors: FruitColors) {
        drawGroundShadow(centerX = 0.5f, width = 0.68f)
        val s = size.minDimension
        val stems = Path().apply {
            moveTo(s * 0.33f, s * 0.5f)
            quadraticTo(s * 0.4f, s * 0.3f, s * 0.6f, s * 0.12f)
            moveTo(s * 0.68f, s * 0.46f)
            quadraticTo(s * 0.64f, s * 0.28f, s * 0.6f, s * 0.12f)
        }
        drawPath(stems, BoardPalette.Stem, style = Stroke(length(STEM_WIDTH * 0.7f), cap = StrokeCap.Round))
        drawLeaf(startX = 0.6f, startY = 0.13f, endX = 0.85f, endY = 0.21f)
        drawBerry(colors, centerX = 0.68f, centerY = 0.62f, radius = CHERRY_RADIUS)
        drawBerry(colors, centerX = 0.33f, centerY = 0.66f, radius = CHERRY_RADIUS)
    }

    private fun DrawScope.drawPlum(colors: FruitColors) {
        drawGroundShadow(centerX = 0.5f, width = 0.5f)
        val s = size.minDimension
        drawLine(
            color = BoardPalette.Stem,
            start = point(0.5f, 0.23f),
            end = point(0.53f, 0.1f),
            strokeWidth = length(STEM_WIDTH),
            cap = StrokeCap.Round,
        )
        drawLeaf(startX = 0.51f, startY = 0.17f, endX = 0.27f, endY = 0.08f)
        val body = Path().apply { addOval(Rect(point(0.22f, 0.2f), point(0.78f, 0.9f))) }
        fillBody(body, colors, light = point(0.4f, 0.38f), radius = 0.55f)
        val seam = Path().apply {
            moveTo(s * 0.52f, s * 0.22f)
            cubicTo(s * 0.63f, s * 0.4f, s * 0.63f, s * 0.7f, s * 0.53f, s * 0.88f)
        }
        drawPath(seam, colors.dark.copy(alpha = DETAIL_ALPHA), style = Stroke(length(DETAIL_WIDTH), cap = StrokeCap.Round))
        drawShine(left = 0.29f, top = 0.33f, width = 0.1f, height = 0.2f, degrees = 18f)
    }

    private fun DrawScope.drawRainbow() {
        drawGroundShadow(centerX = 0.5f, width = 0.6f)
        val center = point(0.5f, 0.52f)
        val radius = length(RAINBOW_RADIUS)
        val bands = PieceType.entries.map { BoardPalette.fruit(it).base }
        drawCircle(Brush.sweepGradient(bands + bands.first(), center), radius, center)
        drawCircle(
            Brush.radialGradient(
                colors = listOf(BoardPalette.Shine, Color.Transparent),
                center = point(0.4f, 0.4f),
                radius = radius,
            ),
            radius,
            center,
        )
        drawCircle(BoardPalette.Mark, radius, center, style = Stroke(length(MARK_OUTLINE * 0.8f)))
        drawMark(star(center, outer = 0.22f, inner = 0.07f))
    }

    private fun DrawScope.drawRocketMarks(vertical: Boolean) {
        rotate(if (vertical) QUARTER_TURN_DEGREES else 0f, pivot = point(0.5f, MARK_CENTER_Y)) {
            val marks = Path().apply {
                for (y in ROCKET_STRIPES) {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(point(0.25f, y - ROCKET_STRIPE_HALF), point(0.75f, y + ROCKET_STRIPE_HALF)),
                            cornerRadius = CornerRadius(length(ROCKET_STRIPE_HALF)),
                        ),
                    )
                }
            }
            drawMark(marks)
            drawMark(polygon(0.2f, 0.4f, 0.06f, MARK_CENTER_Y, 0.2f, 0.7f))
            drawMark(polygon(0.8f, 0.4f, 0.94f, MARK_CENTER_Y, 0.8f, 0.7f))
        }
    }

    private fun DrawScope.drawBombMarks() {
        val center = point(0.5f, MARK_CENTER_Y)
        drawCircle(BoardPalette.MarkOutline, length(BOMB_RING_RADIUS), center, style = Stroke(length(BOMB_RING_WIDTH * 1.8f)))
        drawCircle(BoardPalette.Mark, length(BOMB_RING_RADIUS), center, style = Stroke(length(BOMB_RING_WIDTH)))
        drawMark(star(center, outer = 0.15f, inner = 0.05f))
    }

    /** White mark with a dark rim, readable on every fruit colour. */
    private fun DrawScope.drawMark(path: Path) {
        drawPath(path, BoardPalette.MarkOutline, style = Stroke(length(MARK_OUTLINE)))
        drawPath(path, BoardPalette.Mark)
    }

    private fun DrawScope.drawBerry(colors: FruitColors, centerX: Float, centerY: Float, radius: Float) {
        val center = point(centerX, centerY)
        val berry = Path().apply { addOval(Rect(center = center, radius = length(radius))) }
        fillBody(berry, colors, light = point(centerX - radius * 0.4f, centerY - radius * 0.4f), radius = radius * 1.6f)
        drawShine(
            left = centerX - radius * 0.6f,
            top = centerY - radius * 0.65f,
            width = radius * 0.5f,
            height = radius * 0.3f,
            degrees = -35f,
        )
    }

    private fun DrawScope.fillBody(path: Path, colors: FruitColors, light: Offset, radius: Float) {
        drawPath(
            path,
            Brush.radialGradient(
                0f to colors.light,
                GRADIENT_BODY_STOP to colors.base,
                1f to colors.dark,
                center = light,
                radius = length(radius),
            ),
        )
        drawPath(path, colors.dark, style = Stroke(length(OUTLINE_WIDTH)))
    }

    private fun DrawScope.drawLeaf(startX: Float, startY: Float, endX: Float, endY: Float) {
        val start = point(startX, startY)
        val end = point(endX, endY)
        val middleX = (start.x + end.x) / 2
        val middleY = (start.y + end.y) / 2
        val sideX = -(end.y - start.y) * LEAF_WIDTH
        val sideY = (end.x - start.x) * LEAF_WIDTH
        val leaf = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(middleX + sideX, middleY + sideY, end.x, end.y)
            quadraticTo(middleX - sideX, middleY - sideY, start.x, start.y)
            close()
        }
        drawPath(leaf, Brush.linearGradient(listOf(BoardPalette.Leaf, BoardPalette.LeafDark), start, end))
        drawPath(leaf, BoardPalette.LeafDark, style = Stroke(length(OUTLINE_WIDTH * 0.8f)))
        drawLine(BoardPalette.LeafDark, start, end, strokeWidth = length(OUTLINE_WIDTH * 0.6f))
    }

    private fun DrawScope.drawShine(left: Float, top: Float, width: Float, height: Float, degrees: Float) {
        rotate(degrees, pivot = point(left + width / 2, top + height / 2)) {
            drawOval(BoardPalette.Shine, topLeft = point(left, top), size = Size(length(width), length(height)))
        }
    }

    private fun DrawScope.drawGroundShadow(centerX: Float, width: Float) {
        drawOval(
            BoardPalette.Shadow,
            topLeft = point(centerX - width / 2, SHADOW_TOP),
            size = Size(length(width), length(SHADOW_HEIGHT)),
        )
    }

    /** A closed path through (x, y) pairs given as fractions of the square. */
    private fun DrawScope.polygon(vararg coordinates: Float): Path = Path().apply {
        moveTo(length(coordinates[0]), length(coordinates[1]))
        for (index in 2 until coordinates.size step 2) lineTo(length(coordinates[index]), length(coordinates[index + 1]))
        close()
    }

    private fun DrawScope.star(center: Offset, outer: Float, inner: Float): Path =
        starPath(center, length(outer), length(inner), STAR_CORNERS)

    private fun DrawScope.point(x: Float, y: Float): Offset = Offset(length(x), length(y))

    private fun DrawScope.length(fraction: Float): Float = fraction * size.minDimension

    private const val OUTLINE_WIDTH = 0.025f
    private const val DETAIL_WIDTH = 0.025f
    private const val DETAIL_ALPHA = 0.45f
    private const val STEM_WIDTH = 0.05f
    private const val LEAF_WIDTH = 0.32f
    private const val SHADOW_TOP = 0.84f
    private const val SHADOW_HEIGHT = 0.1f
    private const val GRADIENT_BODY_STOP = 0.45f
    private const val GRAPE_RADIUS = 0.125f
    private val GRAPE_BERRIES = floatArrayOf(0.27f, 0.37f, 0.5f, 0.37f, 0.73f, 0.37f, 0.385f, 0.56f, 0.615f, 0.56f, 0.5f, 0.75f)
    private const val CHERRY_RADIUS = 0.2f
    private const val LEMON_TILT_DEGREES = -18f
    private const val LEMON_TIP_RADIUS = 0.045f
    private const val RAINBOW_RADIUS = 0.37f
    private const val MARK_CENTER_Y = 0.55f
    private const val MARK_OUTLINE = 0.05f
    private val ROCKET_STRIPES = floatArrayOf(0.48f, 0.62f)
    private const val ROCKET_STRIPE_HALF = 0.035f
    private const val BOMB_RING_RADIUS = 0.42f
    private const val BOMB_RING_WIDTH = 0.045f
    private const val STAR_CORNERS = 4
    private const val QUARTER_TURN_DEGREES = 90f
}
