package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord2D
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.sketch.Colour
import org.hwyl.sexytopo.shared.model.sketch.Symbol
import kotlin.math.floor

/**
 * What a pen line is a line of, which decides how it is drawn, which view it belongs on, and what
 * Therion calls it.
 *
 * Left and right walls are not kinds: the line is placed in three dimensions, so which side of
 * the passage it is on is already known. Nor are floor and roof: which drawing a line belongs on
 * is said by the scanner's mode, plan or elevation, when it is drawn (see DrawnOn), and a wall
 * line drawn in elevation is the floor or roof there, as Therion has them. What the drawer
 * chooses is only what the line follows.
 *
 * Colours are from the toolbar's own palette, so a line looks like what a surveyor would have
 * drawn it in by hand.
 */
enum class LineKind(
    val label: String,
    /** Therion's line type, with any options, as `line` takes it in a `.th2`. */
    val therion: String,
    val colour: Colour,
    val onPlan: Boolean,
    val onElevation: Boolean,
    /** Joined end to start when finished: an outline rather than an edge. */
    val closed: Boolean = false,
    /** Offered in the scanner. Floor and roof are kept only to read scans that used them. */
    val offered: Boolean = true,
) {
    WALL("Wall", "wall", Colour.BLACK, onPlan = true, onElevation = false),
    BOULDER("Boulder", "rock-border", Colour.GREY, onPlan = true, onElevation = false, closed = true),
    STEP("Step", "floor-step", Colour.ORANGE, onPlan = true, onElevation = true),
    PITCH("Pitch", "pit", Colour.RED, onPlan = true, onElevation = false),
    WATER("Water", "border", Colour.BLUE, onPlan = true, onElevation = false),
    /**
     * Scans before 2 November 2026 drew the elevation with these. Now a wall line drawn with the
     * scanner in elevation goes on the elevation: the floor and the roof are the passage's walls
     * there, as Therion has them.
     */
    FLOOR("Floor", "wall", Colour.BROWN, onPlan = false, onElevation = true, offered = false),
    ROOF("Roof", "wall", Colour.PURPLE, onPlan = false, onElevation = true, offered = false),
    ;

    /**
     * The colour it is drawn in on the survey's sketches. Steps and pitches are grey there, as the
     * house style draws them, and the ticks say which: orange and red mean an overlapping
     * passage to a converter reading the XVI. The scanner's map keeps them bright, to tell apart
     * while drawing.
     */
    val sketchColour: Colour get() = if (this == STEP || this == PITCH) Colour.GREY else colour

    companion object {
        /** A line saved before kinds existed: blue was water, anything else a wall. */
        fun ofOld(colour: Colour): LineKind = if (colour == Colour.BLUE) WATER else WALL
    }
}

/**
 * What a patch of floor is covered with, as Therion's area types name them, and the symbol that
 * fills it on the drawing.
 */
enum class Sediment(val label: String, val therionArea: String, val fill: Symbol?, val colour: Colour) {
    SAND("Sand", "sand", Symbol.SAND, Colour.BROWN),
    MUD("Mud", "clay", Symbol.CLAY, Colour.BROWN),
    PEBBLES("Pebbles", "pebbles", Symbol.PEBBLES, Colour.BROWN),
    BOULDERS("Boulders", "blocks", Symbol.BLOCKS, Colour.GREY),
    DEBRIS("Debris", "debris", Symbol.DEBRIS, Colour.GREY),
    POOL("Pool", "water", null, Colour.BLUE),
}

/**
 * A patch of floor painted with the pen: every hit swept over it, in the scan's frame, and what
 * it is covered with. Its outline is worked out when it is drawn, so a better outline later
 * applies to areas already captured.
 */
class ScanArea(val sediment: Sediment, val hits: List<Coord3D>)

/** The outline of a painted area, and the points to stamp its fill at. */
object AreaOutline {

    /** How far apart the fill symbols are, in metres: a few across a typical patch. */
    const val FILL_SPACING_METRES = 0.6f

    /** No more fill symbols than this however big the area: they are a pattern, not a count. */
    const val MOST_FILL = 24

    /** How far round each painted hit the area reaches: half a sweep's spacing, about. */
    private const val BRUSH_CELLS = 2

    /** Gaps between sweeps narrower than this many cells either side are painted over. */
    private const val CLOSE_CELLS = 2

    /** How far an outline may be moved to keep it simple: it is a sediment's edge, not a wall. */
    private const val OUTLINE_TOLERANCE_METRES = 0.06f

    /**
     * The outlines of the patches [points] were painted over: each hit with a brush round it,
     * gaps between sweeps closed, holes filled, and the edge smoothed. Unlike the convex hull it
     * follows a patch round a corner, and two patches painted apart stay two. Every hit is inside.
     */
    fun outlines(points: List<Coord2D>): List<List<Coord2D>> {
        if (points.size < 3) return listOf(hull(points)).filter { it.size >= 3 }
        val cell = RockDrawer.CELL_METRES
        val brush = brushCells(points)
        val margin = (brush + CLOSE_CELLS + 2) * cell
        val minX = points.minOf { it.x } - margin
        val minY = points.minOf { it.y } - margin
        val width = ((points.maxOf { it.x } + margin - minX) / cell).toInt() + 1
        val height = ((points.maxOf { it.y } + margin - minY) / cell).toInt() + 1
        if (width.toLong() * height > MOST_CELLS) return listOf(hull(points))
        val grid = Grid(minX, minY, width, height)
        val painted = BooleanArray(grid.size)
        for (p in points) grid.index(p.x, p.y)?.let { painted[it] = true }
        val brushed = grid.dilate(painted, brush)
        val closed = grid.erode(grid.dilate(brushed, CLOSE_CELLS), CLOSE_CELLS)
        val whole = grid.fillHoles(closed, grid.size)
        return grid.outlines(whole).map { loop ->
            RockDrawer.simplify((loop + loop.first()).map { (x, y) -> Coord3D(x, y, 0f) }, OUTLINE_TOLERANCE_METRES)
                .dropLast(1)
                .map { Coord2D(it.x, it.y) }
        }.filter { it.size >= 3 }
    }

    /**
     * How far round each hit to paint, in cells: the usual brush, or wider where the hits are
     * further apart than it reaches, so a quick sweep is still one patch. Half the usual distance
     * from a hit to its nearest, on a sample of them, and never more than a metre.
     */
    private fun brushCells(points: List<Coord2D>): Int {
        val stride = maxOf(1, points.size / BRUSH_SAMPLE)
        val sample = points.filterIndexed { i, _ -> i % stride == 0 }
        val nearest = sample.map { p ->
            points.minOf { q -> if (q === p) Float.MAX_VALUE else kotlin.math.hypot(p.x - q.x, p.y - q.y) }
        }.sorted()
        val spacing = nearest[nearest.size / 2]
        val cells = kotlin.math.ceil(spacing / 2 / RockDrawer.CELL_METRES).toInt() + 1
        return cells.coerceIn(BRUSH_CELLS, MOST_BRUSH_CELLS)
    }

    private const val BRUSH_SAMPLE = 200
    private const val MOST_BRUSH_CELLS = 10

    /** A painted area bigger than this grid is outlined by its hull: 100 m by 100 m at 10 cm. */
    private const val MOST_CELLS = 1_000_000L

    /**
     * The smallest convex outline round [points], anticlockwise, without repeating the first.
     *
     * Convex is a simplification a surveyor may need to correct: a patch of sand round a corner
     * comes out with the corner filled in. It is the outline that never leaves out any of what
     * was painted, which is the error easier to see and rub out. Drawn on the scanner's map while
     * painting, where it is quick; the survey gets outlines.
     */
    fun hull(points: List<Coord2D>): List<Coord2D> {
        val sorted = points.distinctBy { it.x to it.y }.sortedWith(compareBy({ it.x }, { it.y }))
        if (sorted.size < 3) return sorted
        fun cross(o: Coord2D, a: Coord2D, b: Coord2D) = (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
        val lower = mutableListOf<Coord2D>()
        for (p in sorted) {
            while (lower.size >= 2 && cross(lower[lower.size - 2], lower.last(), p) <= 0) lower.removeAt(lower.lastIndex)
            lower.add(p)
        }
        val upper = mutableListOf<Coord2D>()
        for (p in sorted.asReversed()) {
            while (upper.size >= 2 && cross(upper[upper.size - 2], upper.last(), p) <= 0) upper.removeAt(upper.lastIndex)
            upper.add(p)
        }
        return lower.dropLast(1) + upper.dropLast(1)
    }

    /**
     * Where to stamp the fill inside [outline]: a square grid [FILL_SPACING_METRES] apart, offset
     * by half a step so a narrow strip still gets one down its middle, and thinned evenly to at
     * most [MOST_FILL].
     */
    fun fillPoints(outline: List<Coord2D>): List<Coord2D> {
        if (outline.size < 3) return outline.take(1)
        val minX = outline.minOf { it.x }
        val maxX = outline.maxOf { it.x }
        val minY = outline.minOf { it.y }
        val maxY = outline.maxOf { it.y }
        val inside = mutableListOf<Coord2D>()
        var y = minY + FILL_SPACING_METRES / 2
        while (y <= maxY) {
            var x = minX + FILL_SPACING_METRES / 2
            while (x <= maxX) {
                val point = Coord2D(x, y)
                if (contains(outline, point)) inside += point
                x += FILL_SPACING_METRES
            }
            y += FILL_SPACING_METRES
        }
        if (inside.isEmpty()) {
            return listOf(Coord2D(outline.map { it.x }.average().toFloat(), outline.map { it.y }.average().toFloat()))
        }
        if (inside.size <= MOST_FILL) return inside
        val stride = inside.size.toFloat() / MOST_FILL
        return List(MOST_FILL) { inside[floor(it * stride).toInt()] }
    }

    /** Whether [point] is inside the polygon [outline], by the even-odd rule. */
    fun contains(outline: List<Coord2D>, point: Coord2D): Boolean {
        var inside = false
        var j = outline.lastIndex
        for (i in outline.indices) {
            val a = outline[i]
            val b = outline[j]
            if ((a.y > point.y) != (b.y > point.y) &&
                point.x < (b.x - a.x) * (point.y - a.y) / (b.y - a.y) + a.x
            ) {
                inside = !inside
            }
            j = i
        }
        return inside
    }
}
