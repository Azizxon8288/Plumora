package uz.tayanch.candy.ui

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uz.tayanch.candy.audio.AudioPlayer
import uz.tayanch.candy.audio.Haptics
import uz.tayanch.candy.data.progress.Clock

/** DataStore without a file: each change is applied in one step, in order. */
internal class MemoryDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    private val mutex = Mutex()

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        mutex.withLock { transform(state.value).also { state.value = it } }
}

/** A clock that stands still at [now], in UTC. */
internal class FixedClock(private val now: Long) : Clock {
    override fun nowMillis(): Long = now

    override fun utcOffsetMillis(atMillis: Long): Long = 0
}

internal class SilentPlayer : AudioPlayer {
    override fun loadEffect(sound: Int, uri: String, voices: Int) = Unit

    override fun playEffect(sound: Int) = Unit

    override fun stopEffects() = Unit

    override fun loadMusic(uri: String, volume: Float) = Unit

    override fun playMusic() = Unit

    override fun pauseMusic() = Unit
}

internal class NoHaptics : Haptics {
    override fun light() = Unit

    override fun success() = Unit
}
