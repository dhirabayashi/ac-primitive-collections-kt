// SPDX-License-Identifier: CC0-1.0
package codegen

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * `checkGenerated` compares `generated/` with this same generator, and the compiler only sees classes
 * that something uses, so neither notices a missing combination. These lists are written by hand from
 * docs/PLAN.md section 5.1 for that reason. What each file contains is up to its own generated tests.
 */
class CodegenTest {
    private val pairHeaps = listOf(
        "IntIntMaxHeap", "IntIntMinHeap", "IntLongMaxHeap", "IntLongMinHeap", "IntObjMaxHeap", "IntObjMinHeap",
        "LongIntMaxHeap", "LongIntMinHeap", "LongLongMaxHeap", "LongLongMinHeap", "LongObjMaxHeap", "LongObjMinHeap",
        "DoubleIntMaxHeap", "DoubleIntMinHeap", "DoubleLongMaxHeap", "DoubleLongMinHeap", "DoubleObjMaxHeap", "DoubleObjMinHeap",
    )

    private val hashMaps = listOf(
        "IntIntHashMap", "IntLongHashMap", "IntDoubleHashMap", "IntObjHashMap",
        "LongIntHashMap", "LongLongHashMap", "LongDoubleHashMap", "LongObjHashMap",
        "CharIntHashMap", "CharLongHashMap", "CharDoubleHashMap", "CharObjHashMap",
        "DoubleIntHashMap", "DoubleLongHashMap", "DoubleDoubleHashMap", "DoubleObjHashMap",
        "ObjIntHashMap", "ObjLongHashMap", "ObjDoubleHashMap",
    )

    private val treeMaps = listOf(
        "IntIntTreeMap", "IntLongTreeMap", "IntDoubleTreeMap", "IntObjTreeMap",
        "LongIntTreeMap", "LongLongTreeMap", "LongDoubleTreeMap", "LongObjTreeMap",
        "DoubleIntTreeMap", "DoubleLongTreeMap", "DoubleDoubleTreeMap", "DoubleObjTreeMap",
        "CharIntTreeMap", "CharLongTreeMap", "CharDoubleTreeMap", "CharObjTreeMap",
    )

    private val elementTypes = listOf("Int", "Long", "Double", "Char")
    private val conversions = elementTypes.flatMap { source -> (elementTypes - source).map { "${source}ListMapTo$it" } }
    private val lists = elementTypes.flatMap { listOf("${it}List", "${it}ListConversions", "${it}ListSort", "${it}SubList", "${it}Comparator") }
    private val listTests = elementTypes.flatMap { listOf("${it}ListDifferentialTest", "${it}ListTest", "${it}SubListTest") }
    private val deques = elementTypes.flatMap { listOf("${it}Deque", "${it}DequeConversions") }
    private val dequeTests = elementTypes.flatMap { listOf("${it}DequeDifferentialTest", "${it}DequeTest") }
    private val hashSets = elementTypes.flatMap { listOf("${it}HashSet", "${it}HashSetConversions") }
    private val hashSetTests = elementTypes.flatMap { listOf("${it}HashSetDifferentialTest", "${it}HashSetTest") }
    private val treeSets = elementTypes.flatMap { listOf("${it}TreeSet", "${it}TreeSetConversions") }
    private val treeSetTests = elementTypes.flatMap { listOf("${it}TreeSetDifferentialTest", "${it}TreeSetTest") }
    private val treeMultisets = elementTypes.flatMap { listOf("${it}TreeMultiset", "${it}TreeMultisetConversions") }
    private val treeMultisetTests = elementTypes.flatMap { listOf("${it}TreeMultisetDifferentialTest", "${it}TreeMultisetTest") }
    private val hashMapFiles = hashMaps.flatMap { listOf(it, "${it}Conversions") }
    private val hashMapTests = hashMaps.flatMap { listOf("${it}DifferentialTest", "${it}Test") }
    private val treeMapFiles = treeMaps.flatMap { listOf(it, "${it}Conversions") }
    private val treeMapTests = treeMaps.flatMap { listOf("${it}DifferentialTest", "${it}Test") }
    private val arrays = elementTypes.map { "${it}ArrayExtensions" }

    // Section 5.1 leaves Char out of the heaps.
    private val heapTypes = listOf("Int", "Long", "Double")
    private val heaps = heapTypes.flatMap { listOf("${it}MinHeap", "${it}MaxHeap", "${it}IndexedMinHeap", "${it}IndexedMaxHeap") }

    // Section 5.8.5: the graph without weights is hand-written.
    private val graphs = listOf("IntCsrGraph", "LongCsrGraph")

    private fun names(generated: Map<String, String>) =
        generated.keys.map { it.removePrefix("ac_primitive_collections/").removeSuffix(".kt") }.toSet()

    private val main = Codegen.generate(File("../templates"))
    private val test = Codegen.generate(File("../test-templates"))

    @Test
    fun generatesExactlyThePlannedLibraryFiles() {
        assertEquals((pairHeaps + lists + conversions + deques + hashSets + treeSets + treeMultisets + hashMapFiles + treeMapFiles + arrays + heaps + graphs).toSet(), names(main))
    }

    @Test
    fun generatesExactlyThePlannedTestFiles() {
        assertEquals(
            (pairHeaps.map { it + "Test" } + listTests + conversions.map { it + "Test" } + dequeTests + hashSetTests + treeSetTests + treeMultisetTests + hashMapTests + treeMapTests + (arrays + heaps + graphs).map { it + "Test" }).toSet(),
            names(test),
        )
    }

    // ---- Collections that have no template yet ----

    /** Generates from throwaway templates that hold only a class named after the file. */
    private fun generateFrom(vararg templateNames: String): Map<String, String> {
        val dir = Files.createTempDirectory("codegen").toFile()
        try {
            // REUSE-IgnoreStart
            for (name in templateNames) dir.resolve("$name.kt").writeText("// SPDX-License-Identifier: CC0-1.0\nclass $name/*<K, V>*/\n")
            // REUSE-IgnoreEnd
            return Codegen.generate(dir)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun eachPairCollectionHasItsOwnCombinations() {
        assertEquals(hashMaps.toSet(), names(generateFrom("KTypeVTypeHashMap")))
        assertEquals(treeMaps.toSet(), names(generateFrom("KTypeVTypeTreeMap")))
        assertEquals(pairHeaps.toSet(), names(generateFrom("KTypeVTypeMinHeap")))
    }

    @Test
    fun filesBesideAPairCollectionShareItsCombinations() {
        assertEquals(
            (hashMaps.map { it + "Conversions" } + hashMaps.map { it + "Test" }).toSet(),
            names(generateFrom("KTypeVTypeHashMapConversions", "KTypeVTypeHashMapTest")),
        )
    }

    @Test
    fun aPairTemplateOfAnUnknownCollectionIsAnError() {
        assertFailsWith<IllegalArgumentException> { generateFrom("KTypeVTypeSkipList") }
    }
}
