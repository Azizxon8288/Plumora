package uz.tayanch.candy.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.Special
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_close
import uz.tayanch.candy.resources.action_play
import uz.tayanch.candy.resources.ad_extra_life
import uz.tayanch.candy.resources.goal_description
import uz.tayanch.candy.resources.level_best_label
import uz.tayanch.candy.resources.level_best_score
import uz.tayanch.candy.resources.level_goals
import uz.tayanch.candy.resources.level_moves
import uz.tayanch.candy.resources.level_moves_label
import uz.tayanch.candy.resources.level_title
import uz.tayanch.candy.resources.no_lives_message
import uz.tayanch.candy.resources.stars_description
import uz.tayanch.candy.ui.components.DialogTone
import uz.tayanch.candy.ui.components.PlumoraDialog
import uz.tayanch.candy.ui.components.RewardedAdButton
import uz.tayanch.candy.ui.components.StarRow
import uz.tayanch.candy.ui.components.StatTile
import uz.tayanch.candy.ui.components.StatTileRow
import uz.tayanch.candy.ui.components.formatCountdown
import uz.tayanch.candy.ui.game.GoalIcon
import uz.tayanch.candy.ui.game.board.BlockerRenderer
import uz.tayanch.candy.ui.game.board.VectorPieceRenderer
import uz.tayanch.candy.ui.game.goalName
import uz.tayanch.candy.ui.theme.DialogPalette
import uz.tayanch.candy.ui.theme.UiConfig
import uz.tayanch.candy.ui.theme.withFontScaleAtMost
import kotlin.math.roundToInt

/**
 * Before a level: its best stars, its goals on framed tiles, the moves and the best score. The
 * plum of the game's icon sits in the medallion. Play needs a life; without one, the time to the
 * next life and a rewarded ad for one are offered.
 */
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
        tone = DialogTone.Ivory,
        emblem = {
            Canvas(Modifier.fillMaxSize()) {
                with(pieces) { drawPiece(PieceType.PLUM, Special.NONE, Offset.Zero, size.minDimension.roundToInt(), alpha = 1f) }
            }
        },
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
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth(),
        ) {
            preview.level.goals.forEach { goal ->
                val goalDescription = stringResource(Res.string.goal_description, stringResource(goalName(goal)), 0, goal.target)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
                    modifier = Modifier
                        .background(DialogPalette.Tile, MaterialTheme.shapes.medium)
                        .border(UiConfig.TileBorderWidth, DialogPalette.TileBorder, MaterialTheme.shapes.medium)
                        .padding(UiConfig.TilePadding)
                        .clearAndSetSemantics { contentDescription = goalDescription },
                ) {
                    GoalIcon(goal, pieces, blockers, Modifier.size(UiConfig.DialogIconSize))
                    Text(
                        text = goal.target.toString(),
                        style = MaterialTheme.typography.titleMedium.withFontScaleAtMost(),
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
        StatTileRow {
            StatTile(
                label = stringResource(Res.string.level_moves_label),
                value = preview.level.moveLimit.toString(),
                description = stringResource(Res.string.level_moves, preview.level.moveLimit),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            preview.record?.let { record ->
                StatTile(
                    label = stringResource(Res.string.level_best_label),
                    value = record.bestScore.toString(),
                    description = stringResource(Res.string.level_best_score, record.bestScore),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
        if (lives == 0 && millisToNextLife != null) {
            Text(
                text = stringResource(Res.string.no_lives_message, formatCountdown(millisToNextLife)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center,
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
