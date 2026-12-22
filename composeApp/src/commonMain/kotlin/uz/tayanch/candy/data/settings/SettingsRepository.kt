package uz.tayanch.candy.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<GameSettings> = dataStore.data
        .map { preferences ->
            GameSettings(
                musicEnabled = preferences[MUSIC_ENABLED] ?: GameSettings.Default.musicEnabled,
                effectsEnabled = preferences[EFFECTS_ENABLED] ?: GameSettings.Default.effectsEnabled,
                vibrationEnabled = preferences[VIBRATION_ENABLED] ?: GameSettings.Default.vibrationEnabled,
                reduceEffects = preferences[REDUCE_EFFECTS] ?: GameSettings.Default.reduceEffects,
            )
        }
        .distinctUntilChanged()

    suspend fun setMusicEnabled(enabled: Boolean) {
        dataStore.edit { it[MUSIC_ENABLED] = enabled }
    }

    suspend fun setEffectsEnabled(enabled: Boolean) {
        dataStore.edit { it[EFFECTS_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        dataStore.edit { it[VIBRATION_ENABLED] = enabled }
    }

    suspend fun setReduceEffects(enabled: Boolean) {
        dataStore.edit { it[REDUCE_EFFECTS] = enabled }
    }

    private companion object {
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")

        // The single "sound" switch of earlier versions meant the effects: its value carries over.
        val EFFECTS_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val REDUCE_EFFECTS = booleanPreferencesKey("reduce_effects")
    }
}
