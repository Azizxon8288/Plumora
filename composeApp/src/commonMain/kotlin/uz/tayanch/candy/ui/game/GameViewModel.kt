package uz.tayanch.candy.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uz.tayanch.candy.ads.AdConfig
import uz.tayanch.candy.ads.AdService
import uz.tayanch.candy.data.game.SavedAction
import uz.tayanch.candy.data.game.SavedGame
import uz.tayanch.candy.data.level.CatalogLevel
import uz.tayanch.candy.data.level.LevelRepository
import uz.tayanch.candy.data.progress.Booster
import uz.tayanch.candy.data.progress.Clock
import uz.tayanch.candy.data.progress.PlayerProgress
import uz.tayanch.candy.data.progress.ProgressRepository
import uz.tayanch.candy.data.progress.WinReward
import uz.tayanch.candy.data.settings.GameSettings
import uz.tayanch.candy.data.settings.SettingsRepository
import uz.tayanch.candy.data.tutorial.TutorialGuide
import uz.tayanch.candy.data.tutorial.TutorialHint
import uz.tayanch.candy.data.tutorial.TutorialStep
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEngine
import uz.tayanch.candy.engine.GameState
import uz.tayanch.candy.engine.GameStep
import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.engine.LevelStatus
import uz.tayanch.candy.engine.MoveResult
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.Swap
import kotlin.random.Random

sealed interface GameIntent {
    data class SwapPieces(val first: Position, val second: Position) : GameIntent

    /** Uses one [booster]; the hammer first waits for its cell ([HammerCell]). */
    data class UseBooster(val booster: Booster) : GameIntent

    data class BuyBooster(val booster: Booster) : GameIntent

    data class HammerCell(val position: Position) : GameIntent

    data object CancelHammer : GameIntent

    data object Leave : GameIntent

    /** The moves ran out: a rewarded ad for more moves, once per attempt. */
    data object WatchAdForMoves : GameIntent

    /** No life is left: a rewarded ad for one more. */
    data object WatchAdForLife : GameIntent

    /** A won level: a rewarded ad multiplies its coins, once. */
    data object WatchAdForCoins : GameIntent

    /** The result dialog was closed with [choice]; an interstitial may come first. */
    data class CloseResult(val choice: ResultChoice) : GameIntent
}

/** What the player chose in the result dialog. */
enum class ResultChoice { NEXT_LEVEL, PLAY_AGAIN, TO_MAP }

/** One-time navigation the screen carries out. */
enum class GameEffect { OPEN_NEXT_LEVEL, LEAVE }

/** Everything the engine reported for one action, in order. [id] grows with every action. */
data class PlayedMove(val id: Int, val steps: List<GameStep>)

/**
 * One attempt at the level. [state] is already the result of [lastMove]: the board shows the
 * way to it with animations. [gameId] changes when the level is restarted. [movesMade] counts
 * swaps: once there is one, leaving costs a life.
 */
data class GameSession(
    val gameId: Int,
    val level: Level,
    val state: GameState,
    val lastMove: PlayedMove?,
    val hint: Swap?,
    val movesMade: Int,
)

/** How the attempt ended, known once the result is saved. */
sealed interface GameOutcome {
    /** [coinsMultiplied]: the player already watched the ad that multiplies the coins. */
    data class Won(val reward: WinReward, val coinsMultiplied: Boolean = false) : GameOutcome

    data object Lost : GameOutcome
}

data class GameUiState(
    val levelNumber: Int,
    /** `null` while the level and the saved game are being read. */
    val session: GameSession?,
    /** The tutorial lesson of the next move, while one is running; boosters wait until it ends. */
    val tutorialStep: TutorialStep?,
    /** The move that lesson shows, once found on the current board. */
    val tutorialHint: TutorialHint?,
    val reduceEffects: Boolean,
    val coins: Int,
    val boosters: Map<Booster, Int>,
    val lives: Int,
    val hammerArmed: Boolean,
    val outcome: GameOutcome?,
    val hasNextLevel: Boolean,
    /** A rewarded ad is loaded; the ad buttons are disabled with an explanation otherwise. */
    val rewardedReady: Boolean,
    /** A rewarded ad is on screen or just closed; its buttons wait. */
    val rewardedBusy: Boolean,
    /** The moves ran out and the attempt has not used its second chance yet. */
    val canUseSecondChance: Boolean,
    /** The result dialog was closed and an interstitial or the next screen follows. */
    val closingResult: Boolean,
)

/**
 * UI -> Intent -> engine -> new state plus the steps that led to it. The engine computes every
 * action at once; the screen only animates the steps.
 *
 * Each action is stored together with what it changed, in one step: the attempt so far after
 * a swap, the attempt and the booster count after a booster, the result with coins or the lost
 * life when the level ends. So the app can be closed at any moment without losing anything.
 */
class GameViewModel(
    private val levelNumber: Int,
    private val levels: LevelRepository,
    private val progressRepository: ProgressRepository,
    private val clock: Clock,
    settings: SettingsRepository,
    private val ads: AdService,
) : ViewModel() {

    // Set once the level is read, before the first session appears; intents wait for a session.
    private lateinit var level: CatalogLevel
    private lateinit var engine: GameEngine
    private lateinit var guide: TutorialGuide
    private val levelCount = MutableStateFlow(0)
    private val session = MutableStateFlow<GameSession?>(null)

    /** Lessons of this attempt, one per move from the first; empty once the level was won. */
    private val lessons = MutableStateFlow<List<TutorialStep>>(emptyList())
    private val lessonHint = MutableStateFlow<LessonHint?>(null)
    private var lessonJob: Job? = null

    /** The stored progress, also updated right after this screen's own changes are saved. */
    private val progress = MutableStateFlow(PlayerProgress())

    /** Boosters already used on the board whose save has not finished yet. */
    private val pendingBoosters = MutableStateFlow<Map<Booster, Int>>(emptyMap())
    private val hammerArmed = MutableStateFlow(false)
    private val outcome = MutableStateFlow<GameOutcome?>(null)
    private val rewardedBusy = MutableStateFlow(false)
    private val closingResult = MutableStateFlow(false)
    private val effectChannel = Channel<GameEffect>(Channel.BUFFERED)

    /** Navigation for the screen, each sent once. */
    val effects: Flow<GameEffect> = effectChannel.receiveAsFlow()
    private var record: SavedGame? = null

    /** The attempt that just ended, kept for its second chance. */
    private var finishedGame: SavedGame? = null
    private var gameCount = 0
    private var moveCount = 0

    val uiState: StateFlow<GameUiState> = combine(
        combine(session, levelCount, lessons, lessonHint, ::BoardPart),
        combine(progress, pendingBoosters, ::Pair),
        combine(hammerArmed, outcome, closingResult, ::Triple),
        combine(ads.isRewardedReady, rewardedBusy, ::Pair),
        settings.settings,
    ) { (current, count, steps, found), (stored, pending), (armed, result, closing), (adReady, adBusy), preferences ->
        val step = current?.takeIf { it.state.progress.status == LevelStatus.IN_PROGRESS }?.let { steps.getOrNull(it.movesMade) }
        GameUiState(
            levelNumber = levelNumber,
            session = current,
            tutorialStep = step,
            // A hint found for an earlier board is never shown.
            tutorialHint = found?.takeIf { step != null && it.state === current.state }?.hint,
            reduceEffects = preferences.reduceEffects,
            coins = stored.coins,
            boosters = Booster.entries.associateWith { stored.boosterCount(it) - (pending[it] ?: 0) },
            lives = stored.lives.available(clock.nowMillis()),
            hammerArmed = armed,
            outcome = result,
            hasNextLevel = levelNumber < GameConfig.FIRST_LEVEL_NUMBER + count - 1,
            rewardedReady = adReady,
            rewardedBusy = adBusy,
            canUseSecondChance = result == GameOutcome.Lost && current != null && canUseSecondChance(current),
            closingResult = closing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = GameUiState(
            levelNumber = levelNumber,
            session = null,
            tutorialStep = null,
            tutorialHint = null,
            reduceEffects = GameSettings.Default.reduceEffects,
            coins = 0,
            boosters = emptyMap(),
            lives = 0,
            hammerArmed = false,
            outcome = null,
            hasNextLevel = false,
            rewardedReady = false,
            rewardedBusy = false,
            canUseSecondChance = false,
            closingResult = false,
        ),
    )

    init {
        viewModelScope.launch { progressRepository.progress.collect { progress.value = it } }
        viewModelScope.launch {
            level = levels.level(levelNumber)
            levelCount.value = levels.levelCount()
            engine = GameEngine(level.level)
            guide = TutorialGuide(engine)
            progress.value = progressRepository.current()
            val saved = progress.value.currentGame?.takeIf { it.levelNumber == levelNumber }
            val restored = saved?.restore(engine)?.takeIf { it.progress.status == LevelStatus.IN_PROGRESS }
            if (saved != null && restored != null) begin(saved, restored) else startNewGame()
        }
    }

    fun onIntent(intent: GameIntent) {
        when (intent) {
            is GameIntent.SwapPieces -> swap(intent.first, intent.second)
            is GameIntent.UseBooster -> useBooster(intent.booster)
            is GameIntent.BuyBooster -> buy(intent.booster)
            is GameIntent.HammerCell -> hammer(intent.position)
            GameIntent.CancelHammer -> hammerArmed.value = false
            GameIntent.Leave -> leave()
            GameIntent.WatchAdForMoves -> watchAdForMoves()
            GameIntent.WatchAdForLife -> watchAdForLife()
            GameIntent.WatchAdForCoins -> watchAdForCoins()
            is GameIntent.CloseResult -> closeResult(intent.choice)
        }
    }

    /** The moves ran out (not a stuck board) and this attempt has not gone on before. */
    private fun canUseSecondChance(current: GameSession): Boolean {
        val progress = current.state.progress
        return progress.status == LevelStatus.LOST && progress.movesLeft == 0 && finishedGame?.usedSecondChance == false
    }

    private fun watchAdForMoves() {
        val current = session.value ?: return
        val game = finishedGame ?: return
        if (outcome.value != GameOutcome.Lost || !canUseSecondChance(current)) return
        watchRewarded {
            // The dialog is still the same one: the reward applies to the attempt it was offered for.
            if (session.value !== current || outcome.value != GameOutcome.Lost) return@watchRewarded
            val count = AdConfig.REWARDED_EXTRA_MOVES
            val result = engine.continueAfterOutOfMoves(current.state, count)
            val continued = game + SavedAction.SecondChance(count)
            val goesOn = result.state.progress.status == LevelStatus.IN_PROGRESS
            finishedGame = continued.takeUnless { goesOn }
            record = continued.takeIf { goesOn }
            outcome.value = null
            show(current, result, current.movesMade)
            val now = clock.nowMillis()
            // A board that cannot go on even after a shuffle stays lost, and its life stays spent.
            save { stored -> if (goesOn) stored.continued(continued, now) to null else stored to GameOutcome.Lost }
        }
    }

    private fun watchAdForLife() {
        if (progress.value.lives.available(clock.nowMillis()) > 0) return
        watchRewarded {
            val now = clock.nowMillis()
            save { stored -> stored.withBonusLife(now) to null }
        }
    }

    private fun watchAdForCoins() {
        val won = outcome.value as? GameOutcome.Won ?: return
        if (won.coinsMultiplied) return
        watchRewarded {
            if (outcome.value != won) return@watchRewarded
            outcome.value = won.copy(coinsMultiplied = true)
            save { stored -> stored.withWinCoinsMultiplied(won.reward) to null }
        }
    }

    /**
     * Shows a rewarded ad and runs [onEarned] only when the SDK reported the reward, once per
     * ad; taps while an ad is on its way are ignored.
     */
    private fun watchRewarded(onEarned: () -> Unit) {
        if (rewardedBusy.value) return
        rewardedBusy.value = true
        viewModelScope.launch {
            val earned = try {
                ads.watchRewarded()
            } finally {
                rewardedBusy.value = false
            }
            if (earned) onEarned()
        }
    }

    /** The level is over and its dialog closed: the interstitial check, then what the player chose. */
    private fun closeResult(choice: ResultChoice) {
        if (outcome.value == null || closingResult.value || rewardedBusy.value) return
        closingResult.value = true
        viewModelScope.launch {
            ads.levelFinished(levelNumber)
            when (choice) {
                ResultChoice.PLAY_AGAIN -> {
                    closingResult.value = false
                    restart()
                }
                // The dialog stays hidden while the screen goes away.
                ResultChoice.NEXT_LEVEL -> effectChannel.send(GameEffect.OPEN_NEXT_LEVEL)
                ResultChoice.TO_MAP -> effectChannel.send(GameEffect.LEAVE)
            }
        }
    }

    /**
     * Every swap the board sends gets an answer, accepted or rejected: the board stays locked
     * until it does. A swipe that began before the hammer was armed is played as a swap.
     */
    private fun swap(first: Position, second: Position) {
        val current = session.value ?: return
        val result = engine.swap(current.state, first, second)
        show(current, result, movesMade = current.movesMade + if (result.isAccepted) 1 else 0)
        if (result.isAccepted) store(SavedAction.Swap(first, second), result, booster = null)
    }

    private fun useBooster(booster: Booster) {
        val current = session.value ?: return
        if (current.state.progress.status != LevelStatus.IN_PROGRESS || available(booster) <= 0) return
        // Boosters wait until the tutorial lessons of the first moves are done.
        if (lessons.value.getOrNull(current.movesMade) != null) return
        when (booster) {
            Booster.HAMMER -> hammerArmed.value = !hammerArmed.value
            Booster.SHUFFLE -> applyBooster(current, booster, SavedAction.Shuffle, engine.shuffle(current.state))
            Booster.EXTRA_MOVES -> {
                val count = GameConfig.BOOSTER_EXTRA_MOVES
                applyBooster(current, booster, SavedAction.ExtraMoves(count), engine.addMoves(current.state, count))
            }
        }
    }

    private fun hammer(position: Position) {
        val current = session.value ?: return
        if (!hammerArmed.value || available(Booster.HAMMER) <= 0) return
        // A cell the hammer cannot hit keeps it waiting for another one.
        if (!engine.canUseHammer(current.state, position)) return
        hammerArmed.value = false
        applyBooster(current, Booster.HAMMER, SavedAction.Hammer(position), engine.useHammer(current.state, position))
    }

    private fun buy(booster: Booster) {
        save { stored -> stored.bought(booster)?.let { it to null } }
    }

    private fun applyBooster(current: GameSession, booster: Booster, action: SavedAction, result: MoveResult) {
        pendingBoosters.update { it + (booster to (it[booster] ?: 0) + 1) }
        show(current, result, current.movesMade)
        store(action, result, booster)
    }

    private fun show(current: GameSession, result: MoveResult, movesMade: Int) {
        moveCount++
        val hint = if (result.isAccepted) engine.findHint(result.state) else current.hint
        val next = current.copy(
            state = result.state,
            lastMove = PlayedMove(moveCount, result.steps),
            hint = hint,
            movesMade = movesMade,
        )
        session.value = next
        findLesson(next)
    }

    /**
     * Looks for the move of the next lesson on [current]'s board, away from the main thread:
     * the engine tries every valid swap. A lesson that no move on this board teaches ends the
     * tutorial for this attempt.
     */
    private fun findLesson(current: GameSession) {
        lessonJob?.cancel()
        val step = lessons.value.getOrNull(current.movesMade) ?: return
        if (current.state.progress.status != LevelStatus.IN_PROGRESS) return
        val state = current.state
        lessonJob = viewModelScope.launch {
            val hint = withContext(Dispatchers.Default) { guide.hint(step, state) }
            if (hint == null) lessons.value = emptyList() else lessonHint.value = LessonHint(state, hint)
        }
    }

    /**
     * Stores [action] with what it changed: the attempt so far, the used [booster], and the
     * result once the level is over.
     */
    private fun store(action: SavedAction, result: MoveResult, booster: Booster?) {
        // No record means the player already left; there is nothing to keep.
        val game = record?.plus(action) ?: return
        val end = result.state.progress
        record = game.takeIf { end.status == LevelStatus.IN_PROGRESS }
        finishedGame = game.takeUnless { end.status == LevelStatus.IN_PROGRESS }
        val now = clock.nowMillis()
        val onSaved: () -> Unit = {
            if (booster != null) pendingBoosters.update { it + (booster to (it[booster] ?: 1) - 1) }
        }
        save(onSaved) { stored ->
            val played = booster?.let { stored.usedBooster(it, game) } ?: stored.withGame(game)
            when (end.status) {
                LevelStatus.IN_PROGRESS -> played to null
                LevelStatus.WON -> {
                    val (next, reward) = played.won(levelNumber, end.score, end.stars)
                    next to GameOutcome.Won(reward)
                }
                LevelStatus.LOST -> played.lost(now) to GameOutcome.Lost
            }
        }
    }

    private fun restart() {
        if (session.value == null || progress.value.lives.available(clock.nowMillis()) == 0) return
        startNewGame()
    }

    /** A level with a fixed seed (tutorials) starts the same way every time. */
    private fun startNewGame() {
        val saved = SavedGame(levelNumber, seed = level.seed ?: Random.nextLong())
        outcome.value = null
        hammerArmed.value = false
        begin(saved, engine.newGame(saved.seed))
        val now = clock.nowMillis()
        save { it.startedGame(saved, now) to null }
    }

    private fun begin(saved: SavedGame, state: GameState) {
        record = saved
        finishedGame = null
        gameCount++
        // Lessons are for a level not won yet; replaying a won level is free play.
        lessons.value = if (progress.value.record(levelNumber) == null) level.tutorial else emptyList()
        session.value = GameSession(
            gameId = gameCount,
            level = level.level,
            state = state,
            lastMove = null,
            hint = engine.findHint(state),
            movesMade = saved.movesMade,
        )
        session.value?.let(::findLesson)
    }

    private fun leave() {
        if (record == null) return
        record = null
        hammerArmed.value = false
        val now = clock.nowMillis()
        save { it.left(now) to null }
    }

    private data class BoardPart(
        val session: GameSession?,
        val levelCount: Int,
        val lessons: List<TutorialStep>,
        val hint: LessonHint?,
    )

    /** A lesson's move and the board it was found on. */
    private class LessonHint(val state: GameState, val hint: TutorialHint)

    private fun available(booster: Booster): Int =
        progress.value.boosterCount(booster) - (pendingBoosters.value[booster] ?: 0)

    /**
     * Saves one change of the progress. Saves run in the order they were asked for, and each
     * finishes even when the screen closes right after it (leaving, a last winning move).
     */
    private fun save(
        onSaved: () -> Unit = {},
        change: (PlayerProgress) -> Pair<PlayerProgress, GameOutcome?>?,
    ) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                val saved = progressRepository.updateWithResult(change)
                if (saved != null) {
                    progress.value = saved.first
                    saved.second?.let { outcome.value = it }
                }
                onSaved()
            }
        }
    }
}
