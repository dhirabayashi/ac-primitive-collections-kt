// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class IntPairTest {
    private val edges = intArrayOf(Int.MIN_VALUE, Int.MIN_VALUE + 1, -2, -1, 0, 1, 2, Int.MAX_VALUE - 1, Int.MAX_VALUE)

    private val referenceOrder = compareBy<Pair<Int, Int>>({ it.first }, { it.second })

    /** Checks everything that two pairs can show against `kotlin.Pair`. */
    private fun assertAgrees(a: Pair<Int, Int>, b: Pair<Int, Int>) {
        val x = IntPair(a.first, a.second)
        val y = IntPair(b.first, b.second)
        val expected = Integer.signum(referenceOrder.compare(a, b))
        assertEquals(expected, Integer.signum(x.compareTo(y)), "$a and $b")
        assertEquals(expected, Integer.signum(x.packed.compareTo(y.packed)), "$a and $b, packed")
        assertEquals(a == b, x == y, "$a and $b")
    }

    private fun assertHolds(first: Int, second: Int) {
        val p = IntPair(first, second)
        assertEquals(first, p.first)
        assertEquals(second, p.second)
        val (a, b) = IntPair(p.packed)
        assertEquals(first, a)
        assertEquals(second, b)
        assertEquals(Pair(first, second).toString(), p.toString())
    }

    @Test
    fun edgeValuesSurvivePackingAndKeepTheOrder() {
        for (a in edges) for (b in edges) {
            assertHolds(a, b)
            for (c in edges) for (d in edges) assertAgrees(Pair(a, b), Pair(c, d))
        }
    }

    @Test
    fun randomValuesSurvivePackingAndKeepTheOrder() {
        val seed = System.getProperty("seed")?.toLong() ?: 20261231L
        val random = Random(seed)
        repeat(10_000) {
            val a = Pair(random.nextInt(), random.nextInt())
            assertHolds(a.first, a.second)
            assertAgrees(a, Pair(random.nextInt(), random.nextInt()))
            assertAgrees(a, Pair(a.first, random.nextInt()))
        }
    }

    /** Submissions may store these numbers, so the layout is part of the API. */
    @Test
    fun theLayoutIsAsDocumented() {
        assertEquals(0L, IntPair(0, Int.MIN_VALUE).packed)
        assertEquals(0x80000000L, IntPair(0, 0).packed)
        assertEquals(0x1_80000002L, IntPair(1, 2).packed)
        assertEquals(-1L, IntPair(-1, Int.MAX_VALUE).packed)
        assertEquals("(0, ${Int.MIN_VALUE})", IntPair(0L).toString())
    }

    @Test
    fun boxedPairsAreEqualByValue() {
        val p: Any = IntPair(3, -4)
        assertEquals<Any>(IntPair(3, -4), p)
        assertEquals(15032385532L.hashCode(), p.hashCode())
        assertEquals(15032385532L.hashCode(), IntPair(3, -4).hashCode())
        assertNotEquals<Any>(IntPair(-4, 3), p)
        assertFalse(p.equals(IntPair(3, -4).packed))
        assertFalse(p.equals(null))
        assertEquals("(3, -4)", p.toString())
    }

    /** Kotlin reads the `Long` directly, so only Java and reflection call the getter. */
    @Test
    fun theGetterOfABoxedPairReturnsTheLong() {
        val p: Any = IntPair(3, -4)
        assertEquals<Any>(15032385532L, p.javaClass.getMethod("getPacked").invoke(p))
    }

    @Test
    fun packedPairsWorkInCollections() {
        val set = LongHashSet()
        for (i in -20..20) for (j in -20..20) assertTrue(set.add(IntPair(i, j).packed))
        assertEquals(41 * 41, set.size)
        assertTrue(IntPair(-20, 20).packed in set)
        assertFalse(IntPair(-20, 21).packed in set)
        val sorted = set.toLongArray()
        sorted.sort()
        val expected = (-20..20).flatMap { i -> (-20..20).map { j -> "($i, $j)" } }
        assertEquals(expected, sorted.map { IntPair(it).toString() })
    }
}
