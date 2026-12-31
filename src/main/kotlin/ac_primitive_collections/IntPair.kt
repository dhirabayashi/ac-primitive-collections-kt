// SPDX-License-Identifier: CC0-1.0
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/**
 * Two `Int`s in one `Long`, such as the row and the column of a cell. It takes no object of its own.
 *
 * Collections take [packed], and `IntPair(packed)` reads it back:
 *
 * ```
 * val seen = LongHashSet()
 * seen.add(IntPair(i, j).packed)
 * seen.forEach { val (i, j) = IntPair(it) }
 * ```
 *
 * The order of [packed] is that of the pairs, [first] before [second], so sorted arrays, trees and heaps of `Long`
 * work too. Every `Long` is a pair, but 0 is not `(0, 0)`: it is `(0, Int.MIN_VALUE)`.
 *
 * `List<IntPair>`, `IntPair?` and other generic uses box, as `List<Int>` does. So does `println(pair)`, but not
 * `println("$pair")`.
 */
@JvmInline
value class IntPair(
    /** The pair as a `Long`: [first] in the high half, and [second] with its sign bit flipped in the low half. */
    val packed: Long,
) {
    // Without the flip, a negative second would come after the others.
    constructor(first: Int, second: Int) : this((first.toLong() shl 32) or ((second xor Int.MIN_VALUE).toLong() and 0xFFFFFFFFL))

    val first: Int get() = (packed ushr 32).toInt()
    val second: Int get() = packed.toInt() xor Int.MIN_VALUE

    operator fun component1(): Int = first
    operator fun component2(): Int = second

    /** Compares [first], and then [second]. */
    // Not Comparable<IntPair>, which would box in every function that takes one.
    operator fun compareTo(other: IntPair): Int = packed.compareTo(other.packed)

    /** Returns `(first, second)`, as `Pair` does. */
    override fun toString(): String = "($first, $second)"
}
