// Compares two designs for the sorted set, with Int keys only, on AtCoder's code test (docs/PLAN.md, section 5.7).
// It does not use the library, so paste it as it is.
// Standard input chooses one workload, so its first call is a cold JVM's, as in a submission:
//   <kind> <workload> <n> <repeats>     such as "wbt mixed 200000 3"
// kind: wbt (a weight-balanced tree in parallel arrays), bplus (a counted B+ tree), java (java.util.TreeSet)
// workload: mixed (add n random keys, then n rounds of add, remove, ceiling, and contains)
//           order (a window of n / 2 keys slides over n random keys, with kth and rank at each step; not for java)
// Every kind must print the same check for the same workload and n.
// A first line "spawn" runs each following line in a new JVM. A first line "verify" compares both designs with TreeSet.

/** What the workloads need from a set. Each JVM loads one implementation, so the calls stay monomorphic. */
abstract class SortedInts {
    abstract val size: Int
    abstract fun add(x: Int): Boolean
    abstract fun remove(x: Int): Boolean
    abstract fun contains(x: Int): Boolean

    /** The smallest element that is at least [x], or [Int.MAX_VALUE] if there is none. */
    abstract fun ceiling(x: Int): Int
    abstract fun kth(index: Int): Int

    /** How many elements are less than [x]. */
    abstract fun rank(x: Int): Int
    abstract fun checkInvariants()
}

/** Node 0 is nil, with size 0. Weights are size + 1, and the balance parameters are (3, 2). */
class WeightBalanced : SortedInts() {
    private var keys = IntArray(16)
    private var child = IntArray(32)
    private var count = IntArray(16)
    private var root = 0
    private var used = 1
    private var free = 0
    private val path = IntArray(96)

    override val size: Int get() = count[root]

    private fun newNode(x: Int): Int {
        var node = free
        if (node != 0) {
            free = child[2 * node]
        } else {
            node = used++
            if (node == keys.size) {
                val capacity = node + (node shr 1)
                keys = keys.copyOf(capacity)
                child = child.copyOf(2 * capacity)
                count = count.copyOf(capacity)
            }
        }
        keys[node] = x
        child[2 * node] = 0
        child[2 * node + 1] = 0
        count[node] = 1
        return node
    }

    /** Lifts the child of [node] on [side] above it and returns that child. */
    private fun lift(node: Int, side: Int): Int {
        val c = child
        val s = count
        val up = c[2 * node + side]
        val inner = c[2 * up + 1 - side]
        c[2 * node + side] = inner
        c[2 * up + 1 - side] = node
        s[up] = s[node]
        s[node] = s[c[2 * node]] + s[c[2 * node + 1]] + 1
        return up
    }

    /** Returns the root of the subtree of [node] after restoring its balance. */
    private fun balance(node: Int): Int {
        val c = child
        val s = count
        val left = s[c[2 * node]] + 1
        val right = s[c[2 * node + 1]] + 1
        val heavy = if (right > 3 * left) 1 else if (left > 3 * right) 0 else return node
        val down = c[2 * node + heavy]
        if (s[c[2 * down + 1 - heavy]] + 1 >= 2 * (s[c[2 * down + heavy]] + 1)) c[2 * node + heavy] = lift(down, 1 - heavy)
        return lift(node, heavy)
    }

    /** Changes the sizes on the path by [delta] and balances it, from the bottom. */
    private fun climb(depth: Int, delta: Int) {
        var d = depth - 1
        while (d >= 0) {
            val node = path[d]
            count[node] += delta
            val top = balance(node)
            if (top != node) {
                if (d == 0) {
                    root = top
                } else {
                    val parent = path[d - 1]
                    child[2 * parent + if (child[2 * parent] == node) 0 else 1] = top
                }
            }
            d--
        }
    }

    override fun add(x: Int): Boolean {
        var node = root
        var depth = 0
        while (node != 0) {
            val key = keys[node]
            if (key == x) return false
            path[depth++] = node
            node = child[2 * node + if (x < key) 0 else 1]
        }
        val added = newNode(x)
        if (depth == 0) {
            root = added
        } else {
            val parent = path[depth - 1]
            child[2 * parent + if (x < keys[parent]) 0 else 1] = added
            climb(depth, 1)
        }
        return true
    }

    override fun remove(x: Int): Boolean {
        var node = root
        var depth = 0
        while (true) {
            if (node == 0) return false
            val key = keys[node]
            if (key == x) break
            path[depth++] = node
            node = child[2 * node + if (x < key) 0 else 1]
        }
        if (child[2 * node] != 0 && child[2 * node + 1] != 0) {
            // The successor takes its place, and the successor's node goes away.
            val target = node
            path[depth++] = node
            node = child[2 * node + 1]
            while (child[2 * node] != 0) {
                path[depth++] = node
                node = child[2 * node]
            }
            keys[target] = keys[node]
        }
        val only = child[2 * node] + child[2 * node + 1]
        if (depth == 0) {
            root = only
        } else {
            val parent = path[depth - 1]
            child[2 * parent + if (child[2 * parent] == node) 0 else 1] = only
        }
        child[2 * node] = free
        free = node
        climb(depth, -1)
        return true
    }

    override fun contains(x: Int): Boolean {
        var node = root
        while (node != 0) {
            val key = keys[node]
            if (key == x) return true
            node = child[2 * node + if (x < key) 0 else 1]
        }
        return false
    }

    override fun ceiling(x: Int): Int {
        var node = root
        var best = Int.MAX_VALUE
        while (node != 0) {
            val key = keys[node]
            if (key >= x) {
                best = key
                node = child[2 * node]
            } else {
                node = child[2 * node + 1]
            }
        }
        return best
    }

    override fun kth(index: Int): Int {
        var node = root
        var i = index
        while (true) {
            val left = child[2 * node]
            val n = count[left]
            if (i < n) {
                node = left
            } else if (i == n) {
                return keys[node]
            } else {
                i -= n + 1
                node = child[2 * node + 1]
            }
        }
    }

    override fun rank(x: Int): Int {
        var node = root
        var result = 0
        while (node != 0) {
            if (keys[node] < x) {
                result += count[child[2 * node]] + 1
                node = child[2 * node + 1]
            } else {
                node = child[2 * node]
            }
        }
        return result
    }

    override fun checkInvariants() {
        fun visit(node: Int): Int {
            if (node == 0) return 0
            val left = visit(child[2 * node])
            val right = visit(child[2 * node + 1])
            check(count[node] == left + right + 1) { "size" }
            check(left + 1 <= 3 * (right + 1) && right + 1 <= 3 * (left + 1)) { "balance $left $right" }
            return left + right + 1
        }
        visit(root)
    }
}

const val FAN: Int = 32

/**
 * Leaves hold the keys in order, up to [FAN] each. An inner node holds up to [FAN] children with their sizes, and
 * between the children j and j + 1 a separator: greater than every key of j, and at most every key of j + 1.
 */
class CountedBPlus : SortedInts() {
    private var leafKeys = IntArray(4 * FAN)
    private var leafSize = IntArray(4)
    private var leafNext = IntArray(4)
    private var leaves = 1
    private var freeLeaf = -1
    private var separators = IntArray(4 * FAN)
    private var children = IntArray(4 * FAN)
    private var counts = IntArray(4 * FAN)
    private var innerSize = IntArray(4)
    private var inners = 0
    private var freeInner = -1
    private var root = 0

    /** How many levels of inner nodes there are. The root is a leaf at 0. */
    private var height = 0
    private var length = 0
    private val path = IntArray(16)
    private val slot = IntArray(16)

    override val size: Int get() = length

    init {
        leafNext[0] = -1
    }

    private fun newLeaf(): Int {
        val reused = freeLeaf
        if (reused >= 0) {
            freeLeaf = leafNext[reused]
            return reused
        }
        if (leaves == leafSize.size) {
            val capacity = leaves + (leaves shr 1)
            leafKeys = leafKeys.copyOf(capacity * FAN)
            leafSize = leafSize.copyOf(capacity)
            leafNext = leafNext.copyOf(capacity)
        }
        return leaves++
    }

    private fun newInner(): Int {
        val reused = freeInner
        if (reused >= 0) {
            freeInner = innerSize[reused]
            return reused
        }
        if (inners == innerSize.size) {
            val capacity = inners + (inners shr 1)
            separators = separators.copyOf(capacity * FAN)
            children = children.copyOf(capacity * FAN)
            counts = counts.copyOf(capacity * FAN)
            innerSize = innerSize.copyOf(capacity)
        }
        return inners++
    }

    /** Returns which child of [node] would hold [x]. */
    private fun childFor(node: Int, x: Int): Int {
        val a = separators
        val base = node * FAN
        var low = base
        var high = base + innerSize[node] - 1
        while (low < high) {
            val mid = (low + high) ushr 1
            if (a[mid] <= x) low = mid + 1 else high = mid
        }
        return low - base
    }

    /** Returns how many keys of [leaf] are less than [x]. */
    private fun lowerInLeaf(leaf: Int, x: Int): Int {
        val a = leafKeys
        val base = leaf * FAN
        var low = base
        var high = base + leafSize[leaf]
        while (low < high) {
            val mid = (low + high) ushr 1
            if (a[mid] < x) low = mid + 1 else high = mid
        }
        return low - base
    }

    private fun leafFor(x: Int): Int {
        var node = root
        var d = height
        while (d > 0) {
            node = children[node * FAN + childFor(node, x)]
            d--
        }
        return node
    }

    /** Like [leafFor], and records the way in [path] and [slot]. */
    private fun descend(x: Int): Int {
        var node = root
        var d = 0
        while (d < height) {
            val j = childFor(node, x)
            path[d] = node
            slot[d] = j
            node = children[node * FAN + j]
            d++
        }
        return node
    }

    private fun addToCounts(delta: Int) {
        var d = 0
        while (d < height) {
            counts[path[d] * FAN + slot[d]] += delta
            d++
        }
        length += delta
    }

    private fun insertIntoLeaf(leaf: Int, at: Int, x: Int) {
        val base = leaf * FAN
        val n = leafSize[leaf]
        System.arraycopy(leafKeys, base + at, leafKeys, base + at + 1, n - at)
        leafKeys[base + at] = x
        leafSize[leaf] = n + 1
    }

    override fun add(x: Int): Boolean {
        val leaf = descend(x)
        val at = lowerInLeaf(leaf, x)
        val n = leafSize[leaf]
        if (at < n && leafKeys[leaf * FAN + at] == x) return false
        addToCounts(1)
        if (n < FAN) {
            insertIntoLeaf(leaf, at, x)
            return true
        }
        val right = newLeaf()
        val half = FAN / 2
        System.arraycopy(leafKeys, leaf * FAN + half, leafKeys, right * FAN, FAN - half)
        leafSize[leaf] = half
        leafSize[right] = FAN - half
        leafNext[right] = leafNext[leaf]
        leafNext[leaf] = right
        if (at <= half) insertIntoLeaf(leaf, at, x) else insertIntoLeaf(right, at - half, x)
        attach(leafKeys[right * FAN], right, leafSize[right])
        return true
    }

    /** Puts a node that a split made to the right of the path, and splits upward while there is no room. */
    private fun attach(firstSeparator: Int, firstNode: Int, firstCount: Int) {
        var separator = firstSeparator
        var node = firstNode
        var nodeCount = firstCount
        var d = height - 1
        while (d >= 0) {
            val parent = path[d]
            val j = slot[d]
            counts[parent * FAN + j] -= nodeCount
            if (innerSize[parent] < FAN) {
                insertChild(parent, j + 1, separator, node, nodeCount)
                return
            }
            val half = FAN / 2
            val right = newInner()
            val up = separators[parent * FAN + half - 1]
            System.arraycopy(children, parent * FAN + half, children, right * FAN, FAN - half)
            System.arraycopy(counts, parent * FAN + half, counts, right * FAN, FAN - half)
            System.arraycopy(separators, parent * FAN + half, separators, right * FAN, FAN - half - 1)
            innerSize[parent] = half
            innerSize[right] = FAN - half
            if (j < half) insertChild(parent, j + 1, separator, node, nodeCount) else insertChild(right, j + 1 - half, separator, node, nodeCount)
            separator = up
            node = right
            nodeCount = total(right)
            d--
        }
        val top = newInner()
        children[top * FAN] = root
        counts[top * FAN] = length - nodeCount
        innerSize[top] = 1
        insertChild(top, 1, separator, node, nodeCount)
        root = top
        height++
    }

    private fun total(inner: Int): Int {
        var sum = 0
        for (i in inner * FAN until inner * FAN + innerSize[inner]) sum += counts[i]
        return sum
    }

    /** [at] is at least 1, and [separator] goes before the new child. */
    private fun insertChild(parent: Int, at: Int, separator: Int, node: Int, nodeCount: Int) {
        val base = parent * FAN
        val n = innerSize[parent]
        System.arraycopy(children, base + at, children, base + at + 1, n - at)
        System.arraycopy(counts, base + at, counts, base + at + 1, n - at)
        System.arraycopy(separators, base + at - 1, separators, base + at, n - at)
        children[base + at] = node
        counts[base + at] = nodeCount
        separators[base + at - 1] = separator
        innerSize[parent] = n + 1
    }

    /** Removes the child at [at], which is at least 1, and the separator before it. */
    private fun removeChild(parent: Int, at: Int) {
        val base = parent * FAN
        val n = innerSize[parent]
        System.arraycopy(children, base + at + 1, children, base + at, n - at - 1)
        System.arraycopy(counts, base + at + 1, counts, base + at, n - at - 1)
        System.arraycopy(separators, base + at, separators, base + at - 1, n - at - 1)
        innerSize[parent] = n - 1
    }

    override fun remove(x: Int): Boolean {
        val leaf = descend(x)
        val at = lowerInLeaf(leaf, x)
        val n = leafSize[leaf]
        val base = leaf * FAN
        if (at == n || leafKeys[base + at] != x) return false
        addToCounts(-1)
        System.arraycopy(leafKeys, base + at + 1, leafKeys, base + at, n - at - 1)
        leafSize[leaf] = n - 1
        if (n - 1 < FAN / 4 && height > 0) {
            fixLeaves()
            var d = height - 1
            while (d > 0 && innerSize[path[d]] < FAN / 4) {
                fixInners(d)
                d--
            }
            if (innerSize[root] == 1) {
                val old = root
                root = children[old * FAN]
                height--
                innerSize[old] = freeInner
                freeInner = old
            }
        }
        return true
    }

    /** Merges the leaf at the end of the path with a neighbor, or evens them out if they are too large to merge. */
    private fun fixLeaves() {
        val parent = path[height - 1]
        val j = maxOf(slot[height - 1] - 1, 0)
        val p = parent * FAN + j
        val a = children[p]
        val b = children[p + 1]
        val na = leafSize[a]
        val nb = leafSize[b]
        val k = leafKeys
        if (na + nb <= FAN * 3 / 4) {
            System.arraycopy(k, b * FAN, k, a * FAN + na, nb)
            leafSize[a] = na + nb
            leafNext[a] = leafNext[b]
            leafNext[b] = freeLeaf
            freeLeaf = b
            counts[p] = na + nb
            removeChild(parent, j + 1)
            return
        }
        val target = (na + nb) / 2
        if (na < target) {
            val move = target - na
            System.arraycopy(k, b * FAN, k, a * FAN + na, move)
            System.arraycopy(k, b * FAN + move, k, b * FAN, nb - move)
        } else {
            val move = na - target
            System.arraycopy(k, b * FAN, k, b * FAN + move, nb)
            System.arraycopy(k, a * FAN + target, k, b * FAN, move)
        }
        leafSize[a] = target
        leafSize[b] = na + nb - target
        counts[p] = target
        counts[p + 1] = na + nb - target
        separators[p] = k[b * FAN]
    }

    /** The same as [fixLeaves] for the inner node at depth [d] of the path. */
    private fun fixInners(d: Int) {
        val parent = path[d - 1]
        val j = maxOf(slot[d - 1] - 1, 0)
        val p = parent * FAN + j
        val a = children[p]
        val b = children[p + 1]
        val na = innerSize[a]
        val nb = innerSize[b]
        if (na + nb <= FAN * 3 / 4) {
            separators[a * FAN + na - 1] = separators[p]
            copyChildren(b, 0, a, na, nb)
            innerSize[a] = na + nb
            counts[p] += counts[p + 1]
            innerSize[b] = freeInner
            freeInner = b
            removeChild(parent, j + 1)
            return
        }
        val target = (na + nb) / 2
        if (na < target) {
            val move = target - na
            separators[a * FAN + na - 1] = separators[p]
            copyChildren(b, 0, a, na, move)
            separators[p] = separators[b * FAN + move - 1]
            copyChildren(b, move, b, 0, nb - move)
        } else {
            val move = na - target
            copyChildren(b, 0, b, move, nb)
            separators[b * FAN + move - 1] = separators[p]
            copyChildren(a, target, b, 0, move)
            separators[p] = separators[a * FAN + target - 1]
        }
        innerSize[a] = target
        innerSize[b] = na + nb - target
        counts[p] = total(a)
        counts[p + 1] = total(b)
    }

    /** Copies [n] children with the n - 1 separators between them. */
    private fun copyChildren(from: Int, fromAt: Int, to: Int, toAt: Int, n: Int) {
        System.arraycopy(children, from * FAN + fromAt, children, to * FAN + toAt, n)
        System.arraycopy(counts, from * FAN + fromAt, counts, to * FAN + toAt, n)
        System.arraycopy(separators, from * FAN + fromAt, separators, to * FAN + toAt, n - 1)
    }

    override fun contains(x: Int): Boolean {
        val leaf = leafFor(x)
        val at = lowerInLeaf(leaf, x)
        return at < leafSize[leaf] && leafKeys[leaf * FAN + at] == x
    }

    override fun ceiling(x: Int): Int {
        var leaf = leafFor(x)
        var at = lowerInLeaf(leaf, x)
        if (at == leafSize[leaf]) {
            leaf = leafNext[leaf]
            if (leaf < 0) return Int.MAX_VALUE
            at = 0
        }
        return leafKeys[leaf * FAN + at]
    }

    override fun kth(index: Int): Int {
        var node = root
        var i = index
        var d = height
        while (d > 0) {
            var at = node * FAN
            while (i >= counts[at]) i -= counts[at++]
            node = children[at]
            d--
        }
        return leafKeys[node * FAN + i]
    }

    override fun rank(x: Int): Int {
        var node = root
        var result = 0
        var d = height
        while (d > 0) {
            val at = node * FAN + childFor(node, x)
            for (i in node * FAN until at) result += counts[i]
            node = children[at]
            d--
        }
        return result + lowerInLeaf(node, x)
    }

    override fun checkInvariants() {
        var previousLeaf = -1
        fun visit(node: Int, depth: Int, low: Long, high: Long): Int {
            if (depth == height) {
                val n = leafSize[node]
                check(height == 0 || n >= FAN / 4) { "small leaf $n" }
                for (i in 0 until n) check(leafKeys[node * FAN + i].toLong() in low until high) { "separator" }
                if (previousLeaf >= 0) check(leafNext[previousLeaf] == node) { "next" }
                previousLeaf = node
                return n
            }
            val n = innerSize[node]
            check(n >= if (depth == 0) 2 else FAN / 4) { "small inner $n" }
            var sum = 0
            for (j in 0 until n) {
                val from = if (j == 0) low else separators[node * FAN + j - 1].toLong()
                val to = if (j == n - 1) high else separators[node * FAN + j].toLong()
                val c = visit(children[node * FAN + j], depth + 1, from, to)
                check(c == counts[node * FAN + j]) { "count" }
                sum += c
            }
            return sum
        }
        check(visit(root, 0, Long.MIN_VALUE, Long.MAX_VALUE) == length) { "length" }
        check(leafNext[previousLeaf] == -1) { "last leaf" }
    }
}

class JavaTree : SortedInts() {
    private val set = java.util.TreeSet<Int>()
    override val size: Int get() = set.size
    override fun add(x: Int): Boolean = set.add(x)
    override fun remove(x: Int): Boolean = set.remove(x)
    override fun contains(x: Int): Boolean = x in set
    override fun ceiling(x: Int): Int = set.ceiling(x) ?: Int.MAX_VALUE
    override fun kth(index: Int): Int = throw UnsupportedOperationException()
    override fun rank(x: Int): Int = throw UnsupportedOperationException()
    override fun checkInvariants() {}
}

private fun create(kind: String): SortedInts = when (kind) {
    "wbt" -> WeightBalanced()
    "bplus" -> CountedBPlus()
    "java" -> JavaTree()
    else -> error("unknown kind $kind")
}

private fun mixed(set: SortedInts, keys: IntArray, queries: IntArray): Long {
    val n = queries.size
    var check = 0L
    for (i in 0 until n) set.add(keys[i])
    for (i in 0 until n) {
        if (set.add(keys[n + i])) check++
        if (set.remove(keys[i])) check++
        check = check * 31 + set.ceiling(queries[i])
        if (set.contains(keys[if (i % 2 == 0) i else n + i / 2])) check++
    }
    return check * 31 + set.size
}

private fun order(set: SortedInts, keys: IntArray, queries: IntArray): Long {
    val n = queries.size
    var check = 0L
    for (i in 0 until n) {
        set.add(keys[i])
        if (i >= n / 2) set.remove(keys[i - n / 2])
        check = check * 31 + set.kth(set.size / 2)
        check = check * 31 + set.rank(queries[i])
    }
    return check * 31 + set.size
}

private fun verify() {
    for (kind in listOf("wbt", "bplus")) {
        for (seed in 1L..24L) {
            val random = java.util.SplittableRandom(seed)
            val set = create(kind)
            val model = java.util.TreeSet<Int>()
            val range = if (seed % 3 == 0L) 300 else 20_000
            var grow = true
            repeat(60_000) { step ->
                // Growing and shrinking in turn takes the tree through splits and merges at every height.
                if (step % 15_000 == 0) grow = !grow || step == 0
                val x = when (seed % 4) {
                    0L -> step % range
                    else -> random.nextInt(range)
                } - range / 2
                if (random.nextInt(10) < if (grow) 8 else 2) check(set.add(x) == model.add(x)) { "add" }
                else check(set.remove(x) == model.remove(x)) { "remove" }
                val q = random.nextInt(range + 2) - range / 2 - 1
                check(set.contains(q) == (q in model)) { "contains" }
                check(set.ceiling(q) == (model.ceiling(q) ?: Int.MAX_VALUE)) { "ceiling" }
                check(set.size == model.size) { "size" }
                if (step % 997 == 0) {
                    set.checkInvariants()
                    val sorted = model.toIntArray()
                    for (i in sorted.indices) {
                        check(set.kth(i) == sorted[i]) { "kth" }
                        check(set.rank(sorted[i]) == i) { "rank" }
                    }
                    val i = java.util.Arrays.binarySearch(sorted, q)
                    check(set.rank(q) == if (i >= 0) i else i.inv()) { "rank of $q" }
                }
            }
            for (x in model.toIntArray()) check(set.remove(x)) { "drain" }
            check(set.size == 0 && set.ceiling(Int.MIN_VALUE) == Int.MAX_VALUE) { "empty" }
        }
        println("$kind verified")
    }
}

private fun spawn(workload: String) {
    val java = java.io.File(System.getProperty("java.home"), "bin/java").path
    val start = System.nanoTime()
    val process = ProcessBuilder(java, "-Xss1024M", "-cp", System.getProperty("java.class.path"), "MainKt")
        .redirectErrorStream(true)
        .start()
    process.outputStream.bufferedWriter().use { it.write(workload + "\n") }
    val output = process.inputStream.bufferedReader().readText().trim()
    process.waitFor()
    println("$output processMs=${(System.nanoTime() - start) / 1_000_000}")
}

fun main() {
    val line = readln()
    if (line == "verify") return verify()
    if (line == "spawn") {
        while (true) spawn(readlnOrNull()?.takeIf { it.isNotBlank() } ?: break)
        return
    }
    val (kind, workload, nText, repeatsText) = line.trim().split(" ")
    val n = nText.toInt()
    val random = java.util.SplittableRandom(n.toLong())
    val keys = IntArray(2 * n) { random.nextInt() }
    val queries = IntArray(n) { random.nextInt() }
    var first = -1L
    var min = Long.MAX_VALUE
    var result = 0L
    repeat(repeatsText.toInt()) {
        val start = System.nanoTime()
        val set = create(kind)
        val value = if (workload == "mixed") mixed(set, keys, queries) else order(set, keys, queries)
        val millis = (System.nanoTime() - start) / 1_000_000
        if (first < 0) {
            first = millis
            result = value
        } else {
            check(value == result) { "repeats differ" }
        }
        if (millis < min) min = millis
    }
    println("kind=$kind workload=$workload n=$n firstMs=$first minMs=$min check=$result")
}
