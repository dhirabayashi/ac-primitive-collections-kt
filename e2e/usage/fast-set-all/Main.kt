// Exercises the FastSet API from user code. The strict boxing check runs on this file's
// MainKt, so anything that boxes after inlining fails the build. Do not add boxing conversions here.
import ac_primitive_collections.*

/** Prints the smallest number missing after each one is used. */
fun mex(used: IntArray) {
    val missing = FastSet(used.size + 1)
    missing.fill()
    val out = StringBuilder()
    for (x in used) {
        missing.remove(x)
        out.append(missing.first()).append(' ')
    }
    println(out.trim())
}

fun elements() {
    val s = FastSet(5000)
    println("${s.isEmpty()} ${s.limit}")
    println("${s.add(3)} ${s.add(3)} ${s.remove(4)}")
    s += 70
    s += 4096
    s += 4999
    s += 100
    s -= 100
    println("${70 in s} ${100 in s} ${5000 in s} ${-1 !in s} ${s.size} ${s.isNotEmpty()}")
    println(s)
}

fun neighbors() {
    val s = FastSet(5000)
    for (x in intArrayOf(3, 70, 4096, 4999)) s.add(x)
    println("${s.first()} ${s.last()} ${s.floor(4095)} ${s.ceiling(71)} ${s.lower(70)} ${s.higher(70)}")
    println("${s.hasFloor(2)} ${s.hasCeiling(5000)} ${s.hasLower(3)} ${s.hasHigher(4998)}")
    println("${s.floorOrDefault(2, -1)} ${s.ceilingOrDefault(5000, -1)} ${s.lowerOrDefault(3, -1)} ${s.higherOrDefault(4999, -1)}")
    println("${s.floorOrElse(2) { -2 }} ${s.ceilingOrElse(4) { -2 }} ${s.lowerOrElse(3) { -2 }} ${s.higherOrElse(3) { -2 }}")
    println("${s.firstOrDefault(-1)} ${s.lastOrDefault(-1)} ${s.firstOrElse { -2 }} ${s.lastOrElse { -2 }}")
    println("${s.pollFirst()} ${s.pollLast()} ${s.pollFirstOrDefault(-1)} ${s.pollLastOrDefault(-1)}")
    println("${s.pollFirstOrElse { -2 }} ${s.pollLastOrElse { -2 }}")
}

fun loops() {
    val s = FastSet(300)
    for (i in 0 until 300 step 50) s.add(i)
    var sum = 0
    for (i in s) sum += i
    s.forEach { sum += it }
    println(sum)
    val out = StringBuilder()
    s.forEachDescending { out.append(it).append(' ') }
    s.forEachInRange(50, 150) { out.append(it).append(' ') }
    s.forEachInRange(50, 150, false, false) { out.append(it).append(' ') }
    println(out.trim())
    println(s.toIntArray().joinToString(" "))

    val c = s.copy()
    println("${c == s} ${c.hashCode() == s.hashCode()}")
    c.clear()
    println("${c.size} ${s.size}")
}

fun main() {
    mex(intArrayOf(1, 0, 2, 5, 3))
    elements()
    neighbors()
    loops()
}
