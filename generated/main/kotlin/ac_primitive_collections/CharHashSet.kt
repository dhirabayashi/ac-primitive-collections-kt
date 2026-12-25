// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeHashSet.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A hash set of Char that never boxes its elements. Replaces `HashSet<Char>`.
 *
 * The iteration order is unspecified. Use [toSortedArray] where the order matters.
 *
 * `s + x` copies the whole set, so a loop of `s = s + x` is O(n^2). Use `+=` in loops, and declare the
 * set with `val`, because `s += x` on a `var` is ambiguous between `plus` and `plusAssign`.
 *
 * The constructor argument is a number of elements to reserve room for: `CharHashSet(3)` is empty.
 *
 * In a heap the size of the judge's, about 920 MiB, a set has room to grow to 16 million elements, and to reserve
 * 33 million in the constructor. A type with fewer values, such as `Char`, never needs that many.
 */
class CharHashSet private constructor(
    /** Open addressing with linear probing. The size is a power of two, and `'\u0000'` marks an empty slot. */
    @JvmField internal var table: CharArray,
    /** Whether the set holds `'\u0000'`, which [table] cannot. */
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
        this(CharArray(hashTableSize(checkHashInitialCapacity(initialCapacity).toLong())), false, 0, salt)

    val size: Int get() = length

    fun isEmpty(): Boolean = length == 0
    fun isNotEmpty(): Boolean = length != 0

    private fun homeOf(value: Char, mask: Int): Int = hashSlot(value.code.toLong(), salt, mask)

    /** Returns the slot of [value], which is not `'\u0000'`, or `inv()` of the empty slot where it would go. */
    private fun findSlot(value: Char): Int {
        val t = table
        val mask = t.size - 1
        var i = homeOf(value, mask)
        while (true) {
            val x = t[i]
            if ((x == '\u0000')) return i.inv()
            if ((x == value)) return i
            i = (i + 1) and mask
        }
    }

    operator fun contains(value: Char): Boolean = if ((value == '\u0000')) hasZero else findSlot(value) >= 0

    /** Returns whether [value] was new. */
    fun add(value: Char): Boolean {
        if ((value == '\u0000')) {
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
    fun remove(value: Char): Boolean {
        if ((value == '\u0000')) {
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
        while (!(t[i] == '\u0000')) {
            // The element may move only if its home is not after the gap.
            if (((i - homeOf(t[i], mask)) and mask) >= ((i - gap) and mask)) {
                t[gap] = t[i]
                gap = i
            }
            i = (i + 1) and mask
        }
        t[gap] = '\u0000'
    }

    private fun rehash(newSize: Int) {
        val old = table
        val mask = newSize - 1
        val t = CharArray(newSize)
        for (x in old) {
            if ((x == '\u0000')) continue
            var i = homeOf(x, mask)
            while (!(t[i] == '\u0000')) i = (i + 1) and mask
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
        table.fill('\u0000')
        hasZero = false
        length = 0
        // A copy shares its salt with the original, and filling it from the original again would be slow.
        salt = nextHashSalt()
        modCount++
    }

    operator fun plusAssign(value: Char) {
        add(value)
    }

    operator fun plusAssign(other: CharHashSet) {
        addAll(other)
    }

    operator fun minusAssign(value: Char) {
        remove(value)
    }

    operator fun minusAssign(other: CharHashSet) {
        removeAll(other)
    }

    /** Returns whether the set changed. */
    fun addAll(values: CharArray): Boolean {
        val before = length
        for (x in values) add(x)
        return length != before
    }

    /** Returns whether the set changed. */
    fun addAll(other: CharHashSet): Boolean {
        val before = length
        ensureCapacity(other.length)
        other.forEach { add(it) }
        return length != before
    }

    /** Returns whether the set changed. */
    fun removeAll(other: CharHashSet): Boolean {
        // Goes through the smaller set. This also covers `s.removeAll(s)`, which must not change what it iterates.
        if (other.length >= length) return removeIf { it in other }
        val before = length
        other.forEach { remove(it) }
        return length != before
    }

    /** Keeps only the elements that are also in [other]. Returns whether the set changed. */
    fun retainAll(other: CharHashSet): Boolean = removeIf { it !in other }

    fun containsAll(other: CharHashSet): Boolean {
        other.forEach { if (it !in this) return false }
        return true
    }

    /** Removes the elements that match. Copies the elements first. Returns whether the set changed. */
    inline fun removeIf(predicate: (Char) -> Boolean): Boolean {
        val before = size
        for (x in toCharArray()) {
            val expected = modCount
            val matches = predicate(x)
            if (modCount != expected) throwConcurrentModification()
            if (matches) remove(x)
        }
        return size != before
    }

    /** Returns the next slot in use after [slot], or -1. Start with -1. The slot past the table stands for `'\u0000'`. */
    @PublishedApi
    internal fun nextSlot(slot: Int): Int {
        val t = table
        var i = slot + 1
        while (i < t.size) {
            if (!(t[i] == '\u0000')) return i
            i++
        }
        return if (i == t.size && hasZero) i else -1
    }

    @PublishedApi
    internal fun valueAt(slot: Int): Char = if (slot == table.size) '\u0000' else table[slot]

    /** Visits every element in no particular order. Changing the set from [action] throws `ConcurrentModificationException`. */
    inline fun forEach(action: (Char) -> Unit) {
        val expected = modCount
        var slot = nextSlot(-1)
        while (slot >= 0) {
            action(valueAt(slot))
            if (modCount != expected) throwConcurrentModification()
            slot = nextSlot(slot)
        }
    }

    /** Fails fast if the set changes. Prefer [forEach] where the first run's allocation matters. */
    operator fun iterator(): CharIterator = HashSetIterator(this)

    private class HashSetIterator(private val set: CharHashSet) : CharIterator() {
        private val expected = set.modCount
        private var slot = set.nextSlot(-1)

        /** Checks at the end, where a change on the last element would otherwise look like a finished loop. */
        override fun hasNext(): Boolean {
            if (slot >= 0) return true
            if (set.modCount != expected) throwConcurrentModification()
            return false
        }

        override fun nextChar(): Char {
            if (set.modCount != expected) throwConcurrentModification()
            if (slot < 0) throwEmpty()
            val value = set.valueAt(slot)
            slot = set.nextSlot(slot)
            return value
        }
    }

    /** Returns a new set. */
    operator fun plus(value: Char): CharHashSet {
        val result = copy()
        result.add(value)
        return result
    }

    operator fun plus(other: CharHashSet): CharHashSet = union(other)

    operator fun minus(value: Char): CharHashSet {
        val result = copy()
        result.remove(value)
        return result
    }

    operator fun minus(other: CharHashSet): CharHashSet = subtract(other)

    /** Returns a new set of the elements in either set. */
    infix fun union(other: CharHashSet): CharHashSet {
        val result = copy()
        result.addAll(other)
        return result
    }

    /** Returns a new set of the elements in both sets. */
    infix fun intersect(other: CharHashSet): CharHashSet {
        if (other.length < length) return other.intersect(this)
        val result = CharHashSet()
        forEach { if (it in other) result.add(it) }
        return result
    }

    /** Returns a new set of the elements that are not in [other]. */
    infix fun subtract(other: CharHashSet): CharHashSet {
        val result = copy()
        result.removeAll(other)
        return result
    }

    /** Keeps the capacity, as `CharList.copy` does. */
    fun copy(): CharHashSet = CharHashSet(table.copyOf(), hasZero, length, salt)

    /** Returns the elements in no particular order. */
    fun toCharArray(): CharArray {
        val result = CharArray(length)
        var i = 0
        forEach { result[i++] = it }
        return result
    }

    fun toSortedArray(): CharArray {
        val result = toCharArray()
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

    /** Only another CharHashSet can be equal. Use `toSet()` to compare with a `Set`. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is CharHashSet && length == other.length && containsAll(other)
    }

    /** Matches `Set.hashCode`. */
    override fun hashCode(): Int {
        var result = 0
        forEach { result += it.hashCode() }
        return result
    }
}

fun charHashSetOf(vararg values: Char): CharHashSet {
    val result = CharHashSet(values.size)
    result.addAll(values)
    return result
}
