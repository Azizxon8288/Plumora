package uz.tayanch.candy.data.progress

import uz.tayanch.candy.data.game.SavedAction
import uz.tayanch.candy.data.game.SavedGame
import uz.tayanch.candy.engine.GameConfig.FIRST_LEVEL_NUMBER
import uz.tayanch.candy.engine.Position
import kotlin.test.Test
import kotlin.test.assertEquals

class ProgressCodecTest {

    @Test
    fun everythingStoredComesBackTheSame() {
        val progress = PlayerProgress(
            levels = mapOf(1 to LevelRecord(3, 12_000), 2 to LevelRecord(1, 3_400)),
            coins = 275,
            boosters = mapOf(Booster.HAMMER to 2, Booster.SHUFFLE to 0, Booster.EXTRA_MOVES to 5),
            lives = Lives(count = 2, refillStartedAt = 1_750_000_000_000L),
            dailyReward = DailyRewardState(lastClaimDay = 20_000L, claimedInCycle = 4),
            currentGame = SavedGame(
                levelNumber = 3,
                seed = -98_765L,
                actions = listOf(
                    SavedAction.Swap(Position(2, 3), Position(2, 4)),
                    SavedAction.Hammer(Position(5, 1)),
                    SavedAction.Shuffle,
                    SavedAction.ExtraMoves(5),
                ),
            ),
        )

        assertEquals(progress, ProgressCodec.decode(ProgressCodec.encode(progress)))
    }

    @Test
    fun nothingStoredMeansAFreshStart() {
        assertEquals(PlayerProgress(), ProgressCodec.decode(null))
    }

    @Test
    fun damagedTextNeverCrashesAndGivesAFreshStart() {
        val damaged = listOf(
            "",
            "{",
            "null",
            "[1,2,3]",
            "not json at all",
            """{"coins":"many"}""",
            """{"levels":{"one":{"stars":3,"bestScore":1}}}""",
            """{"boosters":{"ROCKET":3}}""",
            """{"currentGame":{"levelNumber":1,"seed":1,"actions":[{"type":"teleport"}]}}""",
            ProgressCodec.encode(PlayerProgress(coins = 999)).dropLast(7),
        )

        damaged.forEach { text -> assertEquals(PlayerProgress(), ProgressCodec.decode(text), text) }
    }

    @Test
    fun readableValuesOutOfRangeAreRepaired() {
        val text = """{"version":1,"coins":-40,"lives":{"count":-2},"levels":{"1":{"stars":9,"bestScore":-1}}}"""

        val progress = ProgressCodec.decode(text)

        assertEquals(0, progress.coins)
        assertEquals(0, progress.lives.count)
        assertEquals(LevelRecord(3, 0), progress.record(FIRST_LEVEL_NUMBER))
    }

    @Test
    fun keysFromANewerVersionAreSkipped() {
        val text = """{"version":1,"coins":120,"seasonPass":{"tier":4}}"""

        assertEquals(120, ProgressCodec.decode(text).coins)
    }
}
