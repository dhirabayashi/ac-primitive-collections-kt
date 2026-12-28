// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `merge` treats `null` as a value like any other. `MutableMap.merge` would put the value without calling the lambda
 * for an old `null`, and remove the key for a `null` result.
 *
 * Not in the templates, which test Obj values as `Int`: a lambda that gets `null` as an `Int` fails to unbox it.
 */
class NullValueMergeTest {
    @Test
    fun hashMap() {
        val map = IntObjHashMap<String?>()
        map[1] = null
        assertEquals("null+a", map.merge(1, "a") { old, value -> "$old+$value" })
        assertEquals("null+a", map[1])
        assertEquals(null, map.merge(1, "b") { _, _ -> null })
        assertTrue(1 in map)
        assertEquals(null, map[1])
    }

    @Test
    fun treeMap() {
        val map = IntObjTreeMap<String?>()
        map[1] = null
        assertEquals("null+a", map.merge(1, "a") { old, value -> "$old+$value" })
        assertEquals("null+a", map[1])
        assertEquals(null, map.merge(1, "b") { _, _ -> null })
        assertTrue(1 in map)
        assertEquals(null, map[1])
    }
}
