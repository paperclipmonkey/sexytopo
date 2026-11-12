package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Goat Church Cavern's stations 10 to 13, along a passage running west, and a scan of them turned
 * and shifted, as a scan is before it is placed: a sticker on 10 came into view with the chooser on
 * 12, and was taken for 12.
 */
class MarkShapeTest {

    private val stations = mapOf(
        "10" to Coord3D(0f, 0f, 0f),
        "11" to Coord3D(-3.1f, 0.1f, -0.8f),
        "12" to Coord3D(-13.6f, 0.9f, 1.4f),
        "13" to Coord3D(-26.4f, 0.6f, 4.9f),
    )

    /** Where [station] is in the scan's own frame: turned 70 degrees and moved. */
    private fun inScan(station: String): Coord3D {
        val p = stations.getValue(station)
        val a = 70.0 * Math.PI / 180
        return Coord3D((p.x * cos(a) - p.y * sin(a)).toFloat() + 5f, (p.x * sin(a) + p.y * cos(a)).toFloat() - 2f, p.z + 1f)
    }

    private val goodTwelve = StationTouch("12", inScan("12"))
    private val eleven = StationTouch("11", inScan("11"))

    /** The sticker on 10, taken for 12. */
    private val wrongTwelve = StationTouch("12", inScan("10"))

    @Test
    fun aMarkThatCannotBeWhereItSaysIsLeftOutEvenWithTwoStations() {
        val (kept, left) = StationAnchoring.keepingShape(listOf(goodTwelve, eleven, wrongTwelve), stations)

        assertEquals(listOf(goodTwelve, eleven), kept)
        val out = assertNotNull(left)
        assertTrue(out.outOfShape)
        assertEquals("12", out.stationName)
    }

    @Test
    fun withTwoMarksTheLaterIsDoubted() {
        val (kept, left) = StationAnchoring.keepingShape(listOf(eleven, wrongTwelve), stations)

        assertEquals(listOf(eleven), kept)
        assertEquals("11", assertNotNull(left).against)
        assertEquals(3.2f, left.apartMetres, 0.1f)
        assertEquals(10.7f, left.legsMetres, 0.2f)
    }

    @Test
    fun theScanIsPlacedByTheMarksThatAgree() {
        val (placed, left) = assertNotNull(StationAnchoring.solveLeavingOutDisagreement(listOf(goodTwelve, eleven, wrongTwelve), stations, 0f))

        assertTrue(assertNotNull(left).outOfShape)
        assertTrue(placed.worstResidual < 0.05f, "placed on 11 and 12, not turned by the wrong one: ${placed.worstResidual}")
    }

    @Test
    fun marksThatAgreeAreAllKept() {
        val drift = StationTouch("13", inScan("13").let { Coord3D(it.x + 0.3f, it.y, it.z) })
        val (kept, left) = StationAnchoring.keepingShape(listOf(eleven, goodTwelve, drift), stations)

        assertEquals(3, kept.size, "thirty centimetres of drift is not a wrong station")
        assertNull(left)
    }

    @Test
    fun aStickerIsCheckedBeforeItIsPaired() {
        val marks = listOf(goodTwelve, eleven)

        val misfit = assertNotNull(StickerCheck.misfit("12", inScan("10"), marks.filter { it.stationName != "12" }, stations))
        assertEquals("11", misfit.against)
        assertNull(StickerCheck.misfit("10", inScan("10"), marks, stations), "on 10, it fits")
    }

    @Test
    fun theStationsItFitsAreOffered() {
        val fits = StickerCheck.fits(inScan("10"), listOf(goodTwelve, eleven), stations, listOf("10", "11", "12", "13"))

        assertEquals("10", fits.first())
        assertTrue("11" !in fits && "12" !in fits, "not the ones already marked")
        assertTrue("13" !in fits)
    }

    @Test
    fun withNothingMarkedThereIsNothingToTellBy() {
        assertNull(StickerCheck.misfit("12", inScan("10"), emptyList(), stations))
        assertTrue(StickerCheck.fits(inScan("10"), emptyList(), stations, listOf("10", "11")).isEmpty())
    }

    /** Goat Church's stations 6 to 10, from the legs as shot. */
    private val goat = mapOf(
        "6" to Coord3D(-1.11f, 4.48f, -2.50f),
        "7" to Coord3D(1.43f, 11.49f, -9.02f),
        "8" to Coord3D(0.73f, 12.80f, -9.88f),
        "9" to Coord3D(1.73f, 14.88f, -9.01f),
        "10" to Coord3D(-1.70f, 15.83f, -11.41f),
    )

    @Test
    fun aMarkTakenForTheNextStationAlongIsCaught() {
        // 6 and 7 marked; the chooser jumped to 9 as its leg came in, and 8 was aimed at.
        val marks = listOf(StationTouch("6", goat.getValue("6")), StationTouch("7", goat.getValue("7")))
        val at = goat.getValue("8")

        val misfit = assertNotNull(StickerCheck.misfit("9", at, marks, goat), "1.7 m out against 7, where 3.4 m was expected")
        assertEquals("7", misfit.against)
        assertEquals("8", StickerCheck.fits(at, marks, goat, listOf("6", "7", "8", "9", "10")).first())
    }

    @Test
    fun theStationBeingStoodAtFits() {
        val marks = listOf(StationTouch("6", goat.getValue("6")), StationTouch("7", goat.getValue("7")))
        // Ten centimetres of aim and drift is no reason to ask.
        val at = goat.getValue("8").let { Coord3D(it.x + 0.1f, it.y, it.z) }

        assertNull(StickerCheck.misfit("8", at, marks, goat))
    }
}
