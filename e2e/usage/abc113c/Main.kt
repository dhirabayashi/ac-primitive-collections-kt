// ABC 113 C - ID. Sorts the cities by (prefecture, year) with a Long-key argsort, to prove it gets AC.
import ac_primitive_collections.*

private fun StringBuilder.appendSixDigits(value: Int) {
    val digits = value.toString()
    repeat(6 - digits.length) { append('0') }
    append(digits)
}

fun main() {
    val first = java.util.StringTokenizer(readln())
    first.nextToken()
    val m = first.nextToken().toInt()
    val prefectures = IntArray(m)
    val keys = LongArray(m)
    for (i in 0 until m) {
        val tokens = java.util.StringTokenizer(readln())
        prefectures[i] = tokens.nextToken().toInt()
        val year = tokens.nextToken().toLong()
        keys[i] = (prefectures[i].toLong() shl 32) or year
    }
    val ranks = IntArray(m)
    var previous = 0
    var rank = 0
    for (city in keys.argsort()) {
        if (prefectures[city] != previous) {
            previous = prefectures[city]
            rank = 0
        }
        ranks[city] = ++rank
    }
    val out = StringBuilder()
    for (i in 0 until m) {
        out.appendSixDigits(prefectures[i])
        out.appendSixDigits(ranks[i])
        out.append('\n')
    }
    print(out)
}
