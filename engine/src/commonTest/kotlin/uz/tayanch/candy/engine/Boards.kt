package uz.tayanch.candy.engine

/**
 * Hand-made 5x5 boards without a waiting match. In each one, dragging the grape at (3, 2)
 * up to (2, 2) (or the cell named in the comment) makes the match the name says.
 */
internal object Boards {

    /** Three grapes in row 2: (2, 0), (2, 1) and the dragged one. */
    val THREE_MATCH = arrayOf(
        "P G A L C",
        "A L C O P",
        "G G P L A",
        "P G G L C",
        "A L C O P",
    )

    /** Four grapes in row 2. */
    val FOUR_IN_ROW = arrayOf(
        "P G A L C",
        "A L C O P",
        "G G P G A",
        "P G G L C",
        "A L C O P",
    )

    /** [FOUR_IN_ROW] turned on its side: drag (2, 3) left to (2, 2) for four grapes in column 2. */
    val FOUR_IN_COLUMN = arrayOf(
        "P A G P A",
        "G L G G L",
        "A C P G C",
        "L O G L O",
        "C P A C P",
    )

    /** Five grapes in row 2. */
    val FIVE_IN_ROW = arrayOf(
        "P G A L C",
        "A L C O P",
        "G G P G G",
        "P G G L C",
        "A L C O P",
    )

    /** Drag (3, 0) up to (2, 0): grapes in column 0 and row 2 form an L. */
    val L_SHAPE = arrayOf(
        "G G A L C",
        "G L C O P",
        "C G G L A",
        "G G A L C",
        "A L C O P",
    )

    /** [THREE_MATCH] with a row rocket in the match. */
    val ROCKET_IN_MATCH = arrayOf(
        "P G A L C",
        "A L C O P",
        "G- G P L A",
        "P G G L C",
        "A L C O P",
    )

    /** [ROCKET_IN_MATCH] with a bomb at the end of the rocket's row. */
    val ROCKET_THEN_BOMB = arrayOf(
        "P G A L C",
        "A L C O P",
        "G- G P L A*",
        "P G G L C",
        "A L C O P",
    )
}
