package uz.tayanch.candy.data.progress

import uz.tayanch.candy.engine.GameConfig

/**
 * The pieces of the garden on the map, one for each chapter of levels, in chapter order: the
 * fountain belongs to the first chapter, the pool to the last. The stars of a chapter's levels
 * restore its piece.
 */
enum class GardenFeature {
    FOUNTAIN,
    POMEGRANATE_TREE,
    GRAPE_ARBOR,
    PAVILION,
    APRICOT_TREE,
    POOL,
    ;

    /** The chapter's levels, numbered as on the map. */
    val levels: IntRange
        get() {
            val first = GameConfig.FIRST_LEVEL_NUMBER + ordinal * GardenConfig.LEVELS_PER_FEATURE
            return first until first + GardenConfig.LEVELS_PER_FEATURE
        }

    companion object {
        /** The piece whose chapter ends with [levelNumber], if any: it stands beside that stone. */
        fun endingAt(levelNumber: Int): GardenFeature? = entries.firstOrNull { it.levels.last == levelNumber }
    }
}

/** The numbers of the garden: chapter length, the stars a piece needs and what restoring it gives. */
object GardenConfig {
    const val LEVELS_PER_FEATURE: Int = 10

    /** Two stars a level on average restore a chapter's piece. */
    const val STARS_TO_RESTORE: Int = 20

    /** Coins given once, when a piece is restored. */
    const val RESTORE_COINS: Int = 100
}

/**
 * Where a garden piece stands: [stars] collected in its chapter (best result of each level),
 * and whether it is [restored] already, its coins taken.
 */
data class GardenProgress(val feature: GardenFeature, val stars: Int, val restored: Boolean) {
    /** Enough stars, not restored yet: the restoration can be celebrated and its coins taken. */
    val canRestore: Boolean get() = !restored && stars >= GardenConfig.STARS_TO_RESTORE
}
