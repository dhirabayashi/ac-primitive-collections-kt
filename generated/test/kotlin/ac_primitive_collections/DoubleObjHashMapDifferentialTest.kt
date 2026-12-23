// SPDX-License-Identifier: CC0-1.0
// Generated from test-templates/KTypeVTypeHashMapDifferentialTest.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private typealias DifferentialKeyOfDoubleObj = Double

/**
 * Runs random operations on a DoubleObjHashMap<Int> and a `java.util.HashMap` together.
 *
 * Expected values come from the model, never from the implementation.
 */
class DoubleObjHashMapDifferentialTest {
    private data class Op(val kind: Kind, val a: Int, val key: DifferentialKeyOfDoubleObj, val value: Int)

    private enum class Kind(val group: Int) {
        SET(0), PUT_IF_ABSENT(0), GET_OR_PUT(0), MERGE(0), UPDATE(0), ADD_TO(0), PUT_ALL(0), PLUS_ASSIGN(0),
        REMOVE(1), REMOVE_EXISTING(1), REMOVE_OR_DEFAULT(1), MINUS_ASSIGN(1), REMOVE_IF(1), CLEAR(1),
        REPLACE(2), SET_VALUE_AT(2), ENSURE_CAPACITY(2), COPY_THEN_SWAP(2), PLUS_THEN_SWAP(2), MINUS_THEN_SWAP(2),
    }

    private fun key(random: Random, domain: ValueDomain, step: Int): DifferentialKeyOfDoubleObj = when (domain) {
        ValueDomain.SMALL -> if (random.nextInt(40) == 0) 0.0 else (1 + random.nextInt(39)).toDouble()
        ValueDomain.FULL -> Double.fromBits(random.nextLong())
        ValueDomain.BOUNDARY -> BOUNDARY_KEYS[random.nextInt(BOUNDARY_KEYS.size)]
        ValueDomain.MONOTONIC -> if (step == 0) 0.0 else step.toDouble()
    }

    private fun randomOps(seed: Long, count: Int, distribution: Distribution, domain: ValueDomain): List<Op> {
        val random = Random(seed)
        val groups = Kind.entries.groupBy { it.group }
        return List(count) { step ->
            val group = groups.getValue(random.nextWeighted(distribution))
            Op(group[random.nextInt(group.size)], random.nextInt(), key(random, domain, step), random.nextInt(-5, 100).toInt())
        }
    }

    private fun index(raw: Int, size: Int) = Math.floorMod(raw, size)

    /** A key of the model that does not depend on its iteration order. */
    private fun existing(op: Op, model: Map<DifferentialKeyOfDoubleObj, Int>): DifferentialKeyOfDoubleObj =
        if (model.isEmpty()) op.key else model.keys.sortedWith(KEY_ORDER)[index(op.a, model.size)]

    private fun others(op: Op, model: Map<DifferentialKeyOfDoubleObj, Int>): Map<DifferentialKeyOfDoubleObj, Int> =
        mapOf(op.key to op.value, 0.0 to w(op.a and 7), existing(op, model) to w(op.a ushr 28))

    private fun w(i: Int): Int = i.toInt()

    /** Returns the map to continue with, which some operations replace. */
    private fun apply(op: Op, map: DoubleObjHashMap<Int>, model: HashMap<DifferentialKeyOfDoubleObj, Int>): DoubleObjHashMap<Int> {
        val k = op.key
        val v = op.value
        when (op.kind) {
            Kind.SET -> {
                map[k] = v
                model[k] = v
            }
            Kind.PUT_IF_ABSENT -> assertEquals(model.putIfAbsent(k, v) == null, map.putIfAbsent(k, v))
            Kind.GET_OR_PUT -> assertEquals(model.getOrPut(k) { v }, map.getOrPut(k) { v })
            Kind.MERGE -> assertEquals(model.merge(k, v) { old, new -> combine(old, new) }, map.merge(k, v) { old, new -> combine(old, new) })
            Kind.UPDATE -> {
                val updated = combine(model[k] ?: null, v)
                model[k] = updated
                assertEquals(updated, map.update(k) { combine(it, v) })
            }
            Kind.ADD_TO -> assertEquals(model.containsKey(k), map.containsKey(k))
            Kind.PUT_ALL -> {
                val others = others(op, model)
                model.putAll(others)
                map.putAll(others.toDoubleObjHashMap())
            }
            Kind.PLUS_ASSIGN -> {
                val others = others(op, model)
                model.putAll(others)
                map += others.toDoubleObjHashMap()
            }
            Kind.REMOVE -> assertEquals(model.remove(k) != null, map.remove(k))
            Kind.REMOVE_EXISTING -> {
                val x = existing(op, model)
                assertEquals(model.remove(x) ?: v, map.removeOrDefault(x, v))
            }
            Kind.REMOVE_OR_DEFAULT -> assertEquals(model.remove(k) ?: v, map.removeOrDefault(k, v))
            Kind.MINUS_ASSIGN -> {
                map -= k
                model -= k
            }
            Kind.REMOVE_IF -> if (index(op.a, 4) == 0) {
                fun matches(key: DifferentialKeyOfDoubleObj, value: Int) = Math.floorMod(key.hashCode() + value.hashCode(), 3) == 0
                assertEquals(model.entries.removeIf { matches(it.key, it.value) }, map.removeIf { key, value -> matches(key, value) })
            }
            Kind.CLEAR -> if (index(op.a, 10) == 0) {
                map.clear()
                model.clear()
            }
            Kind.REPLACE -> assertEquals(model.replace(k, v) != null, map.replace(k, v))
            Kind.SET_VALUE_AT -> {
                val x = existing(op, model)
                val slot = map.findSlot(x)
                assertEquals(x in model, slot >= 0)
                if (slot >= 0) {
                    assertEquals(x, map.keyAt(slot))
                    assertEquals(model[x], map.valueAt(slot))
                    map.setValueAt(slot, v)
                    model[x] = v
                }
            }
            Kind.ENSURE_CAPACITY -> map.ensureCapacity(index(op.a, 100))
            Kind.COPY_THEN_SWAP -> {
                val copy = map.copy()
                assertEquals(map, copy)
                return copy
            }
            Kind.PLUS_THEN_SWAP -> {
                val others = others(op, model)
                model.putAll(others)
                return map + others.toDoubleObjHashMap()
            }
            Kind.MINUS_THEN_SWAP -> {
                model -= k
                return map - k
            }
        }
        return map
    }

    /** Depends on both arguments and their order, so that a swapped or ignored argument shows. */
    private fun combine(old: Int?, new: Int): Int = w(Math.floorMod(old.hashCode() * 31 + new.hashCode(), 1000))

    private fun check(ops: List<Op>, fullCheckEvery: Int) {
        var map = DoubleObjHashMap<Int>(0)
        val model = HashMap<DifferentialKeyOfDoubleObj, Int>()
        ops.forEachIndexed { step, op ->
            map = apply(op, map, model)
            assertEquals(model.size, map.size)
            assertEquals(model.isEmpty(), map.isEmpty())
            assertEquals(model.isNotEmpty(), map.isNotEmpty())
            assertEquals(op.key in model, map.containsKey(op.key))
            assertEquals(op.key in model, op.key in map)
            assertEquals(model[op.key] ?: null, map[op.key])
            assertEquals(0.0 in model, 0.0 in map)
            assertEquals(model.containsValue(op.value), map.containsValue(op.value))
            if (step % fullCheckEvery == 0 || step == ops.size - 1) checkFully(map, model)
        }
    }

    private fun checkFully(map: DoubleObjHashMap<Int>, model: Map<DifferentialKeyOfDoubleObj, Int>) {
        checkInvariants(map)
        for ((key, value) in model) assertEquals(value, map.getOrDefault(key, w(-1000)), "$key")
        val visited = HashMap<DifferentialKeyOfDoubleObj, Int>()
        map.forEach { key, value -> visited[key] = value }
        assertEquals(model, visited)
        val iterated = HashMap<DifferentialKeyOfDoubleObj, Int>()
        for ((key, value) in map) iterated[key] = value
        assertEquals(model, iterated)
        assertEquals(model, map.toMap())
        assertEquals(model.hashCode(), map.hashCode())
        assertEquals(map, model.toDoubleObjHashMap())
    }

    /** Counts the table by hand, and checks that every key sits in the run that starts at its home. */
    private fun checkInvariants(map: DoubleObjHashMap<Int>) {
        val keys = map.keys
        val capacity = keys.size
        assertEquals(0, capacity and (capacity - 1), "table size $capacity is not a power of two")
        assertEquals(capacity + 1, map.values.size)
        val used = keys.count { !(it.compareTo(0.0) == 0) }
        assertEquals(map.size, used + (if (map.hasZero) 1 else 0))
        assertTrue(used < capacity, "a full table never ends a search")
        // Values without a key would keep their objects alive.
        for (i in keys.indices) if ((keys[i].compareTo(0.0) == 0)) assertEquals(null, map.values[i], "slot $i")
        if (!map.hasZero) assertEquals(null, map.values[capacity])
    }

    @Test
    fun matchesHashMapUnderRandomOperations() {
        for (seed in TestConfig.seeds) {
            for (distribution in Distribution.entries) {
                for (domain in ValueDomain.entries) {
                    val ops = randomOps(seed, TestConfig.operations / 16, distribution, domain)
                    OperationRunner.run("DoubleObjHashMap<Int> $distribution $domain", seed, ops) { check(it, 20) }
                }
            }
        }
    }

    @Test
    fun everyOperationSequenceUpToLengthThreeMatches() {
        val ops = Kind.entries.flatMap { kind -> listOf(0.0, BOUNDARY_KEYS.last()).map { Op(kind, 0, it, w(1)) } }
        for (first in ops) for (second in ops) for (third in ops) {
            check(listOf(first, second, third), 1)
        }
    }

    /** Puts and removes near the load limit, where runs are long and wrap past the end of the table. */
    @Test
    fun removalsKeepLongRunsSearchable() {
        for (seed in TestConfig.seeds) {
            val random = Random(seed)
            for (round in 0 until 50) {
                val map = DoubleObjHashMap<Int>(0)
                val model = HashMap<DifferentialKeyOfDoubleObj, Int>()
                val limit = maxHashElements(64)
                repeat(400) { step ->
                    val x = (1 + random.nextInt(limit * 2)).toDouble()
                    if (model.size < limit && random.nextBoolean()) {
                        map[x] = w(step)
                        model[x] = w(step)
                    } else {
                        assertEquals(model.remove(x) != null, map.remove(x))
                    }
                    for (i in 1..limit * 2) assertEquals(model[i.toDouble()] ?: null, map[i.toDouble()])
                }
                checkFully(map, model)
            }
        }
    }

    private companion object {
        /** Any order that does not depend on a table. Different keys print differently. */
        val KEY_ORDER = compareBy<DifferentialKeyOfDoubleObj>({ it.hashCode() }, { it.toString() })

        val BOUNDARY_KEYS = listOf<DifferentialKeyOfDoubleObj>(
            Double.NEGATIVE_INFINITY, -Double.MAX_VALUE, -1.0, -0.0, 0.0, Double.MIN_VALUE, 1.0, Double.MAX_VALUE, Double.POSITIVE_INFINITY, Double.NaN,
        )
    }
}
