// Exercises the HashMap API of several key and value types from user code. The strict boxing check runs on this
// file's MainKt, so anything that boxes after inlining fails the build. Do not add boxing conversions here.
import ac_primitive_collections.*

/** Counts words, as `HashMap<String, Int>` would. */
fun wordCount() {
    val counts = ObjIntHashMap<String>()
    for (word in "the quick brown fox jumps over the lazy dog the end".split(' ')) counts.addTo(word, 1)
    val words = ArrayList<String>()
    counts.forEachKey { words.add(it) }
    words.sort()
    println(words.joinToString(" ") { "$it=${counts[it]}" })
    println("${counts.size} ${counts["the"]} ${counts["cat"]} ${"cat" in counts}")
}

/** Counts the pairs i < j with a[i] + a[j] == target. */
fun pairsWithSum(a: LongArray, target: Long): Long {
    val seen = LongIntHashMap()
    var pairs = 0L
    for (x in a) {
        pairs += seen[target - x]
        seen.addTo(x, 1)
    }
    return pairs
}

fun intApis() {
    val m = IntIntHashMap()
    m[0] = 10
    m[1] = 20
    m[2] = 30
    m[1] += 5
    m[3]++
    println("${m.size} ${m[1]} ${m[3]} ${m[9]} ${0 in m} ${9 !in m}")
    println("${m.getOrDefault(9, -1)} ${m.getOrElse(9) { -2 }} ${m.getOrPut(9) { 90 }} ${m[9]}")
    println("${m.putIfAbsent(9, 0)} ${m.replace(9, 91)} ${m.replace(8, 0)} ${m[9]}")
    println("${m.merge(0, 5) { a, b -> a * b }} ${m.merge(7, 5) { a, b -> a * b }} ${m.update(2) { it + 1 }} ${m.update(6) { it - 1 }}")
    println("${m.remove(7)} ${m.remove(7)} ${m.removeOrDefault(6, 100)} ${m.removeOrDefault(6, 100)}")

    val slot = m.findSlot(3)
    m.setValueAt(slot, m.valueAt(slot) + m.keyAt(slot))
    println("${m.findSlot(4) < 0} ${m[3]}")

    var sum = 0L
    for ((k, v) in m) sum += k * 1000L + v
    m.forEach { k, v -> sum += k + v }
    println(sum)
    val keys = m.keysToArray()
    keys.sort()
    val values = m.valuesToArray()
    values.sort()
    println("${keys.joinToString(" ")} / ${values.joinToString(" ")}")
    println("${m.removeIf { k, v -> k % 2 == 0 || v > 90 }} ${m.size} ${m[1]} ${m[3]}")

    val single = IntIntHashMap()
    single[5] = 6
    println("$single ${IntIntHashMap()}")

    val a = IntIntHashMap()
    a[1] = 1
    a[2] = 2
    val b = IntIntHashMap()
    b[2] = 20
    b[3] = 30
    val c = a + b
    val d = c - 1
    println("${c.size} ${c[2]} ${d.size} ${1 in d} ${d == b} ${d.hashCode() == b.hashCode()}")
    a += b
    a -= 3
    println("${a.size} ${a[2]} ${3 in a}")
    a.putAll(b)
    println("${a.size} ${a.containsValue(30)} ${a.containsKey(3)}")
    val copy = a.copy()
    a.clear()
    a.ensureCapacity(1000)
    println("${a.size} ${a.isEmpty()} ${copy.size} ${copy.isNotEmpty()}")
}

fun otherTypes() {
    val d = DoubleDoubleHashMap()
    d[0.0] = 1.0
    d[-0.0] = 2.0
    d[Double.NaN] = 3.0
    d[Double.NaN] += 0.5
    println("${d.size} ${d[0.0]} ${d[-0.0]} ${d[Double.NaN]} ${d.containsValue(3.5)}")

    val letters = CharIntHashMap()
    for (ch in "mississippi") letters.addTo(ch, 1)
    println("${letters['s']} ${letters['i']} ${letters['p']} ${letters['m']} ${letters['z']} ${letters.size}")

    val groups = IntObjHashMap<IntList>()
    for (x in 1..10) groups.getOrPut(x % 3) { IntList() }.add(x)
    println("${groups[0]} ${groups[1]} ${groups[2]} ${groups[3]}")

    val names = LongObjHashMap<String>()
    names[1L shl 40] = "big"
    names[0L] = "zero"
    println("${names[1L shl 40]} ${names[0L]} ${names[1L]} ${names.getOrDefault(1L, "none")}")
}

fun big() {
    val m = LongLongHashMap(16, 12345L)
    for (i in 0 until 300_000) m[i * 1_000_000_007L] = i.toLong()
    for (i in 0 until 300_000 step 2) m.remove(i * 1_000_000_007L)
    var sum = 0L
    m.forEachValue { sum += it }
    println("${m.size} ${m[1_000_000_007L]} ${m[0L]} $sum")
}

fun main() {
    wordCount()
    println(pairsWithSum(longArrayOf(1, 5, 7, -1, 5), 6))
    intApis()
    otherTypes()
    big()
}
