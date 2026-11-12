package org.hwyl.sexytopo.shared.scan

import kotlin.test.Test
import kotlin.test.assertEquals

class MapZoomTest {

    @Test
    fun itStartsWhereItAlwaysDid() {
        assertEquals(3.0, MapZoom.DEFAULT)
        assertEquals(3.0, MapZoom.stored(0.0), "never set")
        assertEquals(3.0, MapZoom.stored(7.0), "no longer a step")
        assertEquals(12.0, MapZoom.stored(12.0))
    }

    @Test
    fun itStepsOutAndBackThroughEveryStep() {
        var metres = MapZoom.DEFAULT
        val out = MapZoom.STEPS.drop(1).map { metres = MapZoom.further(metres); metres }
        assertEquals(MapZoom.STEPS.drop(1), out)
        val back = MapZoom.STEPS.reversed().drop(1).map { metres = MapZoom.closer(metres); metres }
        assertEquals(MapZoom.STEPS.reversed().drop(1), back)
    }

    @Test
    fun itStopsAtEachEnd() {
        assertEquals(MapZoom.STEPS.last(), MapZoom.further(MapZoom.STEPS.last()))
        assertEquals(MapZoom.DEFAULT, MapZoom.closer(MapZoom.DEFAULT))
    }
}
