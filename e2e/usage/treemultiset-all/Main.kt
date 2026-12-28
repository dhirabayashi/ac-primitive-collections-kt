// Exercises the TreeMultiset API of every element type from user code. The strict boxing check runs on this file's
// MainKt, so anything that boxes after inlining fails the build. Do not add boxing conversions here.
import ac_primitive_collections.*

/** Sums the medians of every window of [k] elements, where k is odd. */
fun windowMedians(a: IntArray, k: Int): Long {
    val window = IntTreeMultiset(k)
    var result = 0L
    for (i in a.indices) {
        window.add(a[i])
        if (i >= k) window.removeOne(a[i - k])
        if (i >= k - 1) result += window.kth(k / 2)
    }
    return result
}

fun intApis() {
    val s = intTreeMultisetOf(30, 10, 30)
    s.add(20)
    s.add(20, 2)
    s += 70
    s += intTreeMultisetOf(70, 90)
    s.addAll(intArrayOf(40, 50))
    s.addAll(1..3)
    s.addAll(8 downTo 4 step 2)
    s -= 30
    s -= 99
    println(s)
    println("${s.size} ${s.distinctSize} ${s.count(20)} ${s.count(21)} ${30 in s} ${31 !in s} ${s.isEmpty()} ${s.isNotEmpty()}")
    println("${s.removeOne(20)} ${s.removeOne(21)} ${s.removeAll(20)} ${s.removeAll(21)} ${s.size}")
    s.add(20, 3)

    println("${s.first()} ${s.last()} ${s.firstOrDefault(-1)} ${s.lastOrDefault(-1)} ${s.firstOrElse { -1 }} ${s.lastOrElse { -1 }}")
    println("${s.floor(20)} ${s.ceiling(20)} ${s.lower(20)} ${s.higher(20)}")
    println("${s.floorOrDefault(0, -1)} ${s.ceilingOrDefault(99, -1)} ${s.lowerOrElse(1) { -2 }} ${s.higherOrElse(90) { -2 }}")
    println("${s.hasFloor(0)} ${s.hasCeiling(90)} ${s.hasLower(1)} ${s.hasHigher(89)}")
    println("${s.kth(0)} ${s.kth(8)} ${s.rank(20)} ${s.rank(21)} ${s.countInRange(20, 40)} ${s.countInRange(20, 40, false, false)}")

    var forward = 0
    for (x in s) forward = forward * 7 + x
    var again = 0
    s.forEach { again = again * 7 + it }
    var backward = 0
    s.forEachDescending { backward = backward * 7 + it }
    var middle = 0
    s.forEachInRange(5, 40, true, false) { middle += it }
    var weighted = 0
    s.forEachDistinct { x, count -> weighted += x * count * count }
    println("${forward == again} $forward $backward $middle $weighted")

    println("${s.pollFirst()} ${s.pollLast()} ${s.pollFirstOrDefault(-1)} ${s.pollLastOrDefault(-1)} ${s.removeKth(5)}")
    println("${s.pollFirstOrElse { -1 }} ${s.pollLastOrElse { -1 }} $s")
    println("${s.removeIf { it % 20 == 0 }} $s")

    val a = intArrayOf(2, 1, 2).toIntTreeMultiset()
    val b = a.copy()
    println("${a + b} ${a + 5 - 2} ${a == b} ${a == intTreeMultisetOf(1, 1, 2)} ${a.hashCode() == b.hashCode()}")
    a.clear()
    a.ensureCapacity(1000)
    println("$a ${b.toIntArray().joinToString(" ")} ${b.toDistinctIntArray().joinToString(" ")} ${b.joinToString("-", "<", ">")}")

    println(windowMedians(IntArray(200_000) { (it * 7919L % 97).toInt() }, 1001))
}

fun otherTypes() {
    val l = longTreeMultisetOf(Long.MAX_VALUE, 0L, Long.MIN_VALUE, 0L)
    println("$l ${l.rank(5L)} ${(1L..5L step 2).toLongTreeMultiset()}")
    val d = doubleTreeMultisetOf(Double.NaN, 0.0, -0.0, 1.5, Double.NaN)
    println("$d ${d.count(Double.NaN)} ${d.rank(0.0)}")
    val c = "abracadabra".toCharArray().toCharTreeMultiset()
    c.addAll('x'..'z')
    println("${String(c.toCharArray())} ${c.count('a')} ${c.kth(5)}")
}

fun main() {
    intApis()
    otherTypes()
}
