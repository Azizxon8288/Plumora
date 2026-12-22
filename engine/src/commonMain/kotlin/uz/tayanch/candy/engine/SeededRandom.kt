package uz.tayanch.candy.engine

/**
 * Deterministic random numbers (SplitMix64, Steele/Lea/Flood 2014).
 *
 * The engine does not use kotlin.random: its algorithm is not guaranteed to stay the
 * same across Kotlin versions, and a level must play out identically for the same
 * seed on Android, iOS and in tests. The whole generator state is one [Long], so a
 * game state can store it and continue the exact same sequence later.
 */
internal class SeededRandom(seed: Long) {

    var state: Long = seed
        private set

    fun nextLong(): Long {
        state += GOLDEN_GAMMA
        var z = state
        z = (z xor (z ushr FIRST_SHIFT)) * FIRST_MULTIPLIER
        z = (z xor (z ushr SECOND_SHIFT)) * SECOND_MULTIPLIER
        return z xor (z ushr FINAL_SHIFT)
    }

    /** Uniform integer in `0 until bound`, without modulo bias (rejection sampling). */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive, was $bound" }
        while (true) {
            val bits = (nextLong() ushr NON_NEGATIVE_INT_SHIFT).toInt()
            val value = bits % bound
            // Overflow to a negative number means `bits` fell into the incomplete last bucket.
            if (bits - value + (bound - 1) >= 0) return value
        }
    }

    fun <T> shuffle(items: MutableList<T>) {
        for (index in items.lastIndex downTo 1) {
            val other = nextInt(index + 1)
            val item = items[index]
            items[index] = items[other]
            items[other] = item
        }
    }

    private companion object {
        // Constants of the published SplitMix64 algorithm.
        val GOLDEN_GAMMA: Long = 0x9E3779B97F4A7C15uL.toLong()
        val FIRST_MULTIPLIER: Long = 0xBF58476D1CE4E5B9uL.toLong()
        val SECOND_MULTIPLIER: Long = 0x94D049BB133111EBuL.toLong()
        const val FIRST_SHIFT = 30
        const val SECOND_SHIFT = 27
        const val FINAL_SHIFT = 31

        /** Keeps the top 31 bits of a 64-bit value: a non-negative Int. */
        const val NON_NEGATIVE_INT_SHIFT = 33
    }
}

/** Hands out unique piece ids; the next value is stored in the game state. */
internal class PieceIdGenerator(next: Int) {
    var next: Int = next
        private set

    fun nextId(): Int = next++
}
