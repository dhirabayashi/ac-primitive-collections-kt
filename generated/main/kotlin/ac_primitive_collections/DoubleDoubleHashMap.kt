// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeHashMap.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A hash map from Double to Double that never boxes. Replaces `HashMap<Double, Double>`.
 *
 * `map[key]` returns
 * `0.0`
 * for a missing key and adds nothing, so it cannot tell a missing key from one that maps to that value. Use
 * `key in map` or [findSlot] where that matters. `map[key] += x` searches twice; [addTo] searches once.
 *
 * The iteration order is unspecified.
 *
 * Keys follow `equals`, not `==`: `NaN` equals itself, and `0.0` and `-0.0` are different keys.
 *
 * `m + other` copies the whole map. Declare the map with `val`, because `m += other` and `m -= key` on a `var` are
 * ambiguous between `plus` and `plusAssign`, and between `minus` and `minusAssign`.
 *
 * The constructor argument is a number of entries to reserve room for: `DoubleDoubleHashMap(3)` is empty.
 *
 * In a heap the size of the judge's, about 920 MiB, a map has room to grow to 8 million entries, and to reserve
 * 16 million in the constructor. Objects that it refers to take memory of their own, and a key
 * type with fewer values, such as `Char`, never needs that many.
 */
@Suppress("UNCHECKED_CAST")
class DoubleDoubleHashMap private constructor(
    /** Open addressing with linear probing. The size is a power of two, and `0.0` marks an empty slot. */
    @JvmField internal var keys: DoubleArray,
    /** One longer than [keys]: the last slot holds the value of `0.0`, which [keys] cannot. */
    @JvmField internal var values: DoubleArray,
    @JvmField internal var hasZero: Boolean,
    private var length: Int,
    private var salt: Long,
) {
    /** Counts changes to the keys, so that iteration can fail instead of skipping or repeating entries. */
    @JvmField
    @PublishedApi
    internal var modCount: Int = 0

    constructor(initialCapacity: Int = DEFAULT_CAPACITY) : this(initialCapacity, nextHashSalt())

    /** [salt] decides where the keys go, until [clear]. Pass one only to get away from keys made to collide. */
    constructor(initialCapacity: Int, salt: Long) : this(
        DoubleArray(hashTableSize(checkHashInitialCapacity(initialCapacity).toLong())),
        DoubleArray(hashTableSize(initialCapacity.toLong()) + 1),
        false,
        0,
        salt,
    )

    val size: Int get() = length

    fun isEmpty(): Boolean = length == 0
    fun isNotEmpty(): Boolean = length != 0

    private fun homeOf(key: Double, mask: Int): Int = hashSlot(key.toBits(), salt, mask)

    /**
     * Returns the slot of [key], for [keyAt], [valueAt], and [setValueAt], or a negative number if the map does not
     * hold it. A slot stays valid until the keys change: setting the value of a key that is there does not move any.
     */
    fun findSlot(key: Double): Int {
        val k = keys
        if ((key.compareTo(0.0) == 0)) return if (hasZero) k.size else k.size.inv()
        val mask = k.size - 1
        var i = homeOf(key, mask)
        while (true) {
            val x = k[i]
            // The negative result is also where the key would go, for insertAt.
            if ((x.compareTo(0.0) == 0)) return i.inv()
            if ((x.compareTo(key) == 0)) return i
            i = (i + 1) and mask
        }
    }

    fun keyAt(slot: Int): Double = if (slot == keys.size) 0.0 else keys[slot]

    fun valueAt(slot: Int): Double = values[slot]

    fun setValueAt(slot: Int, value: Double) {
        values[slot] = value
    }

    operator fun contains(key: Double): Boolean = findSlot(key) >= 0

    fun containsKey(key: Double): Boolean = findSlot(key) >= 0

    fun containsValue(value: Double): Boolean {
        forEachValue { if ((it.compareTo(value) == 0)) return true }
        return false
    }

    /**
     * Returns `0.0` if the map does not hold [key].
     */
    operator fun get(key: Double): Double {
        val slot = findSlot(key)
        return if (slot >= 0) values[slot] else 0.0
    }

    fun getOrDefault(key: Double, defaultValue: Double): Double {
        val slot = findSlot(key)
        return if (slot >= 0) values[slot] else defaultValue
    }

    inline fun getOrElse(key: Double, defaultValue: () -> Double): Double {
        val slot = findSlot(key)
        return if (slot >= 0) valueAt(slot) else defaultValue()
    }

    /**
     * Adds the value from [defaultValue] if [key] is missing.
     * Changing the keys from [defaultValue] throws `ConcurrentModificationException`.
     */
    inline fun getOrPut(key: Double, defaultValue: () -> Double): Double {
        val slot = findSlot(key)
        if (slot >= 0) return valueAt(slot)
        val expected = modCount
        val value = defaultValue()
        if (modCount != expected) throwConcurrentModification()
        insertAt(slot.inv(), key, value)
        return value
    }

    operator fun set(key: Double, value: Double) {
        val slot = findSlot(key)
        if (slot >= 0) setValueAt(slot, value) else insertAt(slot.inv(), key, value)
    }

    /** Puts [key], which is missing, at [free], the result of [findSlot] inverted. Grows the table first if it is full. */
    @PublishedApi
    internal fun insertAt(free: Int, key: Double, value: Double) {
        if (free == keys.size) {
            hasZero = true
            values[free] = value
        } else {
            var slot = free
            if (length >= maxHashElements(keys.size)) {
                rehash(hashTableSize(length + 1L))
                slot = findSlot(key).inv()
            }
            keys[slot] = key
            values[slot] = value
        }
        length++
        modCount++
    }

    /** Returns whether [key] was missing, and only then puts [value]. */
    fun putIfAbsent(key: Double, value: Double): Boolean {
        val slot = findSlot(key)
        if (slot >= 0) return false
        insertAt(slot.inv(), key, value)
        return true
    }

    /** Returns whether the map holds [key], and only then puts [value]. */
    fun replace(key: Double, value: Double): Boolean {
        val slot = findSlot(key)
        if (slot < 0) return false
        values[slot] = value
        return true
    }

    /** Adds [delta] to the value of [key], or puts `0.0 + delta`, as `map[key] += delta` does. Returns the new value. */
    fun addTo(key: Double, delta: Double): Double {
        val slot = findSlot(key)
        if (slot < 0) {
            val sum = 0.0 + delta
            insertAt(slot.inv(), key, sum)
            return sum
        }
        val sum = values[slot] + delta
        values[slot] = sum
        return sum
    }

    /**
     * Puts [value] if [key] is missing, and otherwise the result of [remapping] on the old value and [value], as
     * `MutableMap.merge` does. Returns the new value. Changing the map from [remapping] throws `ConcurrentModificationException`.
     */
    inline fun merge(key: Double, value: Double, remapping: (old: Double, value: Double) -> Double): Double {
        val slot = findSlot(key)
        if (slot < 0) {
            insertAt(slot.inv(), key, value)
            return value
        }
        val expected = modCount
        val merged = remapping(valueAt(slot), value)
        if (modCount != expected) throwConcurrentModification()
        setValueAt(slot, merged)
        return merged
    }

    /**
     * Puts the result of [transform] on the value of [key], which is what `map[key]` returns, so a missing key
     * gets the value too. Returns the new value. Changing the map from [transform] throws `ConcurrentModificationException`.
     */
    inline fun update(key: Double, transform: (old: Double) -> Double): Double {
        val slot = findSlot(key)
        val expected = modCount
        val updated = transform(if (slot >= 0) valueAt(slot) else 0.0)
        if (modCount != expected) throwConcurrentModification()
        if (slot >= 0) setValueAt(slot, updated) else insertAt(slot.inv(), key, updated)
        return updated
    }

    /** Returns whether the map held [key]. */
    fun remove(key: Double): Boolean {
        val slot = findSlot(key)
        if (slot < 0) return false
        removeAt(slot)
        return true
    }

    /** Removes [key] and returns its value, or returns [defaultValue] if the map does not hold it. */
    fun removeOrDefault(key: Double, defaultValue: Double): Double {
        val slot = findSlot(key)
        if (slot < 0) return defaultValue
        val value = values[slot]
        removeAt(slot)
        return value
    }

    @PublishedApi
    internal fun removeAt(slot: Int) {
        if (slot == keys.size) {
            hasZero = false
        } else {
            closeGap(slot)
        }
        length--
        modCount++
    }

    /** Moves later entries of the same run back, so that no search stops early at [slot]. */
    private fun closeGap(slot: Int) {
        val k = keys
        val v = values
        val mask = k.size - 1
        var gap = slot
        var i = (gap + 1) and mask
        while (!(k[i].compareTo(0.0) == 0)) {
            // The entry may move only if its home is not after the gap.
            if (((i - homeOf(k[i], mask)) and mask) >= ((i - gap) and mask)) {
                k[gap] = k[i]
                v[gap] = v[i]
                gap = i
            }
            i = (i + 1) and mask
        }
        k[gap] = 0.0
    }

    private fun rehash(newSize: Int) {
        val oldKeys = keys
        val oldValues = values
        val mask = newSize - 1
        val k = DoubleArray(newSize)
        val v = DoubleArray(newSize + 1)
        v[newSize] = oldValues[oldKeys.size]
        var j = 0
        while (j < oldKeys.size) {
            val x = oldKeys[j]
            if (!(x.compareTo(0.0) == 0)) {
                var i = homeOf(x, mask)
                while (!(k[i].compareTo(0.0) == 0)) i = (i + 1) and mask
                k[i] = x
                v[i] = oldValues[j]
            }
            j++
        }
        keys = k
        values = v
        modCount++
    }

    /** Makes room for [minCapacity] entries in total. */
    fun ensureCapacity(minCapacity: Int) {
        if (minCapacity > maxHashElements(keys.size)) rehash(hashTableSize(minCapacity.toLong()))
    }

    /** Keeps the capacity, so this takes time in proportion to it and not to [size]. */
    fun clear() {
        keys.fill(0.0)
        hasZero = false
        length = 0
        // A copy shares its salt with the original, and filling it from the original again would be slow.
        salt = nextHashSalt()
        modCount++
    }

    /** Puts every entry of [other]. Its values win. */
    fun putAll(other: DoubleDoubleHashMap) {
        ensureCapacity(other.length)
        other.forEach { key, value -> set(key, value) }
    }

    operator fun plusAssign(other: DoubleDoubleHashMap) {
        putAll(other)
    }

    operator fun minusAssign(key: Double) {
        remove(key)
    }

    /** Returns a new map with the entries of both. The values of [other] win. */
    operator fun plus(other: DoubleDoubleHashMap): DoubleDoubleHashMap {
        val result = copy()
        result.putAll(other)
        return result
    }

    /** Returns a new map without [key]. */
    operator fun minus(key: Double): DoubleDoubleHashMap {
        val result = copy()
        result.remove(key)
        return result
    }

    /**
     * Removes the entries that match. Goes over a copy, because a removal moves later keys back. Returns whether the
     * map changed.
     */
    inline fun removeIf(predicate: (key: Double, value: Double) -> Boolean): Boolean {
        val before = size
        copy().forEachKey { key ->
            val slot = findSlot(key)
            val expected = modCount
            val matches = predicate(key, valueAt(slot))
            if (modCount != expected) throwConcurrentModification()
            if (matches) removeAt(slot)
        }
        return size != before
    }

    /** Returns the next slot in use after [slot], or -1. Start with -1. The slot past the table stands for `0.0`. */
    @PublishedApi
    internal fun nextSlot(slot: Int): Int {
        val k = keys
        var i = slot + 1
        while (i < k.size) {
            if (!(k[i].compareTo(0.0) == 0)) return i
            i++
        }
        return if (i == k.size && hasZero) i else -1
    }

    /** Visits every entry in no particular order. Adding or removing keys from [action] throws `ConcurrentModificationException`. */
    inline fun forEach(action: (key: Double, value: Double) -> Unit) {
        val expected = modCount
        var slot = nextSlot(-1)
        while (slot >= 0) {
            action(keyAt(slot), valueAt(slot))
            if (modCount != expected) throwConcurrentModification()
            slot = nextSlot(slot)
        }
    }

    inline fun forEachKey(action: (key: Double) -> Unit) {
        val expected = modCount
        var slot = nextSlot(-1)
        while (slot >= 0) {
            action(keyAt(slot))
            if (modCount != expected) throwConcurrentModification()
            slot = nextSlot(slot)
        }
    }

    inline fun forEachValue(action: (value: Double) -> Unit) {
        val expected = modCount
        var slot = nextSlot(-1)
        while (slot >= 0) {
            action(valueAt(slot))
            if (modCount != expected) throwConcurrentModification()
            slot = nextSlot(slot)
        }
    }

    /**
     * For `for ((key, value) in map)`. Every step returns the same [Cursor], so an entry kept past its step changes.
     * Fails fast if keys are added or removed, at the next step: [Cursor.key] and [Cursor.value] read after such a
     * change, in the same step, may give another entry. Destructuring reads both at the start of the step. Prefer [forEach] where the first run's allocation matters.
     */
    operator fun iterator(): Cursor = Cursor()

    inner class Cursor internal constructor() {
        private val expected = modCount
        private var upcoming = nextSlot(-1)
        private var current = -1

        /** Checks at the end, where a change on the last entry would otherwise look like a finished loop. */
        operator fun hasNext(): Boolean {
            if (upcoming >= 0) return true
            if (modCount != expected) throwConcurrentModification()
            return false
        }

        operator fun next(): Cursor {
            if (modCount != expected) throwConcurrentModification()
            if (upcoming < 0) throwEmpty()
            current = upcoming
            upcoming = nextSlot(current)
            return this
        }

        val key: Double get() = keyAt(current)
        val value: Double get() = valueAt(current)

        operator fun component1(): Double = keyAt(current)
        operator fun component2(): Double = valueAt(current)
    }

    /** Returns the keys in no particular order. */
    fun keysToArray(): DoubleArray {
        val result = DoubleArray(length)
        var i = 0
        forEachKey { result[i++] = it }
        return result
    }

    /** Returns the values in the same order as [keysToArray]. */
    fun valuesToArray(): DoubleArray {
        val result = DoubleArray(length)
        var i = 0
        forEachValue { result[i++] = it }
        return result
    }

    /** Keeps the capacity, as `DoubleList.copy` does. */
    fun copy(): DoubleDoubleHashMap = DoubleDoubleHashMap(keys.copyOf(), values.copyOf(), hasZero, length, salt)

    /** Lists the entries as `{key=value, ...}`, the same as a standard map, in no particular order. */
    override fun toString(): String {
        val builder = StringBuilder("{")
        var first = true
        forEach { key, value ->
            if (!first) builder.append(", ")
            first = false
            builder.append(key).append('=').append(value)
        }
        return builder.append('}').toString()
    }

    /** Only another DoubleDoubleHashMap can be equal. Use `toMap()` to compare with a `Map`. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DoubleDoubleHashMap || length != other.length) return false
        // Keys and values compare with `equals`, so the type arguments of the other map do not matter.
        val that = other as DoubleDoubleHashMap
        forEach { key, value ->
            val slot = that.findSlot(key)
            if (slot < 0 || !(that.values[slot].compareTo(value) == 0)) return false
        }
        return true
    }

    /** Matches `Map.hashCode`. */
    override fun hashCode(): Int {
        var result = 0
        forEach { key, value -> result += key.hashCode() xor value.hashCode() }
        return result
    }
}
