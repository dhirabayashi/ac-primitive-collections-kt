// SPDX-License-Identifier: CC0-1.0
package ac_primitive_collections

/** Copies into a standard list, in ascending order with every copy. The elements box. */
@BoxingApi
fun KTypeTreeMultiset.toList(): List<KType> = toMutableList()

/** Copies into a standard mutable list, in ascending order with every copy. The elements box. */
@BoxingApi
fun KTypeTreeMultiset.toMutableList(): MutableList<KType> {
    val result = ArrayList<KType>(size)
    forEach { result.add(it) }
    return result
}

/** Copies from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun Iterable<KType>.toKTypeTreeMultiset(): KTypeTreeMultiset {
    val result = KTypeTreeMultiset()
    result.addAll(this)
    return result
}

/** Adds from a standard collection. Reading the elements unboxes them. */
@BoxingApi
fun KTypeTreeMultiset.addAll(values: Iterable<KType>) {
    for (value in values) add(value)
}

fun KTypeArray.toKTypeTreeMultiset(): KTypeTreeMultiset {
    val result = KTypeTreeMultiset(size)
    result.addAll(this)
    return result
}

//#if K_HAS_RANGE
/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun KTypeProgression.toKTypeTreeMultiset(): KTypeTreeMultiset {
    val result = KTypeTreeMultiset()
    result.addAll(this)
    return result
}

/** Takes a range, `step`, or `downTo`. Does not box, unlike the `Iterable` overload that this one takes precedence over. */
fun KTypeTreeMultiset.addAll(values: KTypeProgression) {
    for (value in values) add(value)
}
//#endif
