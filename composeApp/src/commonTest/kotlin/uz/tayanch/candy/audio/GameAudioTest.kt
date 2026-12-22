package uz.tayanch.candy.audio

import uz.tayanch.candy.data.settings.GameSettings
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.GameStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameAudioTest {

    private val player = FakePlayer()
    private val haptics = FakeHaptics()
    private val audio = GameAudio(player, haptics)

    @Test
    fun everySoundIsLoadedOnceFromTheAudioFolder() {
        audio.load { path -> "test://$path" }
        audio.load { path -> "again://$path" }
        assertEquals(SoundEffect.entries.size, player.effectUris.size)
        assertEquals("test://files/audio/match_3.wav", player.effectUris[SoundEffect.MATCH_3.ordinal])
        assertEquals("test://files/audio/music_garden.wav", player.musicUri)
        assertEquals(1, player.musicLoads)
    }

    @Test
    fun nothingPlaysBeforeTheSettingsAreKnown() {
        audio.load { it }
        audio.play(SoundEffect.SWAP)
        audio.vibrate(HapticEffect.LIGHT)
        assertTrue(player.played.isEmpty())
        assertFalse(player.musicPlaying)
        assertEquals(0, haptics.taps)
    }

    @Test
    fun musicStartsOnceBothLoadedAndAllowed() {
        audio.applySettings(GameSettings.Default)
        assertFalse(player.musicPlaying, "no music before the files are loaded")
        audio.load { it }
        assertTrue(player.musicPlaying)
        audio.applySettings(GameSettings.Default)
        assertEquals(1, player.musicStarts, "the same settings again do not restart the music")
    }

    @Test
    fun musicEffectsAndVibrationAreSwitchedOffSeparately() {
        audio.load { it }
        audio.applySettings(GameSettings.Default.copy(musicEnabled = false))
        assertFalse(player.musicPlaying)
        audio.play(SoundEffect.BUTTON)
        assertEquals(listOf(SoundEffect.BUTTON.ordinal), player.played)

        audio.applySettings(GameSettings.Default.copy(effectsEnabled = false))
        assertTrue(player.musicPlaying)
        audio.play(SoundEffect.BUTTON)
        audio.vibrate(HapticEffect.LIGHT)
        assertEquals(1, player.played.size, "effects off")
        assertEquals(1, haptics.taps, "vibration still on")

        audio.applySettings(GameSettings.Default.copy(vibrationEnabled = false))
        audio.vibrate(HapticEffect.SUCCESS)
        assertEquals(0, haptics.successes)
    }

    @Test
    fun anInterruptionSilencesEverythingUntilItEnds() {
        audio.load { it }
        audio.applySettings(GameSettings.Default)
        audio.interrupt(AudioInterruption.BACKGROUND)
        assertFalse(player.musicPlaying)
        assertEquals(1, player.effectStops, "effects still ringing are cut")
        audio.play(SoundEffect.WIN)
        audio.vibrate(HapticEffect.SUCCESS)
        assertTrue(player.played.isEmpty())
        assertEquals(0, haptics.successes)

        audio.endInterruption(AudioInterruption.BACKGROUND)
        assertTrue(player.musicPlaying)
        audio.play(SoundEffect.WIN)
        assertEquals(listOf(SoundEffect.WIN.ordinal), player.played)
    }

    @Test
    fun soundComesBackOnlyWhenEveryReasonIsOver() {
        audio.load { it }
        audio.applySettings(GameSettings.Default)
        audio.interrupt(AudioInterruption.AD)
        audio.interrupt(AudioInterruption.BACKGROUND)
        audio.interrupt(AudioInterruption.AD)
        assertEquals(2, player.effectStops, "the same reason twice changes nothing")
        audio.endInterruption(AudioInterruption.BACKGROUND)
        assertFalse(player.musicPlaying, "the ad is still showing")
        audio.endInterruption(AudioInterruption.AD)
        assertTrue(player.musicPlaying)
        val starts = player.musicStarts
        audio.endInterruption(AudioInterruption.AD)
        assertEquals(starts, player.musicStarts, "ending a reason that is not active changes nothing")
    }

    @Test
    fun aStepPlaysItsSoundsAndVibration() {
        audio.load { it }
        audio.applySettings(GameSettings.Default)
        audio.onStep(GameStep(listOf(GameEvent.Won(stars = 3, score = WIN_SCORE))))
        assertEquals(listOf(SoundEffect.WIN.ordinal), player.played)
        assertEquals(1, haptics.successes)
    }

    private class FakePlayer : AudioPlayer {
        val effectUris = mutableMapOf<Int, String>()
        val played = mutableListOf<Int>()
        var musicUri: String? = null
        var musicLoads = 0
        var musicPlaying = false
        var musicStarts = 0
        var effectStops = 0

        override fun loadEffect(sound: Int, uri: String, voices: Int) {
            effectUris[sound] = uri
        }

        override fun playEffect(sound: Int) {
            played += sound
        }

        override fun stopEffects() {
            effectStops++
        }

        override fun loadMusic(uri: String, volume: Float) {
            musicUri = uri
            musicLoads++
        }

        override fun playMusic() {
            musicPlaying = true
            musicStarts++
        }

        override fun pauseMusic() {
            musicPlaying = false
        }
    }

    private class FakeHaptics : Haptics {
        var taps = 0
        var successes = 0

        override fun light() {
            taps++
        }

        override fun success() {
            successes++
        }
    }

    private companion object {
        const val WIN_SCORE = 9_000
    }
}
