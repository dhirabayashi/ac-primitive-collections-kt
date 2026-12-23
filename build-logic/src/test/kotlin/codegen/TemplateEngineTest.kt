// SPDX-License-Identifier: CC0-1.0
package codegen

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TemplateEngineTest {
    private val int = TYPE_SPECS.getValue("Int")
    private val double = TYPE_SPECS.getValue("Double")

    @Test
    fun replacesTokensInsideLongerNames() {
        assertEquals(
            "class IntList { fun toIntArray(): IntArray = a }\nfun intListOf() = 0",
            TemplateEngine.expand("class KTypeList { fun toKTypeArray(): KTypeArray = a }\nfun ktypeListOf() = K_ZERO", int),
        )
    }

    @Test
    fun fillsKeyAndValueTypes() {
        assertEquals(
            "class LongIntMinHeap { val k: LongArray; val v: IntArray }",
            TemplateEngine.expand("class KTypeVTypeMinHeap { val k: KTypeArray; val v: VTypeArray }", TYPE_SPECS.getValue("Long"), VALUE_SPECS.getValue("Int")),
        )
    }

    @Test
    fun genericValuesGetTypeParametersAndAnErasedStore() {
        assertEquals(
            "class DoubleObjMinHeap<V>(val v: Array<Any?>, x: Any?) { fun f(): V = (v[0] as V); fun g(): DoubleObjMinHeap<V>; val n = arrayOfNulls<Any?>(1) }",
            TemplateEngine.expand(
                "class KTypeVTypeMinHeap/*<V>*/(val v: VTypeArray, x: VStored) { fun f(): VType = V_CAST(v[0]); fun g(): KTypeVTypeMinHeap/*<V>*/; val n = V_NEW_ARRAY(1) }",
                double,
                VALUE_SPECS.getValue("Obj"),
            ),
        )
    }

    @Test
    fun primitiveValuesDropTheCommentedTypeArguments() {
        assertEquals(
            "class IntLongMinHeap(x: Long) { val a = LongArray(1); fun f() = a[0]; fun g(o: Any?) = o is IntLongMinHeap }",
            TemplateEngine.expand(
                "class KTypeVTypeMinHeap/*<V>*/(x: VStored) { val a = V_NEW_ARRAY(1); fun f() = V_CAST(a[0]); fun g(o: Any?) = o is KTypeVTypeMinHeap/*<*>*/ }",
                int,
                VALUE_SPECS.getValue("Long"),
            ),
        )
    }

    @Test
    fun testTemplatesUseAConcreteTypeForGenericValues() {
        assertEquals(
            "class LongObjMinHeapTest { val h = LongObjMinHeap<Int>(); val v: Int = 1.toInt() }",
            TemplateEngine.expand(
                "class KTypeVTypeMinHeapTest { val h = KTypeVTypeMinHeap(); val v: VType = 1.toVType() }",
                TYPE_SPECS.getValue("Long"),
                TEST_VALUE_SPECS.getValue("Obj"),
            ),
        )
    }

    @Test
    fun testTemplatesOfAnyGenericCollectionGetTheTypeArgument() {
        assertEquals(
            "class LongObjHashMapTest { val h = LongObjHashMap<Int>(); val s = LongObjSomethingTestable<Int>() }",
            TemplateEngine.expand(
                "class KTypeVTypeHashMapTest { val h = KTypeVTypeHashMap(); val s = KTypeVTypeSomethingTestable() }",
                TYPE_SPECS.getValue("Long"),
                TEST_VALUE_SPECS.getValue("Obj"),
            ),
        )
    }

    @Test
    fun testTemplatesOfPrimitiveValuesGetNoTypeArgument() {
        assertEquals(
            "class LongIntHashMapTest { val h = LongIntHashMap() }",
            TemplateEngine.expand("class KTypeVTypeHashMapTest { val h = KTypeVTypeHashMap() }", TYPE_SPECS.getValue("Long"), TEST_VALUE_SPECS.getValue("Int")),
        )
    }

    @Test
    fun doubleValuesFillIn() {
        assertEquals(
            "class IntDoubleHashMap { val v: DoubleArray = DoubleArray(1); fun f(): Double = v[0] }",
            TemplateEngine.expand(
                "class KTypeVTypeHashMap/*<K, V>*/ { val v: VTypeArray = V_NEW_ARRAY(1); fun f(): VType = V_CAST(v[0]) }",
                int,
                VALUE_SPECS.getValue("Double"),
            ),
        )
    }

    private val keyTemplate = "class KTypeVTypeHashMap/*<K, V>*/(val k: KTypeArray, x: KStored) { fun f(): KType = K_CAST(k[0]); " +
        "fun toKTypeSet(o: Any?) = o is KTypeVTypeHashMap/*<*>*/ && K_EQ(k[0], x); val n = K_NEW_ARRAY(1); val h = K_HASH(x) }"

    @Test
    fun genericKeysGetTypeParametersAndAnErasedStore() {
        assertEquals(
            "class ObjLongHashMap<K>(val k: Array<Any?>, x: Any?) { fun f(): K = (k[0] as K); " +
                "fun toObjSet(o: Any?) = o is ObjLongHashMap<*> && (k[0] == x); val n = arrayOfNulls<Any?>(1); val h = x.hashCode() }",
            TemplateEngine.expand(keyTemplate, TYPE_SPECS.getValue("Obj"), VALUE_SPECS.getValue("Long")),
        )
    }

    @Test
    fun primitiveKeysUseTheSameTemplate() {
        assertEquals(
            "class IntObjHashMap<V>(val k: IntArray, x: Int) { fun f(): Int = k[0]; " +
                "fun toIntSet(o: Any?) = o is IntObjHashMap<*> && (k[0] == x); val n = IntArray(1); val h = x.hashCode() }",
            TemplateEngine.expand(keyTemplate, int, VALUE_SPECS.getValue("Obj")),
        )
    }

    @Test
    fun testTemplatesUseAConcreteTypeForGenericKeys() {
        assertEquals(
            "class ObjIntHashMapTest { val h = ObjIntHashMap<Int?>(); val k: Int = 1.toInt(); val a = IntArray(1); val r = random.nextInt() }",
            TemplateEngine.expand(
                "class KTypeVTypeHashMapTest { val h = KTypeVTypeHashMap(); val k: KType = 1.toKType(); val a = KTypeArray(1); val r = K_RANDOM(random) }",
                TEST_TYPE_SPECS.getValue("Obj"),
                TEST_VALUE_SPECS.getValue("Int"),
            ),
        )
    }

    @Test
    fun missingValuesAreZeroOrNull() {
        fun expand(value: ValueSpec) = TemplateEngine.expand("fun get(): VTypeOrNull = V_ZERO", int, value)
        assertEquals("fun get(): Int = 0", expand(VALUE_SPECS.getValue("Int")))
        assertEquals("fun get(): Long = 0L", expand(VALUE_SPECS.getValue("Long")))
        assertEquals("fun get(): Double = 0.0", expand(VALUE_SPECS.getValue("Double")))
        assertEquals("fun get(): V? = null", expand(VALUE_SPECS.getValue("Obj")))
        assertEquals("fun get(): Int? = null", expand(TEST_VALUE_SPECS.getValue("Obj")))
    }

    @Test
    fun valuesCompareByTheirOwnType() {
        fun expand(value: String) = TemplateEngine.expand("V_EQ(a, b)", int, VALUE_SPECS.getValue(value))
        assertEquals("(a == b)", expand("Int"))
        assertEquals("(a.compareTo(b) == 0)", expand("Double"))
        assertEquals("(a == b)", expand("Obj"))
    }

    @Test
    fun functionNamesKeepTheNameOfAGenericType() {
        fun expand(key: TypeSpec, value: ValueSpec) = TemplateEngine.expand("ktypeVTypeHashMapOf()", key, value)
        assertEquals("intObjHashMapOf()", expand(int, VALUE_SPECS.getValue("Obj")))
        assertEquals("objIntHashMapOf()", expand(TYPE_SPECS.getValue("Obj"), VALUE_SPECS.getValue("Int")))
        assertEquals("intObjHashMapOf()", expand(int, TEST_VALUE_SPECS.getValue("Obj")))
        assertEquals("objIntHashMapOf()", expand(TEST_TYPE_SPECS.getValue("Obj"), VALUE_SPECS.getValue("Int")))
    }

    @Test
    fun objKeyFlagSelectsItsBranch() {
        val template = "//#if K_OBJ\nerased\n//#else\nprimitive\n//#endif"
        assertEquals("erased", TemplateEngine.expand(template, TYPE_SPECS.getValue("Obj"), VALUE_SPECS.getValue("Int")))
        assertEquals("primitive", TemplateEngine.expand(template, int, VALUE_SPECS.getValue("Int")))
    }

    @Test
    fun rejectsWhatAGenericKeyCannotDo() {
        val obj = TYPE_SPECS.getValue("Obj")
        assertFailsWith<IllegalArgumentException> { TemplateEngine.expand("x", obj) }
        assertFailsWith<IllegalArgumentException> { TemplateEngine.expand("x", obj, VALUE_SPECS.getValue("Obj")) }
        assertFailsWith<IllegalStateException> { TemplateEngine.expand("K_LT(a, b)", obj, VALUE_SPECS.getValue("Int")) }
        assertFailsWith<IllegalStateException> { TemplateEngine.expand("K_BEFORE(a, b)", obj, VALUE_SPECS.getValue("Int")) }
        assertFailsWith<IllegalArgumentException> { TemplateEngine.expand("/*<T>*/", obj, VALUE_SPECS.getValue("Int")) }
    }

    @Test
    fun zeroIsAnOrdinaryMacroForEveryType() {
        assertEquals("0L", TemplateEngine.expand("K_ZERO", TYPE_SPECS.getValue("Long")))
        assertEquals("'\\u0000'", TemplateEngine.expand("K_ZERO", TYPE_SPECS.getValue("Char")))
    }

    @Test
    fun maxHeapsSwapTheOrderAndTheName() {
        assertEquals("class IntMaxHeap { val b = (y < x) }", TemplateEngine.expand("class KTypeMinHeap { val b = K_BEFORE(x, y) }", int, maxHeap = true))
        assertEquals("class IntMinHeap { val b = (x < y) }", TemplateEngine.expand("class KTypeMinHeap { val b = K_BEFORE(x, y) }", int))
        assertEquals("(y.compareTo(x) < 0)", TemplateEngine.expand("K_BEFORE(x, y)", double, maxHeap = true))
    }

    @Test
    fun maxHeapFlagSelectsItsBranch() {
        val template = "//#if K_MAX_HEAP\nlargest\n//#else\nsmallest\n//#endif"
        assertEquals("largest", TemplateEngine.expand(template, int, maxHeap = true))
        assertEquals("smallest", TemplateEngine.expand(template, int))
    }

    @Test
    fun objFlagSelectsItsBranch() {
        val template = "//#if V_OBJ\nerased\n//#else\nprimitive\n//#endif"
        assertEquals("erased", TemplateEngine.expand(template, int, VALUE_SPECS.getValue("Obj")))
        assertEquals("primitive", TemplateEngine.expand(template, int, VALUE_SPECS.getValue("Int")))
    }

    @Test
    fun usesTotalOrderOperatorsForFloatingTypes() {
        assertEquals("(a.compareTo(b) == 0)", TemplateEngine.expand("K_EQ(a, b)", double))
        assertEquals("(a.compareTo(b) < 0)", TemplateEngine.expand("K_LT(a, b)", double))
        assertEquals("(a == b)", TemplateEngine.expand("K_EQ(a, b)", int))
    }

    @Test
    fun expandsNestedMacroArguments() {
        assertEquals(
            "((f(x, y) == z) == w)",
            TemplateEngine.expand("K_EQ(K_EQ(f(x, y), z), w)", int),
        )
    }

    @Test
    fun keepsOnlyTheSelectedBranch() {
        val template = "a\n//#if K_FLOATING\nb\n//#else\nc\n//#endif\nd"
        assertEquals("a\nc\nd", TemplateEngine.expand(template, int))
        assertEquals("a\nb\nd", TemplateEngine.expand(template, double))
    }

    @Test
    fun handlesNestedConditionalsInInactiveBranches() {
        val template = "//#if K_FLOATING\n//#if K_NUMERIC\nb\n//#else\nc\n//#endif\n//#else\nd\n//#endif"
        assertEquals("d", TemplateEngine.expand(template, int))
        assertEquals("b", TemplateEngine.expand(template, double))
    }

    @Test
    fun rejectsMalformedTemplates() {
        assertFailsWith<IllegalArgumentException> { TemplateEngine.expand("//#if K_NOPE\n//#endif", int) }
        assertFailsWith<IllegalArgumentException> { TemplateEngine.expand("//#if K_NUMERIC\nx", int) }
        assertFailsWith<IllegalStateException> { TemplateEngine.expand("//#else", int) }
        assertFailsWith<IllegalArgumentException> { TemplateEngine.expand("//#endif", int) }
        assertFailsWith<IllegalArgumentException> { TemplateEngine.expand("//#iff K_NUMERIC", int) }
        assertFailsWith<IllegalStateException> { TemplateEngine.expand("K_UNKNOWN(a)", int) }
        assertFailsWith<IllegalArgumentException> { TemplateEngine.expand("K_EQ(a)", int) }
        assertFailsWith<IllegalStateException> { TemplateEngine.expand("K_EQ(a, b", int) }
    }
}
