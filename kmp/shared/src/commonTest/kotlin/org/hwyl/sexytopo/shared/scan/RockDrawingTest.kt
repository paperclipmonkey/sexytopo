package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.io.SketchJson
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
 * A made-up passage: ten metres east, four wide, two high, with a pillar near its start and the
 * floor dropping 0.8 m halfway along, walked down the middle with the phone at 1.4 m.
 */
class RockDrawingTest {

    private val step = 0.04f

    private fun floorAt(x: Float) = if (x < 5f) 0f else -0.8f

    private val rock: List<Coord3D> = buildList {
        var x = 0f
        while (x <= 10f) {
            var z = floorAt(x)
            // A notch in the north wall, 30 cm wide and 60 cm deep: too narrow to draw.
            val notch = x in 6f..6.3f
            while (z <= 2f) {
                add(Coord3D(x, if (notch) 2.6f else 2f, z))
                if (notch) {
                    add(Coord3D(x, 2.3f, floorAt(x)))
                    add(Coord3D(x, 2.3f, 2f))
                }
                add(Coord3D(x, -2f, z))
                z += step
            }
            var y = -2f
            while (y <= 2f) {
                add(Coord3D(x, y, floorAt(x)))
                add(Coord3D(x, y, 2f))
                y += step
            }
            x += step
        }
        // The step's face.
        var y = -2f
        while (y <= 2f) {
            var z = -0.8f
            while (z <= 0f) {
                add(Coord3D(5f, y, z))
                z += step
            }
            y += step
        }
        // A pillar 0.6 m square, floor to roof: big enough to draw. Anything under half a metre
        // is smoothed away, as a surveyor would leave it off.
        var z = 0f
        while (z <= 2f) {
            var a = 0f
            while (a <= 0.6f) {
                add(Coord3D(2.2f + a, 0.7f, z))
                add(Coord3D(2.2f + a, 1.3f, z))
                add(Coord3D(2.2f, 0.7f + a, z))
                add(Coord3D(2.8f, 0.7f + a, z))
                a += step
            }
            z += step
        }
    }

    private val walk = (0..100).map { Coord3D(it / 10f, 0f, 1.4f) }
    private val legs = listOf(SurveyLeg(Coord3D(0f, 0f, 1.4f), Coord3D(5f, 0f, 1.4f)), SurveyLeg(Coord3D(5f, 0f, 1.4f), Coord3D(10f, 0f, 1.4f)))
    private val drawing = RockDrawer.draw(listOf(PlacedScan(rock, walk)), legs)

    @Test
    fun theWallsAreDrawnWhereTheRockIsOnBothSides() {
        // Every 5 cm along each wall, not only the corners simplifying kept.
        val points = drawing.walls.flatMap { wall ->
            wall.zipWithNext().flatMap { (a, b) -> (0 until 20).map { i -> val t = i / 20f; Coord3D(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z) } }
        }.filter { it.x in 1f..9f }
        assertTrue(points.any { abs(it.y - 2f) < 0.15f }, "the north wall")
        assertTrue(points.any { abs(it.y + 2f) < 0.15f }, "the south wall")
        // Nothing drawn across the middle of the passage, where the phone walked.
        assertFalse(points.any { abs(it.y) < 0.5f && it.x in 3.5f..9f }, "a wall across the passage")
    }

    @Test
    fun aNotchTooNarrowToGoIntoIsSmoothedOver() {
        val north = drawing.walls.flatten().filter { it.x in 5.5f..6.8f && it.y > 0f }
        assertTrue(north.isNotEmpty())
        assertTrue(north.all { it.y < 2.25f }, "the wall goes into the notch: ${north.maxOf { it.y }}")
    }

    @Test
    fun eachWallIsOneLine() {
        // Two walls and the two open ends, one outline round the passage.
        assertTrue(drawing.walls.size <= 2, "${drawing.walls.size} pieces of wall")
    }

    @Test
    fun thePillarIsABoulder() {
        assertEquals(1, drawing.boulders.size)
        val centre = drawing.boulders.single()
        assertTrue(abs(centre.map { it.x }.average() - 2.5) < 0.15 && abs(centre.map { it.y }.average() - 1.0) < 0.15)
    }

    @Test
    fun theDropInTheFloorIsAStepNotAPitch() {
        val found = drawing.steps.filter { s -> s.line.all { abs(it.x - 5f) < 0.3f } && s.line.maxOf { it.y } - s.line.minOf { it.y } > 2f }
        assertEquals(1, found.size, "steps at ${drawing.steps.map { s -> s.line.map { it.x } }}")
        assertTrue(abs(found.single().dropMetres - 0.8f) < 0.15f)
        assertFalse(found.single().isPitch)
    }

    @Test
    fun theStepAcrossThePassageHasItsLowSideOnTheLeft() {
        val across = drawing.steps.single { s -> s.line.all { abs(it.x - 5f) < 0.3f } }
        // The floor drops going east: east must be on the line's left, so it runs north to south.
        assertTrue(across.line.last().y < across.line.first().y)
    }

    @Test
    fun theOpenEndsAreUnseenAndALead() {
        assertTrue(drawing.unseen.isNotEmpty())
        assertTrue(drawing.leads.isNotEmpty())
    }

    @Test
    fun theElevationHasTheFloorAndRoof() {
        val heights = drawing.roofAndFloor.flatten().filter { it.x in 0.5f..4.5f }.map { it.z }
        assertTrue(heights.any { abs(it) < 0.1f }, "the floor")
        assertTrue(heights.any { abs(it - 2f) < 0.1f }, "the roof")
        val beyond = drawing.roofAndFloor.flatten().filter { it.x in 5.5f..9.5f }.map { it.z }
        assertTrue(beyond.any { abs(it + 0.8f) < 0.1f }, "the floor below the step")
    }

    @Test
    fun aRuleNeverMovesALineMoreThanItsTolerance() {
        val line = (0..50).map { Coord3D(it / 10f, if (it % 2 == 0) 0.01f else -0.01f, 0f) }
        assertEquals(2, RockDrawer.simplify(line).size)
    }

    @Test
    fun theDrawingGoesOnTheSurveyAndComesOffLeavingHandDrawing() {
        val survey = Survey()
        SurveyUpdater.updateWithNewStation(survey, Leg(5f, 90f, 0f))
        SurveyUpdater.updateWithNewStation(survey, Leg(5f, 90f, 0f))
        val frame = SurveyFrame(survey)
        val hand = PathDetail(listOf(Coord2D(0f, 0f), Coord2D(1f, 1f)), Colour.BLACK)
        survey.planSketch.pathDetails.add(hand)

        val drawn = RockDrawingWriter.write(survey, frame, drawing).total
        assertTrue(drawn > 0)
        assertTrue(survey.planSketch.pathDetails.any { it.lineType == RockDrawingWriter.UNSEEN })
        assertTrue(survey.elevationSketch.pathDetails.isNotEmpty())

        // Drawn again, it replaces itself rather than piling up.
        assertEquals(drawn, RockDrawingWriter.write(survey, frame, drawing).total)
        assertEquals(drawn, ScanSketchWriter.countDrawnBy(survey, RockDrawingWriter.ID) + ScanSketchWriter.countDrawnBy(survey, RockDrawingWriter.FLOOR_ID))

        // Saved and opened again, the question marks are still known to be its own.
        survey.planSketch = SketchJson.parse(SketchJson.write(survey.planSketch, "test"), survey)
        RockDrawingWriter.remove(survey)
        assertEquals(0, ScanSketchWriter.countDrawnBy(survey, RockDrawingWriter.ID))
        assertTrue(survey.planSketch.textDetails.isEmpty())
        assertEquals(1, survey.planSketch.pathDetails.size, "the hand drawing stays")
    }

    @Test
    fun eachStationScannedRoundGetsACrossSectionOfTheRock() {
        val survey = Survey()
        SurveyUpdater.updateWithNewStation(survey, Leg(5f, 90f, 0f))
        SurveyUpdater.updateWithNewStation(survey, Leg(5f, 90f, 0f))
        val frame = SurveyFrame(survey)

        val drawn = RockDrawingWriter.write(survey, frame, drawing, listOf(PlacedScan(rock, walk)))

        assertEquals(3, drawn.sections)
        val first = survey.planSketch.crossSectionDetails.first()
        val outline = first.sketch.pathDetails.flatMap { it.path }
        // Square to a passage four metres wide: wall to wall across it.
        assertTrue(outline.maxOf { it.x } - outline.minOf { it.x } > 3.5f, "across: ${outline.map { it.x }}")
        assertTrue(outline.maxOf { it.y } - outline.minOf { it.y } in 1.7f..2.4f, "floor to roof: ${outline.map { it.y }}")
        assertTrue(outline.all { abs(it.x) < 2.3f }, "no spikes past the walls")
        assertTrue(first.position.y > 2f || first.position.y < -2f, "beside the passage, past its wall")
        val boxes = survey.planSketch.crossSectionDetails.map { d -> d.sketch.pathDetails.flatMap { it.path }.map { it + d.position } }
        for ((i, a) in boxes.withIndex()) for (b in boxes.drop(i + 1)) {
            assertTrue(a.maxOf { it.x } < b.minOf { it.x } || b.maxOf { it.x } < a.minOf { it.x } || a.maxOf { it.y } < b.minOf { it.y } || b.maxOf { it.y } < a.minOf { it.y }, "sections overlap")
        }

        // A station with a section drawn by hand keeps it.
        val station = first.station
        RockDrawingWriter.remove(survey)
        survey.planSketch.crossSectionDetails.add(org.hwyl.sexytopo.shared.model.sketch.CrossSectionDetail(Coord2D(0f, 9f), first.crossSection))
        assertEquals(2, RockDrawingWriter.write(survey, frame, drawing, listOf(PlacedScan(rock, walk))).sections)
        assertEquals(1, survey.planSketch.crossSectionDetails.count { it.station === station })
        RockDrawingWriter.remove(survey)
        survey.planSketch.crossSectionDetails.clear()
        assertTrue(survey.planSketch.crossSectionDetails.isEmpty())
    }
}
