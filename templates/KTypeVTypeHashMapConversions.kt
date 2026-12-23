// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

/** Copies into a standard map, in no particular order. The entries box. */
@BoxingApi
fun /*<K, V>*/ KTypeVTypeHashMap/*<K, V>*/.toMap(): Map<KType, VType> = toMutableMap()

/** Copies into a standard mutable map, in no particular order. The entries box. */
@BoxingApi
fun /*<K, V>*/ KTypeVTypeHashMap/*<K, V>*/.toMutableMap(): MutableMap<KType, VType> {
    val result = HashMap<KType, VType>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun /*<K, V>*/ Map<KType, VType>.toKTypeVTypeHashMap(): KTypeVTypeHashMap/*<K, V>*/ {
    val result = KTypeVTypeHashMap/*<K, V>*/(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun /*<K, V>*/ KTypeVTypeHashMap/*<K, V>*/.putAll(from: Map<KType, VType>) {
    for ((key, value) in from) set(key, value)
}
