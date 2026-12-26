// Finds how many elements the hash tables reach in the judge's heap (docs/PLAN.md, section 7.6). A table is a power
// of two, and while it grows the old and the new one are both alive, so growing ends long before the heap is full.
// Standard input: "<kind> <mode>", one per run, or a first line "all" to run every pair, each in a new JVM.
// kind: IntHashSet LongHashSet IntIntHashMap LongIntHashMap LongLongHashMap
// mode: grow (add keys to an empty table until memory runs out)
//       reserve (construct tables of doubling sizes until memory runs out)
import ac_primitive_collections.*

private val KINDS = listOf("IntHashSet", "LongHashSet", "IntIntHashMap", "LongIntHashMap", "LongLongHashMap")

/** The last reported size, kept outside so that the failure can be reported without allocating much. */
private var reached = 0

private fun grow(kind: String) {
    when (kind) {
        "IntHashSet" -> IntHashSet().let { s -> while (true) { s.add(s.size + 1); reached = s.size } }
        "LongHashSet" -> LongHashSet().let { s -> while (true) { s.add(s.size + 1L); reached = s.size } }
        "IntIntHashMap" -> IntIntHashMap().let { m -> while (true) { m[m.size + 1] = 1; reached = m.size } }
        "LongIntHashMap" -> LongIntHashMap().let { m -> while (true) { m[m.size + 1L] = 1; reached = m.size } }
        else -> LongLongHashMap().let { m -> while (true) { m[m.size + 1L] = 1L; reached = m.size } }
    }
}

private fun construct(kind: String, capacity: Int): Any = when (kind) {
    "IntHashSet" -> IntHashSet(capacity)
    "LongHashSet" -> LongHashSet(capacity)
    "IntIntHashMap" -> IntIntHashMap(capacity)
    "LongIntHashMap" -> LongIntHashMap(capacity)
    else -> LongLongHashMap(capacity)
}

private fun reserve(kind: String) {
    var capacity = 1 shl 20
    while (true) {
        construct(kind, capacity)
        reached = capacity
        capacity = capacity shl 1
    }
}

private fun spawn(line: String) {
    // The flags of this JVM, so that a local run with the judge's heap passes them on.
    val flags = java.lang.management.ManagementFactory.getRuntimeMXBean().inputArguments
    val java = java.io.File(System.getProperty("java.home"), "bin/java").path
    val command = listOf(java) + flags + listOf("-cp", System.getProperty("java.class.path"), "MainKt")
    val process = ProcessBuilder(command).redirectErrorStream(true).start()
    process.outputStream.bufferedWriter().use { it.write(line + "\n") }
    print(process.inputStream.bufferedReader().readText())
    process.waitFor()
}

fun main() {
    val line = readln()
    if (line == "all") {
        println("maxMemoryMiB=${Runtime.getRuntime().maxMemory() shr 20}")
        for (kind in KINDS) for (mode in listOf("grow", "reserve")) spawn("$kind $mode")
        return
    }
    val (kind, mode) = line.split(" ")
    try {
        if (mode == "grow") grow(kind) else reserve(kind)
    } catch (e: OutOfMemoryError) {
        println("$kind $mode elements=$reached (${e.message})")
    }
}
