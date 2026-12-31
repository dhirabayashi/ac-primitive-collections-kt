// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class CsrGraphTest {
    private data class Edge(val from: Int, val to: Int)

    /** The neighbors of each vertex as (to, edge number), from the definition. */
    private fun model(n: Int, edges: List<Edge>, directed: Boolean): List<List<Pair<Int, Int>>> {
        val result = List(n) { ArrayList<Pair<Int, Int>>() }
        edges.forEachIndexed { id, e ->
            result[e.from].add(e.to to id)
            if (!directed) result[e.to].add(e.from to id)
        }
        return result
    }

    private fun build(n: Int, edges: List<Edge>, directed: Boolean): CsrGraph =
        if (directed) directedGraph(n) { for (e in edges) addEdge(e.from, e.to) } else undirectedGraph(n) { for (e in edges) addEdge(e.from, e.to) }

    private fun check(expected: List<List<Pair<Int, Int>>>, edgeCount: Int, graph: CsrGraph) {
        assertEquals(expected.size, graph.vertexCount)
        assertEquals(edgeCount, graph.edgeCount)
        var position = 0
        for (v in expected.indices) {
            val neighbors = ArrayList<Int>()
            graph.forEachNeighbor(v) { neighbors.add(it) }
            assertEquals(expected[v].map { it.first }, neighbors)
            val pairs = ArrayList<Pair<Int, Int>>()
            graph.forEachEdge(v) { to, id -> pairs.add(to to id) }
            assertEquals(expected[v], pairs)
            assertEquals(expected[v].size, graph.degree(v))
            assertEquals(position, graph.start(v))
            position += expected[v].size
            assertEquals(position, graph.end(v))
            assertEquals(expected[v], (graph.start(v) until graph.end(v)).map { graph.to(it) to graph.edgeId(it) })
        }
    }

    @Test
    fun matchesAdjacencyListsOnRandomGraphs() {
        for (seed in TestConfig.seeds) for (n in listOf(1, 2, 5, 40)) for (m in listOf(0, 1, 7, 8, 9, 12, 13, 100)) {
            val random = Random(seed * 10000 + n * 200 + m)
            val edges = List(m) { Edge(random.nextInt(n), random.nextInt(n)) }
            val directed = build(n, edges, true)
            check(model(n, edges, true), m, directed)
            check(model(n, edges.map { Edge(it.to, it.from) }, true), m, directed.reversed())
            check(model(n, edges, true), m, directed.reversed().reversed())
            check(model(n, edges, true), m, directed)
            check(model(n, edges, false), m, build(n, edges, false))
        }
    }

    @Test
    fun directedEdgesLeadOneWay() {
        val g = directedGraph(4) {
            addEdge(2, 0)
            addEdge(0, 1)
            addEdge(2, 3)
        }
        assertContentEquals(intArrayOf(1, 0, 2, 0), IntArray(4) { g.degree(it) })
        val seen = ArrayList<String>()
        g.forEachEdge(2) { to, id -> seen.add("$to by $id") }
        assertEquals(listOf("0 by 0", "3 by 2"), seen)
        val back = ArrayList<String>()
        g.reversed().forEachEdge(0) { to, id -> back.add("$to by $id") }
        assertEquals(listOf("2 by 0"), back)
        assertNotSame(g, g.reversed())
    }

    @Test
    fun undirectedSelfLoopsAndParallelEdgesStay() {
        val g = undirectedGraph(3) {
            addEdge(1, 1)
            addEdge(0, 1)
            addEdge(1, 0)
        }
        assertEquals(3, g.edgeCount)
        assertEquals(4, g.degree(1))
        val seen = ArrayList<String>()
        g.forEachEdge(1) { to, id -> seen.add("$to by $id") }
        assertEquals(listOf("1 by 0", "1 by 0", "0 by 1", "0 by 2"), seen)
        assertEquals(0, g.degree(2))
        assertSame(g, g.reversed())
    }

    @Test
    fun verticesOutsideTheGraphThrow() {
        for (bad in listOf(-1, 3, Int.MIN_VALUE, Int.MAX_VALUE)) {
            assertFailsWith<IndexOutOfBoundsException> { directedGraph(3) { addEdge(bad, 0) } }
            assertFailsWith<IndexOutOfBoundsException> { undirectedGraph(3) { addEdge(0, bad) } }
            val g = undirectedGraph(3) { addEdge(0, 2) }
            assertFailsWith<IndexOutOfBoundsException> { g.start(bad) }
            assertFailsWith<IndexOutOfBoundsException> { g.end(bad) }
            assertFailsWith<IndexOutOfBoundsException> { g.degree(bad) }
            assertFailsWith<IndexOutOfBoundsException> { g.forEachNeighbor(bad) { } }
        }
    }

    @Test
    fun aRejectedEdgeIsNotAdded() {
        val g = directedGraph(2) {
            addEdge(0, 1)
            assertFailsWith<IndexOutOfBoundsException> { addEdge(1, 2) }
            assertFailsWith<IndexOutOfBoundsException> { addEdge(2, 1) }
            addEdge(1, 0)
        }
        check(listOf(listOf(1 to 0), listOf(0 to 1)), 2, g)
    }

    @Test
    fun graphsWithoutVertices() {
        assertEquals(0, directedGraph(0) { }.vertexCount)
        assertEquals(0, directedGraph(0) { }.reversed().edgeCount)
        assertFailsWith<IndexOutOfBoundsException> { directedGraph(0) { addEdge(0, 0) } }
        assertFailsWith<IllegalArgumentException> { undirectedGraph(-1) { } }
        assertFailsWith<IllegalArgumentException> { directedGraph(Int.MAX_VALUE) { } }
    }
}
