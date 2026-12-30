// SPDX-License-Identifier: CC0-1.0
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A row of [size] bits, all clear at first. Unlike `java.util.BitSet`, it shifts, and it never grows.
 *
 * Shifts drop the bits that leave `0 until size`. Operations on two bit sets need the same [size].
 *
 * As with `Int`, `and`, `or`, `xor`, `shl` and `shr` all have the same precedence, so `a or b shl k` means
 * `(a or b) shl k`. Write the parentheses. They return a new bit set each time. In loops, use [orShiftLeft] and
 * the `*Assign` functions, which allocate nothing.
 */
class FixedBitSet private constructor(
    /** Bit `i` is bit `i % 64` of word `i / 64`. The bits of the last word from [size] on are always clear. */
    @JvmField internal val words: LongArray,
    /** The number of bits, set or not. [cardinality] counts the set ones. */
    val size: Int,
) {
    // The sum can pass Int.MAX_VALUE, and ushr still reads it as the unsigned number that it is.
    constructor(size: Int) : this(LongArray((checkNonNegativeSize(size) + 63) ushr 6), size)

    private fun checkIndex(index: Int) {
        if (index < 0 || index >= size) throwIndexOutOfBounds(index, size)
    }

    private fun checkSameSize(other: FixedBitSet) {
        if (size != other.size) throw IllegalArgumentException("Sizes differ: $size and ${other.size}")
    }

    private fun checkShift(distance: Int) {
        if (distance < 0) throw IllegalArgumentException("Negative shift: $distance")
    }

    /** Clears the bits past [size], which the other operations rely on. */
    private fun clearTail() {
        if (size != 0) words[words.size - 1] = words[words.size - 1] and (-1L ushr -size)
    }

    operator fun get(index: Int): Boolean {
        checkIndex(index)
        return (words[index shr 6] ushr index) and 1L != 0L
    }

    /** Returns whether the bit is set. Returns false outside `0 until size`, where [get] throws. */
    operator fun contains(index: Int): Boolean = index >= 0 && index < size && get(index)

    operator fun set(index: Int, value: Boolean) {
        if (value) set(index) else clear(index)
    }

    fun set(index: Int) {
        checkIndex(index)
        words[index shr 6] = words[index shr 6] or (1L shl index)
    }

    fun clear(index: Int) {
        checkIndex(index)
        words[index shr 6] = words[index shr 6] and (1L shl index).inv()
    }

    fun flip(index: Int) {
        checkIndex(index)
        words[index shr 6] = words[index shr 6] xor (1L shl index)
    }

    /** Sets the bits in `[from, to)`. */
    fun setRange(from: Int, to: Int) {
        checkRange(from, to, size)
        if (from == to) return
        val first = from shr 6
        val last = (to - 1) shr 6
        val firstMask = -1L shl from
        val lastMask = -1L ushr -to
        if (first == last) {
            words[first] = words[first] or (firstMask and lastMask)
            return
        }
        words[first] = words[first] or firstMask
        words.fill(-1L, first + 1, last)
        words[last] = words[last] or lastMask
    }

    /** Clears the bits in `[from, to)`. */
    fun clearRange(from: Int, to: Int) {
        checkRange(from, to, size)
        if (from == to) return
        val first = from shr 6
        val last = (to - 1) shr 6
        val firstMask = -1L shl from
        val lastMask = -1L ushr -to
        if (first == last) {
            words[first] = words[first] and (firstMask and lastMask).inv()
            return
        }
        words[first] = words[first] and firstMask.inv()
        words.fill(0L, first + 1, last)
        words[last] = words[last] and lastMask.inv()
    }

    /** Flips the bits in `[from, to)`. */
    fun flipRange(from: Int, to: Int) {
        checkRange(from, to, size)
        if (from == to) return
        val first = from shr 6
        val last = (to - 1) shr 6
        val firstMask = -1L shl from
        val lastMask = -1L ushr -to
        if (first == last) {
            words[first] = words[first] xor (firstMask and lastMask)
            return
        }
        words[first] = words[first] xor firstMask
        for (i in first + 1 until last) words[i] = words[i].inv()
        words[last] = words[last] xor lastMask
    }

    /** Clears every bit. */
    fun clear() {
        words.fill(0L)
    }

    /** Sets every bit. */
    fun fill() {
        words.fill(-1L)
        clearTail()
    }

    /** Moves bit `i` to `i + distance`. Returns a new bit set of the same [size]. */
    infix fun shl(distance: Int): FixedBitSet {
        val result = copy()
        result.shlAssign(distance)
        return result
    }

    /** Moves bit `i` to `i - distance`. Returns a new bit set of the same [size]. */
    infix fun shr(distance: Int): FixedBitSet {
        val result = copy()
        result.shrAssign(distance)
        return result
    }

    /** Moves bit `i` to `i + distance` in place. */
    fun shlAssign(distance: Int) {
        checkShift(distance)
        if (distance >= size) {
            clear()
            return
        }
        val skip = distance shr 6
        // Goes down, so that each word is read before it is overwritten.
        var i = words.size - 1
        while (i >= skip) {
            words[i] = shiftedLeftWord(i - skip, distance)
            i--
        }
        words.fill(0L, 0, skip)
        clearTail()
    }

    /** Moves bit `i` to `i - distance` in place. */
    fun shrAssign(distance: Int) {
        checkShift(distance)
        if (distance >= size) {
            clear()
            return
        }
        val skip = distance shr 6
        val end = words.size - skip
        for (i in 0 until end) {
            val from = i + skip
            val above = if (from + 1 < words.size) words[from + 1] else 0L
            // Two shifts, because `shl 64` would shift by 0.
            words[i] = (words[from] ushr distance) or (above shl 1 shl distance.inv())
        }
        words.fill(0L, end, words.size)
    }

    /** Same result as `b = b or (b shl distance)`, without allocating. One step of a subset sum. */
    fun orShiftLeft(distance: Int) {
        checkShift(distance)
        if (distance >= size) return
        val skip = distance shr 6
        // Goes down, so that each word is read before it is overwritten.
        var i = words.size - 1
        while (i >= skip) {
            words[i] = words[i] or shiftedLeftWord(i - skip, distance)
            i--
        }
        clearTail()
    }

    /** Returns word [from] shifted left by `distance % 64`, filled from the word below. */
    private fun shiftedLeftWord(from: Int, distance: Int): Long {
        val below = if (from > 0) words[from - 1] else 0L
        // Two shifts, because `ushr 64` would shift by 0.
        return (words[from] shl distance) or (below ushr 1 ushr distance.inv())
    }

    /** Returns a new bit set. */
    infix fun and(other: FixedBitSet): FixedBitSet {
        val result = copy()
        result.andAssign(other)
        return result
    }

    /** Returns a new bit set. */
    infix fun or(other: FixedBitSet): FixedBitSet {
        val result = copy()
        result.orAssign(other)
        return result
    }

    /** Returns a new bit set. */
    infix fun xor(other: FixedBitSet): FixedBitSet {
        val result = copy()
        result.xorAssign(other)
        return result
    }

    /** Returns a new bit set with every bit flipped. */
    fun inv(): FixedBitSet {
        val result = copy()
        result.invAssign()
        return result
    }

    fun andAssign(other: FixedBitSet) {
        checkSameSize(other)
        for (i in 0 until words.size) words[i] = words[i] and other.words[i]
    }

    fun orAssign(other: FixedBitSet) {
        checkSameSize(other)
        for (i in 0 until words.size) words[i] = words[i] or other.words[i]
    }

    fun xorAssign(other: FixedBitSet) {
        checkSameSize(other)
        for (i in 0 until words.size) words[i] = words[i] xor other.words[i]
    }

    /** Flips every bit in place. */
    fun invAssign() {
        for (i in 0 until words.size) words[i] = words[i].inv()
        clearTail()
    }

    /** Returns the number of set bits. Takes time in proportion to [size]. */
    fun cardinality(): Int {
        var count = 0
        for (word in words) count += word.countOneBits()
        return count
    }

    /** Returns whether no bit is set, whatever the [size]. */
    fun isEmpty(): Boolean {
        for (word in words) if (word != 0L) return false
        return true
    }

    /** Returns whether some bit is set. */
    fun isNotEmpty(): Boolean = !isEmpty()

    /** Returns whether some bit is set in both. */
    fun intersects(other: FixedBitSet): Boolean {
        checkSameSize(other)
        for (i in 0 until words.size) if (words[i] and other.words[i] != 0L) return true
        return false
    }

    /** Returns the first set bit at [from] or later, or -1. [from] may be [size] or more. */
    fun nextSetBit(from: Int): Int {
        if (from < 0) throwIndexOutOfBounds(from, size)
        if (from >= size) return -1
        var i = from shr 6
        var word = words[i] and (-1L shl from)
        while (word == 0L) {
            i++
            if (i == words.size) return -1
            word = words[i]
        }
        return (i shl 6) + word.countTrailingZeroBits()
    }

    /**
     * Returns the first clear bit at [from] or later, or [size] if there is none, as `java.util.BitSet` does.
     * So `nextClearBit(0)` is the smallest number missing from the set.
     */
    fun nextClearBit(from: Int): Int {
        if (from < 0) throwIndexOutOfBounds(from, size)
        if (from >= size) return size
        var i = from shr 6
        var word = words[i].inv() and (-1L shl from)
        while (word == 0L) {
            i++
            if (i == words.size) return size
            word = words[i].inv()
        }
        // The bits past the end are clear, so the first of them, which is bit `size`, stops the search.
        return (i shl 6) + word.countTrailingZeroBits()
    }

    /** Returns the last set bit at [from] or earlier, or -1. [from] may be -1, or [size] or more. */
    fun prevSetBit(from: Int): Int {
        if (from < -1) throwIndexOutOfBounds(from, size)
        val start = minOf(from, size - 1)
        if (start < 0) return -1
        var i = start shr 6
        var word = words[i] and (-1L ushr start.inv())
        while (word == 0L) {
            i--
            if (i < 0) return -1
            word = words[i]
        }
        return (i shl 6) + 63 - word.countLeadingZeroBits()
    }

    /** Returns the last clear bit at [from] or earlier, or -1. [from] may be -1, or [size] or more. */
    fun prevClearBit(from: Int): Int {
        if (from < -1) throwIndexOutOfBounds(from, size)
        val start = minOf(from, size - 1)
        if (start < 0) return -1
        var i = start shr 6
        var word = words[i].inv() and (-1L ushr start.inv())
        while (word == 0L) {
            i--
            if (i < 0) return -1
            word = words[i].inv()
        }
        return (i shl 6) + 63 - word.countLeadingZeroBits()
    }

    /** Visits the set bits in ascending order. [action] may change the bits: changes after the current bit are seen. */
    inline fun forEachSetBit(action: (Int) -> Unit) {
        var i = nextSetBit(0)
        while (i >= 0) {
            action(i)
            i = nextSetBit(i + 1)
        }
    }

    /**
     * Goes through the set bits in ascending order, and sees changes as [forEachSetBit] does.
     * Prefer [forEachSetBit] where the first run's allocation matters.
     */
    operator fun iterator(): IntIterator = SetBitIterator(this)

    private class SetBitIterator(private val bits: FixedBitSet) : IntIterator() {
        private var from = 0

        /** The bit to return next, or -1 if it is not looked up yet. Waiting for [hasNext] lets a loop body change it. */
        private var next = -1

        override fun hasNext(): Boolean {
            if (next < 0) next = bits.nextSetBit(from)
            return next >= 0
        }

        override fun nextInt(): Int {
            if (!hasNext()) throwEmpty()
            val result = next
            from = result + 1
            next = -1
            return result
        }
    }

    fun copy(): FixedBitSet = FixedBitSet(words.copyOf(), size)

    /** Returns the indices of the set bits in ascending order. */
    fun toIntArray(): IntArray {
        val result = IntArray(cardinality())
        var i = 0
        forEachSetBit { result[i++] = it }
        return result
    }

    /** Lists the indices of the set bits, such as `[0, 3]`. */
    override fun toString(): String = toIntArray().joinToString(", ", "[", "]")

    /** Only another FixedBitSet of the same [size] can be equal. */
    override fun equals(other: Any?): Boolean = other is FixedBitSet && size == other.size && words.contentEquals(other.words)

    override fun hashCode(): Int = 31 * size + words.contentHashCode()
}
