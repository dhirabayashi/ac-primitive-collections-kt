// SPDX-License-Identifier: CC0-1.0
// Generated from templates/KTypeVTypeTreeMapConversions.kt. Do not edit; run ./gradlew generateSources.
// Created with generative AI. AtCoder's rules require the reference URL when you copy this
// into a contest submission: https://github.com/dhirabayashi/ac-primitive-collections-kt
package ac_primitive_collections

/** Copies into a standard map, in ascending order of the keys. The entries box. */
@BoxingApi
fun  CharLongTreeMap.toMap(): Map<Char, Long> = toMutableMap()

/** Copies into a standard mutable map, in ascending order of the keys. The entries box. */
@BoxingApi
fun  CharLongTreeMap.toMutableMap(): MutableMap<Char, Long> {
    val result = LinkedHashMap<Char, Long>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  Map<Char, Long>.toCharLongTreeMap(): CharLongTreeMap {
    val result = CharLongTreeMap(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun  CharLongTreeMap.putAll(from: Map<Char, Long>) {
    for ((key, value) in from) set(key, value)
}
