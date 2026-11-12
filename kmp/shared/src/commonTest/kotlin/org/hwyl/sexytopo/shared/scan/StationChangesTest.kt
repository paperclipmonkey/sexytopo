package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.survey.Leg
import org.hwyl.sexytopo.shared.model.survey.Survey
import org.hwyl.sexytopo.shared.survey.SurveyUpdater
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Marks and stickers kept with the stations they were made on, through deletes and renames. */
class StationChangesTest {

    private fun survey(): Survey {
        val survey = Survey()
        repeat(2) { SurveyUpdater.updateWithNewStation(survey, Leg(4f, 90f, 0f)) }
        return survey
    }

    private fun record(vararg stations: String) =
        WallScanRecord("1", WallScan(emptyList(), emptyList(), stations.mapIndexed { i, s -> StationTouch(s, Coord3D(i.toFloat(), 0f, 0f)) }, emptyList(), emptyList(), null))

    @Test
    fun aStationDeletedAndShotAgainUnderItsNameIsADifferentStation() {
        val survey = survey()
        val snapshot = StationSnapshot.of(survey)
        SurveyUpdater.deleteStation(survey, survey.getStationByName("3")!!)
        SurveyUpdater.updateWithNewStation(survey, Leg(2f, 0f, 0f))
        assertEquals("3", survey.getAllStations().last().name, "the name comes back")

        val changes = snapshot.changesIn(survey)

        assertEquals(setOf("3"), changes.deleted)
        assertTrue(changes.renamed.isEmpty())
    }

    @Test
    fun theDeletedStationsMarksAreSetAsideAndTheOthersKept() {
        val survey = survey()
        val snapshot = StationSnapshot.of(survey)
        val scan = record("2", "3", "3")
        SurveyUpdater.deleteStation(survey, survey.getStationByName("3")!!)

        val changed = snapshot.changesIn(survey).applyTo(listOf(scan, record("1", "2")))

        assertEquals(listOf(scan), changed)
        assertEquals(listOf("2", "3 (deleted)", "3 (deleted)"), scan.effectiveTouches().map { it.stationName })
        assertTrue(StationChanges.isSetAside(scan.effectiveTouches()[1].stationName))
    }

    @Test
    fun aRenamedStationsMarksAndStickersFollowIt() {
        val survey = survey()
        val snapshot = StationSnapshot.of(survey)
        val scan = record("2", "3")
        val stickers = StickerPairings(mapOf(7 to "3", 8 to "2"))
        SurveyUpdater.renameStation(survey, survey.getStationByName("3")!!, "3a")

        val changes = snapshot.changesIn(survey)
        changes.applyTo(listOf(scan))
        changes.applyTo(stickers)

        assertEquals(mapOf("3" to "3a"), changes.renamed)
        assertEquals(listOf("2", "3a"), scan.effectiveTouches().map { it.stationName })
        assertEquals(mapOf(7 to "3a", 8 to "2"), stickers.all)
    }

    @Test
    fun stickersOnADeletedStationAreFreed() {
        val survey = survey()
        val snapshot = StationSnapshot.of(survey)
        val stickers = StickerPairings(mapOf(36 to "3", 8 to "2"))
        SurveyUpdater.deleteStation(survey, survey.getStationByName("3")!!)

        assertTrue(snapshot.changesIn(survey).applyTo(stickers))

        assertEquals(mapOf(8 to "2"), stickers.all)
    }

    @Test
    fun deletingAStationDeletesEverythingBeyondItToo() {
        val survey = survey()
        val snapshot = StationSnapshot.of(survey)
        SurveyUpdater.deleteStation(survey, survey.getStationByName("2")!!)

        assertEquals(setOf("2", "3"), snapshot.changesIn(survey).deleted)
    }

    @Test
    fun nothingChangedIsNothing() {
        val survey = survey()
        val snapshot = StationSnapshot.of(survey)
        SurveyUpdater.updateWithNewStation(survey, Leg(2f, 0f, 0f))

        assertTrue(snapshot.changesIn(survey).isEmpty, "a new station is no change to the old ones")
    }
}
