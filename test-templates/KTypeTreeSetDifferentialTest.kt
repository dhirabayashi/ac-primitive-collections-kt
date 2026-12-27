// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import java.util.TreeSet
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Runs random operations on a KTypeTreeSet and a `java.util.TreeSet` together.
 *
 * Expected values come from the model, or for order statistics from its sorted list, never from the implementation.
 */
class KTypeTreeSetDifferentialTest {
    private data class Op(val kind: Kind, val a: Int, val value: KType)

    private enum class Kind(val group: Int) {
        ADD(0), PLUS_ASSIGN(0), ADD_ALL(0), ADD_ALL_SET(0), ADD_ALL_SELF(0),
        REMOVE(1), REMOVE_EXISTING(1), MINUS_ASSIGN(1), REMOVE_ALL(1), RETAIN_ALL(1), REMOVE_IF(1), CLEAR(1),
        POLL_FIRST(1), POLL_LAST(1), REMOVE_KTH(1),
        ENSURE_CAPACITY(2), COPY_THEN_SWAP(2), PLUS_THEN_SWAP(2), MINUS_THEN_SWAP(2),
    }

    private fun value(random: Random, domain: ValueDomain, step: Int): KType = when (domain) {
        ValueDomain.SMALL -> random.nextInt(40).toKType()
        ValueDomain.FULL -> K_RANDOM(random)
        ValueDomain.BOUNDARY -> BOUNDARY_VALUES[random.nextInt(BOUNDARY_VALUES.size)]
        ValueDomain.MONOTONIC -> step.toKType()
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

    private fun existing(op: Op, model: Set<KType>): KType = if (model.isEmpty()) op.value else model.elementAt(index(op.a, model.size))

    /** Returns the set to continue with, which some operations replace. */
    private fun apply(op: Op, set: KTypeTreeSet, model: TreeSet<KType>): KTypeTreeSet {
        val v = op.value
        val others = listOf(v, K_ZERO, existing(op, model))
        when (op.kind) {
            Kind.ADD -> assertEquals(model.add(v), set.add(v))
            Kind.PLUS_ASSIGN -> {
                set += v
                model += v
            }
            Kind.ADD_ALL -> assertEquals(model.addAll(others), set.addAll(KTypeArray(3) { others[it] }))
            Kind.ADD_ALL_SET -> assertEquals(model.addAll(others), set.addAll(others.toKTypeTreeSet()))
            Kind.ADD_ALL_SELF -> assertEquals(false, set.addAll(set))
            Kind.REMOVE -> assertEquals(model.remove(v), set.remove(v))
            Kind.REMOVE_EXISTING -> {
                val x = existing(op, model)
                assertEquals(model.remove(x), set.remove(x))
            }
            Kind.MINUS_ASSIGN -> {
                set -= v
                model -= v
            }
            Kind.REMOVE_ALL -> assertEquals(model.removeAll(others.toSet()), set.removeAll(others.toKTypeTreeSet()))
            Kind.RETAIN_ALL -> if (index(op.a, 4) == 0) {
                val kept = model.sorted().filterIndexed { i, _ -> i % 3 != 0 }
                assertEquals(model.retainAll(kept.toSet()), set.retainAll(kept.toKTypeTreeSet()))
            }
            Kind.REMOVE_IF -> if (index(op.a, 4) == 0) {
                assertEquals(model.removeIf { K_TO_INT(it) % 3 == 0 }, set.removeIf { K_TO_INT(it) % 3 == 0 })
            }
            Kind.CLEAR -> if (index(op.a, 10) == 0) {
                set.clear()
                model.clear()
            }
            Kind.POLL_FIRST -> assertEquals(model.pollFirst() ?: v, set.pollFirstOrDefault(v))
            Kind.POLL_LAST -> assertEquals(model.pollLast() ?: v, set.pollLastOrDefault(v))
            Kind.REMOVE_KTH -> if (model.isNotEmpty()) {
                val x = existing(op, model)
                model.remove(x)
                assertEquals(x, set.removeKth(index(op.a, model.size + 1)))
            }
            Kind.ENSURE_CAPACITY -> set.ensureCapacity(index(op.a, 100))
            Kind.COPY_THEN_SWAP -> {
                val copy = set.copy()
                assertEquals(set, copy)
                return copy
            }
            Kind.PLUS_THEN_SWAP -> {
                model += others
                return set + others.toKTypeTreeSet()
            }
            Kind.MINUS_THEN_SWAP -> {
                model -= v
                return set - v
            }
        }
        return set
    }

    private fun check(ops: List<Op>, fullCheckEvery: Int) {
        var set = KTypeTreeSet(0)
        val model = TreeSet<KType>()
        ops.forEachIndexed { step, op ->
            set = apply(op, set, model)
            assertEquals(model.size, set.size)
            assertEquals(model.isEmpty(), set.isEmpty())
            assertEquals(model.isNotEmpty(), set.isNotEmpty())
            assertEquals(op.value in model, op.value in set)
            checkNeighbors(op.value, set, model)
            if (step % fullCheckEvery == 0 || step == ops.size - 1) checkFully(set, model)
        }
    }

    /** The default is an element that the model would not return, unless it is the only possible answer. */
    private fun checkNeighbors(x: KType, set: KTypeTreeSet, model: TreeSet<KType>) {
        val floor = model.floor(x)
        val ceiling = model.ceiling(x)
        val lower = model.lower(x)
        val higher = model.higher(x)
        assertEquals(floor != null, set.hasFloor(x))
        assertEquals(ceiling != null, set.hasCeiling(x))
        assertEquals(lower != null, set.hasLower(x))
        assertEquals(higher != null, set.hasHigher(x))
        if (floor != null) assertEquals(floor, set.floor(x))
        if (ceiling != null) assertEquals(ceiling, set.ceiling(x))
        if (lower != null) assertEquals(lower, set.lower(x))
        if (higher != null) assertEquals(higher, set.higher(x))
        if (model.isNotEmpty()) {
            assertEquals(model.first(), set.first())
            assertEquals(model.last(), set.last())
        }
    }

    private fun checkFully(set: KTypeTreeSet, model: TreeSet<KType>) {
        set.checkInvariants()
        val sorted = model.toList()
        assertEquals(sorted, set.toKTypeArray().toList())
        val iterated = ArrayList<KType>()
        for (x in set) iterated.add(x)
        assertEquals(sorted, iterated)
        val descending = ArrayList<KType>()
        set.forEachDescending { descending.add(it) }
        assertEquals(sorted.reversed(), descending)
        sorted.forEachIndexed { i, x ->
            assertTrue(x in set, "$x is missing")
            assertEquals(x, set.kth(i))
            assertEquals(i, set.rank(x))
        }
        for (x in BOUNDARY_VALUES) {
            assertEquals(model.headSet(x, false).size, set.rank(x))
            checkNeighbors(x, set, model)
        }
        checkRanges(set, model)
        assertEquals(model as Set<KType>, set.toSet())
        assertEquals(model.hashCode(), set.hashCode())
        assertEquals(set, model.toKTypeTreeSet())
    }

    private fun checkRanges(set: KTypeTreeSet, model: TreeSet<KType>) {
        val ends = BOUNDARY_VALUES + listOf(3.toKType(), 20.toKType())
        for (from in ends) for (to in ends) {
            if (from.compareTo(to) > 0) continue
            for (flags in 0 until 4) {
                val fromInclusive = flags and 1 != 0
                val toInclusive = flags and 2 != 0
                val expected = model.subSet(from, fromInclusive, to, toInclusive).toList()
                val visited = ArrayList<KType>()
                set.forEachInRange(from, to, fromInclusive, toInclusive) { visited.add(it) }
                assertEquals(expected, visited)
                assertEquals(expected.size, set.countInRange(from, to, fromInclusive, toInclusive))
            }
        }
    }

    @Test
    fun matchesTreeSetUnderRandomOperations() {
        for (seed in TestConfig.seeds) {
            for (distribution in Distribution.entries) {
                for (domain in ValueDomain.entries) {
                    val ops = randomOps(seed, TestConfig.operations / 16, distribution, domain)
                    OperationRunner.run("KTypeTreeSet $distribution $domain", seed, ops) { check(it, 20) }
                }
            }
        }
    }

    @Test
    fun everyOperationSequenceUpToLengthThreeMatches() {
        val ops = Kind.entries.flatMap { kind -> listOf(K_ZERO, BOUNDARY_VALUES.last()).map { Op(kind, 0, it) } }
        for (first in ops) for (second in ops) for (third in ops) {
            check(listOf(first, second, third), 1)
        }
    }

    /** Every order of adding six elements, each followed by removing them in a few orders. */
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
                val set = KTypeTreeSet(0)
                val model = TreeSet<KType>()
                for (x in order) {
                    assertEquals(model.add(x.toKType()), set.add(x.toKType()))
                    set.checkInvariants()
                }
                for (x in removal) {
                    assertEquals(model.remove(x.toKType()), set.remove(x.toKType()))
                    set.checkInvariants()
                    assertEquals(model.toList(), set.toKTypeArray().toList())
                }
            }
        }
    }

    /** Large enough for deep trees, and shrinks to nothing, where the balance is the hardest to keep. */
    @Test
    fun largeSetsStayBalanced() {
        for (seed in TestConfig.seeds) {
            val random = Random(seed)
            val set = KTypeTreeSet(0)
            val model = TreeSet<KType>()
            repeat(5000) { i ->
                val x = (if (seed % 2 == 0L) i else random.nextInt(20_000)).toKType()
                assertEquals(model.add(x), set.add(x))
            }
            set.checkInvariants()
            while (model.isNotEmpty()) {
                val i = if (random.nextInt(4) == 0) random.nextInt(model.size) else 0
                val x = set.kth(i)
                assertEquals(x, set.removeKth(i))
                assertTrue(model.remove(x))
                if (model.size % 500 == 0) {
                    set.checkInvariants()
                    assertEquals(model.toList(), set.toKTypeArray().toList())
                }
            }
            assertTrue(set.isEmpty())
        }
    }

    private companion object {
        //#if K_FLOATING
        val BOUNDARY_VALUES = listOf(
            KType.NEGATIVE_INFINITY, -KType.MAX_VALUE, -1.0, -0.0, 0.0, KType.MIN_VALUE, 1.0, KType.MAX_VALUE, KType.POSITIVE_INFINITY, KType.NaN,
        )
        //#else
        val BOUNDARY_VALUES = listOf(KType.MIN_VALUE, (-1).toKType(), K_ZERO, 1.toKType(), KType.MAX_VALUE)
        //#endif
    }
}

/** Checks the order of the keys, the counts, and the balance by walking the whole tree. */
internal fun KTypeTreeSet.checkInvariants() {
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
}
