// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class HashSupportTest {
    @Test
    fun tablesAreTheSmallestThatHoldTheElements() {
        for (n in 0L..1000L) {
            val size = hashTableSize(n)
            assertEquals(1, Integer.bitCount(size))
            assertTrue(size >= 2)
            assertTrue(maxHashElements(size) >= n)
            assertTrue(size == 2 || maxHashElements(size / 2) < n)
            assertTrue(maxHashElements(size) < size)
        }
    }

    @Test
    fun limits() {
        val most = maxHashElements(MAX_RING_CAPACITY)
        assertTrue(most > 0)
        assertEquals(MAX_RING_CAPACITY, hashTableSize(most.toLong()))
        assertFailsWith<IllegalStateException> { hashTableSize(most + 1L) }
        assertEquals(0, checkHashInitialCapacity(0))
        assertEquals(most, checkHashInitialCapacity(most))
        assertFailsWith<IllegalArgumentException> { checkHashInitialCapacity(-1) }
        assertFailsWith<IllegalArgumentException> { checkHashInitialCapacity(most + 1) }
    }

    @Test
    fun saltsDiffer() = assertNotEquals(nextHashSalt(), nextHashSalt())

    /** Flipping any one bit of the key or the salt should change about half of the slot's bits. */
    @Test
    fun everyBitReachesTheSlot() {
        val mask = (1 shl 16) - 1
        val random = kotlin.random.Random(1)
        for (bit in 0 until 64) {
            var changedByKey = 0
            var changedBySalt = 0
            repeat(1000) {
                val key = random.nextLong()
                val salt = random.nextLong()
                val slot = hashSlot(key, salt, mask)
                assertTrue(slot in 0..mask)
                changedByKey += Integer.bitCount(slot xor hashSlot(key xor (1L shl bit), salt, mask))
                changedBySalt += Integer.bitCount(slot xor hashSlot(key, salt xor (1L shl bit), mask))
            }
            assertTrue(changedByKey in 6_000..10_000, "key bit $bit: $changedByKey")
            assertTrue(changedBySalt in 6_000..10_000, "salt bit $bit: $changedBySalt")
        }
    }
}
