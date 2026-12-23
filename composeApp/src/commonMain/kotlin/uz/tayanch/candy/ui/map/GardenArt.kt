package uz.tayanch.candy.ui.map

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import org.jetbrains.compose.resources.StringResource
import uz.tayanch.candy.data.progress.GardenFeature
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.garden_apricot_tree
import uz.tayanch.candy.resources.garden_fountain
import uz.tayanch.candy.resources.garden_grape_arbor
import uz.tayanch.candy.resources.garden_pavilion
import uz.tayanch.candy.resources.garden_pomegranate_tree
import uz.tayanch.candy.resources.garden_pool
import uz.tayanch.candy.ui.theme.GardenArtPalette as P

/**
 * A garden piece, drawn from simple shapes like the icons. A piece not [restored] yet is shown
 * as a faded grey outline of itself. The shapes become paths once per size, so redrawing
 * allocates nothing.
 */
@Composable
fun GardenArt(feature: GardenFeature, restored: Boolean, modifier: Modifier = Modifier) {
    val parts = artOf(feature)
    Spacer(
        modifier.drawWithCache {
            val side = size.minDimension
            val scale = side / ART_UNITS
            val origin = Offset((size.width - side) / 2, (size.height - side) / 2)
            val paths = parts.map { it.toPath(scale, origin) }
            val colors = parts.map { it.color }
            val fade = if (restored) {
                null
            } else {
                Paint().apply {
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                    alpha = LOCKED_ALPHA
                }
            }
            val bounds = Rect(Offset.Zero, size)
            onDrawBehind {
                if (fade != null) drawContext.canvas.saveLayer(bounds, fade)
                for (index in paths.indices) drawPath(paths[index], colors[index])
                if (fade != null) drawContext.canvas.restore()
            }
        },
    )
}

fun gardenName(feature: GardenFeature): StringResource = when (feature) {
    GardenFeature.FOUNTAIN -> Res.string.garden_fountain
    GardenFeature.POMEGRANATE_TREE -> Res.string.garden_pomegranate_tree
    GardenFeature.GRAPE_ARBOR -> Res.string.garden_grape_arbor
    GardenFeature.PAVILION -> Res.string.garden_pavilion
    GardenFeature.APRICOT_TREE -> Res.string.garden_apricot_tree
    GardenFeature.POOL -> Res.string.garden_pool
}

/*
 * The pictures as tables of shapes on a grid of ART_UNITS × ART_UNITS, drawn in order, back to
 * front, like the path data of a vector drawable.
 */

private sealed interface Part {
    val color: Color
    fun toPath(scale: Float, origin: Offset): Path
}

/** A circle around ([x], [y]). */
private class Disc(val x: Float, val y: Float, val radius: Float, override val color: Color) : Part {
    override fun toPath(scale: Float, origin: Offset) = Path().apply {
        addOval(Rect(Offset(origin.x + x * scale, origin.y + y * scale), radius * scale))
    }
}

/** An oval inside the box from ([left], [top]) to ([right], [bottom]). */
private class Oval(val left: Float, val top: Float, val right: Float, val bottom: Float, override val color: Color) : Part {
    override fun toPath(scale: Float, origin: Offset) = Path().apply {
        addOval(Rect(origin.x + left * scale, origin.y + top * scale, origin.x + right * scale, origin.y + bottom * scale))
    }
}

/** A box from ([left], [top]) to ([right], [bottom]) with rounded corners. */
private class Block(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val corner: Float,
    override val color: Color,
) : Part {
    override fun toPath(scale: Float, origin: Offset) = Path().apply {
        addRoundRect(
            RoundRect(
                origin.x + left * scale,
                origin.y + top * scale,
                origin.x + right * scale,
                origin.y + bottom * scale,
                CornerRadius(corner * scale),
            ),
        )
    }
}

/** A closed polygon through the points, given as x, y pairs. */
private class Polygon(override val color: Color, vararg val points: Float) : Part {
    override fun toPath(scale: Float, origin: Offset) = Path().apply {
        moveTo(origin.x + points[0] * scale, origin.y + points[1] * scale)
        for (index in 2 until points.size step 2) lineTo(origin.x + points[index] * scale, origin.y + points[index + 1] * scale)
        close()
    }
}

private fun artOf(feature: GardenFeature): List<Part> = when (feature) {
    GardenFeature.FOUNTAIN -> FOUNTAIN
    GardenFeature.POMEGRANATE_TREE -> POMEGRANATE_TREE
    GardenFeature.GRAPE_ARBOR -> GRAPE_ARBOR
    GardenFeature.PAVILION -> PAVILION
    GardenFeature.APRICOT_TREE -> APRICOT_TREE
    GardenFeature.POOL -> POOL
}

private val GROUND_SHADOW = Oval(12f, 86f, 88f, 98f, P.Shadow)

/** A tree trunk with two branches, shared by the fruit trees. */
private val TRUNK = listOf(
    Polygon(P.Wood, 45f, 92f, 55f, 92f, 53f, 58f, 47f, 58f),
    Polygon(P.Wood, 47f, 68f, 50f, 65f, 35f, 52f, 33f, 55f),
    Polygon(P.Wood, 53f, 68f, 50f, 65f, 65f, 52f, 67f, 55f),
)

private val FOUNTAIN = listOf(
    GROUND_SHADOW,
    Oval(10f, 66f, 90f, 93f, P.StoneDark),
    Oval(10f, 61f, 90f, 85f, P.Stone),
    Oval(17f, 65f, 83f, 81f, P.Water),
    Oval(30f, 68f, 58f, 73f, P.WaterLight),
    Block(44f, 38f, 56f, 73f, 2f, P.StoneDark),
    Polygon(P.StoneDark, 30f, 38f, 70f, 38f, 60f, 48f, 40f, 48f),
    Oval(28f, 32f, 72f, 44f, P.Stone),
    Oval(34f, 34f, 66f, 41f, P.Water),
    Polygon(P.Water, 29f, 38f, 32f, 38f, 25f, 66f, 21f, 66f),
    Polygon(P.Water, 71f, 38f, 68f, 38f, 75f, 66f, 79f, 66f),
    Polygon(P.WaterLight, 47f, 36f, 53f, 36f, 51f, 12f, 49f, 12f),
    Disc(50f, 10f, 4f, P.WaterLight),
    Disc(38f, 22f, 3f, P.Water),
    Disc(62f, 22f, 3f, P.Water),
    Disc(42f, 14f, 2f, P.WaterLight),
    Disc(58f, 14f, 2f, P.WaterLight),
)

private val POMEGRANATE_TREE = listOf(GROUND_SHADOW) + TRUNK + listOf(
    Disc(50f, 38f, 27f, P.LeafDark),
    Disc(33f, 46f, 16f, P.Leaf),
    Disc(67f, 46f, 16f, P.Leaf),
    Disc(50f, 29f, 20f, P.Leaf),
    Disc(42f, 24f, 9f, P.LeafLight),
    Disc(35f, 49f, 6f, P.Pomegranate),
    Disc(63f, 40f, 6.5f, P.Pomegranate),
    Disc(52f, 55f, 5.5f, P.Pomegranate),
    Disc(45f, 32f, 5f, P.Pomegranate),
    Polygon(P.PomegranateDark, 33f, 44f, 37f, 44f, 35f, 41f),
    Polygon(P.PomegranateDark, 61f, 35f, 65f, 35f, 63f, 32f),
    Polygon(P.PomegranateDark, 50f, 51f, 54f, 51f, 52f, 48f),
    Polygon(P.PomegranateDark, 43f, 28f, 47f, 28f, 45f, 25f),
)

private val GRAPE_ARBOR = listOf(
    GROUND_SHADOW,
    Block(16f, 28f, 24f, 92f, 1.5f, P.Wood),
    Block(76f, 28f, 84f, 92f, 1.5f, P.Wood),
    Block(10f, 23f, 90f, 31f, 2f, P.WoodDark),
    Disc(20f, 52f, 6f, P.Leaf),
    Disc(80f, 62f, 6f, P.Leaf),
    Disc(20f, 23f, 9f, P.Leaf),
    Disc(34f, 19f, 10f, P.LeafDark),
    Disc(50f, 21f, 10f, P.Leaf),
    Disc(66f, 19f, 10f, P.LeafDark),
    Disc(80f, 23f, 9f, P.Leaf),
    Disc(42f, 29f, 7f, P.LeafLight),
    Disc(60f, 29f, 7f, P.LeafLight),
) + grapeBunch(36f) + grapeBunch(63f)

/** A bunch of grapes hanging from the arbor's beam, centred on [x]. */
private fun grapeBunch(x: Float): List<Part> = listOf(
    Disc(x - 5f, 38f, 4f, P.Grape),
    Disc(x, 38f, 4f, P.Grape),
    Disc(x + 5f, 38f, 4f, P.Grape),
    Disc(x - 2.5f, 44f, 4f, P.Grape),
    Disc(x + 2.5f, 44f, 4f, P.Grape),
    Disc(x, 50f, 4f, P.Grape),
    Disc(x - 1f, 37f, 1.5f, P.GrapeLight),
    Disc(x + 1.5f, 43f, 1.5f, P.GrapeLight),
)

private val PAVILION = listOf(
    GROUND_SHADOW,
    Block(10f, 80f, 90f, 91f, 1.5f, P.StoneDark),
    Block(12f, 76f, 88f, 82f, 1.5f, P.Stone),
    Block(30f, 72f, 70f, 77f, 1f, P.Rug),
    Block(18f, 46f, 23f, 77f, 1f, P.WoodLight),
    Block(38f, 46f, 43f, 77f, 1f, P.WoodLight),
    Block(57f, 46f, 62f, 77f, 1f, P.WoodLight),
    Block(77f, 46f, 82f, 77f, 1f, P.WoodLight),
    Block(16f, 44f, 25f, 48f, 1f, P.WoodDark),
    Block(36f, 44f, 45f, 48f, 1f, P.WoodDark),
    Block(55f, 44f, 64f, 48f, 1f, P.WoodDark),
    Block(75f, 44f, 84f, 48f, 1f, P.WoodDark),
    Block(12f, 38f, 88f, 46f, 1f, P.WoodDark),
    Polygon(P.Roof, 6f, 40f, 94f, 40f, 78f, 22f, 22f, 22f),
    Polygon(P.RoofLight, 6f, 40f, 94f, 40f, 92f, 37f, 8f, 37f),
    Block(22f, 19f, 78f, 24f, 2f, P.RoofDark),
    Polygon(P.Gold, 48f, 20f, 52f, 20f, 50f, 8f),
    Disc(50f, 15f, 3.5f, P.Gold),
)

private val APRICOT_TREE = listOf(GROUND_SHADOW) + TRUNK + listOf(
    Disc(50f, 40f, 27f, P.LeafDark),
    Disc(35f, 45f, 17f, P.Leaf),
    Disc(65f, 45f, 17f, P.Leaf),
    Disc(50f, 31f, 20f, P.Leaf),
    Disc(43f, 26f, 9f, P.LeafLight),
    Disc(38f, 47f, 5f, P.Apricot),
    Disc(61f, 37f, 5f, P.Apricot),
    Disc(54f, 53f, 5f, P.Apricot),
    Disc(46f, 34f, 4.5f, P.Apricot),
    Disc(69f, 50f, 4.5f, P.Apricot),
    Disc(37f, 46f, 1.6f, P.ApricotLight),
    Disc(60f, 36f, 1.6f, P.ApricotLight),
    Disc(53f, 52f, 1.6f, P.ApricotLight),
    Disc(30f, 35f, 2.5f, P.Blossom),
    Disc(67f, 27f, 2.5f, P.Blossom),
    Disc(57f, 22f, 2f, P.Blossom),
)

private val POOL = listOf(
    Block(26f, 34f, 31f, 54f, 1f, P.Wood),
    Disc(29f, 27f, 14f, P.LeafDark),
    Disc(25f, 22f, 7f, P.Leaf),
    Disc(80f, 46f, 9f, P.LeafDark),
    Disc(73f, 48f, 7f, P.Leaf),
    Block(8f, 52f, 92f, 92f, 10f, P.StoneDark),
    Block(8f, 50f, 92f, 87f, 10f, P.Stone),
    Block(14f, 55f, 86f, 82f, 7f, P.Water),
    Block(22f, 60f, 52f, 63f, 1.5f, P.WaterLight),
    Block(58f, 72f, 78f, 74.5f, 1.2f, P.WaterLight),
    Oval(56f, 58f, 71f, 64f, P.Leaf),
    Disc(63f, 60f, 2f, P.Blossom),
    Oval(24f, 70f, 36f, 75f, P.LeafLight),
)

private const val ART_UNITS = 100f
private const val LOCKED_ALPHA = 0.5f
