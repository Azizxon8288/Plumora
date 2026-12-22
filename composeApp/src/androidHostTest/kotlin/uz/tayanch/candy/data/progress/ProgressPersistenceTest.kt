package uz.tayanch.candy.data.progress

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import uz.tayanch.candy.data.game.SavedAction
import uz.tayanch.candy.data.game.SavedGame
import uz.tayanch.candy.data.settings.GameSettings
import uz.tayanch.candy.data.settings.SettingsRepository
import uz.tayanch.candy.data.settings.createPreferencesDataStore
import uz.tayanch.candy.data.settings.preferencesFile
import uz.tayanch.candy.engine.GameConfig.FIRST_LEVEL_NUMBER
import uz.tayanch.candy.engine.Position
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The real preferences file on disk: what one app session stores, the next one reads back.
 * Each session runs its store on its own scope; cancelling it is the app being closed.
 */
class ProgressPersistenceTest {

    private val directory: File = Files.createTempDirectory("plumora-progress").toFile()

    @AfterTest
    fun removeFiles() {
        directory.deleteRecursively()
    }

    @Test
    fun everythingIsKeptWhenTheAppIsClosedAndOpenedAgain() = runBlocking {
        val game = SavedGame(FIRST_LEVEL_NUMBER + 1, seed = SEED) +
            SavedAction.Swap(Position(0, 0), Position(0, 1)) +
            SavedAction.Shuffle

        val stored = session { app ->
            app.progress.update { it.won(FIRST_LEVEL_NUMBER, score = 8_400, stars = 3).first }
            app.progress.update { checkNotNull(it.bought(Booster.SHUFFLE)) }
            app.progress.update { checkNotNull(it.claimedDailyReward(DAY)).first }
            app.progress.update { it.lost(NOW).lost(NOW) }
            app.progress.update { it.startedGame(game, NOW) }
            app.settings.setMusicEnabled(false)
            app.settings.setEffectsEnabled(true)
            app.settings.setVibrationEnabled(false)
            app.settings.setReduceEffects(true)
            app.progress.current()
        }

        session { app ->
            val reopened = app.progress.current()
            assertEquals(stored, reopened)
            assertEquals(game, reopened.currentGame)
            assertEquals(ProgressConfig.MAX_LIVES - 2, reopened.lives.available(NOW))
            // The lives went on refilling while the app was closed.
            assertEquals(ProgressConfig.MAX_LIVES, reopened.lives.available(NOW + 2 * ProgressConfig.LIFE_REFILL_MILLIS))
            val preferences = app.settings.settings.first()
            assertEquals(
                GameSettings(musicEnabled = false, effectsEnabled = true, vibrationEnabled = false, reduceEffects = true),
                preferences,
            )
        }
    }

    @Test
    fun aDamagedFileGivesAFreshStartInsteadOfACrash() = runBlocking {
        val file = preferencesFile(directory.absolutePath).toFile()
        file.parentFile?.mkdirs()
        file.writeBytes(byteArrayOf(0x13, 0x37, 0x00, 0x7F, 0x42, 0x10))

        session { app -> assertEquals(PlayerProgress(), app.progress.current()) }
    }

    @Test
    fun damagedProgressTextGivesAFreshStartAndCanBeSavedOver() = runBlocking {
        session { app ->
            app.store.edit { it[ProgressRepository.PROGRESS] = "{\"coins\": oops" }
            assertEquals(PlayerProgress(), app.progress.current())
            app.progress.update { it.copy(coins = 321) }
        }
        session { app -> assertEquals(321, app.progress.current().coins) }
    }

    private class AppSession(val store: DataStore<Preferences>) {
        val progress = ProgressRepository(store)
        val settings = SettingsRepository(store)
    }

    /** One app session on the shared file; returns what [block] returns once the file is closed. */
    private suspend fun <T> session(block: suspend (AppSession) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        return try {
            block(AppSession(createPreferencesDataStore(directory.absolutePath, scope)))
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }

    private companion object {
        const val SEED = 99L
        const val NOW = 1_750_000_000_000L
        const val DAY = 20_000L
    }
}
