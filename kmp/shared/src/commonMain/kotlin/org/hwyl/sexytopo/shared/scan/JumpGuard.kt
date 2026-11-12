package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlin.math.abs

/**
 * Takes the jumps out of ARKit's track as they happen.
 *
 * Now and then ARKit decides it was wrong about where the phone is and moves it, metres at a
 * time, between one frame and the next. It does not always say so: on the first real scan, round
 * the ground floor of a house, the phone moved 4.4 metres in one second with tracking reported
 * normal throughout, while the typical move between half-second samples was 4 centimetres.
 * Everything captured after that was shifted by the jump, so a line traced round the floor did
 * not meet itself.
 *
 * Nobody carries a scanning phone across a room in a second, so a move faster than
 * [maximumSpeed] is taken as a jump rather than as movement. It is cancelled: the camera is put
 * back where it was a moment before, and the same shift is applied to everything after it, so the
 * track, the rock, the pen and the marks all carry on from where they were.
 *
 * A jump can turn ARKit's world as well as move it: on the fourth lap the surveyor traced two
 * parallel walls, and after a jump the line set off at forty-five degrees to both. So the turn is
 * undone too, but only at a jump. In the tenth of a second between two readings a surveyor holding
 * the phone steady does not turn it, so the whole change of heading across a jump is ARKit's; at
 * any other time a change of heading is the surveyor turning round, and is left alone.
 *
 * Every reading of the camera goes through [camera], whichever timer took it, and every point
 * worked out from that reading goes through [correct], so all of them agree on the correction.
 */
class JumpGuard(
    /** Faster than this, in metres a second, is a jump: a surveyor scanning walks far slower. */
    val maximumSpeed: Float = DEFAULT_MAXIMUM_SPEED,
    /**
     * Smaller than this is never a jump, however short the time.
     *
     * ARKit moves its estimate in two ways that both look like the phone teleporting. Now and then
     * it relocalises wrongly and moves the world metres at a time: 4.4 m on the second lap of a
     * house, where taking it out brought a traced line's ends from 5.3 m apart to 2.1 m. Far more
     * often it snaps a few centimetres back towards the truth, correcting drift it has noticed:
     * 15 cm in one frame on the fifth lap, where the two marks of the same station closed to 2.4 cm
     * with the snap left in and only to 16.5 cm with it taken out. The first must be undone and
     * the second must not be.
     *
     * Half a metre keeps the snaps and catches the relocalisations seen so far. It was 12 cm
     * before the fifth lap and 30 cm before the fourth; recorded loops replayed through
     * `JumpReplay` are what should settle it, rather than another guess.
     */
    val minimumJump: Float = DEFAULT_MINIMUM_JUMP,
) {
    private var lastRaw: Coord3D? = null
    private var lastHeading: Float? = null
    private var lastTime = 0.0

    /** What turns and moves a raw reading back into line: built up one jump at a time. */
    private var correction = ScanPlacement.IDENTITY

    /** How far the readings are turned back, in degrees clockwise: for a bearing taken now. */
    val headingCorrection: Float get() = correction.headingDegrees

    /** The size of every jump taken out, in metres, oldest first. */
    val jumps: List<Float> get() = taken.toList()
    private val taken = mutableListOf<Float>()

    /**
     * The camera's position at [seconds], as ARKit gives it, made good: if it has jumped since the
     * last reading, the jump is taken out from now on. Returns the corrected position.
     *
     * [heading] is which way the phone faces, in degrees clockwise, from any fixed reference so
     * long as it is the same one every time, or null when it cannot be said. Across a jump, the
     * change in it is taken out as well.
     */
    fun camera(raw: Coord3D, seconds: Double, heading: Float? = null): Coord3D {
        val previous = lastRaw
        if (previous != null && seconds > lastTime) {
            val moved = StationAnchoring.distance(previous, raw)
            val allowed = maxOf(minimumJump, maximumSpeed * (seconds - lastTime).toFloat())
            if (moved > allowed) {
                val before = lastHeading
                val turned =
                    if (before != null && heading != null) {
                        val difference = ((before - heading) % 360 + 540) % 360 - 180
                        if (abs(difference) >= MINIMUM_TURN_DEGREES) difference else 0f
                    } else {
                        0f
                    }
                // Turned by the jump's turn, then moved so the camera is where it was a moment ago.
                val wasAt = correction.place(previous)
                val turnedOnly = ScanPlacement(correction.headingDegrees + turned, Coord3D.ORIGIN).place(raw)
                correction =
                    ScanPlacement(
                        correction.headingDegrees + turned,
                        Coord3D(wasAt.x - turnedOnly.x, wasAt.y - turnedOnly.y, wasAt.z - turnedOnly.z),
                    )
                taken.add(moved)
                turns.add(turned)
                times.add(seconds)
            }
        }
        // Only a newer frame moves the guard on: the same frame read again by another timer is
        // not movement, and neither is an older one arriving late.
        if (previous == null || seconds > lastTime) {
            lastRaw = raw
            lastTime = seconds
            lastHeading = heading
        }
        return correct(raw)
    }

    private val times = mutableListOf<Double>()

    /**
     * Whether ARKit has lost itself rather than jumped: [count] jumps within [withinSeconds] of
     * [now]. A jump is ARKit finding where it is again, all at once; a run of them is it failing
     * to. In a dark room with the light on, it reported tracking as normal while its position ran
     * away from the phone by more and more each half second, two metres, ten, sixty, six hundred,
     * and never came back. Taking each of those out as a jump kept the scan's track still, but
     * nothing it saw meant anything, and only starting ARKit's tracking again ends it.
     */
    fun runningAway(now: Double, withinSeconds: Double = RUNAWAY_SECONDS, count: Int = RUNAWAY_JUMPS): Boolean =
        times.count { now - it in 0.0..withinSeconds } >= count

    /** How far each jump turned the world, in degrees, in step with [jumps]. */
    val jumpTurns: List<Float> get() = turns.toList()
    private val turns = mutableListOf<Float>()

    /** A point worked out from the latest camera reading, turned and shifted as the camera was. */
    fun correct(point: Coord3D): Coord3D = correction.place(point)

    /** The same, for a caller walking a depth map who would rather not make a point to ask. */
    fun correct(east: Float, north: Float, up: Float): Coord3D = correction.place(east, north, up)

    companion object {
        const val DEFAULT_MAXIMUM_SPEED = 1.5f
        const val DEFAULT_MINIMUM_JUMP = 0.5f

        /** A smaller change of heading across a jump is the phone's own wobble, and is left be. */
        const val MINIMUM_TURN_DEGREES = 2f

        /**
         * Three jumps in four seconds is a runaway. The worst real walk so far had two in a
         * whole scan; the runaway had one every half second.
         */
        const val RUNAWAY_JUMPS = 3
        const val RUNAWAY_SECONDS = 4.0
    }
}
