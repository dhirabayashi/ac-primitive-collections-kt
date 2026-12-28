// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeTreeMultisetConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard list, in ascending order with every copy. The elements box. */
@BoxingApi
fun DoubleTreeMultiset.toList(): List<Double> = toMutableList()

/** Copies into a standard mutable list, in ascending order with every copy. The elements box. */
@BoxingApi
fun DoubleTreeMultiset.toMutableList(): MutableList<Double> {
    val result = ArrayList<Double>(size)
    forEach { result.add(it) }
    return result
}

/** Copies from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun Iterable<Double>.toDoubleTreeMultiset(): DoubleTreeMultiset {
    val result = DoubleTreeMultiset()
    result.addAll(this)
    return result
}

/** Adds from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun DoubleTreeMultiset.addAll(values: Iterable<Double>) {
    for (value in values) add(value)
}

fun DoubleArray.toDoubleTreeMultiset(): DoubleTreeMultiset {
    val result = DoubleTreeMultiset(size)
    result.addAll(this)
    return result
}

