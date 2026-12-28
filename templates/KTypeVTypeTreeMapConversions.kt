// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

/** Copies into a standard map, in ascending order of the keys. The entries box. */
@BoxingApi
fun /*<K, V>*/ KTypeVTypeTreeMap/*<K, V>*/.toMap(): Map<KType, VType> = toMutableMap()

/** Copies into a standard mutable map, in ascending order of the keys. The entries box. */
@BoxingApi
fun /*<K, V>*/ KTypeVTypeTreeMap/*<K, V>*/.toMutableMap(): MutableMap<KType, VType> {
    val result = LinkedHashMap<KType, VType>()
    forEach { key, value -> result[key] = value }
    return result
}

/** Copies from a standard map. Reading the entries unboxes them. */
@BoxingApi
fun /*<K, V>*/ Map<KType, VType>.toKTypeVTypeTreeMap(): KTypeVTypeTreeMap/*<K, V>*/ {
    val result = KTypeVTypeTreeMap/*<K, V>*/(size)
    result.putAll(this)
    return result
}

/** Puts every entry of a standard map. Reading the entries unboxes them. */
@BoxingApi
fun /*<K, V>*/ KTypeVTypeTreeMap/*<K, V>*/.putAll(from: Map<KType, VType>) {
    for ((key, value) in from) set(key, value)
}
