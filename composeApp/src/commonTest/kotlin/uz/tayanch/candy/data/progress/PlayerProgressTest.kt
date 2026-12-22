package uz.tayanch.candy.data.progress

import uz.tayanch.candy.ads.AdConfig
import uz.tayanch.candy.data.game.SavedAction
import uz.tayanch.candy.data.game.SavedGame
import uz.tayanch.candy.data.progress.ProgressConfig.COINS_PER_STAR
import uz.tayanch.candy.data.progress.ProgressConfig.MAX_LIVES
import uz.tayanch.candy.engine.GameConfig.FIRST_LEVEL_NUMBER
import uz.tayanch.candy.engine.GameConfig.MAX_STARS
import uz.tayanch.candy.engine.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayerProgressTest {

    @Test
    fun onlyTheFirstLevelIsOpenAtTheStart() {
        val progress = PlayerProgress()

        assertEquals(FIRST_LEVEL_NUMBER, progress.unlockedLevel(LEVEL_COUNT))
        assertTrue(progress.isUnlocked(FIRST_LEVEL_NUMBER, LEVEL_COUNT))
        assertFalse(progress.isUnlocked(FIRST_LEVEL_NUMBER + 1, LEVEL_COUNT))
    }

    @Test
    fun aWinOpensTheNextLevelAndPaysCoinsForStars() {
        val (progress, reward) = PlayerProgress().won(FIRST_LEVEL_NUMBER, score = 5_000, stars = 2)

        assertEquals(WinReward(coins = 2 * COINS_PER_STAR, isNewBest = true), reward)
        assertEquals(ProgressConfig.STARTING_COINS + reward.coins, progress.coins)
        assertEquals(LevelRecord(stars = 2, bestScore = 5_000), progress.record(FIRST_LEVEL_NUMBER))
        assertEquals(FIRST_LEVEL_NUMBER + 1, progress.unlockedLevel(LEVEL_COUNT))
    }

    @Test
    fun replayingKeepsTheBestStarsAndScoreSeparately() {
        val (first, _) = PlayerProgress().won(FIRST_LEVEL_NUMBER, score = 9_000, stars = 1)
        val (second, reward) = first.won(FIRST_LEVEL_NUMBER, score = 7_000, stars = MAX_STARS)

        assertFalse(reward.isNewBest)
        assertEquals(LevelRecord(stars = MAX_STARS, bestScore = 9_000), second.record(FIRST_LEVEL_NUMBER))
    }

    @Test
    fun theLastLevelStaysTheFurthestOpenOne() {
        var progress = PlayerProgress()
        for (level in FIRST_LEVEL_NUMBER until FIRST_LEVEL_NUMBER + LEVEL_COUNT) {
            progress = progress.won(level, score = 1, stars = 1).first
        }

        assertEquals(FIRST_LEVEL_NUMBER + LEVEL_COUNT - 1, progress.unlockedLevel(LEVEL_COUNT))
    }

    @Test
    fun aLossCostsOneLifeAndEndsTheAttempt() {
        val playing = PlayerProgress().startedGame(game(moves = 3), NOW)

        val lost = playing.lost(NOW)

        assertEquals(MAX_LIVES - 1, lost.lives.available(NOW))
        assertNull(lost.currentGame)
    }

    @Test
    fun anAttemptThatGoesOnAfterAllGetsItsLifeBack() {
        val playing = PlayerProgress().startedGame(game(moves = 3), NOW)
        val again = game(moves = 3) + SavedAction.SecondChance(AdConfig.REWARDED_EXTRA_MOVES)

        val continued = playing.lost(NOW).continued(again, NOW)

        assertEquals(playing.lives, continued.lives)
        assertEquals(again, continued.currentGame)
    }

    @Test
    fun rewardedAdsGiveALifeAndMoreWinCoins() {
        val empty = PlayerProgress(lives = Lives(count = 0, refillStartedAt = NOW))
        assertEquals(1, empty.withBonusLife(NOW).lives.available(NOW))

        val (won, reward) = PlayerProgress().won(FIRST_LEVEL_NUMBER, score = 100, stars = MAX_STARS)
        val doubled = won.withWinCoinsMultiplied(reward)
        assertEquals(PlayerProgress().coins + reward.coins * AdConfig.WIN_COINS_MULTIPLIER, doubled.coins)
    }

    @Test
    fun leavingAfterAMoveCostsALifeAndBeforeTheFirstMoveDoesNot() {
        val untouched = PlayerProgress().startedGame(game(moves = 0), NOW).left(NOW)
        val played = PlayerProgress().startedGame(game(moves = 1), NOW).left(NOW)

        assertEquals(MAX_LIVES, untouched.lives.available(NOW))
        assertEquals(MAX_LIVES - 1, played.lives.available(NOW))
        assertNull(untouched.currentGame)
        assertNull(played.currentGame)
    }

    @Test
    fun startingAnotherLevelCountsAnUnfinishedAttemptAsLost() {
        val unfinished = PlayerProgress().withGame(game(moves = 2))

        val sameLevel = unfinished.startedGame(game(moves = 0), NOW)
        val otherLevel = unfinished.startedGame(game(moves = 0, level = FIRST_LEVEL_NUMBER + 1), NOW)

        assertEquals(MAX_LIVES, sameLevel.lives.available(NOW))
        assertEquals(MAX_LIVES - 1, otherLevel.lives.available(NOW))
        assertEquals(FIRST_LEVEL_NUMBER + 1, otherLevel.currentGame?.levelNumber)
    }

    @Test
    fun boostersAreBoughtWithCoinsOnlyWhenTheyCoverThePrice() {
        val rich = PlayerProgress(coins = 1_000)
        val price = ProgressConfig.price(Booster.HAMMER)

        val bought = assertNotNull(rich.bought(Booster.HAMMER))

        assertEquals(1_000 - price, bought.coins)
        assertEquals(rich.boosterCount(Booster.HAMMER) + 1, bought.boosterCount(Booster.HAMMER))
        assertNull(PlayerProgress(coins = price - 1).bought(Booster.HAMMER))
    }

    @Test
    fun usingABoosterTakesOneAndStoresTheAttemptWithIt() {
        val start = PlayerProgress().startedGame(game(moves = 0), NOW)
        val withShuffle = checkNotNull(start.currentGame) + SavedAction.Shuffle

        val used = assertNotNull(start.usedBooster(Booster.SHUFFLE, withShuffle))

        assertEquals(start.boosterCount(Booster.SHUFFLE) - 1, used.boosterCount(Booster.SHUFFLE))
        assertEquals(withShuffle, used.currentGame)
        assertNull(used.usedBooster(Booster.SHUFFLE, withShuffle))
    }

    @Test
    fun dailyGiftsAddCoinsAndBoostersOncePerDay() {
        var progress = PlayerProgress()
        val coinsBefore = progress.coins
        var expectedCoins = coinsBefore
        val expectedBoosters = Booster.entries.associateWith { progress.boosterCount(it) }.toMutableMap()

        ProgressConfig.DAILY_REWARDS.forEachIndexed { index, reward ->
            val day = DAY + index
            val (next, given) = assertNotNull(progress.claimedDailyReward(day))
            assertEquals(reward, given)
            assertNull(next.claimedDailyReward(day), "a second gift on day $index")
            expectedCoins += reward.coins
            reward.boosters.forEach { (booster, count) -> expectedBoosters[booster] = expectedBoosters.getValue(booster) + count }
            progress = next
        }

        assertEquals(expectedCoins, progress.coins)
        Booster.entries.forEach { assertEquals(expectedBoosters[it], progress.boosterCount(it)) }
        assertEquals(0, progress.dailyReward.nextIndex)
    }

    @Test
    fun sanitizingBringsDamagedValuesBackIntoRange() {
        val damaged = PlayerProgress(
            version = 0,
            levels = mapOf(-4 to LevelRecord(3, 10), FIRST_LEVEL_NUMBER to LevelRecord(stars = 12, bestScore = -50)),
            coins = -100,
            boosters = mapOf(Booster.HAMMER to -3),
            lives = Lives(count = 40),
            dailyReward = DailyRewardState(lastClaimDay = DAY, claimedInCycle = 23),
        )

        val clean = damaged.sanitized()

        assertEquals(ProgressConfig.CURRENT_VERSION, clean.version)
        assertEquals(mapOf(FIRST_LEVEL_NUMBER to LevelRecord(stars = MAX_STARS, bestScore = 0)), clean.levels)
        assertEquals(0, clean.coins)
        Booster.entries.forEach { assertEquals(0, clean.boosterCount(it)) }
        assertEquals(MAX_LIVES, clean.lives.available(NOW))
        assertTrue(clean.dailyReward.claimedInCycle in ProgressConfig.DAILY_REWARDS.indices)
    }

    private fun game(moves: Int, level: Int = FIRST_LEVEL_NUMBER): SavedGame {
        var game = SavedGame(level, seed = SEED)
        repeat(moves) { game += SavedAction.Swap(Position(0, it), Position(1, it)) }
        return game
    }

    private companion object {
        const val LEVEL_COUNT = 60
        const val NOW = 1_750_000_000_000L
        const val DAY = 20_000L
        const val SEED = 7L
    }
}
