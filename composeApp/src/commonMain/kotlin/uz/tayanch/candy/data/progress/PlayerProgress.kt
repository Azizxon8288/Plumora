package uz.tayanch.candy.data.progress

import kotlinx.serialization.Serializable
import uz.tayanch.candy.ads.AdConfig
import uz.tayanch.candy.data.game.SavedGame
import uz.tayanch.candy.engine.GameConfig

/** The best result on a completed level. */
@Serializable
data class LevelRecord(val stars: Int, val bestScore: Int)

/** What a win brought: [coins] earned, and whether the score beat the previous best. */
data class WinReward(val coins: Int, val isNewBest: Boolean)

/**
 * Everything the player has earned, stored as one versioned value so each change is saved in
 * one step: completed levels with their best results, coins, boosters, lives, the daily reward
 * cycle and the level in progress.
 *
 * Every rule is a pure function returning a new value; times come from outside.
 */
@Serializable
data class PlayerProgress(
    val version: Int = ProgressConfig.CURRENT_VERSION,
    val levels: Map<Int, LevelRecord> = emptyMap(),
    val coins: Int = ProgressConfig.STARTING_COINS,
    val boosters: Map<Booster, Int> = Booster.entries.associateWith { ProgressConfig.STARTING_BOOSTERS_EACH },
    val lives: Lives = Lives(),
    val dailyReward: DailyRewardState = DailyRewardState(),
    val currentGame: SavedGame? = null,
    /** Garden pieces already restored, by their [GardenFeature.ordinal]: their coins were given. */
    val restoredGarden: Set<Int> = emptySet(),
) {
    fun record(levelNumber: Int): LevelRecord? = levels[levelNumber]

    fun boosterCount(booster: Booster): Int = boosters[booster] ?: 0

    /** The furthest level open to the player: the one after the furthest completed level. */
    fun unlockedLevel(levelCount: Int): Int {
        val next = (levels.keys.maxOrNull() ?: (GameConfig.FIRST_LEVEL_NUMBER - 1)) + 1
        return next.coerceAtMost(GameConfig.FIRST_LEVEL_NUMBER + levelCount - 1)
    }

    fun isUnlocked(levelNumber: Int, levelCount: Int): Boolean =
        levelNumber in GameConfig.FIRST_LEVEL_NUMBER..unlockedLevel(levelCount)

    /**
     * A new attempt at [game]'s level begins. An attempt at another level that was never
     * finished, with at least one move made, counts as lost.
     */
    fun startedGame(game: SavedGame, now: Long): PlayerProgress {
        val abandoned = currentGame
        val base = if (abandoned != null && abandoned.levelNumber != game.levelNumber && abandoned.movesMade > 0) {
            copy(lives = lives.minusOne(now))
        } else {
            this
        }
        return base.copy(currentGame = game)
    }

    fun withGame(game: SavedGame): PlayerProgress = copy(currentGame = game)

    /** [levelNumber] was won: coins for its stars, and the best result is kept. */
    fun won(levelNumber: Int, score: Int, stars: Int): Pair<PlayerProgress, WinReward> {
        val previous = levels[levelNumber]
        val record = LevelRecord(
            stars = maxOf(stars, previous?.stars ?: 0),
            bestScore = maxOf(score, previous?.bestScore ?: 0),
        )
        val reward = WinReward(coins = stars * ProgressConfig.COINS_PER_STAR, isNewBest = previous == null || score > previous.bestScore)
        val next = copy(levels = levels + (levelNumber to record), coins = coins + reward.coins, currentGame = null)
        return next to reward
    }

    /** The attempt was lost: one life is gone. */
    fun lost(now: Long): PlayerProgress = copy(lives = lives.minusOne(now), currentGame = null)

    /**
     * A lost attempt goes on after all ([game] already holds its second chance): the life it
     * cost comes back and the attempt is the level in progress again.
     */
    fun continued(game: SavedGame, now: Long): PlayerProgress = copy(lives = lives.plusOne(now), currentGame = game)

    /** One extra life, for watching a rewarded ad. */
    fun withBonusLife(now: Long): PlayerProgress = copy(lives = lives.plusOne(now))

    /** A win's coins once more ([AdConfig.WIN_COINS_MULTIPLIER] in all), for watching a rewarded ad. */
    fun withWinCoinsMultiplied(reward: WinReward): PlayerProgress =
        copy(coins = coins + reward.coins * (AdConfig.WIN_COINS_MULTIPLIER - 1))

    /** The player left a running attempt: it counts as lost once a move was made. */
    fun left(now: Long): PlayerProgress =
        if ((currentGame?.movesMade ?: 0) > 0) lost(now) else copy(currentGame = null)

    /** One [booster] bought with coins, or `null` when the coins do not cover its price. */
    fun bought(booster: Booster): PlayerProgress? {
        val price = ProgressConfig.price(booster)
        if (coins < price) return null
        return copy(coins = coins - price, boosters = boosters + (booster to boosterCount(booster) + 1))
    }

    /** One [booster] used on [game] (which already holds the action), or `null` when none is left. */
    fun usedBooster(booster: Booster, game: SavedGame): PlayerProgress? {
        val count = boosterCount(booster)
        if (count == 0) return null
        return copy(boosters = boosters + (booster to count - 1), currentGame = game)
    }

    /** Today's daily reward, or `null` when it was already claimed today. */
    fun claimedDailyReward(today: Long): Pair<PlayerProgress, Reward>? {
        if (!dailyReward.canClaim(today)) return null
        val reward = ProgressConfig.DAILY_REWARDS[dailyReward.nextIndex]
        val gained = boosters.toMutableMap()
        reward.boosters.forEach { (booster, count) -> gained[booster] = boosterCount(booster) + count }
        val next = copy(coins = coins + reward.coins, boosters = gained, dailyReward = dailyReward.claimed(today))
        return next to reward
    }

    /** Stars collected in [feature]'s chapter: the best result of each of its levels. */
    fun gardenStars(feature: GardenFeature): Int = feature.levels.sumOf { levels[it]?.stars ?: 0 }

    /** Every garden piece with its stars and whether it is restored. */
    fun garden(): List<GardenProgress> = GardenFeature.entries.map { feature ->
        GardenProgress(feature, gardenStars(feature), feature.ordinal in restoredGarden)
    }

    /**
     * [feature] is restored: its coins are given once. `null` when its chapter does not have
     * the stars yet or it was restored before.
     */
    fun restoredGardenFeature(feature: GardenFeature): PlayerProgress? {
        if (feature.ordinal in restoredGarden || gardenStars(feature) < GardenConfig.STARS_TO_RESTORE) return null
        return copy(restoredGarden = restoredGarden + feature.ordinal, coins = coins + GardenConfig.RESTORE_COINS)
    }

    /** Lives worked out for [now] and stored that way (used when the clock moved back). */
    fun withSettledLives(now: Long): PlayerProgress = copy(lives = lives.settled(now))

    /**
     * Values a damaged or edited file could hold, brought back into range: no negative coins
     * or boosters, lives and stars within their limits, only garden pieces that exist.
     */
    fun sanitized(): PlayerProgress = copy(
        version = ProgressConfig.CURRENT_VERSION,
        levels = levels
            .filterKeys { it >= GameConfig.FIRST_LEVEL_NUMBER }
            .mapValues { (_, record) ->
                LevelRecord(record.stars.coerceIn(GameConfig.MIN_STARS_ON_WIN, GameConfig.MAX_STARS), record.bestScore.coerceAtLeast(0))
            },
        coins = coins.coerceAtLeast(0),
        boosters = Booster.entries.associateWith { (boosters[it] ?: 0).coerceAtLeast(0) },
        lives = lives.copy(count = lives.count.coerceIn(0, ProgressConfig.MAX_LIVES)),
        dailyReward = dailyReward.copy(claimedInCycle = dailyReward.nextIndex),
        restoredGarden = restoredGarden.filterTo(mutableSetOf()) { it in GardenFeature.entries.indices },
    )
}
