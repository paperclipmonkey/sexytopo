package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.io.export.Th2Exporter
import org.hwyl.sexytopo.shared.io.export.TherionExport
import org.hwyl.sexytopo.shared.io.export.XviExporter
import org.hwyl.sexytopo.shared.io.export.SvgExporter
import org.hwyl.sexytopo.shared.model.graph.Coord2D
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import org.hwyl.sexytopo.shared.model.sketch.Colour
import org.hwyl.sexytopo.shared.model.sketch.PathDetail
import org.hwyl.sexytopo.shared.model.survey.Leg
import org.hwyl.sexytopo.shared.model.survey.Survey
import org.hwyl.sexytopo.shared.survey.SurveyUpdater
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A made-up canyon, as in Swildon's: eight metres east, a floor a metre wide to walk along, and
 * either side a shelf 0.8 m up, a metre wide, before the walls. Walked along the bottom.
 */
class RockLedgesTest {

    private val step = 0.04f

    private val rock: List<Coord3D> = buildList {
        var x = 0f
        while (x <= 8f) {
            var y = -2f
            while (y <= 2f) {
                // The canyon floor, then the shelves.
                add(Coord3D(x, y, if (abs(y) <= 0.5f) 0f else 0.8f))
                add(Coord3D(x, y, 2.5f))
                y += step
            }
            var z = 0f
            while (z <= 0.8f) {
                add(Coord3D(x, 0.5f, z))
                add(Coord3D(x, -0.5f, z))
                z += step
            }
            z = 0.8f
            while (z <= 2.5f) {
                add(Coord3D(x, 2f, z))
                add(Coord3D(x, -2f, z))
                z += step
            }
            x += step
        }
    }
    private val walk = (0..80).map { Coord3D(it / 10f, 0f, 1.4f) }
    private val legs = listOf(SurveyLeg(Coord3D(0f, 0f, 1.4f), Coord3D(8f, 0f, 1.4f)))
    private val drawing = RockDrawer.draw(listOf(PlacedScan(rock, walk)), legs)

    @Test
    fun bothLedgesAreFoundAlongTheCanyon() {
        val ledges = drawing.steps.filter { s -> s.line.maxOf { it.x } - s.line.minOf { it.x } > 3f }
        assertEquals(ledges.size, drawing.steps.size, "only the two ledges: ${drawing.steps.map { s -> s.line.map { "${it.x},${it.y}" } }}")
        assertEquals(2, ledges.size, "ledges: ${drawing.steps.map { s -> s.line.map { "${it.x},${it.y}" } }}")
        for (ledge in ledges) {
            assertTrue(ledge.line.all { abs(abs(it.y) - 0.5f) < 0.2f }, "at the canyon's edge")
            assertTrue(abs(ledge.dropMetres - 0.8f) < 0.15f, "0.8 m high: ${ledge.dropMetres}")
            assertFalse(ledge.isPitch)
            assertFalse(ledge.isBorder)
        }
    }

    @Test
    fun eachLedgeHasTheCanyonOnItsLeft() {
        // Therion ticks a step on the left of its direction: the low side, the canyon.
        for (ledge in drawing.steps) {
            val a = ledge.line.first()
            val b = ledge.line.last()
            val leftY = (b.x - a.x) // the left of a line heading east is north, of one heading west south
            val canyonSide = -a.y // the canyon is towards y = 0
            assertTrue(leftY * canyonSide > 0, "ledge at y ${a.y} runs ${a.x} to ${b.x}")
        }
    }

    @Test
    fun theWallsAreTheOuterEdgesNotTheCanyonEdges() {
        // Every 5 cm along each wall, away from the corridor's square ends, which smoothing rounds.
        val walls = drawing.walls.flatMap { wall ->
            wall.zipWithNext().flatMap { (a, b) -> (0 until 20).map { i -> val t = i / 20f; Coord3D(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z) } }
        }.filter { it.x in 2f..6f }
        assertTrue(walls.isNotEmpty())
        assertTrue(walls.all { abs(it.y) > 1.7f }, "a wall drawn inside the passage")
    }

    @Test
    fun theFloorContoursBunchAtTheLedges() {
        // Every level along both ledges, one over another where the face is upright.
        val long = drawing.floorContours.filter { (_, line) -> line.maxOf { it.x } - line.minOf { it.x } > 5f }
        assertEquals(6, long.size)
        assertTrue(long.all { (_, line) -> line.all { abs(abs(it.y) - 0.55f) < 0.1f } }, "a contour away from the ledges")
    }

    @Test
    fun theContoursHaveAnXviOfTheirOwnBehindTheScrap() {
        val survey = Survey()
        SurveyUpdater.updateWithNewStation(survey, Leg(8f, 90f, 0f))
        val frame = SurveyFrame(survey)
        survey.planSketch.pathDetails.add(PathDetail(listOf(Coord2D(0f, 0f), Coord2D(1f, 1f)), Colour.BLACK))
        RockDrawingWriter.write(survey, frame, drawing)
        assertTrue(RockDrawingWriter.hasFloorContours(survey.planSketch))

        val projection = Projection2D.PLAN
        val space = projection.project(survey)
        val scale = SvgExporter.SCALE.toFloat()
        val grid = SvgExporter.addBorder(SvgExporter.exportFrame(survey, projection)).scale(scale)
        val main = XviExporter.export(survey.planSketch, space, scale, grid)
        val floor = XviExporter.export(survey.planSketch, space, scale, grid, floorContours = true)
        val contourColour = survey.planSketch.pathDetails.first { it.scanId == RockDrawingWriter.FLOOR_ID && it.colour != Colour.GREY }.colour.toString()
        assertFalse(main.contains(contourColour), "contours in the drawing's own XVI, for a converter to read")
        assertTrue(floor.contains(contourColour))
        assertFalse(floor.contains("BLACK"), "the drawing in the contours' XVI")

        val therion = TherionExport.DEFAULT
        val th2 = Th2Exporter.export(
            survey = survey,
            projection = projection,
            innerFrame = SvgExporter.exportFrame(survey, projection).scale(scale),
            outerFrame = grid,
            scale = scale,
            options = therion.th2Options(therion.xviReference(survey.name, projection), projection, therion.floorXviReference(survey.name, projection)),
        )
        assertEquals(2, Regex("xth_me_image_insert").findAll(th2).count())
        assertTrue(th2.contains(therion.floorXviReference(survey.name, projection)))
        assertFalse(th2.contains("line floor-step"), "ledges found in the rock are a reference, not the drawing")
        assertFalse(th2.contains("line rock-border"), "nor boulders")
        assertFalse(th2.lines().any { it.startsWith("line") && it.contains("rock-floor") })
    }
}

