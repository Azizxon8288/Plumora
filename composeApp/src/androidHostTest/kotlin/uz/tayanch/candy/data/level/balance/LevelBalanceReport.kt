package uz.tayanch.candy.data.level.balance

import uz.tayanch.candy.data.level.CatalogLevel
import uz.tayanch.candy.data.level.ShippedLevels
import uz.tayanch.candy.engine.GameConfig
import java.io.File
import java.util.stream.IntStream
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Plays every shipped level [GAMES_PER_LEVEL] times with [BalanceBot] and writes the balance
 * table: win rate, moves left after a win, stars, and the moves and star scores that would
 * bring the level to its target in [BalancePlan]. Fails when a level leaves its band.
 *
 * Runs only on request: `./gradlew :composeApp:testAndroidHostTest -Pbalance`. The table goes
 * to the console and to composeApp/build/reports/balance/levels.md.
 *
 * Every run uses the same game and bot seeds, so the same file always gives the same table.
 */
class LevelBalanceReport {

    @Test
    fun everyLevelWinsAsOftenAsItsBandAllows() {
        val rows = ShippedLevels.load().map(::measure)
        val table = render(rows)
        println(table)
        System.getProperty(REPORT_PROPERTY)?.let { path ->
            val report = File(path)
            report.absoluteFile.parentFile?.mkdirs()
            report.writeText(table)
        }
        val outside = rows.filterNot { it.isInBand }
        assertTrue(outside.isEmpty(), "levels outside their band: " + outside.joinToString { "${it.number} (${percent(it.winRate)})" })
    }

    private fun measure(entry: CatalogLevel): Row {
        val level = entry.level
        val games = playAll(BalanceBot(level, MISTAKE_CHANCE), entry)
        // The bot ignores the moves left, so with more moves every game goes the same way and
        // simply runs on: the moves each game needs show the win rate of every move limit.
        val needed = playAll(BalanceBot(level.copy(moveLimit = UNLIMITED_MOVES), MISTAKE_CHANCE), entry)
            .map { if (it.won) it.movesUsed else Int.MAX_VALUE }
        val wins = games.filter { it.won }
        val movesLeft = wins.map { level.moveLimit - it.movesUsed }.sorted()
        val target = BalancePlan.targetWinRate(entry.number)
        return Row(
            number = entry.number,
            band = BalancePlan.bandOf(entry.number),
            isBoss = BalancePlan.isBoss(entry.number),
            target = target,
            moves = level.moveLimit,
            winRate = wins.size.toDouble() / games.size,
            averageMovesLeft = movesLeft.average(),
            medianMovesLeft = movesLeft.getOrNull(movesLeft.size / 2),
            stuck = games.count { !it.won && it.movesUsed < level.moveLimit },
            stars = (GameConfig.MIN_STARS_ON_WIN..GameConfig.MAX_STARS).map { stars -> wins.count { it.stars == stars } },
            averageScore = wins.map { it.score }.average(),
            starScores = listOf(level.starScores.oneStar, level.starScores.twoStars, level.starScores.threeStars),
            suggestedMoves = suggestMoves(needed, target),
            suggestedStars = suggestStars(wins.map { it.score }),
        )
    }

    private fun playAll(bot: BalanceBot, entry: CatalogLevel): List<BotGame> =
        IntStream.range(0, GAMES_PER_LEVEL).parallel()
            .mapToObj { game -> bot.play(gameSeed = entry.seed ?: game.toLong(), botSeed = game.toLong()) }
            .toList()

    /** The move limit whose win rate comes closest to [target]; on a tie the smallest one. */
    private fun suggestMoves(needed: List<Int>, target: Double): Int =
        (1..UNLIMITED_MOVES).minWith(
            compareBy<Int> { limit -> abs(needed.count { it <= limit }.toDouble() / needed.size - target) }
                .thenBy { it },
        )

    /**
     * Star scores at fixed points of the winning scores, rounded. Each star needs at least
     * [MIN_STAR_STEP] times the score of the one before, even where winning scores bunch up.
     */
    private fun suggestStars(scores: List<Int>): List<Int> {
        if (scores.isEmpty()) return emptyList()
        val sorted = scores.sorted()
        val stars = STAR_PERCENTILES.map { share ->
            val score = sorted[((sorted.size - 1) * share).roundToInt()]
            maxOf(STAR_ROUNDING, (score.toDouble() / STAR_ROUNDING).roundToInt() * STAR_ROUNDING)
        }.toMutableList()
        for (index in 1 until stars.size) {
            val lowest = (stars[index - 1] * MIN_STAR_STEP / STAR_ROUNDING).roundToInt() * STAR_ROUNDING
            stars[index] = maxOf(stars[index], lowest)
        }
        return stars
    }

    private fun render(rows: List<Row>): String = buildString {
        appendLine("# Plumora level balance")
        appendLine()
        appendLine(
            "$GAMES_PER_LEVEL games per level. The bot plays the engine's hint (the best first clear it can see) " +
                "and a random valid swap ${percent(MISTAKE_CHANCE)} of the time. It is not a person: these numbers " +
                "are only a starting balance, to be checked with real players.",
        )
        appendLine()
        appendLine("| Level | Band | Range | Target | Win | In band | Moves | Left avg | Left median | Stuck | Wins 1★/2★/3★ | Avg score | Stars | Suggested moves | Suggested stars |")
        appendLine("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|")
        for (row in rows) {
            val band = row.band
            appendLine(
                listOf(
                    row.number.toString() + if (row.isBoss) " boss" else "",
                    band.name,
                    "${percent(band.minWinRate)}–${percent(band.maxWinRate)}",
                    percent(row.target),
                    percent(row.winRate),
                    if (row.isInBand) "yes" else "NO",
                    row.moves.toString(),
                    if (row.averageMovesLeft.isNaN()) "–" else one(row.averageMovesLeft),
                    row.medianMovesLeft?.toString() ?: "–",
                    row.stuck.toString(),
                    row.stars.joinToString("/"),
                    if (row.averageScore.isNaN()) "–" else row.averageScore.roundToInt().toString(),
                    row.starScores.joinToString("/"),
                    row.suggestedMoves.toString(),
                    row.suggestedStars.joinToString("/").ifEmpty { "–" },
                ).joinToString(separator = " | ", prefix = "| ", postfix = " |"),
            )
        }
        appendLine()
        for (band in BalancePlan.bands) {
            val group = rows.filter { it.number in band.levels }
            val inBand = group.count { it.isInBand }
            appendLine(
                "- ${band.name} ${band.levels.first}–${band.levels.last}: average win ${percent(group.map { it.winRate }.average())}, " +
                    "$inBand/${group.size} levels in ${percent(band.minWinRate)}–${percent(band.maxWinRate)}",
            )
        }
    }

    private data class Row(
        val number: Int,
        val band: DifficultyBand,
        val isBoss: Boolean,
        val target: Double,
        val moves: Int,
        val winRate: Double,
        val averageMovesLeft: Double,
        val medianMovesLeft: Int?,
        val stuck: Int,
        val stars: List<Int>,
        val averageScore: Double,
        val starScores: List<Int>,
        val suggestedMoves: Int,
        val suggestedStars: List<Int>,
    ) {
        val isInBand: Boolean get() = winRate >= band.minWinRate && winRate <= band.maxWinRate
    }

    private fun percent(share: Double): String = "${(share * PERCENT).roundToInt()}%"

    private fun one(value: Double): String = ((value * TENTHS).roundToInt() / TENTHS).toString()

    private companion object {
        const val GAMES_PER_LEVEL = 300
        const val MISTAKE_CHANCE = 0.1

        /** Enough moves for any planned level; a game that needs more counts as never won. */
        const val UNLIMITED_MOVES = 150

        /** Winning scores at these shares give one, two and three stars. */
        val STAR_PERCENTILES = listOf(0.1, 0.5, 0.8)
        const val STAR_ROUNDING = 50
        const val MIN_STAR_STEP = 1.1

        const val REPORT_PROPERTY = "plumora.balanceReport"
        const val PERCENT = 100
        const val TENTHS = 10.0
    }
}
