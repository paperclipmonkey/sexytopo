package org.hwyl.sexytopo.shared.scan

/**
 * The smallest QR code there is, version 1, 21 modules square, at error correction level M: up
 * to 14 bytes, which is plenty for a station sticker's few characters, and the biggest modules
 * for a given printed size, which is what lets a phone read one from across a passage.
 *
 * Written here rather than taken from a library so that every platform prints the same stickers
 * and none needs a dependency for twenty-one squares. It follows the standard (ISO/IEC 18004)
 * the way Project Nayuki's reference encoder does, and its output is checked by reading it back
 * with Apple's barcode reader, the one the scanner uses.
 */
object QrCode {

    const val SIZE = 21

    /** Bytes a version 1-M code holds in byte mode: 16 data codewords less mode and count. */
    const val MOST_BYTES = 14

    private const val DATA_CODEWORDS = 16
    private const val EC_CODEWORDS = 10

    /** Level M's two format bits. */
    private const val FORMAT_M = 0

    /** Which modules are dark, row by row from the top, SIZE by SIZE, for [text]. */
    fun encode(text: String): List<BooleanArray> {
        val bytes = text.encodeToByteArray()
        require(bytes.size <= MOST_BYTES) { "a version 1 code holds $MOST_BYTES bytes, not ${bytes.size}" }
        val data = dataCodewords(bytes)
        val codewords = data + remainder(data, divisor(EC_CODEWORDS))

        val modules = Array(SIZE) { BooleanArray(SIZE) }
        val function = Array(SIZE) { BooleanArray(SIZE) }
        fun set(x: Int, y: Int, dark: Boolean) {
            modules[y][x] = dark
            function[y][x] = true
        }
        drawFunctionPatterns(::set)
        drawFormat(0, ::set)
        drawCodewords(codewords, modules, function)

        // The mask that leaves the fewest patterns a reader could mistake.
        var best = -1
        var bestPenalty = Int.MAX_VALUE
        for (mask in 0 until 8) {
            applyMask(mask, modules, function)
            drawFormat(mask, ::set)
            val penalty = penalty(modules)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                best = mask
            }
            applyMask(mask, modules, function) // masking twice undoes it
        }
        applyMask(best, modules, function)
        drawFormat(best, ::set)
        return modules.toList()
    }

    private fun dataCodewords(bytes: ByteArray): IntArray {
        val bits = mutableListOf<Boolean>()
        fun append(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits += (value ushr i) and 1 == 1
        }
        append(0b0100, 4) // byte mode
        append(bytes.size, 8)
        for (b in bytes) append(b.toInt() and 0xFF, 8)
        val capacity = DATA_CODEWORDS * 8
        append(0, minOf(4, capacity - bits.size)) // terminator
        append(0, (8 - bits.size % 8) % 8)
        var pad = 0xEC
        while (bits.size < capacity) {
            append(pad, 8)
            pad = pad xor 0xEC xor 0x11
        }
        return IntArray(DATA_CODEWORDS) { i -> (0 until 8).fold(0) { acc, j -> (acc shl 1) or (if (bits[i * 8 + j]) 1 else 0) } }
    }

    private fun drawFunctionPatterns(set: (Int, Int, Boolean) -> Unit) {
        for (i in 0 until SIZE) {
            set(6, i, i % 2 == 0)
            set(i, 6, i % 2 == 0)
        }
        for ((cx, cy) in listOf(3 to 3, SIZE - 4 to 3, 3 to SIZE - 4)) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x !in 0 until SIZE || y !in 0 until SIZE) continue
                    val distance = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    set(x, y, distance != 2 && distance != 4)
                }
            }
        }
    }

    /** The level and mask, BCH-protected, in both of their places, and the dark module. */
    private fun drawFormat(mask: Int, set: (Int, Int, Boolean) -> Unit) {
        val data = (FORMAT_M shl 3) or mask
        var remainder = data
        repeat(10) { remainder = (remainder shl 1) xor ((remainder ushr 9) * 0x537) }
        val bits = ((data shl 10) or remainder) xor 0x5412
        fun bit(i: Int) = (bits ushr i) and 1 == 1
        for (i in 0..5) set(8, i, bit(i))
        set(8, 7, bit(6))
        set(8, 8, bit(7))
        set(7, 8, bit(8))
        for (i in 9 until 15) set(14 - i, 8, bit(i))
        for (i in 0 until 8) set(SIZE - 1 - i, 8, bit(i))
        for (i in 8 until 15) set(8, SIZE - 15 + i, bit(i))
        set(8, SIZE - 8, true)
    }

    /** Up and down the code two columns at a time from the bottom right, round what is drawn. */
    private fun drawCodewords(codewords: IntArray, modules: Array<BooleanArray>, function: Array<BooleanArray>) {
        var i = 0
        var right = SIZE - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vertical in 0 until SIZE) {
                for (j in 0..1) {
                    val x = right - j
                    val upward = (right + 1) and 2 == 0
                    val y = if (upward) SIZE - 1 - vertical else vertical
                    if (!function[y][x] && i < codewords.size * 8) {
                        modules[y][x] = (codewords[i ushr 3] ushr (7 - (i and 7))) and 1 == 1
                        i++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(mask: Int, modules: Array<BooleanArray>, function: Array<BooleanArray>) {
        for (y in 0 until SIZE) {
            for (x in 0 until SIZE) {
                if (function[y][x]) continue
                val invert =
                    when (mask) {
                        0 -> (x + y) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (x + y) % 3 == 0
                        4 -> (x / 3 + y / 2) % 2 == 0
                        5 -> x * y % 2 + x * y % 3 == 0
                        6 -> (x * y % 2 + x * y % 3) % 2 == 0
                        else -> ((x + y) % 2 + x * y % 3) % 2 == 0
                    }
                if (invert) modules[y][x] = !modules[y][x]
            }
        }
    }

    /** The standard's penalty, less its finder-lookalike rule: long runs, blocks, and imbalance. */
    private fun penalty(modules: Array<BooleanArray>): Int {
        var total = 0
        fun runs(line: (Int) -> Boolean) {
            var run = 1
            for (i in 1 until SIZE) {
                if (line(i) == line(i - 1)) {
                    run++
                } else {
                    if (run >= 5) total += run - 2
                    run = 1
                }
            }
            if (run >= 5) total += run - 2
        }
        for (y in 0 until SIZE) runs { modules[y][it] }
        for (x in 0 until SIZE) runs { modules[it][x] }
        for (y in 0 until SIZE - 1) {
            for (x in 0 until SIZE - 1) {
                val c = modules[y][x]
                if (c == modules[y][x + 1] && c == modules[y + 1][x] && c == modules[y + 1][x + 1]) total += 3
            }
        }
        val dark = modules.sumOf { row -> row.count { it } }
        val area = SIZE * SIZE
        total += (kotlin.math.abs(dark * 20 - area * 10) + area - 1) / area * 10
        return total
    }

    private fun multiply(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }

    private fun divisor(degree: Int): IntArray {
        val result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        repeat(degree) {
            for (j in result.indices) {
                result[j] = multiply(result[j], root)
                if (j + 1 < result.size) result[j] = result[j] xor result[j + 1]
            }
            root = multiply(root, 0x02)
        }
        return result
    }

    private fun remainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (b in data) {
            val factor = b xor result[0]
            for (i in 0 until result.size - 1) result[i] = result[i + 1]
            result[result.size - 1] = 0
            for (i in result.indices) result[i] = result[i] xor multiply(divisor[i], factor)
        }
        return result
    }
}
