// Compares load factors and hash functions of the hash tables on AtCoder's code test (docs/PLAN.md, section 5.6),
// and the tables with java.util. Build it with ./build.sh in this directory, not ./bundle: the script makes
// HASH_LOAD_EIGHTHS and hashSlot of the bundled library follow experimentLoadEighths and experimentHash, so one
// code test can measure them all. Without the script this file does not compile with the library.
// Standard input chooses one workload, so its first call is a cold JVM's, as in a submission:
//   <kind> <workload> <n> <repeats>     such as "L4 map 300000 3"
// kind: L4 L5 L6 (the library, a load of 4, 5 or 6 eighths), F4 (one multiplication for the hash, at 4 eighths),
//       java (java.util.HashMap and HashSet)
// workload: map (IntIntHashMap: count n random keys, then n lookups, half of them missing)
//           set (LongHashSet: add n random keys, then n lookups, half of them missing)
//           pairs (LongHashSet: n keys (i shl 32) or j on a grid 1000 wide, then n lookups, half of them missing)
//           churn (IntIntHashMap: 2n puts of random keys, each removing the key put n steps before)
// Every kind must print the same check for the same workload and n.
// A first line "spawn" runs each following line in a new JVM, so one code test measures several cold starts.
import ac_primitive_collections.*

/** Read by the bundled HASH_LOAD_EIGHTHS, after build.sh rewrites it. */
var experimentLoadEighths = 4

/** 0 for the library's hash, 1 for one multiplication that takes the top bits. Read by the rewritten hashSlot. */
var experimentHash = 0

fun fibonacciSlot(bits: Long, salt: Long, mask: Int): Int =
    ((bits xor salt) * -0x61c8864680b583ebL ushr (Integer.numberOfLeadingZeros(mask) + 32)).toInt()

private var state = 88172645463325252L

private fun nextLong(): Long {
    state = state xor (state shl 13)
    state = state xor (state ushr 7)
    state = state xor (state shl 17)
    return state
}

/** The keys to put, then the keys to look up: every other one is put, and the rest are new random keys. */
private class Keys(val put: LongArray, val query: LongArray)

private fun keys(workload: String, n: Int): Keys {
    val put = LongArray(n)
    when (workload) {
        "pairs" -> for (t in 0 until n) put[t] = ((t / 1000).toLong() shl 32) or (t % 1000).toLong()
        "map", "churn" -> for (t in 0 until n) put[t] = nextLong().toInt().toLong()
        else -> for (t in 0 until n) put[t] = nextLong()
    }
    val query = LongArray(n)
    for (t in 0 until n) {
        query[t] = when {
            t % 2 == 0 -> put[((nextLong() ushr 1) % n).toInt()]
            workload == "pairs" -> ((t / 1000).toLong() shl 32) or (1000 + t % 1000).toLong()
            workload == "set" -> nextLong()
            else -> nextLong().toInt().toLong()
        }
    }
    return Keys(put, query)
}

private fun ours(workload: String, keys: Keys): Long {
    var check = 0L
    when (workload) {
        "map" -> {
            val map = IntIntHashMap()
            for (key in keys.put) map.addTo(key.toInt(), 1)
            for (key in keys.query) check = check * 31 + map[key.toInt()]
            check = check * 31 + map.size
        }
        "set", "pairs" -> {
            val set = LongHashSet()
            for (key in keys.put) set.add(key)
            for (key in keys.query) check = check * 31 + if (key in set) 1 else 0
            check = check * 31 + set.size
        }
        else -> {
            val map = IntIntHashMap()
            val n = keys.put.size
            for (t in 0 until 2 * n) {
                map[keys.put[t % n].toInt()] = t
                if (t >= n) map.remove(keys.put[t - n].toInt())
                check = check * 31 + map.size
            }
            for (key in keys.query) check = check * 31 + map[key.toInt()]
        }
    }
    return check
}

private fun javaUtil(workload: String, keys: Keys): Long {
    var check = 0L
    when (workload) {
        "map" -> {
            val map = HashMap<Int, Int>()
            for (key in keys.put) map[key.toInt()] = map.getOrDefault(key.toInt(), 0) + 1
            for (key in keys.query) check = check * 31 + (map[key.toInt()] ?: 0)
            check = check * 31 + map.size
        }
        "set", "pairs" -> {
            val set = HashSet<Long>()
            for (key in keys.put) set.add(key)
            for (key in keys.query) check = check * 31 + if (key in set) 1 else 0
            check = check * 31 + set.size
        }
        else -> {
            val map = HashMap<Int, Int>()
            val n = keys.put.size
            for (t in 0 until 2 * n) {
                map[keys.put[t % n].toInt()] = t
                if (t >= n) map.remove(keys.put[t - n].toInt())
                check = check * 31 + map.size
            }
            for (key in keys.query) check = check * 31 + (map[key.toInt()] ?: 0)
        }
    }
    return check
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
    val workload = tokens.nextToken()
    val n = tokens.nextToken().toInt()
    val repeats = tokens.nextToken().toInt()
    when (kind) {
        "L4", "L5", "L6" -> experimentLoadEighths = kind[1] - '0'
        "F4" -> experimentHash = 1
        "java" -> {}
        else -> error("unknown kind $kind")
    }
    val keys = keys(workload, n)
    var first = -1L
    var min = Long.MAX_VALUE
    var result = 0L
    repeat(repeats) {
        val start = System.nanoTime()
        val value = if (kind == "java") javaUtil(workload, keys) else ours(workload, keys)
        val millis = (System.nanoTime() - start) / 1_000_000
        if (first < 0) {
            first = millis
            result = value
        } else {
            check(value == result) { "repeats differ" }
        }
        if (millis < min) min = millis
    }
    println("kind=$kind workload=$workload n=$n firstMs=$first minMs=$min check=$result")
}
