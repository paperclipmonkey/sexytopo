package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.survey.Leg
import org.hwyl.sexytopo.shared.model.survey.Survey
import org.hwyl.sexytopo.shared.survey.SurveyUpdater
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A mark that disagrees with the survey, found and left out. The numbers are real: the survey of a
 * house's ground floor as it was typed in, and the three marks from the third lap scanned round it.
 * Every lap agreed on the marks' shape to within four centimetres; the survey's leg from 3 to 4
 * had a compass reading 28 degrees out.
 */
class DisagreeingMarkTest {

    private fun house(legThreeToFourAzimuth: Float = 117.3f): Survey {
        val survey = Survey()
        SurveyUpdater.updateWithNewStation(survey, Leg(1.65f, 122.4f, 41.8f))
        SurveyUpdater.updateWithNewStation(survey, Leg(2.3f, 209.5f, -3.4f))
        SurveyUpdater.updateWithNewStation(survey, Leg(4.55f, legThreeToFourAzimuth, 0f))
        return survey
    }

    private val lapThree =
        listOf(
            StationTouch("1", Coord3D(0.07f, 0.01f, -0.4f)),
            StationTouch("2", Coord3D(0.9f, -1.02f, 0.83f)),
            StationTouch("4", Coord3D(3.42f, -3.96f, 0.68f)),
        )

    @Test
    fun theMarkOnTheBadLegIsLeftOutAndNamed() {
        val positions = SurveyFrame(house()).stationPositions

        val (anchored, leftOut) = assertNotNull(StationAnchoring.solveLeavingOutDisagreement(lapThree, positions, 0f))

        assertEquals("4", assertNotNull(leftOut).stationName)
        // Placed by 1 and 2 alone, the 28 degree bend counts in full over the five metres to 4.
        assertTrue(leftOut.metres in 1.5f..2.5f, "${leftOut.metres}")
        assertTrue(anchored.worstResidual < 0.1f, "the other two fit to ${anchored.worstResidual}")
    }

    @Test
    fun withTheLegCorrectedNothingIsLeftOut() {
        // The bearing the scans imply for 3 to 4, with the distance as taped.
        val positions = SurveyFrame(house(legThreeToFourAzimuth = 89.3f)).stationPositions

        val (anchored, leftOut) = assertNotNull(StationAnchoring.solveLeavingOutDisagreement(lapThree, positions, 0f))

        assertNull(leftOut)
        assertTrue(anchored.worstResidual < StationAnchoring.DISAGREEING_METRES, "${anchored.worstResidual}")
    }

    @Test
    fun theScanSaysWhichLegToCheck() {
        val survey = house()
        val record = WallScanRecord("3", WallScan(emptyList(), emptyList(), lapThree, emptyList(), emptyList(), "1"))

        val report = WallScanApplier.rebuild(survey, record)

        assertEquals(PlacementMode.ANCHORED, report.mode)
        assertEquals("4", record.result!!.leftOut)
        assertTrue(report.message.contains("check the legs to 4"), report.message)
        assertTrue(record.result!!.residuals.toMap().getValue("4") > 1f, "the left-out mark still says how far out it is")
    }

    @Test
    fun twoMarksThatAgreeAreKept() {
        val positions = SurveyFrame(house()).stationPositions

        val (_, leftOut) = assertNotNull(StationAnchoring.solveLeavingOutDisagreement(lapThree.take(2), positions, 0f))

        assertNull(leftOut)
    }

    @Test
    fun twoMarksALittleOutAreBothKept() {
        val positions = SurveyFrame(house()).stationPositions

        // 3.9 m apart where the legs, with the bad one, say 5.0: likelier the leg than the mark.
        val (_, leftOut) = assertNotNull(StationAnchoring.solveLeavingOutDisagreement(listOf(lapThree[1], lapThree[2]), positions, 0f))

        assertNull(leftOut)
    }
}
