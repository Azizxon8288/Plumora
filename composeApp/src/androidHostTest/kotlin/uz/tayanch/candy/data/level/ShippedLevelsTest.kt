package uz.tayanch.candy.data.level

import uz.tayanch.candy.data.tutorial.TutorialGuide
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.engine.GameEngine
import uz.tayanch.candy.engine.GameEvent
import uz.tayanch.candy.engine.GameState
import uz.tayanch.candy.engine.Special
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The level file the game ships with. A broken level fails here with every problem listed
 * by [LevelCatalog], long before a player could meet it.
 */
class ShippedLevelsTest {

    private val levels = ShippedLevels.load()

    @Test
    fun theFileHoldsEveryPlannedLevelInOrder() {
        assertEquals(LEVEL_COUNT, levels.size)
        assertEquals((GameConfig.FIRST_LEVEL_NUMBER until GameConfig.FIRST_LEVEL_NUMBER + LEVEL_COUNT).toList(), levels.map { it.number })
    }

    @Test
    fun everyLevelStartsWithAPlayableBoard() {
        for (entry in levels) {
            val engine = GameEngine(entry.level)
            val seeds = entry.seed?.let { listOf(it) } ?: (0L until STARTS_PER_LEVEL)
            for (seed in seeds) {
                val state = engine.newGame(seed)
                assertTrue(engine.validMoves(state).isNotEmpty(), "level ${entry.number}, seed $seed has no move")
            }
        }
    }

    @Test
    fun blockersArriveInThePlannedOrder() {
        assertEquals(TUTORIAL_LEVELS.last + 1, levels.first { it.level.ice.isNotEmpty() }.number, "first ice")
        assertEquals(FIRST_CRATE_LEVEL, levels.first { it.level.crates.isNotEmpty() }.number, "first crate")
        assertEquals(FIRST_CHAIN_LEVEL, levels.first { it.level.chains.isNotEmpty() }.number, "first chain")
        for (number in MIXED_GOAL_LEVELS) {
            assertTrue(levels[number - GameConfig.FIRST_LEVEL_NUMBER].level.goals.size > 1, "level $number needs mixed goals")
        }
    }

    @Test
    fun tutorialLevelsStartTheSameWayAndOfferWhatTheyTeach() {
        val tutorials = levels.filter { it.number in TUTORIAL_LEVELS }
        for (entry in tutorials) {
            val level = entry.level
            assertTrue(level.ice.isEmpty() && level.crates.isEmpty() && level.chains.isEmpty(), "level ${entry.number} has blockers")
            assertNotNull(entry.seed, "tutorial level ${entry.number} needs a fixed seed")
        }
        assertTrue(Special.ROCKET_H in openingSpecials(tutorials[1]) || Special.ROCKET_V in openingSpecials(tutorials[1]))
        assertTrue(Special.BOMB in openingSpecials(tutorials[2]))
        assertTrue(Special.RAINBOW in openingSpecials(tutorials[3]))
        assertTrue(openingSpecials(tutorials[4]).size >= COMBINATION_TUTORIAL_SPECIALS, "the combination tutorial needs two specials to make")
    }

    @Test
    fun everyTutorialLessonFindsItsMoveWhenPlayedInOrder() {
        val tutorials = levels.filter { it.tutorial.isNotEmpty() }
        assertEquals(TUTORIAL_LEVELS.toList(), tutorials.map { it.number })
        for (entry in tutorials) {
            val engine = GameEngine(entry.level)
            val guide = TutorialGuide(engine)
            var state = engine.newGame(checkNotNull(entry.seed))
            for (step in entry.tutorial) {
                val hint = assertNotNull(guide.hint(step, state), "level ${entry.number}: no move for $step")
                assertTrue(hint.swap.first in hint.cells && hint.swap.second in hint.cells, "level ${entry.number}: $step lights its swap")
                val result = engine.swap(state, hint.swap.first, hint.swap.second)
                val created = result.steps.flatMap { it.events }
                    .filterIsInstance<GameEvent.SpecialCreated>()
                    .filter { it.cascade == GameConfig.FIRST_CASCADE }
                    .map { it.piece.piece.special }
                if (step.creates.isNotEmpty()) {
                    assertTrue(created.any { it in step.creates }, "level ${entry.number}: $step made $created")
                }
                state = result.state
            }
        }
    }

    /** Specials the player can make with their very first swap on [entry]'s fixed board. */
    private fun openingSpecials(entry: CatalogLevel): Set<Special> {
        val engine = GameEngine(entry.level)
        val start: GameState = engine.newGame(checkNotNull(entry.seed))
        return engine.validMoves(start).flatMap { move ->
            engine.swap(start, move.first, move.second).steps
                .flatMap { it.events }
                .filterIsInstance<GameEvent.SpecialCreated>()
                .filter { it.cascade == GameConfig.FIRST_CASCADE }
                .map { it.piece.piece.special }
        }.toSet()
    }

    private companion object {
        const val LEVEL_COUNT = 60
        const val STARTS_PER_LEVEL = 20L
        val TUTORIAL_LEVELS = 1..5
        const val FIRST_CRATE_LEVEL = 16
        const val FIRST_CHAIN_LEVEL = 31
        val MIXED_GOAL_LEVELS = 31..45
        const val COMBINATION_TUTORIAL_SPECIALS = 2
    }
}
