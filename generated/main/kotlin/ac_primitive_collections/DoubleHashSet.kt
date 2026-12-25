// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeHashSet.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A hash set of Double that never boxes its elements. Replaces `HashSet<Double>`.
 *
 * The iteration order is unspecified. Use [toSortedArray] where the order matters.
 *
 * Elements follow `equals`, not `==`: `NaN` equals itself, and `0.0` and `-0.0` are different elements.
 *
 * `s + x` copies the whole set, so a loop of `s = s + x` is O(n^2). Use `+=` in loops, and declare the
 * set with `val`, because `s += x` on a `var` is ambiguous between `plus` and `plusAssign`.
 *
 * The constructor argument is a number of elements to reserve room for: `DoubleHashSet(3)` is empty.
 *
 * In a heap the size of the judge's, about 920 MiB, a set has room to grow to 16 million elements, and to reserve
 * 33 million in the constructor. A type with fewer values, such as `Char`, never needs that many.
 */
class DoubleHashSet private constructor(
    /** Open addressing with linear probing. The size is a power of two, and `0.0` marks an empty slot. */
    @JvmField internal var table: DoubleArray,
    /** Whether the set holds `0.0`, which [table] cannot. */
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
        this(DoubleArray(hashTableSize(checkHashInitialCapacity(initialCapacity).toLong())), false, 0, salt)

    val size: Int get() = length

    fun isEmpty(): Boolean = length == 0
    fun isNotEmpty(): Boolean = length != 0

    private fun homeOf(value: Double, mask: Int): Int = hashSlot(value.toBits(), salt, mask)

    /** Returns the slot of [value], which is not `0.0`, or `inv()` of the empty slot where it would go. */
    private fun findSlot(value: Double): Int {
        val t = table
        val mask = t.size - 1
        var i = homeOf(value, mask)
        while (true) {
            val x = t[i]
            if ((x.compareTo(0.0) == 0)) return i.inv()
            if ((x.compareTo(value) == 0)) return i
            i = (i + 1) and mask
        }
    }

    operator fun contains(value: Double): Boolean = if ((value.compareTo(0.0) == 0)) hasZero else findSlot(value) >= 0

    /** Returns whether [value] was new. */
    fun add(value: Double): Boolean {
        if ((value.compareTo(0.0) == 0)) {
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
    fun remove(value: Double): Boolean {
        if ((value.compareTo(0.0) == 0)) {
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
        while (!(t[i].compareTo(0.0) == 0)) {
            // The element may move only if its home is not after the gap.
            if (((i - homeOf(t[i], mask)) and mask) >= ((i - gap) and mask)) {
                t[gap] = t[i]
                gap = i
            }
            i = (i + 1) and mask
        }
        t[gap] = 0.0
    }

    private fun rehash(newSize: Int) {
        val old = table
        val mask = newSize - 1
        val t = DoubleArray(newSize)
        for (x in old) {
            if ((x.compareTo(0.0) == 0)) continue
            var i = homeOf(x, mask)
            while (!(t[i].compareTo(0.0) == 0)) i = (i + 1) and mask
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
        table.fill(0.0)
        hasZero = false
        length = 0
        // A copy shares its salt with the original, and filling it from the original again would be slow.
        salt = nextHashSalt()
        modCount++
    }

    operator fun plusAssign(value: Double) {
        add(value)
    }

    operator fun plusAssign(other: DoubleHashSet) {
        addAll(other)
    }

    operator fun minusAssign(value: Double) {
        remove(value)
    }

    operator fun minusAssign(other: DoubleHashSet) {
        removeAll(other)
    }

    /** Returns whether the set changed. */
    fun addAll(values: DoubleArray): Boolean {
        val before = length
        for (x in values) add(x)
        return length != before
    }

    /** Returns whether the set changed. */
    fun addAll(other: DoubleHashSet): Boolean {
        val before = length
        ensureCapacity(other.length)
        other.forEach { add(it) }
        return length != before
    }

    /** Returns whether the set changed. */
    fun removeAll(other: DoubleHashSet): Boolean {
        // Goes through the smaller set. This also covers `s.removeAll(s)`, which must not change what it iterates.
        if (other.length >= length) return removeIf { it in other }
        val before = length
        other.forEach { remove(it) }
        return length != before
    }

    /** Keeps only the elements that are also in [other]. Returns whether the set changed. */
    fun retainAll(other: DoubleHashSet): Boolean = removeIf { it !in other }

    fun containsAll(other: DoubleHashSet): Boolean {
        other.forEach { if (it !in this) return false }
        return true
    }

    /** Removes the elements that match. Copies the elements first. Returns whether the set changed. */
    inline fun removeIf(predicate: (Double) -> Boolean): Boolean {
        val before = size
        for (x in toDoubleArray()) {
            val expected = modCount
            val matches = predicate(x)
            if (modCount != expected) throwConcurrentModification()
            if (matches) remove(x)
        }
        return size != before
    }

    /** Returns the next slot in use after [slot], or -1. Start with -1. The slot past the table stands for `0.0`. */
    @PublishedApi
    internal fun nextSlot(slot: Int): Int {
        val t = table
        var i = slot + 1
        while (i < t.size) {
            if (!(t[i].compareTo(0.0) == 0)) return i
            i++
        }
        return if (i == t.size && hasZero) i else -1
    }

    @PublishedApi
    internal fun valueAt(slot: Int): Double = if (slot == table.size) 0.0 else table[slot]

    /** Visits every element in no particular order. Changing the set from [action] throws `ConcurrentModificationException`. */
    inline fun forEach(action: (Double) -> Unit) {
        val expected = modCount
        var slot = nextSlot(-1)
        while (slot >= 0) {
            action(valueAt(slot))
            if (modCount != expected) throwConcurrentModification()
            slot = nextSlot(slot)
        }
    }

    /** Fails fast if the set changes. Prefer [forEach] where the first run's allocation matters. */
    operator fun iterator(): DoubleIterator = HashSetIterator(this)

    private class HashSetIterator(private val set: DoubleHashSet) : DoubleIterator() {
        private val expected = set.modCount
        private var slot = set.nextSlot(-1)

        /** Checks at the end, where a change on the last element would otherwise look like a finished loop. */
        override fun hasNext(): Boolean {
            if (slot >= 0) return true
            if (set.modCount != expected) throwConcurrentModification()
            return false
        }

        override fun nextDouble(): Double {
            if (set.modCount != expected) throwConcurrentModification()
            if (slot < 0) throwEmpty()
            val value = set.valueAt(slot)
            slot = set.nextSlot(slot)
            return value
        }
    }

    /** Returns a new set. */
    operator fun plus(value: Double): DoubleHashSet {
        val result = copy()
        result.add(value)
        return result
    }

    operator fun plus(other: DoubleHashSet): DoubleHashSet = union(other)

    operator fun minus(value: Double): DoubleHashSet {
        val result = copy()
        result.remove(value)
        return result
    }

    operator fun minus(other: DoubleHashSet): DoubleHashSet = subtract(other)

    /** Returns a new set of the elements in either set. */
    infix fun union(other: DoubleHashSet): DoubleHashSet {
        val result = copy()
        result.addAll(other)
        return result
    }

    /** Returns a new set of the elements in both sets. */
    infix fun intersect(other: DoubleHashSet): DoubleHashSet {
        if (other.length < length) return other.intersect(this)
        val result = DoubleHashSet()
        forEach { if (it in other) result.add(it) }
        return result
    }

    /** Returns a new set of the elements that are not in [other]. */
    infix fun subtract(other: DoubleHashSet): DoubleHashSet {
        val result = copy()
        result.removeAll(other)
        return result
    }

    /** Keeps the capacity, as `DoubleList.copy` does. */
    fun copy(): DoubleHashSet = DoubleHashSet(table.copyOf(), hasZero, length, salt)

    /** Returns the elements in no particular order. */
    fun toDoubleArray(): DoubleArray {
        val result = DoubleArray(length)
        var i = 0
        forEach { result[i++] = it }
        return result
    }

    fun toSortedArray(): DoubleArray {
        val result = toDoubleArray()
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

    /** Only another DoubleHashSet can be equal. Use `toSet()` to compare with a `Set`. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is DoubleHashSet && length == other.length && containsAll(other)
    }

    /** Matches `Set.hashCode`. */
    override fun hashCode(): Int {
        var result = 0
        forEach { result += it.hashCode() }
        return result
    }
}

fun doubleHashSetOf(vararg values: Double): DoubleHashSet {
    val result = DoubleHashSet(values.size)
    result.addAll(values)
    return result
}
