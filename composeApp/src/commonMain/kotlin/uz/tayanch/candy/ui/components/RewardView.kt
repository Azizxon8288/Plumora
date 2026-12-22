package uz.tayanch.candy.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import uz.tayanch.candy.data.progress.Reward
import uz.tayanch.candy.ui.theme.UiConfig

/** The coins and boosters of [reward], each as an icon with its amount. */
@Composable
fun RewardView(reward: Reward, iconSize: Dp, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing, Alignment.CenterHorizontally),
        modifier = modifier,
    ) {
        if (reward.coins > 0) {
            CoinIcon(Modifier.size(iconSize))
            Amount(reward.coins)
        }
        reward.boosters.forEach { (booster, count) ->
            BoosterIcon(booster, Modifier.size(iconSize))
            if (count > 1) Amount(count)
        }
    }
}

@Composable
private fun Amount(value: Int) {
    Text(text = value.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
}
