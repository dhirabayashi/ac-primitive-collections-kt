// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeTreeSetConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard set, in ascending order. The elements box. */
@BoxingApi
fun DoubleTreeSet.toSet(): Set<Double> = toMutableSet()

/** Copies into a standard mutable set, in ascending order. The elements box. */
@BoxingApi
fun DoubleTreeSet.toMutableSet(): MutableSet<Double> {
    val result = LinkedHashSet<Double>()
    forEach { result.add(it) }
    return result
}

/** Copies from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun Iterable<Double>.toDoubleTreeSet(): DoubleTreeSet {
    val result = DoubleTreeSet()
    result.addAll(this)
    return result
}

/** Adds from a standard collection. Reading the elements unboxes them. Returns whether the set changed. */
@BoxingApi
fun DoubleTreeSet.addAll(values: Iterable<Double>): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}

fun DoubleArray.toDoubleTreeSet(): DoubleTreeSet {
    val result = DoubleTreeSet(size)
    result.addAll(this)
    return result
}

