package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord2D
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import org.hwyl.sexytopo.shared.model.sketch.Colour
import org.hwyl.sexytopo.shared.model.survey.Survey
import org.hwyl.sexytopo.shared.survey.StationNamer

/**
 * What the survey already has, for the scanner's map to show behind what is being captured: the
 * centreline, the stations, the splays, and every line and symbol drawn, whoever drew them, on
 * both the plan and the extended elevation.
 *
 * Each view in the coordinates its sketch keeps: the plan east and north negated, the elevation
 * distance along the unrolled centreline and height negated. Once two stations are marked the
 * scan's placement is known, the scan's own lines are put into the same coordinates, and the
 * surveyor can see what is already drawn and what is not.
 */
class SurveyBackdrop(
    /** Survey frame, east, north and up, for placing the scan while it is captured. */
    val stationPositions: Map<String, Coord3D>,
    val plan: View,
    val elevation: View,
    private val frame: SurveyFrame?,
    /**
     * The names the next few stations shot from the active one will get, in order, so the
     * scanner can mark a station before its leg is shot. See upcomingStationNames.
     */
    val upcoming: List<String> = emptyList(),
) {
    /** One sketch's worth: its stations, centreline, splays and drawing. */
    class View(
        val stations: Map<String, Coord2D>,
        val legs: List<Pair<Coord2D, Coord2D>>,
        /** Every splay, station to end: where somebody measured the walls to be. */
        val splays: List<Pair<Coord2D, Coord2D>>,
        val lines: List<Line>,
        val symbols: List<Coord2D>,
    ) {
        fun withDrawingOf(earlier: View) = View(stations, legs, splays, earlier.lines, earlier.symbols)

        companion object {
            val EMPTY = View(emptyMap(), emptyList(), emptyList(), emptyList(), emptyList())
        }
    }

    class Line(val points: List<Coord2D>, val colour: Colour, val isArea: Boolean)

    /** Where a point in the survey frame falls on the plan. */
    fun toPlan(point: Coord3D): Coord2D = Coord2D(point.x, -point.y)

    /** Where a point in the survey frame falls on the extended elevation, or null with no legs. */
    fun toElevation(point: Coord3D): Coord2D? = frame?.toExtendedElevation(point)

    /**
     * This backdrop's stations, centreline and splays with [earlier]'s drawing. The scanner keeps
     * the drawing it opened with: what it adds itself, leg by leg, it draws from its own record,
     * and taking the survey's would show those lines twice, a little apart.
     */
    fun keepingDrawingOf(earlier: SurveyBackdrop) =
        SurveyBackdrop(
            stationPositions,
            plan.withDrawingOf(earlier.plan),
            elevation.withDrawingOf(earlier.elevation),
            frame,
            upcoming,
        )

    companion object {
        val EMPTY = SurveyBackdrop(emptyMap(), View.EMPTY, View.EMPTY, null)

        fun of(survey: Survey): SurveyBackdrop {
            val frame = SurveyFrame(survey)
            return SurveyBackdrop(
                frame.stationPositions,
                viewOf(survey, Projection2D.PLAN),
                viewOf(survey, Projection2D.EXTENDED_ELEVATION),
                frame,
                upcomingStationNames(survey),
            )
        }

        private fun viewOf(survey: Survey, projection: Projection2D): View {
            val space = projection.project(survey)
            val sketch = survey.getSketch(projection)
            return View(
                stations = space.stationMap.entries.associate { (station, at) -> station.name to at },
                legs = space.legMap.filterKeys { it.hasDestination() }.values.map { it.start to it.end },
                splays = space.legMap.filterKeys { !it.hasDestination() }.values.map { it.start to it.end },
                lines =
                    sketch.pathDetails.filter { it.path.size >= 2 }.map {
                        Line(it.path, it.colour, isArea = it.areaType != null)
                    },
                symbols = sketch.symbolDetails.map { it.position },
            )
        }
    }
}

/**
 * Where the scan sits in the survey while it is being captured, from the latest mark of each
 * station: null until two stations are marked far enough apart to give a direction, since a
 * map turned by the compass would show the survey's lines where they are not.
 */
fun livePlacement(marks: List<StationTouch>, backdrop: SurveyBackdrop): ScanPlacement? {
    val latest = marks.reversed().distinctBy { it.stationName }
    val result = StationAnchoring.solve(latest, backdrop.stationPositions) ?: return null
    return if (result.isHeadingFromStations) result.placement else null
}

/**
 * A rough placement for guessing which station the surveyor is near: livePlacement once two
 * stations are marked, and before that one mark with the phone's compass for the direction,
 * since the scan's frame is ARKit's, whose north is the compass's. Good enough to say a station
 * five metres away is the one being walked to; not good enough to draw the survey's lines by.
 */
fun guessPlacement(marks: List<StationTouch>, backdrop: SurveyBackdrop): ScanPlacement? =
    livePlacement(marks, backdrop)
        ?: StationAnchoring.solve(marks.reversed().distinctBy { it.stationName }, backdrop.stationPositions, 0f)?.placement

/**
 * The station the surveyor is most likely about to mark: the nearest to where the crosshair is,
 * within [aimMetres], or failing that to the phone, within [walkMetres]. Never [justMarked],
 * which the surveyor is walking away from. Survey frame, from [placement].
 */
fun nearestStation(
    backdrop: SurveyBackdrop,
    placement: ScanPlacement,
    phone: Coord3D?,
    crosshair: Coord3D?,
    justMarked: String?,
    aimMetres: Float = 1.5f,
    walkMetres: Float = 4f,
): String? {
    fun nearest(to: Coord3D?, within: Float): String? {
        val at = placement.place(to ?: return null)
        return backdrop.stationPositions
            .filterKeys { it != justMarked }
            .mapValues { StationAnchoring.distance(it.value, at) }
            .filterValues { it <= within }
            .minByOrNull { it.value }?.key
    }
    return nearest(crosshair, aimMetres) ?: nearest(phone, walkMetres)
}

/**
 * The names the next [count] stations will get if legs are shot on from the active station, as
 * the instrument names them: the active station's name with its last number advanced past
 * anything already used. With stickers numbered the same way, the person scanning can mark the
 * station a sticker names before the instrument has reached it; the mark places nothing until
 * the station exists, and the scan is placed again when it does.
 */
fun upcomingStationNames(survey: Survey, count: Int = UPCOMING_STATIONS): List<String> {
    val used = StationNamer.getAllStationNames(survey).toMutableSet()
    var name = survey.activeStation.name
    val upcoming = mutableListOf<String>()
    repeat(count) {
        while (name in used) name = StationNamer.advanceLastNumber(name)
        upcoming += name
        used += name
    }
    return upcoming
}

private const val UPCOMING_STATIONS = 3
