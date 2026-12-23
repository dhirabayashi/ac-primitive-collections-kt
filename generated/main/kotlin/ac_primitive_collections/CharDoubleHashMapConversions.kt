// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeHashMapConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard map, in no particular order. The entries box. */
@BoxingApi
fun  CharDoubleHashMap.toMap(): Map<Char, Double> = toMutableMap()

/** Copies into a standard mutable map, in no particular order. The entries box. */
@BoxingApi
fun  CharDoubleHashMap.toMutableMap(): MutableMap<Char, Double> {
    val result = HashMap<Char, Double>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  Map<Char, Double>.toCharDoubleHashMap(): CharDoubleHashMap {
    val result = CharDoubleHashMap(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  CharDoubleHashMap.putAll(from: Map<Char, Double>) {
    for ((key, value) in from) set(key, value)
}
