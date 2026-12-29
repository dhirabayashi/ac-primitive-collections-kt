// Compares the tree collections with java.util on AtCoder's code test (docs/PLAN.md, goal S5).
// Bundle it with ./bundle -p. Standard input chooses one workload, so its first call is a cold JVM's, as in a submission:
//   <kind> <workload> <n> <repeats>     such as "ours set 200000 1"
// kind: ours, java
// workload: set       IntTreeSet and TreeSet<Int>: add n random keys, then n rounds of add, remove, ceiling, and contains
//           map       IntIntTreeMap and TreeMap<Int, Int>: put n entries, then n rounds of put, remove, floor, and add to a value
//           multiset  LongTreeMultiset and TreeMap<Long, Int> with counts: a window of n / 2 values out of n,
//                     with the smallest, the largest, and a floor at each step
// Both kinds must print the same check for the same workload and n.
// A first line "spawn" runs each following line in a new JVM.
import ac_primitive_collections.*

private class Input(val n: Int) {
    private val random = java.util.SplittableRandom(n.toLong())
    val keys = IntArray(2 * n) { random.nextInt() }
    val queries = IntArray(n) { random.nextInt() }

    /** About four copies of each value are in the window at a time. */
    val values = LongArray(n) { random.nextInt(n / 8 + 1) * 1_000_000_007L }
    val limits = LongArray(n) { random.nextInt(n / 8 + 1) * 1_000_000_007L + 1 }
}

private fun oursSet(input: Input): Long {
    val n = input.n
    val set = IntTreeSet()
    var check = 0L
    for (i in 0 until n) set.add(input.keys[i])
    for (i in 0 until n) {
        if (set.add(input.keys[n + i])) check++
        if (set.remove(input.keys[i])) check++
        check = check * 31 + set.ceilingOrDefault(input.queries[i], Int.MAX_VALUE)
        if (input.keys[if (i % 2 == 0) i else n + i / 2] in set) check++
    }
    return check * 31 + set.size
}

private fun javaSet(input: Input): Long {
    val n = input.n
    val set = java.util.TreeSet<Int>()
    var check = 0L
    for (i in 0 until n) set.add(input.keys[i])
    for (i in 0 until n) {
        if (set.add(input.keys[n + i])) check++
        if (set.remove(input.keys[i])) check++
        check = check * 31 + (set.ceiling(input.queries[i]) ?: Int.MAX_VALUE)
        if (input.keys[if (i % 2 == 0) i else n + i / 2] in set) check++
    }
    return check * 31 + set.size
}

private fun oursMap(input: Input): Long {
    val n = input.n
    val map = IntIntTreeMap()
    var check = 0L
    for (i in 0 until n) map[input.keys[i]] = i
    for (i in 0 until n) {
        map[input.keys[n + i]] = i
        map.remove(input.keys[i])
        val node = map.floorNode(input.queries[i])
        if (node != 0) check = check * 31 + map.keyAt(node) + map.valueAt(node)
        map.addTo(input.keys[n + i / 2], 1)
    }
    return check * 31 + map.size
}

private fun javaMap(input: Input): Long {
    val n = input.n
    val map = java.util.TreeMap<Int, Int>()
    var check = 0L
    for (i in 0 until n) map[input.keys[i]] = i
    for (i in 0 until n) {
        map[input.keys[n + i]] = i
        map.remove(input.keys[i])
        val entry = map.floorEntry(input.queries[i])
        if (entry != null) check = check * 31 + entry.key + entry.value
        map.merge(input.keys[n + i / 2], 1, Int::plus)
    }
    return check * 31 + map.size
}

private fun oursMultiset(input: Input): Long {
    val n = input.n
    val set = LongTreeMultiset()
    var check = 0L
    for (i in 0 until n) {
        set.add(input.values[i])
        if (i >= n / 2) set.removeOne(input.values[i - n / 2])
        check = check * 31 + set.first() + set.last()
        check = check * 31 + set.floorOrDefault(input.limits[i], -1)
    }
    return check
}

private fun javaMultiset(input: Input): Long {
    val n = input.n
    val counts = java.util.TreeMap<Long, Int>()
    var check = 0L
    for (i in 0 until n) {
        counts.merge(input.values[i], 1, Int::plus)
        if (i >= n / 2) {
            val old = input.values[i - n / 2]
            val count = counts.getValue(old)
            if (count == 1) counts.remove(old) else counts[old] = count - 1
        }
        check = check * 31 + counts.firstKey() + counts.lastKey()
        check = check * 31 + (counts.floorKey(input.limits[i]) ?: -1)
    }
    return check
}

private fun run(kind: String, workload: String, input: Input): Long = when ("$kind $workload") {
    "ours set" -> oursSet(input)
    "java set" -> javaSet(input)
    "ours map" -> oursMap(input)
    "java map" -> javaMap(input)
    "ours multiset" -> oursMultiset(input)
    "java multiset" -> javaMultiset(input)
    else -> error("unknown $kind $workload")
}

private fun spawn(line: String) {
    val java = java.io.File(System.getProperty("java.home"), "bin/java").path
    val start = System.nanoTime()
    val process = ProcessBuilder(java, "-Xss1024M", "-cp", System.getProperty("java.class.path"), "MainKt")
        .redirectErrorStream(true)
        .start()
    process.outputStream.bufferedWriter().use { it.write(line + "\n") }
    val output = process.inputStream.bufferedReader().readText().trim()
    process.waitFor()
    println("$output processMs=${(System.nanoTime() - start) / 1_000_000}")
}

fun main() {
    val line = readln()
    if (line == "spawn") {
        while (true) spawn(readlnOrNull()?.takeIf { it.isNotBlank() } ?: break)
        return
    }
    val (kind, workload, nText, repeatsText) = line.trim().split(" ")
    val input = Input(nText.toInt())
    var first = -1L
    var min = Long.MAX_VALUE
    var result = 0L
    repeat(repeatsText.toInt()) {
        val start = System.nanoTime()
        val value = run(kind, workload, input)
        val millis = (System.nanoTime() - start) / 1_000_000
        if (first < 0) {
            first = millis
            result = value
        } else {
            check(value == result) { "repeats differ" }
        }
        if (millis < min) min = millis
    }
    println("kind=$kind workload=$workload n=${input.n} firstMs=$first minMs=$min check=$result")
}
