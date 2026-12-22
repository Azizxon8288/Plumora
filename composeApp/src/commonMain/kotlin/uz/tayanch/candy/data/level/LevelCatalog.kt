package uz.tayanch.candy.data.level

import kotlinx.serialization.json.Json
import uz.tayanch.candy.data.tutorial.TutorialStep
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.engine.LevelGoal
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.StarScores

/**
 * A playable level: its number on the map, the engine's level, its optional fixed seed and the
 * tutorial lessons of its first moves.
 */
data class CatalogLevel(
    val number: Int,
    val level: Level,
    val seed: Long?,
    val tutorial: List<TutorialStep> = emptyList(),
)

/** The level file breaks one or more rules; [problems] names the level of each one. */
class LevelFileException(val problems: List<String>) :
    IllegalArgumentException("the level file has ${problems.size} problem(s):\n" + problems.joinToString(separator = "\n"))

/**
 * Reads and checks the level file. Every problem is collected, with the number of the level it
 * belongs to, before anything is rejected, so one run shows all mistakes. A level that passes
 * the file checks is also built as an engine [Level], whose own validator checks the board
 * (cells inside the board, blocker layers, refill paths, goals that can be reached).
 */
object LevelCatalog {

    const val CURRENT_VERSION: Int = 1

    // A misspelt key is a mistake in the file, not something to skip quietly.
    private val json = Json { ignoreUnknownKeys = false }

    /** All levels of [text], in order. Throws [LevelFileException] listing every problem. */
    fun parse(text: String): List<CatalogLevel> {
        val file = try {
            json.decodeFromString(LevelFile.serializer(), text)
        } catch (e: IllegalArgumentException) {
            // SerializationException is one; its message names the JSON path of the mistake.
            throw LevelFileException(listOf("the file is not valid level JSON: ${e.message}"))
        }
        val problems = mutableListOf<String>()
        if (file.version != CURRENT_VERSION) {
            problems += "version ${file.version} is not supported, expected $CURRENT_VERSION"
        }
        if (file.levels.isEmpty()) problems += "the file has no levels"
        val levels = file.levels.mapIndexedNotNull { index, definition ->
            val expectedId = GameConfig.FIRST_LEVEL_NUMBER + index
            if (definition.id != expectedId) {
                problems += "level ids must count up from ${GameConfig.FIRST_LEVEL_NUMBER} without gaps: " +
                    "entry ${index + 1} has id ${definition.id}, expected $expectedId"
            }
            toCatalogLevel(definition, problems)
        }
        if (problems.isNotEmpty()) throw LevelFileException(problems)
        return levels
    }

    private fun toCatalogLevel(definition: LevelDefinition, problems: MutableList<String>): CatalogLevel? {
        val own = mutableListOf<String>()
        val holes = cells(definition.holes, "holes", own)
        val ice = layeredCells(definition.blockers.ice, "ice", own)
        val crates = layeredCells(definition.blockers.crates, "crates", own)
        val chains = cells(definition.blockers.chains, "chains", own)
        val goals = definition.goals.mapIndexedNotNull { index, goal -> goal(goal, index, own) }
        val tutorial = definition.tutorial.mapNotNull { key ->
            TutorialStep.byKey(key).also { if (it == null) own += "unknown tutorial step '$key'" }
        }
        if (definition.tutorial.isNotEmpty() && definition.seed == null) own += "a tutorial needs a fixed seed"
        if (definition.stars.size != GameConfig.MAX_STARS) {
            own += "stars need exactly ${GameConfig.MAX_STARS} scores, found ${definition.stars.size}"
        }
        val level = if (own.isEmpty()) {
            try {
                Level(
                    rows = definition.size.rows,
                    columns = definition.size.columns,
                    colorCount = definition.colors,
                    moveLimit = definition.moves,
                    goals = goals,
                    starScores = StarScores(definition.stars[0], definition.stars[1], definition.stars[2]),
                    holes = holes,
                    ice = ice,
                    crates = crates,
                    chains = chains,
                )
            } catch (e: IllegalArgumentException) {
                own += e.message ?: "the engine rejected the level"
                null
            }
        } else {
            null
        }
        own.forEach { problems += "level ${definition.id}: $it" }
        return level?.let { CatalogLevel(definition.id, it, definition.seed, tutorial) }
    }

    private fun cells(entries: List<List<Int>>, name: String, problems: MutableList<String>): Set<Position> {
        val cells = mutableSetOf<Position>()
        for (entry in entries) {
            if (entry.size != CELL_SIZE) {
                problems += "$name entry $entry must be [row, column]"
                continue
            }
            if (!cells.add(Position(entry[0], entry[1]))) problems += "$name lists cell $entry twice"
        }
        return cells
    }

    private fun layeredCells(entries: List<List<Int>>, name: String, problems: MutableList<String>): Map<Position, Int> {
        val cells = mutableMapOf<Position, Int>()
        for (entry in entries) {
            if (entry.size != LAYERED_CELL_SIZE) {
                problems += "$name entry $entry must be [row, column, layers]"
                continue
            }
            val position = Position(entry[0], entry[1])
            if (position in cells) problems += "$name lists cell [${entry[0]}, ${entry[1]}] twice"
            cells[position] = entry[2]
        }
        return cells
    }

    private fun goal(goal: GoalDefinition, index: Int, problems: MutableList<String>): LevelGoal? {
        val label = "goal ${index + 1} (${goal.type})"
        if (goal.type != COLLECT && goal.piece != null) {
            problems += "$label does not take a piece"
            return null
        }
        return when (goal.type) {
            COLLECT -> {
                val type = PieceType.entries.firstOrNull { it.name.equals(goal.piece, ignoreCase = true) }
                if (type == null) {
                    val names = PieceType.entries.joinToString { it.name.lowercase() }
                    problems += "$label needs a piece, one of $names; found ${goal.piece}"
                    null
                } else {
                    LevelGoal.Collect(type, goal.target)
                }
            }
            SCORE -> LevelGoal.ReachScore(goal.target)
            ICE -> LevelGoal.ClearIce(goal.target)
            CRATES -> LevelGoal.BreakCrates(goal.target)
            else -> {
                problems += "$label has an unknown type; use $COLLECT, $SCORE, $ICE or $CRATES"
                null
            }
        }
    }

    private const val COLLECT = "collect"
    private const val SCORE = "score"
    private const val ICE = "ice"
    private const val CRATES = "crates"
    private const val CELL_SIZE = 2
    private const val LAYERED_CELL_SIZE = 3
}
