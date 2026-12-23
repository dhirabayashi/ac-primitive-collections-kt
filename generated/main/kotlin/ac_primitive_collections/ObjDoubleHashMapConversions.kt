// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeHashMapConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard map, in no particular order. The entries box. */
@BoxingApi
fun <K> ObjDoubleHashMap<K>.toMap(): Map<K, Double> = toMutableMap()

/** Copies into a standard mutable map, in no particular order. The entries box. */
@BoxingApi
fun <K> ObjDoubleHashMap<K>.toMutableMap(): MutableMap<K, Double> {
    val result = HashMap<K, Double>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun <K> Map<K, Double>.toObjDoubleHashMap(): ObjDoubleHashMap<K> {
    val result = ObjDoubleHashMap<K>(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun <K> ObjDoubleHashMap<K>.putAll(from: Map<K, Double>) {
    for ((key, value) in from) set(key, value)
}
