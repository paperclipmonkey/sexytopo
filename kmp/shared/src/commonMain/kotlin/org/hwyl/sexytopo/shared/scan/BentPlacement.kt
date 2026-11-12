package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D

/**
 * A placement that bends the scan so each marked station lands exactly on the survey's station,
 * not just as near as one rigid turn and shift can put them all.
 *
 * A scan with three or more marks seldom fits them all rigidly: ARKit drifts as the phone walks,
 * so the marks at one end of a leg agree and those at the other are a few centimetres to a few
 * decimetres out. Here each point is placed rigidly first and then moved by the marks' misfits,
 * blended by inverse square distance: a point at a mark moves exactly as that mark must, a point
 * between two moves partly as each, and one far from all of them by their average.
 *
 * Bending trusts every mark. A mark made with the crosshair off the station is a misfit too, and
 * would bend good work to meet it, which is why this is something to switch on in review, for a
 * scan whose marks have been checked, and not the default. Marks the anchoring left out as
 * disagreeing are never pinned.
 */
class BentPlacement private constructor(
    rigid: ScanPlacement,
    /** Where each pinned station was marked, in the scan, and how far its rigid placement misses. */
    private val pins: List<Pair<Coord3D, Coord3D>>,
) : ScanPlacement(rigid.headingDegrees, rigid.translation) {

    val pinned: Int get() = pins.size

    override fun place(east: Float, north: Float, up: Float): Coord3D {
        val placed = super.place(east, north, up)
        var weights = 0.0
        var x = 0.0
        var y = 0.0
        var z = 0.0
        for ((at, misfit) in pins) {
            val dx = east - at.x
            val dy = north - at.y
            val dz = up - at.z
            val squared = (dx * dx + dy * dy + dz * dz).toDouble()
            if (squared < ON_THE_MARK) return Coord3D(placed.x + misfit.x, placed.y + misfit.y, placed.z + misfit.z)
            val weight = 1 / squared
            weights += weight
            x += weight * misfit.x
            y += weight * misfit.y
            z += weight * misfit.z
        }
        if (weights == 0.0) return placed
        return Coord3D(
            placed.x + (x / weights).toFloat(),
            placed.y + (y / weights).toFloat(),
            placed.z + (z / weights).toFloat(),
        )
    }

    companion object {
        /** Within a millimetre of a mark is on it. */
        private const val ON_THE_MARK = 1e-6

        /**
         * [rigid] bent to [touches], or [rigid] itself when fewer than two stations are marked,
         * which leaves nothing to bend between. A station marked more than once is pinned at the
         * middle of its marks. [leftOut] names stations not to pin.
         */
        fun of(
            rigid: ScanPlacement,
            touches: List<StationTouch>,
            stationPositions: Map<String, Coord3D>,
            leftOut: Set<String> = emptySet(),
        ): ScanPlacement {
            val pins =
                touches.filter { it.stationName in stationPositions && it.stationName !in leftOut }
                    .groupBy { it.stationName }
                    .map { (name, marks) ->
                        val at =
                            Coord3D(
                                marks.map { it.inScan.x }.average().toFloat(),
                                marks.map { it.inScan.y }.average().toFloat(),
                                marks.map { it.inScan.z }.average().toFloat(),
                            )
                        val station = stationPositions.getValue(name)
                        val placed = rigid.place(at)
                        at to Coord3D(station.x - placed.x, station.y - placed.y, station.z - placed.z)
                    }
            return if (pins.size < 2) rigid else BentPlacement(rigid, pins)
        }
    }
}
