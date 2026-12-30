// Exercises the FixedBitSet API from user code. The strict boxing check runs on this file's
// MainKt, so anything that boxes after inlining fails the build. Do not add boxing conversions here.
import ac_primitive_collections.*

/** Counts the sums that some of the weights make, and finds the largest one within the limit. */
fun subsetSum(weights: IntArray, limit: Int) {
    val dp = FixedBitSet(limit + 1)
    dp.set(0)
    for (w in weights) dp.orShiftLeft(w)
    println("${dp.cardinality()} ${dp.prevSetBit(limit)}")

    var slow = FixedBitSet(limit + 1)
    slow[0] = true
    for (w in weights) slow = slow or (slow shl w)
    println(slow == dp)
}

fun elements() {
    val b = FixedBitSet(130)
    b[3] = true
    b.set(64)
    b.set(129)
    b.flip(70)
    b.clear(64)
    b[3] = false
    println("${b[70]} ${b[64]} ${129 in b} ${130 in b} ${-1 !in b} ${b.size}")
    b.setRange(60, 68)
    b.clearRange(62, 65)
    b.flipRange(66, 72)
    println(b)
    println("${b.nextSetBit(62)} ${b.nextClearBit(60)} ${b.prevSetBit(128)} ${b.prevClearBit(61)} ${b.nextSetBit(130)}")
    println("${b.isEmpty()} ${b.isNotEmpty()}")

    var sum = 0
    for (i in b) sum += i
    b.forEachSetBit { sum += it }
    println(sum)
    println(b.toIntArray().joinToString(" "))
}

fun bitwise() {
    val a = FixedBitSet(70)
    val b = FixedBitSet(70)
    for (i in 0 until 70 step 2) a.set(i)
    for (i in 0 until 70 step 3) b.set(i)
    println(a and b)
    println((a or b).cardinality())
    println((a xor b).cardinality())
    println(a.inv().cardinality())
    println(a shl 60)
    println(a shr 60)
    println("${a.intersects(b)} ${a.intersects(a.inv())}")

    val c = a.copy()
    c.andAssign(b)
    c.shlAssign(5)
    c.shrAssign(2)
    c.orAssign(b)
    c.xorAssign(a)
    c.invAssign()
    println(c)
    c.fill()
    println("${c.cardinality()} ${c.nextClearBit(0)}")
    c.clear()
    println(c.cardinality())
}

fun main() {
    subsetSum(intArrayOf(3, 34, 4, 12, 5, 2, 100, 64, 65), 200)
    elements()
    bitwise()
}
