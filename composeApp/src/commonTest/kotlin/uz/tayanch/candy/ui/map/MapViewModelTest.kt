package uz.tayanch.candy.ui.map

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.tayanch.candy.ads.AdService
import uz.tayanch.candy.ads.FakeAdsManager
import uz.tayanch.candy.audio.GameAudio
import uz.tayanch.candy.data.level.LevelRepository
import uz.tayanch.candy.data.progress.GardenConfig
import uz.tayanch.candy.data.progress.GardenFeature
import uz.tayanch.candy.data.progress.PlayerProgress
import uz.tayanch.candy.data.progress.ProgressRepository
import uz.tayanch.candy.data.settings.SettingsRepository
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.ui.FixedClock
import uz.tayanch.candy.ui.MemoryDataStore
import uz.tayanch.candy.ui.NoHaptics
import uz.tayanch.candy.ui.SilentPlayer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * The garden on the map: a restoration opens by itself once its chapter has the stars, waits
 * for other dialogs, gives its coins once, and a tapped piece tells what it still needs.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    private val store = MemoryDataStore()
    private val clock = FixedClock(NOW)
    private val created = mutableListOf<MapViewModel>()

    @BeforeTest
    fun useTestMainThread() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMainThread() {
        Dispatchers.resetMain()
    }

    /**
     * Runs [body], then closes the maps it opened before the test ends: their clock ticks
     * forever, and runTest would keep running it.
     */
    private fun mapTest(body: suspend TestScope.() -> Unit) = runTest(timeout = TEST_TIMEOUT) {
        try {
            body()
        } finally {
            created.forEach { it.viewModelScope.cancel() }
        }
    }

    @Test
    fun aChapterWithEnoughStarsCelebratesItsPieceByItself() = mapTest {
        storeStars(GardenFeature.FOUNTAIN, GardenConfig.STARS_TO_RESTORE)

        val garden = assertNotNull(open().uiState.value.garden)

        assertEquals(GardenFeature.FOUNTAIN, garden.garden.feature)
        assertTrue(garden.celebrate)
    }

    @Test
    fun theCelebrationWaitsUntilTheDailyGiftIsClosed() = mapTest {
        storeStars(GardenFeature.FOUNTAIN, GardenConfig.STARS_TO_RESTORE)
        val map = open()

        map.openDailyReward()
        assertNull(map.uiState.value.garden)

        map.dismissDailyReward()
        assertNotNull(map.uiState.value.garden)
    }

    @Test
    fun restoringGivesTheCoinsOnceAndEndsTheCelebration() = mapTest {
        storeStars(GardenFeature.FOUNTAIN, GardenConfig.STARS_TO_RESTORE)
        val map = open()
        val coins = map.uiState.value.coins

        map.restoreGarden(GardenFeature.FOUNTAIN)
        map.restoreGarden(GardenFeature.FOUNTAIN)
        runCurrent()

        assertEquals(coins + GardenConfig.RESTORE_COINS, map.uiState.value.coins)
        assertNull(map.uiState.value.garden)
        val stone = map.uiState.value.nodes?.single { it.number == GardenFeature.FOUNTAIN.levels.last }
        assertEquals(true, stone?.garden?.restored)
    }

    @Test
    fun aTappedPieceWithoutEnoughStarsShowsWhatItNeeds() = mapTest {
        storeStars(GardenFeature.FOUNTAIN, GardenConfig.STARS_TO_RESTORE - 1)
        val map = open()
        assertNull(map.uiState.value.garden)

        map.selectGarden(GardenFeature.FOUNTAIN)
        val garden = assertNotNull(map.uiState.value.garden)
        assertFalse(garden.celebrate)
        assertEquals(GardenConfig.STARS_TO_RESTORE - 1, garden.garden.stars)

        map.dismissGarden()
        assertNull(map.uiState.value.garden)
    }

    /** Wins in [feature]'s chapter worth [stars] in all, three stars a level while they last. */
    private suspend fun storeStars(feature: GardenFeature, stars: Int) {
        ProgressRepository(store).update {
            var progress = PlayerProgress()
            var left = stars
            feature.levels.forEach { level ->
                val earned = minOf(left, GameConfig.MAX_STARS)
                if (earned > 0) progress = progress.won(level, score = 1_000, stars = earned).first
                left -= earned
            }
            progress
        }
    }

    // The map's clock ticks forever, so the test runs what is due now instead of until idle.
    private fun TestScope.open(): MapViewModel {
        val ads = FakeAdsManager()
        val map = MapViewModel(
            levels = LevelRepository { levelsJson() },
            progressRepository = ProgressRepository(store),
            clock = clock,
            settings = SettingsRepository(store),
            ads = AdService(ads, GameAudio(SilentPlayer(), NoHaptics()), clock),
        )
        created += map
        runCurrent()
        return map
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
        val TEST_TIMEOUT = 30.seconds

        /** One plain level for each stone of the first chapter, so the fountain has its stone. */
        fun levelsJson(): String = GardenFeature.FOUNTAIN.levels.joinToString(
            prefix = """{ "version": 1, "levels": [""",
            postfix = "] }",
        ) { id ->
            """{ "id": $id, "seed": $id, "size": {"rows": 7, "columns": 6}, "colors": 5, "moves": 20,
                "goals": [{"type": "score", "target": 1000}], "stars": [1000, 2000, 3000] }"""
        }
    }
}
