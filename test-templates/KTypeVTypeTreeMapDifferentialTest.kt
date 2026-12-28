// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import java.util.TreeMap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Runs random operations on a KTypeVTypeTreeMap and a `java.util.TreeMap` together.
 *
 * Expected values come from the model, or for order statistics from its sorted keys, never from the implementation.
 */
class KTypeVTypeTreeMapDifferentialTest {
    private data class Op(val kind: Kind, val a: Int, val key: KType, val value: VType)

    private enum class Kind(val group: Int) {
        SET(0), PUT_IF_ABSENT(0), GET_OR_PUT(0), MERGE(0), UPDATE(0), ADD_TO(0), PUT_ALL(0), PLUS_ASSIGN(0),
        REMOVE(1), REMOVE_EXISTING(1), REMOVE_OR_DEFAULT(1), MINUS_ASSIGN(1), REMOVE_IF(1), CLEAR(1),
        REMOVE_FIRST(1), REMOVE_LAST(1), REMOVE_KTH(1),
        REPLACE(2), SET_VALUE_AT(2), ENSURE_CAPACITY(2), COPY_THEN_SWAP(2), PLUS_THEN_SWAP(2), MINUS_THEN_SWAP(2),
    }

    private fun key(random: Random, domain: ValueDomain, step: Int): KType = when (domain) {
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

    private fun existing(op: Op, model: TreeMap<KType, VType>): KType =
        if (model.isEmpty()) op.key else model.keys.elementAt(index(op.a, model.size))

    private fun others(op: Op, model: TreeMap<KType, VType>): Map<KType, VType> =
        mapOf(op.key to op.value, K_ZERO to w(op.a and 7), existing(op, model) to w(op.a ushr 28))

    private fun w(i: Int): VType = i.toVType()

    /** Returns the map to continue with, which some operations replace. */
    private fun apply(op: Op, map: KTypeVTypeTreeMap, model: TreeMap<KType, VType>): KTypeVTypeTreeMap {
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
                map.putAll(others.toKTypeVTypeTreeMap())
            }
            Kind.PLUS_ASSIGN -> {
                val others = others(op, model)
                model.putAll(others)
                map += others.toKTypeVTypeTreeMap()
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
                fun matches(key: KType, value: VType) = Math.floorMod(key.hashCode() + value.hashCode(), 3) == 0
                assertEquals(model.entries.removeIf { matches(it.key, it.value) }, map.removeIf { key, value -> matches(key, value) })
            }
            Kind.CLEAR -> if (index(op.a, 10) == 0) {
                map.clear()
                model.clear()
            }
            Kind.REMOVE_FIRST -> if (model.isNotEmpty()) {
                model.pollFirstEntry()
                map.removeFirst()
            }
            Kind.REMOVE_LAST -> if (model.isNotEmpty()) {
                model.pollLastEntry()
                map.removeLast()
            }
            Kind.REMOVE_KTH -> if (model.isNotEmpty()) {
                val i = index(op.a, model.size)
                model.remove(model.keys.elementAt(i))
                map.removeKth(i)
            }
            Kind.REPLACE -> assertEquals(model.replace(k, v) != null, map.replace(k, v))
            Kind.SET_VALUE_AT -> {
                val x = existing(op, model)
                val node = map.findNode(x)
                assertEquals(x in model, node != 0)
                if (node != 0) {
                    assertEquals(x, map.keyAt(node))
                    assertEquals(model[x], map.valueAt(node))
                    map.setValueAt(node, v)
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
                return map + others.toKTypeVTypeTreeMap()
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
        var map = KTypeVTypeTreeMap(0)
        val model = TreeMap<KType, VType>()
        ops.forEachIndexed { step, op ->
            map = apply(op, map, model)
            assertEquals(model.size, map.size)
            assertEquals(model.isEmpty(), map.isEmpty())
            assertEquals(model.isNotEmpty(), map.isNotEmpty())
            assertEquals(op.key in model, map.containsKey(op.key))
            assertEquals(op.key in model, op.key in map)
            assertEquals(model[op.key] ?: V_ZERO, map[op.key])
            assertEquals(model.containsValue(op.value), map.containsValue(op.value))
            checkNeighbors(op.key, map, model)
            if ((step + 1) % fullCheckEvery == 0 || step == ops.size - 1) checkFully(map, model)
        }
    }

    private fun checkNeighbors(x: KType, map: KTypeVTypeTreeMap, model: TreeMap<KType, VType>) {
        checkNode(model.floorEntry(x), map.floorNode(x), map, map.hasFloorKey(x)) { map.floorKey(x) }
        checkNode(model.ceilingEntry(x), map.ceilingNode(x), map, map.hasCeilingKey(x)) { map.ceilingKey(x) }
        checkNode(model.lowerEntry(x), map.lowerNode(x), map, map.hasLowerKey(x)) { map.lowerKey(x) }
        checkNode(model.higherEntry(x), map.higherNode(x), map, map.hasHigherKey(x)) { map.higherKey(x) }
        checkNode(model.firstEntry(), map.firstNode(), map, map.isNotEmpty()) { map.firstKey() }
        checkNode(model.lastEntry(), map.lastNode(), map, map.isNotEmpty()) { map.lastKey() }
    }

    private fun checkNode(expected: Map.Entry<KType, VType>?, node: Int, map: KTypeVTypeTreeMap, exists: Boolean, key: () -> KType) {
        assertEquals(expected != null, node != 0)
        assertEquals(expected != null, exists)
        if (expected == null) return
        assertEquals(expected.key, map.keyAt(node))
        assertEquals(expected.value, map.valueAt(node))
        assertEquals(expected.key, key())
    }

    private fun checkFully(map: KTypeVTypeTreeMap, model: TreeMap<KType, VType>) {
        map.checkInvariants()
        val sorted = model.entries.map { it.key to it.value }
        val visited = ArrayList<Pair<KType, VType>>()
        map.forEach { key, value -> visited += key to value }
        assertEquals(sorted, visited)
        val iterated = ArrayList<Pair<KType, VType>>()
        for ((key, value) in map) iterated += key to value
        assertEquals(sorted, iterated)
        val descending = ArrayList<Pair<KType, VType>>()
        map.forEachDescending { key, value -> descending += key to value }
        assertEquals(sorted.reversed(), descending)
        assertEquals(sorted.map { it.first }, map.keysToArray().toList())
        sorted.forEachIndexed { i, (key, value) ->
            assertEquals(value, map.getOrDefault(key, w(-1000)), "$key")
            assertEquals(key, map.kthKey(i))
            assertEquals(value, map.kthValue(i))
            assertEquals(i, map.rank(key))
        }
        for (x in BOUNDARY_KEYS) {
            assertEquals(model.headMap(x, false).size, map.rank(x))
            checkNeighbors(x, map, model)
        }
        checkRanges(map, model)
        assertEquals(model as Map<KType, VType>, map.toMap())
        assertEquals(model.hashCode(), map.hashCode())
        assertEquals(model.toString(), map.toString())
        assertEquals(map, model.toKTypeVTypeTreeMap())
    }

    private fun checkRanges(map: KTypeVTypeTreeMap, model: TreeMap<KType, VType>) {
        val ends = BOUNDARY_KEYS + listOf(3.toKType(), 20.toKType())
        for (from in ends) for (to in ends) {
            if (from.compareTo(to) > 0) continue
            for (flags in 0 until 4) {
                val fromInclusive = flags and 1 != 0
                val toInclusive = flags and 2 != 0
                val expected = model.subMap(from, fromInclusive, to, toInclusive).entries.map { it.key to it.value }
                val visited = ArrayList<Pair<KType, VType>>()
                map.forEachInRange(from, to, fromInclusive, toInclusive) { key, value -> visited += key to value }
                assertEquals(expected, visited)
                assertEquals(expected.size, map.countInRange(from, to, fromInclusive, toInclusive))
            }
        }
    }

    @Test
    fun matchesTreeMapUnderRandomOperations() {
        for (seed in TestConfig.seeds) {
            for (distribution in Distribution.entries) {
                for (domain in ValueDomain.entries) {
                    val ops = randomOps(seed, TestConfig.operations / 16, distribution, domain)
                    OperationRunner.run("KTypeVTypeTreeMap $distribution $domain", seed, ops) { check(it, 20) }
                }
            }
        }
    }

    @Test
    fun everyOperationSequenceUpToLengthThreeMatches() {
        val ops = Kind.entries.flatMap { kind -> listOf(K_ZERO, BOUNDARY_KEYS.last()).map { Op(kind, 0, it, w(1)) } }
        // Each sequence is checked in full at its end only. Its prefixes are sequences of their own.
        for (first in ops) {
            check(listOf(first), 3)
            for (second in ops) {
                check(listOf(first, second), 3)
                for (third in ops) check(listOf(first, second, third), 3)
            }
        }
    }

    /** Every order of adding six keys, each followed by removing them in a few orders. */
    @Test
    fun everyInsertionOrderStaysBalanced() {
        fun permute(values: IntArray, from: Int, action: (IntArray) -> Unit) {
            if (from == values.size) return action(values)
            for (i in from until values.size) {
                values[from] = values[i].also { values[i] = values[from] }
                permute(values, from + 1, action)
                values[from] = values[i].also { values[i] = values[from] }
            }
        }
        permute(IntArray(6) { it }, 0) { order ->
            for (removal in listOf(order.toList(), order.reversed(), order.sorted())) {
                val map = KTypeVTypeTreeMap(0)
                for (x in order) {
                    map[x.toKType()] = w(x + 1)
                    map.checkInvariants()
                }
                val left = order.toMutableSet()
                for (x in removal) {
                    assertTrue(map.remove(x.toKType()))
                    left -= x
                    map.checkInvariants()
                    // A removal moves an entry to another node, and its value must go with it.
                    for (y in 0 until 6) assertEquals(if (y in left) w(y + 1) else V_ZERO, map[y.toKType()])
                }
            }
        }
    }

    /** Large enough for deep trees, and shrinks to nothing, where the balance is the hardest to keep. */
    @Test
    fun largeMapsStayBalanced() {
        for (seed in TestConfig.seeds) {
            val random = Random(seed)
            val map = KTypeVTypeTreeMap(0)
            val model = TreeMap<KType, VType>()
            repeat(5000) { i ->
                val x = (if (seed % 2 == 0L) i else random.nextInt(20_000)).toKType()
                map[x] = w(i)
                model[x] = w(i)
            }
            map.checkInvariants()
            while (model.isNotEmpty()) {
                val i = if (random.nextInt(4) == 0) random.nextInt(model.size) else 0
                val x = map.kthKey(i)
                assertEquals(model.remove(x), map.kthValue(i))
                map.removeKth(i)
                if (model.size % 500 == 0) {
                    map.checkInvariants()
                    assertEquals(model as Map<KType, VType>, map.toMap())
                }
            }
            assertTrue(map.isEmpty())
        }
    }

    private companion object {
        //#if K_FLOATING
        val BOUNDARY_KEYS = listOf(
            KType.NEGATIVE_INFINITY, -KType.MAX_VALUE, -1.0, -0.0, 0.0, KType.MIN_VALUE, 1.0, KType.MAX_VALUE, KType.POSITIVE_INFINITY, KType.NaN,
        )
        //#else
        val BOUNDARY_KEYS = listOf(KType.MIN_VALUE, (-1).toKType(), K_ZERO, 1.toKType(), KType.MAX_VALUE)
        //#endif
    }
}

/** Checks the order of the keys, the counts, the balance, and the nodes without a key by walking the whole tree. */
internal fun KTypeVTypeTreeMap.checkInvariants() {
    val visited = HashSet<Int>()
    val sorted = ArrayList<KType>()
    var height = 0
    fun visit(node: Int, depth: Int): Int {
        if (node == 0) return 0
        assertTrue(visited.add(node), "node $node is reachable twice")
        height = maxOf(height, depth)
        val left = visit(child[2 * node], depth + 1)
        sorted.add(keys[node])
        val right = visit(child[2 * node + 1], depth + 1)
        assertTrue(left + 1 <= 3 * (right + 1) && right + 1 <= 3 * (left + 1), "unbalanced: $left and $right")
        assertEquals(left + right + 1, count[node])
        return left + right + 1
    }
    assertEquals(size, visit(root, 1))
    for (i in 1 until sorted.size) assertTrue(sorted[i - 1].compareTo(sorted[i]) < 0, "out of order at $i")
    assertEquals(listOf(0, 0, 0), listOf(count[0], child[0], child[1]), "node 0 changed")
    assertTrue(height < treeStackSize(keys.size), "too high: $height")
    assertEquals(keys.size, values.size)
    //#if V_OBJ
    // Values without a key would keep their objects alive.
    for (i in values.indices) if (i !in visited) assertEquals(null, values[i], "node $i")
    //#endif
}
