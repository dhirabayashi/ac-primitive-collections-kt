// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Hand-written expectations for FastSet. The differential test covers the combinations. */
class FastSetTest {
    private fun setOf(limit: Int, vararg values: Int): FastSet {
        val result = FastSet(limit)
        for (v in values) result.add(v)
        return result
    }

    private fun assertElements(expected: List<Int>, actual: FastSet) {
        assertEquals(expected, actual.toIntArray().toList())
        assertEquals(expected.size, actual.size)
    }

    @Test
    fun startsEmptyWithTheGivenLimit() {
        val s = FastSet(100)
        assertEquals(100, s.limit)
        assertEquals(0, s.size)
        assertTrue(s.isEmpty())
        assertFalse(s.isNotEmpty())
        assertEquals("[]", s.toString())
    }

    @Test
    fun negativeLimitThrows() {
        assertFailsWith<IllegalArgumentException> { FastSet(-1) }
        assertFailsWith<IllegalArgumentException> { FastSet(Int.MIN_VALUE) }
    }

    @Test
    fun aLimitOfZeroHoldsNothing() {
        val s = FastSet(0)
        s.fill()
        assertTrue(s.isEmpty())
        assertFailsWith<IndexOutOfBoundsException> { s.add(0) }
        assertFalse(s.remove(0))
        assertFalse(0 in s)
        assertFalse(s.hasCeiling(0))
        assertFalse(s.hasFloor(0))
        assertFalse(s.iterator().hasNext())
        s.clear()
        assertElements(emptyList(), s.copy())
        assertEquals(FastSet(0), s)
        assertEquals(FastSet(0).hashCode(), s.hashCode())
    }

    /** `limit + 63` overflows here. The words take 256 MiB. */
    @Test
    fun theLargestLimitWorks() {
        val n = Int.MAX_VALUE
        val s = FastSet(n)
        s.add(n - 1)
        assertEquals(n - 1, s.first())
        assertEquals(n - 1, s.ceiling(0))
        assertEquals(n - 1, s.floor(n))
        assertFalse(s.hasLower(n - 1))
        assertFalse(s.hasHigher(n - 1))
        // `value + 1` would overflow and find the first element.
        assertFalse(s.hasHigher(n))
        s.add(0)
        assertEquals(0, s.lower(n - 1))
        assertEquals(n - 1, s.higher(0))
        assertEquals(listOf(0, n - 1), s.iterator().asSequence().toList())
        assertTrue(s.remove(n - 1))
        assertElements(listOf(0), s)
    }

    @Test
    fun addAndRemoveTellWhetherTheSetChanged() {
        val s = FastSet(130)
        assertTrue(s.add(129))
        assertFalse(s.add(129))
        assertTrue(s.add(128))
        assertElements(listOf(128, 129), s)
        assertTrue(s.remove(129))
        assertFalse(s.remove(129))
        assertElements(listOf(128), s)
        s += 5
        s += 5
        s -= 128
        s -= 128
        assertElements(listOf(5), s)
        assertTrue(s.isNotEmpty())
    }

    @Test
    fun onlyAddRejectsValuesOutsideTheLimit() {
        val s = setOf(100, 0, 99)
        for (v in listOf(-1, 100, 127, Int.MIN_VALUE, Int.MAX_VALUE)) {
            assertFailsWith<IndexOutOfBoundsException> { s.add(v) }
            assertFailsWith<IndexOutOfBoundsException> { s += v }
            assertFalse(s.remove(v))
            s -= v
            assertFalse(v in s)
        }
        assertElements(listOf(0, 99), s)
    }

    @Test
    fun neighborsAcceptEveryInt() {
        val s = setOf(100, 0, 99)
        for (v in listOf(Int.MIN_VALUE, -1)) {
            assertFalse(s.hasFloor(v))
            assertFalse(s.hasLower(v))
            assertEquals(0, s.ceiling(v))
            assertEquals(0, s.higher(v))
        }
        for (v in listOf(100, Int.MAX_VALUE)) {
            assertEquals(99, s.floor(v))
            assertEquals(99, s.lower(v))
            assertFalse(s.hasCeiling(v))
            assertFalse(s.hasHigher(v))
        }
    }

    @Test
    fun neighbors() {
        val s = setOf(5000, 10, 4500)
        assertEquals(10, s.floor(10))
        assertEquals(10, s.ceiling(10))
        assertFailsWith<NoSuchElementException> { s.lower(10) }
        assertEquals(4500, s.higher(10))
        assertEquals(10, s.lower(4500))
        assertFailsWith<NoSuchElementException> { s.higher(4500) }
        assertFailsWith<NoSuchElementException> { s.floor(9) }
        assertFailsWith<NoSuchElementException> { s.ceiling(4501) }
        assertTrue(s.hasFloor(10) && s.hasCeiling(10) && s.hasLower(11) && s.hasHigher(9))

        assertEquals(-7, s.floorOrDefault(9, -7))
        assertEquals(-7, s.ceilingOrDefault(4501, -7))
        assertEquals(-7, s.lowerOrDefault(10, -7))
        assertEquals(-7, s.higherOrDefault(4500, -7))
        assertEquals(10, s.floorOrElse(10) { -7 })
        assertEquals(4500, s.ceilingOrElse(4500) { -7 })
        assertEquals(10, s.lowerOrElse(11) { -7 })
        assertEquals(4500, s.higherOrElse(4499) { -7 })
    }

    @Test
    fun zeroIsAnElementLikeAnyOther() {
        val s = setOf(1, 0)
        assertEquals(0, s.floorOrDefault(0, -7))
        assertEquals(0, s.ceilingOrDefault(0, -7))
        assertEquals(0, s.lowerOrDefault(1, -7))
        assertEquals(0, s.higherOrDefault(-1, -7))
        assertTrue(s.hasFloor(0) && s.hasCeiling(0) && s.hasLower(1) && s.hasHigher(-1))
        assertEquals(0, s.floor(0))
    }

    @Test
    fun bothEnds() {
        val s = setOf(5000, 3, 70, 4999)
        assertEquals(3, s.first())
        assertEquals(4999, s.last())
        assertEquals(3, s.firstOrDefault(-7))
        assertEquals(4999, s.lastOrDefault(-7))
        assertEquals(3, s.firstOrElse { -7 })
        assertEquals(4999, s.lastOrElse { -7 })
        assertEquals(3, s.pollFirst())
        assertEquals(4999, s.pollLast())
        assertElements(listOf(70), s)
        s += 80
        s += 90
        s += 100
        assertEquals(70, s.pollFirstOrDefault(-7))
        assertEquals(100, s.pollLastOrDefault(-7))
        assertEquals(80, s.pollFirstOrElse { -7 })
        assertEquals(90, s.pollLastOrElse { -7 })
        assertTrue(s.isEmpty())
    }

    @Test
    fun bothEndsOfAnEmptySet() {
        val s = FastSet(5000)
        for (f in listOf(FastSet::first, FastSet::last, FastSet::pollFirst, FastSet::pollLast)) {
            assertFailsWith<NoSuchElementException> { f(s) }
        }
        assertEquals(-7, s.firstOrDefault(-7))
        assertEquals(-7, s.lastOrDefault(-7))
        assertEquals(-7, s.pollFirstOrDefault(-7))
        assertEquals(-7, s.pollLastOrDefault(-7))
        assertEquals(-7, s.firstOrElse { -7 })
        assertEquals(-7, s.lastOrElse { -7 })
        assertEquals(-7, s.pollFirstOrElse { -7 })
        assertEquals(-7, s.pollLastOrElse { -7 })
        assertEquals(0, s.size)
    }

    @Test
    fun fillThenRemoveFindsTheSmallestMissingNumber() {
        val missing = FastSet(200)
        missing.fill()
        assertEquals(200, missing.size)
        for (v in listOf(0, 1, 3)) missing.remove(v)
        assertEquals(2, missing.first())
        assertEquals(199, missing.last())
        missing.clear()
        assertTrue(missing.isEmpty())
        assertFalse(missing.hasCeiling(0))
    }

    @Test
    fun rangesIncludeBothEndsUnlessToldOtherwise() {
        val s = setOf(200, 10, 20, 64, 150)
        fun range(from: Int, to: Int, fromInclusive: Boolean, toInclusive: Boolean): List<Int> {
            val result = ArrayList<Int>()
            s.forEachInRange(from, to, fromInclusive, toInclusive) { result.add(it) }
            return result
        }
        val both = ArrayList<Int>()
        s.forEachInRange(10, 64) { both.add(it) }
        assertEquals(listOf(10, 20, 64), both)
        assertEquals(listOf(10, 20, 64), range(10, 64, true, true))
        assertEquals(listOf(20, 64), range(10, 64, false, true))
        assertEquals(listOf(10, 20), range(10, 64, true, false))
        assertEquals(listOf(20), range(10, 64, false, false))
        assertEquals(listOf(10), range(10, 10, true, true))
        assertEquals(emptyList(), range(10, 10, false, false))
        assertEquals(listOf(10, 20, 64, 150), range(Int.MIN_VALUE, Int.MAX_VALUE, false, false))
        assertEquals(emptyList(), range(Int.MIN_VALUE, Int.MIN_VALUE, true, false))
        assertEquals(emptyList(), range(-5, 0, true, false))
        assertFailsWith<IllegalArgumentException> { range(11, 10, true, true) }
    }

    @Test
    fun rangeToZeroIncludesZeroOnlyIfInclusive() {
        val s = setOf(5, 0)
        val seen = ArrayList<Int>()
        s.forEachInRange(0, 0) { seen.add(it) }
        assertEquals(listOf(0), seen)
        s.forEachInRange(0, 0, true, false) { seen.add(it) }
        assertEquals(listOf(0), seen)
    }

    @Test
    fun loopsSeeChangesAheadOfTheCurrentElement() {
        val expected = listOf(1, 100, 4000)
        val up = setOf(5000, 1, 50)
        val seen = ArrayList<Int>()
        up.forEach {
            seen.add(it)
            if (it == 1) {
                up -= 1
                up -= 50
                up += 0
                up += 100
                up += 4000
            }
        }
        assertEquals(expected, seen)

        val inFor = setOf(5000, 1, 50)
        seen.clear()
        for (i in inFor) {
            seen.add(i)
            if (i == 1) {
                inFor -= 50
                inFor += 0
                inFor += 100
                inFor += 4000
            }
        }
        assertEquals(expected, seen)

        val down = setOf(5000, 4000, 200)
        seen.clear()
        down.forEachDescending {
            seen.add(it)
            if (it == 4000) {
                down -= 200
                down += 4500
                down += 100
                down += 1
            }
        }
        assertEquals(expected.reversed(), seen)
    }

    @Test
    fun aPromisedElementIsReturnedEvenIfItIsRemovedFirst() {
        val s = setOf(100, 0, 70)
        val iterator = s.iterator()
        assertTrue(iterator.hasNext())
        s -= 0
        assertTrue(iterator.hasNext())
        assertEquals(0, iterator.nextInt())
        assertEquals(70, iterator.nextInt())
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException> { iterator.nextInt() }
    }

    @Test
    fun copyIsIndependent() {
        val a = setOf(5000, 1, 4000)
        val b = a.copy()
        assertEquals(a, b)
        b -= 4000
        b += 2
        assertElements(listOf(1, 4000), a)
        assertElements(listOf(1, 2), b)
        assertEquals(4000, a.ceiling(2))
    }

    @Test
    fun equalityNeedsTheSameLimitAndElements() {
        val a = setOf(100, 1, 70)
        assertEquals(a, setOf(100, 70, 1))
        assertEquals(a.hashCode(), setOf(100, 70, 1).hashCode())
        assertNotEquals(a, setOf(100, 1, 71))
        assertNotEquals(a, setOf(101, 1, 70))
        assertNotEquals(a.hashCode(), setOf(100, 1, 71).hashCode())
        assertFalse(a.equals("[1, 70]"))
        assertEquals("[1, 70]", a.toString())
    }
}
