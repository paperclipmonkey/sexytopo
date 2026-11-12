package org.hwyl.sexytopo.shared.scan

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Real walks, recorded on an iPhone 17 Pro and replayed through the jump guard.
 *
 * Each recording in `resources/scans` is a loop: a station marked at the start and the same
 * station marked again at the end, with the depth maps left out (`RawScanLog.withoutDepth`) so it
 * is small enough to keep here. However the walk went in between, the two marks are of one spot,
 * so how far apart the guard puts them is the measure of whether it helped. Every recording
 * added is a new case for every setting tried, which is how the guard's thresholds are meant to
 * be chosen: against walks, not against guesses.
 *
 * JVM-only because the recordings are files.
 */
class RecordedLoopsTest {

    private fun recordings(): List<Pair<String, List<RawScanLog.Record>>> {
        val folder = File(assertNotNull(javaClass.classLoader.getResource("scans")).toURI())
        return folder.listFiles { file -> file.name.endsWith(".raw") }!!
            .sortedBy { it.name }
            .map { it.name to RawScanLog.decode(it.readBytes()).second }
    }

    /**
     * Thirteen laps of a house walked normally, about a minute each, close to between half a
     * centimetre and 12.8 cm. None had a relocalisation in it, so these say nothing yet about
     * undoing a big jump; what they do say is that ARKit on its own closes a minute's walk to
     * centimetres, and that the guard must leave such a walk alone.
     */
    @Test
    fun everyNormalLoopClosesWithTheGuardAsItIs() {
        val loops = recordings().filter { it.first.startsWith("house-loop-") }
        assertEquals(13, loops.size)
        for ((name, records) in loops) {
            val result = JumpReplay.replay(records)
            val worst = assertNotNull(result.worst, "$name marks no station twice")
            assertTrue(worst < CLOSES_WITHIN_METRES, "$name closes to $worst m with jumps ${result.jumps}")
        }
    }

    /**
     * The first loop: a 15 cm snap in one frame while the phone was held steady, ARKit correcting
     * its own drift. Undone as a jump it opened the loop to 16.5 cm; left in, it closes to 2.4.
     * This is the case that raised the guard's floor to half a metre.
     */
    @Test
    fun theFirstLoopsDriftCorrectionIsNotTakenForAJump() {
        val records = recordings().first { it.first == "house-loop-1.raw" }.second

        val asIs = JumpReplay.replay(records)
        val tooKeen = JumpReplay.replay(records, JumpGuard(minimumJump = 0.12f))

        assertEquals(0.024f, asIs.worst!!, 0.005f)
        assertTrue(asIs.jumps.isEmpty())
        assertEquals(0.165f, tooKeen.worst!!, 0.01f)
        assertEquals(1, tooKeen.jumps.size)
    }

    /**
     * The same walk taken erratically on purpose, backwards and back and forth over bits of wall:
     * it drifts, smoothly, to 37 cm by the end, and nothing in it is a jump. Its first half sits
     * within a few centimetres of the other laps and its second half up to half a metre away;
     * spreading the closure over time or distance walked, or bending it onto the survey's stations,
     * was tried against these laps and helped nothing, which is why none of them is done. What is
     * done is to say so: see `WallScanRecord.closures`.
     */
    @Test
    fun anErraticWalkDriftsAndTheGuardRightlyLeavesItAlone() {
        val (_, records) = recordings().single { it.first == "house-stress-loop.raw" }

        val result = JumpReplay.replay(records)

        assertTrue(result.jumps.isEmpty())
        assertEquals(0.37f, result.worst!!, 0.02f)
    }

    /** The first fourteen walks, each a single lap with nothing done to the phone. */
    private fun laps() = recordings().filter { it.first.startsWith("house-loop-") || it.first == "house-stress-loop.raw" }

    /** On none of the laps does the guard move anything: there was nothing to correct. */
    @Test
    fun theGuardLeavesGoodWalksAlone() {
        for ((name, records) in laps()) {
            assertTrue(JumpReplay.replay(records).jumps.isEmpty(), "$name had a jump taken out")
        }
    }

    /**
     * The settings that were tried and dropped, against the same walks. A floor of 12 cm with a
     * limit of a metre a second takes ARKit's own drift corrections for jumps on three of the
     * fourteen laps: two good ones open from under 3 cm to over 13, and the erratic one from 37 to
     * 45.
     */
    @Test
    fun tighterSettingsWouldHaveMadeGoodLapsWorse() {
        // A guard for each walk: it carries the walk's own correction, and one walk's must not
        // leak into the next.
        fun keen() = JumpGuard(maximumSpeed = 1f, minimumJump = 0.12f)
        val hurt =
            laps().filter { (_, records) ->
                val asIs = JumpReplay.replay(records).worst!!
                val tried = JumpReplay.replay(records, keen()).worst!!
                tried > asIs + 0.05f
            }.map { it.first }

        assertEquals(listOf("house-loop-1.raw", "house-loop-5.raw", "house-stress-loop.raw"), hurt.sorted())
    }

    /**
     * Eight laps in one scan, six minutes and seventy metres, stations 1 and 2 marked on every
     * lap and three stalactites stamped on two of them. Station 1 closes to 3 cm and 2 to 12: a
     * longer walk drifts no worse than one lap, because ARKit recognises where it has been. The
     * stalactites come back to within a few centimetres of where they were stamped before.
     */
    @Test
    fun eightLapsInOneScanCloseAsWellAsOne() {
        val (_, records) = recordings().single { it.first == "house-eight-laps.raw" }

        val result = JumpReplay.replay(records)

        assertTrue(result.jumps.isEmpty())
        assertEquals(setOf("1", "2"), result.closures.map { it.station }.toSet())
        assertTrue(result.worst!! < CLOSES_WITHIN_METRES, "closes to ${result.worst}")
        assertEquals(16, records.count { it is RawScanLog.Event && it.kind == RawScanLog.EventKind.MARK_AIM })
    }

    /**
     * The lens covered by hand partway round. ARKit said nothing was wrong, carried on with the
     * motion sensors alone, and jumped 2.8 m in a tenth of a second when it could see again:
     * the loop opens to 2 m. The guard takes the jump out and halves that, to a metre, but what
     * drifted while the lens was covered stays drifted, which is why the scanner now watches for
     * a blind camera itself rather than waiting for ARKit to say.
     */
    @Test
    fun aCoveredLensIsAJumpTheGuardHalvesButCannotUndo() {
        val (_, records) = recordings().single { it.first == "house-lens-covered.raw" }

        val guarded = JumpReplay.replay(records)
        val unguarded = JumpReplay.replay(records, JumpGuard(minimumJump = 1000f))

        assertEquals(1, guarded.jumps.size)
        assertEquals(2.77f, guarded.jumps.single(), 0.05f)
        assertEquals(1.99f, unguarded.worst!!, 0.05f)
        assertEquals(1.03f, guarded.worst!!, 0.05f)
    }

    /**
     * A dark room with the light on: ARKit said tracking was normal while its position ran off
     * from the phone by more every half second, to six hundred metres, and never came back. The
     * guard calls it a runaway within the first couple of seconds, which is when the scanner
     * starts ARKit's tracking again.
     */
    @Test
    fun aRunawayIsCalledWithinSeconds() {
        val (_, records) = recordings().single { it.first == "dark-room-runaway.raw" }

        val runaway = assertNotNull(JumpReplay.replay(records).runawayAt)

        assertTrue(runaway < 2.0, "called at $runaway s")
    }

    /** And no real walk, however it jumped, is taken for one. */
    @Test
    fun noOtherWalkIsCalledARunaway() {
        for ((name, records) in recordings().filter { it.first != "dark-room-runaway.raw" }) {
            assertNull(JumpReplay.replay(records).runawayAt, "$name was called a runaway")
        }
    }

    @Test
    fun aRecordingWithoutItsDepthKeepsEveryReadingAndEvent() {
        val folder = File(assertNotNull(javaClass.classLoader.getResource("scans")).toURI())
        val bytes = File(folder, "house-loop-1.raw").readBytes()
        val (header, records) = RawScanLog.decode(bytes)

        val (headerAgain, again) = RawScanLog.decode(RawScanLog.withoutDepth(bytes))

        assertEquals(header.json, headerAgain.json)
        assertEquals(records.size, again.size)
        assertEquals(records.count { it is RawScanLog.Event }, again.count { it is RawScanLog.Event })
        assertTrue(again.filterIsInstance<RawScanLog.Frame>().all { it.depths.isEmpty() })
        assertTrue(records.count { it is RawScanLog.Pose } > 400)
    }

    private companion object {
        /** Fifteen centimetres: the worst of the thirteen normal laps closed to 12.8. */
        const val CLOSES_WITHIN_METRES = 0.15f
    }
}
