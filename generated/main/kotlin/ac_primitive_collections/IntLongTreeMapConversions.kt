// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeTreeMapConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard map, in ascending order of the keys. The entries box. */
@BoxingApi
fun  IntLongTreeMap.toMap(): Map<Int, Long> = toMutableMap()

/** Copies into a standard mutable map, in ascending order of the keys. The entries box. */
@BoxingApi
fun  IntLongTreeMap.toMutableMap(): MutableMap<Int, Long> {
    val result = LinkedHashMap<Int, Long>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  Map<Int, Long>.toIntLongTreeMap(): IntLongTreeMap {
    val result = IntLongTreeMap(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  IntLongTreeMap.putAll(from: Map<Int, Long>) {
    for ((key, value) in from) set(key, value)
}
