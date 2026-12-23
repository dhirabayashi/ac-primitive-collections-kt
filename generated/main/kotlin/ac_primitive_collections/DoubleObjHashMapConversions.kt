// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeHashMapConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard map, in no particular order. The entries box. */
@BoxingApi
fun <V> DoubleObjHashMap<V>.toMap(): Map<Double, V> = toMutableMap()

/** Copies into a standard mutable map, in no particular order. The entries box. */
@BoxingApi
fun <V> DoubleObjHashMap<V>.toMutableMap(): MutableMap<Double, V> {
    val result = HashMap<Double, V>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun <V> Map<Double, V>.toDoubleObjHashMap(): DoubleObjHashMap<V> {
    val result = DoubleObjHashMap<V>(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun <V> DoubleObjHashMap<V>.putAll(from: Map<Double, V>) {
    for ((key, value) in from) set(key, value)
}
