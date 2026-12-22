package uz.tayanch.candy.data.progress

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Stores [PlayerProgress] as one versioned value. Each change is a read-modify-write done in
 * one step by DataStore, so a change is either saved whole or not at all, and two changes
 * never overwrite each other.
 */
class ProgressRepository(
    private val dataStore: DataStore<Preferences>,
) {
    val progress: Flow<PlayerProgress> = dataStore.data
        .map { ProgressCodec.decode(it[PROGRESS]) }
        .distinctUntilChanged()

    suspend fun current(): PlayerProgress = progress.first()

    /** Applies [change] to the stored progress and returns the new value. */
    suspend fun update(change: (PlayerProgress) -> PlayerProgress): PlayerProgress =
        checkNotNull(updateWithResult { change(it) to Unit }).first

    /**
     * Applies [change] when it gives a new value, and returns that value with the change's
     * result; returns `null` and stores nothing when [change] gives `null`.
     */
    suspend fun <T> updateWithResult(change: (PlayerProgress) -> Pair<PlayerProgress, T>?): Pair<PlayerProgress, T>? {
        var outcome: Pair<PlayerProgress, T>? = null
        dataStore.edit { preferences ->
            val changed = change(ProgressCodec.decode(preferences[PROGRESS])) ?: return@edit
            preferences[PROGRESS] = ProgressCodec.encode(changed.first)
            outcome = changed
        }
        return outcome
    }

    internal companion object {
        /** Where the progress text is kept in the preferences file. */
        val PROGRESS = stringPreferencesKey("player_progress")
    }
}
