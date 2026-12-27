// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TreeSupportTest {
    @Test
    fun capacities() {
        assertEquals(DEFAULT_CAPACITY, treeCapacity(1, 2))
        assertEquals(150, treeCapacity(100, 101))
        assertEquals(1000, treeCapacity(100, 1000))
        assertEquals(MAX_TREE_ARRAY, treeCapacity(MAX_TREE_ARRAY - 1, MAX_TREE_ARRAY.toLong()))
        assertFailsWith<IllegalStateException> { treeCapacity(100, MAX_TREE_ARRAY + 1L) }
        // The array of children is twice as long and must still be allowed.
        assertTrue(2L * MAX_TREE_ARRAY <= MAX_ARRAY_SIZE)
        assertEquals(0, checkTreeInitialCapacity(0))
        assertEquals(MAX_TREE_ARRAY - 1, checkTreeInitialCapacity(MAX_TREE_ARRAY - 1))
        assertFailsWith<IllegalArgumentException> { checkTreeInitialCapacity(-1) }
        assertFailsWith<IllegalArgumentException> { checkTreeInitialCapacity(MAX_TREE_ARRAY) }
    }

    /** Builds the lightest tree of each height: one side weighs as little as the balance allows for the other. */
    @Test
    fun stacksHoldTheHighestTree() {
        // The weight of the lightest tree of a height. The heavy child has the height left, and the other a third of its weight.
        var weight = 2L
        var height = 1
        while (weight <= MAX_TREE_ARRAY) {
            assertTrue(height + 1 <= treeStackSize(weight.toInt()), "height $height at weight $weight")
            weight += maxOf(1L, (weight + 2) / 3)
            height++
        }
        assertTrue(height > 60)
        assertEquals(4, treeStackSize(1))
        assertEquals(13, treeStackSize(9))
    }
}
