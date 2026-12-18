// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeHashSetConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard set, in no particular order. The elements box. */
@BoxingApi
fun LongHashSet.toSet(): Set<Long> = toMutableSet()

/** Copies into a standard mutable set, in no particular order. The elements box. */
@BoxingApi
fun LongHashSet.toMutableSet(): MutableSet<Long> {
    val result = HashSet<Long>()
    forEach { result.add(it) }
    return result
}

/** Copies from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun Iterable<Long>.toLongHashSet(): LongHashSet {
    val result = LongHashSet()
    result.addAll(this)
    return result
}

/** Adds from a standard collection. Reading the elements unboxes them. Returns whether the set changed. */
@BoxingApi
fun LongHashSet.addAll(values: Iterable<Long>): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}

fun LongArray.toLongHashSet(): LongHashSet {
    val result = LongHashSet(size)
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun LongProgression.toLongHashSet(): LongHashSet {
    val result = LongHashSet()
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun LongHashSet.addAll(values: LongProgression): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}
