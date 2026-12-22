package uz.tayanch.candy.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.ui.theme.UiConfig

/** All the stars of a level in a row, the first [stars] of them gold. */
@Composable
fun StarRow(stars: Int, starSize: Dp, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing, Alignment.CenterHorizontally),
        modifier = modifier,
    ) {
        repeat(GameConfig.MAX_STARS) { star ->
            StarIcon(filled = star < stars, modifier = Modifier.size(starSize))
        }
    }
}
