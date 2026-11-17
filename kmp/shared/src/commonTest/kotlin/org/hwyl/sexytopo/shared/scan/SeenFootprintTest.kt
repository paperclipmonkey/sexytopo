package org.hwyl.sexytopo.shared.scan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SeenFootprintTest {

    @Test
    fun aCellIsSeenOnce() {
        val footprint = SeenFootprint(1f)
        assertTrue(footprint.add(0.2f, 0.3f))
        assertFalse(footprint.add(0.8f, 0.9f), "the same cell")
        assertTrue(footprint.add(-0.1f, 0.3f), "west of the origin is its own cell")
        assertEquals(2, footprint.size)
    }

    @Test
    fun aPassageIsRunsAlongEachRowAndItsSidesAreTheEdge() {
        val footprint = SeenFootprint(1f)
        // Five cells across, four along.
        for (x in 0..4) for (y in 0..3) footprint.add(x + 0.5f, y + 0.5f)

        val shape = footprint.shape()

        assertEquals((0..3).map { SeenFootprint.Run(it, 0, 4) }, shape.seen)
        // The first and last rows are edge all along; the rows between only at either end.
        val edges = shape.edges.groupBy { it.y }
        assertEquals(listOf(SeenFootprint.Run(0, 0, 4)), edges[0])
        assertEquals(listOf(SeenFootprint.Run(1, 0, 0), SeenFootprint.Run(1, 4, 4)), edges[1])
    }

    @Test
    fun aHoleNotLookedAtHasAnEdgeRoundIt() {
        val footprint = SeenFootprint(1f)
        for (x in 0..4) for (y in 0..4) if (x != 2 || y != 2) footprint.add(x + 0.5f, y + 0.5f)

        val shape = footprint.shape()

        assertEquals(listOf(SeenFootprint.Run(2, 0, 1), SeenFootprint.Run(2, 3, 4)), shape.seen.filter { it.y == 2 })
        assertTrue(SeenFootprint.Run(1, 2, 2) in shape.edges, "the cell north of the hole")
        assertTrue(SeenFootprint.Run(2, 1, 1) in shape.edges.map { SeenFootprint.Run(it.y, maxOf(it.fromX, 1), minOf(it.toX, 1)) })
    }

    @Test
    fun theShapeIsWorkedOutAgainOnlyWhenSomethingIsNew() {
        val footprint = SeenFootprint(1f)
        footprint.add(0.5f, 0.5f)
        val first = footprint.shape()
        footprint.add(0.6f, 0.6f)
        assertTrue(first === footprint.shape())
        footprint.add(1.5f, 0.5f)
        assertEquals(listOf(SeenFootprint.Run(0, 0, 1)), footprint.shape().seen)
    }

    @Test
    fun itGrowsPastItsFirstTable() {
        val footprint = SeenFootprint(0.2f)
        for (x in -60 until 60) for (y in -20 until 20) footprint.add(x * 0.2f + 0.1f, y * 0.2f + 0.1f)
        assertEquals(120 * 40, footprint.size)
        assertEquals(40, footprint.shape().seen.size)
        assertTrue(footprint.isSeen(-60, -20) && footprint.isSeen(59, 19) && !footprint.isSeen(60, 0))
    }

    @Test
    fun anEdgeWithAWallIsWallAndOneWithoutIsOpen() {
        // Five cells across, four along: floor everywhere, a tall south wall, no north wall.
        val footprint = SeenFootprint(1f, wallBoxes = 3)
        for (x in 0..4) for (y in 0..3) footprint.add(x + 0.5f, y + 0.5f)
        for (x in 0..4) repeat(5) { footprint.add(x + 0.5f, 0.5f) }

        val shape = footprint.shape()

        assertEquals(listOf(SeenFootprint.Run(0, 0, 4)), shape.walls.filter { it.y == 0 })
        assertEquals(listOf(SeenFootprint.Run(3, 0, 4)), shape.open.filter { it.y == 3 })
        // Row 1 touches the wall, so its ends count as wall; row 2 doesn't.
        assertEquals(listOf(SeenFootprint.Run(1, 0, 0), SeenFootprint.Run(1, 4, 4)), shape.walls.filter { it.y == 1 })
        assertEquals(listOf(SeenFootprint.Run(2, 0, 0), SeenFootprint.Run(2, 4, 4)), shape.open.filter { it.y == 2 })
    }
}
