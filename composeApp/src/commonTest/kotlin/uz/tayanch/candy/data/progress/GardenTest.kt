package uz.tayanch.candy.data.progress

import uz.tayanch.candy.data.progress.GardenConfig.LEVELS_PER_FEATURE
import uz.tayanch.candy.data.progress.GardenConfig.RESTORE_COINS
import uz.tayanch.candy.data.progress.GardenConfig.STARS_TO_RESTORE
import uz.tayanch.candy.engine.GameConfig.FIRST_LEVEL_NUMBER
import uz.tayanch.candy.engine.GameConfig.MAX_STARS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GardenTest {

    @Test
    fun theChaptersFollowEachOtherWithoutGapsFromTheFirstLevel() {
        var next = FIRST_LEVEL_NUMBER
        GardenFeature.entries.forEach { feature ->
            assertEquals(next, feature.levels.first, feature.name)
            assertEquals(LEVELS_PER_FEATURE, feature.levels.count(), feature.name)
            next = feature.levels.last + 1
        }
    }

    @Test
    fun eachPieceStandsBesideTheLastStoneOfItsChapter() {
        GardenFeature.entries.forEach { feature ->
            assertEquals(feature, GardenFeature.endingAt(feature.levels.last))
            assertNull(GardenFeature.endingAt(feature.levels.first))
        }
    }

    @Test
    fun onlyTheBestStarsOfTheChaptersOwnLevelsCount() {
        val fountain = GardenFeature.FOUNTAIN
        val progress = PlayerProgress()
            .won(fountain.levels.first, score = 1_000, stars = 1).first
            .won(fountain.levels.first, score = 2_000, stars = 3).first
            .won(fountain.levels.last, score = 1_000, stars = 2).first
            // The first level of the next chapter belongs to the next piece.
            .won(fountain.levels.last + 1, score = 1_000, stars = 3).first

        assertEquals(3 + 2, progress.gardenStars(fountain))
        assertEquals(3, progress.gardenStars(GardenFeature.POMEGRANATE_TREE))
    }

    @Test
    fun aPieceCannotBeRestoredWithoutEnoughStars() {
        val progress = withStars(GardenFeature.FOUNTAIN, STARS_TO_RESTORE - 1)

        assertFalse(progress.garden().first().canRestore)
        assertNull(progress.restoredGardenFeature(GardenFeature.FOUNTAIN))
    }

    @Test
    fun restoringAPieceGivesItsCoinsOnce() {
        val progress = withStars(GardenFeature.FOUNTAIN, STARS_TO_RESTORE)
        assertTrue(progress.garden().first().canRestore)

        val restored = assertNotNull(progress.restoredGardenFeature(GardenFeature.FOUNTAIN))

        assertEquals(progress.coins + RESTORE_COINS, restored.coins)
        val fountain = restored.garden().first()
        assertTrue(fountain.restored)
        assertFalse(fountain.canRestore)
        assertNull(restored.restoredGardenFeature(GardenFeature.FOUNTAIN))
    }

    @Test
    fun theRestoredPiecesAreStoredAndReadBack() {
        val restored = assertNotNull(withStars(GardenFeature.FOUNTAIN, STARS_TO_RESTORE).restoredGardenFeature(GardenFeature.FOUNTAIN))

        val read = ProgressCodec.decode(ProgressCodec.encode(restored))

        assertEquals(setOf(GardenFeature.FOUNTAIN.ordinal), read.restoredGarden)
    }

    @Test
    fun progressFromTheFirstVersionHasNoPieceRestored() {
        val text = """{"version":1,"coins":70,"levels":{"1":{"stars":3,"bestScore":900}}}"""

        val progress = ProgressCodec.decode(text)

        assertEquals(emptySet(), progress.restoredGarden)
        assertEquals(ProgressConfig.CURRENT_VERSION, progress.version)
        assertEquals(70, progress.coins)
    }

    @Test
    fun piecesThatDoNotExistAreDroppedWhenRead() {
        val text = """{"version":2,"restoredGarden":[0,-1,${GardenFeature.entries.size}]}"""

        assertEquals(setOf(0), ProgressCodec.decode(text).restoredGarden)
    }

    /** Progress with [stars] in [feature]'s chapter, spread over its levels, best first. */
    private fun withStars(feature: GardenFeature, stars: Int): PlayerProgress {
        var progress = PlayerProgress()
        var left = stars
        feature.levels.forEach { level ->
            val earned = minOf(left, MAX_STARS)
            if (earned > 0) progress = progress.won(level, score = 1_000, stars = earned).first
            left -= earned
        }
        return progress
    }
}
