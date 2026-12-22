package uz.tayanch.candy.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import uz.tayanch.candy.ads.AdConfig
import uz.tayanch.candy.audio.LocalGameAudio
import uz.tayanch.candy.data.progress.Booster
import uz.tayanch.candy.data.progress.ProgressConfig
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.engine.LevelProgress
import uz.tayanch.candy.engine.LevelStatus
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
import uz.tayanch.candy.resources.game_exit_message
import uz.tayanch.candy.resources.game_exit_message_life
import uz.tayanch.candy.resources.game_exit_title
import uz.tayanch.candy.resources.pause_message
import uz.tayanch.candy.resources.pause_title
import uz.tayanch.candy.resources.result_coins
import uz.tayanch.candy.resources.result_coins_multiplied
import uz.tayanch.candy.resources.result_lives_left
import uz.tayanch.candy.resources.result_lost_message
import uz.tayanch.candy.resources.result_lost_moves_title
import uz.tayanch.candy.resources.result_lost_stuck_title
import uz.tayanch.candy.resources.result_new_best
import uz.tayanch.candy.resources.result_no_lives
import uz.tayanch.candy.resources.result_won_message
import uz.tayanch.candy.resources.result_won_title
import uz.tayanch.candy.resources.stars_description
import uz.tayanch.candy.ui.components.BoosterIcon
import uz.tayanch.candy.ui.components.CoinIcon
import uz.tayanch.candy.ui.components.HeartIcon
import uz.tayanch.candy.ui.components.PlumoraDialog
import uz.tayanch.candy.ui.components.RewardedAdButton
import uz.tayanch.candy.ui.components.ScreenContainer
import uz.tayanch.candy.ui.components.StarRow
import uz.tayanch.candy.ui.components.boosterName
import uz.tayanch.candy.ui.game.board.BlockerRenderer
import uz.tayanch.candy.ui.game.board.BoardAnimator
import uz.tayanch.candy.ui.game.board.BoardEffects
import uz.tayanch.candy.ui.game.board.BoardPalette
import uz.tayanch.candy.ui.game.board.GameBoard
import uz.tayanch.candy.ui.game.board.VectorPieceRenderer
import uz.tayanch.candy.ui.theme.UiConfig

@Composable
fun GameRoute(
    levelNumber: Int,
    onExit: () -> Unit,
    onNextLevel: (levelNumber: Int) -> Unit,
) {
    val viewModel = koinViewModel<GameViewModel> { parametersOf(levelNumber) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnExit by rememberUpdatedState(onExit)
    val currentOnNextLevel by rememberUpdatedState(onNextLevel)
    // Navigation waits until the screen is resumed again, for example after an interstitial.
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    GameEffect.OPEN_NEXT_LEVEL -> currentOnNextLevel(levelNumber + 1)
                    GameEffect.LEAVE -> currentOnExit()
                }
            }
        }
    }
    GameScreen(
        uiState = uiState,
        onIntent = viewModel::onIntent,
        onExit = onExit,
    )
}

/**
 * The level screen: panel, board, boosters and the pause, exit, shop and result dialogs.
 * Leaving a running level always asks first (pause menu, system back); the game pauses by
 * itself when the app goes to the background. The result appears once the last step of the
 * final move has played and the result is saved.
 */
@Composable
fun GameScreen(
    uiState: GameUiState,
    onIntent: (GameIntent) -> Unit,
    onExit: () -> Unit,
) {
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showPause by rememberSaveable { mutableStateOf(false) }
    var shopBooster by rememberSaveable { mutableStateOf<Booster?>(null) }
    val session = uiState.session
    val inProgress = session?.state?.progress?.status == LevelStatus.IN_PROGRESS
    val pieces = remember { VectorPieceRenderer() }
    val blockers = remember { BlockerRenderer() }

    // While a dialog is open it handles back itself (back closes it). A waiting hammer is put
    // away first. Once the level is over, back waits for the result dialog, which decides
    // where to go (and whether an interstitial comes first).
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = session != null && !showExitDialog && !showPause && shopBooster == null,
        onBackCompleted = {
            when {
                !inProgress -> Unit
                uiState.hammerArmed -> onIntent(GameIntent.CancelHammer)
                else -> showExitDialog = true
            }
        },
    )
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (inProgress && !showExitDialog) showPause = true
    }

    ScreenContainer(contentPadding = UiConfig.GameScreenPadding) {
        if (session != null) {
            val animator = rememberBoardAnimator(session.level, session, uiState.reduceEffects)
            val inputEnabled = inProgress && !showPause && !showExitDialog && shopBooster == null
            val lesson = uiState.tutorialHint
            SideEffect {
                animator.updateGuide(lesson?.swap, lesson?.cells.orEmpty())
                animator.updateHint(lesson?.swap ?: session.hint, inputEnabled && !uiState.hammerArmed)
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(UiConfig.ItemSpacing),
            ) {
                GameTopPanel(
                    levelNumber = uiState.levelNumber,
                    level = session.level,
                    hud = animator.hud,
                    pieces = pieces,
                    blockers = blockers,
                    // The last move is already decided while it animates: nothing to pause.
                    pauseEnabled = inProgress,
                    onPause = { showPause = true },
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    GameBoard(
                        animator = animator,
                        pieces = pieces,
                        blockers = blockers,
                        inputEnabled = inputEnabled,
                        targeting = uiState.hammerArmed,
                        onSwap = { first, second -> onIntent(GameIntent.SwapPieces(first, second)) },
                        onTarget = { position -> onIntent(GameIntent.HammerCell(position)) },
                    )
                }
                val tutorialStep = uiState.tutorialStep
                if (tutorialStep != null) {
                    TutorialCard(tutorialStep)
                } else {
                    BoosterBar(
                        boosters = uiState.boosters,
                        hammerArmed = uiState.hammerArmed,
                        enabled = inputEnabled && !animator.isAnimating,
                        onUse = { booster -> onIntent(GameIntent.UseBooster(booster)) },
                        onBuy = { booster -> shopBooster = booster },
                        onCancelHammer = { onIntent(GameIntent.CancelHammer) },
                    )
                }
            }
            val outcome = uiState.outcome
            val dialogOpen = showPause || showExitDialog || shopBooster != null
            if (!inProgress && !animator.isAnimating && outcome != null && !uiState.closingResult && !dialogOpen) {
                ResultDialog(
                    progress = session.state.progress,
                    outcome = outcome,
                    lossReason = session.lossReason(),
                    uiState = uiState,
                    onIntent = onIntent,
                )
            }
        }
    }

    if (showPause) {
        PlumoraDialog(
            title = stringResource(Res.string.pause_title),
            message = stringResource(Res.string.pause_message),
            confirmText = stringResource(Res.string.action_resume),
            onConfirm = { showPause = false },
            onDismiss = { showPause = false },
            dismissText = stringResource(Res.string.action_leave),
            onDismissClick = {
                showPause = false
                showExitDialog = true
            },
        )
    }
    if (showExitDialog) {
        // A finished level was already saved: leaving it costs nothing more.
        val costsLife = inProgress && session.movesMade > 0
        PlumoraDialog(
            title = stringResource(Res.string.game_exit_title),
            message = stringResource(if (costsLife) Res.string.game_exit_message_life else Res.string.game_exit_message),
            confirmText = stringResource(Res.string.action_leave),
            onConfirm = {
                showExitDialog = false
                onIntent(GameIntent.Leave)
                onExit()
            },
            onDismiss = { showExitDialog = false },
            dismissText = stringResource(Res.string.action_stay),
        )
    }
    shopBooster?.let { booster ->
        ShopDialog(
            booster = booster,
            coins = uiState.coins,
            onBuy = {
                shopBooster = null
                onIntent(GameIntent.BuyBooster(booster))
            },
            onDismiss = { shopBooster = null },
        )
    }
}

/**
 * One animator per attempt. A screen created again (for example after a configuration change)
 * starts from the current state without replaying the last move.
 */
@Composable
private fun rememberBoardAnimator(level: Level, session: GameSession, reduceEffects: Boolean): BoardAnimator {
    val textMeasurer = rememberTextMeasurer()
    val audio = LocalGameAudio.current
    val popupStyle = MaterialTheme.typography.titleLarge.copy(
        color = BoardPalette.PopupText,
        fontWeight = FontWeight.ExtraBold,
        shadow = Shadow(
            color = BoardPalette.PopupShadow,
            offset = Offset(0f, UiConfig.PopupShadowOffset),
            blurRadius = UiConfig.PopupShadowBlur,
        ),
    )
    val animator = remember(session.gameId) {
        BoardAnimator(level, BoardEffects(level.rows, level.columns, textMeasurer, popupStyle), audio::onStep).apply {
            snap(session.state, session.lastMove?.id)
        }
    }
    LaunchedEffect(animator) { animator.run() }
    val move = session.lastMove
    LaunchedEffect(animator, move?.id) {
        if (move != null && move.id > animator.playedMoveId) animator.play(move, session.state)
    }
    SideEffect { animator.effects.reduceEffects = reduceEffects }
    return animator
}

/**
 * The result: stars, score and coins for a win, lives left for a loss, and the rewarded ads
 * that fit (more moves, a life, more coins). Closing it goes through the view model, which
 * may show an interstitial first.
 */
@Composable
private fun ResultDialog(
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
        is GameOutcome.Won -> PlumoraDialog(
            title = stringResource(Res.string.result_won_title),
            message = null,
            confirmText = stringResource(if (hasNextLevel) Res.string.action_next_level else Res.string.action_play_again),
            onConfirm = if (hasNextLevel) ({ onIntent(GameIntent.CloseResult(ResultChoice.NEXT_LEVEL)) }) else onPlayAgain,
            onDismiss = onExit,
            dismissText = stringResource(Res.string.action_to_map),
            confirmEnabled = (hasNextLevel || lives > 0) && !uiState.rewardedBusy,
        ) {
            val starsDescription = stringResource(Res.string.stars_description, progress.stars, GameConfig.MAX_STARS)
            StarRow(
                stars = progress.stars,
                starSize = UiConfig.DialogStarSize,
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics { contentDescription = starsDescription },
            )
            Text(
                text = stringResource(Res.string.result_won_message, progress.score),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
            ) {
                CoinIcon(Modifier.size(UiConfig.InlineIconSize))
                val multiplier = if (outcome.coinsMultiplied) AdConfig.WIN_COINS_MULTIPLIER else 1
                Text(
                    text = stringResource(Res.string.result_coins, outcome.reward.coins * multiplier),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (outcome.coinsMultiplied) {
                Text(
                    text = stringResource(Res.string.result_coins_multiplied, AdConfig.WIN_COINS_MULTIPLIER),
                    style = MaterialTheme.typography.bodyMedium,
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
            if (outcome.reward.isNewBest) {
                Text(
                    text = stringResource(Res.string.result_new_best),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                )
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
        ) {
            if (uiState.canUseSecondChance) {
                RewardedAdButton(
                    text = stringResource(Res.string.ad_extra_moves, AdConfig.REWARDED_EXTRA_MOVES),
                    ready = uiState.rewardedReady,
                    busy = uiState.rewardedBusy,
                    onClick = { onIntent(GameIntent.WatchAdForMoves) },
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
            ) {
                HeartIcon(Modifier.size(UiConfig.InlineIconSize))
                Text(
                    text = if (lives > 0) {
                        stringResource(Res.string.result_lives_left, lives)
                    } else {
                        stringResource(Res.string.result_no_lives)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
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

/** Buys one booster for coins; the price and the coins at hand are shown first. */
@Composable
private fun ShopDialog(
    booster: Booster,
    coins: Int,
    onBuy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val price = ProgressConfig.price(booster)
    PlumoraDialog(
        title = stringResource(Res.string.booster_buy_title, stringResource(boosterName(booster))),
        message = stringResource(Res.string.booster_buy_message, price, coins),
        confirmText = stringResource(Res.string.action_buy),
        onConfirm = onBuy,
        onDismiss = onDismiss,
        dismissText = stringResource(Res.string.action_cancel),
        confirmEnabled = coins >= price,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            BoosterIcon(booster, Modifier.size(UiConfig.DialogIconSize))
            CoinIcon(Modifier.size(UiConfig.DialogIconSize))
            Text(text = price.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        if (coins < price) {
            Text(
                text = stringResource(Res.string.booster_not_enough),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

/** Why the attempt was lost, read from the last move's final step. */
private fun GameSession.lossReason(): LossReason? =
    lastMove?.steps?.lastOrNull()?.events
        ?.filterIsInstance<GameEvent.Lost>()
        ?.firstOrNull()
        ?.reason
