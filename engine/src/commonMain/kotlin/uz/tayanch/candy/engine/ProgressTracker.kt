package uz.tayanch.candy.engine

/** Score and goal progress while one move is resolved. */
internal class ProgressTracker(start: LevelProgress) {

    private val goals: List<LevelGoal> = start.goals.map { it.goal }
    private val initial = IntArray(goals.size) { start.goals[it].current }
    private val current = initial.copyOf()
    private val reported = initial.copyOf()

    var score: Int = start.score
        private set

    val allGoalsComplete: Boolean get() = goals.indices.all { current[it] >= goals[it].target }

    fun addPoints(points: Int) {
        score += points
        for (index in goals.indices) {
            val goal = goals[index]
            if (goal is LevelGoal.ReachScore) current[index] = minOf(goal.target, score)
        }
    }

    fun collected(type: PieceType) = advance { it is LevelGoal.Collect && it.type == type }

    fun iceCleared() = advance { it is LevelGoal.ClearIce }

    fun crateBroken() = advance { it is LevelGoal.BreakCrates }

    /** Goals that changed since the previous call, in goal order. */
    fun drainChanges(): List<GameEvent.GoalProgress> {
        val changes = mutableListOf<GameEvent.GoalProgress>()
        for (index in goals.indices) {
            if (current[index] == reported[index]) continue
            reported[index] = current[index]
            changes += GameEvent.GoalProgress(index, goals[index], current[index])
        }
        return changes
    }

    /** Progress on every goal except score: what a hint values first. */
    fun goalUnitsGained(): Int =
        goals.indices.filter { goals[it] !is LevelGoal.ReachScore }.sumOf { current[it] - initial[it] }

    fun goalStates(): List<GoalState> = goals.mapIndexed { index, goal -> GoalState(goal, current[index]) }

    private inline fun advance(applies: (LevelGoal) -> Boolean) {
        for (index in goals.indices) {
            val goal = goals[index]
            if (applies(goal)) current[index] = minOf(goal.target, current[index] + 1)
        }
    }
}
