package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord2D
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import org.hwyl.sexytopo.shared.model.sketch.Colour
import org.hwyl.sexytopo.shared.model.sketch.CrossSection
import org.hwyl.sexytopo.shared.model.sketch.CrossSectionDetail
import org.hwyl.sexytopo.shared.model.sketch.PathDetail
import org.hwyl.sexytopo.shared.model.sketch.Sketch
import org.hwyl.sexytopo.shared.model.survey.Survey
import org.hwyl.sexytopo.shared.survey.CrossSectioner
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** One scan's rock and the phone's walk, both already placed in the survey. */
class PlacedScan(val rock: List<Coord3D>, val walk: List<Coord3D>)

/** A survey leg, start and end station positions in the survey. */
class SurveyLeg(val from: Coord3D, val to: Coord3D)

/**
 * A drawing of the passage from the rock alone, in survey coordinates, ready to draw: what a
 * surveyor draws by eye, worked out afterwards from every scan of it at once.
 */
class RockDrawing(
    /** The passage's sides on the plan, where rock was seen. */
    val walls: List<List<Coord3D>>,
    /** Where the passage was seen to go on but no wall was seen: a gap in the scan or a way on. */
    val unseen: List<List<Coord3D>>,
    /** Rock standing in the passage, all round: boulders and pillars, closed. */
    val boulders: List<List<Coord3D>>,
    /** Drops in the floor: steps, and pitches where the drop is deep. */
    val steps: List<Step>,
    /** The roof and floor along the legs, for the extended elevation. */
    val roofAndFloor: List<List<Coord3D>>,
    /** Where the passage goes on unseen for a metre or more: question marks on a survey. */
    val leads: List<Coord3D>,
    /** Low stretches, with their height from floor to roof. */
    val lowSections: List<Pair<Coord3D, Float>>,
    /**
     * The floor's height across the plan, as contours every FLOOR_CONTOUR_METRES, each with its
     * height: a map of the floor to find ledges, steps and canyons by, where the contours bunch.
     */
    val floorContours: List<Pair<Float, List<Coord3D>>> = emptyList(),
) {
    class Step(val line: List<Coord3D>, val dropMetres: Float) {
        val isPitch: Boolean get() = dropMetres >= RockDrawer.PITCH_METRES

        /** Under 20 cm: the edge of a level, a border, rather than a step. */
        val isBorder: Boolean get() = dropMetres < RockDrawer.BORDER_METRES
    }
}

/**
 * Works out a drawing of the passage from wall scans.
 *
 * The plan comes from a map of the passage seen from where the phone went. A thin band round the
 * phone's height is cut through the rock, and a patch of the map counts as rock where the band
 * holds points over a good height: a wall, not the floor or roof, which give points at one height.
 * Every line of sight from the phone to rock is open passage. The edge of the open passage is then
 * the drawing: a wall where it meets rock, and unseen where it stops short of any, which is where
 * the scan has a hole in it or the passage goes on. Rock with open passage all round is a boulder.
 *
 * The extended elevation is the floor and roof in slices along each leg, among the rock inside the
 * plan's outline, and the floor's height across the plan is where steps and pitches are found.
 */
object RockDrawer {

    /** For looking at the workings: each map as it is made. */
    internal var debug: ((String, Grid, BooleanArray) -> Unit)? = null
    internal var floorDebug: ((Grid, FloatArray) -> Unit)? = null

    const val CELL_METRES = 0.1f

    /** Cut through the rock about this far round the phone: a person's waist to head, held up. */
    private const val BAND_BELOW_METRES = 0.7f
    private const val BAND_ABOVE_METRES = 0.4f

    /** Rock in a cell at this many heights running, a level apart, is a wall. */
    private const val LEVEL_METRES = 0.05f
    private const val WALL_LEVELS = 6

    /** The lidar's reach, as far as a line of sight is trusted. */
    private const val SIGHT_METRES = 5f

    /** Further than this from anywhere the phone went, rock was only just in reach. */
    private const val SIGHT_EDGE_METRES = 4.2f

    /** Gaps in open passage this many cells across, between lines of sight, are filled. */
    private const val CLOSE_CELLS = 2

    /** Closer than this to rock, an edge is a wall. */
    private const val WALL_NEAR_METRES = 0.25f

    private const val LEAD_METRES = 1.0f
    private const val BOULDER_MOST_AREA = 6f

    /** Smaller than this, a loop is a speck of noise, drawn as nothing. */
    private const val SPECK_AREA = 0.1f
    private const val SMOOTH_CELLS = 3

    /** A patch of plan is part of the passage with this many points in it: one is often spray. */
    private const val FOOTPRINT_POINTS = 4

    /** Higher than this above the phone, rock is the roof or a rift above, not the passage. */
    private const val FOOTPRINT_ABOVE_METRES = 1.0f
    private const val FOOTPRINT_CLOSE_CELLS = 3

    /** Narrower than twice this, a spur off the outline is smoothed away: no one goes up it. */
    private const val NARROWEST_CELLS = 2

    /** A hole in the outline smaller than this is a patch of floor not seen, not a pillar. */
    private const val PILLAR_LEAST_AREA = 1.5f

    /** Rock standing this tall, a level apart, at any height, is a wall. */
    private const val UPRIGHT_LEVEL_METRES = 0.1f
    private const val UPRIGHT_LEVELS = 3
    private const val UPRIGHT_REACH_METRES = 3.2f

    /** Shorter than this, a stretch of wall or of unseen in the middle of the other is taken as it. */
    private const val SETTLE_METRES = 0.8f

    /** How far a surveyor's simple outline may stray from the cells' edge. */
    private const val OUTLINE_TOLERANCE_METRES = 0.12f
    private const val BOULDER_LEAST_AREA = 0.25f
    private const val SLICE_METRES = 0.25f
    private const val SLICE_POINTS = 12
    private const val JUMP_METRES = 0.7f
    private const val STEP_METRES = 0.25f
    private const val STEP_SHORTEST_METRES = 0.8f
    private const val FLOOR_POINTS = 3
    private const val STEP_CLEAR_CELLS = 1

    /** Across a slice, strips this wide, this many either side of the leg. */
    private const val ACROSS_METRES = 0.1f
    private const val ACROSS_BINS = 40

    /** From one strip to the next, a rise of this little is floor; more is a step's face (45 degrees). */
    private const val FLAT_METRES = 0.1f

    /** A step's face is no wider than this; the shelf beyond rises no more than this a strip, this far. */
    private const val RISE_ACROSS_METRES = 0.4f
    private const val SHELF_SLOPE = 0.15f
    private const val SHELF_LEAST_METRES = 0.2f
    private const val SHELF_METRES = 0.15f

    /** Along a leg, the floor taken this far either side of it; the step's width looked for this far. */
    private const val CLIMB_MIDDLE_METRES = 0.4f
    private const val CLIMB_REACH_METRES = 4f
    private const val CLIMB_NARROWEST_METRES = 0.5f

    /** Lips in neighbouring slices this close, and this alike in height, are one ledge. */
    private const val LEDGE_LINK_METRES = 0.35f
    private const val LEDGE_DROP_SPREAD = 0.4f
    private const val LEDGE_SHORTEST_METRES = 1.0f

    /** A ledge runs on over this many slices with no lip found in them, a metre. */
    private const val LEDGE_GAP_SLICES = 4
    private const val LEDGE_LEAST_LIPS = 3
    private const val STEP_TOLERANCE_METRES = 0.06f
    private const val REPEAT_METRES = 0.3f

    /** The floor's contours: this far apart in height, at least this long, this smooth. */
    const val FLOOR_CONTOUR_METRES = 0.25f
    private const val CONTOUR_LEAST_POINTS = 6
    private const val CONTOUR_TOLERANCE_METRES = 0.04f

    /** Under this a step is only a border; over it, or hard to climb, a pitch. */
    const val BORDER_METRES = 0.2f
    const val PITCH_METRES = 2f
    private const val LOW_METRES = 1.0f
    private const val LOW_SHORTEST_METRES = 1.0f

    fun draw(scans: List<PlacedScan>, legs: List<SurveyLeg>): RockDrawing {
        val walk = scans.flatMap { it.walk }
        val rock = scans.flatMap { it.rock }
        if (walk.isEmpty() || rock.isEmpty()) return RockDrawing(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        val walkGrid = PointGrid(walk, 1f)

        fun nearestWalk(x: Float, y: Float): Coord3D? {
            var best: Coord3D? = null
            var bestD = SIGHT_METRES
            walkGrid.forEachNear(x, y, SIGHT_METRES) { p ->
                val d = hypot(p.x - x, p.y - y)
                if (d < bestD) {
                    bestD = d
                    best = p
                }
            }
            return best
        }

        // The map's extent: within sight of the walk.
        val minX = walk.minOf { it.x } - SIGHT_METRES
        val minY = walk.minOf { it.y } - SIGHT_METRES
        val maxX = walk.maxOf { it.x } + SIGHT_METRES
        val maxY = walk.maxOf { it.y } + SIGHT_METRES
        val map = Grid(minX, minY, ((maxX - minX) / CELL_METRES).toInt() + 1, ((maxY - minY) / CELL_METRES).toInt() + 1)

        // Where the phone was nearest each cell, looked up once a cell rather than once a point.
        val eyeLooked = BooleanArray(map.size)
        val eyeOf = arrayOfNulls<Coord3D>(map.size)
        fun eye(i: Int): Coord3D? {
            if (!eyeLooked[i]) {
                eyeLooked[i] = true
                val (cx, cy) = map.centre(i)
                eyeOf[i] = nearestWalk(cx, cy)
            }
            return eyeOf[i]
        }
        val seen = rock.filter { p -> map.index(p.x, p.y)?.let { eye(it) } != null }

        // Rock: a cell whose points in the band round the phone make a surface standing upright,
        // rock at one height after another without a break. Floor and roof in one cell, as in a
        // crawl, are rock at two heights with nothing between: not a wall.
        val levels = IntArray(map.size)
        val anything = BooleanArray(map.size)
        for (p in seen) {
            val i = map.index(p.x, p.y) ?: continue
            val eye = eye(i) ?: continue
            anything[i] = true
            val dz = p.z - eye.z
            if (dz < -BAND_BELOW_METRES || dz >= BAND_ABOVE_METRES) continue
            levels[i] = levels[i] or (1 shl ((dz + BAND_BELOW_METRES) / LEVEL_METRES).toInt())
        }
        val isRock = BooleanArray(map.size) { longestRun(levels[it].toLong()) >= WALL_LEVELS }
        debug?.invoke("rock", map, isRock)

        // Open: every line of sight from the phone to rock it saw, wall or floor, up to the rock,
        // and the floor and roof seen beyond any wall.
        val open = BooleanArray(map.size)
        for (p in walk) map.index(p.x, p.y)?.let { open[it] = true }
        for (i in 0 until map.size) {
            if (!anything[i]) continue
            if (!isRock[i]) open[i] = true
            val eye = eye(i) ?: continue
            val (cx, cy) = map.centre(i)
            val steps = (hypot(cx - eye.x, cy - eye.y) / (CELL_METRES / 2)).toInt()
            for (s in 0 until steps) {
                val t = s.toFloat() / maxOf(1, steps)
                val j = map.index(eye.x + (cx - eye.x) * t, eye.y + (cy - eye.y) * t) ?: continue
                if (j == i) break
                if (isRock[j]) break
                open[j] = true
            }
        }
        debug?.invoke("open", map, open)
        var passage = map.dilate(open, CLOSE_CELLS)
        passage = map.erode(passage, CLOSE_CELLS)
        for (i in 0 until map.size) if (isRock[i]) passage[i] = false
        passage = map.keepConnectedTo(passage, walk.mapNotNull { map.index(it.x, it.y) })

        debug?.invoke("passage", map, passage)

        // The plan's outline is the passage at its widest, as a surveyor draws it: everything the
        // scans saw, from above, floor, roof and walls alike, joined into one shape. Bays and
        // spurs narrower than a person are smoothed off, holes where the floor was not seen
        // filled, and only what is joined to the walk kept.
        // Rock high above the walk, a rift or aven going up, is left out: the plan shows the
        // passage a person moves along, as a surveyor draws it, not the cave above their head.
        val footprintCount = IntArray(map.size)
        for (p in seen) {
            val i = map.index(p.x, p.y) ?: continue
            val eye = eye(i) ?: continue
            if (p.z - eye.z <= FOOTPRINT_ABOVE_METRES) footprintCount[i]++
        }
        val walkCells = walk.mapNotNull { map.index(it.x, it.y) }
        var footprint = BooleanArray(map.size) { footprintCount[it] >= FOOTPRINT_POINTS }
        for (i in walkCells) footprint[i] = true
        footprint = map.erode(map.dilate(footprint, FOOTPRINT_CLOSE_CELLS), FOOTPRINT_CLOSE_CELLS)
        footprint = map.fillHoles(footprint, (PILLAR_LEAST_AREA / (CELL_METRES * CELL_METRES)).toInt())
        footprint = map.dilate(map.erode(footprint, NARROWEST_CELLS), NARROWEST_CELLS)
        for (i in walkCells) footprint[i] = true
        footprint = map.keepConnectedTo(footprint, walkCells)
        debug?.invoke("footprint", map, footprint)

        // Where the outline is against rock standing up at any height, it is a wall; where it is
        // not, the scan stopped there with the passage going on.
        val levelsAny = LongArray(map.size)
        for (p in seen) {
            val i = map.index(p.x, p.y) ?: continue
            val eye = eye(i) ?: continue
            val level = ((p.z - eye.z + UPRIGHT_REACH_METRES) / UPRIGHT_LEVEL_METRES).toInt()
            if (level in 0 until 64) levelsAny[i] = levelsAny[i] or (1L shl level)
        }
        val upright = BooleanArray(map.size) { longestRun(levelsAny[it]) >= UPRIGHT_LEVELS }
        val nearUpright = map.dilate(upright, (WALL_NEAR_METRES / CELL_METRES).roundToInt())

        val walls = mutableListOf<List<Coord3D>>()
        val unseen = mutableListOf<List<Coord3D>>()
        val leads = mutableListOf<Coord3D>()
        val heightOf = { x: Float, y: Float -> nearestWalk(x, y)?.z ?: 0f }
        for (loop in map.outlines(footprint)) {
            val raw = loop.map { (x, y) -> Coord3D(x, y, 0f) }
            if (abs(signedArea(raw)) < SPECK_AREA) continue
            val points = simple(loop).map { (x, y) -> Coord3D(x, y, heightOf(x, y)) }
            // Each point a wall if rock stands near it; a short stretch of either in a long run of
            // the other is taken as that, so a wall is not broken by a hand's breadth of gap.
            // Rock at the very edge of the lidar's reach is where it stopped seeing, not a wall: the
            // passage going on past the end of the scan.
            val wallish =
                settle(
                    points,
                    points.map { p ->
                        val near = map.index(p.x, p.y)?.let { nearUpright[it] } ?: false
                        val reach = nearestWalk(p.x, p.y)?.let { hypot(it.x - p.x, it.y - p.y) } ?: SIGHT_METRES
                        near && reach < SIGHT_EDGE_METRES
                    },
                )
            for ((isWall, run) in runs(points + points.first(), wallish + wallish.first())) {
                if (run.size < 2) continue
                if (isWall) {
                    walls += run
                } else {
                    unseen += run
                    if (length(run) >= LEAD_METRES) leads += run[run.size / 2]
                }
            }
        }

        // Inside the outline, only what is clearly there: rock standing free in the passage, big
        // enough to walk round.
        val nearRock = map.dilate(isRock, (WALL_NEAR_METRES / CELL_METRES).roundToInt())
        val boulders = mutableListOf<List<Coord3D>>()
        for (loop in map.outlines(passage)) {
            val raw = loop.map { (x, y) -> Coord3D(x, y, 0f) }
            val area = abs(signedArea(raw))
            if (signedArea(raw) >= 0 || area < BOULDER_LEAST_AREA || area > BOULDER_MOST_AREA) continue
            val points = simple(loop).map { (x, y) -> Coord3D(x, y, heightOf(x, y)) }
            val inside = points.all { p -> map.index(p.x, p.y)?.let { footprint[it] && nearRock[it] } ?: false }
            if (inside) boulders += points + points.first()
        }

        val (roofAndFloor, lows) = elevation(seen, footprint, map, legs)
        // All the scans together: each sees only part of a ledge, and across a slice the lowest
        // rock in a strip is not thrown by one scan lying a few centimetres off another.
        // Away from the walls: where the floor meets a wall it drops, and that is not a step.
        val floorSpace = map.erode(footprint, STEP_CLEAR_CELLS)
        val steps = withoutRepeats(steps(seen, floorSpace, map, legs) + climbs(seen, floorSpace, map, legs))
        return RockDrawing(walls, unseen, boulders, steps, roofAndFloor, leads, lows, floorContours(seen, footprint, map))
    }

    /** The floor and roof along every leg, from the rock inside the passage, and its low stretches. */
    private fun elevation(
        rock: List<Coord3D>,
        passage: BooleanArray,
        map: Grid,
        legs: List<SurveyLeg>,
    ): Pair<List<List<Coord3D>>, List<Pair<Coord3D, Float>>> {
        val inside = map.dilate(passage, 2)
        class Bin { val z = mutableListOf<Float>() }
        val bins = legs.map { leg -> Array(maxOf(1, (planLength(leg) / SLICE_METRES).toInt())) { Bin() } }
        for (p in rock) {
            val i = map.index(p.x, p.y) ?: continue
            if (!inside[i]) continue
            var best = -1
            var bestD = Float.MAX_VALUE
            var bestT = 0f
            for ((k, leg) in legs.withIndex()) {
                val (d, t) = planDistanceAlong(p, leg)
                if (d < bestD) {
                    bestD = d
                    best = k
                    bestT = t
                }
            }
            if (best < 0 || bestT < 0f || bestT > 1f) continue
            val slices = bins[best]
            slices[min(slices.size - 1, (bestT * slices.size).toInt())].z += p.z
        }
        val lines = mutableListOf<List<Coord3D>>()
        val lows = mutableListOf<Pair<Coord3D, Float>>()
        for ((k, leg) in legs.withIndex()) {
            // Each slice's floor and roof, or null where too little rock was seen.
            val slices = bins[k].withIndex().map { (s, bin) ->
                if (bin.z.size < SLICE_POINTS) return@map null
                bin.z.sort()
                val t = (s + 0.5f) / bins[k].size
                val x = leg.from.x + (leg.to.x - leg.from.x) * t
                val y = leg.from.y + (leg.to.y - leg.from.y) * t
                Triple(Coord3D(x, y, 0f), bin.z[(bin.z.size * 0.03f).toInt()], bin.z[min(bin.z.size - 1, (bin.z.size * 0.97f).toInt())])
            }
            for (which in 0..1) {
                val heights = slices.map { slice -> slice?.let { if (which == 0) it.second else it.third } }
                val smoothed = median3(heights)
                val line = mutableListOf<Coord3D>()
                for ((i, h) in smoothed.withIndex()) {
                    val at = slices[i]?.first
                    // A gap, or a jump no passage makes in a quarter of a metre: the line breaks there.
                    if (h == null || at == null || (line.isNotEmpty() && abs(line.last().z - h) > JUMP_METRES)) {
                        if (line.size >= 2) lines += line.toList()
                        line.clear()
                    }
                    if (h != null && at != null) line += Coord3D(at.x, at.y, h)
                }
                if (line.size >= 2) lines += line.toList()
            }
            val lowRun = mutableListOf<Pair<Coord3D, Float>>()
            fun endLow() {
                if (lowRun.size * SLICE_METRES >= LOW_SHORTEST_METRES) {
                    lows += lowRun[lowRun.size / 2].first to lowRun.map { it.second }.sorted()[lowRun.size / 2]
                }
                lowRun.clear()
            }
            for (slice in slices) {
                val (at, bottom, top) = slice ?: run { endLow(); null } ?: continue
                if (top - bottom < LOW_METRES) lowRun += Coord3D(at.x, at.y, bottom) to (top - bottom) else endLow()
            }
            endLow()
        }
        return lines to lows
    }

    /**
     * Ledges along a passage: looked for across it, as a surveyor sees a canyon, in a slice every
     * SLICE_METRES along each leg. In each slice the floor's height is taken across the passage,
     * the lowest rock in each strip a tenth of a metre wide, and from the bottom of the slice
     * outwards to either side each place where it rises steeply and then levels off again for at
     * least a hand's breadth is the lip of a ledge, the drop below it its height. Where it rises and
     * keeps rising, that is the wall, and there is no ledge beyond. Lips in one slice after another,
     * close beside each other, are one ledge, and one shorter than a metre is not drawn. Each line
     * runs with the low side on its left, as Therion draws a step's ticks.
     */
    private fun steps(rock: List<Coord3D>, inside: BooleanArray, map: Grid, legs: List<SurveyLeg>): List<RockDrawing.Step> {
        val grid = PointGrid(rock, 1f)
        class Lip(val at: Coord3D, val drop: Float)
        val found = mutableListOf<RockDrawing.Step>()
        for (leg in legs) {
            val dx = leg.to.x - leg.from.x
            val dy = leg.to.y - leg.from.y
            val length = hypot(dx, dy)
            if (length < SLICE_METRES * 2) continue
            val ux = dx / length
            val uy = dy / length
            // Across: to the right of the leg's direction.
            val rx = uy
            val ry = -ux
            val slices = (length / SLICE_METRES).toInt()
            // For each side, the lips of each slice in order along the leg.
            val sides = List(2) { MutableList(slices) { mutableListOf<Lip>() } }
            for (s in 0 until slices) {
                val t = (s + 0.5f) * SLICE_METRES
                val cx = leg.from.x + ux * t
                val cy = leg.from.y + uy * t
                val bins = arrayOfNulls<MutableList<Float>>(2 * ACROSS_BINS + 1)
                grid.forEachNear(cx, cy, ACROSS_BINS * ACROSS_METRES + 1f) { p ->
                    val along = (p.x - cx) * ux + (p.y - cy) * uy
                    if (abs(along) > SLICE_METRES / 2) return@forEachNear
                    val i = map.index(p.x, p.y) ?: return@forEachNear
                    if (!inside[i]) return@forEachNear
                    val across = (p.x - cx) * rx + (p.y - cy) * ry
                    val bin = (across / ACROSS_METRES).roundToInt() + ACROSS_BINS
                    if (bin !in bins.indices) return@forEachNear
                    (bins[bin] ?: mutableListOf<Float>().also { bins[bin] = it }) += p.z
                }
                val floor = bins.map { list ->
                    if (list == null || list.size < FLOOR_POINTS) null else list.sorted()[1]
                }
                val bottom = floor.withIndex().filter { it.value != null }.minByOrNull { it.value!! }?.index ?: continue
                for ((side, step) in listOf(0 to 1, 1 to -1)) {
                    for ((top, rise) in lipsFrom(floor, bottom, step)) {
                        val across = (top - ACROSS_BINS) * ACROSS_METRES
                        sides[side][s] += Lip(Coord3D(cx + rx * across, cy + ry * across, floor[top]!!), rise)
                    }
                }
            }
            // Lips one slice to the next, close beside each other and of a like height, are one ledge.
            for ((side, lips) in sides.withIndex()) {
                val used = List(slices) { BooleanArray(lips[it].size) }
                for (s0 in 0 until slices) {
                    for (start in lips[s0].indices) {
                        if (used[s0][start]) continue
                        used[s0][start] = true
                        val run = mutableListOf(lips[s0][start])
                        var s = s0
                        // On to the next slice, or past one with nothing found in it.
                        while (true) {
                            val last = run.last()
                            var linked = false
                            for (ahead in 1..LEDGE_GAP_SLICES) {
                                val t = s + ahead
                                if (t >= slices) break
                                val next = lips[t].withIndex()
                                    .filter { (n, lip) -> !used[t][n] && hypot(lip.at.x - last.at.x, lip.at.y - last.at.y) <= LEDGE_LINK_METRES + SLICE_METRES * (ahead - 1) && abs(lip.drop - last.drop) <= LEDGE_DROP_SPREAD }
                                    .minByOrNull { (_, lip) -> hypot(lip.at.x - last.at.x, lip.at.y - last.at.y) } ?: continue
                                used[t][next.index] = true
                                run += next.value
                                s = t
                                linked = true
                                break
                            }
                            if (!linked) break
                        }
                        if (run.size < LEDGE_LEAST_LIPS || length(run.map { it.at }) < LEDGE_SHORTEST_METRES) continue
                        val smoothed = run.indices.map { n ->
                            val part = run.subList(maxOf(0, n - 2), minOf(run.size, n + 3))
                            Coord3D(part.map { it.at.x }.average().toFloat(), part.map { it.at.y }.average().toFloat(), part.map { it.at.z }.average().toFloat())
                        }
                        val line = simplify(smoothed, STEP_TOLERANCE_METRES)
                        // On the right of the leg the low side, towards the middle, is on the line's
                        // left as it runs along the leg; on the left, the line runs back.
                        val drops = run.map { it.drop }.sorted()
                        found += RockDrawing.Step(if (side == 0) line else line.reversed(), drops[drops.size / 2])
                    }
                }
            }
        }
        return found
    }

    /**
     * The lips found walking out from [bottom] one strip at a time by [step], in a profile of the
     * floor's height strip by strip (null where nothing was seen): each strip where the floor
     * rises steeply, at least STEP_METRES within RISE_ACROSS_METRES, and then goes on no steeper
     * than SHELF_SLOPE for SHELF_LEAST_METRES. Rising and rising is a wall, and ends the walk.
     * Each lip is the strip at the top of the rise and how much it rose.
     */
    private fun lipsFrom(floor: List<Float?>, bottom: Int, step: Int): List<Pair<Int, Float>> {
        val lips = mutableListOf<Pair<Int, Float>>()
        fun next(from: Int): Int? {
            var j = from + step
            if (j in floor.indices && floor[j] == null) j += step
            return j.takeIf { it in floor.indices && floor[it] != null }
        }
        var i = bottom
        while (true) {
            val j = next(i) ?: break
            if (floor[j]!! - floor[i]!! <= FLAT_METRES) {
                i = j
                continue
            }
            var top = j
            while (true) {
                val k = next(top) ?: break
                if (floor[k]!! - floor[top]!! <= FLAT_METRES || abs(k - i) * ACROSS_METRES > RISE_ACROSS_METRES) break
                top = k
            }
            val rise = floor[top]!! - floor[i]!!
            if (rise < STEP_METRES) {
                i = top
                continue
            }
            var shelf = 0
            var k = top
            while (true) {
                val n = next(k) ?: break
                val d = floor[n]!! - floor[k]!!
                if (d > SHELF_SLOPE || d < -SHELF_SLOPE * 3) break
                shelf++
                k = n
            }
            if (shelf * ACROSS_METRES < SHELF_LEAST_METRES) break
            lips += top to rise
            i = top
        }
        return lips
    }

    /**
     * Steps across the passage: the same lips, looked for along each leg in the floor down its
     * middle, each drawn across the passage at the lip, as wide as the upper floor is there, and
     * running with the low side on its left.
     */
    private fun climbs(rock: List<Coord3D>, inside: BooleanArray, map: Grid, legs: List<SurveyLeg>): List<RockDrawing.Step> {
        val grid = PointGrid(rock, 1f)
        val found = mutableListOf<RockDrawing.Step>()
        for (leg in legs) {
            val dx = leg.to.x - leg.from.x
            val dy = leg.to.y - leg.from.y
            val length = hypot(dx, dy)
            if (length < SLICE_METRES * 2) continue
            val ux = dx / length
            val uy = dy / length
            val rx = uy
            val ry = -ux
            val bins = arrayOfNulls<MutableList<Float>>((length / ACROSS_METRES).toInt() + 1)
            val near = mutableListOf<Triple<Float, Float, Float>>()
            grid.forEachNear((leg.from.x + leg.to.x) / 2, (leg.from.y + leg.to.y) / 2, length / 2 + CLIMB_REACH_METRES) { p ->
                val i = map.index(p.x, p.y) ?: return@forEachNear
                if (!inside[i]) return@forEachNear
                val along = (p.x - leg.from.x) * ux + (p.y - leg.from.y) * uy
                val across = (p.x - leg.from.x) * rx + (p.y - leg.from.y) * ry
                if (along < 0f || along > length || abs(across) > CLIMB_REACH_METRES) return@forEachNear
                near += Triple(along, across, p.z)
                if (abs(across) > CLIMB_MIDDLE_METRES) return@forEachNear
                val bin = (along / ACROSS_METRES).toInt().coerceAtMost(bins.lastIndex)
                (bins[bin] ?: mutableListOf<Float>().also { bins[bin] = it }) += p.z
            }
            val floor = bins.map { list -> if (list == null || list.size < FLOOR_POINTS) null else list.sorted()[1] }
            val bottom = floor.withIndex().filter { it.value != null }.minByOrNull { it.value!! }?.index ?: continue
            for (step in listOf(1, -1)) {
                for ((top, rise) in lipsFrom(floor, bottom, step)) {
                    val at = top * ACROSS_METRES
                    val height = floor[top]!!
                    // As wide as the upper floor at the lip.
                    // Out from the leg each way while the upper floor goes on unbroken: rock at that
                    // height further across, past a gap, is another part of the cave.
                    val strips = near.filter { (a, _, z) -> abs(a - at) <= SLICE_METRES / 2 && abs(z - height) <= SHELF_METRES }
                        .map { (it.second / ACROSS_METRES).roundToInt() }.toSet()
                    if (0 !in strips && 1 !in strips && -1 !in strips) continue
                    var low = 0
                    while ((low - 1) in strips || (low - 2) in strips) low -= 1
                    var high = 0
                    while ((high + 1) in strips || (high + 2) in strips) high += 1
                    val from = low * ACROSS_METRES
                    val to = high * ACROSS_METRES
                    if (to - from < CLIMB_NARROWEST_METRES) continue
                    fun point(across: Float) = Coord3D(leg.from.x + ux * at + rx * across, leg.from.y + uy * at + ry * across, height)
                    // Walking forward and finding a rise, the low side is behind: run from the
                    // right of the leg to its left, which puts behind on the line's left.
                    val line = if (step == 1) listOf(point(to), point(from)) else listOf(point(from), point(to))
                    found += RockDrawing.Step(line, rise)
                }
            }
        }
        return found
    }

    /**
     * Contours of the floor's height, inside the outline: from the lowest rock in each patch of
     * plan, smoothed over its neighbours, cut every FLOOR_CONTOUR_METRES. Where a contour runs
     * along the outline it is left out, as it would only draw the wall again.
     */
    private fun floorContours(rock: List<Coord3D>, footprint: BooleanArray, map: Grid): List<Pair<Float, List<Coord3D>>> {
        val lowest = HashMap<Int, MutableList<Float>>()
        for (p in rock) {
            val i = map.index(p.x, p.y) ?: continue
            if (!footprint[i]) continue
            val list = lowest.getOrPut(i) { mutableListOf() }
            list += p.z
            if (list.size > FLOOR_POINTS * 4) {
                list.sort()
                while (list.size > FLOOR_POINTS) list.removeAt(list.lastIndex)
            }
        }
        val raw = FloatArray(map.size) { Float.NaN }
        for ((i, list) in lowest) if (list.size >= FLOOR_POINTS) raw[i] = list.sorted()[FLOOR_POINTS / 2]
        // The middle of each patch and its neighbours: one stray return is not a pit.
        val floor = FloatArray(map.size) { i ->
            if (raw[i].isNaN()) return@FloatArray Float.NaN
            val around = (map.around(i, 1) + i).map { raw[it] }.filter { !it.isNaN() }.sorted()
            around[around.size / 2]
        }
        val known = floor.filter { !it.isNaN() }
        if (known.isEmpty()) return emptyList()
        val contours = mutableListOf<Pair<Float, List<Coord3D>>>()
        // A corner of the grid is inside if every patch round it has a floor: a contour there is
        // a change of height, not the edge of what was seen.
        fun interior(x: Int, y: Int): Boolean {
            for (dy in -1..0) for (dx in -1..0) {
                val cx = x + dx
                val cy = y + dy
                if (cx !in 0 until map.width || cy !in 0 until map.height) return false
                if (floor[cy * map.width + cx].isNaN()) return false
            }
            return true
        }
        var level = kotlin.math.ceil(known.minOrNull()!! / FLOOR_CONTOUR_METRES) * FLOOR_CONTOUR_METRES
        val top = known.maxOrNull()!!
        while (level <= top) {
            val above = BooleanArray(map.size) { !floor[it].isNaN() && floor[it] >= level }
            for (loop in map.outlines(above)) {
                val run = mutableListOf<Coord3D>()
                fun end() {
                    if (run.size >= CONTOUR_LEAST_POINTS) {
                        val smooth = run.indices.map { n ->
                            val part = run.subList(maxOf(0, n - 2), minOf(run.size, n + 3))
                            Coord3D(part.map { it.x }.average().toFloat(), part.map { it.y }.average().toFloat(), level)
                        }
                        contours += level to simplify(smooth, CONTOUR_TOLERANCE_METRES)
                    }
                    run.clear()
                }
                for ((x, y) in loop + loop.first()) {
                    val gx = ((x - map.minX) / CELL_METRES).roundToInt()
                    val gy = ((y - map.minY) / CELL_METRES).roundToInt()
                    if (interior(gx, gy)) run += Coord3D(x, y, level) else end()
                }
                end()
            }
            level += FLOOR_CONTOUR_METRES
        }
        return contours
    }

    /**
     * One line for each lip: where scans overlap, each finds it, a few centimetres from the others.
     * The longest is kept, and any other mostly along it dropped.
     */
    /** How thick a slice of rock makes a station's section, either side of its plane. */
    private const val SECTION_SLAB_METRES = 0.15f

    /** How far out from the station a section reaches, either way. */
    private const val SECTION_REACH_METRES = 5f

    /** A walk point further than this along the passage from a section's plane is not in it. */
    private const val SECTION_WALK_SLAB_METRES = 0.6f

    /** How far a section's outline may be moved to keep it simple: a section is a sketch. */
    private const val SECTION_TOLERANCE_METRES = 0.1f

    /** How far from the phone a section looks for rock: further is a way on, unseen. */
    private const val SECTION_SIGHT_METRES = 4f

    /** Room the phone wants round it to look out from for a section, in cells: 40 cm. */
    private const val SECTION_ROOM_CELLS = 4

    /** Places in the plane tried, nearest the station first. */
    private const val SECTION_MOST_CANDIDATES = 400

    /** Rays round the phone, every 2 degrees, and how far each steps. */
    private const val SECTION_RAYS = 180
    private const val SECTION_RAY_STEP_METRES = 0.05f

    /** The smallest section drawn, in square metres: a crawl a metre and a half by half a metre. */
    private const val SECTION_LEAST_AREA = 0.75f

    /** The share of rays round a section that must find rock for it to be drawn. */
    private const val SECTION_LEAST_SEEN = 0.7f

    /** How far a ray's rock may be from its neighbours' before it is taken for a gap. */
    private const val SECTION_OUT_OF_LINE_METRES = 0.3f

    /** Rays either side a section's wall is checked against the median of. */
    private const val SECTION_STEADY = 3

    /** Rays in a row seeing nothing that are bridged rather than left open: 10 degrees. */
    private const val SECTION_BRIDGE_RAYS = 5

    /**
     * The passage's outline across it at [centre], square to [bearingDegrees], in a section's own
     * drawing space: metres from the station, across to the right and downwards.
     *
     * Stations are marks on the rock, so the outline is not measured out from the station, which
     * gives a star of spikes from a mark on a wall. It is measured out from where the phone was,
     * nearest the station in the section's plane, which is in the open: the slice of rock is laid
     * on a 10 cm grid, gaps of 20 cm closed, and a ray every 2 degrees goes out to the first rock,
     * one far out of line with its neighbours taken for a gap. Where rays find no rock within 4 m
     * for more than 10 degrees, the outline is left open, unseen. Empty where no walk crosses the
     * plane nearby, under 70% of the way round was seen, any of it is open, or it is smaller
     * than a crawl: pieces of wall, and pockets in clutter, are not a section.
     */
    fun section(rock: PointGrid, walks: List<Coord3D>, centre: Coord3D, bearingDegrees: Float): List<List<Coord2D>> {
        val radians = bearingDegrees.toDouble() * PI / 180
        val cosine = kotlin.math.cos(radians).toFloat()
        val sine = kotlin.math.sin(radians).toFloat()
        fun along(p: Coord3D) = (p.x - centre.x) * sine + (p.y - centre.y) * cosine
        fun across(p: Coord3D) = (p.x - centre.x) * cosine - (p.y - centre.y) * sine
        val reach = SECTION_REACH_METRES
        val map = Grid(-reach, -reach, (2 * reach / CELL_METRES).toInt(), (2 * reach / CELL_METRES).toInt())
        val solid = BooleanArray(map.size)
        rock.forEachNear(centre.x, centre.y, reach * 1.5f) { p ->
            if (abs(along(p)) > SECTION_SLAB_METRES) return@forEachNear
            map.index(across(p), p.z - centre.z)?.let { solid[it] = true }
        }
        // Gaps in the scan up to 20 cm are closed, so a ray does not slip through between points.
        val rockCells = map.dilate(solid, 1)
        // Where the phone was, to look out from: in the open, not where it touched the station's
        // mark on the wall. The nearest place in the plane with room round it, or failing that the
        // place with the most room.
        fun room(p: Coord3D): Int {
            val i = map.index(across(p), p.z - centre.z) ?: return 0
            for (r in 0..SECTION_ROOM_CELLS) {
                if (rockCells[i] || map.around(i, r).any { rockCells[it] }) return r
            }
            return SECTION_ROOM_CELLS + 1
        }
        val candidates = walks
            .filter { abs(along(it)) <= SECTION_WALK_SLAB_METRES && abs(across(it)) < SECTION_SIGHT_METRES && abs(it.z - centre.z) < SECTION_SIGHT_METRES }
            .sortedBy { hypot(across(it), it.z - centre.z) + abs(along(it)) }
            .take(SECTION_MOST_CANDIDATES)
            .map { it to room(it) }
        val eye = (candidates.firstOrNull { it.second > SECTION_ROOM_CELLS } ?: candidates.maxByOrNull { it.second })
            ?.takeIf { it.second > 0 }?.first ?: return emptyList()
        val ex = across(eye)
        val eu = eye.z - centre.z
        val distances = List(SECTION_RAYS) { k ->
            val angle = 2 * PI * k / SECTION_RAYS
            val da = kotlin.math.cos(angle).toFloat()
            val du = kotlin.math.sin(angle).toFloat()
            var d = SECTION_RAY_STEP_METRES
            var hit: Float? = null
            while (d < SECTION_SIGHT_METRES) {
                val i = map.index(ex + da * d, eu + du * d) ?: break
                if (rockCells[i]) {
                    // The rock was thickened a cell to close gaps: its own edge is about that further.
                    hit = d + CELL_METRES / 2
                    break
                }
                d += SECTION_RAY_STEP_METRES
            }
            hit
        }
        // Only where most of the way round was seen: a few pieces of wall are not a section.
        if (distances.count { it != null } < SECTION_RAYS * SECTION_LEAST_SEEN) return emptyList()
        // A ray through a gap reaches the next rock beyond: one far out of line with its
        // neighbours' median is taken for a gap, and bridged, rather than drawn.
        val steady = distances.indices.map { k ->
            val d = distances[k] ?: return@map null
            val median = (-SECTION_STEADY..SECTION_STEADY).mapNotNull { distances[(k + it + SECTION_RAYS) % SECTION_RAYS] }.sorted().let { it[it.size / 2] }
            d.takeIf { abs(it - median) <= SECTION_OUT_OF_LINE_METRES }
        }
        // Start the loop at a ray that saw nothing, if any, so open stretches end strokes.
        val start = steady.indexOfFirst { it == null }.let { if (it < 0) 0 else it }
        val strokes = mutableListOf<List<Coord3D>>()
        var current = mutableListOf<Coord3D>()
        var missing = 0
        for (step in 0..SECTION_RAYS) {
            val k = (start + step) % SECTION_RAYS
            val d = steady[k]
            if (d == null) {
                missing++
                if (missing > SECTION_BRIDGE_RAYS && current.isNotEmpty()) {
                    strokes += current
                    current = mutableListOf()
                }
                continue
            }
            missing = 0
            val angle = 2 * PI * k / SECTION_RAYS
            // Across to the right, and downwards, from the station: the section's drawing space.
            current.add(Coord3D(ex + kotlin.math.cos(angle).toFloat() * d, -(eu + kotlin.math.sin(angle).toFloat() * d), 0f))
        }
        if (current.isNotEmpty()) strokes += current
        // A section is a closed outline, as one is drawn by hand: one with a stretch unseen is
        // left for the surveyor, rather than drawn as pieces.
        if (missingRun(steady) > SECTION_BRIDGE_RAYS || strokes.size != 1) return emptyList()
        val stroke = strokes.single()
        if (stroke.size < 3) return emptyList()
        // Smaller than a crawl is a pocket among clutter in the slice, not the passage.
        if (abs(signedArea(stroke)) < SECTION_LEAST_AREA) return emptyList()
        // The grid leaves a stair on a sloping wall: straightened to within a cell, then rounded.
        return listOf(chaikin(simplify(stroke + stroke.first(), SECTION_TOLERANCE_METRES)).map { Coord2D(it.x, it.y) })
    }

    /** The longest run of rays in a row, round the circle, that found nothing. */
    private fun missingRun(distances: List<Float?>): Int {
        var longest = 0
        var run = 0
        for (k in 0 until 2 * distances.size) {
            if (distances[k % distances.size] == null) run++ else run = 0
            longest = maxOf(longest, minOf(run, distances.size))
        }
        return longest
    }

    /** Corners cut twice, keeping the ends: a stair-stepped edge rounded as a hand draws it. */
    private fun chaikin(points: List<Coord3D>): List<Coord3D> {
        var line = points
        repeat(2) {
            val out = mutableListOf(line.first())
            for ((a, b) in line.zipWithNext()) {
                out += Coord3D(a.x * 0.75f + b.x * 0.25f, a.y * 0.75f + b.y * 0.25f, 0f)
                out += Coord3D(a.x * 0.25f + b.x * 0.75f, a.y * 0.25f + b.y * 0.75f, 0f)
            }
            out += line.last()
            line = out
        }
        return line
    }

    private fun withoutRepeats(steps: List<RockDrawing.Step>): List<RockDrawing.Step> {
        val kept = mutableListOf<RockDrawing.Step>()
        for (step in steps.sortedByDescending { length(it.line) }) {
            val along = step.line.count { p ->
                kept.any { k -> k.line.zipWithNext().any { (a, b) -> distanceToSegment(p, a, b) < REPEAT_METRES } }
            }
            if (along * 2 < step.line.size) kept += step
        }
        return kept
    }

    /** Each value the middle of itself and its neighbours, so one stray slice does not spike. */
    private fun median3(values: List<Float?>): List<Float?> =
        values.indices.map { i ->
            val here = values[i] ?: return@map null
            val around = listOfNotNull(values.getOrNull(i - 1), here, values.getOrNull(i + 1)).sorted()
            around[around.size / 2]
        }

    private fun longestRun(bits: Long): Int {
        var best = 0
        var run = 0
        for (b in 0 until 64) {
            if (bits and (1L shl b) != 0L) {
                run++
                best = max(best, run)
            } else {
                run = 0
            }
        }
        return best
    }

    private fun runs(points: List<Coord3D>, kinds: List<Boolean>): List<Pair<Boolean, List<Coord3D>>> {
        val out = mutableListOf<Pair<Boolean, MutableList<Coord3D>>>()
        for ((i, p) in points.withIndex()) {
            val kind = kinds[i]
            if (out.isEmpty() || out.last().first != kind) {
                // Each run starts where the last ended, so wall and unseen meet with no gap.
                val start = out.lastOrNull()?.second?.lastOrNull()
                out += kind to mutableListOf<Coord3D>().also { if (start != null) it += start }
            }
            out.last().second += p
        }
        // A loop that started part way through a run: join its two ends.
        if (out.size >= 2 && out.first().first == out.last().first) {
            val last = out.removeAt(out.lastIndex)
            out[0] = last.first to (last.second + out[0].second.drop(1)).toMutableList()
        }
        return out
    }

    /** An outline as a surveyor draws it: the cells' staircase gone, then the corners rounded. */
    private fun simple(loop: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
        val points = loop.map { (x, y) -> Coord3D(x, y, 0f) }
        // A loop simplified in two halves, split at the point furthest from its start.
        val far = points.indices.maxByOrNull { hypot(points[it].x - points[0].x, points[it].y - points[0].y) } ?: 0
        if (far == 0) return loop
        val first = simplify(points.subList(0, far + 1), OUTLINE_TOLERANCE_METRES)
        val second = simplify(points.subList(far, points.size) + points.first(), OUTLINE_TOLERANCE_METRES)
        val corners = (first + second.drop(1).dropLast(1)).map { it.x to it.y }
        if (corners.size < 3) return loop
        var rounded = corners
        repeat(3) {
            val next = ArrayList<Pair<Float, Float>>(rounded.size * 2)
            for (i in rounded.indices) {
                val (ax, ay) = rounded[i]
                val (bx, by) = rounded[(i + 1) % rounded.size]
                next += (0.75f * ax + 0.25f * bx) to (0.75f * ay + 0.25f * by)
                next += (0.25f * ax + 0.75f * bx) to (0.25f * ay + 0.75f * by)
            }
            rounded = next
        }
        return rounded
    }

    /** Short runs of one kind among long runs of the other become the other, round a loop. */
    private fun settle(points: List<Coord3D>, kinds: List<Boolean>): List<Boolean> {
        val out = kinds.toMutableList()
        repeat(2) {
            if (out.all { it } || out.none { it }) return out
            val n = out.size
            // Start at a change, so no run wraps round the start.
            val start = (0 until n).first { out[it] != out[(it - 1 + n) % n] }
            var i = 0
            while (i < n) {
                val kind = out[(start + i) % n]
                var j = i
                var metres = 0f
                while (j < n && out[(start + j) % n] == kind) {
                    val a = points[(start + j) % n]
                    val b = points[(start + j + 1) % n]
                    metres += hypot(a.x - b.x, a.y - b.y)
                    j++
                }
                if (metres < SETTLE_METRES) for (k in i until j) out[(start + k) % n] = !kind
                i = j
            }
        }
        return out
    }

    /** Corners of the cells cut by a step and a half of Chaikin's, which rounds them as rock is. */
    private fun smooth(loop: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
        // First the cells' staircase averaged away, a few cells either side, then rounded.
        val n = loop.size
        val reach = minOf(SMOOTH_CELLS, (n - 1) / 2)
        var points = List(n) { i ->
            var x = 0f
            var y = 0f
            for (k in -reach..reach) {
                val (px, py) = loop[((i + k) % n + n) % n]
                x += px
                y += py
            }
            x / (2 * reach + 1) to y / (2 * reach + 1)
        }
        repeat(2) {
            val next = ArrayList<Pair<Float, Float>>(points.size * 2)
            for (i in points.indices) {
                val (ax, ay) = points[i]
                val (bx, by) = points[(i + 1) % points.size]
                next += (0.75f * ax + 0.25f * bx) to (0.75f * ay + 0.25f * by)
                next += (0.25f * ax + 0.75f * bx) to (0.25f * ay + 0.75f * by)
            }
            points = next
        }
        return points
    }

    /** Fewer points, none moved more than a few centimetres: Douglas and Peucker's. */
    internal fun simplify(points: List<Coord3D>, tolerance: Float = 0.04f): List<Coord3D> {
        if (points.size < 3) return points
        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.lastIndex] = true
        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.add(0 to points.lastIndex)
        while (stack.isNotEmpty()) {
            val (a, b) = stack.removeLast()
            var worst = -1
            var worstD = tolerance
            for (i in a + 1 until b) {
                val d = distanceToSegment(points[i], points[a], points[b])
                if (d > worstD) {
                    worstD = d
                    worst = i
                }
            }
            if (worst >= 0) {
                keep[worst] = true
                stack.add(a to worst)
                stack.add(worst to b)
            }
        }
        return points.filterIndexed { i, _ -> keep[i] }
    }

    private fun distanceToSegment(p: Coord3D, a: Coord3D, b: Coord3D): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val l = dx * dx + dy * dy
        val t = if (l == 0f) 0f else (((p.x - a.x) * dx + (p.y - a.y) * dy) / l).coerceIn(0f, 1f)
        return hypot(a.x + t * dx - p.x, a.y + t * dy - p.y)
    }

    private fun signedArea(points: List<Coord3D>): Float {
        var sum = 0f
        for (i in points.indices) {
            val a = points[i]
            val b = points[(i + 1) % points.size]
            sum += a.x * b.y - b.x * a.y
        }
        return sum / 2
    }

    private fun length(points: List<Coord3D>) = points.zipWithNext { a, b -> hypot(a.x - b.x, a.y - b.y) }.sum()

    private fun planLength(leg: SurveyLeg) = hypot(leg.to.x - leg.from.x, leg.to.y - leg.from.y)

    private fun planDistanceAlong(p: Coord3D, leg: SurveyLeg): Pair<Float, Float> {
        val dx = leg.to.x - leg.from.x
        val dy = leg.to.y - leg.from.y
        val l = dx * dx + dy * dy
        val raw = if (l == 0f) 0f else ((p.x - leg.from.x) * dx + (p.y - leg.from.y) * dy) / l
        val t = raw.coerceIn(0f, 1f)
        val d = hypot(leg.from.x + t * dx - p.x, leg.from.y + t * dy - p.y)
        return d to raw
    }
}

/** A square grid over the plan, row by row from the south west. */
internal class Grid(val minX: Float, val minY: Float, val width: Int, val height: Int) {
    val size = width * height
    private val cell = RockDrawer.CELL_METRES

    fun index(x: Float, y: Float): Int? {
        val cx = floor((x - minX) / cell).toInt()
        val cy = floor((y - minY) / cell).toInt()
        return if (cx in 0 until width && cy in 0 until height) cy * width + cx else null
    }

    fun centre(i: Int): Pair<Float, Float> = (minX + (i % width + 0.5f) * cell) to (minY + (i / width + 0.5f) * cell)

    /** Every cell within [reach] cells of [i] each way, [i] itself left out. */
    fun around(i: Int, reach: Int): List<Int> {
        val x = i % width
        val y = i / width
        return buildList {
            for (dy in -reach..reach) for (dx in -reach..reach) {
                if (dx == 0 && dy == 0) continue
                val nx = x + dx
                val ny = y + dy
                if (nx in 0 until width && ny in 0 until height) add(ny * width + nx)
            }
        }
    }

    fun neighbours(i: Int): List<Int> {
        val x = i % width
        val y = i / width
        return buildList {
            if (x > 0) add(i - 1)
            if (x < width - 1) add(i + 1)
            if (y > 0) add(i - width)
            if (y < height - 1) add(i + width)
        }
    }

    fun dilate(cells: BooleanArray, by: Int): BooleanArray = spread(cells, by, true)

    fun erode(cells: BooleanArray, by: Int): BooleanArray = spread(cells, by, false)

    /** Each cell takes the value [to] if any cell within [by] of it has it: a square brush. */
    private fun spread(cells: BooleanArray, by: Int, to: Boolean): BooleanArray {
        // Rows, then columns: two passes of a line rather than one of a square.
        val rows = BooleanArray(size) { !to }
        for (y in 0 until height) {
            var last = -1_000_000
            for (x in 0 until width) {
                if (cells[y * width + x] == to) last = x
                if (x - last <= by) rows[y * width + x] = to
            }
            last = 1_000_000
            for (x in width - 1 downTo 0) {
                if (cells[y * width + x] == to) last = x
                if (last - x <= by) rows[y * width + x] = to
            }
        }
        val out = BooleanArray(size) { !to }
        for (x in 0 until width) {
            var last = -1_000_000
            for (y in 0 until height) {
                if (rows[y * width + x] == to) last = y
                if (y - last <= by) out[y * width + x] = to
            }
            last = 1_000_000
            for (y in height - 1 downTo 0) {
                if (rows[y * width + x] == to) last = y
                if (last - y <= by) out[y * width + x] = to
            }
        }
        return out
    }

    /** [cells] with every enclosed hole of fewer than [mostCells] cells filled in. */
    fun fillHoles(cells: BooleanArray, mostCells: Int): BooleanArray {
        val out = cells.copyOf()
        for (hole in components(BooleanArray(size) { !cells[it] })) {
            if (hole.size >= mostCells) continue
            val touchesEdge = hole.any { i -> i % width == 0 || i % width == width - 1 || i / width == 0 || i / width == height - 1 }
            if (!touchesEdge) for (i in hole) out[i] = true
        }
        return out
    }

    fun keepConnectedTo(cells: BooleanArray, seeds: List<Int>): BooleanArray {
        val out = BooleanArray(size)
        val queue = ArrayDeque<Int>()
        for (s in seeds) if (cells[s] && !out[s]) {
            out[s] = true
            queue.add(s)
        }
        while (queue.isNotEmpty()) {
            val i = queue.removeFirst()
            for (j in neighbours(i)) if (cells[j] && !out[j]) {
                out[j] = true
                queue.add(j)
            }
        }
        return out
    }

    fun components(cells: BooleanArray): List<List<Int>> {
        val seen = BooleanArray(size)
        val found = mutableListOf<List<Int>>()
        for (start in 0 until size) {
            if (!cells[start] || seen[start]) continue
            val part = mutableListOf<Int>()
            val queue = ArrayDeque(listOf(start))
            seen[start] = true
            while (queue.isNotEmpty()) {
                val i = queue.removeFirst()
                part += i
                val x = i % width
                val y = i / width
                for (dy in -1..1) for (dx in -1..1) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx !in 0 until width || ny !in 0 until height) continue
                    val j = ny * width + nx
                    if (cells[j] && !seen[j]) {
                        seen[j] = true
                        queue.add(j)
                    }
                }
            }
            found += part
        }
        return found
    }

    /**
     * The edges of the true cells, as closed loops of cell corners: anticlockwise round the
     * outside of a region, clockwise round a hole in it.
     */
    fun outlines(cells: BooleanArray): List<List<Pair<Float, Float>>> {
        fun on(x: Int, y: Int) = x in 0 until width && y in 0 until height && cells[y * width + x]
        // Each boundary edge, from corner to corner, with the true cell on its left.
        val next = HashMap<Long, MutableList<Long>>()
        fun key(x: Int, y: Int) = (x.toLong() shl 32) or (y.toLong() and 0xFFFFFFFFL)
        fun add(ax: Int, ay: Int, bx: Int, by: Int) {
            next.getOrPut(key(ax, ay)) { mutableListOf() } += key(bx, by)
        }
        for (y in 0 until height) for (x in 0 until width) {
            if (!on(x, y)) continue
            if (!on(x, y - 1)) add(x, y, x + 1, y)
            if (!on(x + 1, y)) add(x + 1, y, x + 1, y + 1)
            if (!on(x, y + 1)) add(x + 1, y + 1, x, y + 1)
            if (!on(x - 1, y)) add(x, y + 1, x, y)
        }
        val loops = mutableListOf<List<Pair<Float, Float>>>()
        while (next.isNotEmpty()) {
            val start = next.keys.first()
            val loop = mutableListOf<Pair<Float, Float>>()
            var at = start
            while (true) {
                val outs = next[at] ?: break
                val to = outs.removeAt(outs.lastIndex)
                if (outs.isEmpty()) next.remove(at)
                loop += (minX + (at shr 32).toInt() * cell) to (minY + at.toInt() * cell)
                at = to
                if (at == start) break
            }
            if (loop.size >= 4) loops += loop
        }
        return loops
    }
}

/**
 * Puts a RockDrawing on a survey's sketches and takes it off again.
 *
 * What goes in the drawing is what a surveyor would draw from the rock without needing to judge
 * anything: the walls, dashed where unseen with a question mark where the passage goes on, the
 * floor and roof on the elevation, and a cross-section at each station. Everything inside the
 * walls, which on a finished survey is a judgement about what is worth showing, goes on a
 * reference layer instead: the floor's contours, and the steps and boulders the rock suggests.
 * The reference is drawn on the plan to work from, but is left out of the plan's XVI and its
 * Therion lines, and written to an XVI of its own, shown behind the scrap in xTherion.
 *
 * Everything carries one of two ids, so drawing again replaces the last and removing it leaves
 * hand drawing and each scan's own lines untouched.
 */
object RockDrawingWriter {

    const val ID = "rock"

    /** The reference layer: floor contours, and the steps and boulders found in the rock. */
    const val FLOOR_ID = "rock-floor"

    /** Low to high, avoiding blue, which a survey keeps for water. */
    private val FLOOR_COLOURS = listOf(
        Colour.DARK_VIOLET,
        Colour.SLATE_BLUE,
        Colour.CADET_BLUE,
        Colour.MEDIUM_SEA_GREEN,
        Colour.YELLOW_GREEN,
        Colour.GOLD,
        Colour.DARK_ORANGE,
        Colour.ORANGE_RED,
        Colour.DARK_RED,
    )

    /** Therion's wall where it was not seen, drawn dashed in Therion. */
    const val UNSEEN = "wall -subtype presumed"

    /** A station further than this from every walk was not scanned round. */
    private const val SECTION_REACH_METRES = 3f

    /** How far to the right of the passage a section is put on the plan, past its wall. */
    private const val SECTION_OFFSET_METRES = 4f

    /** The placed rock and walk of every scan that has a placement, for RockDrawer. */
    fun scansOf(records: List<WallScanRecord>): List<PlacedScan> =
        records.mapNotNull { record ->
            val placement = record.review.placement ?: record.result?.placement ?: return@mapNotNull null
            PlacedScan(record.scan.points.map { placement.place(it) }, record.scan.trustedPath().map { placement.place(it) })
        }

    fun legsOf(survey: Survey, frame: SurveyFrame): List<SurveyLeg> =
        survey.getAllLegs().filter { it.hasDestination() }.mapNotNull { leg ->
            val from = survey.getOriginatingStation(leg) ?: return@mapNotNull null
            SurveyLeg(
                frame.stationPositions[from.name] ?: return@mapNotNull null,
                frame.stationPositions[leg.destination.name] ?: return@mapNotNull null,
            )
        }

    /** What write drew: counts for saying so. */
    class Drawn(val walls: Int, val leads: Int, val sections: Int, val reference: Int) {
        val total: Int get() = walls + leads + sections + reference
    }

    /**
     * Replaces any drawing from the rock on [survey] with [drawing], and a cross-section at each
     * station [scans] went near that has none on the plan yet.
     */
    fun write(survey: Survey, frame: SurveyFrame, drawing: RockDrawing, scans: List<PlacedScan> = emptyList()): Drawn {
        remove(survey)
        val plan = survey.getSketch(Projection2D.PLAN)
        val elevation = survey.getSketch(Projection2D.EXTENDED_ELEVATION)
        var walls = 0
        var reference = 0
        fun line(sketch: Sketch, points: List<Coord2D>, colour: Colour, type: String?, id: String = ID): Boolean {
            if (points.size < 2) return false
            val detail = PathDetail(points, colour)
            detail.scanId = id
            detail.lineType = type
            sketch.pathDetails.add(detail)
            return true
        }
        val toPlan = { p: Coord3D -> frame.toPlan(p) }
        for (w in drawing.walls) if (line(plan, w.map(toPlan), LineKind.WALL.colour, LineKind.WALL.therion)) walls++
        for (w in drawing.unseen) if (line(plan, w.map(toPlan), Colour.GREY, UNSEEN)) walls++
        for (l in drawing.roofAndFloor) {
            for (stroke in frame.toStrokes(l, Projection2D.EXTENDED_ELEVATION)) {
                if (line(elevation, stroke, LineKind.WALL.colour, LineKind.WALL.therion)) walls++
            }
        }
        for (lead in drawing.leads) plan.addTextDetail(frame.toPlan(lead), "?", LABEL_SIZE, Colour.MAGENTA).scanId = ID

        // The reference: no Therion type, so nothing in it is taken for part of the drawing.
        for (b in drawing.boulders) if (line(plan, b.map(toPlan), Colour.GREY, null, FLOOR_ID)) reference++
        for (s in drawing.steps) if (line(plan, s.line.map(toPlan), Colour.GREY, null, FLOOR_ID)) reference++
        if (drawing.floorContours.isNotEmpty()) {
            val lowest = drawing.floorContours.minOf { it.first }
            val highest = drawing.floorContours.maxOf { it.first }
            for ((height, contour) in drawing.floorContours) {
                val share = if (highest > lowest) (height - lowest) / (highest - lowest) else 0f
                val colour = FLOOR_COLOURS[(share * (FLOOR_COLOURS.size - 1)).roundToInt()]
                if (line(plan, contour.map(toPlan), colour, null, FLOOR_ID)) reference++
            }
        }
        val outline = (drawing.walls + drawing.unseen).flatMap { line -> densify(line.map(toPlan)) }
        val sections = if (scans.isEmpty()) 0 else sections(survey, frame, scans, outline)
        return Drawn(walls, drawing.leads.size, sections, reference)
    }

    /**
     * A cross-section beside each station a walk came within reach of and that has none on the
     * plan: the passage's outline there, square to it, from every scan's rock (see
     * RockDrawer.section), placed off to one side past the wall, clear of the sections already
     * placed and of the passage's walls, as a surveyor would put one. How many were made.
     */
    private fun sections(survey: Survey, frame: SurveyFrame, scans: List<PlacedScan>, walls: List<Coord2D>): Int {
        val plan = survey.getSketch(Projection2D.PLAN)
        val grid = PointGrid(scans.flatMap { it.rock })
        val walks = scans.flatMap { it.walk }
        // What is already on the plan, as boxes in plan coordinates, for new sections to keep clear of.
        val taken = plan.crossSectionDetails.map { box(it.sketch.pathDetails.flatMap { p -> p.path }, it.position) }.toMutableList()
        var made = 0
        for (station in survey.getAllStations()) {
            if (plan.crossSectionDetails.any { it.station === station }) continue
            val centre = frame.stationPositions[station.name] ?: continue
            if (walks.none { StationAnchoring.distance(it, centre) <= SECTION_REACH_METRES }) continue
            val bearing = CrossSectioner.angleOfSection(survey, station)
            val outlines = RockDrawer.section(grid, walks, centre, bearing)
            if (outlines.isEmpty()) continue
            val points = outlines.flatten()
            val radians = bearing.toDouble() * PI / 180
            val stationOnPlan = frame.toPlan(centre)
            // Right of the passage, in plan as the sketch has it.
            val right = frame.toPlan(Coord3D(centre.x + cos(radians).toFloat(), centre.y - sin(radians).toFloat(), centre.z)) - stationOnPlan
            val size = maxOf(points.maxOf { it.x } - points.minOf { it.x }, points.maxOf { it.y } - points.minOf { it.y })
            val reach = maxOf(points.maxOf { it.x }, -points.minOf { it.x })
            var placed: Coord2D? = null
            search@ for (step in 0 until SECTION_TRIES) {
                for (side in listOf(1f, -1f)) {
                    val distance = reach + SECTION_GAP_METRES + size / 2 + step * SECTION_STEP_METRES
                    val at = Coord2D(stationOnPlan.x + right.x * side * distance, stationOnPlan.y + right.y * side * distance)
                    val here = box(points, at)
                    val clear = walls.none { it.x > here.minX - SECTION_CLEAR_METRES && it.x < here.maxX + SECTION_CLEAR_METRES && it.y > here.minY - SECTION_CLEAR_METRES && it.y < here.maxY + SECTION_CLEAR_METRES }
                    if (clear && taken.none { overlaps(it, here) }) {
                        placed = at
                        break@search
                    }
                }
            }
            val at = placed ?: continue
            taken += box(points, at)
            val sketch = Sketch()
            for (outline in outlines) {
                val path = PathDetail(outline, Colour.BLACK)
                path.scanId = ID
                sketch.pathDetails.add(path)
            }
            val detail = CrossSectionDetail(at, CrossSection(station, bearing), sketch)
            detail.scanId = ID
            plan.crossSectionDetails.add(detail)
            made++
        }
        return made
    }

    /** Points along [line] no more than a quarter of a metre apart, for keeping clear of it. */
    private fun densify(line: List<Coord2D>): List<Coord2D> =
        if (line.size < 2) line else line.zipWithNext().flatMap { (a, b) ->
            val steps = maxOf(1, (hypot(b.x - a.x, b.y - a.y) / 0.25f).toInt())
            List(steps) { Coord2D(a.x + (b.x - a.x) * it / steps, a.y + (b.y - a.y) * it / steps) }
        } + line.last()

    private class Box(val minX: Float, val minY: Float, val maxX: Float, val maxY: Float)

    private fun box(points: List<Coord2D>, at: Coord2D): Box =
        if (points.isEmpty()) {
            Box(at.x, at.y, at.x, at.y)
        } else {
            Box(points.minOf { it.x } + at.x, points.minOf { it.y } + at.y, points.maxOf { it.x } + at.x, points.maxOf { it.y } + at.y)
        }

    private fun overlaps(a: Box, b: Box): Boolean =
        a.minX - SECTION_CLEAR_METRES < b.maxX && b.minX - SECTION_CLEAR_METRES < a.maxX &&
            a.minY - SECTION_CLEAR_METRES < b.maxY && b.minY - SECTION_CLEAR_METRES < a.maxY

    /** Room between a section and its passage's wall, and between two sections. */
    private const val SECTION_GAP_METRES = 1f
    private const val SECTION_CLEAR_METRES = 0.3f

    /** How much further out to try a section that would overlap another, and how many times. */
    private const val SECTION_STEP_METRES = 1f
    private const val SECTION_TRIES = 8

    /** Takes the drawing from the rock off [survey]; how many things went. */
    fun remove(survey: Survey): Int =
        ScanSketchWriter.removeScan(survey, ID) + ScanSketchWriter.removeScan(survey, FLOOR_ID)

    /** Whether [sketch] has a reference layer to write to an XVI of its own. */
    fun hasFloorContours(sketch: Sketch): Boolean =
        sketch.pathDetails.any { it.scanId == FLOOR_ID }

    private const val LABEL_SIZE = 0.6f
}
