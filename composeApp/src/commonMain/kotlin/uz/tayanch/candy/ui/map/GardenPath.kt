package uz.tayanch.candy.ui.map

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.audio.withClickSound
import uz.tayanch.candy.data.progress.GardenConfig
import uz.tayanch.candy.data.progress.GardenFeature
import uz.tayanch.candy.data.progress.GardenProgress
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.garden_progress_description
import uz.tayanch.candy.resources.garden_restored_description
import uz.tayanch.candy.resources.goal_count
import uz.tayanch.candy.resources.level_locked_description
import uz.tayanch.candy.resources.level_node_description
import uz.tayanch.candy.ui.components.LockIcon
import uz.tayanch.candy.ui.components.StarIcon
import uz.tayanch.candy.ui.theme.GardenArtPalette
import uz.tayanch.candy.ui.theme.MapPalette
import uz.tayanch.candy.ui.theme.UiConfig
import uz.tayanch.candy.ui.theme.withFontScaleAtMost
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The garden path: level 1 at the bottom, one stone per row, the path winding up between
 * bushes. Every row draws its own piece of the path, from the middle between it and the row
 * below to the middle between it and the row above, so the pieces meet without gaps.
 * The list opens at the current level.
 */
@Composable
fun GardenPath(
    nodes: List<MapNode>,
    currentLevel: Int,
    reduceEffects: Boolean,
    onSelect: (Int) -> Unit,
    onSelectGarden: (GardenFeature) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val currentIndex = currentLevel - GameConfig.FIRST_LEVEL_NUMBER
    LaunchedEffect(currentIndex) {
        listState.scrollToItem((currentIndex - UiConfig.MapScrollRowsBelowCurrent).coerceAtLeast(0))
    }
    LazyColumn(
        state = listState,
        reverseLayout = true,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = UiConfig.MapRowHeight, bottom = UiConfig.MapBottomPadding),
    ) {
        itemsIndexed(nodes, key = { _, node -> node.number }) { index, node ->
            PathRow(
                index = index,
                isFirst = index == 0,
                isLast = index == nodes.lastIndex,
                node = node,
                reduceEffects = reduceEffects,
                onSelect = onSelect,
                onSelectGarden = onSelectGarden,
            )
        }
    }
}

@Composable
private fun PathRow(
    index: Int,
    isFirst: Boolean,
    isLast: Boolean,
    node: MapNode,
    reduceEffects: Boolean,
    onSelect: (Int) -> Unit,
    onSelectGarden: (GardenFeature) -> Unit,
) {
    val garden = node.garden
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(UiConfig.MapRowHeight)
            .drawWithCache {
                val width = size.width
                val height = size.height
                // Bottom of the row is half a step below this stone, top half a step above.
                val from = if (isFirst) 0f else -HALF_STEP
                val to = if (isLast) 0f else HALF_STEP
                val path = Path().apply {
                    for (segment in 0..UiConfig.MapPathSegments) {
                        val step = from + (to - from) * segment / UiConfig.MapPathSegments
                        val x = pathX(index + step, width)
                        val y = height / 2 - step * height
                        if (segment == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                val pathWidth = UiConfig.MapPathWidth.toPx()
                // Flat ends: the pieces of neighbouring rows meet edge to edge without overlapping.
                val edge = Stroke(pathWidth + 2 * UiConfig.MapPathEdgeWidth.toPx(), cap = StrokeCap.Butt, join = StrokeJoin.Round)
                val stone = Stroke(pathWidth, cap = StrokeCap.Butt, join = StrokeJoin.Round)
                // A bush on the side away from the stone, its size varying from row to row; the
                // last stone of a chapter has its garden piece there instead.
                val hasBush = garden == null
                val bushX = sideX(index, width, BUSH_SIDE)
                val bushY = height * BUSH_HEIGHT
                val bushRadius = height * (BUSH_RADIUS + BUSH_RADIUS_STEP * (index % BUSH_SIZES))
                val hasBlossom = index % BLOSSOM_EVERY == 0
                onDrawBehind {
                    drawPath(path, MapPalette.PathEdge, style = edge)
                    drawPath(path, MapPalette.Path, style = stone)
                    if (!hasBush) return@onDrawBehind
                    drawCircle(MapPalette.BushDark, bushRadius, center = Offset(bushX, bushY))
                    drawCircle(MapPalette.Bush, bushRadius * BUSH_LOBE, center = Offset(bushX - bushRadius * BUSH_LOBE_SHIFT, bushY - bushRadius * BUSH_LOBE_SHIFT))
                    drawCircle(MapPalette.Bush, bushRadius * BUSH_LOBE, center = Offset(bushX + bushRadius * BUSH_LOBE_SHIFT, bushY - bushRadius * BUSH_LOBE_SHIFT / 2))
                    if (hasBlossom) {
                        drawCircle(MapPalette.Blossom, bushRadius * BLOSSOM, center = Offset(bushX, bushY - bushRadius * BUSH_LOBE_SHIFT))
                        drawCircle(MapPalette.Blossom, bushRadius * BLOSSOM, center = Offset(bushX + bushRadius * BUSH_LOBE_SHIFT, bushY + bushRadius * BLOSSOM))
                    }
                }
            },
    ) {
        if (garden != null) {
            GardenSpot(
                garden = garden,
                onSelect = onSelectGarden,
                modifier = Modifier.besidePath(index),
            )
        }
        LevelStone(
            node = node,
            reduceEffects = reduceEffects,
            onSelect = onSelect,
            modifier = Modifier.onPath(index),
        )
        if (node.isUnlocked && !node.isCurrent) {
            val stoneSize = UiConfig.MapNodeSize
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.onPath(index, yOffset = stoneSize / 2),
            ) {
                repeat(GameConfig.MAX_STARS) { star ->
                    StarIcon(filled = star < node.stars, modifier = Modifier.size(UiConfig.MapNodeStarSize))
                }
            }
        }
    }
}

@Composable
private fun LevelStone(
    node: MapNode,
    reduceEffects: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
) {
    val description = if (node.isUnlocked) {
        stringResource(Res.string.level_node_description, node.number, node.stars, GameConfig.MAX_STARS)
    } else {
        stringResource(Res.string.level_locked_description, node.number)
    }
    val stoneSize = if (node.isCurrent) UiConfig.MapCurrentNodeSize else UiConfig.MapNodeSize
    val onClick = withClickSound { onSelect(node.number) }
    val color = when {
        node.isCurrent -> MapPalette.NodeCurrent
        node.isUnlocked -> MapPalette.NodeDone
        else -> MapPalette.NodeLocked
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (node.isCurrent && !reduceEffects) Modifier.pulse() else Modifier)
            .size(stoneSize)
            .clip(CircleShape)
            .background(color)
            .border(UiConfig.CardBorderWidth, MapPalette.NodeRing, CircleShape)
            .clickable(enabled = node.isUnlocked, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        if (node.isUnlocked) {
            Text(
                text = node.number.toString(),
                style = MaterialTheme.typography.titleLarge.withFontScaleAtMost(),
                maxLines = 1,
                fontWeight = FontWeight.ExtraBold,
                color = MapPalette.NodeText,
            )
        } else {
            LockIcon(Modifier.size(UiConfig.MapLockSize))
        }
    }
}

/**
 * A garden piece: in colour once restored, otherwise faded, with the stars its chapter has out
 * of those it needs. A tap opens its dialog.
 */
@Composable
private fun GardenSpot(garden: GardenProgress, onSelect: (GardenFeature) -> Unit, modifier: Modifier) {
    val name = stringResource(gardenName(garden.feature))
    val description = if (garden.restored) {
        stringResource(Res.string.garden_restored_description, name)
    } else {
        stringResource(Res.string.garden_progress_description, name, garden.stars, GardenConfig.STARS_TO_RESTORE)
    }
    val onClick = withClickSound { onSelect(garden.feature) }
    Box(
        modifier = modifier
            .size(UiConfig.MapGardenSize)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        GardenArt(garden.feature, restored = garden.restored, modifier = Modifier.fillMaxSize())
        if (!garden.restored) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .background(GardenArtPalette.Chip, CircleShape)
                    .padding(UiConfig.MapGardenChipPadding),
            ) {
                StarIcon(filled = true, modifier = Modifier.size(UiConfig.MapGardenChipIconSize))
                Text(
                    text = stringResource(
                        Res.string.goal_count,
                        garden.stars.coerceAtMost(GardenConfig.STARS_TO_RESTORE),
                        GardenConfig.STARS_TO_RESTORE,
                    ),
                    style = MaterialTheme.typography.labelMedium.withFontScaleAtMost(),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** The current stone breathes gently; the scale is read in the draw phase only. */
@Composable
private fun Modifier.pulse(): Modifier {
    val transition = rememberInfiniteTransition()
    val scale = transition.animateFloat(
        initialValue = 1f,
        targetValue = UiConfig.MapPulseScale,
        animationSpec = infiniteRepeatable(tween(UiConfig.MapPulseMillis), RepeatMode.Reverse),
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Places the element on the path of row [index], centred on it, [yOffset] below the row's
 * middle. The element takes the whole row, so only its content is touchable.
 */
private fun Modifier.onPath(index: Int, yOffset: Dp = 0.dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) {
        val x = pathX(index.toFloat(), constraints.maxWidth.toFloat()) - placeable.width / 2f
        val y = if (yOffset == 0.dp) {
            (constraints.maxHeight - placeable.height) / 2f
        } else {
            constraints.maxHeight / 2f + yOffset.toPx() - placeable.height / 2f
        }
        placeable.place(x.roundToInt(), y.roundToInt())
    }
}

/** Places the element in the middle of row [index], on the side away from its stone. */
private fun Modifier.besidePath(index: Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) {
        val x = sideX(index, constraints.maxWidth.toFloat(), UiConfig.MapGardenSide) - placeable.width / 2f
        val y = (constraints.maxHeight - placeable.height) / 2f
        placeable.place(x.roundToInt(), y.roundToInt())
    }
}

/** A point [side] (share of the width) in from the edge away from row [index]'s stone. */
private fun sideX(index: Int, width: Float, side: Float): Float {
    val stoneOnRight = pathX(index.toFloat(), width) > width / 2
    return if (stoneOnRight) width * side else width * (1 - side)
}

/** Where the path crosses row [position] (fractions between rows too) on a map [width] wide. */
private fun pathX(position: Float, width: Float): Float =
    width / 2 + width / 2 * UiConfig.MapPathSwing * sin(position * UiConfig.MapPathTurn)

private const val HALF_STEP = 0.5f
private const val BUSH_SIDE = 0.16f
private const val BUSH_HEIGHT = 0.55f
private const val BUSH_RADIUS = 0.13f
private const val BUSH_RADIUS_STEP = 0.03f
private const val BUSH_SIZES = 3
private const val BUSH_LOBE = 0.7f
private const val BUSH_LOBE_SHIFT = 0.55f
private const val BLOSSOM = 0.22f
private const val BLOSSOM_EVERY = 2
