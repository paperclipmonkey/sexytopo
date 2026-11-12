package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * A recorded scan's walk played back through a [JumpGuard], to see what a setting would have done.
 *
 * Every camera reading in a [RawScanLog] goes through the guard in the order the phone took it,
 * as the scanner does; every mark is placed where the guard would have put it. A station marked
 * at the start of a loop and again at the end should come out in the same place, so how far
 * apart its marks land is the loop's closure: the one number that says whether the guard helped
 * or hurt. Recorded loops replayed this way are how the guard's thresholds are chosen.
 */
object JumpReplay {

    /** How far apart the first and last marks of one station landed. */
    class Closure(val station: String, val metres: Float)

    class Result(
        val jumps: List<Float>,
        val closures: List<Closure>,
        /** Seconds into the recording at which the guard first said ARKit was running away. */
        val runawayAt: Double? = null,
    ) {
        /** The worst closure, or null when no station was marked twice. */
        val worst: Float? get() = closures.maxOfOrNull { it.metres }
    }

    /**
     * [touchCorner] is where a touch mark was measured from, in camera axes: the lens for
     * recordings made before touches used the phone's corner, PhoneCorners for those after, whose
     * header names the phone as "machine".
     */
    fun replay(
        records: List<RawScanLog.Record>,
        guard: JumpGuard = JumpGuard(),
        touchCorner: Coord3D = Coord3D.ORIGIN,
    ): Result {
        val marks = linkedMapOf<String, MutableList<Coord3D>>()
        var lastHit: Coord3D? = null
        var lastPose: FloatArray? = null
        var runawayAt: Double? = null
        val start = records.firstOrNull()?.seconds ?: 0.0
        for (record in records) {
            if (runawayAt == null && guard.runningAway(record.seconds)) runawayAt = record.seconds - start
            when (record) {
                is RawScanLog.Frame -> read(guard, record.pose, record.seconds)
                is RawScanLog.Pose -> {
                    read(guard, record.pose, record.seconds)
                    lastPose = record.pose
                    lastHit = record.hit?.let { guard.correct(Coord3D(it[0], it[1], it[2])) }
                }
                is RawScanLog.Event ->
                    when (record.kind) {
                        RawScanLog.EventKind.MARK_AIM ->
                            lastHit?.let { marks.getOrPut(record.text) { mutableListOf() }.add(it) }
                        RawScanLog.EventKind.MARK_TOUCH ->
                            lastPose?.let {
                                marks.getOrPut(record.text) { mutableListOf() }
                                    .add(guard.correct(touchPointInScan(it, touchCorner)))
                            }
                        else -> Unit
                    }
            }
        }
        val closures =
            marks.filterValues { it.size >= 2 }.map { (station, at) ->
                Closure(station, StationAnchoring.distance(at.first(), at.last()))
            }
        return Result(guard.jumps, closures, runawayAt)
    }

    private fun read(guard: JumpGuard, pose: FloatArray, seconds: Double) {
        guard.camera(Coord3D(pose[12], -pose[14], pose[13]), seconds, headingOf(pose))
    }

    /**
     * Which way the phone's own sideways axis points, as a bearing, from a column-major camera
     * pose in ARKit's axes: what the scanner gives the guard. The sideways axis stays level
     * whether the phone looks along a passage or straight down at a floor line; null with the
     * phone on its side, when even that axis points up.
     */
    fun headingOf(pose: FloatArray): Float? {
        val east = pose[0]
        val north = -pose[2]
        if (hypot(east, north) < LEVEL_ENOUGH) return null
        return ((atan2(east, north) * 180 / PI.toFloat()) + 360) % 360
    }

    private const val LEVEL_ENOUGH = 0.3f
}
