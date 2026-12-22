package uz.tayanch.candy.data.settings

/** Player preferences that survive app restarts. Music, sound effects and vibration are separate. */
data class GameSettings(
    val musicEnabled: Boolean,
    val effectsEnabled: Boolean,
    val vibrationEnabled: Boolean,
    /** Turns off screen shake and particles for players who find them distracting. */
    val reduceEffects: Boolean,
) {
    companion object {
        val Default: GameSettings = GameSettings(
            musicEnabled = true,
            effectsEnabled = true,
            vibrationEnabled = true,
            reduceEffects = false,
        )
    }
}
