// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeTreeMapConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard map, in ascending order of the keys. The entries box. */
@BoxingApi
fun  IntDoubleTreeMap.toMap(): Map<Int, Double> = toMutableMap()

/** Copies into a standard mutable map, in ascending order of the keys. The entries box. */
@BoxingApi
fun  IntDoubleTreeMap.toMutableMap(): MutableMap<Int, Double> {
    val result = LinkedHashMap<Int, Double>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  Map<Int, Double>.toIntDoubleTreeMap(): IntDoubleTreeMap {
    val result = IntDoubleTreeMap(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  IntDoubleTreeMap.putAll(from: Map<Int, Double>) {
    for ((key, value) in from) set(key, value)
}
