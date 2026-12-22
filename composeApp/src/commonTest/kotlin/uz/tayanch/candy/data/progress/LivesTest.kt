package uz.tayanch.candy.data.progress

import uz.tayanch.candy.data.progress.ProgressConfig.LIFE_REFILL_MILLIS
import uz.tayanch.candy.data.progress.ProgressConfig.MAX_LIVES
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LivesTest {

    @Test
    fun aNewPlayerHasFullLivesAndNoTimer() {
        val lives = Lives()

        assertEquals(MAX_LIVES, lives.available(NOW))
        assertNull(lives.millisToNextLife(NOW))
    }

    @Test
    fun losingTakesOneLifeAndStartsTheRefill() {
        val lives = Lives().minusOne(NOW)

        assertEquals(MAX_LIVES - 1, lives.available(NOW))
        assertEquals(LIFE_REFILL_MILLIS, lives.millisToNextLife(NOW))
    }

    @Test
    fun aLifeComesBackEveryRefillPeriod() {
        val lives = Lives(count = 1, refillStartedAt = NOW)

        assertEquals(1, lives.available(NOW + LIFE_REFILL_MILLIS - 1))
        assertEquals(2, lives.available(NOW + LIFE_REFILL_MILLIS))
        assertEquals(3, lives.available(NOW + 2 * LIFE_REFILL_MILLIS))
    }

    @Test
    fun livesRefillWhileTheAppIsClosedAndStopAtTheMaximum() {
        // Nothing runs while the app is closed: the lives are worked out from the stored start.
        val stored = Lives().minusOne(NOW).minusOne(NOW).minusOne(NOW)
        val reopened = NOW + 10 * LIFE_REFILL_MILLIS

        assertEquals(MAX_LIVES, stored.available(reopened))
        assertNull(stored.millisToNextLife(reopened))
        assertEquals(Lives(), stored.settled(reopened))
    }

    @Test
    fun partOfAPeriodCarriesOverToTheNextLife() {
        val lives = Lives(count = 2, refillStartedAt = NOW)
        val later = NOW + LIFE_REFILL_MILLIS + LIFE_REFILL_MILLIS / 3

        val settled = lives.settled(later)

        assertEquals(3, settled.count)
        assertEquals(NOW + LIFE_REFILL_MILLIS, settled.refillStartedAt)
        assertEquals(LIFE_REFILL_MILLIS - LIFE_REFILL_MILLIS / 3, settled.millisToNextLife(later))
    }

    @Test
    fun losingWhileRefillingKeepsTheRunningTimer() {
        val refilling = Lives(count = 3, refillStartedAt = NOW)
        val later = NOW + LIFE_REFILL_MILLIS / 2

        val afterLoss = refilling.minusOne(later)

        assertEquals(2, afterLoss.count)
        assertEquals(NOW, afterLoss.refillStartedAt)
    }

    @Test
    fun livesNeverGoBelowZero() {
        var lives = Lives()
        repeat(MAX_LIVES * 3) { lives = lives.minusOne(NOW) }

        assertEquals(0, lives.available(NOW))
        assertEquals(LIFE_REFILL_MILLIS, lives.millisToNextLife(NOW))
    }

    @Test
    fun clockMovedBackRestartsTheRefillInsteadOfGivingOrTakingLives() {
        val lives = Lives(count = 1, refillStartedAt = NOW)
        val earlier = NOW - 5 * LIFE_REFILL_MILLIS

        assertTrue(lives.needsRestart(earlier))
        assertEquals(1, lives.available(earlier))
        // The timer never shows more than one full period, however far the clock went back.
        assertEquals(LIFE_REFILL_MILLIS, lives.millisToNextLife(earlier))

        val restarted = lives.settled(earlier)
        assertFalse(restarted.needsRestart(earlier))
        assertEquals(Lives(count = 1, refillStartedAt = earlier), restarted)
        assertEquals(2, restarted.available(earlier + LIFE_REFILL_MILLIS))
    }

    @Test
    fun extremeTimesAndStoredValuesStayWithinTheLimits() {
        val cases = listOf(
            Lives(count = -7, refillStartedAt = NOW),
            Lives(count = 99, refillStartedAt = NOW),
            Lives(count = 2, refillStartedAt = Long.MIN_VALUE),
            Lives(count = 2, refillStartedAt = Long.MAX_VALUE),
            Lives(count = 0, refillStartedAt = null),
        )
        val times = listOf(Long.MIN_VALUE, -1L, 0L, NOW, NOW + LIFE_REFILL_MILLIS, Long.MAX_VALUE)

        for (lives in cases) {
            for (time in times) {
                val available = lives.available(time)
                assertTrue(available in 0..MAX_LIVES, "$lives at $time gave $available")
                val wait = lives.millisToNextLife(time)
                assertTrue(wait == null || wait in 1..LIFE_REFILL_MILLIS, "$lives at $time waits $wait")
            }
        }
    }

    @Test
    fun aBigJumpForwardGivesFullLivesOnly() {
        val lives = Lives(count = 0, refillStartedAt = NOW)

        assertEquals(MAX_LIVES, lives.available(Long.MAX_VALUE))
    }

    @Test
    fun aLifeBackUndoesALossExactly() {
        val full = Lives()
        assertEquals(full, full.minusOne(NOW).plusOne(NOW), "full lives again stop the timer")
        val refilling = Lives(count = 2, refillStartedAt = NOW)
        assertEquals(refilling, refilling.minusOne(NOW).plusOne(NOW), "the running timer is kept")
    }

    @Test
    fun aBonusLifeNeverGoesPastTheMaximum() {
        assertEquals(Lives(), Lives().plusOne(NOW))
        val empty = Lives(count = 0, refillStartedAt = NOW)
        assertEquals(1, empty.plusOne(NOW).available(NOW))
        assertEquals(LIFE_REFILL_MILLIS, empty.plusOne(NOW).millisToNextLife(NOW), "the next life still comes on time")
    }

    private companion object {
        const val NOW = 1_750_000_000_000L
    }
}
