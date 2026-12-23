// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeHashMapConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard map, in no particular order. The entries box. */
@BoxingApi
fun <V> LongObjHashMap<V>.toMap(): Map<Long, V> = toMutableMap()

/** Copies into a standard mutable map, in no particular order. The entries box. */
@BoxingApi
fun <V> LongObjHashMap<V>.toMutableMap(): MutableMap<Long, V> {
    val result = HashMap<Long, V>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun <V> Map<Long, V>.toLongObjHashMap(): LongObjHashMap<V> {
    val result = LongObjHashMap<V>(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun <V> LongObjHashMap<V>.putAll(from: Map<Long, V>) {
    for ((key, value) in from) set(key, value)
}
