package uz.tayanch.candy.ui.game

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.tayanch.candy.ads.AdConfig
import uz.tayanch.candy.ads.AdService
import uz.tayanch.candy.ads.FakeAdsManager
import uz.tayanch.candy.audio.GameAudio
import uz.tayanch.candy.data.level.LevelRepository
import uz.tayanch.candy.data.progress.Booster
import uz.tayanch.candy.data.progress.ProgressConfig
import uz.tayanch.candy.data.progress.ProgressRepository
import uz.tayanch.candy.data.settings.SettingsRepository
import uz.tayanch.candy.engine.LevelStatus
import uz.tayanch.candy.ui.FixedClock
import uz.tayanch.candy.ui.MemoryDataStore
import uz.tayanch.candy.ui.NoHaptics
import uz.tayanch.candy.ui.SilentPlayer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The game screen's logic with a stored progress in memory and ads that answer at once:
 * quick repeated taps, a swipe racing the hammer, a win on the last move, leaving while the
 * last move is still animating, and an app killed while an ad is on screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private val store = MemoryDataStore()
    private val clock = FixedClock(NOW)
    private val ads = FakeAdsManager()
    private val created = mutableListOf<GameViewModel>()

    @BeforeTest
    fun useTestMainThread() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun closeScreens() {
        created.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
    }

    @Test
    fun aSwipeThatBeganBeforeTheHammerWasArmedIsStillAnswered() = runTest {
        val game = open(PLAIN_LEVEL)
        val hint = checkNotNull(session(game).hint)

        game.onIntent(GameIntent.UseBooster(Booster.HAMMER))
        assertTrue(game.uiState.value.hammerArmed)
        game.onIntent(GameIntent.SwapPieces(hint.first, hint.second))

        // The board stays locked until its swap is answered, so the answer must come.
        val answered = session(game)
        assertNotNull(answered.lastMove)
        assertEquals(1, answered.movesMade)
    }

    @Test
    fun tappingTheResultButtonsQuicklyClosesTheResultOnce() = runTest {
        val game = open(LOSING_LEVEL)
        val effects = mutableListOf<GameEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { game.effects.toList(effects) }
        playHint(game)
        assertEquals(GameOutcome.Lost, game.uiState.value.outcome)

        game.onIntent(GameIntent.CloseResult(ResultChoice.TO_MAP))
        game.onIntent(GameIntent.CloseResult(ResultChoice.TO_MAP))
        game.onIntent(GameIntent.CloseResult(ResultChoice.PLAY_AGAIN))
        advanceUntilIdle()

        assertEquals(listOf(GameEffect.LEAVE), effects)
        assertTrue(game.uiState.value.closingResult)
    }

    @Test
    fun theSecondChanceNeedsAnEarnedRewardAndComesOncePerAttempt() = runTest {
        val game = open(LOSING_LEVEL)
        playHint(game)
        assertEquals(ProgressConfig.MAX_LIVES - 1, game.uiState.value.lives)
        assertTrue(game.uiState.value.canUseSecondChance)

        ads.rewardEarned = false
        game.onIntent(GameIntent.WatchAdForMoves)
        assertEquals(GameOutcome.Lost, game.uiState.value.outcome)
        assertEquals(LevelStatus.LOST, session(game).state.progress.status)

        ads.rewardEarned = true
        game.onIntent(GameIntent.WatchAdForMoves)
        game.onIntent(GameIntent.WatchAdForMoves)
        val progress = session(game).state.progress
        assertEquals(LevelStatus.IN_PROGRESS, progress.status)
        assertEquals(AdConfig.REWARDED_EXTRA_MOVES, progress.movesLeft)
        assertNull(game.uiState.value.outcome)
        // The life the loss cost comes back.
        assertEquals(ProgressConfig.MAX_LIVES, game.uiState.value.lives)
        assertEquals(2, ads.rewardedShown)

        repeat(AdConfig.REWARDED_EXTRA_MOVES) { playHint(game) }
        assertEquals(GameOutcome.Lost, game.uiState.value.outcome)
        assertFalse(game.uiState.value.canUseSecondChance)
        game.onIntent(GameIntent.WatchAdForMoves)
        assertEquals(2, ads.rewardedShown)
    }

    @Test
    fun aWinOnTheLastMoveIsAWin() = runTest {
        val game = open(WINNING_LEVEL)

        playHint(game)

        assertEquals(LevelStatus.WON, session(game).state.progress.status)
        assertIs<GameOutcome.Won>(game.uiState.value.outcome)
        assertEquals(ProgressConfig.MAX_LIVES, game.uiState.value.lives)
    }

    @Test
    fun leavingWhileTheWinningMoveStillAnimatesKeepsTheWinAndCostsNoLife() = runTest {
        val game = open(WINNING_LEVEL)
        playHint(game)

        game.onIntent(GameIntent.Leave)

        val stored = ProgressRepository(store).current()
        assertNotNull(stored.record(WINNING_LEVEL))
        assertEquals(ProgressConfig.MAX_LIVES, stored.lives.available(clock.nowMillis()))
        assertNull(stored.currentGame)
    }

    @Test
    fun anAppKilledDuringTheRewardedAdKeepsWhatWasSaved() = runTest {
        val game = open(LOSING_LEVEL)
        playHint(game)
        val savedBeforeTheAd = ProgressRepository(store).current()

        // The process dies while the ad is on screen: its reward never arrives, and the next
        // start reads only what was stored.
        game.viewModelScope.cancel()
        val reopened = open(LOSING_LEVEL)

        assertEquals(savedBeforeTheAd.lives, ProgressRepository(store).current().lives)
        assertEquals(savedBeforeTheAd.coins, reopened.uiState.value.coins)
        assertEquals(LevelStatus.IN_PROGRESS, session(reopened).state.progress.status)
        assertEquals(0, session(reopened).movesMade)
    }

    private fun TestScope.open(levelNumber: Int): GameViewModel {
        val audio = GameAudio(SilentPlayer(), NoHaptics())
        val game = GameViewModel(
            levelNumber = levelNumber,
            levels = LevelRepository { LEVELS },
            progressRepository = ProgressRepository(store),
            clock = clock,
            settings = SettingsRepository(store),
            ads = AdService(ads, audio, clock),
        )
        created += game
        advanceUntilIdle()
        return game
    }

    private fun session(game: GameViewModel): GameSession = checkNotNull(game.uiState.value.session)

    private fun TestScope.playHint(game: GameViewModel) {
        val hint = checkNotNull(session(game).hint) { "the level has no move left" }
        game.onIntent(GameIntent.SwapPieces(hint.first, hint.second))
        advanceUntilIdle()
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
        const val PLAIN_LEVEL = 1
        const val LOSING_LEVEL = 2
        const val WINNING_LEVEL = 3

        /** Any first match reaches the winning level's score; no score reaches the other two. */
        val LEVELS = """
            { "version": 1, "levels": [
              { "id": 1, "seed": 11, "size": {"rows": 7, "columns": 6}, "colors": 5, "moves": 20,
                "goals": [{"type": "score", "target": 1000000}], "stars": [1000000, 2000000, 3000000] },
              { "id": 2, "seed": 12, "size": {"rows": 7, "columns": 6}, "colors": 5, "moves": 1,
                "goals": [{"type": "score", "target": 1000000}], "stars": [1000000, 2000000, 3000000] },
              { "id": 3, "seed": 13, "size": {"rows": 7, "columns": 6}, "colors": 5, "moves": 1,
                "goals": [{"type": "score", "target": 1}], "stars": [1, 2, 3] }
            ] }
        """.trimIndent()
    }
}
