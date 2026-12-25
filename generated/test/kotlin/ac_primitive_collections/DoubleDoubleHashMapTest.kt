// SPDX-License-Identifier: CC0-1.0
// Generated from test-templates/KTypeVTypeHashMapTest.kt. Do not edit; run ./gradlew generateSources.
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

private typealias TestKeyOfDoubleDouble = Double

/** Hand-written expectations. The differential test cannot catch a spec misread that java.util shares. */
class DoubleDoubleHashMapTest {
    private fun v(i: Int): Double = i.toDouble()
    private fun w(i: Int): Double = i.toDouble()

    private fun of(vararg entries: Pair<TestKeyOfDoubleDouble, Double>): DoubleDoubleHashMap {
        val map = DoubleDoubleHashMap()
        for ((key, value) in entries) map[key] = value
        return map
    }

    /** Reads the map through [DoubleDoubleHashMap.forEach] only, and checks that no key comes twice. */
    private fun entries(map: DoubleDoubleHashMap): Map<TestKeyOfDoubleDouble, Double> {
        val result = HashMap<TestKeyOfDoubleDouble, Double>()
        map.forEach { key, value ->
            assertFalse(key in result, "$key came twice")
            result[key] = value
        }
        return result
    }

    private fun assertMap(map: DoubleDoubleHashMap, vararg expected: Pair<TestKeyOfDoubleDouble, Double>) {
        assertEquals(mapOf(*expected), entries(map))
        assertEquals(expected.size, map.size)
    }

    @Test
    fun constructorReservesRoomForThatManyEntries() {
        for (n in listOf(0, 1, 2, 3, 8, 9, 100)) {
            val map = DoubleDoubleHashMap(n)
            assertEquals(0, map.size)
            val keys = map.keys
            val values = map.values
            for (i in 1..n) map[v(i)] = w(i)
            assertTrue(keys === map.keys && values === map.values, "grew within $n")
            assertEquals(keys.size + 1, values.size)
            assertEquals(n, map.size)
        }
        assertEquals(DoubleDoubleHashMap(DEFAULT_CAPACITY).keys.size, DoubleDoubleHashMap().keys.size)
        assertFailsWith<IllegalArgumentException> { DoubleDoubleHashMap(-1) }
        assertFailsWith<IllegalArgumentException> { DoubleDoubleHashMap(Int.MAX_VALUE) }
    }

    @Test
    fun getSetAndContains() {
        for (key in listOf(0.0, v(5))) {
            val map = DoubleDoubleHashMap()
            assertEquals(0.0, map[key])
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
        assertEquals(0.0, map[v(3)])
        assertEquals(0.0, map[0.0])
        assertMap(map, v(1) to w(2))
    }

    @Test
    fun defaults() {
        for (key in listOf(0.0, v(5))) {
            val map = DoubleDoubleHashMap()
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
            val map = DoubleDoubleHashMap()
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
    fun addToAddsOrPuts() {
        for (key in listOf(0.0, v(5))) {
            val map = DoubleDoubleHashMap()
            assertEquals(w(3), map.addTo(key, w(3)))
            assertEquals(w(7), map.addTo(key, w(4)))
            assertMap(map, key to w(7))
            map[v(1)] += w(2)
            map[v(1)]++
            assertEquals(w(3), map[v(1)])
        }
    }

    @Test
    fun mergeAndUpdate() {
        for (key in listOf(0.0, v(5))) {
            val map = DoubleDoubleHashMap()
            assertEquals(w(2), map.merge(key, w(2)) { _, _ -> error("not called") })
            assertEquals(w(23), map.merge(key, w(3)) { old, value -> w(old.toInt() * 10 + value.toInt()) })
            assertMap(map, key to w(23))
            val seen = ArrayList<Double>()
            assertEquals(w(1), map.update(v(6)) { seen += it; w(1) })
            assertEquals(w(24), map.update(key) { seen += it; w(it!!.toInt() + 1) })
            assertEquals(listOf<Double>(0.0, w(23)), seen)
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
        val seen = HashMap<TestKeyOfDoubleDouble, Double>()
        assertFalse(map.removeIf { key, value -> seen[key] = value; false })
        assertEquals(entries(map), seen)
        assertTrue(map.removeIf { key, value -> key == 0.0 || value == w(20) })
        assertMap(map, v(1) to w(10), v(3) to w(30))
        assertTrue(map.removeIf { _, _ -> true })
        assertMap(map)
        assertFalse(map.removeIf { _, _ -> true })
    }

    @Test
    fun slots() {
        val map = of(0.0 to w(1), v(2) to w(3))
        for ((key, value) in listOf(0.0 to w(1), v(2) to w(3))) {
            val slot = map.findSlot(key)
            assertTrue(slot >= 0)
            assertEquals(key, map.keyAt(slot))
            assertEquals(value, map.valueAt(slot))
            map.setValueAt(slot, w(9))
            assertEquals(w(9), map[key])
        }
        assertTrue(map.findSlot(v(4)) < 0)
        map.remove(0.0)
        assertTrue(map.findSlot(0.0) < 0)
        assertMap(map, v(2) to w(9))
    }

    @Test
    fun arraysListTheSameEntriesInTheSameOrder() {
        val map = of(0.0 to w(0), v(1) to w(10), v(2) to w(20))
        val keys = map.keysToArray()
        assertEquals(3, keys.size)
        val values = map.valuesToArray()
        assertEquals(entries(map), keys.indices.associate { keys[it] to values[it] })
        assertEquals(0, DoubleDoubleHashMap().keysToArray().size)
    }

    @Test
    fun valuesToArrayListsEveryValue() {
        val map = of(0.0 to w(0), v(1) to w(10), v(2) to w(10))
        val values = ArrayList<Double>()
        map.forEachValue { values += it }
        assertEquals(values, map.valuesToArray().toList())
        assertEquals(0, DoubleDoubleHashMap().valuesToArray().size)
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
        a.putAll(DoubleDoubleHashMap())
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
        val map = of(0.0 to w(0), v(1) to w(1), v(2) to w(2))
        val before = map.keys
        map.ensureCapacity(maxHashElements(before.size))
        assertTrue(before === map.keys)
        map.ensureCapacity(maxHashElements(before.size) + 1)
        assertEquals(before.size * 2, map.keys.size)
        assertEquals(map.keys.size + 1, map.values.size)
        assertMap(map, 0.0 to w(0), v(1) to w(1), v(2) to w(2))
        assertFailsWith<IllegalStateException> { map.ensureCapacity(Int.MAX_VALUE) }
        val keys = map.keys
        map.clear()
        assertTrue(keys === map.keys)
        assertMap(map)
        assertFalse(0.0 in map)
        assertFalse(v(1) in map)
        assertEquals(0.0, map[0.0])
        map[v(1)] = w(5)
        assertMap(map, v(1) to w(5))
    }

    @Test
    fun growsOneEntryPastTheLimit() {
        val map = DoubleDoubleHashMap(0)
        map[0.0] = w(-1)
        for (i in 1..200) {
            val before = map.keys.size
            map[v(i)] = w(i)
            assertEquals(if (i + 1 > maxHashElements(before)) before * 2 else before, map.keys.size, "at $i")
        }
        assertEquals(w(-1), map[0.0])
        for (i in 1..200) assertEquals(w(i), map[v(i)])
        // A key that is already there does not grow a full table, whichever way it is put.
        val full = DoubleDoubleHashMap(8)
        for (i in 1..maxHashElements(full.keys.size)) full[v(i)] = w(i)
        val keys = full.keys
        full[v(1)] = w(0)
        full.putIfAbsent(v(1), w(0))
        full.getOrPut(v(1)) { w(0) }
        full.merge(v(1), w(0)) { _, value -> value }
        full.update(v(1)) { w(0) }
        assertTrue(keys === full.keys)
    }

    @Test
    fun everyWayToVisitSeesEveryEntryOnce() {
        for (count in listOf(0, 1, 10)) {
            val map = DoubleDoubleHashMap()
            for (i in 0 until count) map[if (i == 0) 0.0 else v(i)] = w(i * 10)
            val expected = entries(map)
            assertEquals(count, expected.size)
            val iterated = HashMap<TestKeyOfDoubleDouble, Double>()
            for ((key, value) in map) iterated[key] = value
            assertEquals(expected, iterated)
            val cursors = HashMap<TestKeyOfDoubleDouble, Double>()
            for (entry in map) cursors[entry.key] = entry.value
            assertEquals(expected, cursors)
            val keys = ArrayList<TestKeyOfDoubleDouble>()
            map.forEachKey { keys += it }
            assertEquals(expected.keys, keys.toSet())
            assertEquals(count, keys.size)
            val values = ArrayList<Double>()
            map.forEachValue { values += it }
            assertEquals(expected.values.sortedBy { it.toInt() }, values.sortedBy { it.toInt() })
        }
        val iterator = DoubleDoubleHashMap().iterator()
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException> { iterator.next() }
    }

    /** Some of these salts put the key into the first slot, and some into the last. */
    @Test
    fun noSlotIsSkipped() {
        val slots = HashSet<Int>()
        for (salt in 0L until 50L) {
            val map = DoubleDoubleHashMap(1, salt)
            map[v(3)] = w(4)
            slots += map.keys.indexOfFirst { it == v(3) }
            // Every search that reports a slot, at slot 0 as well.
            assertTrue(v(3) in map)
            assertTrue(map.containsKey(v(3)))
            assertTrue(map.findSlot(v(3)) >= 0)
            assertEquals(w(4), map[v(3)])
            assertEquals(w(4), map.getOrDefault(v(3), w(0)))
            assertEquals(w(4), map.getOrElse(v(3)) { w(0) })
            assertEquals(w(4), map.getOrPut(v(3)) { w(0) })
            assertFalse(map.putIfAbsent(v(3), w(0)))
            assertTrue(map.replace(v(3), w(4)))
            assertEquals(w(4), map.merge(v(3), w(0)) { old, _ -> old })
            assertEquals(w(4), map.update(v(3)) { it!! })
            assertEquals(1, map.size)
            assertEquals("{${v(3)}=${w(4)}}", map.toString())
            assertEquals(v(3).hashCode() xor w(4).hashCode(), map.hashCode())
            assertTrue(map.containsValue(w(4)))
            assertEquals(of(v(3) to w(4)), map)
            assertNotEquals(map, of(v(5) to w(4)))
            assertContentEquals(listOf(v(3)), map.keysToArray().toList())
            assertContentEquals(listOf(w(4)), map.valuesToArray().toList())
            val target = DoubleDoubleHashMap()
            target.putAll(map)
            assertMap(target, v(3) to w(4))
            assertMap(of(v(1) to w(1)) + map, v(1) to w(1), v(3) to w(4))
            val keys = ArrayList<TestKeyOfDoubleDouble>()
            map.forEachKey { keys += it }
            val values = ArrayList<Double>()
            map.forEachValue { values += it }
            assertEquals(listOf<TestKeyOfDoubleDouble>(v(3)), keys)
            assertEquals(listOf(w(4)), values)
            val iterated = ArrayList<TestKeyOfDoubleDouble>()
            for ((key, _) in map) iterated += key
            assertEquals(listOf<TestKeyOfDoubleDouble>(v(3)), iterated)
            assertFalse(map.removeIf { _, _ -> false })
            assertTrue(map.removeIf { key, _ -> key == v(3) })
            assertTrue(map.isEmpty())
        }
        assertEquals(setOf(0, 1), slots)
    }

    @Test
    fun visitsDetectAddedAndRemovedKeys() {
        val changes = listOf<(DoubleDoubleHashMap) -> Unit>(
            { it[v(9)] = w(1) },
            { it.putIfAbsent(v(9), w(1)) },
            { it.getOrPut(v(9)) { w(1) } },
            { it.merge(v(9), w(1)) { old, _ -> old } },
            { it.update(v(9)) { w(1) } },
            { it.addTo(v(9), w(1)) },
            { it.remove(v(1)) },
            { it.remove(0.0) },
            { it.removeOrDefault(v(1), w(0)) },
            { it -= v(1) },
            { it.removeIf { _, _ -> true } },
            { it.putAll(of(v(9) to w(1))) },
            { it += of(v(9) to w(1)) },
            { it.ensureCapacity(1000) },
            { it.clear() },
        )
        for (change in changes) {
            // On the first visit and on the last, where a loop could otherwise end without noticing.
            for (changeAt in listOf(1, 3)) {
                for (loop in 0 until 5) {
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
            map.addTo(v(2), w(0))
            map.remove(v(9))
            map.putAll(of(v(1) to map[v(1)]!!))
            map.ensureCapacity(1)
            visits++
        }
        for ((key, _) in map) map.setValueAt(map.findSlot(key), w(map[key]!!.toInt() + 100))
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
    fun equalityIgnoresOrderAndCapacity() {
        val a = of(0.0 to w(0), v(1) to w(1), v(2) to w(2))
        val b = of(v(2) to w(2), v(1) to w(1), 0.0 to w(0))
        b.ensureCapacity(100)
        assertEquals(a, a)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(entries(a).hashCode(), a.hashCode())
        assertNotEquals(a, of(0.0 to w(0), v(1) to w(1)))
        assertNotEquals(a, of(0.0 to w(0), v(1) to w(1), v(3) to w(2)))
        assertNotEquals(a, of(0.0 to w(0), v(1) to w(1), v(2) to w(3)))
        assertFalse(a.equals(null))
        assertFalse(a.equals(entries(a)))
        assertEquals(DoubleDoubleHashMap(), DoubleDoubleHashMap(50))
        assertEquals(0, DoubleDoubleHashMap().hashCode())
    }

    @Test
    fun text() {
        assertEquals("{}", DoubleDoubleHashMap().toString())
        assertEquals("{${v(7)}=${w(8)}}", of(v(7) to w(8)).toString())
        val map = of(0.0 to w(0), v(1) to w(1), v(2) to w(2))
        val parts = ArrayList<String>()
        map.forEach { key, value -> parts += "$key=$value" }
        assertEquals(parts.joinToString(", ", "{", "}"), map.toString())
        assertEquals(entries(map).toString().length, map.toString().length)
    }

    @Test
    fun conversionsAreCopies() {
        val map = of(0.0 to w(0), v(1) to w(1))
        val standard = map.toMutableMap()
        standard[v(2)] = w(2)
        assertMap(map, 0.0 to w(0), v(1) to w(1))
        assertEquals(mapOf<TestKeyOfDoubleDouble, Double>(0.0 to w(0), v(1) to w(1)), map.toMap())
        val back = mapOf<TestKeyOfDoubleDouble, Double>(0.0 to w(5), v(3) to w(6)).toDoubleDoubleHashMap()
        assertMap(back, 0.0 to w(5), v(3) to w(6))
        back.putAll(mapOf<TestKeyOfDoubleDouble, Double>(v(3) to w(7), v(4) to w(8)))
        assertMap(back, 0.0 to w(5), v(3) to w(7), v(4) to w(8))
    }

    @Test
    fun aGivenSaltMakesTheOrderRepeatableUntilClear() {
        fun order(map: DoubleDoubleHashMap): List<TestKeyOfDoubleDouble> {
            repeat(100) { map[v(it + 1)] = w(it) }
            val keys = ArrayList<TestKeyOfDoubleDouble>()
            map.forEachKey { keys += it }
            return keys
        }
        assertEquals(order(DoubleDoubleHashMap(100, 5L)), order(DoubleDoubleHashMap(100, 5L)))
        assertNotEquals(order(DoubleDoubleHashMap(100, 5L)), order(DoubleDoubleHashMap(100, 6L)))
        val map = DoubleDoubleHashMap(100, 5L)
        val first = order(map)
        map.clear()
        assertNotEquals(first, order(map))
    }

    /** Random keys average under (1 / (1 - load) - 1) / 2 even at a load of 7/8, which is 3.5. */
    @Test
    fun consecutiveKeysDoNotPileUp() {
        val map = DoubleDoubleHashMap(0, 1L)
        for (i in 1..20_000) map[v(i)] = w(i)
        val mask = map.keys.size - 1
        var total = 0L
        for (i in map.keys.indices) {
            val key = map.keys[i]
            if (!(key.compareTo(0.0) == 0)) total += (i - hashSlot(key.toBits(), 1L, mask)) and mask
        }
        assertTrue(total.toDouble() / map.size < 4, "average ${total.toDouble() / map.size}")
    }

    /**
     * When two maps place their keys alike, copying one into a smaller one in iteration order fills one part of the
     * table far beyond the average. Its worst moment is just before the target grows.
     */
    @Test
    fun copyingInIterationOrderDoesNotPileUp() {
        val source = DoubleDoubleHashMap(0)
        val cleared = source.copy()
        cleared.clear()
        // A little below the limit of its table, which is the worst case for a target of half the size.
        val n = maxHashElements(1 shl 17) * 9 / 10
        for (i in 1..n) source[v(i)] = w(i)
        assertEquals(1 shl 17, source.keys.size)
        for (target in listOf(DoubleDoubleHashMap(0), cleared)) {
            var longest = 0
            source.forEach { key, value ->
                if (target.size == maxHashElements(target.keys.size)) longest = maxOf(longest, longestRun(target))
                target[key] = value
            }
            assertEquals(source, target)
            // The limit of DoubleHashSetTest, which explains it. It is for a load of 1/2.
            assertTrue(longest < 100, "a run of $longest")
        }
    }

    private fun longestRun(map: DoubleDoubleHashMap): Int {
        var longest = 0
        var run = 0
        for (x in map.keys) {
            run = if ((x.compareTo(0.0) == 0)) 0 else run + 1
            longest = maxOf(longest, run)
        }
        return longest
    }

    @Test
    fun floatingKeysFollowEquals() {
        val map = of(0.0 to w(1), Double.NaN to w(2))
        assertTrue(0.0 in map)
        assertFalse(-0.0 in map)
        assertEquals(w(2), map[Double.NaN])
        // Another bit pattern of NaN is the same key.
        assertEquals(w(2), map[Double.fromBits(0x7ff8000000000001L)])
        map[-0.0] = w(3)
        assertEquals(3, map.size)
        assertTrue(map.remove(0.0))
        assertEquals(w(3), map[-0.0])
    }

    @Test
    fun floatingValuesFollowEquals() {
        val map = of(v(1) to Double.NaN, v(2) to -0.0)
        assertTrue(map.containsValue(Double.NaN))
        assertTrue(map.containsValue(-0.0))
        assertFalse(map.containsValue(0.0))
        assertEquals(map, of(v(1) to Double.fromBits(0x7ff8000000000001L), v(2) to -0.0))
        assertNotEquals(map, of(v(1) to Double.NaN, v(2) to 0.0))
        // As `map[key] += delta` does: 0.0 + -0.0 is 0.0.
        assertEquals(0.0, map.addTo(v(3), -0.0))
        assertEquals(0.0, map[v(3)])
    }
}
