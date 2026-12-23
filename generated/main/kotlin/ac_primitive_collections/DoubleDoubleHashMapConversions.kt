// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeHashMapConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard map, in no particular order. The entries box. */
@BoxingApi
fun  DoubleDoubleHashMap.toMap(): Map<Double, Double> = toMutableMap()

/** Copies into a standard mutable map, in no particular order. The entries box. */
@BoxingApi
fun  DoubleDoubleHashMap.toMutableMap(): MutableMap<Double, Double> {
    val result = HashMap<Double, Double>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  Map<Double, Double>.toDoubleDoubleHashMap(): DoubleDoubleHashMap {
    val result = DoubleDoubleHashMap(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  DoubleDoubleHashMap.putAll(from: Map<Double, Double>) {
    for ((key, value) in from) set(key, value)
}
