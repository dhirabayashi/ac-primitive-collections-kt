// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeHashSet.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A hash set of Long that never boxes its elements. Replaces `HashSet<Long>`.
 *
 * The iteration order is unspecified. Use [toSortedArray] where the order matters.
 *
 * `s + x` copies the whole set, so a loop of `s = s + x` is O(n^2). Use `+=` in loops, and declare the
 * set with `val`, because `s += x` on a `var` is ambiguous between `plus` and `plusAssign`.
 *
 * The constructor argument is a number of elements to reserve room for: `LongHashSet(3)` is empty.
 *
 * In a heap the size of the judge's, about 920 MiB, a set has room to grow to 16 million elements, and to reserve
 * 33 million in the constructor. A type with fewer values, such as `Char`, never needs that many.
 */
class LongHashSet private constructor(
    /** Open addressing with linear probing. The size is a power of two, and `0L` marks an empty slot. */
    @JvmField internal var table: LongArray,
    /** Whether the set holds `0L`, which [table] cannot. */
    @JvmField internal var hasZero: Boolean,
    private var length: Int,
    private var salt: Long,
) {
    /** Counts changes, so that iteration can fail instead of skipping or repeating elements. */
    @JvmField
    @PublishedApi
    internal var modCount: Int = 0

    constructor(initialCapacity: Int = DEFAULT_CAPACITY) : this(initialCapacity, nextHashSalt())

    /** [salt] decides where the elements go, until [clear]. Pass one only to get away from keys made to collide. */
    constructor(initialCapacity: Int, salt: Long) :
        this(LongArray(hashTableSize(checkHashInitialCapacity(initialCapacity).toLong())), false, 0, salt)

    val size: Int get() = length

    fun isEmpty(): Boolean = length == 0
    fun isNotEmpty(): Boolean = length != 0

    private fun homeOf(value: Long, mask: Int): Int = hashSlot(value, salt, mask)

    /** Returns the slot of [value], which is not `0L`, or `inv()` of the empty slot where it would go. */
    private fun findSlot(value: Long): Int {
        val t = table
        val mask = t.size - 1
        var i = homeOf(value, mask)
        while (true) {
            val x = t[i]
            if ((x == 0L)) return i.inv()
            if ((x == value)) return i
            i = (i + 1) and mask
        }
    }

    operator fun contains(value: Long): Boolean = if ((value == 0L)) hasZero else findSlot(value) >= 0

    /** Returns whether [value] was new. */
    fun add(value: Long): Boolean {
        if ((value == 0L)) {
            if (hasZero) return false
            hasZero = true
        } else {
            var slot = findSlot(value)
            if (slot >= 0) return false
            if (length >= maxHashElements(table.size)) {
                rehash(hashTableSize(length + 1L))
                slot = findSlot(value)
            }
            table[slot.inv()] = value
        }
        length++
        modCount++
        return true
    }

    /** Returns whether [value] was in the set. */
    fun remove(value: Long): Boolean {
        if ((value == 0L)) {
            if (!hasZero) return false
            hasZero = false
        } else {
            val slot = findSlot(value)
            if (slot < 0) return false
            closeGap(slot)
        }
        length--
        modCount++
        return true
    }

    /** Moves later elements of the same run back, so that no search stops early at [slot]. */
    private fun closeGap(slot: Int) {
        val t = table
        val mask = t.size - 1
        var gap = slot
        var i = (gap + 1) and mask
        while (!(t[i] == 0L)) {
            // The element may move only if its home is not after the gap.
            if (((i - homeOf(t[i], mask)) and mask) >= ((i - gap) and mask)) {
                t[gap] = t[i]
                gap = i
            }
            i = (i + 1) and mask
        }
        t[gap] = 0L
    }

    private fun rehash(newSize: Int) {
        val old = table
        val mask = newSize - 1
        val t = LongArray(newSize)
        for (x in old) {
            if ((x == 0L)) continue
            var i = homeOf(x, mask)
            while (!(t[i] == 0L)) i = (i + 1) and mask
            t[i] = x
        }
        table = t
        modCount++
    }

    /** Makes room for [minCapacity] elements in total. */
    fun ensureCapacity(minCapacity: Int) {
        if (minCapacity > maxHashElements(table.size)) rehash(hashTableSize(minCapacity.toLong()))
    }

    /** Keeps the capacity, so this takes time in proportion to it and not to [size]. */
    fun clear() {
        table.fill(0L)
        hasZero = false
        length = 0
        // A copy shares its salt with the original, and filling it from the original again would be slow.
        salt = nextHashSalt()
        modCount++
    }

    operator fun plusAssign(value: Long) {
        add(value)
    }

    operator fun plusAssign(other: LongHashSet) {
        addAll(other)
    }

    operator fun minusAssign(value: Long) {
        remove(value)
    }

    operator fun minusAssign(other: LongHashSet) {
        removeAll(other)
    }

    /** Returns whether the set changed. */
    fun addAll(values: LongArray): Boolean {
        val before = length
        for (x in values) add(x)
        return length != before
    }

    /** Returns whether the set changed. */
    fun addAll(other: LongHashSet): Boolean {
        val before = length
        ensureCapacity(other.length)
        other.forEach { add(it) }
        return length != before
    }

    /** Returns whether the set changed. */
    fun removeAll(other: LongHashSet): Boolean {
        // Goes through the smaller set. This also covers `s.removeAll(s)`, which must not change what it iterates.
        if (other.length >= length) return removeIf { it in other }
        val before = length
        other.forEach { remove(it) }
        return length != before
    }

    /** Keeps only the elements that are also in [other]. Returns whether the set changed. */
    fun retainAll(other: LongHashSet): Boolean = removeIf { it !in other }

    fun containsAll(other: LongHashSet): Boolean {
        other.forEach { if (it !in this) return false }
        return true
    }

    /** Removes the elements that match. Copies the elements first. Returns whether the set changed. */
    inline fun removeIf(predicate: (Long) -> Boolean): Boolean {
        val before = size
        for (x in toLongArray()) {
            val expected = modCount
            val matches = predicate(x)
            if (modCount != expected) throwConcurrentModification()
            if (matches) remove(x)
        }
        return size != before
    }

    /** Returns the next slot in use after [slot], or -1. Start with -1. The slot past the table stands for `0L`. */
    @PublishedApi
    internal fun nextSlot(slot: Int): Int {
        val t = table
        var i = slot + 1
        while (i < t.size) {
            if (!(t[i] == 0L)) return i
            i++
        }
        return if (i == t.size && hasZero) i else -1
    }

    @PublishedApi
    internal fun valueAt(slot: Int): Long = if (slot == table.size) 0L else table[slot]

    /** Visits every element in no particular order. Changing the set from [action] throws `ConcurrentModificationException`. */
    inline fun forEach(action: (Long) -> Unit) {
        val expected = modCount
        var slot = nextSlot(-1)
        while (slot >= 0) {
            action(valueAt(slot))
            if (modCount != expected) throwConcurrentModification()
            slot = nextSlot(slot)
        }
    }

    /** Fails fast if the set changes. Prefer [forEach] where the first run's allocation matters. */
    operator fun iterator(): LongIterator = HashSetIterator(this)

    private class HashSetIterator(private val set: LongHashSet) : LongIterator() {
        private val expected = set.modCount
        private var slot = set.nextSlot(-1)

        /** Checks at the end, where a change on the last element would otherwise look like a finished loop. */
        override fun hasNext(): Boolean {
            if (slot >= 0) return true
            if (set.modCount != expected) throwConcurrentModification()
            return false
        }

        override fun nextLong(): Long {
            if (set.modCount != expected) throwConcurrentModification()
            if (slot < 0) throwEmpty()
            val value = set.valueAt(slot)
            slot = set.nextSlot(slot)
            return value
        }
    }

    /** Returns a new set. */
    operator fun plus(value: Long): LongHashSet {
        val result = copy()
        result.add(value)
        return result
    }

    operator fun plus(other: LongHashSet): LongHashSet = union(other)

    operator fun minus(value: Long): LongHashSet {
        val result = copy()
        result.remove(value)
        return result
    }

    operator fun minus(other: LongHashSet): LongHashSet = subtract(other)

    /** Returns a new set of the elements in either set. */
    infix fun union(other: LongHashSet): LongHashSet {
        val result = copy()
        result.addAll(other)
        return result
    }

    /** Returns a new set of the elements in both sets. */
    infix fun intersect(other: LongHashSet): LongHashSet {
        if (other.length < length) return other.intersect(this)
        val result = LongHashSet()
        forEach { if (it in other) result.add(it) }
        return result
    }

    /** Returns a new set of the elements that are not in [other]. */
    infix fun subtract(other: LongHashSet): LongHashSet {
        val result = copy()
        result.removeAll(other)
        return result
    }

    /** Keeps the capacity, as `LongList.copy` does. */
    fun copy(): LongHashSet = LongHashSet(table.copyOf(), hasZero, length, salt)

    /** Returns the elements in no particular order. */
    fun toLongArray(): LongArray {
        val result = LongArray(length)
        var i = 0
        forEach { result[i++] = it }
        return result
    }

    fun toSortedArray(): LongArray {
        val result = toLongArray()
        java.util.Arrays.sort(result)
        return result
    }

    fun joinToString(separator: CharSequence = ", ", prefix: CharSequence = "", postfix: CharSequence = ""): String {
        val builder = StringBuilder()
        builder.append(prefix)
        var first = true
        forEach {
            if (!first) builder.append(separator)
            first = false
            builder.append(it)
        }
        builder.append(postfix)
        return builder.toString()
    }

    override fun toString(): String = joinToString(", ", "[", "]")

    /** Only another LongHashSet can be equal. Use `toSet()` to compare with a `Set`. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is LongHashSet && length == other.length && containsAll(other)
    }

    /** Matches `Set.hashCode`. */
    override fun hashCode(): Int {
        var result = 0
        forEach { result += it.hashCode() }
        return result
    }
}

fun longHashSetOf(vararg values: Long): LongHashSet {
    val result = LongHashSet(values.size)
    result.addAll(values)
    return result
}
