package uz.tayanch.candy.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.audio.withClickSound
import uz.tayanch.candy.data.progress.ProgressConfig
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_settings
import uz.tayanch.candy.resources.daily_reward_title
import uz.tayanch.candy.resources.map_coins_description
import uz.tayanch.candy.resources.map_lives_description
import uz.tayanch.candy.resources.map_lives_full
import uz.tayanch.candy.resources.map_next_life
import uz.tayanch.candy.ui.components.CoinIcon
import uz.tayanch.candy.ui.components.GiftIcon
import uz.tayanch.candy.ui.components.HeartIcon
import uz.tayanch.candy.ui.components.SettingsIcon
import uz.tayanch.candy.ui.components.formatCountdown
import uz.tayanch.candy.ui.theme.MapPalette
import uz.tayanch.candy.ui.theme.UiConfig
import uz.tayanch.candy.ui.theme.withFontScaleAtMost

/** Lives with the time to the next one, coins, the daily gift and settings. */
@Composable
fun MapTopBar(
    lives: Int,
    millisToNextLife: Long?,
    coins: Int,
    dailyRewardReady: Boolean,
    onOpenDailyReward: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = UiConfig.HeaderMinHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
    ) {
        val livesText = millisToNextLife?.let(::formatCountdown) ?: stringResource(Res.string.map_lives_full)
        val livesDescription = stringResource(Res.string.map_lives_description, lives, ProgressConfig.MAX_LIVES) +
            (millisToNextLife?.let { ". " + stringResource(Res.string.map_next_life, formatCountdown(it)) } ?: "")
        CounterChip(
            icon = { HeartIcon(Modifier.size(UiConfig.MapTopBarIconSize)) },
            value = lives.toString(),
            detail = livesText,
            description = livesDescription,
        )
        CounterChip(
            icon = { CoinIcon(Modifier.size(UiConfig.MapTopBarIconSize)) },
            value = coins.toString(),
            detail = null,
            description = stringResource(Res.string.map_coins_description, coins),
        )
        Spacer(Modifier.weight(1f))
        val giftDescription = stringResource(Res.string.daily_reward_title)
        IconButton(onClick = withClickSound(onOpenDailyReward), modifier = Modifier.semantics { contentDescription = giftDescription }) {
            Box {
                GiftIcon(Modifier.size(UiConfig.MapTopBarIconSize))
                if (dailyRewardReady) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(UiConfig.MapBadgeSize)
                            .background(MapPalette.NodeCurrent, CircleShape),
                    )
                }
            }
        }
        val settingsDescription = stringResource(Res.string.action_settings)
        IconButton(onClick = withClickSound(onOpenSettings), modifier = Modifier.semantics { contentDescription = settingsDescription }) {
            SettingsIcon(Modifier.size(UiConfig.MapTopBarIconSize))
        }
    }
}

@Composable
private fun CounterChip(
    icon: @Composable () -> Unit,
    value: String,
    detail: String?,
    description: String,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = UiConfig.PanelShadowElevation,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
            modifier = Modifier.padding(horizontal = UiConfig.PanelSpacing, vertical = UiConfig.SmallSpacing),
        ) {
            icon()
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.withFontScaleAtMost(),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium.withFontScaleAtMost(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
