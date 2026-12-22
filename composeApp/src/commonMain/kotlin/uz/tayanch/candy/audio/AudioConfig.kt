package uz.tayanch.candy.audio

/** Numbers of the sound layer. Gameplay numbers live in the engine's GameConfig. */
object AudioConfig {
    /** Folder of the sound files inside the app's resources. */
    const val FOLDER = "files/audio"
    const val EXTENSION = "wav"
    const val MUSIC_FILE = "music_garden"

    /** Music plays under the effects, quieter than them. */
    const val MUSIC_VOLUME = 0.45f

    /** Copies of one effect that may sound at the same time (quick cascades repeat sounds). */
    const val EFFECT_VOICES = 3

    /** Effects of any kind that may sound at the same time. */
    const val MAX_EFFECT_STREAMS = 8
}
