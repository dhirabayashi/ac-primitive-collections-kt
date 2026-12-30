// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Hand-written expectations for FixedBitSet. The differential test covers the combinations. */
class FixedBitSetTest {
    private fun bits(size: Int, vararg set: Int): FixedBitSet {
        val result = FixedBitSet(size)
        for (i in set) result.set(i)
        return result
    }

    private fun assertBits(expected: List<Int>, actual: FixedBitSet) = assertEquals(expected, actual.toIntArray().toList())

    @Test
    fun startsClearWithTheGivenSize() {
        val b = FixedBitSet(100)
        assertEquals(100, b.size)
        assertEquals(0, b.cardinality())
        assertTrue(b.isEmpty())
        assertFalse(b.isNotEmpty())
        assertEquals("[]", b.toString())
    }

    @Test
    fun negativeSizeThrows() {
        assertFailsWith<IllegalArgumentException> { FixedBitSet(-1) }
        assertFailsWith<IllegalArgumentException> { FixedBitSet(Int.MIN_VALUE) }
    }

    /** `size + 63` overflows here. The words take 256 MiB. */
    @Test
    fun theLargestSizeWorks() {
        val n = Int.MAX_VALUE
        val b = FixedBitSet(n)
        b.set(n - 1)
        assertTrue(b[n - 1])
        assertEquals(n - 1, b.nextSetBit(0))
        assertEquals(n - 1, b.prevSetBit(n))
        assertEquals(n, b.nextClearBit(n - 1))
        assertEquals(listOf(n - 1), b.iterator().asSequence().toList())
        b.shrAssign(n - 1)
        assertBits(listOf(0), b)
    }

    @Test
    fun emptyBitSetSupportsEveryOperation() {
        val b = FixedBitSet(0)
        b.fill()
        b.clear()
        b.invAssign()
        b.setRange(0, 0)
        b.clearRange(0, 0)
        b.flipRange(0, 0)
        b.shlAssign(0)
        b.shrAssign(0)
        b.orShiftLeft(0)
        b.orShiftLeft(1)
        assertEquals(-1, b.nextSetBit(0))
        assertEquals(0, b.nextClearBit(0))
        assertEquals(-1, b.prevSetBit(0))
        assertEquals(-1, b.prevClearBit(0))
        assertFalse(b.intersects(b))
        assertFalse(b.iterator().hasNext())
        assertEquals(b, b.inv())
        assertEquals(b, b and b)
    }

    @Test
    fun elementOperations() {
        val b = FixedBitSet(130)
        b[0] = true
        b[63] = true
        b[64] = true
        b.set(129)
        b.flip(5)
        assertBits(listOf(0, 5, 63, 64, 129), b)
        b[63] = false
        b.clear(64)
        b.flip(5)
        b.clear(7)
        assertBits(listOf(0, 129), b)
        assertTrue(b[129])
        assertFalse(b[128])
    }

    @Test
    fun indicesOutOfRangeThrow() {
        for (size in listOf(0, 1, 63, 64, 65)) {
            val b = FixedBitSet(size)
            for (i in listOf(-1, size, size + 1, Int.MIN_VALUE, Int.MAX_VALUE)) {
                assertFailsWith<IndexOutOfBoundsException> { b[i] }
                assertFailsWith<IndexOutOfBoundsException> { b.set(i) }
                assertFailsWith<IndexOutOfBoundsException> { b[i] = true }
                assertFailsWith<IndexOutOfBoundsException> { b[i] = false }
                assertFailsWith<IndexOutOfBoundsException> { b.clear(i) }
                assertFailsWith<IndexOutOfBoundsException> { b.flip(i) }
                assertFalse(i in b)
            }
            assertTrue(b.isEmpty())
        }
    }

    @Test
    fun invalidRangesThrow() {
        val b = FixedBitSet(100)
        for ((from, to) in listOf(-1 to 5, 5 to 101, 6 to 5)) {
            assertFailsWith<IndexOutOfBoundsException> { b.setRange(from, to) }
            assertFailsWith<IndexOutOfBoundsException> { b.clearRange(from, to) }
            assertFailsWith<IndexOutOfBoundsException> { b.flipRange(from, to) }
        }
        assertTrue(b.isEmpty())
    }

    @Test
    fun negativeShiftsThrow() {
        val b = bits(100, 3)
        for (k in listOf(-1, -64, Int.MIN_VALUE)) {
            assertFailsWith<IllegalArgumentException> { b shl k }
            assertFailsWith<IllegalArgumentException> { b shr k }
            assertFailsWith<IllegalArgumentException> { b.shlAssign(k) }
            assertFailsWith<IllegalArgumentException> { b.shrAssign(k) }
            assertFailsWith<IllegalArgumentException> { b.orShiftLeft(k) }
        }
        assertBits(listOf(3), b)
    }

    /** 100 and 101 bits take the same number of words, so only the check can tell them apart. */
    @Test
    fun differentSizesThrow() {
        val a = FixedBitSet(100)
        val b = FixedBitSet(101)
        assertFailsWith<IllegalArgumentException> { a and b }
        assertFailsWith<IllegalArgumentException> { a or b }
        assertFailsWith<IllegalArgumentException> { a xor b }
        assertFailsWith<IllegalArgumentException> { a.andAssign(b) }
        assertFailsWith<IllegalArgumentException> { a.orAssign(b) }
        assertFailsWith<IllegalArgumentException> { a.xorAssign(b) }
        assertFailsWith<IllegalArgumentException> { a.intersects(b) }
    }

    @Test
    fun shiftsDropBitsThatLeave() {
        val b = bits(70, 0, 5, 63, 69)
        assertBits(listOf(1, 6, 64), b shl 1)
        assertBits(listOf(64, 69), b shl 64)
        assertBits(listOf(4, 62, 68), b shr 1)
        assertBits(listOf(5), b shr 64)
        assertBits(emptyList(), b shl 70)
        assertBits(emptyList(), b shr Int.MAX_VALUE)
        assertBits(listOf(0, 5, 63, 69), b)
    }

    @Test
    fun subsetSum() {
        val dp = bits(101, 0)
        for (x in listOf(3, 34, 4, 12, 5, 2)) dp.orShiftLeft(x)
        assertTrue(dp[9])
        assertFalse(dp[13 + 17])
        assertTrue(dp[60])
        assertFalse(dp[59])
        assertEquals(60, dp.prevSetBit(100))
    }

    @Test
    fun bitwiseOperatorsLeaveTheOperandsAlone() {
        val a = bits(70, 1, 2, 65)
        val b = bits(70, 2, 3, 65, 69)
        assertBits(listOf(2, 65), a and b)
        assertBits(listOf(1, 2, 3, 65, 69), a or b)
        assertBits(listOf(1, 3, 69), a xor b)
        assertEquals(67, a.inv().cardinality())
        assertBits(listOf(1, 2, 65), a)
        assertBits(listOf(2, 3, 65, 69), b)
    }

    @Test
    fun operationsWithItself() {
        val a = bits(70, 1, 65)
        a.andAssign(a)
        a.orAssign(a)
        assertBits(listOf(1, 65), a)
        assertTrue(a.intersects(a))
        a.xorAssign(a)
        assertTrue(a.isEmpty())
        assertFalse(a.intersects(a))
    }

    @Test
    fun searchesAcceptPositionsPastTheEnds() {
        val b = bits(70, 3, 68)
        assertEquals(-1, b.nextSetBit(69))
        assertEquals(-1, b.nextSetBit(70))
        assertEquals(-1, b.nextSetBit(Int.MAX_VALUE))
        assertEquals(70, b.nextClearBit(Int.MAX_VALUE))
        assertEquals(68, b.prevSetBit(Int.MAX_VALUE))
        assertEquals(69, b.prevClearBit(Int.MAX_VALUE))
        assertEquals(-1, b.prevSetBit(-1))
        assertEquals(-1, b.prevClearBit(-1))
        assertFailsWith<IndexOutOfBoundsException> { b.nextSetBit(-1) }
        assertFailsWith<IndexOutOfBoundsException> { b.nextClearBit(-1) }
        assertFailsWith<IndexOutOfBoundsException> { b.prevSetBit(-2) }
        assertFailsWith<IndexOutOfBoundsException> { b.prevClearBit(-2) }
    }

    /** `java.util.BitSet` returns the same, and it makes the smallest missing number right for a full set. */
    @Test
    fun nextClearBitOfAFullSetIsTheSize() {
        for (size in listOf(1, 63, 64, 65, 128)) {
            val b = FixedBitSet(size)
            b.fill()
            assertEquals(size, b.nextClearBit(0))
            assertEquals(-1, b.prevClearBit(size - 1))
        }
    }

    @Test
    fun loopsSeeChangesAfterTheCurrentBit() {
        fun change(b: FixedBitSet, i: Int) {
            b.clear(i)
            if (i == 1) {
                b.clear(2)
                b.set(4)
                b.set(0)
            }
        }
        val a = bits(70, 1, 2, 66)
        val seen = ArrayList<Int>()
        a.forEachSetBit {
            seen += it
            change(a, it)
        }
        assertEquals(listOf(1, 4, 66), seen)
        assertBits(listOf(0), a)

        val b = bits(70, 1, 2, 66)
        seen.clear()
        for (i in b) {
            seen += i
            change(b, i)
        }
        assertEquals(listOf(1, 4, 66), seen)
        assertBits(listOf(0), b)
    }

    @Test
    fun iteratorWorksWithoutHasNextAndEndsWithAnException() {
        val iterator = bits(70, 0, 69).iterator()
        assertEquals(0, iterator.nextInt())
        assertTrue(iterator.hasNext())
        assertTrue(iterator.hasNext())
        assertEquals(69, iterator.nextInt())
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException> { iterator.nextInt() }
    }

    /** Once [IntIterator.hasNext] has promised a bit, clearing it does not take the promise back. */
    @Test
    fun aPromisedBitIsReturnedEvenIfItIsClearedFirst() {
        for (i in listOf(0, 1, 69)) {
            val b = bits(70, i)
            val iterator = b.iterator()
            assertTrue(iterator.hasNext())
            b.clear(i)
            assertTrue(iterator.hasNext())
            assertEquals(i, iterator.nextInt())
            assertFalse(iterator.hasNext())
        }
    }

    @Test
    fun copyIsIndependent() {
        val a = bits(70, 1)
        val b = a.copy()
        assertEquals(a, b)
        b.set(2)
        a.set(3)
        assertBits(listOf(1, 3), a)
        assertBits(listOf(1, 2), b)
    }

    @Test
    fun equalityNeedsTheSameSizeAndBits() {
        val a = bits(70, 1, 69)
        assertEquals(a, a)
        assertEquals(a, bits(70, 1, 69))
        assertEquals(a.hashCode(), bits(70, 1, 69).hashCode())
        assertNotEquals(a, bits(71, 1, 69))
        assertNotEquals(a.hashCode(), bits(71, 1, 69).hashCode())
        assertNotEquals(a, bits(70, 1))
        assertNotEquals(a.hashCode(), bits(70, 1).hashCode())
        assertFalse(a.equals(null))
        assertFalse(a.equals("[1, 69]"))
        assertEquals("[1, 69]", a.toString())
    }
}
