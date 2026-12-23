package uz.tayanch.candy.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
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
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import uz.tayanch.candy.audio.LocalGameAudio
import uz.tayanch.candy.data.progress.Booster
import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.engine.LevelStatus
import uz.tayanch.candy.ui.components.ScreenContainer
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
        PauseDialog(
            onResume = { showPause = false },
            onLeave = {
                showPause = false
                showExitDialog = true
            },
        )
    }
    if (showExitDialog) {
        // A finished level was already saved: leaving it costs nothing more.
        ExitDialog(
            costsLife = inProgress && session.movesMade > 0,
            onLeave = {
                showExitDialog = false
                onIntent(GameIntent.Leave)
                onExit()
            },
            onStay = { showExitDialog = false },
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
