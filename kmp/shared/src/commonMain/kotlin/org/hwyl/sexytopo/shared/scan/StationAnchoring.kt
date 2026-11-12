package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A station the surveyor touched with the phone during a scan: its name, and where the phone's
 * corner was at that moment, in the scan's own frame.
 *
 * The scan's frame is survey-shaped (x east, y north, z up, metres) but only trusted for up. ARKit
 * levels it with gravity, which is reliable; it also tries to point it north, which underground
 * may be out by any amount, and it puts the origin wherever the phone was when the session began.
 * Touches are what take the scan from that frame into the survey's.
 */
class StationTouch(val stationName: String, val inScan: Coord3D)

/**
 * How to move a scan into the survey: turn it about the vertical, then shift it.
 *
 * Four numbers and not six, because gravity has already fixed the other two. [headingDegrees] is
 * clockwise, as a compass reads, so a bearing measured in the scan plus [headingDegrees] is the
 * same bearing in the survey.
 */
open class ScanPlacement(val headingDegrees: Float, val translation: Coord3D) {

    private val radians = headingDegrees.toDouble() * PI / 180
    private val cosine = cos(radians).toFloat()
    private val sine = sin(radians).toFloat()

    fun place(point: Coord3D): Coord3D = place(point.x, point.y, point.z)

    /**
     * Takes three floats so a caller walking a raw buffer need not allocate a point to ask.
     */
    open fun place(east: Float, north: Float, up: Float): Coord3D =
        Coord3D(
            east * cosine + north * sine + translation.x,
            -east * sine + north * cosine + translation.y,
            up + translation.z,
        )

    /** The inverse of [place]: where a point in the survey sits in the scan's own frame. */
    fun unplace(point: Coord3D): Coord3D {
        val east = point.x - translation.x
        val north = point.y - translation.y
        return Coord3D(east * cosine - north * sine, east * sine + north * cosine, point.z - translation.z)
    }

    /** The same placement shifted by [offset] in the survey: east, north and up. */
    fun moved(offset: Coord3D): ScanPlacement =
        ScanPlacement(
            headingDegrees,
            Coord3D(translation.x + offset.x, translation.y + offset.y, translation.z + offset.z),
        )

    /**
     * The same placement turned [degrees] clockwise about [pivot], a point in the survey that stays
     * where it is. Turning about the scan's own middle rather than the survey's origin is what makes
     * a nudge by hand turn the scan in place rather than swing it across the cave.
     */
    fun turnedAbout(pivot: Coord3D, degrees: Float): ScanPlacement {
        val inScan = unplace(pivot)
        val heading = ((headingDegrees + degrees) % 360 + 360) % 360
        val turned = ScanPlacement(heading, Coord3D.ORIGIN).place(inScan)
        return ScanPlacement(heading, Coord3D(pivot.x - turned.x, pivot.y - turned.y, pivot.z - turned.z))
    }

    companion object {
        val IDENTITY = ScanPlacement(0f, Coord3D.ORIGIN)
    }
}

/**
 * A station whose mark disagreed with the survey and was left out of anchoring: which one, and how
 * far its mark is from where the survey puts it once the scan is placed by the others.
 */
class LeftOutMark(
    val stationName: String,
    val metres: Float,
    /**
     * Left out because its distances to the other marks don't match the legs, rather than
     * because the survey puts its station elsewhere: most likely a mark named for the wrong
     * station, such as a sticker paired to the station the chooser happened to show, or a leg
     * with a bad reading. [against] is the mark it was measured against.
     */
    val outOfShape: Boolean = false,
    val against: String? = null,
    /** For one out of shape: how far it was from the mark of [against], and how far the legs say. */
    val apartMetres: Float = 0f,
    val legsMetres: Float = 0f,
)

/** How far one touch ended up from its station once the scan was placed. */
class TouchResidual(val touch: StationTouch, val metres: Float)

/**
 * The placement, and how well the touches agree with it.
 *
 * [isHeadingFromStations] is false when the heading came from the prior rather than the touches:
 * one touch, or touches too close together to say which way the scan was turned. A surveyor
 * should be told, because a heading from ARKit's compass underground is exactly the number this
 * whole approach exists to avoid trusting.
 */
class AnchorResult(
    val placement: ScanPlacement,
    val residuals: List<TouchResidual>,
    val isHeadingFromStations: Boolean,
    /** Touches whose station is not in the survey, which played no part. */
    val unmatched: List<StationTouch>,
) {
    val worstResidual: Float get() = residuals.maxOfOrNull { it.metres } ?: 0f
}

/**
 * Fitting a scan to the stations the surveyor touched during it.
 *
 * Least squares in the horizontal plane for heading and position, and a plain mean for height:
 * gravity makes those two problems independent, and each has a closed-form answer, so there is
 * nothing iterative here to fail to converge on a cold phone.
 *
 * Two touches fix a scan exactly. More than two over-determine it, and the residuals are then the
 * check: a touch a metre out is a station touched under the wrong name, a corner held a hand's
 * width off the mark, or a Disto leg that is wrong. Touching the same station twice, on the way
 * in and on the way out, is a free loop closure, and needs nothing special.
 */
object StationAnchoring {

    /** A placement with a mark further out than this has a mark that disagrees with the survey. */
    const val DISAGREEING_METRES = 0.3f

    /** The others must fit this well without it before a mark is blamed. */
    const val AGREEING_METRES = 0.15f

    /**
     * [solve], and when that fits badly with three or more stations marked, the same with each
     * station left out in turn: if leaving one out lets all the others fit well, and that one is
     * then well away from its station, it is the mark that disagrees, and the scan is placed
     * without it.
     *
     * Found on the first real scans, laps of a house. All three laps put the three marks within
     * four centimetres of the same shape, and the survey disagreed with all of them about one
     * station by a metre. That leg's compass reading had been pulled 28 degrees, as happens near
     * a steel door. A plain fit split the difference, put every mark tens of centimetres out and
     * turned the whole scan ten degrees; leaving the odd one out puts the rest within centimetres
     * and names the leg to check.
     */
    fun solveLeavingOutDisagreement(
        touches: List<StationTouch>,
        stationPositions: Map<String, Coord3D>,
        priorHeadingDegrees: Float? = null,
    ): Pair<AnchorResult, LeftOutMark?>? {
        // First, marks that can't be where they say whatever the placement: a scan doesn't stretch.
        val (kept, outOfShape) = keepingShape(touches, stationPositions)
        if (outOfShape != null) {
            val placed = solveLeavingOutDisagreement(kept, stationPositions, priorHeadingDegrees) ?: return null
            // How far out it lands placed by the others, as for a mark left out for its station.
            val at = stationPositions.getValue(outOfShape.stationName)
            val off = (touches - kept.toSet()).filter { it.stationName == outOfShape.stationName }
                .minOfOrNull { distance(placed.first.placement.place(it.inScan), at) } ?: outOfShape.metres
            return placed.first to LeftOutMark(
                outOfShape.stationName,
                off,
                outOfShape = true,
                against = outOfShape.against,
                apartMetres = outOfShape.apartMetres,
                legsMetres = outOfShape.legsMetres,
            )
        }
        val all = solve(touches, stationPositions, priorHeadingDegrees) ?: return null
        val stations = touches.map { it.stationName }.filter { it in stationPositions }.distinct()
        if (stations.size < 3 || all.worstResidual <= DISAGREEING_METRES) return all to null

        var best: Pair<AnchorResult, LeftOutMark>? = null
        for (station in stations) {
            val others = solve(touches.filter { it.stationName != station }, stationPositions, priorHeadingDegrees)
                ?: continue
            if (!others.isHeadingFromStations || others.worstResidual > AGREEING_METRES) continue
            val at = stationPositions.getValue(station)
            val off = touches.filter { it.stationName == station }.minOf { distance(others.placement.place(it.inScan), at) }
            if (off <= DISAGREEING_METRES) continue
            if (best == null || others.worstResidual < best.first.worstResidual) {
                best = others to LeftOutMark(station, off)
            }
        }
        return best ?: (all to null)
    }

    /**
     * The least two marks' distance apart may differ from the legs' before one of them is
     * doubted: a metre, or a tenth of the distance, whichever is more. Well clear of tracking
     * drift between nearby stations, which the house walks put at centimetres and Goat Church at
     * a few tens, and well short of a station's neighbour, which is rarely nearer than three.
     */
    const val SHAPE_METRES = 1f
    const val SHAPE_SHARE = 0.1f

    /**
     * When leaving a mark out would leave only one, and so the compass to turn the scan by, it is
     * left out only if it is far wrong: three metres, or half the distance. Two marks a little
     * out are likelier a leg a little out, and placing by both splits the difference, where the
     * compass can be tens of degrees out. In Goat Church the marks of 9 were 1.6 to 1.8 m out
     * against every other, in three scans, a leg to 9 rather than a wrong mark; the sticker taken
     * for 12 was 7.5 m out.
     */
    const val GROSS_METRES = 3f
    const val GROSS_SHARE = 0.5f

    /**
     * [touches] without the ones whose distances to the others don't match the legs, and the
     * worst of those left out, if any.
     *
     * A scan is rigid: whatever placement is chosen, the distance between two marks in it is the
     * distance between them in the survey. So two marks whose distance apart is far from the
     * legs' can't both be right, and the mark in the most such pairs is the one to doubt; on a
     * tie, the later, since the earlier ones placed the scan before it came. This needs only two
     * marks to see, where leaving each station out in turn needs three.
     *
     * Found in Goat Church Cavern: a sticker never seen before came into view with the chooser on
     * 12 and was paired to it, but it was on 10. Its mark was 14 m from the first mark of 12 and
     * 3 m from 11, where the legs say 0 and 10.7, and placing the scan by it turned the scan round.
     */
    fun keepingShape(touches: List<StationTouch>, stationPositions: Map<String, Coord3D>): Pair<List<StationTouch>, LeftOutMark?> {
        val kept = touches.toMutableList()
        var worst: LeftOutMark? = null
        while (true) {
            val known = kept.filter { it.stationName in stationPositions }
            if (known.size < 2) break
            class Miss(val against: StationTouch, val metres: Float, val apart: Float, val legs: Float)
            val misses = known.associateWith { mutableListOf<Miss>() }
            for (i in known.indices) for (j in i + 1 until known.size) {
                val a = known[i]
                val b = known[j]
                val inScan = distance(a.inScan, b.inScan)
                val inSurvey = distance(stationPositions.getValue(a.stationName), stationPositions.getValue(b.stationName))
                val miss = kotlin.math.abs(inScan - inSurvey)
                if (miss > maxOf(SHAPE_METRES, SHAPE_SHARE * inSurvey)) {
                    misses.getValue(a) += Miss(b, miss, inScan, inSurvey)
                    misses.getValue(b) += Miss(a, miss, inScan, inSurvey)
                }
            }
            val most = misses.values.maxOf { it.size }
            if (most == 0) break
            val lastTwo = known.map { it.stationName }.distinct().size <= 2
            // The latest of those in the most mismatches.
            val doubted = known.last { misses.getValue(it).size == most }
            val biggest = misses.getValue(doubted).maxBy { it.metres }
            if (lastTwo && biggest.metres <= maxOf(GROSS_METRES, GROSS_SHARE * biggest.legs)) break
            if (worst == null || biggest.metres > worst.metres) {
                worst = LeftOutMark(
                    doubted.stationName,
                    biggest.metres,
                    outOfShape = true,
                    against = biggest.against.stationName,
                    apartMetres = biggest.apart,
                    legsMetres = biggest.legs,
                )
            }
            kept.remove(doubted)
        }
        return kept to worst
    }

    /**
     * How far apart, horizontally, the touches must be before their heading is believed.
     *
     * The heading error from touches is roughly the touch error over the baseline. Two
     * centimetres of touch error over one metre is just over a degree; over twenty centimetres it
     * is six, which ARKit's compass would often beat.
     */
    const val MINIMUM_BASELINE_METRES = 1f

    /**
     * The placement that best puts [touches] on their stations, or null if there is nothing to
     * fix the scan with.
     *
     * [stationPositions] are survey coordinates by station name: east, north, up, in metres,
     * which is what `Projection2D.PLAN.transform` gives. [priorHeadingDegrees] is used when the
     * touches cannot give a heading themselves; with no prior, a single touch gives null rather
     * than a guess.
     */
    fun solve(
        touches: List<StationTouch>,
        stationPositions: Map<String, Coord3D>,
        priorHeadingDegrees: Float? = null,
    ): AnchorResult? {
        val matched = touches.filter { it.stationName in stationPositions }
        val unmatched = touches.filter { it.stationName !in stationPositions }
        if (matched.isEmpty()) return null

        val scanCentre = centroid(matched.map { it.inScan })
        val surveyCentre = centroid(matched.map { stationPositions.getValue(it.stationName) })

        val baseline = horizontalSpread(matched.map { it.inScan }, scanCentre)
        val isHeadingFromStations = matched.size >= 2 && baseline >= MINIMUM_BASELINE_METRES

        val heading =
            if (isHeadingFromStations) {
                bestHeading(matched, stationPositions, scanCentre, surveyCentre)
            } else {
                priorHeadingDegrees ?: return null
            }

        // Turn the scan's centre, then shift it onto the survey's: that is the translation which
        // leaves the summed error smallest once the heading is fixed.
        val turned = ScanPlacement(heading, Coord3D.ORIGIN).place(scanCentre)
        val translation =
            Coord3D(
                surveyCentre.x - turned.x,
                surveyCentre.y - turned.y,
                surveyCentre.z - turned.z,
            )
        val placement = ScanPlacement(heading, translation)

        val residuals =
            matched.map { touch ->
                TouchResidual(
                    touch,
                    distance(placement.place(touch.inScan), stationPositions.getValue(touch.stationName)),
                )
            }

        return AnchorResult(placement, residuals, isHeadingFromStations, unmatched)
    }

    /**
     * The clockwise turn that best lines the touches up with their stations.
     *
     * With both sets centred, turning a by d clockwise and comparing with b gives an error that is
     * smallest where cos(d) C + sin(d) S is largest, C being the sum of dot products and S the sum
     * of cross products: so d is atan2(S, C). Written out because the sign of S is the whole
     * difference between a heading and its mirror image, and both look like a placement.
     */
    private fun bestHeading(
        touches: List<StationTouch>,
        stationPositions: Map<String, Coord3D>,
        scanCentre: Coord3D,
        surveyCentre: Coord3D,
    ): Float {
        var dot = 0.0
        var cross = 0.0
        for (touch in touches) {
            val station = stationPositions.getValue(touch.stationName)
            val ax = (touch.inScan.x - scanCentre.x).toDouble()
            val ay = (touch.inScan.y - scanCentre.y).toDouble()
            val bx = (station.x - surveyCentre.x).toDouble()
            val by = (station.y - surveyCentre.y).toDouble()
            dot += ax * bx + ay * by
            cross += bx * ay - by * ax
        }
        val degrees = atan2(cross, dot) * 180 / PI
        return ((degrees + 360) % 360).toFloat()
    }

    private fun centroid(points: List<Coord3D>): Coord3D {
        var x = 0.0
        var y = 0.0
        var z = 0.0
        for (point in points) {
            x += point.x
            y += point.y
            z += point.z
        }
        val n = points.size
        return Coord3D((x / n).toFloat(), (y / n).toFloat(), (z / n).toFloat())
    }

    /** The largest horizontal distance of any touch from their centre, doubled. */
    private fun horizontalSpread(points: List<Coord3D>, centre: Coord3D): Float {
        var furthest = 0f
        for (point in points) {
            val dx = point.x - centre.x
            val dy = point.y - centre.y
            furthest = maxOf(furthest, sqrt(dx * dx + dy * dy))
        }
        return 2 * furthest
    }

    internal fun distance(a: Coord3D, b: Coord3D): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val dz = a.z - b.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }
}

/**
 * Where the phone's touching corner is, in the scan's survey-shaped frame, given ARKit's camera
 * pose.
 *
 * [cameraToWorld] is sixteen floats, column-major, as simd and ARKit write a four-by-four: the
 * translation is at indices twelve to fourteen. [cornerInCamera] is the corner's offset from the
 * camera in the camera's own axes (x right, y up, z out of the back of the lens), measured once
 * per phone model. ARKit's world is x east, y up, z south; the survey's is x east, y north, z up,
 * so the last step swaps and negates.
 */
fun touchPointInScan(cameraToWorld: FloatArray, cornerInCamera: Coord3D): Coord3D {
    require(cameraToWorld.size == 16) { "a camera pose is 16 floats, not ${cameraToWorld.size}" }
    val m = cameraToWorld
    val cx = cornerInCamera.x
    val cy = cornerInCamera.y
    val cz = cornerInCamera.z
    val worldX = m[0] * cx + m[4] * cy + m[8] * cz + m[12]
    val worldY = m[1] * cx + m[5] * cy + m[9] * cz + m[13]
    val worldZ = m[2] * cx + m[6] * cy + m[10] * cz + m[14]
    return Coord3D(worldX, -worldZ, worldY)
}
