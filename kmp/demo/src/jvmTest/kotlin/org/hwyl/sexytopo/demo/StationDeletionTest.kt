package org.hwyl.sexytopo.demo

import org.hwyl.sexytopo.shared.demo.ExampleSurvey
import org.hwyl.sexytopo.shared.io.store.InMemoryFileStore
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import org.hwyl.sexytopo.shared.model.survey.Leg
import org.hwyl.sexytopo.shared.scan.PlacementMode
import org.hwyl.sexytopo.shared.scan.StationTouch
import org.hwyl.sexytopo.shared.scan.SurveyFrame
import org.hwyl.sexytopo.shared.scan.WallScan
import org.hwyl.sexytopo.shared.survey.SurveyBuilder
import org.hwyl.sexytopo.shared.survey.SurveyUpdater
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * What went wrong in Goat Church Cavern: a station deleted and shot again took the old one's name,
 * and the marks and sticker made on the old one went on to mean the new.
 */
class StationDeletionTest {

    private val store = InMemoryFileStore()

    private fun cave(): DemoState {
        val state =
            DemoState(
                exampleSurvey = ExampleSurvey.create(),
                initialProjection = Projection2D.PLAN,
                initialSystemDark = false,
                initialTool = null,
                initialMode = SurveyMode.LIVE,
                initialScreen = Screen.SKETCH,
                library = SurveyLibrary(store),
            )
        state.newSurvey("Cave")
        for ((distance, azimuth) in listOf(6f to 20f, 6f to 80f, 5f to 30f, 7f to 120f)) {
            SurveyBuilder.updateWithNewStation(state.liveSurvey, Leg(distance, azimuth, 0f))
            state.noteStationCreated()
        }
        state.saveLiveSurvey()
        return state
    }

    /** A scan marking 3, 4 and 5 where the survey has them. */
    private fun scanOfThreeToFive(state: DemoState): WallScan {
        val at = SurveyFrame(state.liveSurvey).stationPositions
        val touches = listOf("3", "4", "5").map { StationTouch(it, at.getValue(it)) }
        return WallScan(emptyList(), emptyList(), touches, emptyList(), emptyList(), "3")
    }

    @Test
    fun aDeletedStationsMarksAndStickersDontGoToOneShotAgainUnderItsName() {
        val state = cave()
        state.addWallScan(scanOfThreeToFive(state))
        val record = state.wallScans.single()
        state.stickers.pair(36, "5")
        state.stickersChanged()

        // Deleted, as from the station menu.
        SurveyUpdater.deleteStation(state.liveSurvey, state.liveSurvey.getStationByName("5")!!)
        state.noteSketchEdited()

        assertEquals(listOf("3", "4", "5 (deleted)"), record.effectiveTouches().map { it.stationName })
        assertTrue(state.stickers.all.isEmpty(), "the sticker on it freed")
        assertTrue(assertNotNull(state.notice).contains("Station 5 deleted"), state.notice)

        // Shot again, somewhere else, and given the name back.
        SurveyBuilder.updateWithNewStation(state.liveSurvey, Leg(9f, 300f, 0f))
        state.noteStationCreated()
        assertEquals("5", state.liveSurvey.activeStation.name)

        assertEquals(listOf("3", "4", "5 (deleted)"), record.effectiveTouches().map { it.stationName }, "the old mark stays aside")
        val result = assertNotNull(record.result)
        assertEquals(PlacementMode.ANCHORED, result.mode)
        assertTrue(result.residuals.all { (_, metres) -> metres < 0.05f }, "placed by 3 and 4 alone: ${result.residuals}")
    }

    @Test
    fun aSetAsideMarkCanBeNamedAgainByHand() {
        val state = cave()
        state.addWallScan(scanOfThreeToFive(state))
        val record = state.wallScans.single()
        SurveyUpdater.deleteStation(state.liveSurvey, state.liveSurvey.getStationByName("5")!!)
        state.noteSketchEdited()

        // As the review panel's picker does.
        record.review.renamedTouches[2] = "4"
        state.rebuildWallScan(record)

        assertEquals("4", record.effectiveTouches()[2].stationName)
    }

    @Test
    fun undoingTheLastLegIsADeletionToo() {
        val state = cave()
        state.addWallScan(scanOfThreeToFive(state))
        val record = state.wallScans.single()

        state.liveSurvey.undoAddLeg()
        state.noteSketchEdited()

        assertEquals("5 (deleted)", record.effectiveTouches()[2].stationName)
    }

    @Test
    fun aRenameIsFollowed() {
        val state = cave()
        state.addWallScan(scanOfThreeToFive(state))
        val record = state.wallScans.single()

        SurveyUpdater.renameStation(state.liveSurvey, state.liveSurvey.getStationByName("4")!!, "4a")
        state.noteSketchEdited()

        assertEquals(listOf("3", "4a", "5"), record.effectiveTouches().map { it.stationName })
    }
}
