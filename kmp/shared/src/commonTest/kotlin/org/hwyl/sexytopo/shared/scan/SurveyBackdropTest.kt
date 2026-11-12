package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord2D
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import org.hwyl.sexytopo.shared.model.sketch.Colour
import org.hwyl.sexytopo.shared.model.sketch.PathDetail
import org.hwyl.sexytopo.shared.survey.TestSurveys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SurveyBackdropTest {

    @Test
    fun theBackdropIsThePlanAsTheSketchKeepsIt() {
        val survey = TestSurveys.createStraightNorth()
        survey.getSketch(Projection2D.PLAN).pathDetails.add(
            PathDetail(listOf(Coord2D(1f, -1f), Coord2D(1f, -4f)), Colour.BLUE),
        )

        val backdrop = SurveyBackdrop.of(survey)

        assertEquals(3, backdrop.plan.legs.size)
        assertEquals(survey.getAllLegs().count { !it.hasDestination() }, backdrop.plan.splays.size)
        // Station 4 is fifteen metres north, which the plan keeps as minus fifteen.
        assertEquals(Coord2D(0f, -15f), backdrop.plan.stations["4"])
        assertEquals(Colour.BLUE, backdrop.plan.lines.single().colour)
        assertTrue(backdrop.elevation.lines.isEmpty())
    }

    @Test
    fun aPointAboveTheCentrelineIsAboveItOnTheElevation() {
        val backdrop = SurveyBackdrop.of(TestSurveys.createStraightNorth())

        // Halfway along leg 1-2, a metre up: 2.5 m along the unrolled centreline, and up, which
        // the sketch keeps as minus.
        val at = assertNotNull(backdrop.toElevation(Coord3D(0f, 2.5f, 1f)))

        assertEquals(2.5f, at.x, 0.01f)
        assertEquals(-1f, at.y, 0.01f)
    }

    @Test
    fun keepingTheDrawingTakesTheNewCentrelineAndTheOldLines() {
        val survey = TestSurveys.createStraightNorth()
        survey.getSketch(Projection2D.PLAN).pathDetails.add(PathDetail(listOf(Coord2D(1f, -1f), Coord2D(1f, -4f)), Colour.BLUE))
        val opened = SurveyBackdrop.of(survey)
        survey.getSketch(Projection2D.PLAN).pathDetails.clear()

        val later = SurveyBackdrop.of(survey).keepingDrawingOf(opened)

        assertEquals(1, later.plan.lines.size)
        assertEquals(3, later.plan.legs.size)
    }

    @Test
    fun twoMarkedStationsPlaceTheScanAndOneDoesNot() {
        val backdrop = SurveyBackdrop.of(TestSurveys.createStraightNorth())
        // The scan's frame turned a quarter: the survey's north is the scan's east.
        val one = StationTouch("1", Coord3D(0f, 0f, 0f))
        val two = StationTouch("2", Coord3D(5f, 0f, 0f))

        assertNull(livePlacement(listOf(one), backdrop))
        val placement = assertNotNull(livePlacement(listOf(one, two), backdrop))

        val placed = placement.place(Coord3D(5f, 0f, 0f))
        assertEquals(0f, placed.x, 0.01f)
        assertEquals(5f, placed.y, 0.01f)
    }

    @Test
    fun aStationMarkedAgainIsPlacedByItsLatestMark() {
        val backdrop = SurveyBackdrop.of(TestSurveys.createStraightNorth())
        val marks =
            listOf(
                StationTouch("1", Coord3D(0f, 3f, 0f)), // a bad early mark, since corrected
                StationTouch("2", Coord3D(0f, 5f, 0f)),
                StationTouch("1", Coord3D(0f, 0f, 0f)),
            )

        val placement = assertNotNull(livePlacement(marks, backdrop))

        assertEquals(0f, placement.place(Coord3D(0f, 0f, 0f)).y, 0.01f)
    }
}

class StationGuessTest {

    private val backdrop = SurveyBackdrop.of(TestSurveys.createStraightNorth())

    @Test
    fun oneMarkAndTheCompassAreEnoughToGuessWhereTheSurveyorIs() {
        // The scan's frame is ARKit's, north along y, so one mark at 1 places it near enough.
        val placement = assertNotNull(guessPlacement(listOf(StationTouch("1", Coord3D(0f, 0f, 0f))), backdrop))

        assertEquals("2", nearestStation(backdrop, placement, Coord3D(0f, 4f, 0f), null, justMarked = "1"))
    }

    @Test
    fun whereTheCrosshairIsWinsOverWhereThePhoneIs() {
        val placement = assertNotNull(guessPlacement(listOf(StationTouch("1", Coord3D(0f, 0f, 0f))), backdrop))

        // Standing nearer 2, but aiming at 3.
        val guess = nearestStation(backdrop, placement, Coord3D(0f, 6f, 0f), Coord3D(0f, 9.5f, 0f), justMarked = "1")

        assertEquals("3", guess)
    }

    @Test
    fun theStationJustMarkedIsNeverTheGuessAndNothingFarAwayIs() {
        val placement = assertNotNull(guessPlacement(listOf(StationTouch("1", Coord3D(0f, 0f, 0f))), backdrop))

        assertNull(nearestStation(backdrop, placement, Coord3D(0f, 0.5f, 0f), null, justMarked = "1"))
    }
}

class UpcomingStationsTest {

    @Test
    fun theNextNamesAreTheOnesTheInstrumentWillGive() {
        val survey = TestSurveys.createStraightNorth()

        assertEquals(listOf("5", "6", "7"), upcomingStationNames(survey))
    }

    @Test
    fun namesAlreadyUsedAreSkipped() {
        val survey = TestSurveys.createStraightNorth()
        survey.activeStation = survey.getStationByName("2")!!

        assertEquals(listOf("5", "6"), upcomingStationNames(survey, 2))
    }
}
