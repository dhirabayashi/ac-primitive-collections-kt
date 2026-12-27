// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

/** Copies into a standard set, in ascending order. The elements box. */
@BoxingApi
fun KTypeTreeSet.toSet(): Set<KType> = toMutableSet()

/** Copies into a standard mutable set, in ascending order. The elements box. */
@BoxingApi
fun KTypeTreeSet.toMutableSet(): MutableSet<KType> {
    val result = LinkedHashSet<KType>()
    forEach { result.add(it) }
    return result
}

/** Copies from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun Iterable<KType>.toKTypeTreeSet(): KTypeTreeSet {
    val result = KTypeTreeSet()
    result.addAll(this)
    return result
}

/** Adds from a standard collection. Reading the elements unboxes them. Returns whether the set changed. */
@BoxingApi
fun KTypeTreeSet.addAll(values: Iterable<KType>): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}

fun KTypeArray.toKTypeTreeSet(): KTypeTreeSet {
    val result = KTypeTreeSet(size)
    result.addAll(this)
    return result
}

//#if K_HAS_RANGE
/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun KTypeProgression.toKTypeTreeSet(): KTypeTreeSet {
    val result = KTypeTreeSet()
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun KTypeTreeSet.addAll(values: KTypeProgression): Boolean {
    val before = size
    for (value in values) add(value)
    return size != before
}
//#endif
