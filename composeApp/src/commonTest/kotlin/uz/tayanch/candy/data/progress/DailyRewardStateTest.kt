package uz.tayanch.candy.data.progress

import uz.tayanch.candy.data.progress.ProgressConfig.DAILY_REWARDS
import uz.tayanch.candy.data.progress.ProgressConfig.MILLIS_PER_DAY
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyRewardStateTest {

    @Test
    fun theFirstGiftCanBeClaimedAtOnce() {
        assertTrue(DailyRewardState().canClaim(DAY))
        assertEquals(0, DailyRewardState().nextIndex)
    }

    @Test
    fun oneGiftPerCalendarDay() {
        val claimed = DailyRewardState().claimed(DAY)

        assertFalse(claimed.canClaim(DAY))
        assertTrue(claimed.canClaim(DAY + 1))
    }

    @Test
    fun theCycleOfSevenGiftsStartsAgainAfterTheLast() {
        var state = DailyRewardState()
        val indices = (0 until DAILY_REWARDS.size * 2).map { offset ->
            val index = state.nextIndex
            state = state.claimed(DAY + offset)
            index
        }

        assertEquals(List(2) { DAILY_REWARDS.indices.toList() }.flatten(), indices)
        assertEquals(7, DAILY_REWARDS.size)
    }

    @Test
    fun aMissedDayDoesNotResetTheCycle() {
        val state = DailyRewardState().claimed(DAY).claimed(DAY + 1)

        assertTrue(state.canClaim(DAY + 5))
        assertEquals(2, state.nextIndex)
    }

    @Test
    fun clockMovedBackGivesNoExtraGift() {
        val state = DailyRewardState().claimed(DAY)

        assertFalse(state.canClaim(DAY - 3))
    }

    @Test
    fun theDayFollowsTheLocalTimeZone() {
        val utcMidnight = DAY * MILLIS_PER_DAY
        val hour = MILLIS_PER_DAY / 24

        // 23:00 UTC is already the next day five hours east of Greenwich, and still the same
        // day three hours west of it.
        assertEquals(DAY + 1, DailyRewardState.dayOf(utcMidnight + 23 * hour, utcOffsetMillis = 5 * hour))
        assertEquals(DAY, DailyRewardState.dayOf(utcMidnight + 23 * hour, utcOffsetMillis = -3 * hour))
        // Before 1970 days are still whole: the day of a negative time rounds down.
        assertEquals(-1, DailyRewardState.dayOf(-1, utcOffsetMillis = 0))
    }

    private companion object {
        const val DAY = 20_000L
    }
}
