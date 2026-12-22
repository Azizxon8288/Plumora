package uz.tayanch.candy.audio

/**
 * Plays the sound files. Android implements it with SoundPool and MediaPlayer; iOS in Swift
 * with AVAudioPlayer (iosApp), handed to Kotlin when the app starts. Every call comes from the
 * main thread. A sound played before it is loaded is skipped.
 */
interface AudioPlayer {
    /**
     * Loads effect number [sound] from the file at [uri], ready to play at once. Up to [voices]
     * copies of it may sound together.
     */
    fun loadEffect(sound: Int, uri: String, voices: Int)

    fun playEffect(sound: Int)

    /** Stops every effect that is sounding now. */
    fun stopEffects()

    /** Loads the looping music from [uri], at [volume] between 0 and 1. It starts paused. */
    fun loadMusic(uri: String, volume: Float)

    /** Starts the music, or continues it where it was paused. */
    fun playMusic()

    fun pauseMusic()
}

/** The device's vibration. Android implements it with Vibrator; iOS in Swift (iosApp). */
interface Haptics {
    fun light()

    fun success()
}
