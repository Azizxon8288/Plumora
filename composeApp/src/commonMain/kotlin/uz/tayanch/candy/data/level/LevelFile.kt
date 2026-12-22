package uz.tayanch.candy.data.level

import kotlinx.serialization.Serializable

/**
 * The level file as stored in `files/levels.json`. Cells are written as `[row, column]`, and
 * blockers with layers as `[row, column, layers]`; row 0 is the top row.
 *
 * ```json
 * {
 *   "id": 12,
 *   "size": { "rows": 8, "columns": 8 },
 *   "holes": [[0, 0], [0, 7]],
 *   "colors": 5,
 *   "moves": 22,
 *   "goals": [{ "type": "collect", "piece": "lemon", "target": 18 }, { "type": "ice", "target": 6 }],
 *   "blockers": { "ice": [[6, 2, 1]], "crates": [[3, 3, 2]], "chains": [[2, 4]] },
 *   "stars": [3000, 5000, 7000],
 *   "seed": 42
 * }
 * ```
 * Goal types: `collect` (with `piece`), `score`, `ice` and `crates`. A `seed` fixes the starting
 * board, so every attempt starts the same way (tutorial levels); without it each attempt is new.
 * A `tutorial` lists the lessons of the first moves, one per move, for example
 * `["rocket", "launch"]` (see TutorialStep); it needs a `seed`, so the lessons always fit.
 */
@Serializable
data class LevelFile(
    val version: Int,
    val levels: List<LevelDefinition>,
)

@Serializable
data class LevelDefinition(
    val id: Int,
    val size: BoardSize,
    val holes: List<List<Int>> = emptyList(),
    val colors: Int,
    val moves: Int,
    val goals: List<GoalDefinition>,
    val blockers: BlockerDefinitions = BlockerDefinitions(),
    val stars: List<Int>,
    val seed: Long? = null,
    val tutorial: List<String> = emptyList(),
)

@Serializable
data class BoardSize(val rows: Int, val columns: Int)

@Serializable
data class GoalDefinition(
    val type: String,
    val target: Int,
    val piece: String? = null,
)

@Serializable
data class BlockerDefinitions(
    val ice: List<List<Int>> = emptyList(),
    val crates: List<List<Int>> = emptyList(),
    val chains: List<List<Int>> = emptyList(),
)
