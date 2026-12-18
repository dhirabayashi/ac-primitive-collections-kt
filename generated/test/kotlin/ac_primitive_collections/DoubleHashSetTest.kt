// SPDX-License-Identifier: CC0-1.0
// Generated from test-templates/KTypeHashSetTest.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Hand-written expectations. The differential test cannot catch a spec misread that java.util shares. */
class DoubleHashSetTest {
    private fun v(i: Int): Double = i.toDouble()

    private fun setOfInts(vararg values: Int): DoubleHashSet {
        val set = DoubleHashSet()
        values.forEach { set.add(v(it)) }
        return set
    }

    private fun assertSet(set: DoubleHashSet, vararg expected: Int) {
        assertEquals(expected.map { v(it) }, set.toSortedArray().toList())
        assertEquals(expected.size, set.size)
    }

    @Test
    fun constructorReservesRoomForThatManyElements() {
        for (n in listOf(0, 1, 2, 3, 8, 9, 100)) {
            val set = DoubleHashSet(n)
            assertEquals(0, set.size)
            val table = set.table
            for (i in 1..n) set.add(v(i))
            assertTrue(table === set.table, "grew within $n")
            assertEquals(n, set.size)
        }
        assertEquals(DoubleHashSet(DEFAULT_CAPACITY).table.size, DoubleHashSet().table.size)
        assertFailsWith<IllegalArgumentException> { DoubleHashSet(-1) }
        assertFailsWith<IllegalArgumentException> { DoubleHashSet(Int.MAX_VALUE) }
    }

    @Test
    fun factories() {
        assertSet(doubleHashSetOf(v(2), v(1), v(2)), 1, 2)
        assertSet(doubleHashSetOf())
        assertSet(DoubleArray(4) { v(it % 3) }.toDoubleHashSet(), 0, 1, 2)
        assertSet(listOf(v(3), v(0), v(3)).toDoubleHashSet(), 0, 3)
    }


    @Test
    fun addAndRemoveReportChanges() {
        for (x in listOf(0, 5)) {
            val set = DoubleHashSet()
            assertFalse(v(x) in set)
            assertFalse(set.remove(v(x)))
            assertTrue(set.add(v(x)))
            assertFalse(set.add(v(x)))
            assertTrue(v(x) in set)
            assertEquals(1, set.size)
            assertTrue(set.remove(v(x)))
            assertFalse(set.remove(v(x)))
            assertTrue(set.isEmpty())
            assertFalse(set.isNotEmpty())
        }
    }

    @Test
    fun bulkOperationsReportChanges() {
        val set = setOfInts(0, 1, 2)
        assertFalse(set.addAll(DoubleArray(2) { v(it) }))
        assertTrue(set.addAll(DoubleArray(4) { v(it) }))
        assertFalse(set.addAll(setOfInts(3)))
        assertTrue(set.addAll(setOfInts(3, 4)))
        assertFalse(set.addAll(listOf(v(4))))
        assertTrue(set.addAll(listOf(v(4), v(5))))
        assertSet(set, 0, 1, 2, 3, 4, 5)
        assertFalse(set.removeAll(setOfInts(9)))
        assertTrue(set.removeAll(setOfInts(0, 9)))
        assertFalse(set.removeAll(setOfInts(10, 11, 12, 13, 14, 15, 16)))
        assertTrue(set.removeAll(setOfInts(5, 11, 12, 13, 14, 15, 16)))
        assertSet(set, 1, 2, 3, 4)
        assertFalse(set.retainAll(setOfInts(1, 2, 3, 4, 5)))
        assertTrue(set.retainAll(setOfInts(0, 2, 3)))
        assertSet(set, 2, 3)
        assertFalse(set.removeIf { it == v(9) })
        assertTrue(set.removeIf { it == v(2) })
        assertSet(set, 3)
    }

    @Test
    fun operationsOnItself() {
        val set = setOfInts(0, 1, 2)
        assertFalse(set.addAll(set))
        assertFalse(set.retainAll(set))
        assertTrue(set.containsAll(set))
        assertSet(set union set, 0, 1, 2)
        assertSet(set intersect set, 0, 1, 2)
        assertSet(set subtract set)
        assertSet(set, 0, 1, 2)
        assertTrue(set.removeAll(set))
        assertSet(set)
        assertFalse(set.removeAll(set))
    }

    @Test
    fun containsAll() {
        val set = setOfInts(0, 1, 2)
        assertTrue(set.containsAll(setOfInts(0, 2)))
        assertTrue(set.containsAll(DoubleHashSet()))
        assertFalse(set.containsAll(setOfInts(0, 3)))
    }

    @Test
    fun operatorsReturnNewSets() {
        val a = setOfInts(0, 1, 2)
        val b = setOfInts(2, 3)
        assertSet(a + v(5), 0, 1, 2, 5)
        assertSet(a - v(0), 1, 2)
        assertSet(a - v(9), 0, 1, 2)
        assertSet(a + b, 0, 1, 2, 3)
        assertSet(a - b, 0, 1)
        assertSet(b - a, 3)
        assertSet(a union b, 0, 1, 2, 3)
        assertSet(a intersect b, 2)
        assertSet(b intersect a, 2)
        assertSet(a subtract b, 0, 1)
        assertSet(a, 0, 1, 2)
        assertSet(b, 2, 3)
    }

    @Test
    fun assignmentOperatorsChangeInPlace() {
        val set = setOfInts(1)
        set += v(2)
        set += setOfInts(3, 4)
        set -= v(1)
        set -= setOfInts(4, 5)
        assertSet(set, 2, 3)
    }

    @Test
    fun copyIsIndependent() {
        val set = setOfInts(0, 1)
        val copy = set.copy()
        copy.remove(v(0))
        copy.add(v(2))
        assertSet(set, 0, 1)
        assertSet(copy, 1, 2)
        assertEquals(set.table.size, set.copy().table.size)
    }

    @Test
    fun capacityControl() {
        val set = setOfInts(0, 1, 2)
        val before = set.table
        set.ensureCapacity(maxHashElements(before.size))
        assertTrue(before === set.table)
        set.ensureCapacity(maxHashElements(before.size) + 1)
        assertEquals(before.size * 2, set.table.size)
        assertSet(set, 0, 1, 2)
        assertFailsWith<IllegalStateException> { set.ensureCapacity(Int.MAX_VALUE) }
        val table = set.table
        set.clear()
        assertTrue(table === set.table)
        assertSet(set)
        assertFalse(v(0) in set)
        assertFalse(v(1) in set)
        set.add(v(1))
        assertSet(set, 1)
    }

    @Test
    fun growsOneElementPastTheLimit() {
        val set = DoubleHashSet(0)
        for (i in 1..200) {
            val before = set.table.size
            set.add(v(i))
            assertEquals(if (i > maxHashElements(before)) before * 2 else before, set.table.size, "at $i")
        }
        // An element that is already there does not grow a full table.
        val full = DoubleHashSet(8)
        for (i in 1..maxHashElements(full.table.size)) full.add(v(i))
        val table = full.table
        full.add(v(1))
        assertTrue(table === full.table)
    }

    @Test
    fun iterationVisitsEveryElementOnce() {
        for (values in listOf(intArrayOf(), intArrayOf(0), intArrayOf(7), intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9))) {
            val set = setOfInts(*values)
            val expected = values.map { v(it) }
            val visited = ArrayList<Double>()
            set.forEach { visited.add(it) }
            assertEquals(expected, visited.sorted())
            val iterated = ArrayList<Double>()
            for (x in set) iterated.add(x)
            assertEquals(visited, iterated)
            assertContentEquals(visited, set.toDoubleArray().toList())
        }
        val iterator = DoubleHashSet().iterator()
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException> { iterator.next() }
    }

    /** Some of these salts put an element into the first slot, and some into the last. */
    @Test
    fun noSlotIsSkipped() {
        val slots = HashSet<Int>()
        for (salt in 0L until 50L) {
            val set = DoubleHashSet(1, salt)
            set.add(v(3))
            slots += set.table.indexOfFirst { it == v(3) }
            assertEquals("[${v(3)}]", set.toString())
            assertEquals(v(3).hashCode(), set.hashCode())
            assertEquals(listOf(v(3)), set.toDoubleArray().toList())
            assertEquals(listOf(v(3)), set.toSet().toList())
            assertFalse(setOfInts(1, 2).containsAll(set))
            assertSet(set intersect setOfInts(1, 3), 3)
            assertSet(setOfInts(1) union set, 1, 3)
            assertSet(setOfInts(1, 3) subtract set, 1)
            val iterated = ArrayList<Double>()
            for (x in set) iterated.add(x)
            assertEquals(listOf(v(3)), iterated)
        }
        assertEquals(setOf(0, 1), slots)
    }

    @Test
    fun iterationDetectsChanges() {
        val changes = listOf<(DoubleHashSet) -> Unit>(
            { it.add(v(9)) },
            { it.remove(v(1)) },
            { it.remove(v(0)) },
            { it.addAll(DoubleArray(1) { v(9) }) },
            { it.removeAll(it) },
            { it.retainAll(DoubleHashSet()) },
            { it.ensureCapacity(1000) },
            { it.clear() },
        )
        for (change in changes) {
            // On the first visit and on the last, where a loop could otherwise end without noticing.
            for (changeAt in listOf(1, 3)) {
                for (loop in 0 until 3) {
                    val set = setOfInts(0, 1, 2)
                    var visits = 0
                    val action = { _: Double ->
                        visits++
                        if (visits == changeAt) change(set)
                    }
                    assertFailsWith<ConcurrentModificationException> {
                        when (loop) {
                            0 -> set.forEach(action)
                            1 -> for (x in set) action(x)
                            else -> set.removeIf { action(it); false }
                        }
                    }
                    assertEquals(changeAt, visits)
                }
            }
        }
    }

    @Test
    fun operationsWithoutEffectDoNotStopIteration() {
        val set = setOfInts(0, 1, 2)
        var visits = 0
        set.forEach {
            set.add(v(0))
            set.add(v(1))
            set.remove(v(9))
            set.addAll(setOfInts(1, 2))
            set.ensureCapacity(1)
            visits++
        }
        assertEquals(3, visits)
    }

    @Test
    fun equalityIgnoresOrderAndCapacity() {
        val a = setOfInts(0, 1, 2)
        val b = setOfInts(2, 1, 0)
        b.ensureCapacity(100)
        assertEquals(a, a)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(setOf(v(0), v(1), v(2)).hashCode(), a.hashCode())
        assertNotEquals(a, setOfInts(0, 1))
        assertNotEquals(a, setOfInts(0, 1, 3))
        assertNotEquals(a, setOfInts(1, 2, 3))
        assertFalse(a.equals(null))
        assertFalse(a.equals(a.toSet()))
        assertEquals(DoubleHashSet(), DoubleHashSet(50))
        assertEquals(0, DoubleHashSet().hashCode())
    }

    @Test
    fun text() {
        assertEquals("[]", DoubleHashSet().toString())
        assertEquals("[${v(7)}]", setOfInts(7).toString())
        val set = setOfInts(0, 1, 2)
        val values = set.toDoubleArray().toList()
        assertEquals(values.toString(), set.toString())
        assertEquals("<" + values.joinToString("-") + ">", set.joinToString("-", "<", ">"))
    }

    @Test
    fun conversionsAreCopies() {
        val set = setOfInts(0, 1)
        val standard = set.toMutableSet()
        standard.add(v(2))
        assertSet(set, 0, 1)
        assertEquals(setOf(v(0), v(1)), set.toSet())
    }

    @Test
    fun aGivenSaltMakesTheOrderRepeatable() {
        fun order(salt: Long) = DoubleHashSet(100, salt).also { set -> repeat(100) { set.add(v(it)) } }.toDoubleArray().toList()
        assertEquals(order(5L), order(5L))
        assertNotEquals(order(5L), order(6L))
    }

    /** How far the elements sit from where their searches start, in total. Small means that searches are short. */
    private fun totalDistance(set: DoubleHashSet, salt: Long): Long {
        val mask = set.table.size - 1
        return set.table.indices.sumOf { i ->
            val x = set.table[i]
            if (x.compareTo(0.0) == 0) 0L else ((i - hashSlot(x.toBits(), salt, mask)) and mask).toLong()
        }
    }

    /** Random keys average under (1 / (1 - load) - 1) / 2 even at a load of 7/8, which is 3.5. */
    @Test
    fun patternsOfKeysDoNotPileUp() {
        val n = 20_000
        val patterns = mapOf<String, (Int) -> Double>(
            "consecutive" to { i -> i.toDouble() },
            "multiples of 1000" to { i -> (i * 1000).toDouble() },
            "multiples of 2^16" to { i -> (i.toLong() shl 16).toDouble() },
            "negative" to { i -> (-i).toDouble() },
            "only the high bits differ" to { i -> (i.toLong() shl 40).toDouble() },
            "packed (i, i)" to { i -> ((i.toLong() shl 32) or i.toLong()).toDouble() },
            "packed grid" to { i -> (((i / 150).toLong() shl 32) or (i % 150).toLong()).toDouble() },
        )
        for ((name, key) in patterns) {
            val set = DoubleHashSet(0, 1L)
            for (i in 0 until n) set.add(key(i))
            val average = totalDistance(set, 1L).toDouble() / set.size
            assertTrue(average < 4, "$name: $average")
        }
    }

    /**
     * When two sets place their elements alike, copying one into a smaller one in iteration order fills one part of
     * the table far beyond the average. Its worst moment is just before the target grows.
     */
    @Test
    fun copyingInIterationOrderDoesNotPileUp() {
        val source = DoubleHashSet(0)
        val cleared = source.copy()
        cleared.clear()
        // A little below the limit of its table, which is the worst case for a target of half the size.
        val n = maxHashElements(1 shl 17) * 9 / 10
        for (i in 1..n) source.add(v(i))
        assertEquals(1 shl 17, source.table.size)
        for (target in listOf(DoubleHashSet(0), cleared)) {
            var longest = 0
            source.forEach {
                if (target.size == maxHashElements(target.table.size)) longest = maxOf(longest, longestRun(target))
                target.add(it)
            }
            assertEquals(source, target)
            // At a load of 1/2, 28 to 49 with a salt for each table, and 127 to 488 with a shared one. A higher load needs a new limit.
            assertTrue(longest < 100, "a run of $longest")
        }
    }

    private fun longestRun(set: DoubleHashSet): Int {
        var longest = 0
        var run = 0
        for (x in set.table) {
            run = if (x.compareTo(0.0) == 0) 0 else run + 1
            longest = maxOf(longest, run)
        }
        return longest
    }

    @Test
    fun floatingElementsFollowEquals() {
        val set = doubleHashSetOf(0.0, Double.NaN)
        assertTrue(0.0 in set)
        assertFalse(-0.0 in set)
        assertTrue(Double.NaN in set)
        // Another bit pattern of NaN is the same element.
        assertFalse(set.add(Double.fromBits(0x7ff8000000000001L)))
        assertTrue(set.add(-0.0))
        assertEquals(3, set.size)
        assertContentEquals(doubleArrayOf(-0.0, 0.0, Double.NaN), set.toSortedArray())
        assertTrue(set.remove(0.0))
        assertTrue(-0.0 in set)
    }
}
