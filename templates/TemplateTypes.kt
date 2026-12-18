// SPDX-License-Identifier: CC0-1.0
// Makes the templates valid Kotlin for the IDE and the templateCheck compilation. Not generated.
@file:Suppress("NOTHING_TO_INLINE", "FunctionName")

package ac_primitive_collections

typealias KType = Int
typealias KTypeArray = IntArray
typealias KTypeProgression = IntProgression
typealias KStored = Int
typealias K_SUM_TYPE = Long
typealias K_SUM_ARRAY = LongArray
typealias VType = Int
typealias VTypeArray = IntArray
typealias VStored = Int
typealias VTypeOrNull = Int
typealias VTypeList = KTypeList

/** Stands for `kotlin.collections.IntIterator`, whose abstract method is `nextInt`, so that `nextKType` compiles here. */
abstract class KTypeIterator : Iterator<KType> {
    abstract fun nextKType(): KType

    final override fun next(): KType = nextKType()
}

const val K_ZERO: KType = 0
const val K_SUM_ZERO: K_SUM_TYPE = 0L
const val K_NULL: KStored = 0
const val V_NULL: VStored = 0
const val V_ZERO: VTypeOrNull = 0

inline fun K_EQ(a: KType, b: KType): Boolean = a == b
inline fun K_LT(a: KType, b: KType): Boolean = a < b
inline fun K_BEFORE(a: KType, b: KType): Boolean = a < b
inline fun K_NEW_SUM_ARRAY(size: Int): K_SUM_ARRAY = K_SUM_ARRAY(size)
inline fun K_NEW_ARRAY(size: Int): KTypeArray = KTypeArray(size)
inline fun K_CAST(x: KStored): KType = x
inline fun V_NEW_ARRAY(size: Int): VTypeArray = VTypeArray(size)
inline fun V_CAST(x: VStored): VType = x
inline fun V_EQ(a: VStored, b: VStored): Boolean = a == b
inline fun K_HASH(x: KType): Int = x.hashCode()
inline fun K_HASH_BITS(x: KType): Long = x.toLong()
inline fun K_TO_SUM(x: KType): K_SUM_TYPE = x.toLong()
fun K_ARGSORT(list: KTypeList): IntArray = list.argsortBy { it }
fun K_ARGSORT(array: KTypeArray): IntArray = array.argsortBy { it }
