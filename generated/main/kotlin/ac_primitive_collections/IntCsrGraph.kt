// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeCsrGraph.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A [CsrGraph] whose edges have Int weights. Make one with [directedIntGraph] or [undirectedIntGraph].
 * Vertices, edge numbers and positions are those of [CsrGraph].
 */
class IntCsrGraph internal constructor(private val graph: CsrGraph, private val weights: IntArray) {
    // Read without going through the other graph.
    private val offsets = graph.offsets
    private val targets = graph.targets
    private val edgeIds = graph.edgeIds

    val vertexCount: Int get() = offsets.size - 1

    /** The number of edges added. An undirected edge counts once. */
    val edgeCount: Int get() = graph.edgeCount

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

    /** Returns the weight of the edge at a position between [start] and [end]. */
    fun weight(position: Int): Int = weights[position]

    /** Returns the number of the edge at a position between [start] and [end]. */
    fun edgeId(position: Int): Int = edgeIds[position]

    /** Calls [action] with each neighbor and the weight of the edge. A neighbor joined by several edges comes once for each. */
    inline fun forEachNeighbor(v: Int, action: (to: Int, weight: Int) -> Unit) {
        val end = end(v)
        var i = start(v)
        while (i < end) {
            action(to(i), weight(i))
            i++
        }
    }

    /** Like [forEachNeighbor], with the number of the edge. */
    inline fun forEachEdge(v: Int, action: (to: Int, weight: Int, edgeId: Int) -> Unit) {
        val end = end(v)
        var i = start(v)
        while (i < end) {
            action(to(i), weight(i), edgeId(i))
            i++
        }
    }

    /** Returns the graph with every edge turned around, under the same number. An undirected graph returns itself. */
    fun reversed(): IntCsrGraph {
        val reversed = graph.reversed()
        if (reversed === graph) return this
        val weightOfEdge = IntArray(edgeCount)
        for (i in 0 until weights.size) weightOfEdge[edgeIds[i]] = weights[i]
        return newIntCsrGraph(reversed, weightOfEdge)
    }
}

/** Receives the edges of [directedIntGraph] and [undirectedIntGraph]. */
class IntCsrGraphBuilder @PublishedApi internal constructor(vertexCount: Int, directed: Boolean) {
    private val edges = CsrGraphBuilder(vertexCount, directed)
    private var weights = IntArray(DEFAULT_CAPACITY)

    /** Adds an edge from [from] to [to]. In an undirected graph, it also leads back, so a self-loop makes two neighbors. */
    fun addEdge(from: Int, to: Int, weight: Int) {
        val n = edges.edgeCount
        edges.addEdge(from, to)
        if (n == weights.size) weights = weights.copyOf(nextCapacity(weights.size, n + 1L))
        weights[n] = weight
    }

    @PublishedApi
    internal fun build(): IntCsrGraph = newIntCsrGraph(edges.build(), weights)
}

/** Lines the weights up with the positions of [graph]. */
private fun newIntCsrGraph(graph: CsrGraph, weightOfEdge: IntArray): IntCsrGraph {
    val weights = IntArray(graph.edgeIds.size)
    for (i in 0 until weights.size) weights[i] = weightOfEdge[graph.edgeIds[i]]
    return IntCsrGraph(graph, weights)
}

/**
 * Makes a graph of the vertices `0 until vertexCount`, with the edges that [addEdges] adds:
 * `directedIntGraph(n) { addEdge(u, v, weight) }`.
 */
inline fun directedIntGraph(vertexCount: Int, addEdges: IntCsrGraphBuilder.() -> Unit): IntCsrGraph {
    val builder = IntCsrGraphBuilder(vertexCount, true)
    builder.addEdges()
    return builder.build()
}

/** Like [directedIntGraph], with edges that lead both ways. Add each edge once. */
inline fun undirectedIntGraph(vertexCount: Int, addEdges: IntCsrGraphBuilder.() -> Unit): IntCsrGraph {
    val builder = IntCsrGraphBuilder(vertexCount, false)
    builder.addEdges()
    return builder.build()
}
