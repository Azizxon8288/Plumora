package uz.tayanch.candy.ui.map

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_claim
import uz.tayanch.candy.resources.action_close
import uz.tayanch.candy.resources.daily_reward_come_back
import uz.tayanch.candy.resources.daily_reward_day
import uz.tayanch.candy.resources.daily_reward_message
import uz.tayanch.candy.resources.daily_reward_received
import uz.tayanch.candy.resources.daily_reward_title
import uz.tayanch.candy.ui.components.CheckIcon
import uz.tayanch.candy.ui.components.DialogTone
import uz.tayanch.candy.ui.components.GiftIcon
import uz.tayanch.candy.ui.components.PlumoraDialog
import uz.tayanch.candy.ui.components.RewardView
import uz.tayanch.candy.ui.theme.DialogPalette
import uz.tayanch.candy.ui.theme.UiConfig

/**
 * The 7 gifts of the cycle on framed tiles; the last gift of the cycle, the largest, takes the
 * free space at the end of its row. The next gift has a gold frame and breathes while it can be
 * claimed; the gifts already taken in this cycle are faded and ticked. One gift a day.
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
        tone = DialogTone.Saffron,
        emblem = { GiftIcon(Modifier.fillMaxSize()) },
    ) {
        val pulse = if (state.canClaim) rememberPulse() else null
        state.rewards.indices.chunked(DAYS_PER_ROW).forEach { days ->
            val freeCells = DAYS_PER_ROW - days.size
            Row(
                horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                days.forEach { day ->
                    val isLast = day == state.rewards.lastIndex
                    DayTile(
                        day = day,
                        state = state,
                        pulse = pulse,
                        modifier = Modifier
                            .weight(if (isLast) 1f + freeCells else 1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/** A scale that goes up and down for as long as it is shown; read it in the graphics layer. */
@Composable
private fun rememberPulse(): State<Float> = rememberInfiniteTransition(label = "dailyPulse").animateFloat(
    initialValue = 1f,
    targetValue = UiConfig.DailyPulseScale,
    animationSpec = infiniteRepeatable(tween(UiConfig.DailyPulseMillis), RepeatMode.Reverse),
    label = "dailyPulseScale",
)

@Composable
private fun DayTile(day: Int, state: DailyRewardUi, pulse: State<Float>?, modifier: Modifier) {
    val isNext = day == state.nextIndex
    // Days before the next one were taken in this cycle; with the gift just received the
    // framed day is the one taken today.
    val isTaken = day < state.nextIndex || (isNext && state.claimed != null)
    val isBig = day == state.rewards.lastIndex
    val shape = MaterialTheme.shapes.medium
    val background = if (isNext) MaterialTheme.colorScheme.secondaryContainer else DialogPalette.Tile
    val border = when {
        isNext -> BorderStroke(UiConfig.CardBorderWidth, MaterialTheme.colorScheme.secondary)
        isBig -> BorderStroke(UiConfig.CardBorderWidth, DialogPalette.Ornament)
        else -> BorderStroke(UiConfig.TileBorderWidth, DialogPalette.TileBorder)
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                if (isNext && pulse != null) {
                    scaleX = pulse.value
                    scaleY = pulse.value
                }
            }
            .background(background, shape)
            .border(border, shape),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing, Alignment.CenterVertically),
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(if (isTaken && !isNext) TAKEN_ALPHA else 1f)
                .padding(vertical = UiConfig.PanelSpacing, horizontal = UiConfig.SmallSpacing),
        ) {
            Text(
                text = stringResource(Res.string.daily_reward_day, day + 1),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isNext || isBig) FontWeight.ExtraBold else null,
                maxLines = 1,
            )
            RewardView(state.rewards[day], iconSize = UiConfig.DailyTileIconSize)
        }
        if (isTaken) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = UiConfig.DailyCheckOffset, y = -UiConfig.DailyCheckOffset)
                    .size(UiConfig.DailyCheckSize)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .padding(UiConfig.SmallSpacing),
            ) {
                CheckIcon(MaterialTheme.colorScheme.onPrimary, Modifier.fillMaxSize())
            }
        }
    }
}

private const val DAYS_PER_ROW = 4
private const val TAKEN_ALPHA = 0.45f
