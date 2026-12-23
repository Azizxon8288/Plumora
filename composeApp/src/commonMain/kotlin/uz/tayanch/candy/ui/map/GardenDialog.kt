package uz.tayanch.candy.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.data.progress.GardenConfig
import uz.tayanch.candy.data.progress.GardenProgress
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_claim
import uz.tayanch.candy.resources.action_close
import uz.tayanch.candy.resources.garden_locked_message
import uz.tayanch.candy.resources.garden_progress_description
import uz.tayanch.candy.resources.garden_restored_info
import uz.tayanch.candy.resources.garden_restored_message
import uz.tayanch.candy.resources.garden_restored_title
import uz.tayanch.candy.resources.garden_reward_description
import uz.tayanch.candy.resources.garden_reward_label
import uz.tayanch.candy.resources.garden_stars_label
import uz.tayanch.candy.resources.goal_count
import uz.tayanch.candy.ui.components.CoinIcon
import uz.tayanch.candy.ui.components.DialogTone
import uz.tayanch.candy.ui.components.PlumoraDialog
import uz.tayanch.candy.ui.components.StarIcon
import uz.tayanch.candy.ui.components.StatTile
import uz.tayanch.candy.ui.theme.DialogPalette
import uz.tayanch.candy.ui.theme.UiConfig

/**
 * A garden piece's dialog. A [GardenDialogUi.celebrate]d piece appears in colour under turning
 * gold rays (unless effects are reduced) with its coins, which any way of closing the dialog
 * takes, so the celebration does not come back. Otherwise the dialog shows the piece and,
 * until it is restored, the stars its chapter still needs and what restoring it gives.
 */
@Composable
fun GardenDialog(
    ui: GardenDialogUi,
    reduceEffects: Boolean,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val garden = ui.garden
    val name = stringResource(gardenName(garden.feature))
    if (ui.celebrate) {
        PlumoraDialog(
            title = stringResource(Res.string.garden_restored_title),
            message = stringResource(Res.string.garden_restored_message, name),
            confirmText = stringResource(Res.string.action_claim),
            onConfirm = onRestore,
            onDismiss = onRestore,
            dismissOnOutsideTap = false,
            tone = DialogTone.Saffron,
            celebrate = !reduceEffects,
            emblem = { StarIcon(filled = true, modifier = Modifier.fillMaxSize()) },
        ) {
            GardenArt(garden.feature, restored = true, modifier = Modifier.size(UiConfig.GardenDialogArtSize))
            RewardTile()
        }
    } else {
        PlumoraDialog(
            title = name,
            message = if (garden.restored) {
                stringResource(Res.string.garden_restored_info)
            } else {
                stringResource(
                    Res.string.garden_locked_message,
                    GardenConfig.STARS_TO_RESTORE,
                    garden.feature.levels.first,
                    garden.feature.levels.last,
                )
            },
            confirmText = stringResource(Res.string.action_close),
            onConfirm = onDismiss,
            onDismiss = onDismiss,
            tone = if (garden.restored) DialogTone.Garden else DialogTone.Ivory,
            emblem = { StarIcon(filled = garden.restored, modifier = Modifier.fillMaxSize()) },
        ) {
            GardenArt(garden.feature, restored = garden.restored, modifier = Modifier.size(UiConfig.GardenDialogArtSize))
            if (!garden.restored) {
                StarProgress(garden, name)
                RewardTile()
            }
        }
    }
}

/** The coins that restoring a piece gives. */
@Composable
private fun RewardTile() {
    StatTile(
        label = stringResource(Res.string.garden_reward_label),
        value = GardenConfig.RESTORE_COINS.toString(),
        description = stringResource(Res.string.garden_reward_description, GardenConfig.RESTORE_COINS),
        icon = { CoinIcon(Modifier.size(UiConfig.InlineIconSize)) },
    )
}

/** The chapter's stars against those needed, as a number and a gold bar. */
@Composable
private fun StarProgress(garden: GardenProgress, name: String) {
    val needed = GardenConfig.STARS_TO_RESTORE
    val stars = garden.stars.coerceAtMost(needed)
    val description = stringResource(Res.string.garden_progress_description, name, stars, needed)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
        ) {
            Text(
                text = stringResource(Res.string.garden_stars_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StarIcon(filled = true, modifier = Modifier.size(UiConfig.InlineIconSize))
            Text(
                text = stringResource(Res.string.goal_count, stars, needed),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(UiConfig.GardenProgressHeight)
                .background(DialogPalette.Tile, CircleShape)
                .border(UiConfig.TileBorderWidth, DialogPalette.TileBorder, CircleShape),
        ) {
            if (stars > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(stars.toFloat() / needed)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(DialogPalette.FrameLight, DialogPalette.FrameDark)), CircleShape),
                )
            }
        }
    }
}
