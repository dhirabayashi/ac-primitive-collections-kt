// SPDX-License-Identifier: CC0-1.0
package benchmarks

import ac_primitive_collections.IntIntHashMap
import ac_primitive_collections.LongHashSet
import org.openjdk.jmh.annotations.Benchmark
import org.openjdk.jmh.annotations.BenchmarkMode
import org.openjdk.jmh.annotations.Mode
import org.openjdk.jmh.annotations.OutputTimeUnit
import org.openjdk.jmh.annotations.Param
import org.openjdk.jmh.annotations.Scope
import org.openjdk.jmh.annotations.Setup
import org.openjdk.jmh.annotations.State
import java.util.SplittableRandom
import java.util.concurrent.TimeUnit
import com.carrotsearch.hppc.IntIntHashMap as HppcIntIntMap
import com.carrotsearch.hppc.LongHashSet as HppcLongSet
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap as FastutilIntIntMap
import it.unimi.dsi.fastutil.longs.LongOpenHashSet as FastutilLongSet

/**
 * IntIntHashMap and LongHashSet against java.util, fastutil, and HPPC, each with its default load factor: 1/2 for
 * ours and 3/4 for the others. A table is a power of two, so which n is used decides whose table is larger.
 * Half of the lookups miss. One operation is a whole pass over n keys.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
open class HashBenchmark {
    /** At 300000 our table is twice as large as the others; at 1000000 all are the same size. */
    @Param("300000", "1000000")
    var n: Int = 0

    private lateinit var ints: IntArray
    private lateinit var intQueries: IntArray
    private lateinit var longs: LongArray
    private lateinit var longQueries: LongArray

    private val mapOurs = IntIntHashMap()
    private val mapJava = HashMap<Int, Int>()
    private val mapFastutil = FastutilIntIntMap()
    private val mapHppc = HppcIntIntMap()
    private val setOurs = LongHashSet()
    private val setJava = HashSet<Long>()
    private val setFastutil = FastutilLongSet()
    private val setHppc = HppcLongSet()

    @Setup
    fun setup() {
        val random = SplittableRandom(1)
        ints = IntArray(n) { random.nextInt() }
        intQueries = IntArray(n) { if (it % 2 == 0) ints[random.nextInt(n)] else random.nextInt() }
        longs = LongArray(n) { random.nextLong() }
        longQueries = LongArray(n) { if (it % 2 == 0) longs[random.nextInt(n)] else random.nextLong() }
        for (key in ints) {
            mapOurs.addTo(key, 1)
            mapJava.merge(key, 1, Int::plus)
            mapFastutil.addTo(key, 1)
            mapHppc.addTo(key, 1)
        }
        for (key in longs) {
            setOurs.add(key)
            setJava.add(key)
            setFastutil.add(key)
            setHppc.add(key)
        }
        // Libraries that disagree would not be doing the same work.
        check(setOf(mapGetOurs(), mapGetJava(), mapGetFastutil(), mapGetHppc()).size == 1) { "maps disagree" }
        check(setOf(setContainsOurs(), setContainsJava(), setContainsFastutil(), setContainsHppc()).size == 1) { "sets disagree" }
        check(setOf(mapChurnOurs(), mapChurnJava(), mapChurnFastutil(), mapChurnHppc()).size == 1) { "churns disagree" }
    }

    // Counts the keys in a new map.

    @Benchmark
    fun mapCountOurs(): IntIntHashMap {
        val map = IntIntHashMap()
        for (key in ints) map.addTo(key, 1)
        return map
    }

    @Benchmark
    fun mapCountJava(): HashMap<Int, Int> {
        val map = HashMap<Int, Int>()
        for (key in ints) map[key] = map.getOrDefault(key, 0) + 1
        return map
    }

    @Benchmark
    fun mapCountFastutil(): FastutilIntIntMap {
        val map = FastutilIntIntMap()
        for (key in ints) map.addTo(key, 1)
        return map
    }

    @Benchmark
    fun mapCountHppc(): HppcIntIntMap {
        val map = HppcIntIntMap()
        for (key in ints) map.addTo(key, 1)
        return map
    }

    // Looks the queries up in a full map.

    @Benchmark
    fun mapGetOurs(): Long {
        var sum = 0L
        for (key in intQueries) sum += mapOurs[key]
        return sum
    }

    @Benchmark
    fun mapGetJava(): Long {
        var sum = 0L
        for (key in intQueries) sum += mapJava[key] ?: 0
        return sum
    }

    @Benchmark
    fun mapGetFastutil(): Long {
        var sum = 0L
        for (key in intQueries) sum += mapFastutil.get(key)
        return sum
    }

    @Benchmark
    fun mapGetHppc(): Long {
        var sum = 0L
        for (key in intQueries) sum += mapHppc.get(key)
        return sum
    }

    // Puts each key and removes the one from n / 2 steps before, so that the map stays at n / 2 keys.

    @Benchmark
    fun mapChurnOurs(): Int {
        val map = IntIntHashMap()
        for (t in ints.indices) {
            map[ints[t]] = t
            if (t >= n / 2) map.remove(ints[t - n / 2])
        }
        return map.size
    }

    @Benchmark
    fun mapChurnJava(): Int {
        val map = HashMap<Int, Int>()
        for (t in ints.indices) {
            map[ints[t]] = t
            if (t >= n / 2) map.remove(ints[t - n / 2])
        }
        return map.size
    }

    @Benchmark
    fun mapChurnFastutil(): Int {
        val map = FastutilIntIntMap()
        for (t in ints.indices) {
            map.put(ints[t], t)
            if (t >= n / 2) map.remove(ints[t - n / 2])
        }
        return map.size
    }

    @Benchmark
    fun mapChurnHppc(): Int {
        val map = HppcIntIntMap()
        for (t in ints.indices) {
            map.put(ints[t], t)
            if (t >= n / 2) map.remove(ints[t - n / 2])
        }
        return map.size()
    }

    // Adds the elements to a new set.

    @Benchmark
    fun setAddOurs(): LongHashSet {
        val set = LongHashSet()
        for (x in longs) set.add(x)
        return set
    }

    @Benchmark
    fun setAddJava(): HashSet<Long> {
        val set = HashSet<Long>()
        for (x in longs) set.add(x)
        return set
    }

    @Benchmark
    fun setAddFastutil(): FastutilLongSet {
        val set = FastutilLongSet()
        for (x in longs) set.add(x)
        return set
    }

    @Benchmark
    fun setAddHppc(): HppcLongSet {
        val set = HppcLongSet()
        for (x in longs) set.add(x)
        return set
    }

    // Looks the queries up in a full set.

    @Benchmark
    fun setContainsOurs(): Int {
        var count = 0
        for (x in longQueries) if (x in setOurs) count++
        return count
    }

    @Benchmark
    fun setContainsJava(): Int {
        var count = 0
        for (x in longQueries) if (x in setJava) count++
        return count
    }

    @Benchmark
    fun setContainsFastutil(): Int {
        var count = 0
        for (x in longQueries) if (setFastutil.contains(x)) count++
        return count
    }

    @Benchmark
    fun setContainsHppc(): Int {
        var count = 0
        for (x in longQueries) if (setHppc.contains(x)) count++
        return count
    }
}
