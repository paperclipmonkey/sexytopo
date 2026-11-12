package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.io.store.FileStore

/**
 * Everything the phone saw during a wall scan, as it saw it: the raw material for working out how
 * to place, correct and close scans, which a finished scan cannot be.
 *
 * A finished scan holds results. Its rock is pooled into boxes with no time on them, its track has
 * had ARKit's jumps taken out, and nothing in it says which reading a mark or a pen hit came from.
 * That is right for a survey and useless for asking whether the jump correction should have done
 * something else, or for closing a loop by spreading its error back along the walk, which needs
 * every point tied to the moment it was seen. So alongside the scan the scanner writes this:
 *
 * - every frame it took rock from, twice a second: the time, ARKit's tracking state, the camera's
 *   full pose and intrinsics, and the depth map itself, thinned to every [step]th pixel, with its
 *   confidence, so the points can be rebuilt exactly as the scanner built them;
 * - every other camera reading, ten a second while Draw is held: time, tracking, pose, and where
 *   the crosshair met the rock, before any correction;
 * - every event, in order: marks, pen down and up, stamps, undo, the jumps the guard took out.
 *
 * Little-endian binary, one record after another behind a short header, so it can be appended
 * to as it happens and read by anything. [decode] reads it back.
 */
object RawScanLog {

    const val MAGIC = 0x57415253 // "SRAW", little-endian
    const val VERSION = 1

    /** ARKit's tracking state, as it reports it. */
    enum class Tracking { NORMAL, LIMITED, NOT_AVAILABLE }

    enum class EventKind {
        MARK_AIM,
        MARK_TOUCH,
        PEN_DOWN,
        PEN_UP,
        LINE_BREAK,
        STAMP,
        UNDO,
        JUMP,
        WALL,
        WATER,
        DONE,
        CANCEL,

        /** The scan so far handed over as one leg's piece, on marking the station at its end. */
        PIECE,
        PAINT_DOWN,
        PAINT_UP,
        KIND,
        TAB,

        /**
         * What the camera could see, every sample: ARKit's feature points this frame and its
         * estimate of the light, as "features,lux". ARKit's own tracking state stayed normal with
         * the lens covered, so these are what says the camera is blind; recorded so the threshold
         * can be set from caves rather than guessed.
         */
        SEEING,

        /** A station marked by its sticker coming into view; see StationStickers. */
        STICKER,
    }

    sealed class Record {
        abstract val seconds: Double
    }

    /** A frame the scanner took rock from: enough to rebuild every point it gave. */
    class Frame(
        override val seconds: Double,
        val tracking: Tracking,
        /** Column-major, as ARKit gives it: camera to world, world y up and z south. */
        val pose: FloatArray,
        /** As the platform gives them; on iOS a 3x3 matrix in three padded columns of four. */
    val intrinsics: FloatArray,
        val imageWidth: Int,
        val imageHeight: Int,
        val depthWidth: Int,
        val depthHeight: Int,
        val step: Int,
        /** Metres, row by row, every [step]th pixel of every [step]th row. NaN where there was none. */
        val depths: FloatArray,
        /** ARKit's 0 to 2 for each depth, or empty when it gave none. */
        val confidence: ByteArray,
    ) : Record()

    /** A camera reading with no depth kept: the pen, an aim, a stamp. */
    class Pose(
        override val seconds: Double,
        val tracking: Tracking,
        val pose: FloatArray,
        /** Where the crosshair met the rock, survey axes, before any jump was taken out. */
        val hit: FloatArray?,
    ) : Record()

    class Event(override val seconds: Double, val kind: EventKind, val text: String) : Record()

    /** The header: free text, as JSON, about the scan and the device. */
    class Header(val json: String)

    fun header(json: String): ByteArray =
        Bytes().apply {
            int(MAGIC)
            int(VERSION)
            string(json)
        }.toByteArray()

    fun frame(record: Frame): ByteArray =
        Bytes().apply {
            byte('F'.code)
            double(record.seconds)
            byte(record.tracking.ordinal)
            floats(record.pose, POSE_FLOATS)
            // As many as the platform gives: ARKit's 3x3 comes padded to 12, columns of four.
            int(record.intrinsics.size)
            for (value in record.intrinsics) float(value)
            int(record.imageWidth)
            int(record.imageHeight)
            int(record.depthWidth)
            int(record.depthHeight)
            int(record.step)
            int(record.depths.size)
            for (depth in record.depths) float(depth)
            int(record.confidence.size)
            bytes(record.confidence)
        }.toByteArray()

    fun pose(record: Pose): ByteArray =
        Bytes().apply {
            byte('P'.code)
            double(record.seconds)
            byte(record.tracking.ordinal)
            floats(record.pose, POSE_FLOATS)
            val hit = record.hit
            byte(if (hit == null) 0 else 1)
            if (hit != null) floats(hit, 3)
        }.toByteArray()

    fun event(record: Event): ByteArray =
        Bytes().apply {
            byte('E'.code)
            double(record.seconds)
            byte(record.kind.ordinal)
            string(record.text)
        }.toByteArray()

    /**
     * The header and every whole record. A log cut short by the app stopping mid-write is read up
     * to its last whole record rather than refused: the end of a recording is the part most
     * likely to be cut, and everything before it is still good.
     */
    fun decode(bytes: ByteArray): Pair<Header, List<Record>> {
        val reader = Reader(bytes)
        require(reader.int() == MAGIC) { "not a raw scan recording" }
        require(reader.int() <= VERSION) { "a recording from a later version" }
        val header = Header(reader.string())
        val records = mutableListOf<Record>()
        while (reader.remaining > 0) {
            val record = runCatching { reader.record() }.getOrNull() ?: break
            records += record
        }
        return header to records
    }

    /**
     * The same recording with the depth maps left out: every reading, pose and event kept, at a
     * hundredth of the size. What goes into the repository as a test fixture, since replaying the
     * walk needs the camera and not the rock.
     */
    fun withoutDepth(bytes: ByteArray): ByteArray {
        val (header, records) = decode(bytes)
        val out = mutableListOf(header(header.json))
        for (record in records) {
            out +=
                when (record) {
                    is Frame -> frame(
                        Frame(
                            record.seconds,
                            record.tracking,
                            record.pose,
                            record.intrinsics,
                            record.imageWidth,
                            record.imageHeight,
                            record.depthWidth,
                            record.depthHeight,
                            record.step,
                            FloatArray(0),
                            ByteArray(0),
                        ),
                    )
                    is Pose -> pose(record)
                    is Event -> event(record)
                }
        }
        val joined = ByteArray(out.sumOf { it.size })
        var at = 0
        for (chunk in out) {
            chunk.copyInto(joined, at)
            at += chunk.size
        }
        return joined
    }

    private const val POSE_FLOATS = 16

    private fun Reader.record(): Record =
        when (byte().toChar()) {
            'F' -> Frame(
                seconds = double(),
                tracking = Tracking.entries[byte()],
                pose = floats(POSE_FLOATS),
                intrinsics = floats(int()),
                imageWidth = int(),
                imageHeight = int(),
                depthWidth = int(),
                depthHeight = int(),
                step = int(),
                depths = floats(int()),
                confidence = bytes(int()),
            )
            'P' -> {
                val seconds = double()
                val tracking = Tracking.entries[byte()]
                val pose = floats(POSE_FLOATS)
                val hit = if (byte() == 1) floats(3) else null
                Pose(seconds, tracking, pose, hit)
            }
            'E' -> Event(double(), EventKind.entries[byte()], string())
            else -> error("not a record")
        }

    /** A growable little-endian buffer. */
    private class Bytes {
        private var data = ByteArray(256)
        private var size = 0

        private fun room(more: Int) {
            if (size + more <= data.size) return
            data = data.copyOf(maxOf(data.size * 2, size + more))
        }

        fun byte(value: Int) {
            room(1)
            data[size++] = value.toByte()
        }

        fun int(value: Int) {
            room(4)
            for (shift in 0 until 32 step 8) data[size++] = (value shr shift).toByte()
        }

        fun long(value: Long) {
            room(8)
            for (shift in 0 until 64 step 8) data[size++] = (value shr shift).toByte()
        }

        fun float(value: Float) = int(value.toRawBits())

        fun double(value: Double) = long(value.toRawBits())

        fun floats(values: FloatArray, count: Int) {
            require(values.size == count) { "expected $count numbers, not ${values.size}" }
            for (value in values) float(value)
        }

        fun bytes(values: ByteArray) {
            room(values.size)
            values.copyInto(data, size)
            size += values.size
        }

        fun string(text: String) {
            val utf8 = text.encodeToByteArray()
            int(utf8.size)
            bytes(utf8)
        }

        fun toByteArray(): ByteArray = data.copyOf(size)
    }

    private class Reader(private val data: ByteArray) {
        private var at = 0
        val remaining: Int get() = data.size - at

        private fun need(count: Int) {
            if (count < 0 || at + count > data.size) throw IndexOutOfBoundsException("cut short")
        }

        fun byte(): Int {
            need(1)
            return data[at++].toInt() and 0xFF
        }

        fun int(): Int {
            need(4)
            var value = 0
            for (shift in 0 until 32 step 8) value = value or ((data[at++].toInt() and 0xFF) shl shift)
            return value
        }

        fun long(): Long {
            need(8)
            var value = 0L
            for (shift in 0 until 64 step 8) value = value or ((data[at++].toLong() and 0xFF) shl shift)
            return value
        }

        fun double(): Double = Double.fromBits(long())

        fun floats(count: Int): FloatArray {
            need(count * 4)
            return FloatArray(count) { Float.fromBits(int()) }
        }

        fun bytes(count: Int): ByteArray {
            need(count)
            return data.copyOfRange(at, at + count).also { at += count }
        }

        fun string(): String = bytes(int()).decodeToString()
    }
}

/**
 * Writes a [RawScanLog] as the scan goes, a buffer at a time, so the phone is not writing to its
 * storage ten times a second and a crash loses at most the buffer.
 */
class RawScanRecorder(
    private val store: FileStore,
    private val path: List<String>,
    headerJson: String,
    private val flushBytes: Int = DEFAULT_FLUSH_BYTES,
) {
    private val pending = mutableListOf<ByteArray>()
    private var pendingSize = 0

    /** Bytes written so far, buffered or not: for telling the surveyor how big the recording is. */
    var size: Long = 0
        private set

    init {
        store.writeBytes(path, ByteArray(0))
        add(RawScanLog.header(headerJson))
        flush()
    }

    fun frame(record: RawScanLog.Frame) = add(RawScanLog.frame(record))

    fun pose(record: RawScanLog.Pose) = add(RawScanLog.pose(record))

    fun event(record: RawScanLog.Event) = add(RawScanLog.event(record))

    private fun add(bytes: ByteArray) {
        pending += bytes
        pendingSize += bytes.size
        size += bytes.size
        if (pendingSize >= flushBytes) flush()
    }

    /** Writes what is buffered. Called on every checkpoint and before the scan is handed over. */
    fun flush() {
        if (pending.isEmpty()) return
        val joined = ByteArray(pendingSize)
        var at = 0
        for (chunk in pending) {
            chunk.copyInto(joined, at)
            at += chunk.size
        }
        pending.clear()
        pendingSize = 0
        store.appendBytes(path, joined)
    }

    companion object {
        const val DEFAULT_FLUSH_BYTES = 512 * 1024
    }
}
