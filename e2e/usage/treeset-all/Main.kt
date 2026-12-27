// Exercises the TreeSet API of every element type from user code. The strict boxing check runs on this file's
// MainKt, so anything that boxes after inlining fails the build. Do not add boxing conversions here.
import ac_primitive_collections.*

/** Counts the pairs that are out of order, by the rank of each element among those before it. */
fun inversions(a: IntArray): Long {
    val seen = IntTreeSet(a.size)
    var result = 0L
    for (x in a) {
        result += seen.size - seen.rank(x)
        seen.add(x)
    }
    return result
}

fun intApis() {
    val s = intTreeSetOf(30, 10, 30)
    println("${s.add(20)} ${s.add(20)} ${s.remove(99)}")
    s += 70
    s += intTreeSetOf(80, 90)
    s.addAll(intArrayOf(40, 50))
    s.addAll(1..3)
    s.addAll(8 downTo 4 step 2)
    s -= 80
    s -= intTreeSetOf(90)
    println(s)
    println("${s.size} ${30 in s} ${31 !in s} ${s.isEmpty()} ${s.isNotEmpty()}")

    println("${s.first()} ${s.last()} ${s.firstOrDefault(-1)} ${s.lastOrDefault(-1)} ${s.firstOrElse { -1 }} ${s.lastOrElse { -1 }}")
    println("${s.floor(30)} ${s.ceiling(30)} ${s.lower(30)} ${s.higher(30)}")
    println("${s.floorOrDefault(0, -1)} ${s.ceilingOrDefault(99, -1)} ${s.lowerOrDefault(1, -1)} ${s.higherOrDefault(70, -1)}")
    println("${s.floorOrElse(0) { -2 }} ${s.ceilingOrElse(99) { -2 }} ${s.lowerOrElse(1) { -2 }} ${s.higherOrElse(70) { -2 }}")
    println("${s.hasFloor(0)} ${s.hasCeiling(70)} ${s.hasLower(1)} ${s.hasHigher(69)}")
    println("${s.kth(0)} ${s.kth(5)} ${s.rank(30)} ${s.rank(31)} ${s.countInRange(10, 40)} ${s.countInRange(10, 40, false, false)}")

    var forward = 0
    for (x in s) forward = forward * 7 + x
    var again = 0
    s.forEach { again = again * 7 + it }
    var backward = 0
    s.forEachDescending { backward = backward * 7 + it }
    var middle = 0
    s.forEachInRange(5, 40, true, false) { middle += it }
    println("${forward == again} $forward $backward $middle")

    println("${s.pollFirst()} ${s.pollLast()} ${s.pollFirstOrDefault(-1)} ${s.pollLastOrDefault(-1)} ${s.removeKth(1)}")
    println("${s.pollFirstOrElse { -1 }} ${s.pollLastOrElse { -1 }} $s")
    println("${s.removeIf { it % 20 == 0 }} ${s.size}")
    println(s)

    val a = (1..6).toIntTreeSet()
    val b = intArrayOf(2, 4, 6, 8).toIntTreeSet()
    println("${a union b} ${a intersect b} ${a subtract b} ${a + b - 1 - b + 100}")
    println("${a.containsAll(b)} ${a.containsAll(intTreeSetOf(1, 2))} ${a == (6 downTo 1).toIntTreeSet()} ${a.hashCode()}")
    println("${a.retainAll(b)} ${a.removeAll(intTreeSetOf(2))} ${a.size}")
    val c = a.copy()
    a.clear()
    a.ensureCapacity(1000)
    println("${a.size} ${c.toIntArray().joinToString(" ")} $a ${c.joinToString("-", "<", ">")}")

    val big = IntTreeSet()
    for (i in 0 until 200_000) big.add((i * 7919L % 200_003).toInt())
    for (i in 0 until 200_000 step 2) big.remove((i * 7919L % 200_003).toInt())
    println("${big.size} ${big.first()} ${big.kth(50_000)} ${big.last()}")
    println(inversions(IntArray(100_000) { (it * 7919L % 100_003).toInt() }))
}

fun otherTypes() {
    val l = longTreeSetOf(Long.MAX_VALUE, 0L, Long.MIN_VALUE)
    l += 5L
    println("$l ${l.higher(0L)} ${(1L..5L step 2).toLongTreeSet()}")
    val d = doubleTreeSetOf(Double.NaN, 0.0, -0.0, 1.5, Double.NaN)
    println("$d ${d.ceiling(0.5)} ${d.rank(0.0)}")
    val c = "abracadabra".toCharArray().toCharTreeSet()
    c.addAll('x'..'z')
    println("${String(c.toCharArray())} ${c.lower('x')} ${c.kth(2)}")
}

fun main() {
    intApis()
    otherTypes()
}
