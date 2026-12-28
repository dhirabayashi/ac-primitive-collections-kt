// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

/**
 * A hash map from KType to VType that never boxes. Replaces `HashMap<KType, VType>`.
 *
 * `map[key]` returns
//#if V_OBJ
 * `null`
//#else
 * `V_ZERO`
//#endif
 * for a missing key and adds nothing, so it cannot tell a missing key from one that maps to that value. Use
 * `key in map` or [findSlot] where that matters. `map[key] += x` searches twice; [addTo] searches once.
 *
 * The iteration order is unspecified.
//#if K_FLOATING
 *
 * Keys follow `equals`, not `==`: `NaN` equals itself, and `0.0` and `-0.0` are different keys.
//#endif
 *
 * `m + other` copies the whole map. Declare the map with `val`, because `m += other` and `m -= key` on a `var` are
 * ambiguous between `plus` and `plusAssign`, and between `minus` and `minusAssign`.
 *
 * The constructor argument is a number of entries to reserve room for: `KTypeVTypeHashMap(3)` is empty.
 *
 * In a heap the size of the judge's, about 920 MiB, a map has room to grow to 8 million entries, and to reserve
 * 16 million in the constructor. Objects that it refers to take memory of their own, and a key
 * type with fewer values, such as `Char`, never needs that many.
 */
@Suppress("UNCHECKED_CAST")
class KTypeVTypeHashMap/*<K, V>*/ private constructor(
    /** Open addressing with linear probing. The size is a power of two, and `K_ZERO` marks an empty slot. */
    @JvmField internal var keys: KTypeArray,
    /** One longer than [keys]: the last slot holds the value of `K_ZERO`, which [keys] cannot. */
    @JvmField internal var values: VTypeArray,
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
        K_NEW_ARRAY(hashTableSize(checkHashInitialCapacity(initialCapacity).toLong())),
        V_NEW_ARRAY(hashTableSize(initialCapacity.toLong()) + 1),
        false,
        0,
        salt,
    )

    val size: Int get() = length

    fun isEmpty(): Boolean = length == 0
    fun isNotEmpty(): Boolean = length != 0

    private fun homeOf(key: KStored, mask: Int): Int = hashSlot(K_HASH_BITS(key), salt, mask)

    /**
     * Returns the slot of [key], for [keyAt], [valueAt], and [setValueAt], or a negative number if the map does not
     * hold it. A slot stays valid until the keys change: setting the value of a key that is there does not move any.
     */
    fun findSlot(key: KType): Int {
        val k = keys
        if (K_EQ(key, K_ZERO)) return if (hasZero) k.size else k.size.inv()
        val mask = k.size - 1
        var i = homeOf(key, mask)
        while (true) {
            val x = k[i]
            // The negative result is also where the key would go, for insertAt.
            if (K_EQ(x, K_ZERO)) return i.inv()
            if (K_EQ(x, key)) return i
            i = (i + 1) and mask
        }
    }

    fun keyAt(slot: Int): KType = if (slot == keys.size) K_CAST(K_ZERO) else K_CAST(keys[slot])

    fun valueAt(slot: Int): VType = V_CAST(values[slot])

    fun setValueAt(slot: Int, value: VType) {
        values[slot] = value
    }

    operator fun contains(key: KType): Boolean = findSlot(key) >= 0

    fun containsKey(key: KType): Boolean = findSlot(key) >= 0

    fun containsValue(value: VType): Boolean {
        forEachValue { if (V_EQ(it, value)) return true }
        return false
    }

    /**
//#if V_OBJ
     * Returns `null` if the map does not hold [key].
//#else
     * Returns `V_ZERO` if the map does not hold [key].
//#endif
     */
    operator fun get(key: KType): VTypeOrNull {
        val slot = findSlot(key)
        return if (slot >= 0) V_CAST(values[slot]) else V_ZERO
    }

    fun getOrDefault(key: KType, defaultValue: VType): VType {
        val slot = findSlot(key)
        return if (slot >= 0) V_CAST(values[slot]) else defaultValue
    }

    inline fun getOrElse(key: KType, defaultValue: () -> VType): VType {
        val slot = findSlot(key)
        return if (slot >= 0) valueAt(slot) else defaultValue()
    }

    /**
//#if V_OBJ
     * Puts the value from [defaultValue] if [key] is missing or maps to `null`, as `MutableMap.getOrPut` does.
//#else
     * Adds the value from [defaultValue] if [key] is missing.
//#endif
     * Changing the keys from [defaultValue] throws `ConcurrentModificationException`.
     */
    inline fun getOrPut(key: KType, defaultValue: () -> VType): VType {
        val slot = findSlot(key)
        //#if V_OBJ
        if (slot >= 0) {
            val present = valueAt(slot)
            if (present != V_NULL) return present
        }
        //#else
        if (slot >= 0) return valueAt(slot)
        //#endif
        val expected = modCount
        val value = defaultValue()
        if (modCount != expected) throwConcurrentModification()
        //#if V_OBJ
        if (slot >= 0) setValueAt(slot, value) else insertAt(slot.inv(), key, value)
        //#else
        insertAt(slot.inv(), key, value)
        //#endif
        return value
    }

    operator fun set(key: KType, value: VType) {
        val slot = findSlot(key)
        if (slot >= 0) setValueAt(slot, value) else insertAt(slot.inv(), key, value)
    }

    /** Puts [key], which is missing, at [free], the result of [findSlot] inverted. Grows the table first if it is full. */
    @PublishedApi
    internal fun insertAt(free: Int, key: KType, value: VType) {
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
    fun putIfAbsent(key: KType, value: VType): Boolean {
        val slot = findSlot(key)
        if (slot >= 0) return false
        insertAt(slot.inv(), key, value)
        return true
    }

    /** Returns whether the map holds [key], and only then puts [value]. */
    fun replace(key: KType, value: VType): Boolean {
        val slot = findSlot(key)
        if (slot < 0) return false
        values[slot] = value
        return true
    }

    //#if V_OBJ
    //#else
    /** Adds [delta] to the value of [key], or puts `V_ZERO + delta`, as `map[key] += delta` does. Returns the new value. */
    fun addTo(key: KType, delta: VType): VType {
        val slot = findSlot(key)
        if (slot < 0) {
            val sum = V_ZERO + delta
            insertAt(slot.inv(), key, sum)
            return sum
        }
        val sum = values[slot] + delta
        values[slot] = sum
        return sum
    }
    //#endif

    /**
     * Puts [value] if [key] is missing, and otherwise the result of [remapping] on the old value and [value], as
     * `MutableMap.merge` does. Returns the new value. Changing the map from [remapping] throws `ConcurrentModificationException`.
//#if V_OBJ
     * Unlike there, `null` is a value like any other: [remapping] gets it as the old value, and may return it.
//#endif
     */
    inline fun merge(key: KType, value: VType, remapping: (old: VType, value: VType) -> VType): VType {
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
    inline fun update(key: KType, transform: (old: VTypeOrNull) -> VType): VType {
        val slot = findSlot(key)
        val expected = modCount
        val updated = transform(if (slot >= 0) valueAt(slot) else V_ZERO)
        if (modCount != expected) throwConcurrentModification()
        if (slot >= 0) setValueAt(slot, updated) else insertAt(slot.inv(), key, updated)
        return updated
    }

    /** Returns whether the map held [key]. */
    fun remove(key: KType): Boolean {
        val slot = findSlot(key)
        if (slot < 0) return false
        removeAt(slot)
        return true
    }

    /** Removes [key] and returns its value, or returns [defaultValue] if the map does not hold it. */
    fun removeOrDefault(key: KType, defaultValue: VType): VType {
        val slot = findSlot(key)
        if (slot < 0) return defaultValue
        val value = V_CAST(values[slot])
        removeAt(slot)
        return value
    }

    @PublishedApi
    internal fun removeAt(slot: Int) {
        if (slot == keys.size) {
            hasZero = false
            //#if V_OBJ
            values[slot] = V_NULL
            //#endif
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
        while (!K_EQ(k[i], K_ZERO)) {
            // The entry may move only if its home is not after the gap.
            if (((i - homeOf(k[i], mask)) and mask) >= ((i - gap) and mask)) {
                k[gap] = k[i]
                v[gap] = v[i]
                gap = i
            }
            i = (i + 1) and mask
        }
        k[gap] = K_ZERO
        //#if V_OBJ
        v[gap] = V_NULL
        //#endif
    }

    private fun rehash(newSize: Int) {
        val oldKeys = keys
        val oldValues = values
        val mask = newSize - 1
        val k = K_NEW_ARRAY(newSize)
        val v = V_NEW_ARRAY(newSize + 1)
        v[newSize] = oldValues[oldKeys.size]
        var j = 0
        while (j < oldKeys.size) {
            val x = oldKeys[j]
            if (!K_EQ(x, K_ZERO)) {
                var i = homeOf(x, mask)
                while (!K_EQ(k[i], K_ZERO)) i = (i + 1) and mask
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
        keys.fill(K_ZERO)
        //#if V_OBJ
        values.fill(V_NULL)
        //#endif
        hasZero = false
        length = 0
        // A copy shares its salt with the original, and filling it from the original again would be slow.
        salt = nextHashSalt()
        modCount++
    }

    /** Puts every entry of [other]. Its values win. */
    fun putAll(other: KTypeVTypeHashMap/*<K, V>*/) {
        ensureCapacity(other.length)
        other.forEach { key, value -> set(key, value) }
    }

    operator fun plusAssign(other: KTypeVTypeHashMap/*<K, V>*/) {
        putAll(other)
    }

    operator fun minusAssign(key: KType) {
        remove(key)
    }

    /** Returns a new map with the entries of both. The values of [other] win. */
    operator fun plus(other: KTypeVTypeHashMap/*<K, V>*/): KTypeVTypeHashMap/*<K, V>*/ {
        val result = copy()
        result.putAll(other)
        return result
    }

    /** Returns a new map without [key]. */
    operator fun minus(key: KType): KTypeVTypeHashMap/*<K, V>*/ {
        val result = copy()
        result.remove(key)
        return result
    }

    /**
     * Removes the entries that match. Goes over a copy, because a removal moves later keys back. Returns whether the
     * map changed.
     */
    inline fun removeIf(predicate: (key: KType, value: VType) -> Boolean): Boolean {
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

    /** Returns the next slot in use after [slot], or -1. Start with -1. The slot past the table stands for `K_ZERO`. */
    @PublishedApi
    internal fun nextSlot(slot: Int): Int {
        val k = keys
        var i = slot + 1
        while (i < k.size) {
            if (!K_EQ(k[i], K_ZERO)) return i
            i++
        }
        return if (i == k.size && hasZero) i else -1
    }

    /** Visits every entry in no particular order. Adding or removing keys from [action] throws `ConcurrentModificationException`. */
    inline fun forEach(action: (key: KType, value: VType) -> Unit) {
        val expected = modCount
        var slot = nextSlot(-1)
        while (slot >= 0) {
            action(keyAt(slot), valueAt(slot))
            if (modCount != expected) throwConcurrentModification()
            slot = nextSlot(slot)
        }
    }

    inline fun forEachKey(action: (key: KType) -> Unit) {
        val expected = modCount
        var slot = nextSlot(-1)
        while (slot >= 0) {
            action(keyAt(slot))
            if (modCount != expected) throwConcurrentModification()
            slot = nextSlot(slot)
        }
    }

    inline fun forEachValue(action: (value: VType) -> Unit) {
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
//#if V_OBJ
     * After such a change, [Cursor.value] may also be `null`.
//#endif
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

        val key: KType get() = keyAt(current)
        val value: VType get() = valueAt(current)

        operator fun component1(): KType = keyAt(current)
        operator fun component2(): VType = valueAt(current)
    }

    //#if K_OBJ
    //#else
    /** Returns the keys in no particular order. */
    fun keysToArray(): KTypeArray {
        val result = KTypeArray(length)
        var i = 0
        forEachKey { result[i++] = it }
        return result
    }
    //#endif

    //#if V_OBJ
    //#else
    /** Returns the values in the same order as [keysToArray]. */
    fun valuesToArray(): VTypeArray {
        val result = V_NEW_ARRAY(length)
        var i = 0
        forEachValue { result[i++] = it }
        return result
    }
    //#endif

    /** Keeps the capacity, as `KTypeList.copy` does. */
    fun copy(): KTypeVTypeHashMap/*<K, V>*/ = KTypeVTypeHashMap(keys.copyOf(), values.copyOf(), hasZero, length, salt)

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

    /** Only another KTypeVTypeHashMap can be equal. Use `toMap()` to compare with a `Map`. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is KTypeVTypeHashMap/*<*>*/ || length != other.length) return false
        // Keys and values compare with `equals`, so the type arguments of the other map do not matter.
        val that = other as KTypeVTypeHashMap/*<K, V>*/
        forEach { key, value ->
            val slot = that.findSlot(key)
            if (slot < 0 || !V_EQ(that.values[slot], value)) return false
        }
        return true
    }

    /** Matches `Map.hashCode`. */
    override fun hashCode(): Int {
        var result = 0
        forEach { key, value -> result += K_HASH(key) xor value.hashCode() }
        return result
    }
}
