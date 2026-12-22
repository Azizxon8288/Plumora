package uz.tayanch.candy.data.progress

import kotlinx.serialization.Serializable

/**
 * The daily reward cycle: one reward per calendar day, in the order of
 * [ProgressConfig.DAILY_REWARDS], starting again after the last one. A missed day does not
 * reset the cycle; the next claim simply gives the next reward.
 *
 * [lastClaimDay] counts days since 1970 in the device's time zone. A claim needs a day later
 * than the last one, so moving the clock back never gives a second reward on the same day.
 */
@Serializable
data class DailyRewardState(
    val lastClaimDay: Long? = null,
    val claimedInCycle: Int = 0,
) {
    fun canClaim(today: Long): Boolean = lastClaimDay == null || today > lastClaimDay

    /** Index in [ProgressConfig.DAILY_REWARDS] of the reward the next claim gives. */
    val nextIndex: Int get() = claimedInCycle.mod(ProgressConfig.DAILY_REWARDS.size)

    fun claimed(today: Long): DailyRewardState = DailyRewardState(lastClaimDay = today, claimedInCycle = nextIndex + 1)

    companion object {
        /** The calendar day of [nowMillis] for a time zone [utcOffsetMillis] away from UTC. */
        fun dayOf(nowMillis: Long, utcOffsetMillis: Long): Long =
            (nowMillis + utcOffsetMillis).floorDiv(ProgressConfig.MILLIS_PER_DAY)
    }
}
