// Exercises the IntPair API from user code. The strict boxing check runs on this file's
// MainKt, so anything that boxes after inlining fails the build. Do not add boxing conversions here.
import ac_primitive_collections.*

/** Counts the moves from the origin on an endless grid with walls: a set and a queue of cells. */
fun walk(walls: LongHashSet, goal: IntPair): Int {
    val distance = LongIntHashMap()
    val queue = LongDeque()
    val start = IntPair(0, 0)
    distance[start.packed] = 0
    queue.addLast(start.packed)
    val di = intArrayOf(1, 0, -1, 0)
    val dj = intArrayOf(0, 1, 0, -1)
    while (queue.isNotEmpty()) {
        val cell = IntPair(queue.removeFirst())
        val d = distance[cell.packed]
        if (cell == goal) return d
        val (i, j) = cell
        for (k in 0 until 4) {
            val next = IntPair(i + di[k], j + dj[k]).packed
            if (next in walls || next in distance) continue
            distance[next] = d + 1
            queue.addLast(next)
        }
    }
    return -1
}

fun grid() {
    val walls = LongHashSet()
    for (j in -3..3) walls.add(IntPair(1, j).packed)
    println(walk(walls, IntPair(2, 0)))
    println(walk(walls, IntPair(-2, -1)))
}

/** Sorts, searches and queues pairs, all in the order of the pairs. */
fun order() {
    val pairs = LongList()
    pairs.add(IntPair(2, -1).packed)
    pairs.add(IntPair(-1, 5).packed)
    pairs.add(IntPair(2, -7).packed)
    pairs.add(IntPair(-1, -5).packed)
    pairs.add(IntPair(2, 0).packed)
    pairs.sort()
    val out = StringBuilder()
    pairs.forEach { out.append(IntPair(it).toString()).append(' ') }
    println(out.trim())

    val tree = LongTreeSet()
    pairs.forEach { tree.add(it) }
    // The first pair whose first element is at least 0.
    println("${IntPair(tree.ceiling(IntPair(0, Int.MIN_VALUE).packed))}")

    val heap = LongMinHeap()
    pairs.forEach { heap.add(it) }
    println("${IntPair(heap.removeFirst())} ${IntPair(heap.removeFirst())}")
}

fun members() {
    val p = IntPair(3, -4)
    println("$p ${p.first} ${p.second} ${p.packed}")
    println("${p == IntPair(3, -4)} ${p != IntPair(3, 4)} ${p < IntPair(3, 4)} ${p >= IntPair(4, -9)}")
    println("${IntPair(Int.MIN_VALUE, Int.MAX_VALUE)}")
}

fun main() {
    grid()
    order()
    members()
}
