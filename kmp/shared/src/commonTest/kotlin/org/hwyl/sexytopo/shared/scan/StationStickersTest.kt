package org.hwyl.sexytopo.shared.scan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StickerPairingsTest {

    @Test
    fun oneStickerToAStation() {
        val pairings = StickerPairings()
        pairings.pair(17, "38")
        pairings.pair(4, "38")

        assertNull(pairings.stationOf(17))
        assertEquals("38", pairings.stationOf(4))
    }

    @Test
    fun pairingsAreKeptAndClearedForTheNextTrip() {
        val pairings = StickerPairings()
        pairings.pair(17, "S2.38")
        pairings.pair(3, "entrance \"A\"")

        val back = StickerPairings.fromJson(pairings.toJson())

        assertEquals(mapOf(3 to "entrance \"A\"", 17 to "S2.38"), back.all)
        back.clear()
        assertTrue(back.all.isEmpty())
    }

    @Test
    fun aStickerWaitingToBeWorkedOutTakesItsStationWhenItIs() {
        val pairings = StickerPairings(mapOf(4 to "12"))
        pairings.pair(17, UnnamedStations.name(9, 0))

        pairings.rename(UnnamedStations.name(9, 0), "12")

        assertEquals(mapOf(17 to "12"), pairings.all, "one sticker to a station")
    }

    @Test
    fun stickersLeftWaitingAreFreedForTheNextScan() {
        val pairings = StickerPairings(mapOf(4 to "12", 17 to UnnamedStations.name(9, 0)))

        assertTrue(pairings.forgetUnnamed())

        assertEquals(mapOf(4 to "12"), pairings.all)
        assertTrue(!pairings.forgetUnnamed(), "nothing more to forget")
    }

    @Test
    fun anUnreadableFileIsNoPairingsRatherThanAFailure() {
        assertTrue(StickerPairings.fromJson("not json").all.isEmpty())
    }

    @Test
    fun pairingsGoWithTheSurveyWhenItIsCopied() {
        val store = org.hwyl.sexytopo.shared.io.store.InMemoryFileStore()
        val pairings = StickerPairings(mapOf(17 to "38"))
        WallScanStore.saveStickers(store, listOf("a"), "A", pairings)

        WallScanStore.copy(store, listOf("a"), "A", listOf("b"), "B")

        assertEquals(mapOf(17 to "38"), WallScanStore.loadStickers(store, listOf("b"), "B").all)
    }
}

class StationStickersTest {

    @Test
    fun aStickerSaysItsNumberAndNothingElseIsTakenForOne() {
        assertEquals("73017", StationStickers.payloadFor(17))
        assertEquals(17, StationStickers.numberIn("73017"))
        // Other codes in view: a gear tag's number, a poster's link.
        assertNull(StationStickers.numberIn("1234567"))
        assertNull(StationStickers.numberIn("https://example.org"))
        assertNull(StationStickers.numberIn("73000"))
    }

    @Test
    fun theFirstQrStickersAreStillRead() {
        assertEquals(38, StationStickers.numberIn("SEXYTOPO 38"))
    }

    @Test
    fun stickersAreNumberedOneToNineHundredAndNinetyNine() {
        assertFailsWith<IllegalArgumentException> { StationStickers.payloadFor(0) }
        assertFailsWith<IllegalArgumentException> { StationStickers.payloadFor(1000) }
    }
}

/**
 * The Micro QR encoder's structure. Whether a reader can read what it makes was checked, as for
 * QrCode, with Apple's Vision: "1", "17", "42", "4729017" and "1234567890" came back as they went
 * in, and so did every sticker on a printed sheet, shrunk until each module was under two pixels.
 */
class MicroQrCodeTest {

    private val code = MicroQrCode.encode("73017")

    @Test
    fun theFinderIsInTheTopLeft() {
        for (i in 0 until 7) {
            assertTrue(code[0][i] && code[6][i] && code[i][0] && code[i][6], "the finder's outer ring")
        }
        for (y in 2..4) for (x in 2..4) assertTrue(code[y][x], "the finder's middle")
        assertTrue(!code[1][1] && !code[5][5], "the finder's white ring")
        for (i in 0..7) assertTrue(!code[7][i] && !code[i][7], "the separator")
    }

    @Test
    fun theTimingRunsAlongTheTopAndDownTheLeft() {
        for (i in 8 until MicroQrCode.SIZE) {
            assertEquals(i % 2 == 0, code[0][i])
            assertEquals(i % 2 == 0, code[i][0])
        }
    }

    @Test
    fun onlyDigitsAndNotTooMany() {
        assertFailsWith<IllegalArgumentException> { MicroQrCode.encode("A1") }
        assertFailsWith<IllegalArgumentException> { MicroQrCode.encode("12345678901") }
    }
}

/**
 * The QR encoder's structure. Whether a reader can read what it makes was checked by rendering
 * codes and reading them back with Apple's Vision, the scanner's own reader, which no test on
 * the JVM can do: "SEXYTOPO 1", "SEXYTOPO 38", "SEXYTOPO 137", "SEXYTOPO 99999" and "HELLO" all
 * came back as they went in.
 */
class QrCodeTest {

    private val code = QrCode.encode("SEXYTOPO 38")

    @Test
    fun theThreeFinderSquaresAreInTheirCorners() {
        for ((left, top) in listOf(0 to 0, QrCode.SIZE - 7 to 0, 0 to QrCode.SIZE - 7)) {
            for (i in 0 until 7) {
                assertTrue(code[top][left + i] && code[top + 6][left + i], "outer ring of the finder at $left,$top")
                assertTrue(code[top + i][left] && code[top + i][left + 6])
            }
            for (y in 2..4) for (x in 2..4) assertTrue(code[top + y][left + x], "the finder's middle")
            assertTrue(!code[top + 1][left + 1] && !code[top + 5][left + 5], "the finder's white ring")
        }
    }

    @Test
    fun theTimingLinesAlternate() {
        for (i in 8 until QrCode.SIZE - 8) {
            assertEquals(i % 2 == 0, code[6][i])
            assertEquals(i % 2 == 0, code[i][6])
        }
    }

    @Test
    fun theFormatIsWrittenTheSameInBothPlaces() {
        val first = (0..5).map { code[it][8] } + listOf(code[7][8], code[8][8], code[8][7]) + (9 until 15).map { code[8][14 - it] }
        val second = (0 until 8).map { code[8][QrCode.SIZE - 1 - it] } + (8 until 15).map { code[QrCode.SIZE - 15 + it][8] }
        assertEquals(first, second)
        assertTrue(code[QrCode.SIZE - 8][8], "the dark module")
    }

    @Test
    fun differentTextGivesADifferentCodeAndTheSameTextTheSame() {
        fun key(text: String) = QrCode.encode(text).joinToString("") { row -> row.joinToString("") { if (it) "1" else "0" } }
        assertEquals(key("SEXYTOPO 38"), key("SEXYTOPO 38"))
        assertTrue(key("SEXYTOPO 38") != key("SEXYTOPO 39"))
    }

    @Test
    fun tooMuchTextIsRefusedRatherThanCutShort() {
        assertFailsWith<IllegalArgumentException> { QrCode.encode("SEXYTOPO 1234567") }
    }
}

class StickerSheetTest {

    @Test
    fun aSheetIsAPdfWithAPageForEveryTwentyStickers() {
        val text = StickerSheet.pdf((1..42).toList()).decodeToString()

        assertTrue(text.startsWith("%PDF-1.4"))
        assertTrue(text.trimEnd().endsWith("%%EOF"))
        assertTrue(text.contains("/Count 3"), "42 stickers take three pages")
        assertTrue(text.contains("(1) Tj") && text.contains("(42) Tj"))
    }

    @Test
    fun theCrossReferencePointsAtEveryObject() {
        val text = StickerSheet.pdf(listOf(1, 2, 3)).decodeToString()
        val xref = text.substringAfter("startxref\n").substringBefore("\n").toInt()
        assertTrue(text.substring(xref).startsWith("xref"))
        val offsets = text.substring(xref).lines().drop(3).takeWhile { it.endsWith(" n ") }.map { it.take(10).toInt() }
        for ((i, offset) in offsets.withIndex()) {
            assertTrue(text.substring(offset).startsWith("${i + 1} 0 obj"), "object ${i + 1} is not where xref says")
        }
    }

    @Test
    fun aStickerIsPrintedAtItsTrueSize() {
        // 2.7 mm modules are 7.65 points.
        val text = StickerSheet.pdf(listOf(5)).decodeToString()
        assertTrue(text.contains(" 7.85 7.85 re f"), "modules of 2.7 mm, plus the hair")
        assertEquals(0.0459f, StationStickers.SIZE_METRES, 0.0001f)
    }
}
