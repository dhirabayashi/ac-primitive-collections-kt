// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeTreeMultisetConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard list, in ascending order with every copy. The elements box. */
@BoxingApi
fun CharTreeMultiset.toList(): List<Char> = toMutableList()

/** Copies into a standard mutable list, in ascending order with every copy. The elements box. */
@BoxingApi
fun CharTreeMultiset.toMutableList(): MutableList<Char> {
    val result = ArrayList<Char>(size)
    forEach { result.add(it) }
    return result
}

/** Copies from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun Iterable<Char>.toCharTreeMultiset(): CharTreeMultiset {
    val result = CharTreeMultiset()
    result.addAll(this)
    return result
}

/** Adds from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun CharTreeMultiset.addAll(values: Iterable<Char>) {
    for (value in values) add(value)
}

fun CharArray.toCharTreeMultiset(): CharTreeMultiset {
    val result = CharTreeMultiset(size)
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun CharProgression.toCharTreeMultiset(): CharTreeMultiset {
    val result = CharTreeMultiset()
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun CharTreeMultiset.addAll(values: CharProgression) {
    for (value in values) add(value)
}
