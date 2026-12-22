package uz.tayanch.candy

import uz.tayanch.candy.engine.Level
import uz.tayanch.candy.engine.LevelGoal
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.Position
import uz.tayanch.candy.engine.StarScores

/** Fixed levels for tests, independent of the level file the game ships with. */
object TestLevels {

    /** 8x8 with holes, both ice layers, crates of two strengths and chains. */
    val garden: Level = Level(
        rows = 8,
        columns = 8,
        colorCount = 5,
        moveLimit = 25,
        goals = listOf(
            LevelGoal.Collect(PieceType.POMEGRANATE, target = 20),
            LevelGoal.ClearIce(target = 8),
            LevelGoal.BreakCrates(target = 4),
        ),
        starScores = StarScores(oneStar = 4_000, twoStars = 7_000, threeStars = 10_000),
        holes = setOf(Position(0, 0), Position(0, 7)),
        ice = mapOf(
            Position(6, 1) to 1,
            Position(6, 2) to 2,
            Position(6, 5) to 2,
            Position(6, 6) to 1,
            Position(7, 2) to 1,
            Position(7, 3) to 2,
            Position(7, 4) to 2,
            Position(7, 5) to 1,
        ),
        crates = mapOf(
            Position(3, 0) to 1,
            Position(3, 7) to 1,
            Position(4, 3) to 2,
            Position(4, 4) to 2,
        ),
        chains = setOf(Position(2, 3), Position(2, 4)),
    )
}
