// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeTreeSet.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A sorted set of Double that never boxes its elements. Replaces `java.util.TreeSet<Double>`, and also finds the k-th
 * element and the rank of a value. Those, and adding, removing, and searching, take O(log n).
 *
 * Iteration is in ascending order.
 *
 * Elements follow `compareTo`, not `<` and `==`: `NaN` equals itself and is the greatest, and `-0.0` comes before `0.0`.
 *
 * `s + x` copies the whole set, so a loop of `s = s + x` is O(n^2). Use `+=` in loops, and declare the
 * set with `val`, because `s += x` on a `var` is ambiguous between `plus` and `plusAssign`.
 *
 * The constructor argument is a number of elements to reserve room for: `DoubleTreeSet(3)` is empty.
 */
class DoubleTreeSet private constructor(
    /** A weight-balanced tree in parallel arrays, laid out as TreeSupport.kt describes. */
    @JvmField internal var keys: DoubleArray,
    @JvmField internal var child: IntArray,
    @JvmField internal var count: IntArray,
    @JvmField internal var root: Int,
    /** Nodes from here on were never used. */
    private var unused: Int,
    /** The first removed node, or 0. Each one's left child is the next. */
    private var free: Int,
) {
    /** Counts changes, so that iteration can fail instead of skipping or repeating elements. */
    @JvmField
    @PublishedApi
    internal var modCount: Int = 0

    /** The nodes above the place of a change, from the root. */
    private var path = IntArray(treeStackSize(keys.size))

    /** The stack of the last finished iteration, for the next one. An iteration inside another finds none here. */
    private var spareStack: IntArray? = null

    constructor(initialCapacity: Int = DEFAULT_CAPACITY) :
        this(DoubleArray(checkTreeInitialCapacity(initialCapacity) + 1), IntArray(2 * (initialCapacity + 1)), IntArray(initialCapacity + 1), 0, 1, 0)

    val size: Int get() = count[root]

    fun isEmpty(): Boolean = root == 0
    fun isNotEmpty(): Boolean = root != 0

    // ---- Searching. A result of 0 means that there is no such node. ----

    @PublishedApi
    internal fun keyAt(node: Int): Double = keys[node]

    private fun keyOrThrow(node: Int): Double = if (node == 0) throwNoSuchElement() else keys[node]

    /** Whether [key] is less than [value], or also equal if [inclusive]. */
    private fun isBelow(key: Double, value: Double, inclusive: Boolean): Boolean =
        if (inclusive) !(value.compareTo(key) < 0) else (key.compareTo(value) < 0)

    /** Returns the last node below [value], or also at it if [inclusive]. */
    @PublishedApi
    internal fun nodeBelow(value: Double, inclusive: Boolean): Int {
        val k = keys
        val c = child
        var node = root
        var best = 0
        while (node != 0) {
            if (isBelow(k[node], value, inclusive)) {
                best = node
                node = c[2 * node + 1]
            } else {
                node = c[2 * node]
            }
        }
        return best
    }

    /** Returns the first node above [value], or also at it if [inclusive]. */
    @PublishedApi
    internal fun nodeAbove(value: Double, inclusive: Boolean): Int {
        val k = keys
        val c = child
        var node = root
        var best = 0
        while (node != 0) {
            if (isBelow(k[node], value, !inclusive)) {
                node = c[2 * node + 1]
            } else {
                best = node
                node = c[2 * node]
            }
        }
        return best
    }

    /** Counts the elements below [value], and also at it if [inclusive]. */
    private fun countBelow(value: Double, inclusive: Boolean): Int {
        val k = keys
        val c = child
        var node = root
        var result = 0
        while (node != 0) {
            if (isBelow(k[node], value, inclusive)) {
                result += count[c[2 * node]] + 1
                node = c[2 * node + 1]
            } else {
                node = c[2 * node]
            }
        }
        return result
    }

    operator fun contains(value: Double): Boolean {
        val k = keys
        val c = child
        var node = root
        while (node != 0) {
            val key = k[node]
            if ((key.compareTo(value) == 0)) return true
            node = c[2 * node + if ((value.compareTo(key) < 0)) 0 else 1]
        }
        return false
    }

    // ---- Changing ----

    /** Returns whether [value] was new. */
    fun add(value: Double): Boolean {
        var node = root
        var depth = 0
        var side = 0
        while (node != 0) {
            val key = keys[node]
            if ((key.compareTo(value) == 0)) return false
            path[depth++] = node
            side = if ((value.compareTo(key) < 0)) 0 else 1
            node = child[2 * node + side]
        }
        val added = newNode(value)
        if (depth == 0) {
            root = added
        } else {
            child[2 * path[depth - 1] + side] = added
            root = treeClimb(child, count, path, depth, 1)
        }
        modCount++
        return true
    }

    private fun newNode(value: Double): Int {
        var node = free
        if (node != 0) {
            free = child[2 * node]
        } else {
            node = unused
            if (node == keys.size) grow(node + 1L)
            unused++
        }
        keys[node] = value
        child[2 * node] = 0
        child[2 * node + 1] = 0
        count[node] = 1
        return node
    }

    private fun grow(required: Long) {
        val capacity = treeCapacity(keys.size, required)
        keys = keys.copyOf(capacity)
        child = child.copyOf(2 * capacity)
        count = count.copyOf(capacity)
        path = path.copyOf(treeStackSize(capacity))
    }

    /** Returns whether [value] was in the set. */
    fun remove(value: Double): Boolean {
        var node = root
        var depth = 0
        while (node != 0) {
            val key = keys[node]
            if ((key.compareTo(value) == 0)) {
                removeNode(node, depth)
                return true
            }
            path[depth++] = node
            node = child[2 * node + if ((value.compareTo(key) < 0)) 0 else 1]
        }
        return false
    }

    /** Removes [target]. The first [depthOfTarget] entries of [path] must lead to it. */
    private fun removeNode(target: Int, depthOfTarget: Int) {
        val c = child
        var node = target
        var depth = depthOfTarget
        if (c[2 * node] != 0 && c[2 * node + 1] != 0) {
            // The next element moves here, and its node, which has no left child, goes away instead.
            path[depth++] = node
            node = c[2 * node + 1]
            while (c[2 * node] != 0) {
                path[depth++] = node
                node = c[2 * node]
            }
            keys[target] = keys[node]
        }
        val only = c[2 * node] + c[2 * node + 1]
        if (depth == 0) {
            root = only
        } else {
            treeReplaceChild(c, path[depth - 1], node, only)
            root = treeClimb(c, count, path, depth, -1)
        }
        c[2 * node] = free
        free = node
        modCount++
    }

    /** Makes room for [minCapacity] elements in total. */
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

    operator fun plusAssign(value: Double) {
        add(value)
    }

    operator fun plusAssign(other: DoubleTreeSet) {
        addAll(other)
    }

    operator fun minusAssign(value: Double) {
        remove(value)
    }

    operator fun minusAssign(other: DoubleTreeSet) {
        removeAll(other)
    }

    /** Returns whether the set changed. */
    fun addAll(values: DoubleArray): Boolean {
        val before = size
        for (x in values) add(x)
        return size != before
    }

    /** Returns whether the set changed. */
    fun addAll(other: DoubleTreeSet): Boolean {
        val before = size
        other.forEach { add(it) }
        return size != before
    }

    /** Returns whether the set changed. */
    fun removeAll(other: DoubleTreeSet): Boolean {
        // Goes through the smaller set. This also covers `s.removeAll(s)`, which must not change what it iterates.
        if (other.size >= size) return removeIf { it in other }
        val before = size
        other.forEach { remove(it) }
        return size != before
    }

    /** Keeps only the elements that are also in [other]. Returns whether the set changed. */
    fun retainAll(other: DoubleTreeSet): Boolean = removeIf { it !in other }

    fun containsAll(other: DoubleTreeSet): Boolean {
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

    // ---- Both ends. The `poll` functions remove what they return. ----

    fun first(): Double = if (root == 0) throwEmpty() else keys[treeEnd(child, root, 0)]
    fun last(): Double = if (root == 0) throwEmpty() else keys[treeEnd(child, root, 1)]
    fun firstOrDefault(default: Double): Double = if (root == 0) default else first()
    fun lastOrDefault(default: Double): Double = if (root == 0) default else last()
    inline fun firstOrElse(default: () -> Double): Double = if (isEmpty()) default() else first()
    inline fun lastOrElse(default: () -> Double): Double = if (isEmpty()) default() else last()

    fun pollFirst(): Double = if (root == 0) throwEmpty() else removeKth(0)
    fun pollLast(): Double = if (root == 0) throwEmpty() else removeKth(size - 1)
    fun pollFirstOrDefault(default: Double): Double = if (root == 0) default else removeKth(0)
    fun pollLastOrDefault(default: Double): Double = if (root == 0) default else removeKth(size - 1)
    inline fun pollFirstOrElse(default: () -> Double): Double = if (isEmpty()) default() else pollFirst()
    inline fun pollLastOrElse(default: () -> Double): Double = if (isEmpty()) default() else pollLast()

    // ---- Neighbors of a value, which need not be in the set ----

    /** Returns the greatest element that is at most [value]. */
    fun floor(value: Double): Double = keyOrThrow(nodeBelow(value, true))

    /** Returns the least element that is at least [value]. */
    fun ceiling(value: Double): Double = keyOrThrow(nodeAbove(value, true))

    /** Returns the greatest element that is less than [value]. */
    fun lower(value: Double): Double = keyOrThrow(nodeBelow(value, false))

    /** Returns the least element that is greater than [value]. */
    fun higher(value: Double): Double = keyOrThrow(nodeAbove(value, false))

    fun hasFloor(value: Double): Boolean = nodeBelow(value, true) != 0
    fun hasCeiling(value: Double): Boolean = nodeAbove(value, true) != 0
    fun hasLower(value: Double): Boolean = nodeBelow(value, false) != 0
    fun hasHigher(value: Double): Boolean = nodeAbove(value, false) != 0

    fun floorOrDefault(value: Double, default: Double): Double = floorOrElse(value) { default }
    fun ceilingOrDefault(value: Double, default: Double): Double = ceilingOrElse(value) { default }
    fun lowerOrDefault(value: Double, default: Double): Double = lowerOrElse(value) { default }
    fun higherOrDefault(value: Double, default: Double): Double = higherOrElse(value) { default }

    inline fun floorOrElse(value: Double, default: () -> Double): Double {
        val node = nodeBelow(value, true)
        return if (node == 0) default() else keyAt(node)
    }

    inline fun ceilingOrElse(value: Double, default: () -> Double): Double {
        val node = nodeAbove(value, true)
        return if (node == 0) default() else keyAt(node)
    }

    inline fun lowerOrElse(value: Double, default: () -> Double): Double {
        val node = nodeBelow(value, false)
        return if (node == 0) default() else keyAt(node)
    }

    inline fun higherOrElse(value: Double, default: () -> Double): Double {
        val node = nodeAbove(value, false)
        return if (node == 0) default() else keyAt(node)
    }

    // ---- Order statistics ----

    /** Returns the element with [index] elements before it, so `kth(0)` is the first. */
    fun kth(index: Int): Double {
        if (index < 0 || index >= size) throwIndexOutOfBounds(index, size)
        return keys[treeKth(child, count, root, index)]
    }

    /** Removes the element with [index] elements before it and returns it. */
    fun removeKth(index: Int): Double {
        if (index < 0 || index >= size) throwIndexOutOfBounds(index, size)
        var node = root
        var depth = 0
        var i = index
        while (true) {
            val before = count[child[2 * node]]
            if (i == before) break
            path[depth++] = node
            if (i < before) {
                node = child[2 * node]
            } else {
                i -= before + 1
                node = child[2 * node + 1]
            }
        }
        val value = keys[node]
        removeNode(node, depth)
        return value
    }

    /** Returns how many elements are less than [value], which need not be in the set. */
    fun rank(value: Double): Int = countBelow(value, false)

    /** Counts the elements from [from] to [to], both included. [from] must not be greater than [to]. */
    fun countInRange(from: Double, to: Double): Int = countInRange(from, to, true, true)

    fun countInRange(from: Double, to: Double, fromInclusive: Boolean, toInclusive: Boolean): Int {
        checkOrder(from, to)
        // Negative if `from` equals `to`, is in the set, and both ends are left out.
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

    /** Visits every element in ascending order. Changing the set from [action] throws `ConcurrentModificationException`. */
    inline fun forEach(action: (Double) -> Unit) {
        val expected = modCount
        val stack = openStack(0)
        var node = nextNode(stack, 0)
        while (node != 0) {
            action(keyAt(node))
            if (modCount != expected) throwConcurrentModification()
            node = nextNode(stack, 0)
        }
    }

    /** Like [forEach], in descending order. */
    inline fun forEachDescending(action: (Double) -> Unit) {
        val expected = modCount
        val stack = openStack(1)
        var node = nextNode(stack, 1)
        while (node != 0) {
            action(keyAt(node))
            if (modCount != expected) throwConcurrentModification()
            node = nextNode(stack, 1)
        }
    }

    /** Like [forEach], for the elements from [from] to [to], both included. [from] must not be greater than [to]. */
    inline fun forEachInRange(from: Double, to: Double, action: (Double) -> Unit) {
        forEachInRange(from, to, true, true, action)
    }

    // Not default arguments: those of an inline function leave a method that boxes.
    inline fun forEachInRange(from: Double, to: Double, fromInclusive: Boolean, toInclusive: Boolean, action: (Double) -> Unit) {
        val expected = modCount
        val stack = openRange(from, to, fromInclusive)
        var node = nextNodeUntil(stack, to, toInclusive)
        while (node != 0) {
            action(keyAt(node))
            if (modCount != expected) throwConcurrentModification()
            node = nextNodeUntil(stack, to, toInclusive)
        }
    }

    /** Ascending. Fails fast if the set changes. Prefer [forEach] where the first run's allocation matters. */
    operator fun iterator(): DoubleIterator = TreeSetIterator(this)

    private class TreeSetIterator(private val set: DoubleTreeSet) : DoubleIterator() {
        private val expected = set.modCount
        private val stack = set.openStack(0)
        private var node = set.nextNode(stack, 0)

        /** Checks at the end, where a change on the last element would otherwise look like a finished loop. */
        override fun hasNext(): Boolean {
            if (node != 0) return true
            if (set.modCount != expected) throwConcurrentModification()
            return false
        }

        override fun nextDouble(): Double {
            if (set.modCount != expected) throwConcurrentModification()
            if (node == 0) throwNoSuchElement()
            val value = set.keyAt(node)
            node = set.nextNode(stack, 0)
            return value
        }
    }

    // ---- New sets and other results ----

    /** Returns a new set. */
    operator fun plus(value: Double): DoubleTreeSet {
        val result = copy()
        result.add(value)
        return result
    }

    operator fun plus(other: DoubleTreeSet): DoubleTreeSet = union(other)

    operator fun minus(value: Double): DoubleTreeSet {
        val result = copy()
        result.remove(value)
        return result
    }

    operator fun minus(other: DoubleTreeSet): DoubleTreeSet = subtract(other)

    /** Returns a new set of the elements in either set. */
    infix fun union(other: DoubleTreeSet): DoubleTreeSet {
        val result = copy()
        result.addAll(other)
        return result
    }

    /** Returns a new set of the elements in both sets. */
    infix fun intersect(other: DoubleTreeSet): DoubleTreeSet {
        if (other.size < size) return other.intersect(this)
        val result = DoubleTreeSet()
        forEach { if (it in other) result.add(it) }
        return result
    }

    /** Returns a new set of the elements that are not in [other]. */
    infix fun subtract(other: DoubleTreeSet): DoubleTreeSet {
        val result = copy()
        result.removeAll(other)
        return result
    }

    /** Keeps the capacity, as `DoubleList.copy` does. */
    fun copy(): DoubleTreeSet = DoubleTreeSet(keys.copyOf(), child.copyOf(), count.copyOf(), root, unused, free)

    /** Returns the elements in ascending order. */
    fun toDoubleArray(): DoubleArray {
        val result = DoubleArray(size)
        var i = 0
        forEach { result[i++] = it }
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

    /** Only another DoubleTreeSet can be equal. Use `toSet()` to compare with a `Set`. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is DoubleTreeSet && size == other.size && toDoubleArray().contentEquals(other.toDoubleArray())
    }

    /** Matches `Set.hashCode`. */
    override fun hashCode(): Int {
        var result = 0
        forEach { result += it.hashCode() }
        return result
    }
}

fun doubleTreeSetOf(vararg values: Double): DoubleTreeSet {
    val result = DoubleTreeSet(values.size)
    result.addAll(values)
    return result
}
