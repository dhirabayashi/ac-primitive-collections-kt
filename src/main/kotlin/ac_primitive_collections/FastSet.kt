// SPDX-License-Identifier: CC0-1.0
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A sorted set of the integers in `0 until limit`, empty at first. Its functions mean what those of `IntTreeSet` do,
 * but adding, removing and searching look at a few words only: there are at most 6 levels, one per 6 bits of [limit].
 * It has no order statistics such as `kth` and `rank`.
 *
 * It takes about `limit / 8` bytes however few the elements are. Compress the coordinates if they are large.
 *
 * Only [add] and `+=` reject values outside `0 until limit`. Such a value is never in the set, so the other functions
 * accept it: `floor(x - 1)` and `ceiling(x + 1)` need no check at the ends.
 */
class FastSet(
    /** Elements are less than this. */
    val limit: Int,
) {
    /**
     * Bit `i` of level 0 is the element `i`. Bit `i` of any other level tells whether word `i` of the level below
     * has a set bit. The last level is a single word.
     */
    private val levels: Array<LongArray>

    /** The number of elements. */
    var size: Int = 0
        private set

    init {
        // The sum can pass Int.MAX_VALUE, and ushr still reads it as the unsigned number that it is.
        // Even for a limit of 0, level 0 has a word, so that there is always a last level.
        val bottom = maxOf((checkNonNegativeSize(limit) + 63) ushr 6, 1)
        var count = 1
        var words = bottom
        while (words > 1) {
            words = (words + 63) ushr 6
            count++
        }
        words = bottom
        levels = Array(count) {
            val level = LongArray(words)
            words = (words + 63) ushr 6
            level
        }
    }

    fun isEmpty(): Boolean = size == 0
    fun isNotEmpty(): Boolean = size != 0

    /** Returns whether the value is in the set. Returns false outside `0 until limit`. */
    operator fun contains(value: Int): Boolean =
        value >= 0 && value < limit && (levels[0][value shr 6] ushr value) and 1L != 0L

    /** Returns whether the value was added, which is false if it was already there. */
    fun add(value: Int): Boolean {
        if (value < 0 || value >= limit) throwIndexOutOfBounds(value, limit)
        if (value in this) return false
        size++
        var i = value
        for (words in levels) {
            val word = words[i shr 6]
            words[i shr 6] = word or (1L shl i)
            // The levels above already know that this word has a set bit.
            if (word != 0L) return true
            i = i shr 6
        }
        return true
    }

    /** Returns whether the value was removed, which is false if it was not there. */
    fun remove(value: Int): Boolean {
        if (value !in this) return false
        size--
        var i = value
        for (words in levels) {
            val word = words[i shr 6] and (1L shl i).inv()
            words[i shr 6] = word
            if (word != 0L) return true
            i = i shr 6
        }
        return true
    }

    operator fun plusAssign(value: Int) {
        add(value)
    }

    operator fun minusAssign(value: Int) {
        remove(value)
    }

    /** Removes every element. Takes time in proportion to [limit]. */
    fun clear() {
        for (words in levels) words.fill(0L)
        size = 0
    }

    /** Adds every integer in `0 until limit`, 64 at a time. */
    fun fill() {
        if (limit == 0) return
        var bits = limit
        for (words in levels) {
            words.fill(-1L)
            words[words.size - 1] = -1L ushr -bits
            bits = words.size
        }
        size = limit
    }

    // ---- Both ends. The `poll` functions remove what they return. ----

    fun first(): Int = if (size == 0) throwEmpty() else atLeast(0)
    fun last(): Int = if (size == 0) throwEmpty() else atMost(limit)
    fun firstOrDefault(default: Int): Int = if (size == 0) default else first()
    fun lastOrDefault(default: Int): Int = if (size == 0) default else last()
    inline fun firstOrElse(default: () -> Int): Int = if (isEmpty()) default() else first()
    inline fun lastOrElse(default: () -> Int): Int = if (isEmpty()) default() else last()

    fun pollFirst(): Int {
        val result = first()
        remove(result)
        return result
    }

    fun pollLast(): Int {
        val result = last()
        remove(result)
        return result
    }

    fun pollFirstOrDefault(default: Int): Int = if (size == 0) default else pollFirst()
    fun pollLastOrDefault(default: Int): Int = if (size == 0) default else pollLast()
    inline fun pollFirstOrElse(default: () -> Int): Int = if (isEmpty()) default() else pollFirst()
    inline fun pollLastOrElse(default: () -> Int): Int = if (isEmpty()) default() else pollLast()

    // ---- Neighbors of a value, which need not be in the set, nor in `0 until limit` ----

    /** Returns the greatest element that is at most [value]. */
    fun floor(value: Int): Int = orThrow(atMost(value))

    /** Returns the least element that is at least [value]. */
    fun ceiling(value: Int): Int = orThrow(atLeast(value))

    /** Returns the greatest element that is less than [value]. */
    fun lower(value: Int): Int = orThrow(below(value))

    /** Returns the least element that is greater than [value]. */
    fun higher(value: Int): Int = orThrow(above(value))

    fun hasFloor(value: Int): Boolean = atMost(value) >= 0
    fun hasCeiling(value: Int): Boolean = atLeast(value) >= 0
    fun hasLower(value: Int): Boolean = below(value) >= 0
    fun hasHigher(value: Int): Boolean = above(value) >= 0

    fun floorOrDefault(value: Int, default: Int): Int = floorOrElse(value) { default }
    fun ceilingOrDefault(value: Int, default: Int): Int = ceilingOrElse(value) { default }
    fun lowerOrDefault(value: Int, default: Int): Int = lowerOrElse(value) { default }
    fun higherOrDefault(value: Int, default: Int): Int = higherOrElse(value) { default }

    inline fun floorOrElse(value: Int, default: () -> Int): Int {
        val found = atMost(value)
        return if (found < 0) default() else found
    }

    inline fun ceilingOrElse(value: Int, default: () -> Int): Int {
        val found = atLeast(value)
        return if (found < 0) default() else found
    }

    inline fun lowerOrElse(value: Int, default: () -> Int): Int {
        val found = below(value)
        return if (found < 0) default() else found
    }

    inline fun higherOrElse(value: Int, default: () -> Int): Int {
        val found = above(value)
        return if (found < 0) default() else found
    }

    private fun orThrow(found: Int): Int = if (found < 0) throw NoSuchElementException("No such element") else found

    /** Returns the least element that is at least [value], or -1. */
    @PublishedApi
    internal fun atLeast(value: Int): Int {
        if (value >= limit) return -1
        var i = maxOf(value, 0)
        for (level in 0 until levels.size) {
            val words = levels[level]
            if (i shr 6 == words.size) return -1
            val word = words[i shr 6] ushr i
            if (word != 0L) return firstUnder(level, i + word.countTrailingZeroBits())
            // This word has nothing more, so look for a later one in the level above.
            i = (i shr 6) + 1
        }
        return -1
    }

    /** Returns the greatest element that is at most [value], or -1. */
    @PublishedApi
    internal fun atMost(value: Int): Int {
        var i = minOf(value, limit - 1)
        var level = 0
        // The last level is a single word, so this ends there at the latest.
        while (i >= 0) {
            val word = levels[level][i shr 6] shl i.inv()
            if (word != 0L) return lastUnder(level, i - word.countLeadingZeroBits())
            i = (i shr 6) - 1
            level++
        }
        return -1
    }

    /** Like [atMost], without [value] itself. `value - 1` would overflow for the least `Int`. */
    @PublishedApi
    internal fun below(value: Int): Int = if (value <= 0) -1 else atMost(value - 1)

    /** Like [atLeast], without [value] itself. `value + 1` would overflow for the greatest `Int`. */
    @PublishedApi
    internal fun above(value: Int): Int = if (value >= limit) -1 else atLeast(value + 1)

    /** Goes down from a set bit of a level to the least element that it covers. */
    private fun firstUnder(level: Int, bit: Int): Int {
        var i = bit
        for (l in level - 1 downTo 0) i = (i shl 6) + levels[l][i].countTrailingZeroBits()
        return i
    }

    /** Goes down from a set bit of a level to the greatest element that it covers. */
    private fun lastUnder(level: Int, bit: Int): Int {
        var i = bit
        for (l in level - 1 downTo 0) i = (i shl 6) + 63 - levels[l][i].countLeadingZeroBits()
        return i
    }

    // ---- Loops ----

    /** Visits every element in ascending order. [action] may change the set: changes after the current element are seen. */
    inline fun forEach(action: (Int) -> Unit) {
        var i = atLeast(0)
        while (i >= 0) {
            action(i)
            i = above(i)
        }
    }

    /** Like [forEach], in descending order. The changes that are seen are those before the current element. */
    inline fun forEachDescending(action: (Int) -> Unit) {
        var i = atMost(limit)
        while (i >= 0) {
            action(i)
            i = below(i)
        }
    }

    /** Like [forEach], for the elements from [from] to [to], both included. [from] must not be greater than [to]. */
    inline fun forEachInRange(from: Int, to: Int, action: (Int) -> Unit) {
        forEachInRange(from, to, true, true, action)
    }

    // Not default arguments: those of an inline function leave a method that boxes.
    inline fun forEachInRange(from: Int, to: Int, fromInclusive: Boolean, toInclusive: Boolean, action: (Int) -> Unit) {
        val last = lastInRange(from, to, toInclusive)
        var i = if (fromInclusive) atLeast(from) else above(from)
        while (i in 0..last) {
            action(i)
            i = above(i)
        }
    }

    /** Returns the greatest value that the range allows, or -1 if it allows none. */
    @PublishedApi
    internal fun lastInRange(from: Int, to: Int, toInclusive: Boolean): Int {
        if (from > to) throw IllegalArgumentException("Invalid range: from $from to $to")
        return if (toInclusive) to else maxOf(to, 0) - 1
    }

    /**
     * Goes through the elements in ascending order, and sees changes as [forEach] does.
     * Prefer [forEach] where the first run's allocation matters.
     */
    operator fun iterator(): IntIterator = FastSetIterator(this)

    private class FastSetIterator(private val set: FastSet) : IntIterator() {
        private var from = 0

        /** The element to return next, or -1 if it is not looked up yet. Waiting for [hasNext] lets a loop body change it. */
        private var next = -1

        override fun hasNext(): Boolean {
            if (next < 0) next = set.atLeast(from)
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

    // ---- Other results ----

    fun copy(): FastSet {
        val result = FastSet(limit)
        for (level in 0 until levels.size) levels[level].copyInto(result.levels[level])
        result.size = size
        return result
    }

    /** Ascending. */
    fun toIntArray(): IntArray {
        val result = IntArray(size)
        var i = 0
        forEach { result[i++] = it }
        return result
    }

    /** Lists the elements, such as `[0, 3]`. */
    override fun toString(): String = toIntArray().joinToString(", ", "[", "]")

    /** Only another FastSet of the same [limit] can be equal. */
    override fun equals(other: Any?): Boolean =
        other is FastSet && limit == other.limit && levels[0].contentEquals(other.levels[0])

    override fun hashCode(): Int = 31 * limit + levels[0].contentHashCode()
}
