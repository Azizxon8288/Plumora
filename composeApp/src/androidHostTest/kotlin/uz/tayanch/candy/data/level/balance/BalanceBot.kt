package uz.tayanch.candy.data.level.balance

import uz.tayanch.candy.engine.GameEngine
import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.engine.LevelStatus
import kotlin.random.Random

/** One finished game of the bot. [movesUsed] counts accepted swaps. */
internal data class BotGame(
    val won: Boolean,
    val movesUsed: Int,
    val score: Int,
    val stars: Int,
)

/**
 * A short-sighted player. Most of the time it plays the engine's hint: the swap whose first
 * clear (what a player can see before new pieces fall) advances the goals most, then scores
 * most. With [mistakeChance] it plays any valid swap instead, the way a person sometimes
 * misses the better move. It never plans ahead and never saves specials for later.
 */
internal class BalanceBot(level: Level, private val mistakeChance: Double) {

    private val engine = GameEngine(level)

    /** Plays one game from the board of [gameSeed]; [botSeed] drives the bot's own choices. */
    fun play(gameSeed: Long, botSeed: Long): BotGame {
        val random = Random(botSeed)
        var state = engine.newGame(gameSeed)
        var moves = 0
        while (state.progress.status == LevelStatus.IN_PROGRESS) {
            val careless = random.nextDouble() < mistakeChance
            val move = if (careless) engine.validMoves(state).random(random) else checkNotNull(engine.findHint(state))
            val result = engine.swap(state, move.first, move.second)
            check(result.isAccepted) { "the bot played a swap the engine rejected: $move" }
            state = result.state
            moves++
        }
        val progress = state.progress
        return BotGame(progress.status == LevelStatus.WON, moves, progress.score, progress.stars)
    }
}
