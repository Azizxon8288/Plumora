package uz.tayanch.candy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.ui.theme.UiConfig

/**
 * All the stars of a level in a row, the first [stars] of them gold. The middle star is the
 * largest and the side ones sit a little lower, like a crown. With [animate] the gold stars pop
 * in one by one; the pop is read in the graphics layer, so it does not recompose the row.
 */
@Composable
fun StarRow(stars: Int, starSize: Dp, modifier: Modifier = Modifier, animate: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
        modifier = modifier,
    ) {
        val middle = if (GameConfig.MAX_STARS % 2 == 1) GameConfig.MAX_STARS / 2 else NO_MIDDLE
        repeat(GameConfig.MAX_STARS) { index ->
            val isMiddle = index == middle
            Box(
                modifier = Modifier
                    .padding(top = if (isMiddle) 0.dp else starSize * UiConfig.ResultSideStarDropShare)
                    .size(if (isMiddle) starSize else starSize * UiConfig.ResultSideStarScale),
            ) {
                StarIcon(filled = false, modifier = Modifier.fillMaxSize())
                if (index < stars) {
                    val pop = remember { Animatable(if (animate) 0f else 1f) }
                    if (animate) {
                        LaunchedEffect(pop) {
                            delay(UiConfig.StarPopFirstDelayMillis + index * UiConfig.StarPopStepMillis)
                            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                        }
                    }
                    StarIcon(
                        filled = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val value = pop.value
                                scaleX = value
                                scaleY = value
                                alpha = value.coerceIn(0f, 1f)
                            },
                    )
                }
            }
        }
    }
}

private const val NO_MIDDLE = -1
