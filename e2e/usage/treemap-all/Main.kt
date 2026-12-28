// Exercises the TreeMap API of several key and value types from user code. The strict boxing check runs on this
// file's MainKt, so anything that boxes after inlining fails the build. Do not add boxing conversions here.
import ac_primitive_collections.*

/** Disjoint half-open intervals, as start to end. Returns the length covered after adding each one. */
fun coveredLengths(from: IntArray, to: IntArray): LongArray {
    val ends = IntIntTreeMap()
    var covered = 0L
    return LongArray(from.size) { i ->
        var l = from[i]
        var r = to[i]
        var node = ends.floorNode(r)
        while (node != 0 && ends.valueAt(node) >= l) {
            val start = ends.keyAt(node)
            val end = ends.valueAt(node)
            covered -= end - start
            l = minOf(l, start)
            r = maxOf(r, end)
            ends.remove(start)
            node = ends.floorNode(r)
        }
        ends[l] = r
        covered += r - l
        covered
    }
}

fun intApis() {
    val m = IntIntTreeMap()
    m[30] = 3
    m[10] = 1
    m[20] = 2
    m[20] += 5
    m[0]++
    println("$m ${m.size} ${m[20]} ${m[99]} ${10 in m} ${99 !in m} ${m.containsKey(0)} ${m.containsValue(7)}")
    println("${m.getOrDefault(9, -1)} ${m.getOrElse(9) { -2 }} ${m.getOrPut(9) { 90 }} ${m[9]}")
    println("${m.putIfAbsent(9, 0)} ${m.replace(9, 91)} ${m.replace(8, 0)} ${m.addTo(9, 1)}")
    println("${m.merge(10, 5) { a, b -> a * 10 + b }} ${m.merge(40, 5) { a, b -> a * b }} ${m.update(30) { it + 1 }} ${m.update(50) { it - 1 }}")
    println(m)

    println("${m.firstKey()} ${m.firstValue()} ${m.lastKey()} ${m.lastValue()} ${m.firstKeyOrDefault(-1)} ${m.lastKeyOrElse { -1 }}")
    println("${m.floorKey(20)} ${m.ceilingKey(20)} ${m.lowerKey(20)} ${m.higherKey(20)}")
    println("${m.floorKeyOrDefault(-5, -1)} ${m.ceilingKeyOrDefault(99, -1)} ${m.lowerKeyOrElse(0) { -2 }} ${m.higherKeyOrElse(50) { -2 }}")
    println("${m.hasFloorKey(-1)} ${m.hasCeilingKey(50)} ${m.hasLowerKey(0)} ${m.hasHigherKey(49)}")
    println("${m.firstKeyOrElse { -1 }} ${m.floorKeyOrElse(25) { -2 }} ${m.ceilingKeyOrElse(99) { -2 }}")
    val node = m.lowerNode(30)
    m.setValueAt(node, m.valueAt(node) + m.keyAt(node))
    println("${m.findNode(5) == 0} ${m[20]} ${m.kthKey(0)} ${m.kthValue(3)} ${m.rank(20)} ${m.countInRange(9, 30)} ${m.countInRange(9, 30, false, false)}")

    var forward = 0L
    for ((k, v) in m) forward = forward * 101 + k * 7 + v
    var again = 0L
    m.forEach { k, v -> again = again * 101 + k * 7 + v }
    var backward = 0L
    m.forEachDescending { k, v -> backward = backward * 101 + k * 7 + v }
    var middle = 0
    m.forEachInRange(10, 40, true, false) { k, v -> middle += k * v }
    println("${forward == again} ${forward == backward} $middle")
    var sum = 0
    m.forEachKey { sum += it }
    m.forEachInRange(10, 30) { _, v -> sum += v }
    println(sum)
    println("${m.keysToArray().joinToString(" ")} / ${m.valuesToArray().joinToString(" ")}")

    m.removeFirst()
    m.removeLast()
    m.removeKth(1)
    println(m)
    println("${m.remove(9)} ${m.remove(9)} ${m.removeOrDefault(30, 100)} ${m.removeOrDefault(30, 100)}")
    println(m.removeIf { k, v -> k == 40 && v == 5 })
    println(m)

    val a = IntIntTreeMap()
    a[1] = 1
    a[2] = 2
    val b = IntIntTreeMap()
    b[2] = 20
    b[3] = 30
    val c = a + b
    val d = c - 1
    println("$c $d ${d == b} ${d.hashCode() == b.hashCode()}")
    a += b
    a -= 3
    val copy = a.copy()
    a.clear()
    a.ensureCapacity(1000)
    println("$a ${a.isEmpty()} $copy ${copy.isNotEmpty()}")
}

fun otherTypes() {
    val d = DoubleDoubleTreeMap()
    d[0.0] = 1.0
    d[-0.0] = 2.0
    d[Double.NaN] = 3.0
    d[Double.NaN] += 0.5
    println("$d ${d.rank(0.0)}")

    val letters = CharIntTreeMap()
    for (ch in "mississippi") letters.addTo(ch, 1)
    println("$letters ${letters.lowerKey('p')}")

    val groups = IntObjTreeMap<IntList>()
    for (x in 1..10) groups.getOrPut(x % 3) { IntList() }.add(x)
    println("$groups ${groups[3]}")

    val names = LongObjTreeMap<String>()
    names[1L shl 40] = "big"
    names[0L] = "zero"
    println("${names.lastValue()} ${names[0L]} ${names[1L]} ${names.getOrDefault(1L, "none")}")
}

fun big() {
    val m = LongLongTreeMap()
    for (i in 0 until 200_000) m[i * 7919L % 200_003] = i.toLong()
    for (i in 0 until 200_000 step 2) m.remove(i * 7919L % 200_003)
    var sum = 0L
    m.forEachValue { sum += it }
    println("${m.size} ${m[7919L]} ${m[0L]} $sum")
}

fun main() {
    println(coveredLengths(intArrayOf(1, 5, 2, 10, 0), intArrayOf(3, 7, 5, 11, 20)).joinToString(" "))
    intApis()
    otherTypes()
    big()
}
