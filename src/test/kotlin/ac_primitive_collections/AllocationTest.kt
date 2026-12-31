// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import java.lang.management.ManagementFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Checks the zero-allocation promises from docs/PLAN.md, section 7.3.
 *
 * A failing cold run does not count: the JIT removes iterators only after warm-up, and this test
 * JVM compiles in the background, so each operation gets many attempts and must reach zero once.
 * Each attempt measures the warm loop itself. A separate call after the loop can stay in slower code
 * that keeps the iterator, because the JIT copies the operation into the loop and the original goes cold.
 */
class AllocationTest {
    private val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
    private val threadId = Thread.currentThread().threadId()

    /** Written to keep the JIT from removing the work under test. */
    private var sink = 0L

    private fun allocated(block: () -> Unit): Long {
        val before = threads.getThreadAllocatedBytes(threadId)
        block()
        return threads.getThreadAllocatedBytes(threadId) - before
    }

    private fun runLoop(block: () -> Unit) = repeat(CALLS_PER_ATTEMPT) { block() }

    private fun assertReachesZeroAllocation(name: String, attempts: Int = 400, block: () -> Unit) {
        val overhead = (0 until 1000).minOf { allocated { } }
        var smallest = Long.MAX_VALUE
        for (attempt in 0 until attempts) {
            smallest = minOf(smallest, allocated { runLoop(block) } - overhead)
            if (smallest <= 0) break
        }
        assertEquals(0, maxOf(smallest, 0), "$name allocated $smallest bytes in $CALLS_PER_ATTEMPT calls after warm-up")
    }

    private var escaped: Any? = null

    @Test
    fun measurementDetectsAllocation() {
        val failure = assertFailsWith<AssertionError> {
            assertReachesZeroAllocation("escaping allocation", attempts = 3) { escaped = IntList(8) }
        }
        assertTrue("escaping allocation" in failure.message!!)
    }

    private val list = IntList(1000).also { l -> repeat(1000) { l.add(it) } }

    @Test
    fun get() = assertReachesZeroAllocation("get") { sink += list[sink.toInt() and 511] }

    @Test
    fun set() = assertReachesZeroAllocation("set") { list[(sink++).toInt() and 511] = 1 }

    @Test
    fun addWithinCapacity() {
        val target = IntList(100)
        assertReachesZeroAllocation("add") {
            target.clear()
            repeat(100) { target.add(it) }
        }
    }

    @Test
    fun containsAndIndexOf() = assertReachesZeroAllocation("contains") { if (5 in list) sink++ }

    @Test
    fun forEach() = assertReachesZeroAllocation("forEach") { list.forEach { sink += it } }

    @Test
    fun aggregates() = assertReachesZeroAllocation("aggregates") { sink += list.sum() + list.min() + list.lowerBound(3) }

    @Test
    fun pairHeapWithinCapacity() {
        val heap = LongIntMinHeap(200)
        assertReachesZeroAllocation("pair heap") {
            for (i in 0 until 100) heap.add((i * 7919 % 101).toLong(), i)
            while (heap.isNotEmpty()) {
                sink += heap.firstKey() + heap.firstValue()
                heap.removeFirst()
            }
        }
    }

    @Test
    fun doubleKeyedMaxHeapWithinCapacity() {
        val heap = DoubleLongMaxHeap(200)
        assertReachesZeroAllocation("double max heap") {
            for (i in 0 until 100) heap.add((i * 7919 % 101).toDouble(), i.toLong())
            while (heap.isNotEmpty()) {
                sink += heap.firstValue()
                heap.removeFirst()
            }
        }
    }

    @Test
    fun objValueHeapWithinCapacity() {
        val heap = IntObjMinHeap<String>(200)
        assertReachesZeroAllocation("obj value heap") {
            for (i in 0 until 100) heap.add(i * 7919 % 101, "x")
            while (heap.isNotEmpty()) {
                sink += heap.firstValue().length
                heap.removeFirst()
            }
        }
    }

    @Test
    fun heapForEachUnordered() {
        val heap = LongIntMinHeap(200)
        for (i in 0 until 100) heap.add(i.toLong(), i)
        assertReachesZeroAllocation("forEachUnordered") { heap.forEachUnordered { key, value -> sink += key + value } }
    }

    @Test
    fun singleHeapsWithinCapacity() {
        val ints = IntMinHeap(200)
        assertReachesZeroAllocation("int heap") {
            for (i in 0 until 100) ints += i * 7919 % 101
            sink += ints.replaceFirst(50).toLong()
            while (ints.isNotEmpty()) sink += ints.removeFirst()
        }
        val doubles = DoubleMaxHeap(200)
        assertReachesZeroAllocation("double max heap of values") {
            for (i in 0 until 100) doubles.add((i * 7919 % 101).toDouble())
            while (doubles.isNotEmpty()) sink += doubles.removeFirst().toLong()
        }
        val longs = LongMinHeap(200)
        val bulk = LongArray(100) { (it * 7919 % 101).toLong() }
        assertReachesZeroAllocation("long heap addAll") {
            longs.addAll(bulk)
            longs.forEachUnordered { sink += it }
            longs.clear()
        }
    }

    @Test
    fun indexedHeapAsInDijkstra() {
        val heap = LongIndexedMinHeap(100)
        assertReachesZeroAllocation("indexed heap") {
            for (i in 0 until 100) heap[i] = (i * 7919 % 101).toLong()
            // Not `0 until 100 step 3`: `step` builds an IntRange and an IntProgression, which the JIT does not always remove.
            var i = 0
            while (i < 100) {
                heap.decreaseKey(i, -1L)
                i += 3
            }
            heap.remove(50)
            heap.forEachUnordered { index, key -> sink += index + key }
            while (heap.isNotEmpty()) {
                sink += heap.firstKey()
                sink += heap.removeFirst()
            }
        }
    }

    private val sortedInts = IntArray(1000) { it * 2 }

    @Test
    fun arraySearchesAndPermutations() {
        assertReachesZeroAllocation("array bounds") { sink += sortedInts.lowerBound(sink.toInt() and 1023) + sortedInts.upperBound(77) }
        val permutation = IntArray(8) { it }
        assertReachesZeroAllocation("array nextPermutation") { if (permutation.nextPermutation()) sink++ }
        val runs = IntArray(100) { it / 3 }
        assertReachesZeroAllocation("array dedupe") { sink += runs.dedupe() + sortedInts.lowerBound(5, 10, 20) }
    }

    @Test
    fun dequeAsAQueueWithinCapacity() {
        val deque = IntDeque(128)
        assertReachesZeroAllocation("deque queue") {
            // Ten passes of 100 leave the head somewhere new each time, so the indices wrap.
            repeat(10) {
                for (i in 0 until 100) deque.addLast(i)
                while (deque.isNotEmpty()) sink += deque.removeFirst()
            }
        }
    }

    @Test
    fun dequeAsAStackAndBothEndsWithinCapacity() {
        val deque = LongDeque(128)
        assertReachesZeroAllocation("deque both ends") {
            for (i in 0 until 50) {
                deque.addFirst(i.toLong())
                deque.addLast(i.toLong())
            }
            while (deque.isNotEmpty()) sink += deque.removeLast() + deque.removeFirst()
        }
    }

    private val deque = IntDeque(1024).also { d -> repeat(1000) { d.addFirst(it) } }

    @Test
    fun dequeReads() = assertReachesZeroAllocation("deque reads") {
        sink += deque[sink.toInt() and 511] + deque.first() + deque.last()
        if (5 in deque) sink++
    }

    @Test
    fun dequeForEach() = assertReachesZeroAllocation("deque forEach") { deque.forEach { sink += it } }

    @Test
    fun forOverDeque() = assertReachesZeroAllocation("for in deque") {
        for (x in deque) sink += x
    }

    @Test
    fun forUntilOverDeque() = assertReachesZeroAllocation("for until over deque") {
        for (i in 0 until deque.size) sink += deque[i]
    }

    @Test
    fun hashSetWithinCapacity() {
        val ints = IntHashSet(100)
        assertReachesZeroAllocation("int hash set") {
            for (i in 0 until 100) ints.add(i * 7919)
            for (i in 0 until 100) if (i in ints) sink++
            ints.forEach { sink += it }
            for (i in 0 until 50) ints.remove(i * 7919)
            ints.clear()
        }
        val longs = LongHashSet(100)
        assertReachesZeroAllocation("long hash set") {
            for (i in 0 until 100) longs += i * 7919L
            for (i in 0 until 100) longs -= i * 7919L
        }
        val doubles = DoubleHashSet(100)
        assertReachesZeroAllocation("double hash set") {
            for (i in 0 until 100) if (doubles.add(i * 0.5)) sink++
            doubles.clear()
        }
        val chars = CharHashSet(26)
        assertReachesZeroAllocation("char hash set") {
            for (c in "abracadabra") chars.add(c)
            sink += chars.size
            chars.clear()
        }
    }

    @Test
    fun forOverHashSet() {
        val set = intHashSetOf(0, 1, 2, 3, 5, 8, 13)
        assertReachesZeroAllocation("for in hash set") { for (x in set) sink += x }
    }

    @Test
    fun treeSetWithinCapacity() {
        val ints = IntTreeSet(100)
        assertReachesZeroAllocation("int tree set") {
            for (i in 0 until 100) ints.add(i * 7919 % 101)
            for (i in 0 until 100) if (i in ints) sink++
            sink += ints.first() + ints.last() + ints.kth(5) + ints.rank(50) + ints.countInRange(10, 20)
            sink += ints.floor(50) + ints.ceilingOrDefault(1000, 0) + ints.higherOrElse(1000) { 1 }
            ints.forEach { sink += it }
            ints.forEachDescending { sink += it }
            ints.forEachInRange(10, 20) { sink += it }
            for (i in 0 until 50) ints.remove(i)
            sink += ints.pollFirst() + ints.removeKth(3)
            ints.clear()
        }
        val longs = LongTreeSet(100)
        assertReachesZeroAllocation("long tree set") {
            for (i in 0 until 100) longs += i * 7919L
            for (i in 0 until 100) longs -= i * 7919L
        }
        val doubles = DoubleTreeSet(100)
        assertReachesZeroAllocation("double tree set") {
            for (i in 0 until 100) if (doubles.add(i * 0.5)) sink++
            while (doubles.isNotEmpty()) if (doubles.pollLast() > 1.0) sink++
        }
        val chars = CharTreeSet(26)
        assertReachesZeroAllocation("char tree set") {
            for (c in "abracadabra") chars.add(c)
            sink += chars.first().code
            chars.clear()
        }
    }

    @Test
    fun forOverTreeSet() {
        val set = intTreeSetOf(0, 1, 2, 3, 5, 8, 13)
        assertReachesZeroAllocation("for in tree set") { for (x in set) sink += x }
    }

    @Test
    fun treeMultisetWithinCapacity() {
        val ints = IntTreeMultiset(101)
        assertReachesZeroAllocation("int tree multiset") {
            for (i in 0 until 100) ints.add(i * 7919 % 101, 2)
            for (i in 0 until 100) sink += ints.count(i)
            sink += ints.first() + ints.last() + ints.kth(5) + ints.rank(50) + ints.countInRange(10, 20) + ints.floor(50)
            ints.forEach { sink += it }
            ints.forEachDescending { sink += it }
            ints.forEachInRange(10, 20) { sink += it }
            ints.forEachDistinct { x, copies -> sink += x * copies }
            for (i in 0 until 50) ints.removeOne(i)
            for (i in 0 until 50) sink += ints.removeAll(i)
            sink += ints.pollFirst() + ints.removeKth(3)
            ints.clear()
        }
        val longs = LongTreeMultiset(100)
        assertReachesZeroAllocation("long tree multiset") {
            for (i in 0 until 100) longs += i * 7919L
            for (i in 0 until 100) longs -= i * 7919L
        }
        val doubles = DoubleTreeMultiset(100)
        assertReachesZeroAllocation("double tree multiset") {
            for (i in 0 until 100) doubles.add(i / 2 * 0.5)
            while (doubles.isNotEmpty()) if (doubles.pollLast() > 1.0) sink++
        }
        val chars = CharTreeMultiset(26)
        assertReachesZeroAllocation("char tree multiset") {
            for (c in "abracadabra") chars.add(c)
            sink += chars.count('a')
            chars.clear()
        }
    }

    @Test
    fun forOverTreeMultiset() {
        val set = intTreeMultisetOf(0, 1, 1, 2, 3, 5, 5, 5)
        assertReachesZeroAllocation("for in tree multiset") { for (x in set) sink += x }
    }

    @Test
    fun treeMapWithinCapacity() {
        val ints = IntIntTreeMap(101)
        assertReachesZeroAllocation("int tree map") {
            for (i in 0 until 100) ints[i * 7919 % 101] = i
            for (i in 0 until 100) ints[i] += ints.getOrDefault(i + 1, 1)
            for (i in 0 until 50) sink += ints.addTo(i, 1) + ints.getOrPut(i) { 2 } + ints.merge(i, 3) { a, b -> a + b }
            sink += ints.firstKey() + ints.lastValue() + ints.kthKey(5) + ints.rank(50) + ints.countInRange(10, 20)
            val node = ints.floorNode(50)
            sink += ints.keyAt(node) + ints.valueAt(node) + ints.higherKeyOrElse(1000) { 1 }
            ints.forEach { k, v -> sink += k + v }
            ints.forEachDescending { k, v -> sink += k + v }
            ints.forEachInRange(10, 20) { k, v -> sink += k + v }
            for (i in 0 until 50) ints.remove(i)
            ints.removeFirst()
            ints.removeKth(3)
            ints.clear()
        }
        val longs = LongDoubleTreeMap(100)
        assertReachesZeroAllocation("long to double tree map") {
            for (i in 0 until 100) longs[i * 7919L] += 0.5
            for (i in 0 until 100) longs -= i * 7919L
        }
        val doubles = DoubleLongTreeMap(100)
        assertReachesZeroAllocation("double to long tree map") {
            for (i in 0 until 100) doubles.addTo(i * 0.5, i.toLong())
            while (doubles.isNotEmpty()) {
                sink += doubles.lastValue().toInt()
                doubles.removeLast()
            }
        }
        val chars = CharObjTreeMap<String>(26)
        assertReachesZeroAllocation("char to object tree map") {
            for (c in "abracadabra") chars[c] = "x"
            sink += chars.firstValue().length + (chars['b']?.length ?: 0)
            chars.clear()
        }
    }

    @Test
    fun forOverTreeMap() {
        val map = IntLongTreeMap()
        for (i in 0 until 7) map[i * i] = i.toLong()
        assertReachesZeroAllocation("for in tree map") { for ((k, v) in map) sink += k + v.toInt() }
    }

    @Test
    fun hashMapWithinCapacity() {
        val ints = IntIntHashMap(100)
        assertReachesZeroAllocation("int int hash map") {
            for (i in 0 until 100) ints[i * 7919] = i
            for (i in 0 until 100) sink += ints[i * 7919] + ints.addTo(i, 1)
            for (i in 0 until 100) ints[i]++
            ints.forEach { k, v -> sink += k + v }
            for (i in 0 until 50) ints.remove(i * 7919)
            sink += ints.getOrPut(-1) { 3 } + ints.merge(-1, 1) { a, b -> a + b } + ints.update(-2) { it + 1 }
            ints.clear()
        }
        val longs = LongDoubleHashMap(100)
        assertReachesZeroAllocation("long double hash map") {
            for (i in 0 until 100) longs[i * 7919L] = i * 0.5
            for (i in 0 until 100) if (longs.removeOrDefault(i * 7919L, -1.0) >= 0.0) sink++
        }
        val chars = CharLongHashMap(26)
        assertReachesZeroAllocation("char long hash map") {
            for (c in "abracadabra") chars.addTo(c, 1L)
            chars.forEachValue { sink += it }
            chars.clear()
        }
        val objects = ObjIntHashMap<String>(10)
        val words = arrayOf("a", "b", "c", "a")
        assertReachesZeroAllocation("obj int hash map") {
            for (w in words) objects.addTo(w, 1)
            sink += objects["a"]
            objects.clear()
        }
        val values = IntObjHashMap<String>(10)
        assertReachesZeroAllocation("int obj hash map") {
            for (i in 0 until 4) values[i] = words[i]
            sink += values[1]!!.length + values.getOrDefault(9, "").length
            values.clear()
        }
    }

    @Test
    fun forOverHashMap() {
        val map = IntLongHashMap()
        for (i in 0 until 10) map[i * 3] = i.toLong()
        assertReachesZeroAllocation("for in hash map") { for ((k, v) in map) sink += k + v }
    }

    @Test
    fun heapEqualsDoesNotCopyTheReservedCapacity() {
        val a = IntIntMinHeap()
        val b = IntIntMinHeap()
        a.ensureCapacity(1_000_000)
        b.ensureCapacity(1_000_000)
        a.add(1, 1)
        b.add(2, 2)
        val used = allocated { assertTrue(a != b) }
        assertTrue(used < 100_000, "equals allocated $used bytes for two pairs")
    }

    @Test
    fun forUntil() = assertReachesZeroAllocation("for until") {
        for (i in 0 until list.size) sink += list[i]
    }

    @Test
    fun forOverList() = assertReachesZeroAllocation("for in list") {
        for (x in list) sink += x
    }

    @Test
    fun forOverIndices() = assertReachesZeroAllocation("for in indices") {
        for (i in list.indices) sink += list[i]
    }

    private val longs = LongList(1000).also { l -> repeat(1000) { l.add(it.toLong()) } }
    private val doubles = DoubleList(1000).also { l -> repeat(1000) { l.add(it.toDouble()) } }
    private val chars = CharList(1000).also { l -> repeat(1000) { l.add('a' + it % 26) } }

    /** The hot paths from docs/PLAN.md section 7.3, for the types other than Int. */
    @Test
    fun getAndSetOfOtherTypes() {
        assertReachesZeroAllocation("long get and set") { longs[(sink++).toInt() and 511] = longs[1] }
        assertReachesZeroAllocation("double get and set") { doubles[(sink++).toInt() and 511] = doubles[1] }
        assertReachesZeroAllocation("char get and set") { chars[(sink++).toInt() and 511] = chars[1] }
    }

    @Test
    fun addWithinCapacityOfOtherTypes() {
        val longTarget = LongList(100)
        val doubleTarget = DoubleList(100)
        val charTarget = CharList(100)
        assertReachesZeroAllocation("long add") {
            longTarget.clear()
            repeat(100) { longTarget.add(it.toLong()) }
        }
        assertReachesZeroAllocation("double add") {
            doubleTarget.clear()
            repeat(100) { doubleTarget.add(it.toDouble()) }
        }
        assertReachesZeroAllocation("char add") {
            charTarget.clear()
            repeat(100) { charTarget.add('a') }
        }
    }

    @Test
    fun containsOfOtherTypes() {
        assertReachesZeroAllocation("long contains") { if (5L in longs) sink++ }
        assertReachesZeroAllocation("double contains") { if (5.0 in doubles) sink++ }
        assertReachesZeroAllocation("char contains") { if ('c' in chars) sink++ }
    }

    @Test
    fun forUntilOfOtherTypes() {
        assertReachesZeroAllocation("long for until") { for (i in 0 until longs.size) sink += longs[i] }
        assertReachesZeroAllocation("double for until") { for (i in 0 until doubles.size) sink += doubles[i].toLong() }
        assertReachesZeroAllocation("char for until") { for (i in 0 until chars.size) sink += chars[i].code }
    }

    @Test
    fun forOverIndicesOfOtherTypes() {
        assertReachesZeroAllocation("long for in indices") { for (i in longs.indices) sink += longs[i] }
        assertReachesZeroAllocation("double for in indices") { for (i in doubles.indices) sink += doubles[i].toLong() }
        assertReachesZeroAllocation("char for in indices") { for (i in chars.indices) sink += chars[i].code }
    }

    @Test
    fun forOverOtherTypes() {
        assertReachesZeroAllocation("for in long list") { for (x in longs) sink += x }
        assertReachesZeroAllocation("for in double list") { for (x in doubles) sink += x.toLong() }
        assertReachesZeroAllocation("for in char list") { for (x in chars) sink += x.code }
    }

    @Test
    fun forEachOfOtherTypes() {
        assertReachesZeroAllocation("long forEach") { longs.forEach { sink += it } }
        assertReachesZeroAllocation("double forEach") { doubles.forEach { sink += it.toLong() } }
        assertReachesZeroAllocation("char forEach") { chars.forEach { sink += it.code } }
    }

    @Test
    fun aggregatesOfOtherTypes() {
        assertReachesZeroAllocation("long aggregates") { sink += longs.sum() + longs.min() + longs.lowerBound(3L) }
        assertReachesZeroAllocation("double aggregates") { sink += (doubles.sum() + doubles.min()).toLong() + doubles.lowerBound(3.0) }
        assertReachesZeroAllocation("char aggregates") { sink += chars.min().code + chars.lowerBound('c') }
    }

    @Test
    fun fixedBitSetInPlace() {
        val a = FixedBitSet(1000).also { b -> for (i in 0 until 100) b.set(i * 7) }
        val b = a shl 3
        assertReachesZeroAllocation("bit set elements") {
            val i = (sink++).toInt() and 511
            a[i] = !a[i]
            a.flip(i)
            if (i in a) sink++
        }
        assertReachesZeroAllocation("bit set searches") { sink += a.nextSetBit(3) + a.nextClearBit(3) + a.prevSetBit(900) + a.prevClearBit(900) }
        assertReachesZeroAllocation("bit set assignments") {
            a.orShiftLeft(65)
            a.shlAssign(3)
            a.shrAssign(70)
            a.xorAssign(b)
            a.andAssign(b)
            a.orAssign(b)
            a.invAssign()
            a.flipRange(5, 900)
            sink += a.cardinality()
        }
    }

    @Test
    fun fixedBitSetLoops() {
        val bits = FixedBitSet(1000).also { b -> for (i in 0 until 100) b.set(i * 7) }
        assertReachesZeroAllocation("bit set forEachSetBit") { bits.forEachSetBit { sink += it } }
        assertReachesZeroAllocation("for in bit set") { for (i in bits) sink += i }
    }

    @Test
    fun fastSet() {
        val set = FastSet(5000).also { s -> for (i in 0 until 700) s.add(i * 7) }
        assertReachesZeroAllocation("fast set updates") {
            val i = (sink++).toInt() and 4095
            if (!set.add(i)) set.remove(i)
            set += i
            set -= i
            set.add(set.pollFirst() xor 1)
            set.add(set.pollLast() xor 1)
        }
        set.add(2500)
        assertReachesZeroAllocation("fast set searches") {
            sink += set.first() + set.last() + set.floor(2600) + set.ceiling(2400) + set.lower(2600) + set.higher(2400)
            sink += set.floorOrDefault(-1, -1) + set.higherOrElse(5000) { 1 }
        }
        assertReachesZeroAllocation("fast set forEach") {
            set.forEach { sink += it }
            set.forEachDescending { sink += it }
            set.forEachInRange(100, 4000) { sink += it }
        }
        assertReachesZeroAllocation("for in fast set") { for (i in set) sink += i }
    }

    @Test
    fun csrGraphs() {
        val plain = undirectedGraph(100) { for (i in 0 until 300) addEdge(i % 100, i * 7 % 100) }
        val weighted = directedLongGraph(100) { for (i in 0 until 300) addEdge(i % 100, i * 7 % 100, i.toLong()) }
        assertReachesZeroAllocation("graph neighbors") {
            val v = (sink++).toInt() and 63
            plain.forEachNeighbor(v) { sink += it }
            plain.forEachEdge(v) { to, id -> sink += to + id }
            weighted.forEachNeighbor(v) { to, weight -> sink += to + weight }
            weighted.forEachEdge(v) { to, weight, id -> sink += to + weight + id }
        }
        assertReachesZeroAllocation("graph positions") {
            val v = (sink++).toInt() and 63
            for (i in weighted.start(v) until weighted.end(v)) sink += weighted.to(i) + weighted.weight(i) + weighted.edgeId(i)
            sink += plain.degree(v)
        }
    }

    @Test
    fun intPairs() {
        val set = LongHashSet()
        for (i in 0 until 64) for (j in 0 until 8) set.add(IntPair(i, j).packed)
        assertReachesZeroAllocation("int pairs") {
            val i = (sink++).toInt() and 63
            val p = IntPair(i, 3)
            val (a, b) = p
            if (p.packed in set && p < IntPair(i, 4) && p != IntPair(4, i)) sink += a + b
            set.forEach { sink += IntPair(it).second }
        }
    }

    private companion object {
        const val CALLS_PER_ATTEMPT = 2000
    }
}
