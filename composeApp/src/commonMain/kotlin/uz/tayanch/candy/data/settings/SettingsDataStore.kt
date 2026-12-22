package uz.tayanch.candy.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CoroutineScope
import okio.Path
import okio.Path.Companion.toPath

private const val PREFERENCES_FILE_NAME = "plumora_settings.preferences_pb"

/**
 * Creates the app's preferences store inside [directoryPath]: settings and the player's
 * progress. Platforms only supply the directory; the file name and corruption policy stay in
 * common code. A corrupted file is replaced with defaults instead of crashing the game.
 */
fun createPreferencesDataStore(directoryPath: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = corruptionHandler(),
        produceFile = { preferencesFile(directoryPath) },
    )

/**
 * The same store running on [scope]. Cancelling the scope closes the file, so it can be opened
 * again later, as after an app restart (used by tests).
 */
internal fun createPreferencesDataStore(directoryPath: String, scope: CoroutineScope): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = corruptionHandler(),
        scope = scope,
        produceFile = { preferencesFile(directoryPath) },
    )

internal fun preferencesFile(directoryPath: String): Path = directoryPath.toPath() / PREFERENCES_FILE_NAME

private fun corruptionHandler() = ReplaceFileCorruptionHandler { emptyPreferences() }
