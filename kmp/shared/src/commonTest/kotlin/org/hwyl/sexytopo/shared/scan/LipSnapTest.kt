package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A canyon floor at 0 south of y = 0.4 and a ledge [height] up north of it, the ledge's face
 * upright, five metres long east to west.
 */
class LipSnapTest {

    private val step = 0.04f

    private fun ledge(height: Float): PointGrid = PointGrid(
        buildList {
            var x = -0.5f
            while (x <= 5.5f) {
                var y = -1f
                while (y <= 1.5f) {
                    add(Coord3D(x, y, if (y < 0.4f) 0f else height))
                    y += step
                }
                var z = 0f
                while (z <= height) {
                    add(Coord3D(x, 0.4f, z))
                    z += step
                }
                x += step
            }
        },
    )

    /** A sweep along the ledge 30 cm back from its edge, wobbling as a hand does. */
    private val sweep = (0..40).map { Coord3D(it / 10f, 0.7f + 0.08f * sin(it / 3f), 0.8f) }

    @Test
    fun aRoughSweepIsPutOnTheLip() {
        val snapped = assertNotNull(LipSnap.snap(sweep, ledge(0.8f)))

        assertTrue(snapped.line.all { abs(it.y - 0.4f) < 0.08f }, "on the edge: ${snapped.line.map { it.y }}")
        assertEquals(0.8f, snapped.dropMetres, 0.1f)
        assertEquals("floor-step", snapped.therion)
    }

    @Test
    fun theLowSideIsOnTheLeftWhicheverWayItWasSwept() {
        // The canyon is south: running west puts it on the left.
        for (line in listOf(sweep, sweep.asReversed())) {
            val snapped = assertNotNull(LipSnap.snap(line, ledge(0.8f)))
            assertTrue(snapped.line.last().x < snapped.line.first().x, "runs west")
        }
    }

    @Test
    fun theDropSaysWhatLineItIs() {
        assertEquals("pit", assertNotNull(LipSnap.snap(sweep, ledge(2.5f))).therion)
        assertEquals("border", assertNotNull(LipSnap.snap(sweep, ledge(0.17f))).therion)
    }

    @Test
    fun aSweepOverFlatFloorIsLeftAsItWas() {
        assertNull(LipSnap.snap(sweep, ledge(0f)))
    }

    @Test
    fun anEdgeTooFarFromTheSweepIsNotTheOneMeant() {
        val far = sweep.map { Coord3D(it.x, it.y + 1.5f, it.z) }
        assertNull(LipSnap.snap(far, ledge(0.8f)))
    }
}
