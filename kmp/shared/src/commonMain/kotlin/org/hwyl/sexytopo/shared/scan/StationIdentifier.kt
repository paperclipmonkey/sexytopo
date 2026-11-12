package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Stations marked without saying which they are: a dab of tippex or a sticker the surveyor only
 * says is a station. They get a name of their own until the phone works out the real one, and
 * until then they behave as a station not shot yet does: kept, and placing nothing.
 */
object UnnamedStations {

    private const val MARK = "?"

    /** Letter [index] of the marks of the scanning session [session], unique beyond the session. */
    fun name(session: Int, index: Int): String = "$MARK${letter(index)}-$session"

    fun isUnnamed(station: String): Boolean = station.startsWith(MARK)

    /** What to call an unnamed station on screen, "A?" for one, and any other by its own name. */
    fun shown(station: String): String =
        if (isUnnamed(station)) station.drop(MARK.length).substringBefore('-') + MARK else station

    private fun letter(index: Int): String =
        if (index < 26) ('A' + index).toString() else ('A' + index % 26).toString() + index / 26
}

/**
 * Which stations a set of unnamed marks are, from their shape alone. Marks in one stretch of
 * tracking have the right shape and height, since gravity fixes which way is up, and are wrong
 * only in where they are and which way they point; so each way of giving the marks station names
 * is tried, the marks turned about the vertical and moved to fit those stations best, and scored
 * by how far they are left from them. No order, no names and no compass come into it.
 *
 * On the marks of a real survey in Swildon's Hole two marks were not enough, a short leg looking
 * like many others, and three were. So it says nothing with fewer than three, and it says it is
 * sure only when one answer fits well and clearly better than the next. An answer given wrongly
 * would move the drawing, where one not given only costs the surveyor a tap.
 */
object StationIdentifier {

    /** Marks of different stations, named or not, needed before an answer is believed. */
    const val MARKS_NEEDED = 3

    /** One way of naming the marks, and how far on average they are left from those stations. */
    class Answer(val names: Map<String, String>, val fitMetres: Float)

    sealed class Verdict {
        /** Too few marks to say. */
        data object TooFew : Verdict()

        /** No stations fit: most likely a station whose leg has not been shot yet. */
        data object NoFit : Verdict()

        class Sure(val answer: Answer) : Verdict()

        /** Several fit, or nearly fit: for the surveyor to choose from, best first. */
        class Unsure(val answers: List<Answer>) : Verdict()
    }

    /**
     * What [unnamed] are, each mark a different station, given [named] marks whose stations are
     * known, among [stations] (survey frame). With [near], stations within NEAR_METRES of it are
     * looked at first, as the surveyor is most likely there, and the whole survey only if none
     * of those fit: fewer stations give fewer answers that fit by chance.
     */
    fun identify(
        named: List<StationTouch>,
        unnamed: List<StationTouch>,
        stations: Map<String, Coord3D>,
        near: Coord3D? = null,
        marksNeeded: Int = MARKS_NEEDED,
    ): Verdict {
        if (unnamed.isEmpty()) return Verdict.TooFew
        val known = named.filter { it.stationName in stations }
        if (known.size + unnamed.size < marksNeeded) return Verdict.TooFew
        if (near != null) {
            val close = stations.filterValues { hypot(it.x - near.x, it.y - near.y) <= NEAR_METRES }
            val verdict = weigh(known, unnamed, close + known.associate { it.stationName to stations.getValue(it.stationName) })
            if (verdict != Verdict.NoFit) return verdict
        }
        return weigh(known, unnamed, stations)
    }

    private fun weigh(known: List<StationTouch>, unnamed: List<StationTouch>, stations: Map<String, Coord3D>): Verdict {
        val answers = candidates(known, unnamed, stations).sortedBy { it.fitMetres }
        val best = answers.firstOrNull() ?: return Verdict.NoFit
        if (best.fitMetres > ASK_FIT_METRES) return Verdict.NoFit
        val next = answers.getOrNull(1)
        if (best.fitMetres <= SURE_FIT_METRES && (next == null || next.fitMetres - best.fitMetres >= SURE_MARGIN_METRES)) {
            return Verdict.Sure(best)
        }
        return Verdict.Unsure(answers.take(MOST_ANSWERS))
    }

    /**
     * Every naming whose marks could fit. Station by station, dropping a name as soon as the
     * distance or height to a mark already named is wrong, so a survey of a thousand stations
     * costs thousands of tries rather than a thousand million.
     */
    private fun candidates(known: List<StationTouch>, unnamed: List<StationTouch>, stations: Map<String, Coord3D>): List<Answer> {
        val marks = known.map { it.inScan } + unnamed.map { it.inScan }
        val chosen = known.map { stations.getValue(it.stationName) }.toMutableList()
        val taken = known.map { it.stationName }.toMutableSet()
        val names = mutableListOf<String>()
        val answers = mutableListOf<Answer>()
        val list = stations.entries.toList()

        fun fits(index: Int, at: Coord3D): Boolean {
            for (other in 0 until index) {
                val m = marks[index]
                val n = marks[other]
                val s = chosen[other]
                if (abs((m.z - n.z) - (at.z - s.z)) > PAIR_TOLERANCE_METRES) return false
                if (abs(hypot(m.x - n.x, m.y - n.y) - hypot(at.x - s.x, at.y - s.y)) > PAIR_TOLERANCE_METRES) return false
            }
            return true
        }

        fun search(index: Int) {
            if (index == marks.size) {
                val fit = fitOf(marks, chosen)
                answers += Answer(unnamed.indices.associate { unnamed[it].stationName to names[it] }, fit)
                return
            }
            for ((name, at) in list) {
                if (name in taken || !fits(index, at)) continue
                taken += name
                names += name
                chosen += at
                search(index + 1)
                chosen.removeAt(chosen.lastIndex)
                names.removeAt(names.lastIndex)
                taken -= name
            }
        }
        search(known.size)
        return answers
    }

    /**
     * How far [marks] are from [stations] on average, once turned about the vertical and moved to
     * fit them as well as they can: the real shape, so a mirror image of the stations, which has
     * all the right distances, does not fit.
     */
    internal fun fitOf(marks: List<Coord3D>, stations: List<Coord3D>): Float {
        val mx = marks.map { it.x.toDouble() }.average()
        val my = marks.map { it.y.toDouble() }.average()
        val mz = marks.map { it.z.toDouble() }.average()
        val sx = stations.map { it.x.toDouble() }.average()
        val sy = stations.map { it.y.toDouble() }.average()
        val sz = stations.map { it.z.toDouble() }.average()
        var dot = 0.0
        var cross = 0.0
        for (i in marks.indices) {
            val ax = marks[i].x - mx
            val ay = marks[i].y - my
            val bx = stations[i].x - sx
            val by = stations[i].y - sy
            dot += ax * bx + ay * by
            cross += ax * by - ay * bx
        }
        val turn = atan2(cross, dot)
        val c = cos(turn)
        val s = sin(turn)
        var sum = 0.0
        for (i in marks.indices) {
            val ax = marks[i].x - mx
            val ay = marks[i].y - my
            val dx = ax * c - ay * s - (stations[i].x - sx)
            val dy = ax * s + ay * c - (stations[i].y - sy)
            val dz = (marks[i].z - mz) - (stations[i].z - sz)
            sum += dx * dx + dy * dy + dz * dz
        }
        return sqrt(sum / marks.size).toFloat()
    }

    /** An answer left further out than this is no answer. */
    private const val ASK_FIT_METRES = 0.6f

    /** Good enough to be sure of, if nothing else comes close. */
    private const val SURE_FIT_METRES = 0.35f
    private const val SURE_MARGIN_METRES = 0.1f

    /** Between one mark and another, further wrong than this and the naming is dropped. */
    private const val PAIR_TOLERANCE_METRES = 1.0f
    private const val NEAR_METRES = 40f
    private const val MOST_ANSWERS = 3
}
