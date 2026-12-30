// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import java.util.TreeSet
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** Compares FastSet with a `java.util.TreeSet`. Expected values come from the model, never from the implementation. */
class FastSetDifferentialTest {
    private data class Op(val kind: Kind, val value: Int)

    private enum class Kind { ADD, REMOVE, REMOVE_NEAREST, POLL_FIRST, POLL_LAST, CLEAR, FILL, COPY }

    /** Sizes on both sides of each word and level boundary: 64, 64^2 and 64^3. */
    private companion object {
        val SMALL_LIMITS = listOf(1, 2, 63, 64, 65, 128, 129, 200)
        val LARGE_LIMITS = listOf(4095, 4096, 4097, 8192, 262143, 262144, 262145, 1_000_000)
    }

    private fun checkNeighbors(set: FastSet, model: TreeSet<Int>, value: Int) {
        assertEquals(value in model, value in set, "$value in set")
        assertEquals(model.floor(value) ?: -1, set.floorOrDefault(value, -1), "floor($value)")
        assertEquals(model.ceiling(value) ?: -1, set.ceilingOrDefault(value, -1), "ceiling($value)")
        assertEquals(model.lower(value) ?: -1, set.lowerOrDefault(value, -1), "lower($value)")
        assertEquals(model.higher(value) ?: -1, set.higherOrDefault(value, -1), "higher($value)")
        assertEquals(model.floor(value) != null, set.hasFloor(value))
        assertEquals(model.ceiling(value) != null, set.hasCeiling(value))
        assertEquals(model.lower(value) != null, set.hasLower(value))
        assertEquals(model.higher(value) != null, set.hasHigher(value))
    }

    private fun checkFully(set: FastSet, model: TreeSet<Int>) {
        val expected = model.toList()
        assertEquals(expected.size, set.size)
        assertEquals(expected.isEmpty(), set.isEmpty())
        assertEquals(expected, set.toIntArray().toList())
        assertEquals(expected, set.iterator().asSequence().toList())
        val descending = ArrayList<Int>()
        set.forEachDescending { descending.add(it) }
        assertEquals(expected.reversed(), descending)
        assertEquals(expected.firstOrNull() ?: -1, set.firstOrDefault(-1))
        assertEquals(expected.lastOrNull() ?: -1, set.lastOrDefault(-1))
    }

    /** Returns the set to continue with, which a copy replaces. */
    private fun apply(op: Op, set: FastSet, model: TreeSet<Int>): FastSet {
        when (op.kind) {
            Kind.ADD -> assertEquals(model.add(op.value), set.add(op.value))
            Kind.REMOVE -> assertEquals(model.remove(op.value), set.remove(op.value))
            Kind.REMOVE_NEAREST -> model.ceiling(op.value)?.let {
                assertEquals(it, set.ceiling(op.value))
                model.remove(it)
                assertEquals(true, set.remove(it))
            }
            Kind.POLL_FIRST -> assertEquals(model.pollFirst() ?: -1, set.pollFirstOrDefault(-1))
            Kind.POLL_LAST -> assertEquals(model.pollLast() ?: -1, set.pollLastOrDefault(-1))
            Kind.CLEAR -> set.clear().also { model.clear() }
            Kind.FILL -> set.fill().also { for (i in 0 until set.limit) model.add(i) }
            Kind.COPY -> return set.copy().also { assertEquals(set, it) }
        }
        return set
    }

    /** Mostly single elements. Emptying and filling the set are rare, so that it spends its time in between. */
    private fun randomKind(random: Random, removePercent: Int): Kind {
        val rare = random.nextInt(400)
        if (rare < 3) return listOf(Kind.CLEAR, Kind.FILL, Kind.COPY)[rare]
        if (random.nextInt(100) >= removePercent) return Kind.ADD
        return listOf(Kind.REMOVE, Kind.REMOVE_NEAREST, Kind.REMOVE_NEAREST, Kind.POLL_FIRST, Kind.POLL_LAST)[random.nextInt(5)]
    }

    @Test
    fun matchesTheModelUnderRandomOperations() {
        for (seed in TestConfig.seeds) for (limit in SMALL_LIMITS) for (removePercent in listOf(30, 50, 70)) {
            val random = Random(seed * 1000 + limit + removePercent)
            val ops = List(TestConfig.operations / 16) { Op(randomKind(random, removePercent), random.nextInt(limit)) }
            OperationRunner.run("FastSet of $limit", seed, ops) { list ->
                var set = FastSet(limit)
                val model = TreeSet<Int>()
                list.forEachIndexed { step, op ->
                    set = apply(op, set, model)
                    checkNeighbors(set, model, op.value)
                    if (step % 20 == 0) {
                        checkFully(set, model)
                        for (v in -1..limit) checkNeighbors(set, model, v)
                    }
                }
            }
        }
    }

    /** Sparse sets, where searches go up several levels. */
    @Test
    fun matchesTheModelWithSeveralLevels() {
        for (seed in TestConfig.seeds) for (limit in LARGE_LIMITS) {
            val random = Random(seed * 1000 + limit)
            val ops = List(TestConfig.operations / 16) {
                val kind = randomKind(random, 50)
                Op(if (kind == Kind.FILL) Kind.ADD else kind, random.nextInt(limit))
            }
            OperationRunner.run("FastSet of $limit", seed, ops) { list ->
                var set = FastSet(limit)
                val model = TreeSet<Int>()
                list.forEachIndexed { step, op ->
                    set = apply(op, set, model)
                    checkNeighbors(set, model, op.value)
                    if (step % 20 == 0) checkFully(set, model)
                }
            }
        }
    }

    /** After filling, every level must agree, so removing down to nothing must keep every search right. */
    @Test
    fun fillMatchesAtEveryBoundary() {
        for (limit in SMALL_LIMITS + listOf(4095, 4096, 4097, 8192)) {
            val set = FastSet(limit).also { it.fill() }
            val model = TreeSet((0 until limit).toList())
            checkFully(set, model)
            for (v in (0 until limit).shuffled(Random(limit))) {
                assertEquals(model.remove(v), set.remove(v))
                checkNeighbors(set, model, v)
            }
            checkFully(set, model)
        }
    }

    /** A lone element at each boundary, searched from around every boundary. */
    @Test
    fun searchesFindALoneElement() {
        for (limit in SMALL_LIMITS + LARGE_LIMITS) {
            val points = listOf(0, 1, 63, 64, 65, 4095, 4096, 4097, 262143, 262144, limit - 2, limit - 1).filter { it in 0 until limit }.distinct()
            for (element in points) {
                val set = FastSet(limit).also { it.add(element) }
                val model = TreeSet(listOf(element))
                for (v in points + listOf(-1, limit, limit + 1)) checkNeighbors(set, model, v)
            }
        }
    }

    @Test
    fun rangesMatch() {
        for (limit in listOf(1, 65, 130)) {
            val random = Random(limit)
            val model = TreeSet((0 until limit).filter { random.nextInt(3) == 0 })
            val set = FastSet(limit).also { s -> for (v in model) s.add(v) }
            for (from in -1..limit + 1) for (to in from..limit + 1) for (mask in 0..3) {
                val fromInclusive = mask and 1 != 0
                val toInclusive = mask and 2 != 0
                val actual = ArrayList<Int>()
                set.forEachInRange(from, to, fromInclusive, toInclusive) { actual.add(it) }
                val expected = model.filter { (it > from || fromInclusive && it == from) && (it < to || toInclusive && it == to) }
                assertEquals(expected, actual, "$from to $to, $fromInclusive, $toInclusive")
            }
        }
    }
}
