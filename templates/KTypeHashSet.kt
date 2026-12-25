// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

/**
 * A hash set of KType that never boxes its elements. Replaces `HashSet<KType>`.
 *
 * The iteration order is unspecified. Use [toSortedArray] where the order matters.
//#if K_FLOATING
 *
 * Elements follow `equals`, not `==`: `NaN` equals itself, and `0.0` and `-0.0` are different elements.
//#endif
 *
 * `s + x` copies the whole set, so a loop of `s = s + x` is O(n^2). Use `+=` in loops, and declare the
 * set with `val`, because `s += x` on a `var` is ambiguous between `plus` and `plusAssign`.
 *
 * The constructor argument is a number of elements to reserve room for: `KTypeHashSet(3)` is empty.
 *
 * In a heap the size of the judge's, about 920 MiB, a set has room to grow to 16 million elements, and to reserve
 * 33 million in the constructor. A type with fewer values, such as `Char`, never needs that many.
 */
class KTypeHashSet private constructor(
    /** Open addressing with linear probing. The size is a power of two, and `K_ZERO` marks an empty slot. */
    @JvmField internal var table: KTypeArray,
    /** Whether the set holds `K_ZERO`, which [table] cannot. */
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
        this(KTypeArray(hashTableSize(checkHashInitialCapacity(initialCapacity).toLong())), false, 0, salt)

    val size: Int get() = length

    fun isEmpty(): Boolean = length == 0
    fun isNotEmpty(): Boolean = length != 0

    private fun homeOf(value: KType, mask: Int): Int = hashSlot(K_HASH_BITS(value), salt, mask)

    /** Returns the slot of [value], which is not `K_ZERO`, or `inv()` of the empty slot where it would go. */
    private fun findSlot(value: KType): Int {
        val t = table
        val mask = t.size - 1
        var i = homeOf(value, mask)
        while (true) {
            val x = t[i]
            if (K_EQ(x, K_ZERO)) return i.inv()
            if (K_EQ(x, value)) return i
            i = (i + 1) and mask
        }
    }

    operator fun contains(value: KType): Boolean = if (K_EQ(value, K_ZERO)) hasZero else findSlot(value) >= 0

    /** Returns whether [value] was new. */
    fun add(value: KType): Boolean {
        if (K_EQ(value, K_ZERO)) {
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
    fun remove(value: KType): Boolean {
        if (K_EQ(value, K_ZERO)) {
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
        while (!K_EQ(t[i], K_ZERO)) {
            // The element may move only if its home is not after the gap.
            if (((i - homeOf(t[i], mask)) and mask) >= ((i - gap) and mask)) {
                t[gap] = t[i]
                gap = i
            }
            i = (i + 1) and mask
        }
        t[gap] = K_ZERO
    }

    private fun rehash(newSize: Int) {
        val old = table
        val mask = newSize - 1
        val t = KTypeArray(newSize)
        for (x in old) {
            if (K_EQ(x, K_ZERO)) continue
            var i = homeOf(x, mask)
            while (!K_EQ(t[i], K_ZERO)) i = (i + 1) and mask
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
        table.fill(K_ZERO)
        hasZero = false
        length = 0
        // A copy shares its salt with the original, and filling it from the original again would be slow.
        salt = nextHashSalt()
        modCount++
    }

    operator fun plusAssign(value: KType) {
        add(value)
    }

    operator fun plusAssign(other: KTypeHashSet) {
        addAll(other)
    }

    operator fun minusAssign(value: KType) {
        remove(value)
    }

    operator fun minusAssign(other: KTypeHashSet) {
        removeAll(other)
    }

    /** Returns whether the set changed. */
    fun addAll(values: KTypeArray): Boolean {
        val before = length
        for (x in values) add(x)
        return length != before
    }

    /** Returns whether the set changed. */
    fun addAll(other: KTypeHashSet): Boolean {
        val before = length
        ensureCapacity(other.length)
        other.forEach { add(it) }
        return length != before
    }

    /** Returns whether the set changed. */
    fun removeAll(other: KTypeHashSet): Boolean {
        // Goes through the smaller set. This also covers `s.removeAll(s)`, which must not change what it iterates.
        if (other.length >= length) return removeIf { it in other }
        val before = length
        other.forEach { remove(it) }
        return length != before
    }

    /** Keeps only the elements that are also in [other]. Returns whether the set changed. */
    fun retainAll(other: KTypeHashSet): Boolean = removeIf { it !in other }

    fun containsAll(other: KTypeHashSet): Boolean {
        other.forEach { if (it !in this) return false }
        return true
    }

    /** Removes the elements that match. Copies the elements first. Returns whether the set changed. */
    inline fun removeIf(predicate: (KType) -> Boolean): Boolean {
        val before = size
        for (x in toKTypeArray()) {
            val expected = modCount
            val matches = predicate(x)
            if (modCount != expected) throwConcurrentModification()
            if (matches) remove(x)
        }
        return size != before
    }

    /** Returns the next slot in use after [slot], or -1. Start with -1. The slot past the table stands for `K_ZERO`. */
    @PublishedApi
    internal fun nextSlot(slot: Int): Int {
        val t = table
        var i = slot + 1
        while (i < t.size) {
            if (!K_EQ(t[i], K_ZERO)) return i
            i++
        }
        return if (i == t.size && hasZero) i else -1
    }

    @PublishedApi
    internal fun valueAt(slot: Int): KType = if (slot == table.size) K_ZERO else table[slot]

    /** Visits every element in no particular order. Changing the set from [action] throws `ConcurrentModificationException`. */
    inline fun forEach(action: (KType) -> Unit) {
        val expected = modCount
        var slot = nextSlot(-1)
        while (slot >= 0) {
            action(valueAt(slot))
            if (modCount != expected) throwConcurrentModification()
            slot = nextSlot(slot)
        }
    }

    /** Fails fast if the set changes. Prefer [forEach] where the first run's allocation matters. */
    operator fun iterator(): KTypeIterator = HashSetIterator(this)

    private class HashSetIterator(private val set: KTypeHashSet) : KTypeIterator() {
        private val expected = set.modCount
        private var slot = set.nextSlot(-1)

        /** Checks at the end, where a change on the last element would otherwise look like a finished loop. */
        override fun hasNext(): Boolean {
            if (slot >= 0) return true
            if (set.modCount != expected) throwConcurrentModification()
            return false
        }

        override fun nextKType(): KType {
            if (set.modCount != expected) throwConcurrentModification()
            if (slot < 0) throwEmpty()
            val value = set.valueAt(slot)
            slot = set.nextSlot(slot)
            return value
        }
    }

    /** Returns a new set. */
    operator fun plus(value: KType): KTypeHashSet {
        val result = copy()
        result.add(value)
        return result
    }

    operator fun plus(other: KTypeHashSet): KTypeHashSet = union(other)

    operator fun minus(value: KType): KTypeHashSet {
        val result = copy()
        result.remove(value)
        return result
    }

    operator fun minus(other: KTypeHashSet): KTypeHashSet = subtract(other)

    /** Returns a new set of the elements in either set. */
    infix fun union(other: KTypeHashSet): KTypeHashSet {
        val result = copy()
        result.addAll(other)
        return result
    }

    /** Returns a new set of the elements in both sets. */
    infix fun intersect(other: KTypeHashSet): KTypeHashSet {
        if (other.length < length) return other.intersect(this)
        val result = KTypeHashSet()
        forEach { if (it in other) result.add(it) }
        return result
    }

    /** Returns a new set of the elements that are not in [other]. */
    infix fun subtract(other: KTypeHashSet): KTypeHashSet {
        val result = copy()
        result.removeAll(other)
        return result
    }

    /** Keeps the capacity, as `KTypeList.copy` does. */
    fun copy(): KTypeHashSet = KTypeHashSet(table.copyOf(), hasZero, length, salt)

    /** Returns the elements in no particular order. */
    fun toKTypeArray(): KTypeArray {
        val result = KTypeArray(length)
        var i = 0
        forEach { result[i++] = it }
        return result
    }

    fun toSortedArray(): KTypeArray {
        val result = toKTypeArray()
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

    /** Only another KTypeHashSet can be equal. Use `toSet()` to compare with a `Set`. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is KTypeHashSet && length == other.length && containsAll(other)
    }

    /** Matches `Set.hashCode`. */
    override fun hashCode(): Int {
        var result = 0
        forEach { result += K_HASH(it) }
        return result
    }
}

fun ktypeHashSetOf(vararg values: KType): KTypeHashSet {
    val result = KTypeHashSet(values.size)
    result.addAll(values)
    return result
}
