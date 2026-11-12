package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Puts a step or pitch line the surveyor swept roughly along a ledge onto the ledge's actual
 * edge, in the rock round it.
 *
 * Finding every ledge in the rock unaided draws too much and misses too much: whether an edge is
 * worth drawing is the surveyor's call. Once they have said there is one about here, finding it
 * is easy. Every 10 cm along the swept line, the floor is profiled across it, and the edge is
 * where the floor drops away most steeply nearby: its top, the lip, where a surveyor draws the
 * line. The line follows the lips found, and keeps to the sweep where none is.
 *
 * The measured drop says what Therion line it is, by the house style: under 20 cm a border, up
 * to 2 m a floor step, deeper a pit. And the line is run with its low side on its left, which is
 * where Therion draws the ticks, so it does not matter which way it was swept.
 */
object LipSnap {

    class Snapped(val line: List<Coord3D>, val dropMetres: Float) {
        /** Therion's line for a drop this deep. */
        val therion: String
            get() = when {
                dropMetres < RockDrawer.BORDER_METRES -> "border"
                dropMetres < RockDrawer.PITCH_METRES -> LineKind.STEP.therion
                else -> LineKind.PITCH.therion
            }
    }

    /** How far apart the profiles are along the line. */
    private const val SAMPLE_METRES = 0.1f

    /** How far either side of the sweep the edge is looked for. */
    const val REACH_METRES = 0.8f

    /** The width of each strip of a profile, and how far along the line a profile takes in. */
    private const val STRIP_METRES = 0.05f
    private const val SLAB_METRES = 0.1f

    /** How wide a stretch of floor each side of an edge is averaged over to say how far it drops. */
    private const val SIDE_STRIPS = 6

    /** A drop less than this is not an edge to snap to. */
    private const val LEAST_DROP_METRES = 0.15f

    /** Within this of the higher floor's level, the floor is still the top: the lip is its last strip. */
    private const val TOP_METRES = 0.1f

    /** Points a strip needs before its floor is believed. */
    private const val STRIP_POINTS = 2

    /** At least this share of the line's profiles must find the edge, or the sweep is kept as it was. */
    private const val LEAST_FOUND = 0.3f

    /** Profiles either side whose offsets are taken a median of, to keep the line steady. */
    private const val STEADY = 2

    /**
     * [traced] snapped to the edge in [rock] it was swept along, both placed in the survey with z
     * up; null where no edge was found along enough of it to trust.
     */
    fun snap(traced: List<Coord3D>, rock: PointGrid): Snapped? {
        val samples = resample(traced)
        if (samples.size < 3) return null
        class Found(val offset: Float, val lowOnLeft: Boolean, val drop: Float, val top: Float)
        val found = samples.indices.map { i ->
            val before = samples[maxOf(0, i - 3)]
            val after = samples[minOf(samples.lastIndex, i + 3)]
            val length = hypot(after.x - before.x, after.y - before.y)
            if (length == 0f) return@map null
            val ux = (after.x - before.x) / length
            val uy = (after.y - before.y) / length
            edge(samples[i], ux, uy, rock)?.let { (offset, drop, top) -> Found(offset, drop > 0, abs(drop), top) }
        }
        val all = found.filterNotNull()
        if (all.size < LEAST_FOUND * samples.size) return null
        // One side is low along the whole of an edge: profiles that say the other have found
        // something else, the far side of a boulder or the canyon's other wall.
        val lowOnLeft = all.count { it.lowOnLeft } * 2 >= all.size
        val agreed = found.map { f -> f?.takeIf { it.lowOnLeft == lowOnLeft } }
        if (agreed.count { it != null } < LEAST_FOUND * samples.size) return null

        val offsets = fillGaps(agreed.map { it?.offset })
        val tops = fillGaps(agreed.map { it?.top })
        val steady = offsets.indices.map { i ->
            offsets.subList(maxOf(0, i - STEADY), minOf(offsets.size, i + STEADY + 1)).sorted().let { it[it.size / 2] }
        }
        val line = samples.indices.map { i ->
            val before = samples[maxOf(0, i - 3)]
            val after = samples[minOf(samples.lastIndex, i + 3)]
            val length = hypot(after.x - before.x, after.y - before.y).coerceAtLeast(1e-6f)
            // Left of the way the sweep went, in plan with x east and y north.
            val lx = -(after.y - before.y) / length
            val ly = (after.x - before.x) / length
            Coord3D(samples[i].x + lx * steady[i], samples[i].y + ly * steady[i], tops[i])
        }
        val drop = agreed.filterNotNull().map { it.drop }.sorted().let { it[it.size / 2] }
        // Left dense: the sketch simplifies it, and breaks a line at a long gap between points.
        return Snapped(if (lowOnLeft) line else line.asReversed(), drop)
    }

    /**
     * The edge across the line at [at], going [ux], [uy]: how far to its left the lip is (negative
     * to the right), how far the floor drops past it, positive if it drops to the left, and the
     * lip's height. Null where the floor drops nowhere near enough to be an edge.
     */
    private fun edge(at: Coord3D, ux: Float, uy: Float, rock: PointGrid): Triple<Float, Float, Float>? {
        val lx = -uy
        val ly = ux
        val bins = (REACH_METRES / STRIP_METRES).toInt()
        val strips = List(2 * bins + 1) { mutableListOf<Float>() }
        rock.forEachNear(at.x, at.y, REACH_METRES + STRIP_METRES) { p ->
            val dx = p.x - at.x
            val dy = p.y - at.y
            if (abs(dx * ux + dy * uy) > SLAB_METRES) return@forEachNear
            val across = dx * lx + dy * ly
            val bin = kotlin.math.round(across / STRIP_METRES).toInt() + bins
            if (bin in strips.indices) strips[bin].add(p.z)
        }
        // The floor in each strip: the second lowest point, so one stray below does not count.
        val floor = strips.map { z -> if (z.size < STRIP_POINTS) null else z.sorted()[1] }

        var best: Pair<Int, Float>? = null
        for (k in 1 until floor.size) {
            val left = (k until minOf(floor.size, k + SIDE_STRIPS)).mapNotNull { floor[it] }
            val right = (maxOf(0, k - SIDE_STRIPS) until k).mapNotNull { floor[it] }
            if (left.isEmpty() || right.isEmpty()) continue
            val drop = right.average().toFloat() - left.average().toFloat()
            if (abs(drop) >= LEAST_DROP_METRES && abs(drop) > abs(best?.second ?: 0f)) best = k to drop
        }
        val (k, drop) = best ?: return null
        // Walk from the high side towards the edge: the lip is the last strip still at the top.
        val highSide = if (drop > 0) (k - 1 downTo maxOf(0, k - SIDE_STRIPS)) else (k until minOf(floor.size, k + SIDE_STRIPS))
        val top = highSide.mapNotNull { floor[it] }.sorted().let { if (it.isEmpty()) return null else it[it.size / 2] }
        val towardsEdge = if (drop > 0) (maxOf(0, k - SIDE_STRIPS)..k + SIDE_STRIPS - 1) else (minOf(floor.lastIndex, k + SIDE_STRIPS - 1) downTo k - SIDE_STRIPS)
        var lip = if (drop > 0) k - 1 else k
        for (j in towardsEdge) {
            if (j !in floor.indices) continue
            val z = floor[j] ?: continue
            if (z >= top - TOP_METRES) lip = j else break
        }
        // The lip's edge on the low side of its strip.
        val offset = (lip - bins) * STRIP_METRES + if (drop > 0) STRIP_METRES / 2 else -STRIP_METRES / 2
        return Triple(offset, drop, top)
    }

    /** [line] at points SAMPLE_METRES apart along it in plan. */
    private fun resample(line: List<Coord3D>): List<Coord3D> {
        if (line.size < 2) return line
        val out = mutableListOf(line.first())
        var carried = 0f
        for ((a, b) in line.zipWithNext()) {
            val length = hypot(b.x - a.x, b.y - a.y)
            var at = SAMPLE_METRES - carried
            while (at <= length) {
                val t = at / length
                out.add(Coord3D(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t))
                at += SAMPLE_METRES
            }
            carried = length - (at - SAMPLE_METRES)
        }
        return out
    }

    /** Missing values filled from the nearest found either side, evenly between. */
    private fun fillGaps(values: List<Float?>): List<Float> {
        val known = values.indices.filter { values[it] != null }
        return values.indices.map { i ->
            values[i] ?: run {
                val before = known.lastOrNull { it < i }
                val after = known.firstOrNull { it > i }
                when {
                    before == null -> values[after!!]!!
                    after == null -> values[before]!!
                    else -> values[before]!! + (values[after]!! - values[before]!!) * (i - before).toFloat() / (after - before)
                }
            }
        }
    }
}
