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
class KTypeTreeSetTest {
    private fun v(i: Int): KType = i.toKType()

    private fun setOfInts(vararg values: Int): KTypeTreeSet {
        val set = KTypeTreeSet()
        values.forEach { set.add(v(it)) }
        return set
    }

    private fun assertSet(set: KTypeTreeSet, vararg expected: Int) {
        assertEquals(expected.map { v(it) }, set.toKTypeArray().toList())
        assertEquals(expected.size, set.size)
    }

    @Test
    fun constructorReservesRoomForThatManyElements() {
        for (n in listOf(0, 1, 2, 3, 8, 9, 100)) {
            val set = KTypeTreeSet(n)
            assertEquals(0, set.size)
            val keys = set.keys
            for (i in 1..n) set.add(v(i))
            assertTrue(keys === set.keys, "grew within $n")
            assertEquals(n, set.size)
        }
        assertEquals(DEFAULT_CAPACITY + 1, KTypeTreeSet().keys.size)
        assertFailsWith<IllegalArgumentException> { KTypeTreeSet(-1) }
        assertFailsWith<IllegalArgumentException> { KTypeTreeSet(Int.MAX_VALUE) }
    }

    @Test
    fun factories() {
        assertSet(ktypeTreeSetOf(v(2), v(1), v(2)), 1, 2)
        assertSet(ktypeTreeSetOf())
        assertSet(KTypeArray(4) { v(it % 3) }.toKTypeTreeSet(), 0, 1, 2)
        assertSet(listOf(v(3), v(0), v(3)).toKTypeTreeSet(), 0, 3)
    }

    //#if K_HAS_RANGE
    @Test
    fun fromProgression() {
        assertSet((v(1)..v(3)).toKTypeTreeSet(), 1, 2, 3)
        assertSet((v(1)..v(5) step 2).toKTypeTreeSet(), 1, 3, 5)
        assertSet((v(3) downTo v(1)).toKTypeTreeSet(), 1, 2, 3)
        assertSet((v(3)..v(1)).toKTypeTreeSet())
        assertSet((v(1) downTo v(3)).toKTypeTreeSet())
        assertSet((v(7)..v(7)).toKTypeTreeSet(), 7)
        assertSet((v(7) downTo v(7)).toKTypeTreeSet(), 7)
        val set = setOfInts(1)
        assertTrue(set.addAll(v(1)..v(2)))
        assertFalse(set.addAll(v(2) downTo v(1)))
        assertSet(set, 1, 2)
    }
    //#endif

    @Test
    fun addAndRemoveReportChanges() {
        for (x in listOf(0, 5)) {
            val set = KTypeTreeSet()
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
        assertTrue(set.containsAll(KTypeTreeSet()))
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
        assertEquals(set.keys.size, set.copy().keys.size)
    }

    @Test
    fun capacityControl() {
        val set = setOfInts(0, 1, 2)
        val before = set.keys
        set.ensureCapacity(before.size - 1)
        assertTrue(before === set.keys)
        set.ensureCapacity(before.size)
        assertTrue(set.keys.size > before.size)
        assertSet(set, 0, 1, 2)
        assertFailsWith<IllegalStateException> { set.ensureCapacity(Int.MAX_VALUE) }
        val reserved = KTypeTreeSet(0)
        reserved.ensureCapacity(100)
        assertEquals(101, reserved.keys.size)
        val keys = set.keys
        set.clear()
        assertTrue(keys === set.keys)
        assertSet(set)
        assertFalse(v(0) in set)
        set.add(v(1))
        assertSet(set, 1)
    }

    /** Removed nodes and the nodes from before `clear` serve again, so the arrays do not grow. */
    @Test
    fun nodesAreReused() {
        val set = KTypeTreeSet(50)
        val keys = set.keys
        for (round in 0 until 5) {
            for (i in 0 until 50) assertTrue(set.add(v(i)))
            for (i in 0 until 50) assertTrue(set.remove(v((i * 7 + round) % 50)))
            assertTrue(set.isEmpty())
            for (i in 0 until 50) set.add(v(i))
            set.clear()
        }
        for (i in 0 until 50) set.add(v(i))
        assertTrue(keys === set.keys)
        set.checkInvariants()
    }

    @Test
    fun aCopyReusesRemovedNodesToo() {
        val set = KTypeTreeSet(10)
        for (i in 0 until 10) set.add(v(i))
        for (i in 0 until 5) set.remove(v(i))
        val copy = set.copy()
        val keys = copy.keys
        for (i in 0 until 5) copy.add(v(i))
        assertTrue(keys === copy.keys)
        assertSet(copy, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9)
    }

    @Test
    fun iterationVisitsEveryElementOnce() {
        for (values in listOf(intArrayOf(), intArrayOf(0), intArrayOf(7), intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9))) {
            val set = setOfInts(*values)
            val expected = values.map { v(it) }
            val visited = ArrayList<KType>()
            set.forEach { visited.add(it) }
            assertEquals(expected, visited)
            val iterated = ArrayList<KType>()
            for (x in set) iterated.add(x)
            assertEquals(visited, iterated)
            assertContentEquals(visited, set.toKTypeArray().toList())
            val reversed = ArrayList<KType>()
            set.forEachDescending { reversed.add(it) }
            assertEquals(expected.reversed(), reversed)
        }
        val iterator = KTypeTreeSet().iterator()
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException> { iterator.next() }
    }

    @Test
    fun iterationDetectsChanges() {
        val changes = listOf<(KTypeTreeSet) -> Unit>(
            { it.add(v(9)) },
            { it.remove(v(1)) },
            { it.remove(v(0)) },
            { it.addAll(KTypeArray(1) { v(9) }) },
            { it.removeAll(it) },
            { it.retainAll(KTypeTreeSet()) },
            { it.pollFirst() },
            { it.pollLast() },
            { it.removeKth(1) },
            { it.clear() },
        )
        for (change in changes) {
            // On the first visit and on the last, where a loop could otherwise end without noticing.
            for (changeAt in listOf(1, 3)) {
                for (loop in 0 until 5) {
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
                            2 -> set.forEachDescending(action)
                            3 -> set.forEachInRange(v(0), v(2), action)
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
            set.ensureCapacity(1000)
            visits++
        }
        assertEquals(3, visits)
    }

    @Test
    fun equalityIgnoresShapeAndCapacity() {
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
        assertEquals(KTypeTreeSet(), KTypeTreeSet(50))
        assertEquals(0, KTypeTreeSet().hashCode())
    }

    @Test
    fun text() {
        assertEquals("[]", KTypeTreeSet().toString())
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
        assertEquals(listOf(v(1), v(2), v(3)), setOfInts(3, 1, 2).toSet().toList())
    }

    @Test
    fun ends() {
        val set = setOfInts(5, 1, 3, 7)
        assertEquals(v(1), set.first())
        assertEquals(v(7), set.last())
        assertEquals(v(1), set.firstOrDefault(v(9)))
        assertEquals(v(7), set.lastOrDefault(v(9)))
        assertEquals(v(1), set.firstOrElse { v(9) })
        assertEquals(v(7), set.lastOrElse { v(9) })
        assertSet(set, 1, 3, 5, 7)
        assertEquals(v(1), set.pollFirst())
        assertEquals(v(7), set.pollLast())
        assertSet(set, 3, 5)
        assertEquals(v(3), set.pollFirstOrDefault(v(9)))
        assertEquals(v(5), set.pollLastOrDefault(v(9)))
        assertSet(set)
        set += v(4)
        assertEquals(v(4), set.pollFirstOrElse { v(9) })
        set += v(6)
        assertEquals(v(6), set.pollLastOrElse { v(9) })
        assertSet(set)
    }

    @Test
    fun endsOfAnEmptySet() {
        val set = KTypeTreeSet()
        for (action in listOf<() -> KType>({ set.first() }, { set.last() }, { set.pollFirst() }, { set.pollLast() })) {
            assertFailsWith<NoSuchElementException> { action() }
        }
        assertEquals(v(9), set.firstOrDefault(v(9)))
        assertEquals(v(9), set.lastOrDefault(v(9)))
        assertEquals(v(9), set.firstOrElse { v(9) })
        assertEquals(v(9), set.lastOrElse { v(9) })
        assertEquals(v(9), set.pollFirstOrDefault(v(9)))
        assertEquals(v(9), set.pollLastOrDefault(v(9)))
        assertEquals(v(9), set.pollFirstOrElse { v(9) })
        assertEquals(v(9), set.pollLastOrElse { v(9) })
    }

    @Test
    fun neighbors() {
        val set = setOfInts(10, 20, 30)
        assertEquals(v(20), set.floor(v(20)))
        assertEquals(v(20), set.floor(v(29)))
        assertEquals(v(20), set.ceiling(v(20)))
        assertEquals(v(20), set.ceiling(v(11)))
        assertEquals(v(10), set.lower(v(20)))
        assertEquals(v(20), set.lower(v(21)))
        assertEquals(v(30), set.higher(v(20)))
        assertEquals(v(20), set.higher(v(19)))
        assertEquals(v(20), set.floorOrDefault(v(20), v(99)))
        assertEquals(v(20), set.ceilingOrDefault(v(20), v(99)))
        assertEquals(v(10), set.lowerOrDefault(v(20), v(99)))
        assertEquals(v(30), set.higherOrDefault(v(20), v(99)))
        assertEquals(v(20), set.floorOrElse(v(20)) { v(99) })
        assertEquals(v(20), set.ceilingOrElse(v(20)) { v(99) })
        assertEquals(v(10), set.lowerOrElse(v(20)) { v(99) })
        assertEquals(v(30), set.higherOrElse(v(20)) { v(99) })
        assertTrue(set.hasFloor(v(10)) && set.hasCeiling(v(30)) && set.hasLower(v(11)) && set.hasHigher(v(29)))
    }

    @Test
    fun missingNeighbors() {
        val set = setOfInts(10, 20, 30)
        assertFalse(set.hasFloor(v(9)) || set.hasCeiling(v(31)) || set.hasLower(v(10)) || set.hasHigher(v(30)))
        assertFailsWith<NoSuchElementException> { set.floor(v(9)) }
        assertFailsWith<NoSuchElementException> { set.ceiling(v(31)) }
        assertFailsWith<NoSuchElementException> { set.lower(v(10)) }
        assertFailsWith<NoSuchElementException> { set.higher(v(30)) }
        assertEquals(v(99), set.floorOrDefault(v(9), v(99)))
        assertEquals(v(99), set.ceilingOrDefault(v(31), v(99)))
        assertEquals(v(99), set.lowerOrDefault(v(10), v(99)))
        assertEquals(v(99), set.higherOrDefault(v(30), v(99)))
        assertEquals(v(99), set.floorOrElse(v(9)) { v(99) })
        assertEquals(v(99), set.ceilingOrElse(v(31)) { v(99) })
        assertEquals(v(99), set.lowerOrElse(v(10)) { v(99) })
        assertEquals(v(99), set.higherOrElse(v(30)) { v(99) })
        assertFalse(KTypeTreeSet().hasFloor(v(1)) || KTypeTreeSet().hasCeiling(v(1)))
    }

    @Test
    fun orderStatistics() {
        val set = setOfInts(10, 20, 30)
        assertEquals(listOf(v(10), v(20), v(30)), List(3) { set.kth(it) })
        assertEquals(listOf(0, 0, 1, 1, 2, 3), listOf(9, 10, 11, 20, 21, 31).map { set.rank(v(it)) })
        for (index in listOf(-1, 3)) {
            assertEquals(IndexOutOfBoundsException::class, assertFailsWith<IndexOutOfBoundsException> { set.kth(index) }::class)
            assertEquals(IndexOutOfBoundsException::class, assertFailsWith<IndexOutOfBoundsException> { set.removeKth(index) }::class)
        }
        assertFailsWith<IndexOutOfBoundsException> { KTypeTreeSet().kth(0) }
        assertEquals(v(20), set.removeKth(1))
        assertEquals(v(30), set.removeKth(1))
        assertSet(set, 10)
        assertEquals(v(10), set.removeKth(0))
        assertSet(set)
        assertEquals(0, set.rank(v(50)))
    }

    private fun range(set: KTypeTreeSet, from: Int, to: Int, fromInclusive: Boolean, toInclusive: Boolean): List<KType> {
        val visited = ArrayList<KType>()
        set.forEachInRange(v(from), v(to), fromInclusive, toInclusive) { visited.add(it) }
        assertEquals(visited.size, set.countInRange(v(from), v(to), fromInclusive, toInclusive))
        return visited
    }

    @Test
    fun ranges() {
        val set = setOfInts(10, 20, 30, 40)
        assertEquals(listOf(v(20), v(30)), range(set, 20, 30, true, true))
        assertEquals(listOf(v(30)), range(set, 20, 30, false, true))
        assertEquals(listOf(v(20)), range(set, 20, 30, true, false))
        assertEquals(listOf(), range(set, 20, 30, false, false))
        assertEquals(listOf(v(20), v(30)), range(set, 11, 39, false, false))
        assertEquals(listOf(v(10), v(20), v(30), v(40)), range(set, 0, 99, true, true))
        assertEquals(listOf(), range(set, 41, 99, true, true))
        assertEquals(listOf(), range(set, 0, 9, true, true))
        assertEquals(listOf(v(20)), range(set, 20, 20, true, true))
        assertEquals(listOf(), range(set, 20, 20, false, false))
        assertEquals(listOf(), range(KTypeTreeSet(), 0, 9, true, true))
        // Both ends count by default.
        assertEquals(2, set.countInRange(v(20), v(30)))
        var visits = 0
        set.forEachInRange(v(20), v(30)) { visits++ }
        assertEquals(2, visits)
        assertFailsWith<IllegalArgumentException> { set.countInRange(v(2), v(1)) }
        assertFailsWith<IllegalArgumentException> { set.forEachInRange(v(2), v(1)) { } }
    }

    /** They must not share the stack that an iteration leaves for the next one. */
    @Test
    fun iterationsNest() {
        val set = setOfInts(0, 1, 2, 3, 4)
        val expected = (0..4).map { v(it) }
        repeat(2) {
            val outer = ArrayList<KType>()
            set.forEach { x ->
                outer.add(x)
                val inner = ArrayList<KType>()
                for (y in set) inner.add(y)
                assertEquals(expected, inner)
                assertEquals(listOf(v(1), v(2)), range(set, 1, 2, true, true))
            }
            assertEquals(expected, outer)
        }
    }

    /** The stack that an iteration leaves behind may be too small after the set grows. */
    @Test
    fun aStackFromASmallerSetIsNotReused() {
        val set = KTypeTreeSet(0)
        assertSet(set)
        for (i in 0 until 1000) set.add(v(i))
        assertEquals((0 until 1000).map { v(it) }, set.toKTypeArray().toList())
    }

    @Test
    fun anAbandonedIterationDoesNotDisturbTheNext() {
        val set = setOfInts(0, 1, 2, 3, 4)
        for (x in set) if (x == v(1)) break
        run { set.forEach { if (it == v(2)) return@run } }
        assertSet(set, 0, 1, 2, 3, 4)
        for (i in 5..300) set.add(v(i))
        assertEquals((0..300).map { v(it) }, set.toKTypeArray().toList())
    }

    //#if K_FLOATING
    @Test
    fun floatingElementsFollowCompareTo() {
        val set = ktypeTreeSetOf(0.0, KType.NaN)
        assertTrue(0.0 in set)
        assertFalse(-0.0 in set)
        assertTrue(KType.NaN in set)
        // Another bit pattern of NaN is the same element.
        assertFalse(set.add(KType.fromBits(0x7ff8000000000001L)))
        assertTrue(set.add(-0.0))
        assertEquals(3, set.size)
        assertContentEquals(ktypeArrayOf(-0.0, 0.0, KType.NaN), set.toKTypeArray())
        assertEquals(1, set.rank(0.0))
        assertEquals(2, set.rank(KType.POSITIVE_INFINITY))
        assertTrue(set.last().isNaN())
        assertEquals(0, set.lower(0.0).compareTo(-0.0))
        assertEquals(1, set.countInRange(-0.0, 0.0, false, true))
        assertFailsWith<IllegalArgumentException> { set.countInRange(0.0, -0.0) }
        assertTrue(set.remove(0.0))
        assertTrue(-0.0 in set)
    }
    //#endif
}
