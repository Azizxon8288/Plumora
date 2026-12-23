package uz.tayanch.candy.ui.game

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.ads.AdConfig
import uz.tayanch.candy.data.progress.Booster
import uz.tayanch.candy.data.progress.ProgressConfig
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.LevelProgress
import uz.tayanch.candy.engine.LossReason
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_buy
import uz.tayanch.candy.resources.action_cancel
import uz.tayanch.candy.resources.action_leave
import uz.tayanch.candy.resources.action_next_level
import uz.tayanch.candy.resources.action_play_again
import uz.tayanch.candy.resources.action_resume
import uz.tayanch.candy.resources.action_stay
import uz.tayanch.candy.resources.action_to_map
import uz.tayanch.candy.resources.ad_extra_life
import uz.tayanch.candy.resources.ad_extra_moves
import uz.tayanch.candy.resources.ad_multiply_coins
import uz.tayanch.candy.resources.booster_buy_message
import uz.tayanch.candy.resources.booster_buy_title
import uz.tayanch.candy.resources.booster_not_enough
import uz.tayanch.candy.resources.booster_you_have
import uz.tayanch.candy.resources.game_exit_message
import uz.tayanch.candy.resources.game_exit_message_life
import uz.tayanch.candy.resources.game_exit_title
import uz.tayanch.candy.resources.pause_message
import uz.tayanch.candy.resources.pause_title
import uz.tayanch.candy.resources.result_coins
import uz.tayanch.candy.resources.result_coins_label
import uz.tayanch.candy.resources.result_coins_multiplied
import uz.tayanch.candy.resources.result_lives_left
import uz.tayanch.candy.resources.result_lost_message
import uz.tayanch.candy.resources.result_lost_moves_title
import uz.tayanch.candy.resources.result_lost_stuck_title
import uz.tayanch.candy.resources.result_new_best
import uz.tayanch.candy.resources.result_no_lives
import uz.tayanch.candy.resources.result_score_label
import uz.tayanch.candy.resources.result_won_message
import uz.tayanch.candy.resources.result_won_title
import uz.tayanch.candy.resources.stars_description
import uz.tayanch.candy.ui.components.ArchIcon
import uz.tayanch.candy.ui.components.BoosterIcon
import uz.tayanch.candy.ui.components.BrokenHeartIcon
import uz.tayanch.candy.ui.components.CoinIcon
import uz.tayanch.candy.ui.components.DialogTone
import uz.tayanch.candy.ui.components.HeartIcon
import uz.tayanch.candy.ui.components.NewsBadge
import uz.tayanch.candy.ui.components.PauseIcon
import uz.tayanch.candy.ui.components.PlumoraDialog
import uz.tayanch.candy.ui.components.RewardedAdButton
import uz.tayanch.candy.ui.components.StarIcon
import uz.tayanch.candy.ui.components.StarRow
import uz.tayanch.candy.ui.components.StatTile
import uz.tayanch.candy.ui.components.StatTileRow
import uz.tayanch.candy.ui.components.boosterName
import uz.tayanch.candy.ui.theme.DialogPalette
import uz.tayanch.candy.ui.theme.UiConfig
import uz.tayanch.candy.ui.theme.withFontScaleAtMost

/** The pause menu: back to the game, or leave (the exit dialog asks once more). */
@Composable
internal fun PauseDialog(onResume: () -> Unit, onLeave: () -> Unit) {
    PlumoraDialog(
        title = stringResource(Res.string.pause_title),
        message = stringResource(Res.string.pause_message),
        confirmText = stringResource(Res.string.action_resume),
        onConfirm = onResume,
        onDismiss = onResume,
        dismissText = stringResource(Res.string.action_leave),
        onDismissClick = onLeave,
        emblem = { PauseIcon(DialogPalette.Emblem, Modifier.fillMaxSize()) },
    )
}

/** Asks before leaving the level; when leaving [costsLife], the red glaze and the message say so. */
@Composable
internal fun ExitDialog(costsLife: Boolean, onLeave: () -> Unit, onStay: () -> Unit) {
    PlumoraDialog(
        title = stringResource(Res.string.game_exit_title),
        message = stringResource(if (costsLife) Res.string.game_exit_message_life else Res.string.game_exit_message),
        confirmText = stringResource(Res.string.action_leave),
        onConfirm = onLeave,
        onDismiss = onStay,
        dismissText = stringResource(Res.string.action_stay),
        tone = if (costsLife) DialogTone.Pomegranate else DialogTone.Garden,
        emblem = { ArchIcon(DialogPalette.Emblem, Modifier.fillMaxSize()) },
    )
}

/**
 * The result. A win shows the stars popping in under turning gold rays (unless effects are
 * reduced), the score and the coins; a loss shows the lives left. The rewarded ads that fit
 * come with them (more moves, a life, more coins). A tap beside the card does not close it:
 * closing goes through the view model, which may show an interstitial first.
 */
@Composable
internal fun ResultDialog(
    progress: LevelProgress,
    outcome: GameOutcome,
    lossReason: LossReason?,
    uiState: GameUiState,
    onIntent: (GameIntent) -> Unit,
) {
    val lives = uiState.lives
    val hasNextLevel = uiState.hasNextLevel
    val onPlayAgain = { onIntent(GameIntent.CloseResult(ResultChoice.PLAY_AGAIN)) }
    val onExit = { onIntent(GameIntent.CloseResult(ResultChoice.TO_MAP)) }
    when (outcome) {
        is GameOutcome.Won -> {
            val celebrate = !uiState.reduceEffects
            PlumoraDialog(
                title = stringResource(Res.string.result_won_title),
                message = null,
                confirmText = stringResource(if (hasNextLevel) Res.string.action_next_level else Res.string.action_play_again),
                onConfirm = if (hasNextLevel) ({ onIntent(GameIntent.CloseResult(ResultChoice.NEXT_LEVEL)) }) else onPlayAgain,
                onDismiss = onExit,
                dismissText = stringResource(Res.string.action_to_map),
                confirmEnabled = (hasNextLevel || lives > 0) && !uiState.rewardedBusy,
                dismissOnOutsideTap = false,
                tone = DialogTone.Garden,
                celebrate = celebrate,
                emblem = { StarIcon(filled = true, modifier = Modifier.fillMaxSize()) },
            ) {
                val starsDescription = stringResource(Res.string.stars_description, progress.stars, GameConfig.MAX_STARS)
                StarRow(
                    stars = progress.stars,
                    starSize = UiConfig.ResultStarSize,
                    animate = celebrate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics { contentDescription = starsDescription },
                )
                if (outcome.reward.isNewBest) NewsBadge(stringResource(Res.string.result_new_best))
                val multiplier = if (outcome.coinsMultiplied) AdConfig.WIN_COINS_MULTIPLIER else 1
                val coins = outcome.reward.coins * multiplier
                StatTileRow {
                    StatTile(
                        label = stringResource(Res.string.result_score_label),
                        value = progress.score.toString(),
                        description = stringResource(Res.string.result_won_message, progress.score),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    StatTile(
                        label = stringResource(Res.string.result_coins_label),
                        value = coins.toString(),
                        description = stringResource(Res.string.result_coins, coins),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        icon = { CoinIcon(Modifier.size(UiConfig.InlineIconSize)) },
                    )
                }
                if (outcome.coinsMultiplied) {
                    Text(
                        text = stringResource(Res.string.result_coins_multiplied, AdConfig.WIN_COINS_MULTIPLIER),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                } else if (outcome.reward.coins > 0) {
                    RewardedAdButton(
                        text = stringResource(Res.string.ad_multiply_coins, AdConfig.WIN_COINS_MULTIPLIER),
                        ready = uiState.rewardedReady,
                        busy = uiState.rewardedBusy,
                        onClick = { onIntent(GameIntent.WatchAdForCoins) },
                    )
                }
            }
        }
        GameOutcome.Lost -> PlumoraDialog(
            title = stringResource(
                if (lossReason == LossReason.NO_MOVES_LEFT) Res.string.result_lost_stuck_title else Res.string.result_lost_moves_title,
            ),
            message = stringResource(Res.string.result_lost_message),
            confirmText = stringResource(Res.string.action_play_again),
            onConfirm = onPlayAgain,
            onDismiss = onExit,
            dismissText = stringResource(Res.string.action_to_map),
            confirmEnabled = lives > 0 && !uiState.rewardedBusy,
            dismissOnOutsideTap = false,
            tone = DialogTone.Pomegranate,
            emblem = { BrokenHeartIcon(DialogPalette.Emblem, DialogPalette.PomegranateDark, Modifier.fillMaxSize()) },
        ) {
            if (uiState.canUseSecondChance) {
                RewardedAdButton(
                    text = stringResource(Res.string.ad_extra_moves, AdConfig.REWARDED_EXTRA_MOVES),
                    ready = uiState.rewardedReady,
                    busy = uiState.rewardedBusy,
                    onClick = { onIntent(GameIntent.WatchAdForMoves) },
                )
            }
            LivesRow(lives)
            Text(
                text = if (lives > 0) {
                    stringResource(Res.string.result_lives_left, lives)
                } else {
                    stringResource(Res.string.result_no_lives)
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            if (lives == 0) {
                RewardedAdButton(
                    text = stringResource(Res.string.ad_extra_life),
                    ready = uiState.rewardedReady,
                    busy = uiState.rewardedBusy,
                    onClick = { onIntent(GameIntent.WatchAdForLife) },
                )
            }
        }
    }
}

/** Hearts for all the lives, the first [lives] of them red; the text below says the same aloud. */
@Composable
private fun LivesRow(lives: Int) {
    Row(
        modifier = Modifier.clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
    ) {
        repeat(ProgressConfig.MAX_LIVES) { index ->
            val heart = Modifier.size(UiConfig.LifeHeartSize)
            if (index < lives) HeartIcon(heart) else HeartIcon(heart, DialogPalette.HeartEmpty)
        }
    }
}

/** Buys one booster for coins: the price on a gold pill and the coins at hand below it. */
@Composable
internal fun ShopDialog(
    booster: Booster,
    coins: Int,
    onBuy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val price = ProgressConfig.price(booster)
    PlumoraDialog(
        title = stringResource(Res.string.booster_buy_title, stringResource(boosterName(booster))),
        message = null,
        confirmText = stringResource(Res.string.action_buy),
        onConfirm = onBuy,
        onDismiss = onDismiss,
        dismissText = stringResource(Res.string.action_cancel),
        confirmEnabled = coins >= price,
        tone = DialogTone.Ivory,
        emblem = { BoosterIcon(booster, Modifier.fillMaxSize()) },
    ) {
        val priceDescription = stringResource(Res.string.booster_buy_message, price, coins)
        Column(
            modifier = Modifier.clearAndSetSemantics { contentDescription = priceDescription },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
        ) {
            Row(
                modifier = Modifier
                    .background(DialogPalette.PricePill, MaterialTheme.shapes.large)
                    .border(UiConfig.TileBorderWidth, DialogPalette.TileBorder, MaterialTheme.shapes.large)
                    .padding(UiConfig.BadgePadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
            ) {
                CoinIcon(Modifier.size(UiConfig.DialogIconSize))
                Text(
                    text = price.toString(),
                    style = MaterialTheme.typography.headlineSmall.withFontScaleAtMost(),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
            ) {
                Text(
                    text = stringResource(Res.string.booster_you_have, coins),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CoinIcon(Modifier.size(UiConfig.InlineIconSize))
            }
        }
        if (coins < price) {
            Text(
                text = stringResource(Res.string.booster_not_enough),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Why the attempt was lost, read from the last move's final step. */
internal fun GameSession.lossReason(): LossReason? =
    lastMove?.steps?.lastOrNull()?.events
        ?.filterIsInstance<GameEvent.Lost>()
        ?.firstOrNull()
        ?.reason
