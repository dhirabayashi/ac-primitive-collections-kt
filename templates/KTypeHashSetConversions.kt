// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

/** Copies into a standard set, in no particular order. The elements box. */
@BoxingApi
fun KTypeHashSet.toSet(): Set<KType> = toMutableSet()

/** Copies into a standard mutable set, in no particular order. The elements box. */
@BoxingApi
fun KTypeHashSet.toMutableSet(): MutableSet<KType> {
    val result = HashSet<KType>()
    forEach { result.add(it) }
    return result
}

/** Copies from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun Iterable<KType>.toKTypeHashSet(): KTypeHashSet {
    val result = KTypeHashSet()
    result.addAll(this)
    return result
}

/** Adds from a standard collection. Reading the elements unboxes them. Returns whether the set changed. */
@BoxingApi
fun KTypeHashSet.addAll(values: Iterable<KType>): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}

fun KTypeArray.toKTypeHashSet(): KTypeHashSet {
    val result = KTypeHashSet(size)
    result.addAll(this)
    return result
}

//#if K_HAS_RANGE
/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun KTypeProgression.toKTypeHashSet(): KTypeHashSet {
    val result = KTypeHashSet()
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun KTypeHashSet.addAll(values: KTypeProgression): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}
//#endif
