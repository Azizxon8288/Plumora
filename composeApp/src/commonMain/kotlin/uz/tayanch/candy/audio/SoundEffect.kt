package uz.tayanch.candy.audio

import uz.tayanch.candy.engine.GameConfig

/** Every effect of the game; [file] is its name in [AudioConfig.FOLDER] without the extension. */
enum class SoundEffect(val file: String) {
    SWAP("swap"),
    REJECT("reject"),

    // One tone per cascade, each higher than the one before.
    MATCH_1("match_1"),
    MATCH_2("match_2"),
    MATCH_3("match_3"),
    MATCH_4("match_4"),
    MATCH_5("match_5"),
    MATCH_6("match_6"),

    ROCKET("rocket"),
    BOMB("bomb"),
    RAINBOW("rainbow"),
    HAMMER("hammer"),
    WIN("win"),
    LOSE("lose"),
    BUTTON("button"),
    ;

    companion object {
        private val matchTones = listOf(MATCH_1, MATCH_2, MATCH_3, MATCH_4, MATCH_5, MATCH_6)

        /** The match tone of [cascade]; cascades past the last tone keep the highest one. */
        fun match(cascade: Int): SoundEffect =
            matchTones[(cascade - GameConfig.FIRST_CASCADE).coerceIn(0, matchTones.lastIndex)]
    }
}

/** Short vibrations: a light tap for a special, a success pattern for a win. */
enum class HapticEffect { LIGHT, SUCCESS }

/** Why sound is paused; it comes back once every reason is over. */
enum class AudioInterruption {
    /** The app is in the background. */
    BACKGROUND,

    /** A full-screen ad is showing. */
    AD,
}
