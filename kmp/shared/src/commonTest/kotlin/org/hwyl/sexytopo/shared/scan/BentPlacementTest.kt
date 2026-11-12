package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class BentPlacementTest {

    /** Stations 1 to 3 five metres apart due north; the scan's frame is the survey's. */
    private val stations = mapOf("1" to Coord3D(0f, 0f, 0f), "2" to Coord3D(0f, 5f, 0f), "3" to Coord3D(0f, 10f, 0f))

    /** Drift: 1 and 2 marked where they are, 3 marked thirty centimetres east of where it is. */
    private val drifted =
        listOf(
            StationTouch("1", Coord3D(0f, 0f, 0f)),
            StationTouch("2", Coord3D(0f, 5f, 0f)),
            StationTouch("3", Coord3D(0.3f, 10f, 0f)),
        )

    @Test
    fun everyMarkLandsOnItsStation() {
        val bent = BentPlacement.of(ScanPlacement.IDENTITY, drifted, stations)

        for (touch in drifted) {
            val at = bent.place(touch.inScan)
            val station = stations.getValue(touch.stationName)
            assertEquals(station.x, at.x, 1e-4f)
            assertEquals(station.y, at.y, 1e-4f)
        }
    }

    @Test
    fun theBendFadesBetweenMarks() {
        val bent = BentPlacement.of(ScanPlacement.IDENTITY, drifted, stations)

        // Near 2, which fits, a point hardly moves; near 3 it moves most of 3's thirty centimetres.
        assertEquals(0f, bent.place(Coord3D(1f, 5.2f, 0f)).x - 1f, 0.02f)
        assertEquals(-0.3f, bent.place(Coord3D(1.3f, 9.8f, 0f)).x - 1.3f, 0.03f)
    }

    @Test
    fun aMarkLeftOutIsNotPinned() {
        val bent = BentPlacement.of(ScanPlacement.IDENTITY, drifted, stations, leftOut = setOf("3"))

        assertEquals(0.3f, bent.place(Coord3D(0.3f, 10f, 0f)).x, 1e-4f)
    }

    @Test
    fun oneMarkedStationLeavesNothingToBend() {
        val rigid = ScanPlacement.IDENTITY

        assertSame(rigid, BentPlacement.of(rigid, drifted.take(1), stations))
    }
}
