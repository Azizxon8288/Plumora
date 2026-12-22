package uz.tayanch.candy.ui.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.audio.withClickSound
import uz.tayanch.candy.data.progress.Booster
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_cancel
import uz.tayanch.candy.resources.booster_description
import uz.tayanch.candy.resources.booster_hammer_hint
import uz.tayanch.candy.ui.components.BoosterIcon
import uz.tayanch.candy.ui.components.PlumoraButton
import uz.tayanch.candy.ui.components.PlumoraButtonStyle
import uz.tayanch.candy.ui.components.boosterName
import uz.tayanch.candy.ui.theme.UiConfig
import uz.tayanch.candy.ui.theme.withFontScaleAtMost

/**
 * The three boosters under the board, each with how many are left; one with none left
 * shows a plus and opens the shop. While the hammer waits for its cell a hint replaces the
 * row's spacing above it.
 */
@Composable
fun BoosterBar(
    boosters: Map<Booster, Int>,
    hammerArmed: Boolean,
    enabled: Boolean,
    onUse: (Booster) -> Unit,
    onBuy: (Booster) -> Unit,
    onCancelHammer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
    ) {
        if (hammerArmed) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
            ) {
                Text(
                    text = stringResource(Res.string.booster_hammer_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false),
                )
                PlumoraButton(
                    text = stringResource(Res.string.action_cancel),
                    onClick = onCancelHammer,
                    style = PlumoraButtonStyle.Text,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(UiConfig.GoalSpacing)) {
            Booster.entries.forEach { booster ->
                val count = boosters[booster] ?: 0
                BoosterButton(
                    booster = booster,
                    count = count,
                    selected = booster == Booster.HAMMER && hammerArmed,
                    enabled = enabled,
                    onClick = { if (count > 0) onUse(booster) else onBuy(booster) },
                )
            }
        }
    }
}

@Composable
private fun BoosterButton(
    booster: Booster,
    count: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val description = stringResource(Res.string.booster_description, stringResource(boosterName(booster)), count)
    Box {
        Surface(
            onClick = withClickSound(onClick),
            enabled = enabled,
            shape = CircleShape,
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                UiConfig.CardBorderWidth,
                if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
            ),
            shadowElevation = UiConfig.PanelShadowElevation,
            modifier = Modifier
                .size(UiConfig.BoosterSize)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                    this.selected = selected
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                BoosterIcon(booster, Modifier.size(UiConfig.BoosterIconSize))
            }
        }
        Surface(
            shape = CircleShape,
            color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .sizeIn(minWidth = UiConfig.BoosterBadgeMinSize, minHeight = UiConfig.BoosterBadgeMinSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (count > 0) count.toString() else "+",
                    style = MaterialTheme.typography.labelMedium.withFontScaleAtMost(),
                    maxLines = 1,
                    fontWeight = FontWeight.Bold,
                    color = if (count > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(horizontal = UiConfig.SmallSpacing),
                )
            }
        }
    }
}
