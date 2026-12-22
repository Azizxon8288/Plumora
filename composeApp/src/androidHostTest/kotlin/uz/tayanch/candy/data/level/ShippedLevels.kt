package uz.tayanch.candy.data.level

import java.io.File

/** The level file the game ships with, read from the sources (see composeApp/build.gradle.kts). */
internal object ShippedLevels {

    private const val LEVELS_FILE_PROPERTY = "plumora.levelsFile"

    fun load(): List<CatalogLevel> {
        val path = checkNotNull(System.getProperty(LEVELS_FILE_PROPERTY)) {
            "the test task must set the $LEVELS_FILE_PROPERTY system property"
        }
        return LevelCatalog.parse(File(path).readText())
    }
}
