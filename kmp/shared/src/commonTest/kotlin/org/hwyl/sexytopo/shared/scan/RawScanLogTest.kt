package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.io.store.InMemoryFileStore
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RawScanLogTest {

    private val pose = FloatArray(16) { if (it % 5 == 0) 1f else 0f }

    private fun frame(seconds: Double) =
        RawScanLog.Frame(
            seconds,
            RawScanLog.Tracking.LIMITED,
            pose,
            // Twelve, as ARKit pads them: the first phone recording lost every frame to insisting on nine.
            FloatArray(12) { it.toFloat() },
            1920,
            1440,
            256,
            192,
            2,
            floatArrayOf(1.5f, Float.NaN, 3.25f),
            byteArrayOf(2, 0, 1),
        )

    @Test
    fun everyKindOfRecordComesBackAsItWent() {
        val store = InMemoryFileStore()
        val recorder = RawScanRecorder(store, listOf("raw.bin"), "{\"survey\":\"Cave\"}", flushBytes = 1)
        recorder.frame(frame(10.5))
        recorder.pose(RawScanLog.Pose(10.6, RawScanLog.Tracking.NORMAL, pose, floatArrayOf(1f, 2f, 3f)))
        recorder.pose(RawScanLog.Pose(10.7, RawScanLog.Tracking.NOT_AVAILABLE, pose, null))
        recorder.event(RawScanLog.Event(10.8, RawScanLog.EventKind.MARK_AIM, "4"))
        recorder.flush()

        val (header, records) = RawScanLog.decode(store.readBytes(listOf("raw.bin"))!!)

        assertEquals("{\"survey\":\"Cave\"}", header.json)
        assertEquals(4, records.size)
        val f = assertIs<RawScanLog.Frame>(records[0])
        assertEquals(10.5, f.seconds)
        assertEquals(RawScanLog.Tracking.LIMITED, f.tracking)
        assertContentEquals(pose, f.pose)
        assertEquals(12, f.intrinsics.size)
        assertEquals(256, f.depthWidth)
        assertEquals(2, f.step)
        assertEquals(3.25f, f.depths[2])
        assertTrue(f.depths[1].isNaN())
        assertContentEquals(byteArrayOf(2, 0, 1), f.confidence)
        assertContentEquals(floatArrayOf(1f, 2f, 3f), assertIs<RawScanLog.Pose>(records[1]).hit)
        assertNull(assertIs<RawScanLog.Pose>(records[2]).hit)
        val e = assertIs<RawScanLog.Event>(records[3])
        assertEquals(RawScanLog.EventKind.MARK_AIM, e.kind)
        assertEquals("4", e.text)
    }

    @Test
    fun aRecordingCutShortIsReadToItsLastWholeRecord() {
        val bytes = RawScanLog.header("{}") + RawScanLog.frame(frame(1.0)) + RawScanLog.frame(frame(2.0))

        val (_, records) = RawScanLog.decode(bytes.copyOf(bytes.size - 7))

        assertEquals(1, records.size)
    }

    @Test
    fun somethingElseIsRefused() {
        assertFailsWith<IllegalArgumentException> { RawScanLog.decode(ByteArray(20) { 1 }) }
    }

    @Test
    fun theRecorderOnlyWritesWhenItsBufferFills() {
        val store = InMemoryFileStore()
        val recorder = RawScanRecorder(store, listOf("raw.bin"), "{}", flushBytes = 10_000)
        val headerOnly = store.readBytes(listOf("raw.bin"))!!.size
        recorder.event(RawScanLog.Event(1.0, RawScanLog.EventKind.PEN_DOWN, ""))

        assertEquals(headerOnly, store.readBytes(listOf("raw.bin"))!!.size)
        recorder.flush()
        assertTrue(store.readBytes(listOf("raw.bin"))!!.size > headerOnly)
    }
}
