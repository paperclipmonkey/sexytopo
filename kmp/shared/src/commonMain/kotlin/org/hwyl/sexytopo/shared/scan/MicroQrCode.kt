package org.hwyl.sexytopo.shared.scan

/**
 * A Micro QR code, version M2 at error correction level L: 13 modules square, a single finder
 * square, and room for ten digits. A QR code's smallest version is 21 modules square with three
 * finders; a Micro QR code says a few digits in a sticker two thirds the width, or, the same
 * width, with modules half as big again, so it can be read from further away.
 *
 * Digits only, which is all a sticker needs. Written here, as QrCode is, so every platform
 * prints the same stickers; and checked the same way, by reading what it makes back with
 * Apple's barcode reader, the one the scanner uses.
 */
object MicroQrCode {

    const val SIZE = 13

    /** Digits an M2-L code holds. */
    const val MOST_DIGITS = 10

    private const val DATA_CODEWORDS = 5
    private const val EC_CODEWORDS = 5

    /** The symbol number for M2 at level L, which the format information carries. */
    private const val SYMBOL_M2_L = 1

    /** Which modules are dark, row by row from the top, SIZE by SIZE, for [digits]. */
    fun encode(digits: String): List<BooleanArray> {
        require(digits.isNotEmpty() && digits.all { it in '0'..'9' }) { "a sticker's code says digits, not \"$digits\"" }
        require(digits.length <= MOST_DIGITS) { "an M2 code holds $MOST_DIGITS digits, not ${digits.length}" }
        val data = dataCodewords(digits)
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

        // Micro QR picks the mask that leaves the most dark modules along its right and bottom
        // edges, which are the ones with no timing pattern to frame them.
        var best = 0
        var bestScore = -1
        for (mask in 0 until 4) {
            applyMask(mask, modules, function)
            val right = (1 until SIZE).count { modules[it][SIZE - 1] }
            val bottom = (1 until SIZE).count { modules[SIZE - 1][it] }
            val score = if (right <= bottom) right * 16 + bottom else bottom * 16 + right
            if (score > bestScore) {
                bestScore = score
                best = mask
            }
            applyMask(mask, modules, function)
        }
        applyMask(best, modules, function)
        drawFormat(best, ::set)
        return modules.toList()
    }

    /** Numeric mode: digits in threes, ten bits a three, seven for a two and four for a one. */
    private fun dataCodewords(digits: String): IntArray {
        val bits = mutableListOf<Boolean>()
        fun append(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits += (value ushr i) and 1 == 1
        }
        append(0, 1) // numeric mode, which in M2 is a single bit
        append(digits.length, 4)
        for (group in digits.chunked(3)) append(group.toInt(), 1 + group.length * 3)
        val capacity = DATA_CODEWORDS * 8
        append(0, minOf(5, capacity - bits.size)) // M2's terminator is five bits
        append(0, (8 - bits.size % 8) % 8)
        var pad = 0xEC
        while (bits.size < capacity) {
            append(pad, 8)
            pad = pad xor 0xEC xor 0x11
        }
        return IntArray(DATA_CODEWORDS) { i -> (0 until 8).fold(0) { acc, j -> (acc shl 1) or (if (bits[i * 8 + j]) 1 else 0) } }
    }

    /** The finder in the top left, its separator, and timing along the top row and left column. */
    private fun drawFunctionPatterns(set: (Int, Int, Boolean) -> Unit) {
        for (i in 0 until SIZE) {
            set(i, 0, i % 2 == 0)
            set(0, i, i % 2 == 0)
        }
        for (dy in -4..4) {
            for (dx in -4..4) {
                val x = 3 + dx
                val y = 3 + dy
                if (x !in 0 until SIZE || y !in 0 until SIZE) continue
                val distance = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                set(x, y, distance != 2 && distance != 4)
            }
        }
    }

    /**
     * The symbol number and mask, BCH-protected and masked, beside the finder: the low eight bits
     * down column eight from row one, the high eight, from the top, along row eight from column
     * one, the two meeting at the corner.
     */
    private fun drawFormat(mask: Int, set: (Int, Int, Boolean) -> Unit) {
        val data = (SYMBOL_M2_L shl 2) or mask
        var remainder = data
        repeat(10) { remainder = (remainder shl 1) xor ((remainder ushr 9) * 0x537) }
        val bits = ((data shl 10) or remainder) xor 0x4445
        fun bit(i: Int) = (bits ushr i) and 1 == 1
        for (i in 0 until 8) set(8, i + 1, bit(i))
        for (i in 0 until 8) set(i + 1, 8, bit(14 - i))
    }

    /** Up and down two columns at a time from the bottom right, as QrCode, with no column to skip. */
    private fun drawCodewords(codewords: IntArray, modules: Array<BooleanArray>, function: Array<BooleanArray>) {
        var i = 0
        var right = SIZE - 1
        while (right >= 1) {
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
                        0 -> y % 2 == 0
                        1 -> (y / 2 + x / 3) % 2 == 0
                        2 -> (y * x % 2 + y * x % 3) % 2 == 0
                        else -> ((y + x) % 2 + y * x % 3) % 2 == 0
                    }
                if (invert) modules[y][x] = !modules[y][x]
            }
        }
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
