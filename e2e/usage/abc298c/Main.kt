// ABC 298 C - Cards Query Problem. Uses a tree map, a tree multiset, and a tree set together, to prove they get AC.
import ac_primitive_collections.*

fun main() {
    val input = java.io.StreamTokenizer(System.`in`.bufferedReader())
    fun nextInt(): Int {
        input.nextToken()
        return input.nval.toInt()
    }
    nextInt()
    val cardsByBox = IntObjTreeMap<IntTreeMultiset>()
    val boxesByNumber = IntObjTreeMap<IntTreeSet>()
    val out = StringBuilder()
    repeat(nextInt()) {
        when (nextInt()) {
            1 -> {
                val number = nextInt()
                val box = nextInt()
                cardsByBox.getOrPut(box) { IntTreeMultiset() } += number
                boxesByNumber.getOrPut(number) { IntTreeSet() } += box
            }
            2 -> {
                cardsByBox[nextInt()]!!.forEach { out.append(it).append(' ') }
                out.append('\n')
            }
            else -> {
                boxesByNumber[nextInt()]!!.forEach { out.append(it).append(' ') }
                out.append('\n')
            }
        }
    }
    print(out)
}
