// SPDX-License-Identifier: CC0-1.0
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/*
 * The parts of a weight-balanced tree that do not depend on the keys. See docs/judge-env.md, section 14, for the choice.
 *
 * Nodes are indices into parallel arrays. The children of `node` are `child[2 * node]` and `child[2 * node + 1]`, so a
 * side is 0 for left and 1 for right. `count[node]` is the size of its subtree. Node 0 stands for no node: its count
 * and children are always 0.
 *
 * A multiset also has `total[node]`, which counts every copy of the elements in the subtree. The others pass null.
 */

/** The largest size of the arrays, which includes node 0. The array of children is twice as long. */
internal const val MAX_TREE_ARRAY: Int = MAX_ARRAY_SIZE / 2

/** Returns the next size of the arrays that has room for [required] nodes, with node 0 among them. */
internal fun treeCapacity(current: Int, required: Long): Int {
    if (required > MAX_TREE_ARRAY) throw IllegalStateException("Required capacity is too large: $required")
    return minOf(nextCapacity(current, required), MAX_TREE_ARRAY)
}

internal fun checkTreeInitialCapacity(capacity: Int): Int {
    if (capacity < 0 || capacity >= MAX_TREE_ARRAY) throw IllegalArgumentException("Invalid capacity: $capacity")
    return capacity
}

/**
 * Returns a size that holds any way down a tree in arrays of size [capacity], and one more entry.
 *
 * A subtree weighs its size plus 1, and at most 3/4 of its parent. So a tree of weight w is at most
 * 1 + log(w / 2) / log(4 / 3) high, which is less than 3 for each bit of w.
 */
internal fun treeStackSize(capacity: Int): Int = 3 * (Int.SIZE_BITS - Integer.numberOfLeadingZeros(capacity)) + 1

/** Lifts the child of [node] on [side] above it and returns that child. */
private fun treeLift(child: IntArray, count: IntArray, total: IntArray?, node: Int, side: Int): Int {
    val up = child[2 * node + side]
    val moved = child[2 * up + 1 - side]
    if (total != null) {
        val all = total[node]
        total[node] = all - total[up] + total[moved]
        total[up] = all
    }
    child[2 * node + side] = moved
    child[2 * up + 1 - side] = node
    count[up] = count[node]
    count[node] = count[child[2 * node]] + count[child[2 * node + 1]] + 1
    return up
}

/** Restores the balance at [node] and returns the root of its subtree. The parameters 3 and 2 are the ones proven to work. */
private fun treeBalance(child: IntArray, count: IntArray, total: IntArray?, node: Int): Int {
    // Long, because three times a weight can exceed an Int.
    val left = count[child[2 * node]] + 1L
    val right = count[child[2 * node + 1]] + 1L
    val heavy = if (right > 3 * left) 1 else if (left > 3 * right) 0 else return node
    val down = child[2 * node + heavy]
    val inner = count[child[2 * down + 1 - heavy]] + 1L
    val outer = count[child[2 * down + heavy]] + 1L
    if (inner >= 2 * outer) child[2 * node + heavy] = treeLift(child, count, total, down, 1 - heavy)
    return treeLift(child, count, total, node, heavy)
}

/**
 * Adds [delta] to the counts of the first [depth] nodes of [path], which starts at the root, and balances them from
 * the bottom. There must be at least one. Returns the new root. [total] must already be right for the new tree.
 */
internal fun treeClimb(child: IntArray, count: IntArray, path: IntArray, depth: Int, delta: Int, total: IntArray? = null): Int {
    var top = 0
    var d = depth - 1
    while (d >= 0) {
        val node = path[d]
        count[node] += delta
        top = treeBalance(child, count, total, node)
        if (d > 0 && top != node) treeReplaceChild(child, path[d - 1], node, top)
        d--
    }
    return top
}

internal fun treeReplaceChild(child: IntArray, parent: Int, old: Int, new: Int) {
    child[2 * parent + if (child[2 * parent] == old) 0 else 1] = new
}

/** Returns the last node on [side], or 0 if there is none. */
internal fun treeEnd(child: IntArray, root: Int, side: Int): Int {
    var node = root
    while (child[2 * node + side] != 0) node = child[2 * node + side]
    return node
}

/** Returns the node with [index] nodes before it. The index must be valid. */
internal fun treeKth(child: IntArray, count: IntArray, root: Int, index: Int): Int {
    var node = root
    var i = index
    while (true) {
        val left = child[2 * node]
        val before = count[left]
        if (i < before) {
            node = left
        } else if (i == before) {
            return node
        } else {
            i -= before + 1
            node = child[2 * node + 1]
        }
    }
}

/**
 * Pushes [node] and everything down its [side] onto [stack], whose first entry is the number of the others.
 * The stack holds the nodes that are still to be visited, but not their other subtrees. Visiting starts from [side].
 */
internal fun treePush(child: IntArray, stack: IntArray, node: Int, side: Int) {
    var top = stack[0]
    var next = node
    while (next != 0) {
        stack[++top] = next
        next = child[2 * next + side]
    }
    stack[0] = top
}

/** Takes the next node off [stack], or returns 0 at the end. */
internal fun treeNext(child: IntArray, stack: IntArray, side: Int): Int {
    val top = stack[0]
    if (top == 0) return 0
    val node = stack[top]
    stack[0] = top - 1
    treePush(child, stack, child[2 * node + 1 - side], side)
    return node
}

@PublishedApi
internal fun throwNoSuchElement(): Nothing = throw NoSuchElementException("There is no such element")
