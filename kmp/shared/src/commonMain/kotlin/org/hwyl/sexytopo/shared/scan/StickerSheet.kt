package org.hwyl.sexytopo.shared.scan

/**
 * A printable sheet of station stickers, as a PDF: twenty to an A4 page, each code
 * StationStickers.SIZE_METRES across when printed at 100%, with its number beneath it.
 *
 * Written by hand rather than through a platform's drawing library, so every platform makes the
 * same file and a test can read it: a PDF of filled rectangles and one built-in font is a few
 * lines of text per sticker.
 */
object StickerSheet {

    private const val POINTS_PER_METRE = 72.0 / 0.0254
    private const val PAGE_WIDTH = 595.0
    private const val PAGE_HEIGHT = 842.0
    private const val COLUMNS = 4
    private const val ROWS = 5

    /** Room under each code for its number, in points. */
    private const val LABEL_POINTS = 20.0

    /** From the top of the page to the first row, room for the line that says how to print. */
    private const val TOP_POINTS = 36.0
    private const val BOTTOM_POINTS = 24.0
    const val PER_PAGE = COLUMNS * ROWS

    /** The PDF for stickers [numbers], in order, as many pages as they take. */
    fun pdf(numbers: List<Int>): ByteArray {
        val pages = numbers.chunked(PER_PAGE).ifEmpty { listOf(emptyList()) }
        val objects = mutableListOf<String>()
        // 1: catalogue, 2: page tree, 3: font, then a page and its content for each page.
        objects += "<< /Type /Catalog /Pages 2 0 R >>"
        val pageIds = pages.indices.map { 4 + it * 2 }
        objects += "<< /Type /Pages /Kids [${pageIds.joinToString(" ") { "$it 0 R" }}] /Count ${pages.size} >>"
        objects += "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>"
        for ((index, page) in pages.withIndex()) {
            val content = pageContent(page)
            objects +=
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${PAGE_WIDTH.toInt()} ${PAGE_HEIGHT.toInt()}] " +
                "/Resources << /Font << /F1 3 0 R >> >> /Contents ${pageIds[index] + 1} 0 R >>"
            objects += "<< /Length ${content.length} >>\nstream\n$content\nendstream"
        }

        val out = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        for ((i, body) in objects.withIndex()) {
            offsets += out.length
            out.append("${i + 1} 0 obj\n").append(body).append("\nendobj\n")
        }
        val xref = out.length
        out.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        for (offset in offsets) out.append(offset.toString().padStart(10, '0')).append(" 00000 n \n")
        out.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        return out.toString().encodeToByteArray()
    }

    private fun pageContent(numbers: List<Int>): String {
        val size = StationStickers.SIZE_METRES * POINTS_PER_METRE
        val gapX = (PAGE_WIDTH - COLUMNS * size) / (COLUMNS + 1)
        val top = PAGE_HEIGHT - TOP_POINTS
        val gapY = (top - BOTTOM_POINTS - ROWS * (size + LABEL_POINTS)) / (ROWS - 1)
        val millimetres = kotlin.math.round(StationStickers.SIZE_METRES * 1000).toInt()
        val text = StringBuilder()
        text.append("BT /F1 8 Tf ${fmt(gapX)} ${fmt(PAGE_HEIGHT - 24.0)} Td ")
            .append("(SexyTopo station stickers. Print at 100%, so each code is ")
            .append("$millimetres mm across. Cut round the grey outlines, keeping the white border.) Tj ET\n")
        for ((i, number) in numbers.withIndex()) {
            val column = i % COLUMNS
            val row = i / COLUMNS
            val left = gapX + column * (size + gapX)
            val bottom = top - (row + 1) * size - row * (gapY + LABEL_POINTS)
            sticker(text, number, left, bottom, size)
        }
        return text.toString()
    }

    private fun sticker(out: StringBuilder, number: Int, left: Double, bottom: Double, size: Double) {
        val code = StationStickers.code(number)
        val across = code.size + 2 * StationStickers.QUIET_MODULES
        val module = size / across
        // A thin outline to cut along, round the quiet margin.
        out.append("0.7 G 0.5 w ${fmt(left)} ${fmt(bottom - LABEL_POINTS)} ${fmt(size)} ${fmt(size + LABEL_POINTS)} re S\n")
        out.append("0 g\n")
        for ((row, modules) in code.withIndex()) {
            for ((column, dark) in modules.withIndex()) {
                if (!dark) continue
                // PDF's y runs up the page; the code's rows run down it.
                val x = left + (column + StationStickers.QUIET_MODULES) * module
                val y = bottom + size - (row + StationStickers.QUIET_MODULES + 1) * module
                // A hair over a module each way, so neighbours print with no white seam between.
                out.append("${fmt(x)} ${fmt(y)} ${fmt(module + 0.2)} ${fmt(module + 0.2)} re f\n")
            }
        }
        // The number, under the code, for people.
        val label = number.toString()
        val fontSize = LABEL_POINTS * 0.8
        val width = label.length * fontSize * 0.56
        out.append("BT /F1 ${fmt(fontSize)} Tf ${fmt(left + size / 2 - width / 2)} ${fmt(bottom - LABEL_POINTS + 4)} Td ($label) Tj ET\n")
    }

    private fun fmt(value: Double): String {
        val hundredths = kotlin.math.round(value * 100).toLong()
        val whole = hundredths / 100
        val part = kotlin.math.abs(hundredths % 100).toString().padStart(2, '0')
        return "$whole.$part"
    }
}
