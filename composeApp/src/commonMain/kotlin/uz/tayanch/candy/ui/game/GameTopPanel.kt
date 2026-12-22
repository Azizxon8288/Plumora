package uz.tayanch.candy.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.audio.withClickSound
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.engine.LevelGoal
import uz.tayanch.candy.engine.StarScores
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_pause
import uz.tayanch.candy.resources.game_moves
import uz.tayanch.candy.resources.game_score
import uz.tayanch.candy.resources.goal_count
import uz.tayanch.candy.resources.goal_description
import uz.tayanch.candy.resources.level_title
import uz.tayanch.candy.resources.stars_description
import uz.tayanch.candy.ui.game.board.BlockerRenderer
import uz.tayanch.candy.ui.game.board.HudState
import uz.tayanch.candy.ui.game.board.PieceRenderer
import uz.tayanch.candy.ui.game.board.starPath
import uz.tayanch.candy.ui.theme.UiConfig
import uz.tayanch.candy.ui.theme.withFontScaleAtMost
import kotlin.math.min

/**
 * The panel above the board: pause, level, moves left, score, goals and the star bar.
 * Each number is read by its own small composable, so a changing score recomposes only
 * the score text, and the star bar only redraws.
 */
@Composable
fun GameTopPanel(
    levelNumber: Int,
    level: Level,
    hud: HudState,
    pieces: PieceRenderer,
    blockers: BlockerRenderer,
    pauseEnabled: Boolean,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = UiConfig.PanelShadowElevation,
    ) {
        Column(
            modifier = Modifier.padding(UiConfig.PanelPadding),
            verticalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiConfig.ItemSpacing),
            ) {
                PauseButton(pauseEnabled, onPause)
                Text(
                    text = stringResource(Res.string.level_title, levelNumber),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                HudNumber(label = stringResource(Res.string.game_moves), value = hud.movesLeft)
                HudNumber(label = stringResource(Res.string.game_score), value = hud.score)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiConfig.GoalSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                level.goals.forEachIndexed { index, goal ->
                    GoalChip(goal, hud.goals, index, pieces, blockers)
                }
            }
            StarBar(
                score = hud.score,
                stars = level.starScores,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(UiConfig.StarBarHeight),
            )
        }
    }
}

@Composable
private fun HudNumber(label: String, value: IntState) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.withFontScaleAtMost(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value.intValue.toString(),
            style = MaterialTheme.typography.titleLarge.withFontScaleAtMost(),
            maxLines = 1,
        )
    }
}

@Composable
private fun PauseButton(enabled: Boolean, onPause: () -> Unit) {
    val label = stringResource(Res.string.action_pause)
    val color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    IconButton(
        onClick = withClickSound(onPause),
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = label },
    ) {
        Canvas(Modifier.size(UiConfig.PauseIconSize)) {
            val barWidth = size.width * PAUSE_BAR_SHARE
            val corner = CornerRadius(barWidth / 2)
            drawRoundRect(color, Offset(size.width * PAUSE_BAR_INSET, 0f), Size(barWidth, size.height), corner)
            drawRoundRect(
                color,
                Offset(size.width * (1 - PAUSE_BAR_INSET) - barWidth, 0f),
                Size(barWidth, size.height),
                corner,
            )
        }
    }
}

@Composable
private fun GoalChip(
    goal: LevelGoal,
    goals: SnapshotStateList<Int>,
    index: Int,
    pieces: PieceRenderer,
    blockers: BlockerRenderer,
) {
    val current = min(goals[index], goal.target)
    val complete = current >= goal.target
    val description = stringResource(Res.string.goal_description, stringResource(goalName(goal)), current, goal.target)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        GoalIcon(goal, pieces, blockers, Modifier.size(UiConfig.GoalIconSize))
        if (complete) {
            CheckMark(MaterialTheme.colorScheme.primary, Modifier.size(UiConfig.CheckMarkSize))
        } else {
            Text(
                text = stringResource(Res.string.goal_count, current, goal.target),
                style = MaterialTheme.typography.titleSmall.withFontScaleAtMost(),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CheckMark(color: Color, modifier: Modifier) {
    Spacer(
        modifier.drawWithCache {
            val check = Path().apply {
                moveTo(size.width * CHECK_START_X, size.height * CHECK_START_Y)
                lineTo(size.width * CHECK_MIDDLE_X, size.height * CHECK_MIDDLE_Y)
                lineTo(size.width * CHECK_END_X, size.height * CHECK_END_Y)
            }
            val stroke = Stroke(size.minDimension * CHECK_STROKE_SHARE, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind { drawPath(check, color, style = stroke) }
        },
    )
}

/**
 * Progress towards three stars: the bar fills up to the three-star score, and each star turns
 * gold when its score is reached. The bar is drawn from the score in the draw phase; only the
 * screen reader text depends on it in composition.
 */
@Composable
private fun StarBar(score: IntState, stars: StarScores, modifier: Modifier) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val fillColor = MaterialTheme.colorScheme.secondary
    val starOff = MaterialTheme.colorScheme.outlineVariant
    val outline = MaterialTheme.colorScheme.onSecondaryContainer
    // Composition only needs the number of stars reached, not every new score.
    val starsReached by remember(score, stars) { derivedStateOf { stars.starsFor(score.intValue) } }
    val description = stringResource(Res.string.stars_description, starsReached, GameConfig.MAX_STARS)
    val thresholds = remember(stars) { intArrayOf(stars.oneStar, stars.twoStars, stars.threeStars) }
    Spacer(
        modifier
            .semantics { contentDescription = description }
            .drawWithCache {
                val starSize = size.height
                val star = starPath(Offset(starSize / 2, starSize / 2), starSize / 2, starSize * STAR_INNER_SHARE, STAR_CORNERS)
                val starStroke = Stroke(starSize * STAR_OUTLINE_SHARE, join = StrokeJoin.Round)
                val barHeight = size.height * UiConfig.StarBarThickness
                val barTop = (size.height - barHeight) / 2
                val corner = CornerRadius(barHeight / 2)
                onDrawBehind {
                    val value = score.intValue
                    val progress = (value.toFloat() / stars.threeStars).coerceIn(0f, 1f)
                    drawRoundRect(trackColor, Offset(0f, barTop), Size(size.width, barHeight), corner)
                    drawRoundRect(fillColor, Offset(0f, barTop), Size(size.width * progress, barHeight), corner)
                    for (threshold in thresholds) {
                        val center = (size.width * threshold / stars.threeStars).coerceIn(starSize / 2, size.width - starSize / 2)
                        translate(left = center - starSize / 2) {
                            drawPath(star, if (value >= threshold) fillColor else starOff)
                            drawPath(star, outline, style = starStroke)
                        }
                    }
                }
            },
    )
}

private const val PAUSE_BAR_SHARE = 0.28f
private const val PAUSE_BAR_INSET = 0.12f
private const val STAR_CORNERS = 5
private const val STAR_INNER_SHARE = 0.22f
private const val STAR_OUTLINE_SHARE = 0.06f
private const val CHECK_STROKE_SHARE = 0.16f
private const val CHECK_START_X = 0.15f
private const val CHECK_START_Y = 0.55f
private const val CHECK_MIDDLE_X = 0.42f
private const val CHECK_MIDDLE_Y = 0.8f
private const val CHECK_END_X = 0.88f
private const val CHECK_END_Y = 0.22f
