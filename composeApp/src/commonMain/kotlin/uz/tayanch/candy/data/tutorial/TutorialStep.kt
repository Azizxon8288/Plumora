package uz.tayanch.candy.data.tutorial

import uz.tayanch.candy.engine.Special

/**
 * One lesson of an early level: the player is shown a move that teaches it and may make only
 * that move. [key] is the step's name in the level file.
 */
enum class TutorialStep(val key: String) {
    /** Three in a line: the best plain move. */
    MATCH("match"),

    /** Four in a line make a rocket. */
    ROCKET("rocket"),

    /** An L or T shape makes a bomb. */
    BOMB("bomb"),

    /** Five in a line make a rainbow. */
    RAINBOW("rainbow"),

    /** A special swapped into a match goes off. */
    LAUNCH("launch"),

    /** Two specials swapped together make a combination. */
    COMBINE("combine"),
    ;

    /** The specials this step's move must create, or none when it is not about creating one. */
    val creates: Set<Special>
        get() = when (this) {
            ROCKET -> setOf(Special.ROCKET_H, Special.ROCKET_V)
            BOMB -> setOf(Special.BOMB)
            RAINBOW -> setOf(Special.RAINBOW)
            MATCH, LAUNCH, COMBINE -> emptySet()
        }

    companion object {
        fun byKey(key: String): TutorialStep? = entries.firstOrNull { it.key == key }
    }
}
