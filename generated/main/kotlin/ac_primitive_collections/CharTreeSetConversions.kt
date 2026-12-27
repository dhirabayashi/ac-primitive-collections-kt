// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeTreeSetConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard set, in ascending order. The elements box. */
@BoxingApi
fun CharTreeSet.toSet(): Set<Char> = toMutableSet()

/** Copies into a standard mutable set, in ascending order. The elements box. */
@BoxingApi
fun CharTreeSet.toMutableSet(): MutableSet<Char> {
    val result = LinkedHashSet<Char>()
    forEach { result.add(it) }
    return result
}

/** Copies from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun Iterable<Char>.toCharTreeSet(): CharTreeSet {
    val result = CharTreeSet()
    result.addAll(this)
    return result
}

/** Adds from a standard collection. Reading the elements unboxes them. Returns whether the set changed. */
@BoxingApi
fun CharTreeSet.addAll(values: Iterable<Char>): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}

fun CharArray.toCharTreeSet(): CharTreeSet {
    val result = CharTreeSet(size)
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun CharProgression.toCharTreeSet(): CharTreeSet {
    val result = CharTreeSet()
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun CharTreeSet.addAll(values: CharProgression): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}
