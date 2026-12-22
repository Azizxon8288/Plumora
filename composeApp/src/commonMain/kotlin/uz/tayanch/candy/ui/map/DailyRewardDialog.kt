package uz.tayanch.candy.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_claim
import uz.tayanch.candy.resources.action_close
import uz.tayanch.candy.resources.daily_reward_come_back
import uz.tayanch.candy.resources.daily_reward_day
import uz.tayanch.candy.resources.daily_reward_message
import uz.tayanch.candy.resources.daily_reward_received
import uz.tayanch.candy.resources.daily_reward_title
import uz.tayanch.candy.ui.components.PlumoraDialog
import uz.tayanch.candy.ui.components.RewardView
import uz.tayanch.candy.ui.theme.UiConfig

/**
 * The 7 gifts of the cycle; the next one is framed, those already taken in this cycle are
 * faded. One gift a day.
 */
@Composable
fun DailyRewardDialog(
    state: DailyRewardUi,
    onClaim: () -> Unit,
    onDismiss: () -> Unit,
) {
    val message = when {
        state.claimed != null -> Res.string.daily_reward_received
        state.canClaim -> Res.string.daily_reward_message
        else -> Res.string.daily_reward_come_back
    }
    PlumoraDialog(
        title = stringResource(Res.string.daily_reward_title),
        message = stringResource(message),
        confirmText = stringResource(if (state.canClaim) Res.string.action_claim else Res.string.action_close),
        onConfirm = if (state.canClaim) onClaim else onDismiss,
        onDismiss = onDismiss,
        dismissText = if (state.canClaim) stringResource(Res.string.action_close) else null,
    ) {
        state.rewards.indices.chunked(DAYS_PER_ROW).forEach { days ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
                modifier = Modifier.fillMaxWidth(),
            ) {
                days.forEach { day ->
                    DayTile(
                        day = day,
                        state = state,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(DAYS_PER_ROW - days.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayTile(day: Int, state: DailyRewardUi, modifier: Modifier) {
    val isNext = day == state.nextIndex
    // Days before the next one were taken in this cycle; with the gift just received the
    // framed day is the one taken today.
    val isTaken = day < state.nextIndex || (isNext && state.claimed != null)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isNext) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = if (isNext) BorderStroke(UiConfig.CardBorderWidth, MaterialTheme.colorScheme.secondary) else null,
        modifier = modifier.alpha(if (isTaken && !isNext) TAKEN_ALPHA else 1f),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
            modifier = Modifier.padding(vertical = UiConfig.PanelSpacing, horizontal = UiConfig.SmallSpacing),
        ) {
            Text(
                text = stringResource(Res.string.daily_reward_day, day + 1),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
            RewardView(state.rewards[day], iconSize = UiConfig.DailyTileIconSize)
        }
    }
}

private const val DAYS_PER_ROW = 4
private const val TAKEN_ALPHA = 0.45f
