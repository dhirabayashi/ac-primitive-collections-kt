// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import java.math.BigInteger
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Compares FixedBitSet with a `BooleanArray` for elements, ranges and searches, and with a `BigInteger` for shifts
 * and bitwise operations.
 *
 * Expected values come from the models, never from the implementation.
 */
class FixedBitSetDifferentialTest {
    private data class Op(val kind: Kind, val a: Int, val b: Int, val seed: Long)

    private enum class Kind {
        SET, CLEAR, FLIP, ASSIGN, SET_RANGE, CLEAR_RANGE, FLIP_RANGE, CLEAR_ALL, FILL,
        SHL, SHR, SHL_ASSIGN, SHR_ASSIGN, OR_SHIFT_LEFT,
        AND, OR, XOR, INV, AND_ASSIGN, OR_ASSIGN, XOR_ASSIGN, INV_ASSIGN, REFILL,
    }

    private fun toBigInteger(model: BooleanArray): BigInteger {
        var result = BigInteger.ZERO
        for (i in model.indices) if (model[i]) result = result.setBit(i)
        return result
    }

    private fun toModel(value: BigInteger, size: Int) = BooleanArray(size) { value.testBit(it) }

    private fun toBits(model: BooleanArray): FixedBitSet {
        val result = FixedBitSet(model.size)
        for (i in model.indices) if (model[i]) result.set(i)
        return result
    }

    private fun shifts(size: Int) =
        listOf(0, 1, 2, 31, 32, 63, 64, 65, 127, 128, 129, size - 1, size, size + 1, Int.MAX_VALUE).filter { it >= 0 }.distinct()

    /** Sparse, dense, and even fillings. */
    private fun randomModel(random: Random, size: Int): BooleanArray {
        val percent = listOf(2, 50, 98)[random.nextInt(3)]
        return BooleanArray(size) { random.nextInt(100) < percent }
    }

    /** Large shifts would build a huge number, and lose every bit anyway. */
    private fun shiftLeft(model: BooleanArray, k: Int) = toModel(toBigInteger(model).shiftLeft(minOf(k, model.size)), model.size)

    private fun shiftRight(model: BooleanArray, k: Int) = toModel(toBigInteger(model).shiftRight(k), model.size)

    private fun or(a: BooleanArray, b: BooleanArray) = toModel(toBigInteger(a).or(toBigInteger(b)), a.size)

    /** Returns the bit set and the model to continue with, which some operations replace. */
    private fun apply(op: Op, bits: FixedBitSet, model: BooleanArray): Pair<FixedBitSet, BooleanArray> {
        val size = model.size
        val i = Math.floorMod(op.a, size)
        val to = i + Math.floorMod(op.b, size - i + 1)
        val k = shifts(size).let { it[Math.floorMod(op.a, it.size)] }
        val otherModel = randomModel(Random(op.seed), size)
        val other = toBits(otherModel)
        fun both(f: (BigInteger, BigInteger) -> BigInteger) = toModel(f(toBigInteger(model), toBigInteger(otherModel)), size)
        val inverted = BooleanArray(size) { !model[it] }
        when (op.kind) {
            Kind.SET -> bits.set(i).also { model[i] = true }
            Kind.CLEAR -> bits.clear(i).also { model[i] = false }
            Kind.FLIP -> bits.flip(i).also { model[i] = !model[i] }
            Kind.ASSIGN -> (op.b % 2 == 0).let {
                bits[i] = it
                model[i] = it
            }
            Kind.SET_RANGE -> bits.setRange(i, to).also { for (j in i until to) model[j] = true }
            Kind.CLEAR_RANGE -> bits.clearRange(i, to).also { for (j in i until to) model[j] = false }
            Kind.FLIP_RANGE -> bits.flipRange(i, to).also { for (j in i until to) model[j] = !model[j] }
            Kind.CLEAR_ALL -> bits.clear().also { model.fill(false) }
            Kind.FILL -> bits.fill().also { model.fill(true) }
            Kind.SHL -> return bits.shl(k) to shiftLeft(model, k)
            Kind.SHR -> return bits.shr(k) to shiftRight(model, k)
            Kind.SHL_ASSIGN -> return bits.also { it.shlAssign(k) } to shiftLeft(model, k)
            Kind.SHR_ASSIGN -> return bits.also { it.shrAssign(k) } to shiftRight(model, k)
            Kind.OR_SHIFT_LEFT -> return bits.also { it.orShiftLeft(k) } to or(model, shiftLeft(model, k))
            Kind.AND -> return (bits and other) to both(BigInteger::and)
            Kind.OR -> return (bits or other) to both(BigInteger::or)
            Kind.XOR -> return (bits xor other) to both(BigInteger::xor)
            Kind.INV -> return bits.inv() to inverted
            Kind.AND_ASSIGN -> return bits.also { it.andAssign(other) } to both(BigInteger::and)
            Kind.OR_ASSIGN -> return bits.also { it.orAssign(other) } to both(BigInteger::or)
            Kind.XOR_ASSIGN -> return bits.also { it.xorAssign(other) } to both(BigInteger::xor)
            Kind.INV_ASSIGN -> return bits.also { it.invAssign() } to inverted
            Kind.REFILL -> return other to otherModel
        }
        return bits to model
    }

    private fun checkFully(bits: FixedBitSet, model: BooleanArray) {
        val size = model.size
        val expected = model.indices.filter { model[it] }
        assertEquals(size, bits.size)
        assertEquals((size + 63) / 64, bits.words.size)
        if (size % 64 != 0) assertEquals(0L, bits.words.last() ushr (size % 64), "bits past the end are set")
        assertEquals(expected, bits.toIntArray().toList())
        assertEquals(expected, bits.iterator().asSequence().toList())
        assertEquals(expected.size, bits.cardinality())
        assertEquals(expected.isEmpty(), bits.isEmpty())
        assertEquals(expected.isNotEmpty(), bits.isNotEmpty())
        assertEquals(expected.toString(), bits.toString())
        assertEquals(toBits(model), bits)
        assertEquals(toBits(model).hashCode(), bits.hashCode())
        for (i in 0 until size) {
            assertEquals(model[i], bits[i])
            assertEquals(model[i], i in bits)
        }
    }

    private fun checkSearches(bits: FixedBitSet, model: BooleanArray) {
        val size = model.size
        for (i in 0..size) {
            assertEquals((i until size).firstOrNull { model[it] } ?: -1, bits.nextSetBit(i), "nextSetBit($i)")
            assertEquals((i until size).firstOrNull { !model[it] } ?: size, bits.nextClearBit(i), "nextClearBit($i)")
            assertEquals((minOf(i, size - 1) downTo 0).firstOrNull { model[it] } ?: -1, bits.prevSetBit(i), "prevSetBit($i)")
            assertEquals((minOf(i, size - 1) downTo 0).firstOrNull { !model[it] } ?: -1, bits.prevClearBit(i), "prevClearBit($i)")
        }
    }

    @Test
    fun matchesTheModelsUnderRandomOperations() {
        for (seed in TestConfig.seeds) for (size in SIZES) {
            val random = Random(seed * 1000 + size)
            val ops = List(TestConfig.operations / 16) {
                Op(Kind.entries[random.nextInt(Kind.entries.size)], random.nextInt(), random.nextInt(), random.nextLong())
            }
            OperationRunner.run("FixedBitSet of $size", seed, ops) { list ->
                var state = FixedBitSet(size) to BooleanArray(size)
                list.forEachIndexed { step, op ->
                    state = apply(op, state.first, state.second)
                    checkFully(state.first, state.second)
                    if (step % 20 == 0) checkSearches(state.first, state.second)
                }
            }
        }
    }

    @Test
    fun everyShiftMatches() {
        val random = Random(1)
        for (size in SIZES) for (model in listOf(BooleanArray(size) { true }, randomModel(random, size), randomModel(random, size))) {
            for (k in (0..size + 65) + Int.MAX_VALUE) {
                val bits = toBits(model)
                checkFully(bits shl k, shiftLeft(model, k))
                checkFully(bits shr k, shiftRight(model, k))
                checkFully(bits, model)
                bits.orShiftLeft(k)
                checkFully(bits, or(model, shiftLeft(model, k)))
            }
        }
    }

    @Test
    fun everyRangeMatches() {
        val random = Random(2)
        for (size in listOf(1, 64, 65, 130, 193)) {
            val model = randomModel(random, size)
            for (from in 0..size) for (to in from..size) {
                fun check(change: (FixedBitSet) -> Unit, expected: (Boolean) -> Boolean) {
                    val bits = toBits(model)
                    change(bits)
                    assertEquals(toBits(BooleanArray(size) { if (it in from until to) expected(model[it]) else model[it] }), bits, "[$from, $to) of $size")
                }
                check({ it.setRange(from, to) }) { true }
                check({ it.clearRange(from, to) }) { false }
                check({ it.flipRange(from, to) }) { !it }
            }
        }
    }

    /** One set or clear bit at every position, so that each search crosses every word boundary. */
    @Test
    fun searchesFindALoneBit() {
        for (size in SIZES) for (i in 0 until size) {
            val model = BooleanArray(size) { it == i }
            checkSearches(toBits(model), model)
            val inverted = BooleanArray(size) { it != i }
            checkSearches(toBits(inverted), inverted)
        }
    }

    @Test
    fun intersectsMatches() {
        for (size in SIZES) for (i in 0 until size) for (j in 0 until size) {
            val a = FixedBitSet(size).also { it.set(i) }
            val b = FixedBitSet(size).also { it.set(j) }
            assertEquals(i == j, a.intersects(b))
        }
    }

    private companion object {
        val SIZES = listOf(1, 2, 63, 64, 65, 127, 128, 129, 200)
    }
}
