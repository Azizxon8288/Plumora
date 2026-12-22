package uz.tayanch.candy.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_close
import uz.tayanch.candy.resources.action_play
import uz.tayanch.candy.resources.ad_extra_life
import uz.tayanch.candy.resources.level_best_score
import uz.tayanch.candy.resources.level_goals
import uz.tayanch.candy.resources.level_moves
import uz.tayanch.candy.resources.level_title
import uz.tayanch.candy.resources.no_lives_message
import uz.tayanch.candy.resources.stars_description
import uz.tayanch.candy.ui.components.PlumoraDialog
import uz.tayanch.candy.ui.components.RewardedAdButton
import uz.tayanch.candy.ui.components.StarRow
import uz.tayanch.candy.ui.components.formatCountdown
import uz.tayanch.candy.ui.game.GoalIcon
import uz.tayanch.candy.ui.game.board.BlockerRenderer
import uz.tayanch.candy.ui.game.board.VectorPieceRenderer
import uz.tayanch.candy.ui.theme.UiConfig

/** Before a level: its goals, moves and best result. Play needs a life. */
@Composable
fun LevelStartDialog(
    preview: LevelPreview,
    lives: Int,
    millisToNextLife: Long?,
    rewardedReady: Boolean,
    rewardedBusy: Boolean,
    onPlay: () -> Unit,
    onWatchAdForLife: () -> Unit,
    onDismiss: () -> Unit,
) {
    val pieces = remember { VectorPieceRenderer() }
    val blockers = remember { BlockerRenderer() }
    val stars = preview.record?.stars ?: 0
    PlumoraDialog(
        title = stringResource(Res.string.level_title, preview.number),
        message = null,
        confirmText = stringResource(Res.string.action_play),
        onConfirm = onPlay,
        onDismiss = onDismiss,
        dismissText = stringResource(Res.string.action_close),
        confirmEnabled = lives > 0,
    ) {
        val starsDescription = stringResource(Res.string.stars_description, stars, GameConfig.MAX_STARS)
        StarRow(
            stars = stars,
            starSize = UiConfig.DialogStarSize,
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = starsDescription },
        )
        Text(
            text = stringResource(Res.string.level_goals),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(UiConfig.GoalSpacing, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth(),
        ) {
            preview.level.goals.forEach { goal ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GoalIcon(goal, pieces, blockers, Modifier.size(UiConfig.DialogIconSize))
                    Text(text = goal.target.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(text = stringResource(Res.string.level_moves, preview.level.moveLimit), style = MaterialTheme.typography.bodyLarge)
        preview.record?.let { record ->
            Text(text = stringResource(Res.string.level_best_score, record.bestScore), style = MaterialTheme.typography.bodyLarge)
        }
        if (lives == 0 && millisToNextLife != null) {
            Text(
                text = stringResource(Res.string.no_lives_message, formatCountdown(millisToNextLife)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        if (lives == 0) {
            RewardedAdButton(
                text = stringResource(Res.string.ad_extra_life),
                ready = rewardedReady,
                busy = rewardedBusy,
                onClick = onWatchAdForLife,
            )
        }
    }
}
