package uz.tayanch.candy.audio

import uz.tayanch.candy.data.settings.GameSettings
import uz.tayanch.candy.engine.GameStep

/**
 * The game's sound and vibration, as the player's settings allow. Music plays while it is
 * switched on and nothing interrupts it; effects and vibration are skipped while switched off
 * or interrupted. Nothing sounds before the stored settings are known.
 *
 * Every call comes from the main thread.
 */
class GameAudio(
    private val player: AudioPlayer,
    private val haptics: Haptics,
) {
    private var settings: GameSettings? = null
    private val interruptions = mutableSetOf<AudioInterruption>()
    private var loaded = false
    private var musicPlaying = false

    /** Loads every sound once; later calls do nothing. [uriOf] gives a resource path's URI. */
    fun load(uriOf: (path: String) -> String) {
        if (loaded) return
        for (effect in SoundEffect.entries) {
            player.loadEffect(effect.ordinal, uriOf(path(effect.file)), AudioConfig.EFFECT_VOICES)
        }
        player.loadMusic(uriOf(path(AudioConfig.MUSIC_FILE)), AudioConfig.MUSIC_VOLUME)
        loaded = true
        updateMusic()
    }

    fun applySettings(newSettings: GameSettings) {
        settings = newSettings
        updateMusic()
    }

    /** Pauses all sound for [reason] (the app went to the background, an ad opened). */
    fun interrupt(reason: AudioInterruption) {
        if (!interruptions.add(reason)) return
        player.stopEffects()
        updateMusic()
    }

    /** [reason] is over; sound comes back once no other reason is left. */
    fun endInterruption(reason: AudioInterruption) {
        if (interruptions.remove(reason)) updateMusic()
    }

    fun play(effect: SoundEffect) {
        if (loaded && interruptions.isEmpty() && settings?.effectsEnabled == true) player.playEffect(effect.ordinal)
    }

    fun vibrate(effect: HapticEffect) {
        if (interruptions.isNotEmpty() || settings?.vibrationEnabled != true) return
        when (effect) {
            HapticEffect.LIGHT -> haptics.light()
            HapticEffect.SUCCESS -> haptics.success()
        }
    }

    /** The sounds and vibration of an animated step of a move. */
    fun onStep(step: GameStep) {
        StepFeedback.sounds(step).forEach(::play)
        StepFeedback.haptic(step)?.let(::vibrate)
    }

    private fun updateMusic() {
        val shouldPlay = loaded && interruptions.isEmpty() && settings?.musicEnabled == true
        if (shouldPlay == musicPlaying) return
        musicPlaying = shouldPlay
        if (shouldPlay) player.playMusic() else player.pauseMusic()
    }

    private fun path(file: String): String = "${AudioConfig.FOLDER}/$file.${AudioConfig.EXTENSION}"
}
