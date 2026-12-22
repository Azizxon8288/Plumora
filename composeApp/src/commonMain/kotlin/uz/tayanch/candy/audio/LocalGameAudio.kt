package uz.tayanch.candy.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** The app's [GameAudio], provided once at the root (App). */
val LocalGameAudio = staticCompositionLocalOf<GameAudio> { error("GameAudio is provided by App") }

/** [onClick] with the button sound in front of it. */
@Composable
fun withClickSound(onClick: () -> Unit): () -> Unit {
    val audio = LocalGameAudio.current
    return {
        audio.play(SoundEffect.BUTTON)
        onClick()
    }
}
