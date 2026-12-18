// SPDX-License-Identifier: CC0-1.0
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * A hash table grows when more than this many eighths of it would be in use.
 * Provisional until it is measured on the judge. See docs/PLAN.md, section 5.6. It must stay below 8,
 * because a search stops at an empty slot.
 */
private const val HASH_LOAD_EIGHTHS: Int = 4

private const val MIN_HASH_TABLE: Int = 2

/** How many elements a table of [tableSize] slots takes before it grows. */
internal fun maxHashElements(tableSize: Int): Int = (tableSize.toLong() * HASH_LOAD_EIGHTHS ushr 3).toInt()

/** Returns the smallest table, a power of two, that takes [elements] without growing. */
internal fun hashTableSize(elements: Long): Int {
    if (elements > maxHashElements(MAX_RING_CAPACITY)) throw IllegalStateException("Required capacity is too large: $elements")
    var size = MIN_HASH_TABLE
    while (maxHashElements(size) < elements) size = size shl 1
    return size
}

internal fun checkHashInitialCapacity(capacity: Int): Int {
    if (capacity < 0 || capacity > maxHashElements(MAX_RING_CAPACITY)) throw IllegalArgumentException("Invalid capacity: $capacity")
    return capacity
}

/**
 * Returns the slot where the search for a key starts. Mixes all 64 bits into the result, so that keys that differ
 * only in the high bits, or packed pairs such as `(i, i)`, do not pile up.
 */
internal fun hashSlot(bits: Long, salt: Long, mask: Int): Int {
    val h = (bits xor salt) * -0x61c8864680b583ebL
    return ((h xor (h ushr 32)) * -0xae502812aa7333L ushr 32).toInt() and mask
}

/**
 * Must start at 0, the JVM's default. Pasted code runs the user's top-level initializers first, and another value
 * would then be assigned after those sets took their salts, and hand out the same ones again.
 */
private var lastHashSalt: Long = 0L

/**
 * Returns a different salt for each table, the same ones on every run. Two tables with one salt order their
 * elements alike, and then copying one into a smaller one in iteration order crowds a part of it. With a load of
 * 3/4 that part overflows, and the copy takes nearly quadratic time.
 */
internal fun nextHashSalt(): Long {
    lastHashSalt += -0x61c8864680b583ebL
    return lastHashSalt
}
