package uz.tayanch.candy.data.progress

import kotlinx.serialization.Serializable

/**
 * Lives as stored: [count] at the moment [refillStartedAt], when the refill of the next life
 * began (`null` while lives are full). The lives at any later time are worked out from these
 * two numbers, so refills continue while the app is closed.
 *
 * The device clock can move backwards. A refill that seems to start in the future starts over
 * at the current time instead; lives never drop below zero or rise above
 * [ProgressConfig.MAX_LIVES], however far the clock moves.
 */
@Serializable
data class Lives(
    val count: Int = ProgressConfig.MAX_LIVES,
    val refillStartedAt: Long? = null,
) {
    /** The lives at [now], with every refill finished by then counted. */
    fun settled(now: Long): Lives {
        val stored = count.coerceIn(0, ProgressConfig.MAX_LIVES)
        if (stored == ProgressConfig.MAX_LIVES) return Lives()
        val start = refillStartedAt
        if (start == null || now < start) return Lives(stored, now)
        val elapsed = now - start
        // A negative difference here means it overflowed: the start is absurdly far back.
        if (elapsed < 0) return Lives()
        val refilled = elapsed / ProgressConfig.LIFE_REFILL_MILLIS
        if (stored + refilled >= ProgressConfig.MAX_LIVES) return Lives()
        return Lives(stored + refilled.toInt(), start + refilled * ProgressConfig.LIFE_REFILL_MILLIS)
    }

    fun available(now: Long): Int = settled(now).count

    /** Milliseconds until the next life comes back, or `null` while lives are full. */
    fun millisToNextLife(now: Long): Long? =
        settled(now).refillStartedAt?.let { start -> start + ProgressConfig.LIFE_REFILL_MILLIS - now }

    /** A lost level costs one life; with none left nothing changes. */
    fun minusOne(now: Long): Lives {
        val current = settled(now)
        if (current.count == 0) return current
        return Lives(current.count - 1, current.refillStartedAt ?: now)
    }

    /**
     * One life back (a rewarded ad, or a lost attempt that went on after all). Full lives
     * stop the refill timer; otherwise the timer keeps running for the lives still missing.
     */
    fun plusOne(now: Long): Lives {
        val current = settled(now)
        val count = (current.count + 1).coerceAtMost(ProgressConfig.MAX_LIVES)
        return Lives(count, if (count == ProgressConfig.MAX_LIVES) null else current.refillStartedAt ?: now)
    }

    /** `true` when the stored refill seems to start in the future: the clock moved back. */
    fun needsRestart(now: Long): Boolean = refillStartedAt != null && now < refillStartedAt
}
