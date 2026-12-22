package uz.tayanch.candy.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SeededRandomTest {

    @Test
    fun matchesPublishedSplitMix64ReferenceForSeedZero() {
        val random = SeededRandom(0L)

        assertEquals(0xE220A8397B1DCDAFuL.toLong(), random.nextLong())
        assertEquals(0x6E789E6AA1B965F4uL.toLong(), random.nextLong())
        assertEquals(0x06C45D188009454FuL.toLong(), random.nextLong())
    }

    @Test
    fun negativeSeedProducesKnownValues() {
        val random = SeededRandom(-7L)

        assertEquals(0x6C1E186443822970uL.toLong(), random.nextLong())
        assertEquals(0x7A87F4DABCF192AAuL.toLong(), random.nextLong())
    }

    @Test
    fun nextIntSequenceIsPinned() {
        // Pinned so that a change of the algorithm (which would change every level) fails loudly.
        val random = SeededRandom(42L)

        val values = List(12) { random.nextInt(6) }

        assertEquals(listOf(3, 5, 3, 5, 3, 5, 4, 3, 5, 0, 1, 3), values)
    }

    @Test
    fun generatorResumesExactlyFromSavedState() {
        val original = SeededRandom(123L)
        repeat(5) { original.nextLong() }

        val resumed = SeededRandom(original.state)

        assertEquals(List(10) { original.nextLong() }, List(10) { resumed.nextLong() })
    }

    @Test
    fun nextIntStaysInRangeAndReachesEveryValue() {
        val random = SeededRandom(7L)
        val bound = 7

        val values = List(2_000) { random.nextInt(bound) }

        assertTrue(values.all { it in 0 until bound })
        assertEquals((0 until bound).toSet(), values.toSet())
    }

    @Test
    fun nextIntRejectsNonPositiveBound() {
        val random = SeededRandom(1L)

        assertFailsWith<IllegalArgumentException> { random.nextInt(0) }
        assertFailsWith<IllegalArgumentException> { random.nextInt(-3) }
    }

    @Test
    fun shuffleIsADeterministicPermutation() {
        val items = (0 until 20).toList()
        val first = items.toMutableList().also { SeededRandom(5L).shuffle(it) }
        val second = items.toMutableList().also { SeededRandom(5L).shuffle(it) }
        val otherSeed = items.toMutableList().also { SeededRandom(6L).shuffle(it) }

        assertEquals(first, second)
        assertEquals(items, first.sorted())
        assertNotEquals(first, otherSeed)
    }
}
