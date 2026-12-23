// SPDX-License-Identifier: CC0-1.0
package codegen

private const val OBJ = "Obj"

/** How one element type fills in the template tokens, macros, and flags. */
data class TypeSpec(
    val name: String,
    val zero: String,
    val flags: Set<String>,
    /** Macro bodies. `$0`, `$1` stand for the macro's arguments. */
    val macros: Map<String, String>,
    /** What replaces `KType`. It differs from [name] only when a test fills a generic key with a concrete type. */
    val tokenName: String = name,
    /** Whole words that do not simply become [tokenName]. They apply before [tokenName] replaces every remaining `KType`. */
    val words: Map<String, String> = mapOf("KStored" to name),
    /** In test templates, the type argument of a class with a generic key. See [ValueSpec.testClassTypeArgument]. */
    val testClassTypeArgument: String? = null,
) {
    val isGeneric: Boolean get() = name == OBJ
}

private fun primitiveKey(name: String, zero: String, flags: Set<String>, macros: Map<String, String>) =
    TypeSpec(name, zero, flags, macros + mapOf("K_NEW_ARRAY" to "${name}Array(\$0)", "K_CAST" to "\$0"))

private fun numericSum(sumType: String, sumZero: String, toSum: String) = mapOf(
    "K_SUM_TYPE" to sumType,
    "K_SUM_ARRAY" to "${sumType}Array",
    "K_NEW_SUM_ARRAY" to "${sumType}Array(\$0)",
    "K_SUM_ZERO" to sumZero,
    "K_TO_SUM" to toSum,
)

/** All the bits that tell two keys apart, for hashing. `hashCode` of a Long folds them, so `(i, i)` packed into one would always collide. */
private fun hashBits(toLong: String) = mapOf("K_HASH_BITS" to toLong)

/** Only test templates use these: [toInt] converts an element, and [random] makes any element from a `Random`. */
private fun testMacros(toInt: String, random: String) = mapOf("K_TO_INT" to toInt, "K_RANDOM" to random)

private val comparableOperators = mapOf(
    "K_EQ" to "(\$0 == \$1)",
    "K_LT" to "(\$0 < \$1)",
    "K_HASH" to "\$0.hashCode()",
)

// IEEE operators disagree with Arrays.sort on NaN and -0.0, so Double uses the total order.
private val totalOrderOperators = mapOf(
    "K_EQ" to "(\$0.compareTo(\$1) == 0)",
    "K_LT" to "(\$0.compareTo(\$1) < 0)",
    "K_HASH" to "\$0.hashCode()",
)

/** A key held as a reference. It has no order, so `K_LT` and `K_BEFORE` are errors, and only pair templates take it. */
private val objKey = TypeSpec(
    OBJ,
    "null",
    setOf("K_OBJ"),
    mapOf(
        "K_EQ" to "(\$0 == \$1)",
        "K_HASH" to "\$0.hashCode()",
        // A table holds only keys other than null, which has a slot of its own, so the hash skips the null check.
        "K_HASH_BITS" to "\$0!!.hashCode().toLong()",
        "K_NEW_ARRAY" to "arrayOfNulls<Any?>(\$0)",
        "K_CAST" to "(\$0 as K)",
        "K_NULL" to "null",
    ),
    // Inside a longer name, such as `toKTypeList`, the type is still called Obj.
    words = mapOf("KTypeArray" to "Array<Any?>", "KStored" to "Any?", "KType" to "K"),
)

/** Every key type that docs/PLAN.md section 5.1 plans for. [Codegen.GENERATED_TYPES] and [Codegen.PAIRS] select the active ones. */
val TYPE_SPECS: Map<String, TypeSpec> = listOf(
    primitiveKey(
        "Int", "0", setOf("K_NUMERIC", "K_INTEGRAL", "K_HAS_RANGE", "K_INT"),
        comparableOperators + numericSum("Long", "0L", "\$0.toLong()") + ("K_ARGSORT" to "\$0.argsortBy { it }") + testMacros("\$0", "\$0.nextInt()") + hashBits("\$0.toLong()"),
    ),
    primitiveKey(
        "Long", "0L", setOf("K_NUMERIC", "K_INTEGRAL", "K_HAS_RANGE"),
        comparableOperators + numericSum("Long", "0L", "\$0") + ("K_ARGSORT" to "\$0.argsortByLong { it }") + testMacros("\$0.toInt()", "\$0.nextLong()") + hashBits("\$0"),
    ),
    primitiveKey(
        "Double", "0.0", setOf("K_NUMERIC", "K_FLOATING"),
        totalOrderOperators + numericSum("Double", "0.0", "\$0") + ("K_ARGSORT" to "\$0.argsortByDouble { it }") + testMacros("\$0.toInt()", "Double.fromBits(\$0.nextLong())") + hashBits("\$0.toBits()"),
    ),
    primitiveKey("Char", "'\\u0000'", setOf("K_HAS_RANGE"), comparableOperators + ("K_ARGSORT" to "\$0.argsortBy { it.code }") + testMacros("\$0.code", "\$0.nextInt().toChar()") + hashBits("\$0.code.toLong()")),
    objKey,
).associateBy { it.name }

/**
 * The same, for test templates: an Obj key is tested with `K = Int?` so that the test bodies stay shared. Elements
 * are still written as `Int`, and `K_ZERO` becomes `null`, which takes the path of the key that the table cannot hold.
 */
val TEST_TYPE_SPECS: Map<String, TypeSpec> = TYPE_SPECS + (
    OBJ to objKey.copy(
        macros = objKey.macros + testMacros("\$0", "\$0.nextInt()"),
        words = emptyMap(),
        tokenName = "Int",
        testClassTypeArgument = "<Int?>",
    )
)

/** How the value side of a pair template fills in. [tokens] apply in order. */
data class ValueSpec(
    val name: String,
    val flags: Set<String>,
    val macros: Map<String, String>,
    val tokens: List<Pair<String, String>>,
    /** In test templates, a generic class needs a type argument wherever it is named, except in the test's own name. */
    val testClassTypeArgument: String? = null,
) {
    val isGeneric: Boolean get() = name == OBJ
}

// Zero and equality come from the key side, so that Double values follow the same total order as Double keys.
private fun primitiveValue(name: String, flags: Set<String> = emptySet()) = ValueSpec(
    name,
    flags,
    mapOf(
        "V_NEW_ARRAY" to "${name}Array(\$0)",
        "V_CAST" to "\$0",
        "V_ZERO" to TYPE_SPECS.getValue(name).zero,
        "V_EQ" to TYPE_SPECS.getValue(name).macros.getValue("K_EQ"),
    ),
    listOf("VTypeArray" to "${name}Array", "VStored" to name, "VTypeOrNull" to name, "VType" to name),
)

private val objValue = ValueSpec(
    OBJ,
    setOf("V_OBJ"),
    mapOf("V_NEW_ARRAY" to "arrayOfNulls<Any?>(\$0)", "V_CAST" to "(\$0 as V)", "V_NULL" to "null", "V_ZERO" to "null", "V_EQ" to "(\$0 == \$1)"),
    listOf("VTypeArray" to "Array<Any?>", "VStored" to "Any?", "VTypeOrNull" to "V?", "VType" to "V"),
)

/** The target type of a conversion template. */
fun conversionTarget(typeName: String): ValueSpec = primitiveValue(typeName)

/** Every value type that docs/PLAN.md section 5.1 plans for. [Codegen.PAIRS] selects the active ones. */
val VALUE_SPECS: Map<String, ValueSpec> = listOf(primitiveValue("Int"), primitiveValue("Long"), primitiveValue("Double", setOf("V_FLOATING")), objValue).associateBy { it.name }

/** The same, for test templates: an Obj value is tested with `V = Int` so that the test bodies stay shared. */
val TEST_VALUE_SPECS: Map<String, ValueSpec> = VALUE_SPECS + (
    OBJ to objValue.copy(
        tokens = listOf("VTypeOrNull" to "Int?", "VType" to "Int"),
        testClassTypeArgument = "<Int>",
    )
)

/** Flags that come from the generator's choices rather than from a key type. */
const val MAX_HEAP_FLAG = "K_MAX_HEAP"

val KNOWN_FLAGS: Set<String> = TYPE_SPECS.values.flatMapTo(sortedSetOf()) { it.flags } +
    VALUE_SPECS.values.flatMap { it.flags } + MAX_HEAP_FLAG
