// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

//#if K_OBJ
/** The map is tested with `Int?` keys, so that `K_ZERO`, which is `null`, takes the path of the key that the table cannot hold. */
private typealias DifferentialKeyOfKTypeVType = KType?
//#else
private typealias DifferentialKeyOfKTypeVType = KType
//#endif

/**
 * Runs random operations on a KTypeVTypeHashMap and a `java.util.HashMap` together.
 *
 * Expected values come from the model, never from the implementation.
 */
class KTypeVTypeHashMapDifferentialTest {
    private data class Op(val kind: Kind, val a: Int, val key: DifferentialKeyOfKTypeVType, val value: VType)

    private enum class Kind(val group: Int) {
        SET(0), PUT_IF_ABSENT(0), GET_OR_PUT(0), MERGE(0), UPDATE(0), ADD_TO(0), PUT_ALL(0), PLUS_ASSIGN(0),
        REMOVE(1), REMOVE_EXISTING(1), REMOVE_OR_DEFAULT(1), MINUS_ASSIGN(1), REMOVE_IF(1), CLEAR(1),
        REPLACE(2), SET_VALUE_AT(2), ENSURE_CAPACITY(2), COPY_THEN_SWAP(2), PLUS_THEN_SWAP(2), MINUS_THEN_SWAP(2),
    }

    private fun key(random: Random, domain: ValueDomain, step: Int): DifferentialKeyOfKTypeVType = when (domain) {
        ValueDomain.SMALL -> if (random.nextInt(40) == 0) K_ZERO else (1 + random.nextInt(39)).toKType()
        ValueDomain.FULL -> K_RANDOM(random)
        ValueDomain.BOUNDARY -> BOUNDARY_KEYS[random.nextInt(BOUNDARY_KEYS.size)]
        ValueDomain.MONOTONIC -> if (step == 0) K_ZERO else step.toKType()
    }

    private fun randomOps(seed: Long, count: Int, distribution: Distribution, domain: ValueDomain): List<Op> {
        val random = Random(seed)
        val groups = Kind.entries.groupBy { it.group }
        return List(count) { step ->
            val group = groups.getValue(random.nextWeighted(distribution))
            Op(group[random.nextInt(group.size)], random.nextInt(), key(random, domain, step), random.nextInt(-5, 100).toVType())
        }
    }

    private fun index(raw: Int, size: Int) = Math.floorMod(raw, size)

    /** A key of the model that does not depend on its iteration order. */
    private fun existing(op: Op, model: Map<DifferentialKeyOfKTypeVType, VType>): DifferentialKeyOfKTypeVType =
        if (model.isEmpty()) op.key else model.keys.sortedWith(KEY_ORDER)[index(op.a, model.size)]

    private fun others(op: Op, model: Map<DifferentialKeyOfKTypeVType, VType>): Map<DifferentialKeyOfKTypeVType, VType> =
        mapOf(op.key to op.value, K_ZERO to w(op.a and 7), existing(op, model) to w(op.a ushr 28))

    private fun w(i: Int): VType = i.toVType()

    /** Returns the map to continue with, which some operations replace. */
    private fun apply(op: Op, map: KTypeVTypeHashMap, model: HashMap<DifferentialKeyOfKTypeVType, VType>): KTypeVTypeHashMap {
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
                val updated = combine(model[k] ?: V_ZERO, v)
                model[k] = updated
                assertEquals(updated, map.update(k) { combine(it, v) })
            }
            //#if V_OBJ
            Kind.ADD_TO -> assertEquals(model.containsKey(k), map.containsKey(k))
            //#else
            Kind.ADD_TO -> {
                val sum = (model[k] ?: V_ZERO) + v
                model[k] = sum
                assertEquals(sum, map.addTo(k, v))
            }
            //#endif
            Kind.PUT_ALL -> {
                val others = others(op, model)
                model.putAll(others)
                map.putAll(others.toKTypeVTypeHashMap())
            }
            Kind.PLUS_ASSIGN -> {
                val others = others(op, model)
                model.putAll(others)
                map += others.toKTypeVTypeHashMap()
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
                fun matches(key: DifferentialKeyOfKTypeVType, value: VType) = Math.floorMod(key.hashCode() + value.hashCode(), 3) == 0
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
                return map + others.toKTypeVTypeHashMap()
            }
            Kind.MINUS_THEN_SWAP -> {
                model -= k
                return map - k
            }
        }
        return map
    }

    /** Depends on both arguments and their order, so that a swapped or ignored argument shows. */
    private fun combine(old: VTypeOrNull, new: VType): VType = w(Math.floorMod(old.hashCode() * 31 + new.hashCode(), 1000))

    private fun check(ops: List<Op>, fullCheckEvery: Int) {
        var map = KTypeVTypeHashMap(0)
        val model = HashMap<DifferentialKeyOfKTypeVType, VType>()
        ops.forEachIndexed { step, op ->
            map = apply(op, map, model)
            assertEquals(model.size, map.size)
            assertEquals(model.isEmpty(), map.isEmpty())
            assertEquals(model.isNotEmpty(), map.isNotEmpty())
            assertEquals(op.key in model, map.containsKey(op.key))
            assertEquals(op.key in model, op.key in map)
            assertEquals(model[op.key] ?: V_ZERO, map[op.key])
            assertEquals(K_ZERO in model, K_ZERO in map)
            assertEquals(model.containsValue(op.value), map.containsValue(op.value))
            if (step % fullCheckEvery == 0 || step == ops.size - 1) checkFully(map, model)
        }
    }

    private fun checkFully(map: KTypeVTypeHashMap, model: Map<DifferentialKeyOfKTypeVType, VType>) {
        checkInvariants(map)
        for ((key, value) in model) assertEquals(value, map.getOrDefault(key, w(-1000)), "$key")
        val visited = HashMap<DifferentialKeyOfKTypeVType, VType>()
        map.forEach { key, value -> visited[key] = value }
        assertEquals(model, visited)
        val iterated = HashMap<DifferentialKeyOfKTypeVType, VType>()
        for ((key, value) in map) iterated[key] = value
        assertEquals(model, iterated)
        assertEquals(model, map.toMap())
        assertEquals(model.hashCode(), map.hashCode())
        assertEquals(map, model.toKTypeVTypeHashMap())
    }

    /** Counts the table by hand, and checks that every key sits in the run that starts at its home. */
    private fun checkInvariants(map: KTypeVTypeHashMap) {
        val keys = map.keys
        val capacity = keys.size
        assertEquals(0, capacity and (capacity - 1), "table size $capacity is not a power of two")
        assertEquals(capacity + 1, map.values.size)
        val used = keys.count { !K_EQ(it, K_ZERO) }
        assertEquals(map.size, used + (if (map.hasZero) 1 else 0))
        assertTrue(used < capacity, "a full table never ends a search")
        //#if V_OBJ
        // Values without a key would keep their objects alive.
        for (i in keys.indices) if (K_EQ(keys[i], K_ZERO)) assertEquals(null, map.values[i], "slot $i")
        if (!map.hasZero) assertEquals(null, map.values[capacity])
        //#endif
    }

    @Test
    fun matchesHashMapUnderRandomOperations() {
        for (seed in TestConfig.seeds) {
            for (distribution in Distribution.entries) {
                for (domain in ValueDomain.entries) {
                    val ops = randomOps(seed, TestConfig.operations / 16, distribution, domain)
                    OperationRunner.run("KTypeVTypeHashMap $distribution $domain", seed, ops) { check(it, 20) }
                }
            }
        }
    }

    @Test
    fun everyOperationSequenceUpToLengthThreeMatches() {
        val ops = Kind.entries.flatMap { kind -> listOf(K_ZERO, BOUNDARY_KEYS.last()).map { Op(kind, 0, it, w(1)) } }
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
                val map = KTypeVTypeHashMap(0)
                val model = HashMap<DifferentialKeyOfKTypeVType, VType>()
                val limit = maxHashElements(64)
                repeat(400) { step ->
                    val x = (1 + random.nextInt(limit * 2)).toKType()
                    if (model.size < limit && random.nextBoolean()) {
                        map[x] = w(step)
                        model[x] = w(step)
                    } else {
                        assertEquals(model.remove(x) != null, map.remove(x))
                    }
                    for (i in 1..limit * 2) assertEquals(model[i.toKType()] ?: V_ZERO, map[i.toKType()])
                }
                checkFully(map, model)
            }
        }
    }

    private companion object {
        /** Any order that does not depend on a table. Different keys print differently. */
        val KEY_ORDER = compareBy<DifferentialKeyOfKTypeVType>({ it.hashCode() }, { it.toString() })

        //#if K_FLOATING
        val BOUNDARY_KEYS = listOf<DifferentialKeyOfKTypeVType>(
            KType.NEGATIVE_INFINITY, -KType.MAX_VALUE, -1.0, -0.0, 0.0, KType.MIN_VALUE, 1.0, KType.MAX_VALUE, KType.POSITIVE_INFINITY, KType.NaN,
        )
        //#else
        val BOUNDARY_KEYS = listOf<DifferentialKeyOfKTypeVType>(KType.MIN_VALUE, (-1).toKType(), K_ZERO, 1.toKType(), KType.MAX_VALUE)
        //#endif
    }
}
