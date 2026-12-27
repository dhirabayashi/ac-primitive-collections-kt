// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeTreeSetConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard set, in ascending order. The elements box. */
@BoxingApi
fun LongTreeSet.toSet(): Set<Long> = toMutableSet()

/** Copies into a standard mutable set, in ascending order. The elements box. */
@BoxingApi
fun LongTreeSet.toMutableSet(): MutableSet<Long> {
    val result = LinkedHashSet<Long>()
    forEach { result.add(it) }
    return result
}

/** Copies from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun Iterable<Long>.toLongTreeSet(): LongTreeSet {
    val result = LongTreeSet()
    result.addAll(this)
    return result
}

/** Adds from a standard collection. Reading the elements unboxes them. Returns whether the set changed. */
@BoxingApi
fun LongTreeSet.addAll(values: Iterable<Long>): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}

fun LongArray.toLongTreeSet(): LongTreeSet {
    val result = LongTreeSet(size)
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun LongProgression.toLongTreeSet(): LongTreeSet {
    val result = LongTreeSet()
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun LongTreeSet.addAll(values: LongProgression): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}
