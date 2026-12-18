// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Hand-written expectations. The differential test cannot catch a spec misread that java.util shares. */
class KTypeHashSetTest {
    private fun v(i: Int): KType = i.toKType()

    private fun setOfInts(vararg values: Int): KTypeHashSet {
        val set = KTypeHashSet()
        values.forEach { set.add(v(it)) }
        return set
    }

    private fun assertSet(set: KTypeHashSet, vararg expected: Int) {
        assertEquals(expected.map { v(it) }, set.toSortedArray().toList())
        assertEquals(expected.size, set.size)
    }

    @Test
    fun constructorReservesRoomForThatManyElements() {
        for (n in listOf(0, 1, 2, 3, 8, 9, 100)) {
            val set = KTypeHashSet(n)
            assertEquals(0, set.size)
            val table = set.table
            for (i in 1..n) set.add(v(i))
            assertTrue(table === set.table, "grew within $n")
            assertEquals(n, set.size)
        }
        assertEquals(KTypeHashSet(DEFAULT_CAPACITY).table.size, KTypeHashSet().table.size)
        assertFailsWith<IllegalArgumentException> { KTypeHashSet(-1) }
        assertFailsWith<IllegalArgumentException> { KTypeHashSet(Int.MAX_VALUE) }
    }

    @Test
    fun factories() {
        assertSet(ktypeHashSetOf(v(2), v(1), v(2)), 1, 2)
        assertSet(ktypeHashSetOf())
        assertSet(KTypeArray(4) { v(it % 3) }.toKTypeHashSet(), 0, 1, 2)
        assertSet(listOf(v(3), v(0), v(3)).toKTypeHashSet(), 0, 3)
    }

    //#if K_HAS_RANGE
    @Test
    fun fromProgression() {
        assertSet((v(1)..v(3)).toKTypeHashSet(), 1, 2, 3)
        assertSet((v(1)..v(5) step 2).toKTypeHashSet(), 1, 3, 5)
        assertSet((v(3) downTo v(1)).toKTypeHashSet(), 1, 2, 3)
        assertSet((v(3)..v(1)).toKTypeHashSet())
        assertSet((v(1) downTo v(3)).toKTypeHashSet())
        assertSet((v(7)..v(7)).toKTypeHashSet(), 7)
        assertSet((v(7) downTo v(7)).toKTypeHashSet(), 7)
        val set = setOfInts(1)
        assertTrue(set.addAll(v(1)..v(2)))
        assertFalse(set.addAll(v(2) downTo v(1)))
        assertSet(set, 1, 2)
    }
    //#endif

    @Test
    fun addAndRemoveReportChanges() {
        for (x in listOf(0, 5)) {
            val set = KTypeHashSet()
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
        assertFalse(set.addAll(KTypeArray(2) { v(it) }))
        assertTrue(set.addAll(KTypeArray(4) { v(it) }))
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
        assertTrue(set.containsAll(KTypeHashSet()))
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
        val set = KTypeHashSet(0)
        for (i in 1..200) {
            val before = set.table.size
            set.add(v(i))
            assertEquals(if (i > maxHashElements(before)) before * 2 else before, set.table.size, "at $i")
        }
        // An element that is already there does not grow a full table.
        val full = KTypeHashSet(8)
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
            val visited = ArrayList<KType>()
            set.forEach { visited.add(it) }
            assertEquals(expected, visited.sorted())
            val iterated = ArrayList<KType>()
            for (x in set) iterated.add(x)
            assertEquals(visited, iterated)
            assertContentEquals(visited, set.toKTypeArray().toList())
        }
        val iterator = KTypeHashSet().iterator()
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException> { iterator.next() }
    }

    /** Some of these salts put an element into the first slot, and some into the last. */
    @Test
    fun noSlotIsSkipped() {
        val slots = HashSet<Int>()
        for (salt in 0L until 50L) {
            val set = KTypeHashSet(1, salt)
            set.add(v(3))
            slots += set.table.indexOfFirst { it == v(3) }
            assertEquals("[${v(3)}]", set.toString())
            assertEquals(v(3).hashCode(), set.hashCode())
            assertEquals(listOf(v(3)), set.toKTypeArray().toList())
            assertEquals(listOf(v(3)), set.toSet().toList())
            assertFalse(setOfInts(1, 2).containsAll(set))
            assertSet(set intersect setOfInts(1, 3), 3)
            assertSet(setOfInts(1) union set, 1, 3)
            assertSet(setOfInts(1, 3) subtract set, 1)
            val iterated = ArrayList<KType>()
            for (x in set) iterated.add(x)
            assertEquals(listOf(v(3)), iterated)
        }
        assertEquals(setOf(0, 1), slots)
    }

    @Test
    fun iterationDetectsChanges() {
        val changes = listOf<(KTypeHashSet) -> Unit>(
            { it.add(v(9)) },
            { it.remove(v(1)) },
            { it.remove(v(0)) },
            { it.addAll(KTypeArray(1) { v(9) }) },
            { it.removeAll(it) },
            { it.retainAll(KTypeHashSet()) },
            { it.ensureCapacity(1000) },
            { it.clear() },
        )
        for (change in changes) {
            // On the first visit and on the last, where a loop could otherwise end without noticing.
            for (changeAt in listOf(1, 3)) {
                for (loop in 0 until 3) {
                    val set = setOfInts(0, 1, 2)
                    var visits = 0
                    val action = { _: KType ->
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
        assertEquals(KTypeHashSet(), KTypeHashSet(50))
        assertEquals(0, KTypeHashSet().hashCode())
    }

    @Test
    fun text() {
        assertEquals("[]", KTypeHashSet().toString())
        assertEquals("[${v(7)}]", setOfInts(7).toString())
        val set = setOfInts(0, 1, 2)
        val values = set.toKTypeArray().toList()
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
        fun order(salt: Long) = KTypeHashSet(100, salt).also { set -> repeat(100) { set.add(v(it)) } }.toKTypeArray().toList()
        assertEquals(order(5L), order(5L))
        assertNotEquals(order(5L), order(6L))
    }

    /** How far the elements sit from where their searches start, in total. Small means that searches are short. */
    private fun totalDistance(set: KTypeHashSet, salt: Long): Long {
        val mask = set.table.size - 1
        return set.table.indices.sumOf { i ->
            val x = set.table[i]
            if (x.compareTo(K_ZERO) == 0) 0L else ((i - hashSlot(K_HASH_BITS(x), salt, mask)) and mask).toLong()
        }
    }

    /** Random keys average under (1 / (1 - load) - 1) / 2 even at a load of 7/8, which is 3.5. */
    @Test
    fun patternsOfKeysDoNotPileUp() {
        //#if K_NUMERIC
        val n = 20_000
        val patterns = mapOf<String, (Int) -> KType>(
            "consecutive" to { i -> i.toKType() },
            "multiples of 1000" to { i -> (i * 1000).toKType() },
            "multiples of 2^16" to { i -> (i.toLong() shl 16).toKType() },
            "negative" to { i -> (-i).toKType() },
            //#if K_INT
            //#else
            "only the high bits differ" to { i -> (i.toLong() shl 40).toKType() },
            "packed (i, i)" to { i -> ((i.toLong() shl 32) or i.toLong()).toKType() },
            "packed grid" to { i -> (((i / 150).toLong() shl 32) or (i % 150).toLong()).toKType() },
            //#endif
        )
        //#else
        val n = 60_000
        val patterns = mapOf<String, (Int) -> KType>("consecutive" to { i -> i.toKType() })
        //#endif
        for ((name, key) in patterns) {
            val set = KTypeHashSet(0, 1L)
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
        val source = KTypeHashSet(0)
        val cleared = source.copy()
        cleared.clear()
        // A little below the limit of its table, which is the worst case for a target of half the size.
        val n = maxHashElements(1 shl 17) * 9 / 10
        for (i in 1..n) source.add(v(i))
        assertEquals(1 shl 17, source.table.size)
        for (target in listOf(KTypeHashSet(0), cleared)) {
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

    private fun longestRun(set: KTypeHashSet): Int {
        var longest = 0
        var run = 0
        for (x in set.table) {
            run = if (x.compareTo(K_ZERO) == 0) 0 else run + 1
            longest = maxOf(longest, run)
        }
        return longest
    }

    //#if K_FLOATING
    @Test
    fun floatingElementsFollowEquals() {
        val set = ktypeHashSetOf(0.0, KType.NaN)
        assertTrue(0.0 in set)
        assertFalse(-0.0 in set)
        assertTrue(KType.NaN in set)
        // Another bit pattern of NaN is the same element.
        assertFalse(set.add(KType.fromBits(0x7ff8000000000001L)))
        assertTrue(set.add(-0.0))
        assertEquals(3, set.size)
        assertContentEquals(ktypeArrayOf(-0.0, 0.0, KType.NaN), set.toSortedArray())
        assertTrue(set.remove(0.0))
        assertTrue(-0.0 in set)
    }
    //#endif
}
