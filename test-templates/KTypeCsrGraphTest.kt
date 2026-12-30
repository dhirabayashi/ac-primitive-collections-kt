// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class KTypeCsrGraphTest {
    private data class Edge(val from: Int, val to: Int, val weight: KType)

    private data class Neighbor(val to: Int, val weight: KType, val edgeId: Int)

    private fun model(n: Int, edges: List<Edge>, directed: Boolean): List<List<Neighbor>> {
        val result = List(n) { ArrayList<Neighbor>() }
        edges.forEachIndexed { id, e ->
            result[e.from].add(Neighbor(e.to, e.weight, id))
            if (!directed) result[e.to].add(Neighbor(e.from, e.weight, id))
        }
        return result
    }

    private fun build(n: Int, edges: List<Edge>, directed: Boolean): KTypeCsrGraph =
        if (directed) {
            directedKTypeGraph(n) { for (e in edges) addEdge(e.from, e.to, e.weight) }
        } else {
            undirectedKTypeGraph(n) { for (e in edges) addEdge(e.from, e.to, e.weight) }
        }

    private fun check(expected: List<List<Neighbor>>, edgeCount: Int, graph: KTypeCsrGraph) {
        assertEquals(expected.size, graph.vertexCount)
        assertEquals(edgeCount, graph.edgeCount)
        var position = 0
        for (v in expected.indices) {
            val pairs = ArrayList<Pair<Int, KType>>()
            graph.forEachNeighbor(v) { to, weight -> pairs.add(to to weight) }
            assertEquals(expected[v].map { it.to to it.weight }, pairs)
            val all = ArrayList<Neighbor>()
            graph.forEachEdge(v) { to, weight, id -> all.add(Neighbor(to, weight, id)) }
            assertEquals(expected[v], all)
            assertEquals(expected[v].size, graph.degree(v))
            assertEquals(position, graph.start(v))
            position += expected[v].size
            assertEquals(position, graph.end(v))
            assertEquals(expected[v], (graph.start(v) until graph.end(v)).map { Neighbor(graph.to(it), graph.weight(it), graph.edgeId(it)) })
        }
    }

    @Test
    fun matchesAdjacencyListsOnRandomGraphs() {
        for (seed in TestConfig.seeds) for (n in listOf(1, 2, 5, 40)) for (m in listOf(0, 1, 7, 8, 9, 12, 13, 100)) {
            val random = Random(seed * 10000 + n * 200 + m)
            val edges = List(m) { Edge(random.nextInt(n), random.nextInt(n), K_RANDOM(random)) }
            val directed = build(n, edges, true)
            check(model(n, edges, true), m, directed)
            check(model(n, edges.map { Edge(it.to, it.from, it.weight) }, true), m, directed.reversed())
            check(model(n, edges, true), m, directed.reversed().reversed())
            check(model(n, edges, false), m, build(n, edges, false))
        }
    }

    @Test
    fun weightsFollowTheirEdges() {
        val edges = listOf(Edge(2, 0, 5.toKType()), Edge(0, 1, KType.MIN_VALUE), Edge(2, 1, KType.MAX_VALUE))
        val g = build(3, edges, true)
        check(listOf(listOf(Neighbor(1, KType.MIN_VALUE, 1)), emptyList(), listOf(Neighbor(0, 5.toKType(), 0), Neighbor(1, KType.MAX_VALUE, 2))), 3, g)
        val r = g.reversed()
        check(listOf(listOf(Neighbor(2, 5.toKType(), 0)), listOf(Neighbor(0, KType.MIN_VALUE, 1), Neighbor(2, KType.MAX_VALUE, 2)), emptyList()), 3, r)
        assertNotSame(g, r)
        val u = build(3, edges, false)
        assertEquals(3, u.edgeCount)
        assertEquals(2, u.degree(1))
        assertSame(u, u.reversed())
    }

    @Test
    fun verticesOutsideTheGraphThrow() {
        val one = 1.toKType()
        for (bad in listOf(-1, 3, Int.MIN_VALUE, Int.MAX_VALUE)) {
            assertFailsWith<IndexOutOfBoundsException> { directedKTypeGraph(3) { addEdge(bad, 0, one) } }
            assertFailsWith<IndexOutOfBoundsException> { undirectedKTypeGraph(3) { addEdge(0, bad, one) } }
            val g = undirectedKTypeGraph(3) { addEdge(0, 2, one) }
            assertFailsWith<IndexOutOfBoundsException> { g.start(bad) }
            assertFailsWith<IndexOutOfBoundsException> { g.end(bad) }
            assertFailsWith<IndexOutOfBoundsException> { g.degree(bad) }
        }
    }

    @Test
    fun aRejectedEdgeLeavesNoWeight() {
        val g = directedKTypeGraph(2) {
            addEdge(0, 1, 7.toKType())
            assertFailsWith<IndexOutOfBoundsException> { addEdge(1, 2, 8.toKType()) }
            addEdge(1, 0, 9.toKType())
        }
        check(listOf(listOf(Neighbor(1, 7.toKType(), 0)), listOf(Neighbor(0, 9.toKType(), 1))), 2, g)
        assertFailsWith<IllegalArgumentException> { directedKTypeGraph(-1) { } }
    }
}
