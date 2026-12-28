// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

/**
 * A sorted set of KType that can hold several copies of an element, and never boxes them. Use it where C++ has
 * `std::multiset`, or instead of a `TreeMap` of counts. Also finds the k-th element and the rank of a value. Those, and
 * adding, removing, and searching, take O(log n) for n distinct elements, however many copies there are.
 *
 * [removeOne] removes one copy and [removeAll] removes them all. `s += x` adds one copy, and `s -= x` removes one.
 *
 * Iteration is in ascending order and visits every copy. [forEachDistinct] visits each element once, with its count.
//#if K_FLOATING
 *
 * Elements follow `compareTo`, not `<` and `==`: `NaN` equals itself and is the greatest, and `-0.0` comes before `0.0`.
//#endif
 *
 * `s + x` copies the whole multiset, so a loop of `s = s + x` is O(n^2). Use `+=` in loops, and declare the
 * multiset with `val`, because `s += x` on a `var` is ambiguous between `plus` and `plusAssign`.
 *
 * The constructor argument is a number of distinct elements to reserve room for: `KTypeTreeMultiset(3)` is empty.
 */
class KTypeTreeMultiset private constructor(
    /** A weight-balanced tree in parallel arrays, laid out as TreeSupport.kt describes. Copies share a node. */
    @JvmField internal var keys: KTypeArray,
    @JvmField internal var child: IntArray,
    /** Distinct elements in each subtree, for the balance. */
    @JvmField internal var count: IntArray,
    /** Every copy in each subtree. The copies at a node are what its children leave of it. */
    @JvmField internal var total: IntArray,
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

    /** The nodes above the place of a change, from the root, and then the node there. */
    private var path = IntArray(treeStackSize(keys.size))

    /** The stack of the last finished iteration, for the next one. An iteration inside another finds none here. */
    private var spareStack: IntArray? = null

    constructor(initialCapacity: Int = DEFAULT_CAPACITY) : this(
        KTypeArray(checkTreeInitialCapacity(initialCapacity) + 1),
        IntArray(2 * (initialCapacity + 1)),
        IntArray(initialCapacity + 1),
        IntArray(initialCapacity + 1),
        0,
        1,
        0,
    )

    /** The number of elements, with every copy. At most `Int.MAX_VALUE`; adding more throws. */
    val size: Int get() = total[root]

    /** The number of different elements. */
    val distinctSize: Int get() = count[root]

    fun isEmpty(): Boolean = root == 0
    fun isNotEmpty(): Boolean = root != 0

    // ---- Searching. A result of 0 means that there is no such node. ----

    @PublishedApi
    internal fun keyAt(node: Int): KType = keys[node]

    private fun keyOrThrow(node: Int): KType = if (node == 0) throwNoSuchElement() else keys[node]

    /** Returns the number of copies at [node], which is 0 for node 0. */
    @PublishedApi
    internal fun copiesAt(node: Int): Int = total[node] - total[child[2 * node]] - total[child[2 * node + 1]]

    /** Whether [key] is less than [value], or also equal if [inclusive]. */
    private fun isBelow(key: KType, value: KType, inclusive: Boolean): Boolean =
        if (inclusive) !K_LT(value, key) else K_LT(key, value)

    /** Returns the last node below [value], or also at it if [inclusive]. */
    @PublishedApi
    internal fun nodeBelow(value: KType, inclusive: Boolean): Int {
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
    internal fun nodeAbove(value: KType, inclusive: Boolean): Int {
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

    /** Counts the copies of the elements below [value], and also at it if [inclusive]. */
    private fun countBelow(value: KType, inclusive: Boolean): Int {
        val k = keys
        val c = child
        val t = total
        var node = root
        var result = 0
        while (node != 0) {
            if (isBelow(k[node], value, inclusive)) {
                val right = c[2 * node + 1]
                result += t[node] - t[right]
                node = right
            } else {
                node = c[2 * node]
            }
        }
        return result
    }

    operator fun contains(value: KType): Boolean {
        val k = keys
        val c = child
        var node = root
        while (node != 0) {
            val key = k[node]
            if (K_EQ(key, value)) return true
            node = c[2 * node + if (K_LT(value, key)) 0 else 1]
        }
        return false
    }

    /** Returns how many copies of [value] there are, which is 0 if it is missing. */
    fun count(value: KType): Int {
        val k = keys
        val c = child
        var node = root
        while (node != 0) {
            val key = k[node]
            if (K_EQ(key, value)) return copiesAt(node)
            node = c[2 * node + if (K_LT(value, key)) 0 else 1]
        }
        return 0
    }

    // ---- Changing ----

    /** Puts the nodes above [value] in [path], and then its node, or 0 if it is missing. Returns how many are above. */
    private fun descend(value: KType): Int {
        val k = keys
        val c = child
        val p = path
        var node = root
        var depth = 0
        while (node != 0) {
            p[depth] = node
            val key = k[node]
            if (K_EQ(key, value)) return depth
            depth++
            node = c[2 * node + if (K_LT(value, key)) 0 else 1]
        }
        p[depth] = 0
        return depth
    }

    /** Like the other [descend], to the element with [index] copies before it. The index must be valid. */
    private fun descendToKth(index: Int): Int {
        val c = child
        val t = total
        val p = path
        var node = root
        var depth = 0
        var i = index
        while (true) {
            p[depth] = node
            val left = c[2 * node]
            val right = c[2 * node + 1]
            val through = t[node] - t[right]
            if (i < t[left]) {
                node = left
            } else if (i < through) {
                return depth
            } else {
                i -= through
                node = right
            }
            depth++
        }
    }

    /** Adds one copy. */
    fun add(value: KType) {
        add(value, 1)
    }

    /** Adds [count] copies of [value], so `s.add(x, 3)` adds three. [count] must not be negative. */
    fun add(value: KType, count: Int) {
        if (count < 0) throw IllegalArgumentException("Negative count: $count")
        checkRoom(count)
        if (count == 0) return
        val depth = descend(value)
        val found = path[depth]
        if (found != 0) {
            addToTotals(0, depth + 1, count)
        } else {
            val added = newNode(value, count)
            if (depth == 0) {
                root = added
            } else {
                val parent = path[depth - 1]
                child[2 * parent + if (K_LT(value, keys[parent])) 0 else 1] = added
                addToTotals(0, depth, count)
                root = treeClimb(child, this.count, path, depth, 1, total)
            }
        }
        modCount++
    }

    private fun checkRoom(more: Int) {
        if (more > Int.MAX_VALUE - size) throw IllegalStateException("Too many elements: $size and $more more")
    }

    /** Adds [delta] to the totals of the nodes at [from] until [to] in [path]. */
    private fun addToTotals(from: Int, to: Int, delta: Int) {
        for (i in from until to) total[path[i]] += delta
    }

    private fun newNode(value: KType, copies: Int): Int {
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
        total[node] = copies
        return node
    }

    private fun grow(required: Long) {
        val capacity = treeCapacity(keys.size, required)
        keys = keys.copyOf(capacity)
        child = child.copyOf(2 * capacity)
        count = count.copyOf(capacity)
        total = total.copyOf(capacity)
        path = path.copyOf(treeStackSize(capacity))
    }

    /** Removes one copy. Returns whether there was one. */
    fun removeOne(value: KType): Boolean {
        val depth = descend(value)
        if (path[depth] == 0) return false
        removeOneAt(depth)
        return true
    }

    /** Removes every copy of [value]. Returns how many there were. */
    fun removeAll(value: KType): Int {
        val depth = descend(value)
        val copies = copiesAt(path[depth])
        if (copies != 0) removeNode(depth, copies)
        return copies
    }

    /** Removes one copy of the element that [path] leads to, below [depth] others. */
    private fun removeOneAt(depth: Int) {
        if (copiesAt(path[depth]) == 1) {
            removeNode(depth, 1)
        } else {
            addToTotals(0, depth + 1, -1)
            modCount++
        }
    }

    /** Removes the element that [path] leads to, below [depthOfTarget] others, with all of its [copies]. */
    private fun removeNode(depthOfTarget: Int, copies: Int) {
        val c = child
        val target = path[depthOfTarget]
        var node = target
        var depth = depthOfTarget
        addToTotals(0, depth, -copies)
        if (c[2 * node] != 0 && c[2 * node + 1] != 0) {
            // The next element moves here with its copies, and its node, which has no left child, goes away instead.
            depth++
            node = c[2 * node + 1]
            while (c[2 * node] != 0) {
                path[depth++] = node
                node = c[2 * node]
            }
            addToTotals(depthOfTarget + 1, depth, -copiesAt(node))
            total[target] -= copies
            keys[target] = keys[node]
        }
        val only = c[2 * node] + c[2 * node + 1]
        if (depth == 0) {
            root = only
        } else {
            treeReplaceChild(c, path[depth - 1], node, only)
            root = treeClimb(c, count, path, depth, -1, total)
        }
        c[2 * node] = free
        free = node
        modCount++
    }

    /** Makes room for [minCapacity] distinct elements in total. */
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

    /** Adds one copy. */
    operator fun plusAssign(value: KType) {
        add(value)
    }

    operator fun plusAssign(other: KTypeTreeMultiset) {
        addAll(other)
    }

    /** Removes one copy, if there is one. */
    operator fun minusAssign(value: KType) {
        removeOne(value)
    }

    fun addAll(values: KTypeArray) {
        for (x in values) add(x)
    }

    /** Adds every copy in [other]. */
    fun addAll(other: KTypeTreeMultiset) {
        checkRoom(other.size)
        // `s.addAll(s)` must not change what it iterates.
        val source = if (other === this) copy() else other
        source.forEachDistinct { x, copies -> add(x, copies) }
    }

    /**
     * Removes every copy of the elements that match. Calls [predicate] once for each distinct element, and copies those
     * first. Returns whether the multiset changed.
     */
    inline fun removeIf(predicate: (KType) -> Boolean): Boolean {
        val before = distinctSize
        for (x in toDistinctKTypeArray()) {
            val expected = modCount
            val matches = predicate(x)
            if (modCount != expected) throwConcurrentModification()
            if (matches) removeAll(x)
        }
        return distinctSize != before
    }

    // ---- Both ends. The `poll` functions remove one copy and return it. ----

    fun first(): KType = if (root == 0) throwEmpty() else keys[treeEnd(child, root, 0)]
    fun last(): KType = if (root == 0) throwEmpty() else keys[treeEnd(child, root, 1)]
    fun firstOrDefault(default: KType): KType = if (root == 0) default else first()
    fun lastOrDefault(default: KType): KType = if (root == 0) default else last()
    inline fun firstOrElse(default: () -> KType): KType = if (isEmpty()) default() else first()
    inline fun lastOrElse(default: () -> KType): KType = if (isEmpty()) default() else last()

    fun pollFirst(): KType = if (root == 0) throwEmpty() else removeKth(0)
    fun pollLast(): KType = if (root == 0) throwEmpty() else removeKth(size - 1)
    fun pollFirstOrDefault(default: KType): KType = if (root == 0) default else removeKth(0)
    fun pollLastOrDefault(default: KType): KType = if (root == 0) default else removeKth(size - 1)
    inline fun pollFirstOrElse(default: () -> KType): KType = if (isEmpty()) default() else pollFirst()
    inline fun pollLastOrElse(default: () -> KType): KType = if (isEmpty()) default() else pollLast()

    // ---- Neighbors of a value, which need not be in the multiset ----

    /** Returns the greatest element that is at most [value]. */
    fun floor(value: KType): KType = keyOrThrow(nodeBelow(value, true))

    /** Returns the least element that is at least [value]. */
    fun ceiling(value: KType): KType = keyOrThrow(nodeAbove(value, true))

    /** Returns the greatest element that is less than [value]. */
    fun lower(value: KType): KType = keyOrThrow(nodeBelow(value, false))

    /** Returns the least element that is greater than [value]. */
    fun higher(value: KType): KType = keyOrThrow(nodeAbove(value, false))

    fun hasFloor(value: KType): Boolean = nodeBelow(value, true) != 0
    fun hasCeiling(value: KType): Boolean = nodeAbove(value, true) != 0
    fun hasLower(value: KType): Boolean = nodeBelow(value, false) != 0
    fun hasHigher(value: KType): Boolean = nodeAbove(value, false) != 0

    fun floorOrDefault(value: KType, default: KType): KType = floorOrElse(value) { default }
    fun ceilingOrDefault(value: KType, default: KType): KType = ceilingOrElse(value) { default }
    fun lowerOrDefault(value: KType, default: KType): KType = lowerOrElse(value) { default }
    fun higherOrDefault(value: KType, default: KType): KType = higherOrElse(value) { default }

    inline fun floorOrElse(value: KType, default: () -> KType): KType {
        val node = nodeBelow(value, true)
        return if (node == 0) default() else keyAt(node)
    }

    inline fun ceilingOrElse(value: KType, default: () -> KType): KType {
        val node = nodeAbove(value, true)
        return if (node == 0) default() else keyAt(node)
    }

    inline fun lowerOrElse(value: KType, default: () -> KType): KType {
        val node = nodeBelow(value, false)
        return if (node == 0) default() else keyAt(node)
    }

    inline fun higherOrElse(value: KType, default: () -> KType): KType {
        val node = nodeAbove(value, false)
        return if (node == 0) default() else keyAt(node)
    }

    // ---- Order statistics. Every copy counts. ----

    /** Returns the element with [index] copies before it in ascending order, so `kth(0)` is the first. */
    fun kth(index: Int): KType {
        if (index < 0 || index >= size) throwIndexOutOfBounds(index, size)
        return keys[path[descendToKth(index)]]
    }

    /** Removes one copy of `kth(index)` and returns it. */
    fun removeKth(index: Int): KType {
        if (index < 0 || index >= size) throwIndexOutOfBounds(index, size)
        val depth = descendToKth(index)
        val value = keys[path[depth]]
        removeOneAt(depth)
        return value
    }

    /** Returns how many elements are less than [value], with every copy. [value] need not be in the multiset. */
    fun rank(value: KType): Int = countBelow(value, false)

    /** Counts the copies from [from] to [to], both included. [from] must not be greater than [to]. */
    fun countInRange(from: KType, to: KType): Int = countInRange(from, to, true, true)

    fun countInRange(from: KType, to: KType, fromInclusive: Boolean, toInclusive: Boolean): Int {
        checkOrder(from, to)
        // Negative if `from` equals `to`, is in the multiset, and both ends are left out.
        return maxOf(0, countBelow(to, toInclusive) - countBelow(from, !fromInclusive))
    }

    private fun checkOrder(from: KType, to: KType) {
        if (K_LT(to, from)) throw IllegalArgumentException("Invalid range: $from is greater than $to")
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
    internal fun openRange(from: KType, to: KType, fromInclusive: Boolean): IntArray {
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
    internal fun nextNodeUntil(stack: IntArray, to: KType, toInclusive: Boolean): Int {
        val node = nextNode(stack, 0)
        if (node == 0 || isBelow(keys[node], to, toInclusive)) return node
        spareStack = stack
        return 0
    }

    /** Visits every copy in ascending order. Changing the multiset from [action] throws `ConcurrentModificationException`. */
    inline fun forEach(action: (KType) -> Unit) {
        forEachDistinct { x, copies ->
            val expected = modCount
            for (i in 0 until copies) {
                action(x)
                if (modCount != expected) throwConcurrentModification()
            }
        }
    }

    /** Like [forEach], in descending order. */
    inline fun forEachDescending(action: (KType) -> Unit) {
        val expected = modCount
        val stack = openStack(1)
        var node = nextNode(stack, 1)
        while (node != 0) {
            val x = keyAt(node)
            for (i in 0 until copiesAt(node)) {
                action(x)
                if (modCount != expected) throwConcurrentModification()
            }
            node = nextNode(stack, 1)
        }
    }

    /** Like [forEach], for the elements from [from] to [to], both included. [from] must not be greater than [to]. */
    inline fun forEachInRange(from: KType, to: KType, action: (KType) -> Unit) {
        forEachInRange(from, to, true, true, action)
    }

    // Not default arguments: those of an inline function leave a method that boxes.
    inline fun forEachInRange(from: KType, to: KType, fromInclusive: Boolean, toInclusive: Boolean, action: (KType) -> Unit) {
        val expected = modCount
        val stack = openRange(from, to, fromInclusive)
        var node = nextNodeUntil(stack, to, toInclusive)
        while (node != 0) {
            val x = keyAt(node)
            for (i in 0 until copiesAt(node)) {
                action(x)
                if (modCount != expected) throwConcurrentModification()
            }
            node = nextNodeUntil(stack, to, toInclusive)
        }
    }

    /** Visits each distinct element once in ascending order, with its number of copies. Otherwise like [forEach]. */
    inline fun forEachDistinct(action: (value: KType, count: Int) -> Unit) {
        val expected = modCount
        val stack = openStack(0)
        var node = nextNode(stack, 0)
        while (node != 0) {
            action(keyAt(node), copiesAt(node))
            if (modCount != expected) throwConcurrentModification()
            node = nextNode(stack, 0)
        }
    }

    /** Ascending, with every copy. Fails fast if the multiset changes. Prefer [forEach] where the first run's allocation matters. */
    operator fun iterator(): KTypeIterator = TreeMultisetIterator(this)

    private class TreeMultisetIterator(private val set: KTypeTreeMultiset) : KTypeIterator() {
        private val expected = set.modCount
        private val stack = set.openStack(0)
        private var node = set.nextNode(stack, 0)

        /** The copies at [node] that are still to be returned. */
        private var copies = set.copiesAt(node)

        /** Checks at the end, where a change on the last element would otherwise look like a finished loop. */
        override fun hasNext(): Boolean {
            if (node != 0) return true
            if (set.modCount != expected) throwConcurrentModification()
            return false
        }

        override fun nextKType(): KType {
            if (set.modCount != expected) throwConcurrentModification()
            if (node == 0) throwNoSuchElement()
            val value = set.keyAt(node)
            copies--
            if (copies == 0) {
                node = set.nextNode(stack, 0)
                copies = set.copiesAt(node)
            }
            return value
        }
    }

    // ---- New multisets and other results ----

    /** Returns a new multiset with one more copy. */
    operator fun plus(value: KType): KTypeTreeMultiset {
        val result = copy()
        result.add(value)
        return result
    }

    /** Returns a new multiset with the copies in both. */
    operator fun plus(other: KTypeTreeMultiset): KTypeTreeMultiset {
        val result = copy()
        result.addAll(other)
        return result
    }

    /** Returns a new multiset with one copy less, if there is one. */
    operator fun minus(value: KType): KTypeTreeMultiset {
        val result = copy()
        result.removeOne(value)
        return result
    }

    /** Keeps the capacity, as `KTypeList.copy` does. */
    fun copy(): KTypeTreeMultiset =
        KTypeTreeMultiset(keys.copyOf(), child.copyOf(), count.copyOf(), total.copyOf(), root, unused, free)

    /** Returns every copy in ascending order. */
    fun toKTypeArray(): KTypeArray {
        val result = KTypeArray(size)
        var i = 0
        forEach { result[i++] = it }
        return result
    }

    /** Returns each distinct element once, in ascending order. */
    fun toDistinctKTypeArray(): KTypeArray {
        val result = KTypeArray(distinctSize)
        var i = 0
        forEachDistinct { x, _ -> result[i++] = x }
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

    /** Only another KTypeTreeMultiset can be equal, with the same number of copies of every element. */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is KTypeTreeMultiset || size != other.size || distinctSize != other.distinctSize) return false
        forEachDistinct { x, copies -> if (other.count(x) != copies) return false }
        return true
    }

    override fun hashCode(): Int {
        var result = 0
        forEachDistinct { x, copies -> result = 31 * (31 * result + K_HASH(x)) + copies }
        return result
    }
}

fun ktypeTreeMultisetOf(vararg values: KType): KTypeTreeMultiset {
    val result = KTypeTreeMultiset(values.size)
    result.addAll(values)
    return result
}
