// Exercises the graph API from user code. The strict boxing check runs on this file's
// MainKt, so anything that boxes after inlining fails the build. Do not add boxing conversions here.
import ac_primitive_collections.*

fun unweighted() {
    val g = undirectedGraph(5) {
        addEdge(0, 1)
        addEdge(1, 2)
        addEdge(2, 0)
        addEdge(2, 3)
        addEdge(3, 3)
    }
    println("${g.vertexCount} ${g.edgeCount} ${g.degree(2)} ${g.degree(3)} ${g.degree(4)}")
    val out = StringBuilder()
    g.forEachNeighbor(2) { out.append(it).append(' ') }
    g.forEachEdge(2) { to, id -> out.append(to).append(':').append(id).append(' ') }
    println(out.trim())
}

/** Finds the bridges of a graph without recursion, keeping a position for each vertex. */
fun bridges() {
    val g = undirectedGraph(6) {
        addEdge(0, 1)
        addEdge(1, 2)
        addEdge(2, 0)
        addEdge(2, 3)
        addEdge(3, 4)
        addEdge(3, 4)
        addEdge(4, 5)
    }
    val next = IntArray(6) { g.start(it) }
    val order = IntArray(6) { -1 }
    val low = IntArray(6)
    val parentEdge = IntArray(6) { -1 }
    val stack = IntList()
    var time = 0
    stack.add(0)
    order[0] = time++
    val out = StringBuilder()
    while (stack.isNotEmpty()) {
        val v = stack.last()
        if (next[v] < g.end(v)) {
            val i = next[v]++
            val to = g.to(i)
            if (g.edgeId(i) == parentEdge[v]) continue
            if (order[to] >= 0) {
                low[v] = minOf(low[v], order[to])
            } else {
                order[to] = time
                low[to] = time++
                parentEdge[to] = g.edgeId(i)
                stack.add(to)
            }
        } else {
            stack.removeLast()
            if (stack.isNotEmpty()) {
                val p = stack.last()
                low[p] = minOf(low[p], low[v])
                if (low[v] > order[p]) out.append(parentEdge[v]).append(' ')
            }
        }
    }
    println(out.trim())
}

fun shortestPaths(g: LongCsrGraph, source: Int) {
    val distance = LongArray(g.vertexCount) { Long.MAX_VALUE }
    distance[source] = 0
    val queue = LongIntMinHeap()
    queue.add(0L, source)
    while (queue.isNotEmpty()) {
        val d = queue.firstKey()
        val v = queue.firstValue()
        queue.removeFirst()
        if (d > distance[v]) continue
        g.forEachNeighbor(v) { to, cost ->
            if (d + cost < distance[to]) {
                distance[to] = d + cost
                queue.add(d + cost, to)
            }
        }
    }
    println(distance.joinToString(" "))
}

fun main() {
    unweighted()
    bridges()

    val g = directedLongGraph(4) {
        addEdge(0, 1, 5_000_000_000)
        addEdge(0, 2, 1)
        addEdge(2, 1, 2)
        addEdge(1, 3, 10)
        addEdge(3, 0, 4)
    }
    shortestPaths(g, 0)
    shortestPaths(g.reversed(), 0)
    shortestPaths(undirectedLongGraph(3) { addEdge(2, 1, 7) }, 1)

    val h = undirectedIntGraph(3) {
        addEdge(0, 1, 10)
        addEdge(1, 2, 20)
    }
    var sum = 0
    h.forEachNeighbor(1) { to, weight -> sum += to * weight }
    h.forEachEdge(1) { to, weight, id -> sum += 1000 * (to + weight + id) }
    println("$sum ${h.weight(h.start(2))} ${h.degree(1)} ${h.edgeCount}")
    println(directedGraph(2) { addEdge(0, 1) }.reversed().degree(1))
}
