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
class KTypeTreeMultisetTest {
    private fun v(i: Int): KType = i.toKType()

    private fun setOfInts(vararg values: Int): KTypeTreeMultiset {
        val set = KTypeTreeMultiset()
        values.forEach { set.add(v(it)) }
        return set
    }

    private fun assertSet(set: KTypeTreeMultiset, vararg expected: Int) {
        assertEquals(expected.map { v(it) }, set.toKTypeArray().toList())
        assertEquals(expected.size, set.size)
        assertEquals(expected.distinct().size, set.distinctSize)
        set.checkInvariants()
    }

    @Test
    fun constructorReservesRoomForThatManyElements() {
        for (n in listOf(0, 1, 2, 3, 8, 9, 100)) {
            val set = KTypeTreeMultiset(n)
            assertEquals(0, set.size)
            val keys = set.keys
            for (i in 1..n) set.add(v(i))
            assertTrue(keys === set.keys, "grew within $n")
            assertEquals(n, set.size)
        }
        assertEquals(DEFAULT_CAPACITY + 1, KTypeTreeMultiset().keys.size)
        assertFailsWith<IllegalArgumentException> { KTypeTreeMultiset(-1) }
        assertFailsWith<IllegalArgumentException> { KTypeTreeMultiset(Int.MAX_VALUE) }
    }

    @Test
    fun factories() {
        assertSet(ktypeTreeMultisetOf(v(2), v(1), v(2)), 1, 2, 2)
        assertSet(ktypeTreeMultisetOf())
        assertSet(KTypeArray(4) { v(it % 3) }.toKTypeTreeMultiset(), 0, 0, 1, 2)
        assertSet(listOf(v(3), v(0), v(3)).toKTypeTreeMultiset(), 0, 3, 3)
    }

    //#if K_HAS_RANGE
    @Test
    fun fromProgression() {
        assertSet((v(1)..v(3)).toKTypeTreeMultiset(), 1, 2, 3)
        assertSet((v(1)..v(5) step 2).toKTypeTreeMultiset(), 1, 3, 5)
        assertSet((v(3) downTo v(1)).toKTypeTreeMultiset(), 1, 2, 3)
        assertSet((v(3)..v(1)).toKTypeTreeMultiset())
        assertSet((v(1) downTo v(3)).toKTypeTreeMultiset())
        assertSet((v(7)..v(7)).toKTypeTreeMultiset(), 7)
        assertSet((v(7) downTo v(7)).toKTypeTreeMultiset(), 7)
        val set = setOfInts(1)
        set.addAll(v(1)..v(2))
        set.addAll(v(2) downTo v(1))
        assertSet(set, 1, 1, 1, 2, 2)
    }
    //#endif

    @Test
    fun copiesAreCounted() {
        for (x in listOf(0, 5)) {
            val set = KTypeTreeMultiset()
            assertFalse(v(x) in set)
            assertEquals(0, set.count(v(x)))
            assertFalse(set.removeOne(v(x)))
            assertEquals(0, set.removeAll(v(x)))
            set.add(v(x))
            set.add(v(x), 3)
            assertTrue(v(x) in set)
            assertEquals(listOf(4, 4, 1), listOf(set.count(v(x)), set.size, set.distinctSize))
            assertTrue(set.removeOne(v(x)))
            assertEquals(listOf(3, 3, 1), listOf(set.count(v(x)), set.size, set.distinctSize))
            assertEquals(3, set.removeAll(v(x)))
            assertEquals(listOf(0, 0, 0), listOf(set.count(v(x)), set.size, set.distinctSize))
            set.add(v(x))
            assertTrue(set.removeOne(v(x)))
            assertFalse(set.removeOne(v(x)))
            assertTrue(set.isEmpty())
            assertFalse(set.isNotEmpty())
        }
    }

    @Test
    fun addingNoCopiesOrTooMany() {
        val set = setOfInts(1)
        set.add(v(1), 0)
        set.add(v(2), 0)
        assertSet(set, 1)
        assertEquals(1, set.distinctSize)
        assertFailsWith<IllegalArgumentException> { set.add(v(1), -1) }
        assertFailsWith<IllegalStateException> { set.add(v(2), Int.MAX_VALUE) }
        assertSet(set, 1)
        set.add(v(2), Int.MAX_VALUE - 1)
        assertEquals(Int.MAX_VALUE, set.size)
        assertEquals(v(2), set.kth(Int.MAX_VALUE - 1))
        assertEquals(Int.MAX_VALUE - 1, set.countInRange(v(2), v(3)))
        assertFailsWith<IllegalStateException> { set.add(v(1)) }
        assertFailsWith<IllegalStateException> { set.add(v(3)) }
        // Checked before anything is added, not on the way.
        assertFailsWith<IllegalStateException> { set.addAll(setOfInts(0)) }
        assertFailsWith<IllegalStateException> { set.addAll(set) }
        assertEquals(Int.MAX_VALUE, set.size)
        assertEquals(2, set.distinctSize)
        assertEquals(Int.MAX_VALUE - 1, set.removeAll(v(2)))
        val almostFull = KTypeTreeMultiset()
        almostFull.add(v(5), Int.MAX_VALUE - 1)
        assertFailsWith<IllegalStateException> { almostFull.addAll(setOfInts(1, 2)) }
        assertEquals(1, almostFull.distinctSize)
        almostFull.addAll(setOfInts(1))
        assertEquals(Int.MAX_VALUE, almostFull.size)
        assertSet(set, 1)
    }

    /** The next element takes the place of a removed one, and must bring its own number of copies. */
    @Test
    fun removingAnInnerElementKeepsTheOtherCounts() {
        for (removed in 0 until 20) {
            val set = KTypeTreeMultiset()
            for (i in 0 until 20) set.add(v(i), i + 1)
            assertEquals(removed + 1, set.removeAll(v(removed)))
            for (i in 0 until 20) assertEquals(if (i == removed) 0 else i + 1, set.count(v(i)))
            assertEquals(210 - removed - 1, set.size)
            set.checkInvariants()
        }
    }

    @Test
    fun bulkOperations() {
        val set = setOfInts(0, 1)
        set.addAll(KTypeArray(3) { v(it) })
        set.addAll(setOfInts(2, 2, 3))
        set.addAll(listOf(v(3), v(4)))
        assertSet(set, 0, 0, 1, 1, 2, 2, 2, 3, 3, 4)
        assertFalse(set.removeIf { it == v(9) })
        val asked = ArrayList<KType>()
        assertTrue(set.removeIf { asked.add(it); it == v(2) || it == v(4) })
        assertEquals((0..4).map { v(it) }, asked)
        assertSet(set, 0, 0, 1, 1, 3, 3)
    }

    @Test
    fun operationsOnItself() {
        val set = setOfInts(0, 1, 1)
        set.addAll(set)
        assertSet(set, 0, 0, 1, 1, 1, 1)
        set += set
        assertEquals(12, set.size)
        assertEquals(24, (set + set).size)
        assertEquals(12, set.size)
    }

    @Test
    fun operatorsReturnNewMultisets() {
        val a = setOfInts(0, 1, 1)
        val b = setOfInts(1, 3)
        assertSet(a + v(1), 0, 1, 1, 1)
        assertSet(a - v(1), 0, 1)
        assertSet(a - v(9), 0, 1, 1)
        assertSet(a + b, 0, 1, 1, 1, 3)
        assertSet(a, 0, 1, 1)
        assertSet(b, 1, 3)
    }

    @Test
    fun assignmentOperatorsChangeInPlace() {
        val set = setOfInts(1)
        set += v(1)
        set += setOfInts(1, 4)
        set -= v(1)
        set -= v(4)
        set -= v(5)
        assertSet(set, 1, 1)
    }

    @Test
    fun copyIsIndependent() {
        val set = setOfInts(0, 1)
        val copy = set.copy()
        copy.removeOne(v(0))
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
        val reserved = KTypeTreeMultiset(0)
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
        val set = KTypeTreeMultiset(50)
        val keys = set.keys
        for (round in 0 until 5) {
            for (i in 0 until 50) set.add(v(i), 2)
            for (i in 0 until 50) assertEquals(2, set.removeAll(v((i * 7 + round) % 50)))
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
        val set = KTypeTreeMultiset(10)
        for (i in 0 until 10) set.add(v(i))
        for (i in 0 until 5) set.removeOne(v(i))
        val copy = set.copy()
        val keys = copy.keys
        for (i in 0 until 5) copy.add(v(i))
        assertTrue(keys === copy.keys)
        assertSet(copy, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9)
    }

    @Test
    fun iterationVisitsEveryElementOnce() {
        for (values in listOf(intArrayOf(), intArrayOf(0), intArrayOf(7), intArrayOf(7, 7), intArrayOf(0, 0, 0, 1, 2, 2), intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9))) {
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
        val iterator = KTypeTreeMultiset().iterator()
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException> { iterator.next() }
    }

    @Test
    fun iterationDetectsChanges() {
        val changes = listOf<(KTypeTreeMultiset) -> Unit>(
            { it.add(v(9)) },
            { it.add(v(1)) },
            { it.removeOne(v(1)) },
            { it.removeAll(v(0)) },
            { it.addAll(KTypeArray(1) { v(9) }) },
            { it.addAll(it) },
            { it.pollFirst() },
            { it.pollLast() },
            { it.removeKth(1) },
            { it.clear() },
        )
        for (change in changes) {
            // On the first visit, between copies, and on the last visit, where a loop could otherwise end without noticing.
            for (changeAt in listOf(1, 2, 4)) {
                for (loop in 0 until 4) {
                    val set = setOfInts(0, 1, 1, 2)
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
                            else -> set.forEachInRange(v(0), v(2), action)
                        }
                    }
                    assertEquals(changeAt, visits)
                }
            }
        }
    }

    @Test
    fun iterationOverDistinctElementsDetectsChanges() {
        for (changeAt in listOf(1, 3)) {
            for (loop in 0 until 2) {
                val set = setOfInts(0, 1, 1, 2)
                var visits = 0
                val action = { _: KType ->
                    visits++
                    if (visits == changeAt) set.add(v(1))
                }
                assertFailsWith<ConcurrentModificationException> {
                    if (loop == 0) set.forEachDistinct { x, _ -> action(x) } else set.removeIf { action(it); false }
                }
                assertEquals(changeAt, visits)
            }
        }
    }

    @Test
    fun distinctElements() {
        val set = setOfInts(5, 3, 5, 9, 5)
        val visited = ArrayList<Pair<KType, Int>>()
        set.forEachDistinct { x, copies -> visited.add(x to copies) }
        assertEquals(listOf(v(3) to 1, v(5) to 3, v(9) to 1), visited)
        assertEquals(listOf(v(3), v(5), v(9)), set.toDistinctKTypeArray().toList())
        assertEquals(0, KTypeTreeMultiset().toDistinctKTypeArray().size)
    }

    @Test
    fun operationsWithoutEffectDoNotStopIteration() {
        val set = setOfInts(0, 1, 2)
        var visits = 0
        set.forEach {
            set.add(v(0), 0)
            set.removeOne(v(9))
            set.removeAll(v(9))
            set.addAll(KTypeTreeMultiset())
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
        assertNotEquals(a, setOfInts(0, 1))
        assertNotEquals(a, setOfInts(0, 1, 3))
        assertNotEquals(a, setOfInts(1, 2, 3))
        assertFalse(a.equals(null))
        assertFalse(a.equals(a.toList()))
        // The same size and distinct elements, but other counts.
        assertNotEquals(setOfInts(0, 0, 1), setOfInts(0, 1, 1))
        assertNotEquals(setOfInts(0, 0, 1).hashCode(), setOfInts(0, 1, 1).hashCode())
        assertNotEquals(setOfInts(0, 0, 1), setOfInts(0, 1, 2))
        assertEquals(KTypeTreeMultiset(), KTypeTreeMultiset(50))
        assertEquals(0, KTypeTreeMultiset().hashCode())
    }

    @Test
    fun text() {
        assertEquals("[]", KTypeTreeMultiset().toString())
        assertEquals("[${v(7)}]", setOfInts(7).toString())
        val set = setOfInts(0, 1, 1)
        val values = set.toKTypeArray().toList()
        assertEquals(values.toString(), set.toString())
        assertEquals("<" + values.joinToString("-") + ">", set.joinToString("-", "<", ">"))
    }

    @Test
    fun conversionsAreCopies() {
        val set = setOfInts(1, 0, 1)
        val standard = set.toMutableList()
        standard.add(v(2))
        assertSet(set, 0, 1, 1)
        assertEquals(listOf(v(0), v(1), v(1)), set.toList())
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

    /** The `poll` functions take one copy at a time. */
    @Test
    fun endsWithCopies() {
        val set = setOfInts(1, 1, 2, 2, 2)
        assertEquals(v(1), set.pollFirst())
        assertEquals(v(2), set.pollLast())
        assertSet(set, 1, 2, 2)
        assertEquals(listOf(v(1), v(2), v(2)), List(3) { set.pollFirst() })
        assertSet(set)
    }

    @Test
    fun endsOfAnEmptySet() {
        val set = KTypeTreeMultiset()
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
        assertFalse(KTypeTreeMultiset().hasFloor(v(1)) || KTypeTreeMultiset().hasCeiling(v(1)))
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
        assertFailsWith<IndexOutOfBoundsException> { KTypeTreeMultiset().kth(0) }
        assertEquals(v(20), set.removeKth(1))
        assertEquals(v(30), set.removeKth(1))
        assertSet(set, 10)
        assertEquals(v(10), set.removeKth(0))
        assertSet(set)
        assertEquals(0, set.rank(v(50)))
    }

    @Test
    fun orderStatisticsCountEveryCopy() {
        val set = setOfInts(10, 20, 20, 20, 30)
        assertEquals(listOf(v(10), v(20), v(20), v(20), v(30)), List(5) { set.kth(it) })
        assertEquals(listOf(0, 1, 4, 4, 5), listOf(10, 20, 21, 30, 31).map { set.rank(v(it)) })
        assertEquals(listOf(v(20), v(20), v(20)), range(set, 20, 20, true, true))
        assertEquals(listOf(), range(set, 20, 20, false, false))
        assertEquals(listOf(v(20), v(20), v(20)), range(set, 10, 30, false, false))
        assertEquals(v(20), set.removeKth(3))
        assertSet(set, 10, 20, 20, 30)
        assertEquals(v(20), set.removeKth(1))
        assertEquals(v(20), set.removeKth(1))
        assertSet(set, 10, 30)
    }

    private fun range(set: KTypeTreeMultiset, from: Int, to: Int, fromInclusive: Boolean, toInclusive: Boolean): List<KType> {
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
        assertEquals(listOf(), range(KTypeTreeMultiset(), 0, 9, true, true))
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
        val set = KTypeTreeMultiset(0)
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
        val set = ktypeTreeMultisetOf(0.0, KType.NaN)
        assertTrue(0.0 in set)
        assertFalse(-0.0 in set)
        assertTrue(KType.NaN in set)
        // Another bit pattern of NaN is the same element.
        set.add(KType.fromBits(0x7ff8000000000001L))
        assertEquals(2, set.count(KType.NaN))
        val sameNaN = ktypeTreeMultisetOf(KType.fromBits(0x7ff8000000000001L))
        assertEquals(ktypeTreeMultisetOf(KType.NaN), sameNaN)
        assertEquals(ktypeTreeMultisetOf(KType.NaN).hashCode(), sameNaN.hashCode())
        assertTrue(set.removeOne(KType.NaN))
        set.add(-0.0)
        assertEquals(3, set.size)
        assertContentEquals(ktypeArrayOf(-0.0, 0.0, KType.NaN), set.toKTypeArray())
        assertEquals(1, set.rank(0.0))
        assertEquals(2, set.rank(KType.POSITIVE_INFINITY))
        assertTrue(set.last().isNaN())
        assertEquals(0, set.lower(0.0).compareTo(-0.0))
        assertEquals(1, set.countInRange(-0.0, 0.0, false, true))
        assertFailsWith<IllegalArgumentException> { set.countInRange(0.0, -0.0) }
        assertTrue(set.removeOne(0.0))
        assertTrue(-0.0 in set)
    }
    //#endif
}
