package uz.tayanch.candy.engine

/**
 * Every gameplay number of the engine. What differs between levels (size, colours, moves,
 * goals, blockers) lives in [Level]; everything else is tuned here.
 */
object GameConfig {
    /** Levels are numbered from this value on the map and in the game. */
    const val FIRST_LEVEL_NUMBER: Int = 1

    /** Shortest straight line of equal pieces that counts as a match. */
    const val MATCH_LENGTH: Int = 3

    /** A board side must be able to hold at least one match. */
    const val MIN_BOARD_SIDE: Int = MATCH_LENGTH

    /** Upper bound keeps cells large enough to tap on the smallest supported phones. */
    const val MAX_BOARD_SIDE: Int = 9

    /**
     * When the engine fills a cell without creating a ready-made match, at most two colours
     * are forbidden (one by each line through the cell), so three colours always leave a choice.
     */
    const val MIN_COLORS: Int = 3

    /** A straight line this long creates a rocket along the line. */
    const val ROCKET_LINE_LENGTH: Int = MATCH_LENGTH + 1

    /** A straight line this long creates a rainbow. */
    const val RAINBOW_LINE_LENGTH: Int = MATCH_LENGTH + 2

    /** A bomb clears every cell this many steps away, diagonals included: a 3x3 square. */
    const val BOMB_RADIUS: Int = 1

    /** Two bombs swapped together clear a 5x5 square. */
    const val BOMB_PAIR_RADIUS: Int = 2

    /** Two rockets swapped together clear one row and one column. */
    const val ROCKET_PAIR_HALF_WIDTH: Int = 0

    /** A rocket swapped with a bomb clears three rows and three columns. */
    const val ROCKET_BOMB_HALF_WIDTH: Int = 1

    const val MAX_ICE_LAYERS: Int = 2
    const val MAX_CRATE_LAYERS: Int = 3

    /** The clear caused by the player's swap is this cascade; every chain reaction after it is one more. */
    const val FIRST_CASCADE: Int = 1

    /** Points for each removed piece, multiplied by the cascade number. */
    const val POINTS_PER_PIECE: Int = 20

    const val ROCKET_CREATION_BONUS: Int = 60
    const val BOMB_CREATION_BONUS: Int = 100
    const val RAINBOW_CREATION_BONUS: Int = 200

    /** A won level is worth at least one star even below the one-star score. */
    const val MIN_STARS_ON_WIN: Int = 1

    /** Stars a level can give: one per threshold of [StarScores]. */
    const val MAX_STARS: Int = 3

    /** Moves the extra-moves booster adds. */
    const val BOOSTER_EXTRA_MOVES: Int = 5

    /** Random boards tried for a level before it is declared unplayable. */
    const val GENERATION_ATTEMPTS: Int = 1_000

    /** Random rearrangements tried when no move is left, before new pieces are generated. */
    const val SHUFFLE_ATTEMPTS: Int = 100

    /** Fresh sets of pieces tried after shuffling failed, before the level is lost. */
    const val REGENERATION_ATTEMPTS: Int = 100

    /** Bonus points for creating [special]; plain pieces earn none. */
    fun creationBonus(special: Special): Int = when (special) {
        Special.NONE -> 0
        Special.ROCKET_H, Special.ROCKET_V -> ROCKET_CREATION_BONUS
        Special.BOMB -> BOMB_CREATION_BONUS
        Special.RAINBOW -> RAINBOW_CREATION_BONUS
    }

    /** Points for removing [pieceCount] pieces in cascade number [cascade]. */
    fun piecePoints(pieceCount: Int, cascade: Int): Int = pieceCount * POINTS_PER_PIECE * cascade
}
