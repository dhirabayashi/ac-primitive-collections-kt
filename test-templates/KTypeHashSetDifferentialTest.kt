// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Runs random operations on a KTypeHashSet and a `java.util.HashSet` together.
 *
 * Expected values come from the model, never from the implementation.
 */
class KTypeHashSetDifferentialTest {
    private data class Op(val kind: Kind, val a: Int, val value: KType)

    private enum class Kind(val group: Int) {
        ADD(0), PLUS_ASSIGN(0), ADD_ALL(0), ADD_ALL_SET(0), ADD_ALL_SELF(0),
        REMOVE(1), REMOVE_EXISTING(1), MINUS_ASSIGN(1), REMOVE_ALL(1), RETAIN_ALL(1), REMOVE_IF(1), CLEAR(1),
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

    /** An element of the model that does not depend on its iteration order. */
    private fun existing(op: Op, model: Set<KType>): KType = if (model.isEmpty()) op.value else model.sorted()[index(op.a, model.size)]

    /** Returns the set to continue with, which some operations replace. */
    private fun apply(op: Op, set: KTypeHashSet, model: HashSet<KType>): KTypeHashSet {
        val v = op.value
        val others = listOf(v, K_ZERO, existing(op, model))
        when (op.kind) {
            Kind.ADD -> assertEquals(model.add(v), set.add(v))
            Kind.PLUS_ASSIGN -> {
                set += v
                model += v
            }
            Kind.ADD_ALL -> assertEquals(model.addAll(others), set.addAll(KTypeArray(3) { others[it] }))
            Kind.ADD_ALL_SET -> assertEquals(model.addAll(others), set.addAll(others.toKTypeHashSet()))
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
            Kind.REMOVE_ALL -> assertEquals(model.removeAll(others.toSet()), set.removeAll(others.toKTypeHashSet()))
            Kind.RETAIN_ALL -> if (index(op.a, 4) == 0) {
                val kept = model.sorted().filterIndexed { i, _ -> i % 3 != 0 }
                assertEquals(model.retainAll(kept.toSet()), set.retainAll(kept.toKTypeHashSet()))
            }
            Kind.REMOVE_IF -> if (index(op.a, 4) == 0) {
                assertEquals(model.removeIf { K_TO_INT(it) % 3 == 0 }, set.removeIf { K_TO_INT(it) % 3 == 0 })
            }
            Kind.CLEAR -> if (index(op.a, 10) == 0) {
                set.clear()
                model.clear()
            }
            Kind.ENSURE_CAPACITY -> set.ensureCapacity(index(op.a, 100))
            Kind.COPY_THEN_SWAP -> {
                val copy = set.copy()
                assertEquals(set, copy)
                return copy
            }
            Kind.PLUS_THEN_SWAP -> {
                model += others
                return set + others.toKTypeHashSet()
            }
            Kind.MINUS_THEN_SWAP -> {
                model -= v
                return set - v
            }
        }
        return set
    }

    private fun check(ops: List<Op>, fullCheckEvery: Int) {
        var set = KTypeHashSet(0)
        val model = HashSet<KType>()
        ops.forEachIndexed { step, op ->
            set = apply(op, set, model)
            assertEquals(model.size, set.size)
            assertEquals(model.isEmpty(), set.isEmpty())
            assertEquals(model.isNotEmpty(), set.isNotEmpty())
            assertEquals(op.value in model, op.value in set)
            assertEquals(K_ZERO in model, K_ZERO in set)
            if (step % fullCheckEvery == 0 || step == ops.size - 1) checkFully(set, model)
        }
    }

    private fun checkFully(set: KTypeHashSet, model: Set<KType>) {
        checkInvariants(set)
        for (x in model) assertTrue(x in set, "$x is missing")
        val iterated = ArrayList<KType>()
        for (x in set) iterated.add(x)
        assertEquals(model.sorted(), iterated.sorted())
        assertEquals(model.sorted(), set.toSortedArray().toList())
        assertEquals(model, set.toSet())
        assertEquals(model.hashCode(), set.hashCode())
        assertEquals(set, model.toKTypeHashSet())
    }

    /** Counts the table by hand. Every element being found is checked against the model. */
    private fun checkInvariants(set: KTypeHashSet) {
        val capacity = set.table.size
        assertEquals(0, capacity and (capacity - 1), "table size $capacity is not a power of two")
        val used = set.table.count { it.compareTo(K_ZERO) != 0 }
        assertEquals(set.size, used + (if (set.hasZero) 1 else 0))
        assertTrue(used < capacity, "a full table never ends a search")
    }

    @Test
    fun matchesHashSetUnderRandomOperations() {
        for (seed in TestConfig.seeds) {
            for (distribution in Distribution.entries) {
                for (domain in ValueDomain.entries) {
                    val ops = randomOps(seed, TestConfig.operations / 16, distribution, domain)
                    OperationRunner.run("KTypeHashSet $distribution $domain", seed, ops) { check(it, 20) }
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

    /** Adds and removes near the load limit, where runs are long and wrap past the end of the table. */
    @Test
    fun removalsKeepLongRunsSearchable() {
        for (seed in TestConfig.seeds) {
            val random = Random(seed)
            for (round in 0 until 50) {
                val set = KTypeHashSet(0)
                val model = HashSet<KType>()
                val limit = maxHashElements(64)
                repeat(400) {
                    val x = random.nextInt(limit * 2).toKType()
                    if (model.size < limit && random.nextBoolean()) assertEquals(model.add(x), set.add(x)) else assertEquals(model.remove(x), set.remove(x))
                    for (i in 0 until limit * 2) assertEquals(i.toKType() in model, i.toKType() in set)
                }
                checkFully(set, model)
            }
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
