// SPDX-License-Identifier: CC0-1.0
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A graph whose adjacency lists are packed into arrays. Make one with [directedGraph] or [undirectedGraph].
 * It never changes afterwards.
 *
 * Vertices are `0 until vertexCount`. Edges are numbered from 0 in the order they were added, and the two directions
 * of an undirected edge share the number. Neighbors come in the order of those numbers.
 *
 * A depth-first search without recursion has to stop in the middle of a vertex's neighbors. For that, keep a position:
 *
 * ```
 * val next = IntArray(n) { g.start(it) }
 * if (next[v] < g.end(v)) { val to = g.to(next[v]++) }
 * ```
 */
class CsrGraph internal constructor(
    /** The neighbors of `v` are at the positions from `offsets[v]` until `offsets[v + 1]`. */
    @JvmField internal val offsets: IntArray,
    @JvmField internal val targets: IntArray,
    @JvmField internal val edgeIds: IntArray,
    /** The number of edges added. An undirected edge counts once. */
    val edgeCount: Int,
    private val directed: Boolean,
) {
    val vertexCount: Int get() = offsets.size - 1

    private fun checkVertex(v: Int) {
        if (v < 0 || v >= vertexCount) throwIndexOutOfBounds(v, vertexCount)
    }

    /** Returns the number of neighbors. For a directed graph, these are the edges that leave [v]. */
    fun degree(v: Int): Int = end(v) - start(v)

    /** Returns the first position of [v]'s neighbors. */
    fun start(v: Int): Int {
        checkVertex(v)
        return offsets[v]
    }

    /** Returns the position after the last of [v]'s neighbors. */
    fun end(v: Int): Int {
        checkVertex(v)
        return offsets[v + 1]
    }

    /** Returns the neighbor at a position between [start] and [end]. */
    fun to(position: Int): Int = targets[position]

    /** Returns the number of the edge at a position between [start] and [end]. */
    fun edgeId(position: Int): Int = edgeIds[position]

    /** Calls [action] with each neighbor. A neighbor joined by several edges comes once for each. */
    inline fun forEachNeighbor(v: Int, action: (to: Int) -> Unit) {
        val end = end(v)
        var i = start(v)
        while (i < end) {
            action(to(i))
            i++
        }
    }

    /** Like [forEachNeighbor], with the number of the edge. */
    inline fun forEachEdge(v: Int, action: (to: Int, edgeId: Int) -> Unit) {
        val end = end(v)
        var i = start(v)
        while (i < end) {
            action(to(i), edgeId(i))
            i++
        }
    }

    /** Returns the graph with every edge turned around, under the same number. An undirected graph returns itself. */
    fun reversed(): CsrGraph {
        if (!directed) return this
        val sources = IntArray(edgeCount)
        val destinations = IntArray(edgeCount)
        for (v in 0 until vertexCount) {
            forEachEdge(v) { to, edgeId ->
                sources[edgeId] = v
                destinations[edgeId] = to
            }
        }
        return newCsrGraph(vertexCount, destinations, sources, edgeCount, true)
    }
}

/** Receives the edges of [directedGraph] and [undirectedGraph]. */
class CsrGraphBuilder @PublishedApi internal constructor(vertexCount: Int, private val directed: Boolean) {
    private val vertexCount = checkInitialCapacity(vertexCount)
    private var from = IntArray(DEFAULT_CAPACITY)
    private var to = IntArray(DEFAULT_CAPACITY)

    internal var edgeCount: Int = 0
        private set

    /** Adds an edge from [from] to [to]. In an undirected graph, it also leads back, so a self-loop makes two neighbors. */
    fun addEdge(from: Int, to: Int) {
        if (from < 0 || from >= vertexCount) throwIndexOutOfBounds(from, vertexCount)
        if (to < 0 || to >= vertexCount) throwIndexOutOfBounds(to, vertexCount)
        val n = edgeCount
        if (n == this.from.size) {
            val capacity = nextCapacity(this.from.size, n + 1L)
            this.from = this.from.copyOf(capacity)
            this.to = this.to.copyOf(capacity)
        }
        this.from[n] = from
        this.to[n] = to
        edgeCount = n + 1
    }

    @PublishedApi
    internal fun build(): CsrGraph = newCsrGraph(vertexCount, from, to, edgeCount, directed)
}

/** Sorts the first [edgeCount] edges by the vertex they leave, keeping their order. */
private fun newCsrGraph(vertexCount: Int, from: IntArray, to: IntArray, edgeCount: Int, directed: Boolean): CsrGraph {
    val offsets = IntArray(vertexCount + 1)
    for (e in 0 until edgeCount) {
        offsets[from[e] + 1]++
        if (!directed) offsets[to[e] + 1]++
    }
    for (v in 0 until vertexCount) offsets[v + 1] += offsets[v]
    val next = offsets.copyOf()
    val targets = IntArray(if (directed) edgeCount else Math.multiplyExact(edgeCount, 2))
    val edgeIds = IntArray(targets.size)
    for (e in 0 until edgeCount) {
        val i = next[from[e]]++
        targets[i] = to[e]
        edgeIds[i] = e
        if (!directed) {
            val j = next[to[e]]++
            targets[j] = from[e]
            edgeIds[j] = e
        }
    }
    return CsrGraph(offsets, targets, edgeIds, edgeCount, directed)
}

/** Makes a graph of the vertices `0 until vertexCount`, with the edges that [addEdges] adds: `directedGraph(n) { addEdge(u, v) }`. */
inline fun directedGraph(vertexCount: Int, addEdges: CsrGraphBuilder.() -> Unit): CsrGraph {
    val builder = CsrGraphBuilder(vertexCount, true)
    builder.addEdges()
    return builder.build()
}

/** Like [directedGraph], with edges that lead both ways. Add each edge once. */
inline fun undirectedGraph(vertexCount: Int, addEdges: CsrGraphBuilder.() -> Unit): CsrGraph {
    val builder = CsrGraphBuilder(vertexCount, false)
    builder.addEdges()
    return builder.build()
}
