package org.hwyl.sexytopo.shared.scan

import kotlin.math.floor

/**
 * Where the lidar has seen rock, on the plan, while the scan is going on: for the scanner's map,
 * so the surveyor can see a passage fill in as they sweep it and a hole where they haven't
 * looked, rather than finding the gap behind a boulder on the drawing back at the surface.
 *
 * The plan is cut into square cells, [cellMetres] on a side, and a cell is seen once any box of
 * rock above or below it has been. The edge of what has been seen, a seen cell with an unseen one
 * beside it, is a wall or a gap not yet looked at; telling the two apart takes the rock drawing,
 * see RockDrawer.
 *
 * Fed only boxes seen for the first time, see SurfaceTiles.add, so a phone held on one wall adds
 * nothing frame after frame. Cells are found by an open-addressed table of Ints, as SurfaceTile's
 * boxes are, since on Kotlin/Native a map would allocate for every lookup.
 */
class SeenFootprint(
    val cellMetres: Float = DEFAULT_CELL_METRES,
    /**
     * Boxes of rock in a cell that make it wall: three layers' worth. Floor and roof seen over a
     * cell give two, a wall standing in it many more, stacked up its height.
     */
    val wallBoxes: Int = DEFAULT_WALL_BOXES,
) {

    init {
        require(cellMetres > 0) { "a cell of no size holds nothing" }
    }

    private var keys = IntArray(INITIAL_CAPACITY) { EMPTY }
    private var counts = IntArray(INITIAL_CAPACITY)

    /** Cells seen. */
    var size: Int = 0
        private set

    /** Goes up by one whenever a cell is seen for the first time: what the drawing is cached by. */
    var version: Int = 0
        private set

    private var cachedAt = -1
    private var cached: Shape = Shape(emptyList(), emptyList(), emptyList())

    /**
     * Notes a box of rock seen at [east], [north], each box once, see SurfaceTiles.add. Returns
     * whether its cell is new.
     */
    fun add(east: Float, north: Float): Boolean {
        val x = floor(east / cellMetres).toInt()
        val y = floor(north / cellMetres).toInt()
        if (x !in RANGE || y !in RANGE) return false
        val key = pack(x, y)
        var at = find(key)
        if (keys[at] == key) {
            // Drawn differently once it is wall, so that is a change too.
            if (++counts[at] == wallBoxes) version++
            return false
        }
        if ((size + 1) * 4 > keys.size * 3) {
            grow()
            at = find(key)
        }
        keys[at] = key
        counts[at] = 1
        size++
        version++
        return true
    }

    /** Whether cell [x], [y] has a wall in it. */
    fun isWall(x: Int, y: Int): Boolean {
        if (x !in RANGE || y !in RANGE) return false
        val key = pack(x, y)
        val at = find(key)
        return keys[at] == key && counts[at] >= wallBoxes
    }

    /**
     * Whether a cell at the edge of what has been seen is wall: it, or a cell touching it. A wall
     * crossing the grid at a slant clips some cells by a corner, too little to count on its own.
     */
    private fun walledNear(x: Int, y: Int): Boolean {
        for (dx in -1..1) for (dy in -1..1) if (isWall(x + dx, y + dy)) return true
        return false
    }

    fun isSeen(x: Int, y: Int): Boolean {
        if (x !in RANGE || y !in RANGE) return false
        val key = pack(x, y)
        return keys[find(key)] == key
    }

    /**
     * What has been seen, as runs of cells along each row of the grid, east to west: few enough
     * to draw a few times a second even on a long scan. Worked out again only when a cell has
     * been added since.
     */
    fun shape(): Shape {
        if (cachedAt == version) return cached
        val cells = ArrayList<Long>(size)
        for (key in keys) if (key != EMPTY) cells += (unpackY(key).toLong() shl 32) + (unpackX(key) + X_OFFSET)
        cells.sort()
        val seen = mutableListOf<Run>()
        val walls = mutableListOf<Run>()
        val open = mutableListOf<Run>()
        var i = 0
        while (i < cells.size) {
            val y = (cells[i] shr 32).toInt()
            val from = cells[i].toInt() - X_OFFSET
            var to = from
            // What the run so far is at its end, and where that began: inside, wall or open.
            var kind = INSIDE
            var kindFrom = from
            fun end(at: Int) {
                when (kind) {
                    WALL -> walls += Run(y, kindFrom, at)
                    OPEN -> open += Run(y, kindFrom, at)
                }
            }
            while (true) {
                val x = cells[i].toInt() - X_OFFSET
                val edge = !isSeen(x - 1, y) || !isSeen(x + 1, y) || !isSeen(x, y - 1) || !isSeen(x, y + 1)
                val now = if (!edge) INSIDE else if (walledNear(x, y)) WALL else OPEN
                if (now != kind) {
                    end(x - 1)
                    kind = now
                    kindFrom = x
                }
                to = x
                i++
                if (i >= cells.size || (cells[i] shr 32).toInt() != y || cells[i].toInt() - X_OFFSET != x + 1) break
            }
            end(to)
            seen += Run(y, from, to)
        }
        cached = Shape(seen, walls, open)
        cachedAt = version
        return cached
    }

    /** Cells [fromX] to [toX], both included, of row [y]. */
    data class Run(val y: Int, val fromX: Int, val toX: Int)

    /**
     * Every seen cell; and at the edge of what has been seen, the cells with a wall, and those
     * without, where the passage was seen to go on but its side was not: where to point the phone.
     */
    class Shape(val seen: List<Run>, val walls: List<Run>, val open: List<Run>) {
        val edges: List<Run> get() = walls + open
    }

    private fun find(key: Int): Int {
        val mask = keys.size - 1
        var at = mix(key) and mask
        while (keys[at] != EMPTY && keys[at] != key) at = (at + 1) and mask
        return at
    }

    private fun grow() {
        val oldKeys = keys
        val oldCounts = counts
        keys = IntArray(oldKeys.size * 2) { EMPTY }
        counts = IntArray(keys.size)
        for ((i, key) in oldKeys.withIndex()) {
            if (key == EMPTY) continue
            val at = find(key)
            keys[at] = key
            counts[at] = oldCounts[i]
        }
    }

    companion object {
        /** A fifth of a metre: a crawl's width is a few cells, a chamber's a few hundred. */
        const val DEFAULT_CELL_METRES = 0.2f

        /** At 20 cm cells and 5 cm boxes, a layer is sixteen boxes; see wallBoxes. */
        const val DEFAULT_WALL_BOXES = 48

        private const val INSIDE = 0
        private const val WALL = 1
        private const val OPEN = 2

        private const val INITIAL_CAPACITY = 1024

        /** Added to x when sorting, so a row sorts west to east across the origin. */
        private const val X_OFFSET = 1 shl 16

        /** Cells either side of the scan's start, at 20 cm about six and a half kilometres. */
        private val RANGE = -32767..32767

        /** Not a key any cell packs to: both halves would be -32768, outside RANGE. */
        private const val EMPTY = Int.MIN_VALUE

        private fun pack(x: Int, y: Int): Int = (x shl 16) or (y and 0xffff)

        private fun unpackX(key: Int): Int = key shr 16

        private fun unpackY(key: Int): Int = (key shl 16) shr 16

        private fun mix(key: Int): Int {
            var h = key * -0x61c88647
            h = h xor (h ushr 15)
            return h
        }
    }
}
