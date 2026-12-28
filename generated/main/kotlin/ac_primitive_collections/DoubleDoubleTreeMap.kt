// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeTreeMap.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A sorted map from Double to Double that never boxes. Replaces `java.util.TreeMap<Double, Double>`, and also finds the
 * k-th key and the rank of a key. Those, and putting, removing, and searching, take O(log n).
 *
 * `map[key]` returns
 * `0.0`
 * for a missing key and adds nothing, so it cannot tell a missing key from one that maps to that value. Use
 * `key in map` or [findNode] where that matters. `map[key] += x` searches twice; [addTo] searches once.
 *
 * To get the key and the value of a neighbor with one search, use a node: `val node = map.floorNode(x)`, and if it is
 * not 0, `map.keyAt(node)` and `map.valueAt(node)`. Do not keep nodes across a removal: see [findNode].
 *
 * Iteration is in ascending order of the keys.
 *
 * Keys follow `compareTo`, not `<` and `==`: `NaN` equals itself and is the greatest, and `-0.0` comes before `0.0`.
 *
 * `m + other` copies the whole map. Declare the map with `val`, because `m += other` and `m -= key` on a `var` are
 * ambiguous between `plus` and `plusAssign`, and between `minus` and `minusAssign`.
 *
 * The constructor argument is a number of entries to reserve room for: `DoubleDoubleTreeMap(3)` is empty.
 */
@Suppress("UNCHECKED_CAST")
class DoubleDoubleTreeMap private constructor(
    /** A weight-balanced tree in parallel arrays, laid out as TreeSupport.kt describes. */
    @JvmField internal var keys: DoubleArray,
    @JvmField internal var values: DoubleArray,
    @JvmField internal var child: IntArray,
    @JvmField internal var count: IntArray,
    @JvmField internal var root: Int,
    /** Nodes from here on were never used. */
    private var unused: Int,
    /** The first removed node, or 0. Each one's left child is the next. */
    private var free: Int,
) {
    /** Counts changes to the keys, so that iteration can fail instead of skipping or repeating entries. */
    @JvmField
    @PublishedApi
    internal var modCount: Int = 0

    /** The nodes above the place of a change, from the root. [descend] fills it. */
    private var path = IntArray(treeStackSize(keys.size))

    /** How many entries of [path] are in use, and the side of the last one where [descend] ended. */
    private var depth = 0
    private var side = 0

    /** The stack of the last finished iteration, for the next one. An iteration inside another finds none here. */
    private var spareStack: IntArray? = null

    constructor(initialCapacity: Int = DEFAULT_CAPACITY) : this(
        DoubleArray(checkTreeInitialCapacity(initialCapacity) + 1),
        DoubleArray(initialCapacity + 1),
        IntArray(2 * (initialCapacity + 1)),
        IntArray(initialCapacity + 1),
        0,
        1,
        0,
    )

    val size: Int get() = count[root]

    fun isEmpty(): Boolean = root == 0
    fun isNotEmpty(): Boolean = root != 0

    // ---- Nodes. 0 means that there is no such node. ----

    /**
     * Returns the node of [key], for [keyAt], [valueAt], and [setValueAt], or 0 if the map does not hold it.
     *
     * A node stays valid while keys are added and values change. Removing any key, even another one, may leave it
     * standing for another entry or for none, and using it then gives wrong results without an error.
     */
    fun findNode(key: Double): Int {
        val k = keys
        val c = child
        var node = root
        while (node != 0) {
            val x = k[node]
            if ((x.compareTo(key) == 0)) return node
            node = c[2 * node + if ((key.compareTo(x) < 0)) 0 else 1]
        }
        return 0
    }

    /** Returns the node of the greatest key that is at most [key], or 0. */
    fun floorNode(key: Double): Int = nodeBelow(key, true)

    /** Returns the node of the least key that is at least [key], or 0. */
    fun ceilingNode(key: Double): Int = nodeAbove(key, true)

    /** Returns the node of the greatest key that is less than [key], or 0. */
    fun lowerNode(key: Double): Int = nodeBelow(key, false)

    /** Returns the node of the least key that is greater than [key], or 0. */
    fun higherNode(key: Double): Int = nodeAbove(key, false)

    /** Returns 0 if the map is empty. */
    fun firstNode(): Int = treeEnd(child, root, 0)

    /** Returns 0 if the map is empty. */
    fun lastNode(): Int = treeEnd(child, root, 1)

    /** Returns the node with [index] keys before it. */
    fun kthNode(index: Int): Int {
        checkIndex(index)
        return treeKth(child, count, root, index)
    }

    /** Throws `NoSuchElementException` if [node] is 0. */
    fun keyAt(node: Int): Double = if (node == 0) throwNoSuchElement() else keys[node]

    /** Throws `NoSuchElementException` if [node] is 0. */
    fun valueAt(node: Int): Double = if (node == 0) throwNoSuchElement() else values[node]

    /** Throws `NoSuchElementException` if [node] is 0. */
    fun setValueAt(node: Int, value: Double) {
        if (node == 0) throwNoSuchElement()
        values[node] = value
    }

    private fun checkIndex(index: Int) {
        if (index < 0 || index >= size) throwIndexOutOfBounds(index, size)
    }

    /** Whether [key] is less than [bound], or also equal if [inclusive]. */
    private fun isBelow(key: Double, bound: Double, inclusive: Boolean): Boolean =
        if (inclusive) !(bound.compareTo(key) < 0) else (key.compareTo(bound) < 0)

    /** Returns the last node below [key], or also at it if [inclusive]. */
    private fun nodeBelow(key: Double, inclusive: Boolean): Int {
        val k = keys
        val c = child
        var node = root
        var best = 0
        while (node != 0) {
            if (isBelow(k[node], key, inclusive)) {
                best = node
                node = c[2 * node + 1]
            } else {
                node = c[2 * node]
            }
        }
        return best
    }

    /** Returns the first node above [key], or also at it if [inclusive]. */
    private fun nodeAbove(key: Double, inclusive: Boolean): Int {
        val k = keys
        val c = child
        var node = root
        var best = 0
        while (node != 0) {
            if (isBelow(k[node], key, !inclusive)) {
                node = c[2 * node + 1]
            } else {
                best = node
                node = c[2 * node]
            }
        }
        return best
    }

    /** Counts the keys below [key], and also at it if [inclusive]. */
    private fun countBelow(key: Double, inclusive: Boolean): Int {
        val k = keys
        val c = child
        var node = root
        var result = 0
        while (node != 0) {
            if (isBelow(k[node], key, inclusive)) {
                result += count[c[2 * node]] + 1
                node = c[2 * node + 1]
            } else {
                node = c[2 * node]
            }
        }
        return result
    }

    // ---- Reading ----

    operator fun contains(key: Double): Boolean = findNode(key) != 0

    fun containsKey(key: Double): Boolean = findNode(key) != 0

    /** Looks at every entry. */
    fun containsValue(value: Double): Boolean {
        forEachValue { if ((it.compareTo(value) == 0)) return true }
        return false
    }

    /**
     * Returns `0.0` if the map does not hold [key].
     */
    operator fun get(key: Double): Double {
        val node = findNode(key)
        return if (node != 0) values[node] else 0.0
    }

    fun getOrDefault(key: Double, defaultValue: Double): Double {
        val node = findNode(key)
        return if (node != 0) values[node] else defaultValue
    }

    inline fun getOrElse(key: Double, defaultValue: () -> Double): Double {
        val node = findNode(key)
        return if (node != 0) valueAt(node) else defaultValue()
    }

    // ---- Changing ----

    /** Like [findNode], and leaves the way to the result in [path], [depth], and [side], for [insert] and [removeNode]. */
    private fun descend(key: Double): Int {
        val k = keys
        val c = child
        val p = path
        var node = root
        var d = 0
        var s = 0
        while (node != 0) {
            val x = k[node]
            if ((x.compareTo(key) == 0)) break
            p[d++] = node
            s = if ((key.compareTo(x) < 0)) 0 else 1
            node = c[2 * node + s]
        }
        depth = d
        side = s
        return node
    }

    /** Puts [key], which is missing, where [descend] ended. */
    private fun insert(key: Double, value: Double) {
        val added = newNode(key, value)
        if (depth == 0) {
            root = added
        } else {
            child[2 * path[depth - 1] + side] = added
            root = treeClimb(child, count, path, depth, 1)
        }
        modCount++
    }

    private fun newNode(key: Double, value: Double): Int {
        var node = free
        if (node != 0) {
            free = child[2 * node]
        } else {
            node = unused
            if (node == keys.size) grow(node + 1L)
            unused++
        }
        keys[node] = key
        values[node] = value
        child[2 * node] = 0
        child[2 * node + 1] = 0
        count[node] = 1
        return node
    }

    private fun grow(required: Long) {
        val capacity = treeCapacity(keys.size, required)
        keys = keys.copyOf(capacity)
        values = values.copyOf(capacity)
        child = child.copyOf(2 * capacity)
        count = count.copyOf(capacity)
        path = path.copyOf(treeStackSize(capacity))
    }

    operator fun set(key: Double, value: Double) {
        val node = descend(key)
        if (node != 0) values[node] = value else insert(key, value)
    }

    /**
     * Adds the value from [defaultValue] if [key] is missing.
     * Changing the keys from [defaultValue] throws `ConcurrentModificationException`.
     */
    inline fun getOrPut(key: Double, defaultValue: () -> Double): Double {
        val node = findNode(key)
        if (node != 0) return valueAt(node)
        val expected = modCount
        val value = defaultValue()
        if (modCount != expected) throwConcurrentModification()
        set(key, value)
        return value
    }

    /** Returns whether [key] was missing, and only then puts [value]. */
    fun putIfAbsent(key: Double, value: Double): Boolean {
        if (descend(key) != 0) return false
        insert(key, value)
        return true
    }

    /** Returns whether the map holds [key], and only then puts [value]. */
    fun replace(key: Double, value: Double): Boolean {
        val node = findNode(key)
        if (node == 0) return false
        values[node] = value
        return true
    }

    /** Adds [delta] to the value of [key], or puts `0.0 + delta`, as `map[key] += delta` does. Returns the new value. */
    fun addTo(key: Double, delta: Double): Double {
        val node = descend(key)
        if (node == 0) {
            val sum = 0.0 + delta
            insert(key, sum)
            return sum
        }
        val sum = values[node] + delta
        values[node] = sum
        return sum
    }

    /**
     * Puts [value] if [key] is missing, and otherwise the result of [remapping] on the old value and [value], as
     * `MutableMap.merge` does. Returns the new value. Changing the keys from [remapping] throws `ConcurrentModificationException`.
     */
    inline fun merge(key: Double, value: Double, remapping: (old: Double, value: Double) -> Double): Double {
        val node = findNode(key)
        if (node == 0) {
            set(key, value)
            return value
        }
        val expected = modCount
        val merged = remapping(valueAt(node), value)
        if (modCount != expected) throwConcurrentModification()
        setValueAt(node, merged)
        return merged
    }

    /**
     * Puts the result of [transform] on the value of [key], which is what `map[key]` returns, so a missing key
     * gets the value too. Returns the new value. Changing the keys from [transform] throws `ConcurrentModificationException`.
     */
    inline fun update(key: Double, transform: (old: Double) -> Double): Double {
        val node = findNode(key)
        val expected = modCount
        val updated = transform(if (node != 0) valueAt(node) else 0.0)
        if (modCount != expected) throwConcurrentModification()
        if (node != 0) setValueAt(node, updated) else set(key, updated)
        return updated
    }

    /** Returns whether the map held [key]. */
    fun remove(key: Double): Boolean {
        val node = descend(key)
        if (node == 0) return false
        removeNode(node)
        return true
    }

    /** Removes [key] and returns its value, or returns [defaultValue] if the map does not hold it. */
    fun removeOrDefault(key: Double, defaultValue: Double): Double {
        val node = descend(key)
        if (node == 0) return defaultValue
        val value = values[node]
        removeNode(node)
        return value
    }

    /** Removes [target]. [path] and [depth] must lead to it. */
    private fun removeNode(target: Int) {
        val c = child
        var node = target
        var d = depth
        if (c[2 * node] != 0 && c[2 * node + 1] != 0) {
            // The next entry moves here, and its node, which has no left child, goes away instead.
            path[d++] = node
            node = c[2 * node + 1]
            while (c[2 * node] != 0) {
                path[d++] = node
                node = c[2 * node]
            }
            keys[target] = keys[node]
            values[target] = values[node]
        }
        val only = c[2 * node] + c[2 * node + 1]
        if (d == 0) {
            root = only
        } else {
            treeReplaceChild(c, path[d - 1], node, only)
            root = treeClimb(c, count, path, d, -1)
        }
        c[2 * node] = free
        free = node
        modCount++
    }

    /** Makes room for [minCapacity] entries in total. */
    fun ensureCapacity(minCapacity: Int) {
        if (minCapacity >= keys.size) grow(minCapacity + 1L)
    }

    /** Keeps the capacity. Takes O(1). */
    fun clear() {
        root = 0
        unused = 1
        free = 0
        modCount++
    }

    /** Puts every entry of [other]. Its values win. */
    fun putAll(other: DoubleDoubleTreeMap) {
        other.forEach { key, value -> set(key, value) }
    }

    operator fun plusAssign(other: DoubleDoubleTreeMap) {
        putAll(other)
    }

    operator fun minusAssign(key: Double) {
        remove(key)
    }

    /** Returns a new map with the entries of both. The values of [other] win. */
    operator fun plus(other: DoubleDoubleTreeMap): DoubleDoubleTreeMap {
        val result = copy()
        result.putAll(other)
        return result
    }

    /** Returns a new map without [key]. */
    operator fun minus(key: Double): DoubleDoubleTreeMap {
        val result = copy()
        result.remove(key)
        return result
    }

    /** Removes the entries that match. Copies the keys first. Returns whether the map changed. */
    inline fun removeIf(predicate: (key: Double, value: Double) -> Boolean): Boolean {
        val before = size
        for (key in keysToArray()) {
            val expected = modCount
            val matches = predicate(key, valueAt(findNode(key)))
            if (modCount != expected) throwConcurrentModification()
            if (matches) remove(key)
        }
        return size != before
    }

    // ---- Both ends. The functions without a default throw `NoSuchElementException` if the map is empty. ----

    fun firstKey(): Double = keyAt(firstNode())
    fun lastKey(): Double = keyAt(lastNode())
    fun firstValue(): Double = valueAt(firstNode())
    fun lastValue(): Double = valueAt(lastNode())
    fun firstKeyOrDefault(default: Double): Double = firstKeyOrElse { default }
    fun lastKeyOrDefault(default: Double): Double = lastKeyOrElse { default }
    inline fun firstKeyOrElse(default: () -> Double): Double = if (isEmpty()) default() else firstKey()
    inline fun lastKeyOrElse(default: () -> Double): Double = if (isEmpty()) default() else lastKey()

    /** Read [firstKey] and [firstValue] before this. */
    fun removeFirst() {
        if (root == 0) throwEmpty()
        removeKth(0)
    }

    /** Read [lastKey] and [lastValue] before this. */
    fun removeLast() {
        if (root == 0) throwEmpty()
        removeKth(size - 1)
    }

    // ---- Neighbors of a key, which need not be in the map ----

    /** Returns the greatest key that is at most [key]. */
    fun floorKey(key: Double): Double = keyAt(floorNode(key))

    /** Returns the least key that is at least [key]. */
    fun ceilingKey(key: Double): Double = keyAt(ceilingNode(key))

    /** Returns the greatest key that is less than [key]. */
    fun lowerKey(key: Double): Double = keyAt(lowerNode(key))

    /** Returns the least key that is greater than [key]. */
    fun higherKey(key: Double): Double = keyAt(higherNode(key))

    fun hasFloorKey(key: Double): Boolean = floorNode(key) != 0
    fun hasCeilingKey(key: Double): Boolean = ceilingNode(key) != 0
    fun hasLowerKey(key: Double): Boolean = lowerNode(key) != 0
    fun hasHigherKey(key: Double): Boolean = higherNode(key) != 0

    fun floorKeyOrDefault(key: Double, default: Double): Double = floorKeyOrElse(key) { default }
    fun ceilingKeyOrDefault(key: Double, default: Double): Double = ceilingKeyOrElse(key) { default }
    fun lowerKeyOrDefault(key: Double, default: Double): Double = lowerKeyOrElse(key) { default }
    fun higherKeyOrDefault(key: Double, default: Double): Double = higherKeyOrElse(key) { default }

    inline fun floorKeyOrElse(key: Double, default: () -> Double): Double {
        val node = floorNode(key)
        return if (node == 0) default() else keyAt(node)
    }

    inline fun ceilingKeyOrElse(key: Double, default: () -> Double): Double {
        val node = ceilingNode(key)
        return if (node == 0) default() else keyAt(node)
    }

    inline fun lowerKeyOrElse(key: Double, default: () -> Double): Double {
        val node = lowerNode(key)
        return if (node == 0) default() else keyAt(node)
    }

    inline fun higherKeyOrElse(key: Double, default: () -> Double): Double {
        val node = higherNode(key)
        return if (node == 0) default() else keyAt(node)
    }

    // ---- Order statistics ----

    /** Returns the key with [index] keys before it, so `kthKey(0)` is the first. */
    fun kthKey(index: Int): Double = keys[kthNode(index)]

    /** Returns the value of `kthKey(index)`. */
    fun kthValue(index: Int): Double = values[kthNode(index)]

    /** Removes the entry whose key has [index] keys before it. */
    fun removeKth(index: Int) {
        checkIndex(index)
        var node = root
        var d = 0
        var i = index
        while (true) {
            val before = count[child[2 * node]]
            if (i == before) break
            path[d++] = node
            if (i < before) {
                node = child[2 * node]
            } else {
                i -= before + 1
                node = child[2 * node + 1]
            }
        }
        depth = d
        removeNode(node)
    }

    /** Returns how many keys are less than [key], which need not be in the map. */
    fun rank(key: Double): Int = countBelow(key, false)

    /** Counts the keys from [from] to [to], both included. [from] must not be greater than [to]. */
    fun countInRange(from: Double, to: Double): Int = countInRange(from, to, true, true)

    fun countInRange(from: Double, to: Double, fromInclusive: Boolean, toInclusive: Boolean): Int {
        checkOrder(from, to)
        // Negative if `from` equals `to`, is in the map, and both ends are left out.
        return maxOf(0, countBelow(to, toInclusive) - countBelow(from, !fromInclusive))
    }

    private fun checkOrder(from: Double, to: Double) {
        if ((to.compareTo(from) < 0)) throw IllegalArgumentException("Invalid range: $from is greater than $to")
    }

    // ---- Iteration ----

    private fun takeStack(): IntArray {
        val spare = spareStack
        spareStack = null
        if (spare == null || spare.size < path.size) return IntArray(path.size)
        spare[0] = 0
        return spare
    }

    /** Starts an iteration from [side]: 0 for ascending order, 1 for descending. */
    @PublishedApi
    internal fun openStack(side: Int): IntArray {
        val stack = takeStack()
        treePush(child, stack, root, side)
        return stack
    }

    /** Returns the next node, or 0 at the end. Do not use [stack] after that. */
    @PublishedApi
    internal fun nextNode(stack: IntArray, side: Int): Int {
        val node = treeNext(child, stack, side)
        if (node == 0) spareStack = stack
        return node
    }

    @PublishedApi
    internal fun openRange(from: Double, to: Double, fromInclusive: Boolean): IntArray {
        checkOrder(from, to)
        val stack = takeStack()
        var top = 0
        var node = root
        while (node != 0) {
            if (isBelow(keys[node], from, !fromInclusive)) {
                node = child[2 * node + 1]
            } else {
                stack[++top] = node
                node = child[2 * node]
            }
        }
        stack[0] = top
        return stack
    }

    /** Like [nextNode] in ascending order, and also ends after [to]. */
    @PublishedApi
    internal fun nextNodeUntil(stack: IntArray, to: Double, toInclusive: Boolean): Int {
        val node = nextNode(stack, 0)
        if (node == 0 || isBelow(keys[node], to, toInclusive)) return node
        spareStack = stack
        return 0
    }

    /**
     * Visits every entry in ascending order of the keys. Adding or removing keys from [action] throws
     * `ConcurrentModificationException`. Changing values is fine.
     */
    inline fun forEach(action: (key: Double, value: Double) -> Unit) {
        val expected = modCount
        val stack = openStack(0)
        var node = nextNode(stack, 0)
        while (node != 0) {
            action(keyAt(node), valueAt(node))
            if (modCount != expected) throwConcurrentModification()
            node = nextNode(stack, 0)
        }
    }

    inline fun forEachKey(action: (key: Double) -> Unit) {
        val expected = modCount
        val stack = openStack(0)
        var node = nextNode(stack, 0)
        while (node != 0) {
            action(keyAt(node))
            if (modCount != expected) throwConcurrentModification()
            node = nextNode(stack, 0)
        }
    }

    /** Visits the values in ascending order of their keys. */
    inline fun forEachValue(action: (value: Double) -> Unit) {
        val expected = modCount
        val stack = openStack(0)
        var node = nextNode(stack, 0)
        while (node != 0) {
            action(valueAt(node))
            if (modCount != expected) throwConcurrentModification()
            node = nextNode(stack, 0)
        }
    }

    /** Like [forEach], in descending order. */
    inline fun forEachDescending(action: (key: Double, value: Double) -> Unit) {
        val expected = modCount
        val stack = openStack(1)
        var node = nextNode(stack, 1)
        while (node != 0) {
            action(keyAt(node), valueAt(node))
            if (modCount != expected) throwConcurrentModification()
            node = nextNode(stack, 1)
        }
    }

    /** Like [forEach], for the keys from [from] to [to], both included. [from] must not be greater than [to]. */
    inline fun forEachInRange(from: Double, to: Double, action: (key: Double, value: Double) -> Unit) {
        forEachInRange(from, to, true, true, action)
    }

    // Not default arguments: those of an inline function leave a method that boxes.
    inline fun forEachInRange(
        from: Double,
        to: Double,
        fromInclusive: Boolean,
        toInclusive: Boolean,
        action: (key: Double, value: Double) -> Unit,
    ) {
        val expected = modCount
        val stack = openRange(from, to, fromInclusive)
        var node = nextNodeUntil(stack, to, toInclusive)
        while (node != 0) {
            action(keyAt(node), valueAt(node))
            if (modCount != expected) throwConcurrentModification()
            node = nextNodeUntil(stack, to, toInclusive)
        }
    }

    /**
     * For `for ((key, value) in map)`, in ascending order of the keys. Every step returns the same [Cursor], so an entry
     * kept past its step changes. Fails fast if keys are added or removed, at the next step: [Cursor.key] and
     * [Cursor.value] read after such a change, in the same step, may give another entry. Destructuring reads both at the
     * start of the step. Prefer [forEach] where the first run's allocation matters.
     */
    operator fun iterator(): Cursor = Cursor()

    inner class Cursor internal constructor() {
        private val expected = modCount
        private val stack = openStack(0)
        private var upcoming = nextNode(stack, 0)
        private var current = 0

        /** Checks at the end, where a change on the last entry would otherwise look like a finished loop. */
        operator fun hasNext(): Boolean {
            if (upcoming != 0) return true
            if (modCount != expected) throwConcurrentModification()
            return false
        }

        operator fun next(): Cursor {
            if (modCount != expected) throwConcurrentModification()
            if (upcoming == 0) throwNoSuchElement()
            current = upcoming
            upcoming = nextNode(stack, 0)
            return this
        }

        val key: Double get() = keyAt(current)
        val value: Double get() = valueAt(current)

        operator fun component1(): Double = keyAt(current)
        operator fun component2(): Double = valueAt(current)
    }

    // ---- Other results ----

    /** Returns the keys in ascending order. */
    fun keysToArray(): DoubleArray {
        val result = DoubleArray(size)
        var i = 0
        forEachKey { result[i++] = it }
        return result
    }

    /** Returns the values in ascending order of their keys, the same order as [keysToArray]. */
    fun valuesToArray(): DoubleArray {
        val result = DoubleArray(size)
        var i = 0
        forEachValue { result[i++] = it }
        return result
    }

    /** Keeps the capacity, as `DoubleList.copy` does. */
    fun copy(): DoubleDoubleTreeMap =
        DoubleDoubleTreeMap(keys.copyOf(), values.copyOf(), child.copyOf(), count.copyOf(), root, unused, free)

    /** Lists the entries as `{key=value, ...}`, the same as a standard map. */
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

    /** Only another DoubleDoubleTreeMap can be equal. Use `toMap()` to compare with a `Map`. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DoubleDoubleTreeMap || size != other.size) return false
        // Values compare with `equals`, so the type arguments of the other map do not matter.
        val that = other as DoubleDoubleTreeMap
        forEach { key, value ->
            val node = that.findNode(key)
            if (node == 0 || !(that.values[node].compareTo(value) == 0)) return false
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
