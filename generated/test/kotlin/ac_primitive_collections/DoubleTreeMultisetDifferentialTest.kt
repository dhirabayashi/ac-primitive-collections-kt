// SPDX-License-Identifier: CC0-1.0
// Generated from test-templates/KTypeTreeMultisetDifferentialTest.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

import java.util.TreeMap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Runs random operations on a DoubleTreeMultiset and a `java.util.TreeMap` of counts together.
 *
 * Expected values come from the model, or for order statistics from its sorted list of copies, never from the
 * implementation.
 */
class DoubleTreeMultisetDifferentialTest {
    private data class Op(val kind: Kind, val a: Int, val value: Double)

    private enum class Kind(val group: Int) {
        ADD(0), ADD_COPIES(0), ADD_EXISTING(0), PLUS_ASSIGN(0), ADD_ALL(0), ADD_ALL_MULTISET(0), ADD_ALL_SELF(0),
        REMOVE_ONE(1), REMOVE_ONE_EXISTING(1), REMOVE_ALL(1), REMOVE_ALL_EXISTING(1), MINUS_ASSIGN(1), REMOVE_IF(1), CLEAR(1),
        POLL_FIRST(1), POLL_LAST(1), REMOVE_KTH(1),
        ENSURE_CAPACITY(2), COPY_THEN_SWAP(2), PLUS_THEN_SWAP(2), MINUS_THEN_SWAP(2),
    }

    /** The counts of the elements, never 0. */
    private class Model {
        val counts = TreeMap<Double, Int>()
        val size get() = counts.values.sum()

        fun add(x: Double, copies: Int) {
            if (copies > 0) counts[x] = (counts[x] ?: 0) + copies
        }

        fun removeOne(x: Double): Boolean {
            val copies = counts[x] ?: return false
            if (copies == 1) counts.remove(x) else counts[x] = copies - 1
            return true
        }

        fun sorted(): List<Double> = counts.flatMap { (x, copies) -> List(copies) { x } }
    }

    private fun value(random: Random, domain: ValueDomain, step: Int): Double = when (domain) {
        ValueDomain.SMALL -> random.nextInt(40).toDouble()
        ValueDomain.FULL -> Double.fromBits(random.nextLong())
        ValueDomain.BOUNDARY -> BOUNDARY_VALUES[random.nextInt(BOUNDARY_VALUES.size)]
        ValueDomain.MONOTONIC -> step.toDouble()
    }

    private fun randomOps(seed: Long, count: Int, distribution: Distribution, domain: ValueDomain): List<Op> {
        val random = Random(seed)
        val groups = Kind.entries.groupBy { it.group }
        return List(count) { step ->
            val group = groups.getValue(random.nextWeighted(distribution))
            Op(group[random.nextInt(group.size)], random.nextInt(), value(random, domain, step))
        }
    }

    private fun index(raw: Int, size: Int) = Math.floorMod(raw, size)

    private fun existing(op: Op, model: Model): Double =
        if (model.counts.isEmpty()) op.value else model.counts.keys.elementAt(index(op.a, model.counts.size))

    /** Returns the multiset to continue with, which some operations replace. */
    private fun apply(op: Op, set: DoubleTreeMultiset, model: Model): DoubleTreeMultiset {
        val v = op.value
        val others = listOf(v, 0.0, existing(op, model), v)
        when (op.kind) {
            Kind.ADD -> {
                set.add(v)
                model.add(v, 1)
            }
            Kind.ADD_COPIES -> {
                set.add(v, 1 + index(op.a, 4))
                model.add(v, 1 + index(op.a, 4))
            }
            Kind.ADD_EXISTING -> {
                val x = existing(op, model)
                set.add(x, 2)
                model.add(x, 2)
            }
            Kind.PLUS_ASSIGN -> {
                set += v
                model.add(v, 1)
            }
            Kind.ADD_ALL -> {
                set.addAll(DoubleArray(4) { others[it] })
                others.forEach { model.add(it, 1) }
            }
            Kind.ADD_ALL_MULTISET -> {
                set.addAll(others.toDoubleTreeMultiset())
                others.forEach { model.add(it, 1) }
            }
            // Doubles the size, so only while it is small.
            Kind.ADD_ALL_SELF -> if (model.size < 200) {
                set.addAll(set)
                model.sorted().forEach { model.add(it, 1) }
            }
            Kind.REMOVE_ONE -> assertEquals(model.removeOne(v), set.removeOne(v))
            Kind.REMOVE_ONE_EXISTING -> {
                val x = existing(op, model)
                assertEquals(model.removeOne(x), set.removeOne(x))
            }
            Kind.REMOVE_ALL -> assertEquals(model.counts.remove(v) ?: 0, set.removeAll(v))
            Kind.REMOVE_ALL_EXISTING -> {
                val x = existing(op, model)
                assertEquals(model.counts.remove(x) ?: 0, set.removeAll(x))
            }
            Kind.MINUS_ASSIGN -> {
                set -= v
                model.removeOne(v)
            }
            Kind.REMOVE_IF -> if (index(op.a, 4) == 0) {
                assertEquals(model.counts.keys.removeIf { it.toInt() % 3 == 0 }, set.removeIf { it.toInt() % 3 == 0 })
            }
            Kind.CLEAR -> if (index(op.a, 10) == 0) {
                set.clear()
                model.counts.clear()
            }
            Kind.POLL_FIRST -> {
                val x = model.sorted().firstOrNull()
                assertEquals(x ?: v, set.pollFirstOrDefault(v))
                if (x != null) model.removeOne(x)
            }
            Kind.POLL_LAST -> {
                val x = model.sorted().lastOrNull()
                assertEquals(x ?: v, set.pollLastOrDefault(v))
                if (x != null) model.removeOne(x)
            }
            Kind.REMOVE_KTH -> if (model.counts.isNotEmpty()) {
                val i = index(op.a, model.size)
                val x = model.sorted()[i]
                model.removeOne(x)
                assertEquals(x, set.removeKth(i))
            }
            Kind.ENSURE_CAPACITY -> set.ensureCapacity(index(op.a, 100))
            Kind.COPY_THEN_SWAP -> {
                val copy = set.copy()
                assertEquals(set, copy)
                return copy
            }
            Kind.PLUS_THEN_SWAP -> {
                others.forEach { model.add(it, 1) }
                return set + others.toDoubleTreeMultiset()
            }
            Kind.MINUS_THEN_SWAP -> {
                model.removeOne(v)
                return set - v
            }
        }
        return set
    }

    private fun check(ops: List<Op>, fullCheckEvery: Int) {
        var set = DoubleTreeMultiset(0)
        val model = Model()
        ops.forEachIndexed { step, op ->
            set = apply(op, set, model)
            assertEquals(model.size, set.size)
            assertEquals(model.counts.size, set.distinctSize)
            assertEquals(model.counts.isEmpty(), set.isEmpty())
            assertEquals(model.counts.isNotEmpty(), set.isNotEmpty())
            assertEquals(op.value in model.counts, op.value in set)
            assertEquals(model.counts[op.value] ?: 0, set.count(op.value))
            checkNeighbors(op.value, set, model.counts)
            if (step % fullCheckEvery == 0 || step == ops.size - 1) checkFully(set, model)
        }
    }

    private fun checkNeighbors(x: Double, set: DoubleTreeMultiset, model: TreeMap<Double, Int>) {
        val floor = model.floorKey(x)
        val ceiling = model.ceilingKey(x)
        val lower = model.lowerKey(x)
        val higher = model.higherKey(x)
        assertEquals(floor != null, set.hasFloor(x))
        assertEquals(ceiling != null, set.hasCeiling(x))
        assertEquals(lower != null, set.hasLower(x))
        assertEquals(higher != null, set.hasHigher(x))
        if (floor != null) assertEquals(floor, set.floor(x))
        if (ceiling != null) assertEquals(ceiling, set.ceiling(x))
        if (lower != null) assertEquals(lower, set.lower(x))
        if (higher != null) assertEquals(higher, set.higher(x))
        if (model.isNotEmpty()) {
            assertEquals(model.firstKey(), set.first())
            assertEquals(model.lastKey(), set.last())
        }
    }

    private fun checkFully(set: DoubleTreeMultiset, model: Model) {
        set.checkInvariants()
        val sorted = model.sorted()
        assertEquals(sorted, set.toDoubleArray().toList())
        assertEquals(model.counts.keys.toList(), set.toDistinctDoubleArray().toList())
        val iterated = ArrayList<Double>()
        for (x in set) iterated.add(x)
        assertEquals(sorted, iterated)
        val descending = ArrayList<Double>()
        set.forEachDescending { descending.add(it) }
        assertEquals(sorted.reversed(), descending)
        val distinct = ArrayList<Pair<Double, Int>>()
        set.forEachDistinct { x, copies -> distinct.add(x to copies) }
        assertEquals(model.counts.toList(), distinct)
        sorted.forEachIndexed { i, x -> assertEquals(x, set.kth(i)) }
        for (x in model.counts.keys + BOUNDARY_VALUES) {
            assertEquals(model.counts[x] ?: 0, set.count(x))
            assertEquals(model.counts.headMap(x, false).values.sum(), set.rank(x))
        }
        for (x in BOUNDARY_VALUES) checkNeighbors(x, set, model.counts)
        checkRanges(set, model)
        assertEquals(sorted, set.toList())
        assertEquals(set, sorted.reversed().toDoubleTreeMultiset())
        assertEquals(set.hashCode(), sorted.reversed().toDoubleTreeMultiset().hashCode())
    }

    private fun checkRanges(set: DoubleTreeMultiset, model: Model) {
        val ends = BOUNDARY_VALUES + listOf(3.toDouble(), 20.toDouble())
        for (from in ends) for (to in ends) {
            if (from.compareTo(to) > 0) continue
            for (flags in 0 until 4) {
                val fromInclusive = flags and 1 != 0
                val toInclusive = flags and 2 != 0
                val expected = model.counts.subMap(from, fromInclusive, to, toInclusive).flatMap { (x, copies) -> List(copies) { x } }
                val visited = ArrayList<Double>()
                set.forEachInRange(from, to, fromInclusive, toInclusive) { visited.add(it) }
                assertEquals(expected, visited)
                assertEquals(expected.size, set.countInRange(from, to, fromInclusive, toInclusive))
            }
        }
    }

    @Test
    fun matchesCountsUnderRandomOperations() {
        for (seed in TestConfig.seeds) {
            for (distribution in Distribution.entries) {
                for (domain in ValueDomain.entries) {
                    val ops = randomOps(seed, TestConfig.operations / 16, distribution, domain)
                    OperationRunner.run("DoubleTreeMultiset $distribution $domain", seed, ops) { check(it, 20) }
                }
            }
        }
    }

    @Test
    fun everyOperationSequenceUpToLengthThreeMatches() {
        val ops = Kind.entries.flatMap { kind -> listOf(0.0, BOUNDARY_VALUES.last()).map { Op(kind, 1, it) } }
        for (first in ops) for (second in ops) for (third in ops) {
            check(listOf(first, second, third), 1)
        }
    }

    /** Every order of adding six elements with 1 to 3 copies, each followed by removing them in a few orders and ways. */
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
            for (removal in listOf(order.toList(), order.reversed(), order.sorted())) for (all in listOf(false, true)) {
                val set = DoubleTreeMultiset(0)
                val model = Model()
                for (x in order) {
                    set.add(x.toDouble(), x % 3 + 1)
                    model.add(x.toDouble(), x % 3 + 1)
                    set.checkInvariants()
                }
                for (x in removal) {
                    if (all) {
                        assertEquals(model.counts.remove(x.toDouble()), set.removeAll(x.toDouble()))
                    } else {
                        while (model.removeOne(x.toDouble())) assertTrue(set.removeOne(x.toDouble()))
                        assertEquals(0, set.count(x.toDouble()))
                    }
                    set.checkInvariants()
                    assertEquals(model.sorted(), set.toDoubleArray().toList())
                }
            }
        }
    }

    /** Large enough for deep trees, and shrinks to nothing, where the balance is the hardest to keep. */
    @Test
    fun largeMultisetsStayBalanced() {
        for (seed in TestConfig.seeds) {
            val random = Random(seed)
            val set = DoubleTreeMultiset(0)
            val model = ArrayList<Double>()
            repeat(4000) { i ->
                val x = (if (seed % 2 == 0L) i else random.nextInt(4000)).toDouble()
                val copies = 1 + random.nextInt(2)
                set.add(x, copies)
                repeat(copies) { model.add(x) }
            }
            model.sort()
            set.checkInvariants()
            while (model.isNotEmpty()) {
                val i = if (random.nextInt(4) == 0) random.nextInt(model.size) else 0
                assertEquals(model.removeAt(i), set.removeKth(i))
                if (model.size % 500 == 0) {
                    set.checkInvariants()
                    assertEquals(model, set.toDoubleArray().toList())
                }
            }
            assertTrue(set.isEmpty())
        }
    }

    private companion object {
        val BOUNDARY_VALUES = listOf(
            Double.NEGATIVE_INFINITY, -Double.MAX_VALUE, -1.0, -0.0, 0.0, Double.MIN_VALUE, 1.0, Double.MAX_VALUE, Double.POSITIVE_INFINITY, Double.NaN,
        )
    }
}

/** Checks the order of the keys, both counts, and the balance by walking the whole tree. */
internal fun DoubleTreeMultiset.checkInvariants() {
    val visited = HashSet<Int>()
    val sorted = ArrayList<Double>()
    var height = 0

    /** Returns the number of nodes. */
    fun visit(node: Int, depth: Int): Int {
        if (node == 0) return 0
        assertTrue(visited.add(node), "node $node is reachable twice")
        height = maxOf(height, depth)
        val left = visit(child[2 * node], depth + 1)
        sorted.add(keys[node])
        val right = visit(child[2 * node + 1], depth + 1)
        assertTrue(left + 1 <= 3 * (right + 1) && right + 1 <= 3 * (left + 1), "unbalanced: $left and $right")
        assertEquals(left + right + 1, count[node])
        assertTrue(total[node] > total[child[2 * node]] + total[child[2 * node + 1]], "no copies at node $node")
        return left + right + 1
    }
    assertEquals(distinctSize, visit(root, 1))
    for (i in 1 until sorted.size) assertTrue(sorted[i - 1].compareTo(sorted[i]) < 0, "out of order at $i")
    assertEquals(listOf(0, 0, 0, 0), listOf(count[0], total[0], child[0], child[1]), "node 0 changed")
    assertTrue(height < treeStackSize(keys.size), "too high: $height")
}
