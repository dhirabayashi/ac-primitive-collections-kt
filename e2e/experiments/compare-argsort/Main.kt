// Compares ways to argsort on AtCoder's code test, to decide the key sorts (docs/PLAN.md, section 6).
// Bundle it with ./bundle -p. A code test is not a contest, so this is allowed.
// Standard input chooses one workload, so its first call is a cold JVM's, as in a submission:
//   <kind> <keys> <n> <repeats>     such as "long-radix8 full 200000 5"
// kind: int-ours int-merge int-boxed long-radix8 long-radix16 long-hybrid long-merge long-boxed
// keys: full (any value of the type), big (0 until 10^18), small (0 until 10^9), ties (0 until 100)
// Every kind sorts stably, so all kinds must print the same check for the same keys and n.
// A first line "spawn" runs each following line in a new JVM, so one code test measures several cold starts.
import ac_primitive_collections.*

private var state = 88172645463325252L

private fun nextLong(): Long {
    state = state xor (state shl 13)
    state = state xor (state ushr 7)
    state = state xor (state shl 17)
    return state
}

private fun bounded(bound: Long): Long = (nextLong() ushr 1) % bound

private fun longKeys(kind: String, n: Int): LongArray = LongArray(n) {
    when (kind) {
        "full" -> nextLong()
        "big" -> bounded(1_000_000_000_000_000_000L)
        "small" -> bounded(1_000_000_000L)
        else -> bounded(100L)
    }
}

/** The same values as longKeys where they fit in an Int; full and big take the whole Int range. */
private fun intKeys(kind: String, n: Int): IntArray = IntArray(n) {
    when (kind) {
        "small" -> bounded(1_000_000_000L).toInt()
        "ties" -> bounded(100L).toInt()
        else -> nextLong().toInt()
    }
}

private fun identity(n: Int): IntArray {
    val order = IntArray(n)
    for (i in 0 until n) order[i] = i
    return order
}

/** An LSD radix sort with 16-bit digits: half the passes of the library's, with 65536 counters. */
private fun radix16(keys: LongArray): IntArray {
    val n = keys.size
    var order = identity(n)
    var buffer = IntArray(n)
    val counts = IntArray(1 shl 16)
    var shift = 0
    while (shift < 64) {
        counts.fill(0)
        for (key in keys) counts[(((key xor Long.MIN_VALUE) ushr shift).toInt() and 0xFFFF)]++
        var skip = false
        var total = 0
        for (digit in counts.indices) {
            val count = counts[digit]
            if (count == n) skip = true
            counts[digit] = total
            total += count
        }
        if (!skip) {
            for (index in order) buffer[counts[(((keys[index] xor Long.MIN_VALUE) ushr shift).toInt() and 0xFFFF)]++] = index
            val swapped = order
            order = buffer
            buffer = swapped
        }
        shift += 16
    }
    return order
}

/** Packs the key and the index into one Long for Arrays.sort when the keys span less than 2^32; else the library's radix sort. */
private fun hybrid(keys: LongArray): IntArray {
    if (keys.isEmpty()) return IntArray(0)
    var min = keys[0]
    var max = keys[0]
    for (key in keys) {
        if (key < min) min = key
        if (key > max) max = key
    }
    // The difference wraps for a span of 2^63 or more, but read unsigned it is still the span.
    if (java.lang.Long.compareUnsigned(max - min, 1L shl 32) >= 0) return keys.argsort()
    val packed = LongArray(keys.size)
    for (i in keys.indices) packed[i] = ((keys[i] - min) shl 31) or i.toLong()
    java.util.Arrays.sort(packed)
    val order = IntArray(keys.size)
    for (i in order.indices) order[i] = (packed[i] and 0x7FFFFFFFL).toInt()
    return order
}

private fun check(order: IntArray): Long {
    var sum = 0L
    for (i in order.indices) sum = sum * 1_000_003L + order[i]
    return sum
}

private fun check(order: List<Int>): Long {
    var sum = 0L
    for (index in order) sum = sum * 1_000_003L + index
    return sum
}

private fun run(kind: String, ints: IntArray, longs: LongArray): Long = when (kind) {
    "int-ours" -> check(ints.argsort())
    "int-merge" -> check(identity(ints.size).also { order -> order.sortWith { a, b -> ints[a].compareTo(ints[b]) } })
    "int-boxed" -> check(ints.indices.sortedBy { ints[it] })
    "long-radix8" -> check(longs.argsort())
    "long-radix16" -> check(radix16(longs))
    "long-hybrid" -> check(hybrid(longs))
    "long-merge" -> check(identity(longs.size).also { order -> order.sortWith { a, b -> longs[a].compareTo(longs[b]) } })
    "long-boxed" -> check(longs.indices.sortedBy { longs[it] })
    else -> error("unknown kind $kind")
}

/** Runs [workload] in a new JVM with this one's class path and prints its output. */
private fun spawn(workload: String) {
    val java = java.io.File(System.getProperty("java.home"), "bin/java").path
    val start = System.nanoTime()
    val process = ProcessBuilder(java, "-Xss1024M", "-cp", System.getProperty("java.class.path"), "MainKt")
        .redirectErrorStream(true)
        .start()
    process.outputStream.bufferedWriter().use { it.write(workload + "\n") }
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
    measure(line)
}

private fun measure(line: String) {
    val tokens = java.util.StringTokenizer(line)
    val kind = tokens.nextToken()
    val keys = tokens.nextToken()
    val n = tokens.nextToken().toInt()
    val repeats = tokens.nextToken().toInt()
    val useInts = kind.startsWith("int-")
    var first = -1L
    var min = Long.MAX_VALUE
    var result = 0L
    repeat(repeats) {
        // Fresh keys each time, made outside the timing, so no call sorts sorted keys.
        val ints = if (useInts) intKeys(keys, n) else IntArray(0)
        val longs = if (useInts) LongArray(0) else longKeys(keys, n)
        val start = System.nanoTime()
        val value = run(kind, ints, longs)
        val millis = (System.nanoTime() - start) / 1_000_000
        if (first < 0) {
            first = millis
            result = value
        }
        if (millis < min) min = millis
    }
    println("kind=$kind keys=$keys n=$n firstMs=$first minMs=$min check=$result")
}
