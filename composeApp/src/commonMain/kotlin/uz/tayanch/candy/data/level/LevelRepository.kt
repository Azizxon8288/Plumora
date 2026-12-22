package uz.tayanch.candy.data.level

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.resources.Res

/**
 * The levels of the game, read from [LEVELS_FILE] the first time they are needed and kept
 * for the rest of the process. A broken file is a build mistake: [LevelFileException] says
 * what is wrong, and the level tests fail on it long before a release. Tests hand in their
 * own level text through [readFile].
 */
class LevelRepository(
    private val readFile: suspend () -> String = { Res.readBytes(LEVELS_FILE).decodeToString() },
) {

    private val mutex = Mutex()
    private var catalog: List<CatalogLevel>? = null

    suspend fun levelCount(): Int = levels().size

    /** Every level, in map order. */
    suspend fun all(): List<CatalogLevel> = levels()

    /** Level number [number], counted from [GameConfig.FIRST_LEVEL_NUMBER]. */
    suspend fun level(number: Int): CatalogLevel {
        val levels = levels()
        val index = number - GameConfig.FIRST_LEVEL_NUMBER
        require(index in levels.indices) { "there is no level $number" }
        return levels[index]
    }

    private suspend fun levels(): List<CatalogLevel> = mutex.withLock {
        catalog ?: LevelCatalog.parse(readFile()).also { catalog = it }
    }

    companion object {
        /** Path of the level file inside the app's resources (composeResources/files). */
        const val LEVELS_FILE: String = "files/levels.json"
    }
}
