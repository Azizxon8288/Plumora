package uz.tayanch.candy.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import org.jetbrains.compose.resources.StringResource
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.LevelGoal
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.Special
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.goal_crates
import uz.tayanch.candy.resources.goal_ice
import uz.tayanch.candy.resources.goal_score
import uz.tayanch.candy.resources.piece_apricot
import uz.tayanch.candy.resources.piece_cherry
import uz.tayanch.candy.resources.piece_grape
import uz.tayanch.candy.resources.piece_lemon
import uz.tayanch.candy.resources.piece_plum
import uz.tayanch.candy.resources.piece_pomegranate
import uz.tayanch.candy.ui.components.StarIcon
import uz.tayanch.candy.ui.game.board.BlockerRenderer
import uz.tayanch.candy.ui.game.board.BoardPalette
import uz.tayanch.candy.ui.game.board.PieceRenderer
import kotlin.math.roundToInt

/** The picture of [goal]: its piece, ice, a crate, or a star for score. */
@Composable
internal fun GoalIcon(goal: LevelGoal, pieces: PieceRenderer, blockers: BlockerRenderer, modifier: Modifier) {
    when (goal) {
        is LevelGoal.Collect -> Canvas(modifier) {
            with(pieces) { drawPiece(goal.type, Special.NONE, Offset.Zero, size.minDimension.roundToInt(), alpha = 1f) }
        }
        // Ice is see-through, so the icon shows it on a board cell, as on the board, or it fades
        // into a light background.
        is LevelGoal.ClearIce -> Canvas(modifier) {
            drawRoundRect(BoardPalette.TileFrame, cornerRadius = CornerRadius(size.minDimension * ICE_ICON_CORNER))
            with(blockers) { drawIce(GameConfig.MAX_ICE_LAYERS, Offset.Zero, size.minDimension.roundToInt()) }
        }
        is LevelGoal.BreakCrates -> Canvas(modifier) {
            with(blockers) { drawCrate(GameConfig.MAX_CRATE_LAYERS, Offset.Zero, size.minDimension.roundToInt()) }
        }
        is LevelGoal.ReachScore -> StarIcon(filled = true, modifier = modifier)
    }
}

internal fun goalName(goal: LevelGoal): StringResource = when (goal) {
    is LevelGoal.Collect -> pieceName(goal.type)
    is LevelGoal.ClearIce -> Res.string.goal_ice
    is LevelGoal.BreakCrates -> Res.string.goal_crates
    is LevelGoal.ReachScore -> Res.string.goal_score
}

internal fun pieceName(type: PieceType): StringResource = when (type) {
    PieceType.POMEGRANATE -> Res.string.piece_pomegranate
    PieceType.GRAPE -> Res.string.piece_grape
    PieceType.APRICOT -> Res.string.piece_apricot
    PieceType.LEMON -> Res.string.piece_lemon
    PieceType.CHERRY -> Res.string.piece_cherry
    PieceType.PLUM -> Res.string.piece_plum
}

/** The corner of the cell behind the ice icon, as a share of its side. */
private const val ICE_ICON_CORNER = 0.16f
