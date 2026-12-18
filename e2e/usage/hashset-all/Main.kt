// Exercises the HashSet API of every element type from user code. The strict boxing check runs on this file's
// MainKt, so anything that boxes after inlining fails the build. Do not add boxing conversions here.
import ac_primitive_collections.*

/** Counts the cells within k moves of the start on an endless grid, with visited cells packed into Longs. */
fun infiniteGrid(k: Int) {
    fun pack(x: Int, y: Int) = (x.toLong() shl 32) or (y.toLong() and 0xFFFFFFFFL)
    val visited = LongHashSet()
    var frontier = longArrayOf(pack(0, 0))
    visited.add(frontier[0])
    repeat(k) {
        val next = LongHashSet()
        for (cell in frontier) {
            val x = (cell shr 32).toInt()
            val y = cell.toInt()
            for (to in longArrayOf(pack(x + 1, y), pack(x - 1, y), pack(x, y + 1), pack(x, y - 1))) {
                if (visited.add(to)) next.add(to)
            }
        }
        frontier = next.toLongArray()
    }
    println(visited.size)
}

fun intApis() {
    val s = intHashSetOf(3, 1, 3)
    s.add(0)
    s += 7
    s += intHashSetOf(8, 9)
    s.addAll(intArrayOf(10, 11))
    s.addAll(20..22)
    s.addAll(30 downTo 28 step 2)
    s -= 8
    s -= intHashSetOf(9)
    println(s.remove(100))
    println(s.remove(11))
    println(s.toSortedArray().joinToString(" "))
    println("${s.size} ${3 in s} ${4 !in s} ${s.contains(0)} ${s.isEmpty()} ${s.isNotEmpty()}")

    var sum = 0
    for (x in s) sum += x
    s.forEach { sum += it }
    println(sum)
    println(s.removeIf { it % 2 == 0 })
    println(s.toSortedArray().joinToString(" "))

    val a = (1..6).toIntHashSet()
    val b = intArrayOf(2, 4, 6, 8).toIntHashSet()
    println((a union b).toSortedArray().joinToString(" "))
    println((a intersect b).toSortedArray().joinToString(" "))
    println((a subtract b).toSortedArray().joinToString(" "))
    println((a + b - 1 - b + 100).toSortedArray().joinToString(" "))
    println("${a.containsAll(b)} ${a.containsAll(intHashSetOf(1, 2))} ${a == (6 downTo 1).toIntHashSet()} ${a.hashCode()}")
    println("${a.retainAll(b)} ${a.removeAll(intHashSetOf(2))} ${a.size}")
    val c = a.copy()
    a.clear()
    a.ensureCapacity(1000)
    println("${a.size} ${c.size} $a ${intHashSetOf(5)} ${intHashSetOf(5).joinToString("-", "<", ">")}")

    val big = IntHashSet(16, 12345L)
    for (i in 0 until 300_000) big.add(i * 1000)
    for (i in 0 until 300_000 step 2) big.remove(i * 1000)
    println("${big.size} ${1000 in big} ${2000 in big}")
}

fun otherTypes() {
    val l = longHashSetOf(Long.MIN_VALUE, 0L, Long.MAX_VALUE)
    l += 5L
    println(l.toSortedArray().joinToString(" "))
    println((1L..5L step 2).toLongHashSet().size)
    val d = doubleHashSetOf(0.0, -0.0, Double.NaN, Double.NaN, 1.5)
    d -= 1.5
    println("${d.size} ${Double.NaN in d} ${d.toSortedArray().joinToString(" ")}")
    val c = "abracadabra".toCharArray().toCharHashSet()
    c.addAll('x'..'z')
    var last = 'a'
    for (x in c) if (x > last) last = x
    println("${c.size} $last ${String(c.toSortedArray())}")
}

/** In the paste form this is built before the library's own top-level initializers run. */
private val early = IntHashSet()

/** The first set after the initializers must still get its own salt, so the two order their elements differently. */
fun saltsStayDistinct() {
    val late = IntHashSet()
    for (i in 1..1000) {
        early.add(i)
        late.add(i)
    }
    println("${early == late} ${early.toIntArray().contentEquals(late.toIntArray())}")
}

fun main() {
    saltsStayDistinct()
    infiniteGrid(100)
    intApis()
    otherTypes()
}
