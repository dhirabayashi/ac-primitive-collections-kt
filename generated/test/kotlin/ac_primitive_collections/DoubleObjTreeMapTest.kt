// SPDX-License-Identifier: CC0-1.0
// Generated from test-templates/KTypeVTypeTreeMapTest.kt. Do not edit; run ./gradlew generateSources.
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
class DoubleObjTreeMapTest {
    private fun v(i: Int): Double = i.toDouble()
    private fun w(i: Int): Int = i.toInt()

    private fun of(vararg entries: Pair<Double, Int>): DoubleObjTreeMap<Int> {
        val map = DoubleObjTreeMap<Int>()
        for ((key, value) in entries) map[key] = value
        return map
    }

    /** Maps each of [keys] to ten times itself. */
    private fun ofKeys(vararg keys: Int): DoubleObjTreeMap<Int> {
        val map = DoubleObjTreeMap<Int>()
        for (key in keys) map[v(key)] = w(key * 10)
        return map
    }

    /** Reads the map through [DoubleObjTreeMap<Int>.forEach] only, in its order. */
    private fun entries(map: DoubleObjTreeMap<Int>): List<Pair<Double, Int>> {
        val result = ArrayList<Pair<Double, Int>>()
        map.forEach { key, value -> result += key to value }
        return result
    }

    /** [expected] must be in ascending order of the keys. */
    private fun assertMap(map: DoubleObjTreeMap<Int>, vararg expected: Pair<Double, Int>) {
        assertEquals(expected.toList(), entries(map))
        assertEquals(expected.size, map.size)
        map.checkInvariants()
    }

    @Test
    fun constructorReservesRoomForThatManyEntries() {
        for (n in listOf(0, 1, 2, 3, 8, 9, 100)) {
            val map = DoubleObjTreeMap<Int>(n)
            assertEquals(0, map.size)
            val keys = map.keys
            val values = map.values
            for (i in 1..n) map[v(i)] = w(i)
            assertTrue(keys === map.keys && values === map.values, "grew within $n")
            assertEquals(keys.size, values.size)
            assertEquals(n, map.size)
        }
        assertEquals(DEFAULT_CAPACITY + 1, DoubleObjTreeMap<Int>().keys.size)
        assertFailsWith<IllegalArgumentException> { DoubleObjTreeMap<Int>(-1) }
        assertFailsWith<IllegalArgumentException> { DoubleObjTreeMap<Int>(Int.MAX_VALUE) }
    }

    @Test
    fun getSetAndContains() {
        for (key in listOf(0.0, v(5))) {
            val map = DoubleObjTreeMap<Int>()
            assertEquals(null, map[key])
            assertFalse(key in map)
            assertFalse(map.containsKey(key))
            assertFalse(map.containsValue(w(7)))
            assertTrue(map.isEmpty())
            assertFalse(map.isNotEmpty())
            map[key] = w(7)
            assertEquals(w(7), map[key])
            assertTrue(key in map)
            assertTrue(map.containsKey(key))
            assertTrue(map.containsValue(w(7)))
            assertFalse(map.containsValue(w(8)))
            assertTrue(map.isNotEmpty())
            assertEquals(1, map.size)
            map[key] = w(8)
            assertEquals(w(8), map[key])
            assertEquals(1, map.size)
            assertMap(map, key to w(8))
        }
    }

    @Test
    fun readingAMissingKeyAddsNothing() {
        val map = of(v(1) to w(2))
        assertEquals(null, map[v(3)])
        assertEquals(null, map[0.0])
        assertMap(map, v(1) to w(2))
    }

    @Test
    fun defaults() {
        for (key in listOf(0.0, v(5))) {
            val map = DoubleObjTreeMap<Int>()
            assertEquals(w(9), map.getOrDefault(key, w(9)))
            assertEquals(w(9), map.getOrElse(key) { w(9) })
            assertTrue(map.isEmpty())
            assertEquals(w(3), map.getOrPut(key) { w(3) })
            assertEquals(w(3), map.getOrPut(key) { error("not called") })
            assertEquals(w(3), map.getOrDefault(key, w(9)))
            assertEquals(w(3), map.getOrElse(key) { error("not called") })
            assertMap(map, key to w(3))
        }
    }

    @Test
    fun conditionalPuts() {
        for (key in listOf(0.0, v(5))) {
            val map = DoubleObjTreeMap<Int>()
            assertFalse(map.replace(key, w(1)))
            assertTrue(map.isEmpty())
            assertTrue(map.putIfAbsent(key, w(2)))
            assertFalse(map.putIfAbsent(key, w(3)))
            assertEquals(w(2), map[key])
            assertTrue(map.replace(key, w(4)))
            assertMap(map, key to w(4))
        }
    }


    @Test
    fun mergeAndUpdate() {
        for (key in listOf(0.0, v(5))) {
            val map = DoubleObjTreeMap<Int>()
            assertEquals(w(2), map.merge(key, w(2)) { _, _ -> error("not called") })
            assertEquals(w(23), map.merge(key, w(3)) { old, value -> w(old.toInt() * 10 + value.toInt()) })
            assertMap(map, key to w(23))
            val seen = ArrayList<Int?>()
            assertEquals(w(1), map.update(v(6)) { seen += it; w(1) })
            assertEquals(w(24), map.update(key) { seen += it; w(it!!.toInt() + 1) })
            assertEquals(listOf<Int?>(null, w(23)), seen)
            assertMap(map, key to w(24), v(6) to w(1))
        }
    }

    @Test
    fun removeReportsChanges() {
        for (key in listOf(0.0, v(5))) {
            val map = of(key to w(1), v(6) to w(2))
            assertFalse(map.remove(v(9)))
            assertEquals(w(8), map.removeOrDefault(v(9), w(8)))
            assertTrue(map.remove(key))
            assertFalse(map.remove(key))
            assertFalse(key in map)
            assertEquals(w(2), map.removeOrDefault(v(6), w(8)))
            assertEquals(w(8), map.removeOrDefault(v(6), w(8)))
            assertTrue(map.isEmpty())
        }
    }

    @Test
    fun removeIfVisitsEachEntryWithItsValue() {
        val map = of(0.0 to w(0), v(1) to w(10), v(2) to w(20), v(3) to w(30))
        val seen = ArrayList<Pair<Double, Int>>()
        assertFalse(map.removeIf { key, value -> seen += key to value; false })
        assertEquals(entries(map), seen)
        assertTrue(map.removeIf { key, value -> key == 0.0 || value == w(20) })
        assertMap(map, v(1) to w(10), v(3) to w(30))
        assertTrue(map.removeIf { _, _ -> true })
        assertMap(map)
        assertFalse(map.removeIf { _, _ -> true })
    }

    @Test
    fun nodes() {
        val map = ofKeys(10, 20, 30)
        for (key in listOf(10, 20, 30)) {
            val node = map.findNode(v(key))
            assertEquals(v(key), map.keyAt(node))
            assertEquals(w(key * 10), map.valueAt(node))
            map.setValueAt(node, w(key + 1))
            assertEquals(w(key + 1), map[v(key)])
        }
        assertEquals(0, map.findNode(v(15)))
        assertEquals(map.findNode(v(10)), map.firstNode())
        assertEquals(map.findNode(v(30)), map.lastNode())
        assertEquals(map.findNode(v(20)), map.kthNode(1))
        assertEquals(map.findNode(v(20)), map.floorNode(v(29)))
        assertEquals(map.findNode(v(20)), map.ceilingNode(v(11)))
        assertEquals(map.findNode(v(10)), map.lowerNode(v(20)))
        assertEquals(map.findNode(v(30)), map.higherNode(v(20)))
        assertEquals(listOf(0, 0, 0, 0), listOf(map.floorNode(v(9)), map.ceilingNode(v(31)), map.lowerNode(v(10)), map.higherNode(v(30))))
        assertEquals(listOf(0, 0), listOf(DoubleObjTreeMap<Int>().firstNode(), DoubleObjTreeMap<Int>().lastNode()))
    }

    /** Node 0 stands for no node. Reading it must not look like an entry with the key and the value 0. */
    @Test
    fun theMissingNodeHasNoKeyOrValue() {
        val map = ofKeys(0, 1)
        assertFailsWith<NoSuchElementException> { map.keyAt(0) }
        assertFailsWith<NoSuchElementException> { map.valueAt(0) }
        assertFailsWith<NoSuchElementException> { map.setValueAt(0, w(1)) }
        assertMap(map, v(0) to w(0), v(1) to w(10))
    }

    /** As the documentation of the nodes says. Growing moves the arrays, but not the entries in them. */
    @Test
    fun nodesStayValidWhileKeysAreAdded() {
        val map = DoubleObjTreeMap<Int>(0)
        map[v(50)] = w(5)
        val node = map.findNode(v(50))
        for (i in 0 until 100) if (i != 50) map[v(i)] = w(1)
        assertEquals(v(50), map.keyAt(node))
        assertEquals(w(5), map.valueAt(node))
    }

    @Test
    fun arraysAreInAscendingOrderOfTheKeys() {
        val map = ofKeys(3, 1, 2)
        assertContentEquals(listOf(v(1), v(2), v(3)), map.keysToArray().toList())
        assertEquals(0, DoubleObjTreeMap<Int>().keysToArray().size)
    }

    /** `V` may be nullable, as in `IntObjHashMap<String?>`. The tests use `V = Int`, so null comes in through an unchecked cast. */
    @Suppress("UNCHECKED_CAST")
    private fun <T> unchecked(x: Any?): T = x as T

    @Test
    fun nullValuesAreEntriesToo() {
        val map = of(v(1) to w(1))
        map[v(2)] = unchecked(null)
        assertEquals(2, map.size)
        assertTrue(v(2) in map)
        assertEquals(null, map[v(2)])
        assertTrue(map.containsValue(unchecked(null)))
        assertEquals((v(1).hashCode() xor w(1).hashCode()) + (v(2).hashCode() xor 0), map.hashCode())
        assertEquals(map, map.copy())
        assertNotEquals(map, of(v(1) to w(1), v(2) to w(0)))
        assertTrue("${v(2)}=null" in map.toString())
    }

    @Test
    fun getOrPutReplacesNullLikeMutableMap() {
        val map = of(v(1) to w(1))
        val model = mutableMapOf<Double, Any?>(v(1) to w(1))
        for (key in listOf(0.0, v(2))) {
            map[key] = unchecked(null)
            model[key] = null
            assertEquals(model.getOrPut(key) { w(3) }, map.getOrPut(key) { w(3) })
            assertEquals(w(3), map[key])
            assertEquals(w(3), map.getOrPut(key) { error("not called") })
        }
        assertEquals(3, map.size)
        map[v(4)] = unchecked(null)
        val sizeBefore = map.size
        assertFailsWith<ConcurrentModificationException> { map.getOrPut(v(4)) { map[v(5)] = w(5); w(4) } }
        assertEquals(sizeBefore + 1, map.size)
        assertEquals(null, map[v(4)])
    }

    @Test
    fun removedValuesAreNotKept() {
        val map = DoubleObjTreeMap<Int>(0)
        for (i in 0..50) map[v(i)] = w(i)
        for (i in 1..50 step 2) map.remove(v(i))
        map.removeOrDefault(v(4), w(0))
        map.removeFirst()
        map.removeLast()
        map.removeKth(3)
        map.removeIf { key, _ -> key == v(6) }
        assertEquals(map.size, map.values.count { it != null })
        map.clear()
        assertTrue(map.values.all { it == null })
    }

    @Test
    fun bulkOperationsAndOperators() {
        val a = of(0.0 to w(0), v(1) to w(1), v(2) to w(2))
        val b = of(v(2) to w(20), v(3) to w(30))
        assertMap(a + b, 0.0 to w(0), v(1) to w(1), v(2) to w(20), v(3) to w(30))
        assertMap(b + a, 0.0 to w(0), v(1) to w(1), v(2) to w(2), v(3) to w(30))
        assertMap(a - v(1), 0.0 to w(0), v(2) to w(2))
        assertMap(a - 0.0, v(1) to w(1), v(2) to w(2))
        assertMap(a - v(9), 0.0 to w(0), v(1) to w(1), v(2) to w(2))
        assertMap(a, 0.0 to w(0), v(1) to w(1), v(2) to w(2))
        assertMap(b, v(2) to w(20), v(3) to w(30))
        a += b
        assertMap(a, 0.0 to w(0), v(1) to w(1), v(2) to w(20), v(3) to w(30))
        a -= v(3)
        a -= 0.0
        assertMap(a, v(1) to w(1), v(2) to w(20))
        a.putAll(a)
        assertMap(a, v(1) to w(1), v(2) to w(20))
        a.putAll(DoubleObjTreeMap<Int>())
        assertMap(a, v(1) to w(1), v(2) to w(20))
    }

    @Test
    fun copyIsIndependent() {
        val map = of(0.0 to w(1), v(2) to w(3))
        val copy = map.copy()
        copy.remove(0.0)
        copy[v(2)] = w(4)
        copy[v(5)] = w(6)
        assertMap(map, 0.0 to w(1), v(2) to w(3))
        assertMap(copy, v(2) to w(4), v(5) to w(6))
        assertEquals(map.keys.size, map.copy().keys.size)
    }

    @Test
    fun capacityControl() {
        val map = ofKeys(0, 1, 2)
        val before = map.keys
        map.ensureCapacity(before.size - 1)
        assertTrue(before === map.keys)
        map.ensureCapacity(before.size)
        assertTrue(map.keys.size > before.size)
        assertEquals(map.keys.size, map.values.size)
        assertMap(map, v(0) to w(0), v(1) to w(10), v(2) to w(20))
        assertFailsWith<IllegalStateException> { map.ensureCapacity(Int.MAX_VALUE) }
        val reserved = DoubleObjTreeMap<Int>(0)
        reserved.ensureCapacity(100)
        assertEquals(101, reserved.keys.size)
        val keys = map.keys
        map.clear()
        assertTrue(keys === map.keys)
        assertMap(map)
        assertFalse(v(0) in map)
        assertEquals(null, map[v(1)])
        map[v(1)] = w(5)
        assertMap(map, v(1) to w(5))
    }

    /** Removed nodes and the nodes from before `clear` serve again, so the arrays do not grow. */
    @Test
    fun nodesAreReused() {
        val map = DoubleObjTreeMap<Int>(50)
        val keys = map.keys
        for (round in 0 until 5) {
            for (i in 0 until 50) assertTrue(map.putIfAbsent(v(i), w(i + round)))
            for (i in 0 until 50) assertEquals(w(i + round), map[v(i)])
            for (i in 0 until 50) assertTrue(map.remove(v((i * 7 + round) % 50)))
            assertTrue(map.isEmpty())
            for (i in 0 until 50) map[v(i)] = w(i)
            map.clear()
        }
        for (i in 0 until 50) map[v(i)] = w(i)
        assertTrue(keys === map.keys)
        map.checkInvariants()
    }

    @Test
    fun aCopyReusesRemovedNodesToo() {
        val map = DoubleObjTreeMap<Int>(10)
        for (i in 0 until 10) map[v(i)] = w(i)
        for (i in 0 until 5) map.remove(v(i))
        val copy = map.copy()
        val keys = copy.keys
        for (i in 0 until 5) copy[v(i)] = w(i)
        assertTrue(keys === copy.keys)
        assertMap(copy, *Array(10) { v(it) to w(it) })
    }

    @Test
    fun everyWayToVisitIsInOrder() {
        for (count in listOf(0, 1, 10)) {
            val map = ofKeys(*IntArray(count) { count - 1 - it })
            val expected = List(count) { v(it) to w(it * 10) }
            assertEquals(expected, entries(map))
            val iterated = ArrayList<Pair<Double, Int>>()
            for ((key, value) in map) iterated += key to value
            assertEquals(expected, iterated)
            val cursors = ArrayList<Pair<Double, Int>>()
            for (entry in map) cursors += entry.key to entry.value
            assertEquals(expected, cursors)
            val keys = ArrayList<Double>()
            map.forEachKey { keys += it }
            assertEquals(expected.map { it.first }, keys)
            val values = ArrayList<Int>()
            map.forEachValue { values += it }
            assertEquals(expected.map { it.second }, values)
            val descending = ArrayList<Pair<Double, Int>>()
            map.forEachDescending { key, value -> descending += key to value }
            assertEquals(expected.reversed(), descending)
        }
        val iterator = DoubleObjTreeMap<Int>().iterator()
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException> { iterator.next() }
        // Before the first step there is no entry to read.
        assertFailsWith<NoSuchElementException> { ofKeys(1).iterator().key }
        assertFailsWith<NoSuchElementException> { ofKeys(1).iterator().value }
    }

    @Test
    fun visitsDetectAddedAndRemovedKeys() {
        val changes = listOf<(DoubleObjTreeMap<Int>) -> Unit>(
            { it[v(9)] = w(1) },
            { it.putIfAbsent(v(9), w(1)) },
            { it.getOrPut(v(9)) { w(1) } },
            { it.merge(v(9), w(1)) { old, _ -> old } },
            { it.update(v(9)) { w(1) } },
            { it.remove(v(1)) },
            { it.remove(0.0) },
            { it.removeOrDefault(v(1), w(0)) },
            { it -= v(1) },
            { it.removeIf { _, _ -> true } },
            { it.putAll(of(v(9) to w(1))) },
            { it += of(v(9) to w(1)) },
            { it.removeFirst() },
            { it.removeLast() },
            { it.removeKth(1) },
            { it.clear() },
        )
        for (change in changes) {
            // On the first visit and on the last, where a loop could otherwise end without noticing.
            for (changeAt in listOf(1, 3)) {
                for (loop in 0 until 7) {
                    val map = of(0.0 to w(0), v(1) to w(1), v(2) to w(2))
                    var visits = 0
                    val visit = {
                        visits++
                        if (visits == changeAt) change(map)
                    }
                    assertFailsWith<ConcurrentModificationException> {
                        when (loop) {
                            0 -> map.forEach { _, _ -> visit() }
                            1 -> map.forEachKey { visit() }
                            2 -> map.forEachValue { visit() }
                            3 -> for (entry in map) visit()
                            4 -> map.forEachDescending { _, _ -> visit() }
                            5 -> map.forEachInRange(v(0), v(2)) { _, _ -> visit() }
                            else -> map.removeIf { _, _ -> visit(); false }
                        }
                    }
                    assertEquals(changeAt, visits)
                }
            }
        }
    }

    @Test
    fun changingValuesDoesNotStopVisits() {
        val map = of(0.0 to w(0), v(1) to w(1), v(2) to w(2))
        var visits = 0
        map.forEach { key, value ->
            map[key] = w(value.toInt() + 10)
            map.replace(v(1), map[v(1)]!!)
            map.putIfAbsent(v(2), w(0))
            map.getOrPut(v(2)) { w(0) }
            map.remove(v(9))
            map.putAll(of(v(1) to map[v(1)]!!))
            map.ensureCapacity(1000)
            visits++
        }
        for ((key, _) in map) map.setValueAt(map.findNode(key), w(map[key]!!.toInt() + 100))
        assertEquals(3, visits)
        assertMap(map, 0.0 to w(110), v(1) to w(111), v(2) to w(112))
    }

    @Test
    fun lambdasThatAddOrRemoveKeysFail() {
        val map = of(v(1) to w(1))
        assertFailsWith<ConcurrentModificationException> { map.getOrPut(v(2)) { map[v(3)] = w(3); w(2) } }
        assertFailsWith<ConcurrentModificationException> { map.merge(v(1), w(2)) { old, _ -> map.remove(v(3)); old } }
        assertFailsWith<ConcurrentModificationException> { map.update(v(4)) { map.remove(v(1)); w(4) } }
        assertMap(map)
        // Changing only values is fine.
        map[v(1)] = w(1)
        assertEquals(w(2), map.getOrPut(v(2)) { map[v(1)] = w(5); w(2) })
        assertEquals(w(6), map.merge(v(1), w(6)) { _, value -> map[v(2)] = w(7); value })
        assertEquals(w(8), map.update(v(2)) { map[v(1)] = w(9); w(8) })
        assertMap(map, v(1) to w(9), v(2) to w(8))
    }

    @Test
    fun equalityIgnoresShapeAndCapacity() {
        val a = of(0.0 to w(0), v(1) to w(1), v(2) to w(2))
        val b = of(v(2) to w(2), v(1) to w(1), 0.0 to w(0))
        b.ensureCapacity(100)
        assertEquals(a, a)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(entries(a).toMap().hashCode(), a.hashCode())
        assertNotEquals(a, of(0.0 to w(0), v(1) to w(1)))
        assertNotEquals(a, of(0.0 to w(0), v(1) to w(1), v(3) to w(2)))
        assertNotEquals(a, of(0.0 to w(0), v(1) to w(1), v(2) to w(3)))
        assertFalse(a.equals(null))
        assertFalse(a.equals(entries(a).toMap()))
        assertEquals(DoubleObjTreeMap<Int>(), DoubleObjTreeMap<Int>(50))
        assertEquals(0, DoubleObjTreeMap<Int>().hashCode())
    }

    @Test
    fun text() {
        assertEquals("{}", DoubleObjTreeMap<Int>().toString())
        assertEquals("{${v(7)}=${w(8)}}", of(v(7) to w(8)).toString())
        assertEquals("{${v(1)}=${w(10)}, ${v(2)}=${w(20)}, ${v(3)}=${w(30)}}", ofKeys(2, 3, 1).toString())
    }

    @Test
    fun conversionsAreCopies() {
        val map = of(0.0 to w(0), v(1) to w(1))
        val standard = map.toMutableMap()
        standard[v(2)] = w(2)
        assertMap(map, 0.0 to w(0), v(1) to w(1))
        assertEquals(mapOf<Double, Int>(0.0 to w(0), v(1) to w(1)), map.toMap())
        assertEquals(listOf(v(1), v(2), v(3)), ofKeys(3, 1, 2).toMap().keys.toList())
        val back = mapOf<Double, Int>(0.0 to w(5), v(3) to w(6)).toDoubleObjTreeMap()
        assertMap(back, 0.0 to w(5), v(3) to w(6))
        back.putAll(mapOf<Double, Int>(v(3) to w(7), v(4) to w(8)))
        assertMap(back, 0.0 to w(5), v(3) to w(7), v(4) to w(8))
    }

    @Test
    fun ends() {
        val map = ofKeys(5, 1, 3, 7)
        assertEquals(v(1), map.firstKey())
        assertEquals(v(7), map.lastKey())
        assertEquals(w(10), map.firstValue())
        assertEquals(w(70), map.lastValue())
        assertEquals(v(1), map.firstKeyOrDefault(v(9)))
        assertEquals(v(7), map.lastKeyOrDefault(v(9)))
        assertEquals(v(1), map.firstKeyOrElse { v(9) })
        assertEquals(v(7), map.lastKeyOrElse { v(9) })
        map.removeFirst()
        assertMap(map, v(3) to w(30), v(5) to w(50), v(7) to w(70))
        map.removeLast()
        assertMap(map, v(3) to w(30), v(5) to w(50))
        map.removeLast()
        map.removeFirst()
        assertMap(map)
    }

    @Test
    fun endsOfAnEmptyMap() {
        val map = DoubleObjTreeMap<Int>()
        val actions = listOf<() -> Unit>(
            { map.firstKey() }, { map.lastKey() }, { map.firstValue() }, { map.lastValue() }, { map.removeFirst() }, { map.removeLast() },
        )
        for (action in actions) assertFailsWith<NoSuchElementException> { action() }
        assertEquals(v(9), map.firstKeyOrDefault(v(9)))
        assertEquals(v(9), map.lastKeyOrDefault(v(9)))
        assertEquals(v(9), map.firstKeyOrElse { v(9) })
        assertEquals(v(9), map.lastKeyOrElse { v(9) })
    }

    @Test
    fun neighbors() {
        val map = ofKeys(10, 20, 30)
        assertEquals(v(20), map.floorKey(v(20)))
        assertEquals(v(20), map.floorKey(v(29)))
        assertEquals(v(20), map.ceilingKey(v(20)))
        assertEquals(v(20), map.ceilingKey(v(11)))
        assertEquals(v(10), map.lowerKey(v(20)))
        assertEquals(v(20), map.lowerKey(v(21)))
        assertEquals(v(30), map.higherKey(v(20)))
        assertEquals(v(20), map.higherKey(v(19)))
        assertEquals(v(20), map.floorKeyOrDefault(v(20), v(99)))
        assertEquals(v(20), map.ceilingKeyOrDefault(v(20), v(99)))
        assertEquals(v(10), map.lowerKeyOrDefault(v(20), v(99)))
        assertEquals(v(30), map.higherKeyOrDefault(v(20), v(99)))
        assertEquals(v(20), map.floorKeyOrElse(v(20)) { v(99) })
        assertEquals(v(20), map.ceilingKeyOrElse(v(20)) { v(99) })
        assertEquals(v(10), map.lowerKeyOrElse(v(20)) { v(99) })
        assertEquals(v(30), map.higherKeyOrElse(v(20)) { v(99) })
        assertTrue(map.hasFloorKey(v(10)) && map.hasCeilingKey(v(30)) && map.hasLowerKey(v(11)) && map.hasHigherKey(v(29)))
    }

    @Test
    fun missingNeighbors() {
        val map = ofKeys(10, 20, 30)
        assertFalse(map.hasFloorKey(v(9)) || map.hasCeilingKey(v(31)) || map.hasLowerKey(v(10)) || map.hasHigherKey(v(30)))
        assertFailsWith<NoSuchElementException> { map.floorKey(v(9)) }
        assertFailsWith<NoSuchElementException> { map.ceilingKey(v(31)) }
        assertFailsWith<NoSuchElementException> { map.lowerKey(v(10)) }
        assertFailsWith<NoSuchElementException> { map.higherKey(v(30)) }
        assertEquals(v(99), map.floorKeyOrDefault(v(9), v(99)))
        assertEquals(v(99), map.ceilingKeyOrDefault(v(31), v(99)))
        assertEquals(v(99), map.lowerKeyOrDefault(v(10), v(99)))
        assertEquals(v(99), map.higherKeyOrDefault(v(30), v(99)))
        assertEquals(v(99), map.floorKeyOrElse(v(9)) { v(99) })
        assertEquals(v(99), map.ceilingKeyOrElse(v(31)) { v(99) })
        assertEquals(v(99), map.lowerKeyOrElse(v(10)) { v(99) })
        assertEquals(v(99), map.higherKeyOrElse(v(30)) { v(99) })
        assertFalse(DoubleObjTreeMap<Int>().hasFloorKey(v(1)) || DoubleObjTreeMap<Int>().hasCeilingKey(v(1)))
    }

    @Test
    fun orderStatistics() {
        val map = ofKeys(10, 20, 30)
        assertEquals(listOf(v(10), v(20), v(30)), List(3) { map.kthKey(it) })
        assertEquals(listOf(w(100), w(200), w(300)), List(3) { map.kthValue(it) })
        assertEquals(listOf(0, 0, 1, 1, 2, 3), listOf(9, 10, 11, 20, 21, 31).map { map.rank(v(it)) })
        for (index in listOf(-1, 3)) {
            for (action in listOf<() -> Unit>({ map.kthKey(index) }, { map.kthValue(index) }, { map.kthNode(index) }, { map.removeKth(index) })) {
                assertEquals(IndexOutOfBoundsException::class, assertFailsWith<IndexOutOfBoundsException> { action() }::class)
            }
        }
        assertFailsWith<IndexOutOfBoundsException> { DoubleObjTreeMap<Int>().kthKey(0) }
        map.removeKth(1)
        assertMap(map, v(10) to w(100), v(30) to w(300))
        map.removeKth(1)
        map.removeKth(0)
        assertMap(map)
        assertEquals(0, map.rank(v(50)))
    }

    private fun range(map: DoubleObjTreeMap<Int>, from: Int, to: Int, fromInclusive: Boolean, toInclusive: Boolean): List<Double> {
        val visited = ArrayList<Double>()
        map.forEachInRange(v(from), v(to), fromInclusive, toInclusive) { key, value ->
            assertEquals(map[key], value)
            visited.add(key)
        }
        assertEquals(visited.size, map.countInRange(v(from), v(to), fromInclusive, toInclusive))
        return visited
    }

    @Test
    fun ranges() {
        val map = ofKeys(10, 20, 30, 40)
        assertEquals(listOf(v(20), v(30)), range(map, 20, 30, true, true))
        assertEquals(listOf(v(30)), range(map, 20, 30, false, true))
        assertEquals(listOf(v(20)), range(map, 20, 30, true, false))
        assertEquals(listOf(), range(map, 20, 30, false, false))
        assertEquals(listOf(v(20), v(30)), range(map, 11, 39, false, false))
        assertEquals(listOf(v(10), v(20), v(30), v(40)), range(map, 0, 99, true, true))
        assertEquals(listOf(), range(map, 41, 99, true, true))
        assertEquals(listOf(), range(map, 0, 9, true, true))
        assertEquals(listOf(v(20)), range(map, 20, 20, true, true))
        assertEquals(listOf(), range(map, 20, 20, false, false))
        assertEquals(listOf(), range(DoubleObjTreeMap<Int>(), 0, 9, true, true))
        // Both ends count by default.
        assertEquals(2, map.countInRange(v(20), v(30)))
        var visits = 0
        map.forEachInRange(v(20), v(30)) { _, _ -> visits++ }
        assertEquals(2, visits)
        assertFailsWith<IllegalArgumentException> { map.countInRange(v(2), v(1)) }
        assertFailsWith<IllegalArgumentException> { map.forEachInRange(v(2), v(1)) { _, _ -> } }
    }

    /** They must not share the stack that an iteration leaves for the next one. */
    @Test
    fun iterationsNest() {
        val map = ofKeys(0, 1, 2, 3, 4)
        val expected = entries(map)
        repeat(2) {
            val outer = ArrayList<Pair<Double, Int>>()
            map.forEach { key, value ->
                outer += key to value
                val inner = ArrayList<Pair<Double, Int>>()
                for ((k, x) in map) inner += k to x
                assertEquals(expected, inner)
                assertEquals(listOf(v(1), v(2)), range(map, 1, 2, true, true))
            }
            assertEquals(expected, outer)
        }
    }

    /** The stack that an iteration leaves behind may be too small after the map grows. */
    @Test
    fun aStackFromASmallerMapIsNotReused() {
        val map = DoubleObjTreeMap<Int>(0)
        assertMap(map)
        for (i in 0 until 1000) map[v(i)] = w(i)
        assertEquals(List(1000) { v(it) to w(it) }, entries(map))
    }

    @Test
    fun anAbandonedIterationDoesNotDisturbTheNext() {
        val map = ofKeys(0, 1, 2, 3, 4)
        for ((key, _) in map) if (key == v(1)) break
        run { map.forEachKey { if (it == v(2)) return@run } }
        assertEquals((0..4).map { v(it) to w(it * 10) }, entries(map))
        for (i in 5..300) map[v(i)] = w(i * 10)
        assertEquals((0..300).map { v(it) to w(it * 10) }, entries(map))
    }

    @Test
    fun floatingKeysFollowCompareTo() {
        val map = of(0.0 to w(1), Double.NaN to w(2))
        assertTrue(0.0 in map)
        assertFalse(-0.0 in map)
        // Another bit pattern of NaN is the same key.
        assertEquals(w(2), map[Double.fromBits(0x7ff8000000000001L)])
        map[-0.0] = w(3)
        assertMap(map, -0.0 to w(3), 0.0 to w(1), Double.NaN to w(2))
        assertEquals(1, map.rank(0.0))
        assertTrue(map.lastKey().isNaN())
        assertEquals(1, map.countInRange(-0.0, 0.0, false, true))
        assertFailsWith<IllegalArgumentException> { map.countInRange(0.0, -0.0) }
        assertTrue(map.remove(0.0))
        assertEquals(w(3), map[-0.0])
    }

}
