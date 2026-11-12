package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.scan.StationIdentifier.Verdict
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Against the real thing: the 19 stations of a survey in Swildon's Hole, and the marks made in it
 * underground, in the frames they were made in. Which station each mark really was is only known
 * as the surveyor named it at the time, by memory of the survey, not by a sticker.
 */
class StationIdentifierTest {

    private fun c(x: Float, y: Float, z: Float) = Coord3D(x, y, z)

    private val swildons = mapOf(
        "1" to c(0.000f, 0.000f, 0.000f),
        "2" to c(-1.432f, 3.103f, -1.408f),
        "3" to c(-4.471f, 3.408f, -2.305f),
        "4" to c(-7.181f, 4.310f, -3.738f),
        "5" to c(-12.646f, 4.654f, -5.242f),
        "6" to c(-16.551f, 5.351f, -6.567f),
        "7" to c(-18.273f, 4.725f, -7.639f),
        "8" to c(-21.370f, 4.700f, -9.094f),
        "9" to c(-23.747f, 4.566f, -10.329f),
        "10" to c(-25.990f, 5.725f, -9.978f),
        "11" to c(-27.276f, 7.049f, -10.432f),
        "12" to c(-29.391f, 7.399f, -8.381f),
        "13" to c(-30.724f, 8.671f, -9.273f),
        "14" to c(-33.859f, 10.616f, -10.504f),
        "15" to c(-34.066f, 11.657f, -10.004f),
        "16" to c(-36.979f, 9.563f, -10.569f),
        "17" to c(-38.983f, 10.110f, -11.013f),
        "18" to c(-44.195f, 9.986f, -12.982f),
        "19" to c(-43.870f, 7.744f, -13.728f),
    )

    // Each is a scan's marks, in that scan's frame, with the station the surveyor gave them.
    private val threeMarkPieces = listOf(
        mapOf("1" to c(0.682f, -0.080f, 0.110f), "2" to c(-0.619f, 3.256f, -1.381f), "3" to c(-3.889f, 3.578f, -2.309f)),
        mapOf("2" to c(-0.619f, 3.256f, -1.381f), "3" to c(-3.889f, 3.578f, -2.309f), "5" to c(-12.149f, 4.868f, -5.187f)),
        mapOf("5" to c(0.161f, -0.552f, -0.029f), "6" to c(-3.563f, 0.307f, -1.272f), "7" to c(-5.225f, -0.697f, -2.287f)),
        mapOf("8" to c(-0.465f, 0.088f, 0.357f), "9" to c(-2.784f, -0.143f, -1.086f), "11" to c(-6.447f, 2.676f, -1.143f)),
        mapOf("9" to c(-2.784f, -0.143f, -1.086f), "11" to c(-6.447f, 2.676f, -1.143f), "13" to c(-10.039f, 4.576f, 0.007f)),
        mapOf("11" to c(-6.447f, 2.676f, -1.143f), "13" to c(-10.039f, 4.576f, 0.007f), "17" to c(-18.695f, 6.240f, -1.759f)),
        mapOf("13" to c(-10.039f, 4.576f, 0.007f), "17" to c(-18.695f, 6.240f, -1.759f), "19" to c(-23.651f, 3.886f, -4.688f)),
    )

    private fun unnamed(marks: Map<String, Coord3D>, order: List<String> = marks.keys.toList()) =
        order.withIndex().map { (i, station) -> StationTouch(UnnamedStations.name(1, i), marks.getValue(station)) }

    private fun truth(order: List<String>) =
        order.withIndex().associate { (i, station) -> UnnamedStations.name(1, i) to station }

    private fun answerOf(verdict: Verdict) =
        when (verdict) {
            is Verdict.Sure -> verdict.answer.names
            is Verdict.Unsure -> verdict.answers.first().names
            else -> null
        }

    @Test
    fun everyThreeMarkPieceOfTheRealSurveyGetsTheRightStationsFirst() {
        for (marks in threeMarkPieces) {
            val order = marks.keys.toList()
            val verdict = StationIdentifier.identify(emptyList(), unnamed(marks), swildons)
            assertEquals(truth(order), answerOf(verdict), "marks of ${order.joinToString()}")
        }
    }

    @Test
    fun noRealPieceIsConfidentlyWrong() {
        for (marks in threeMarkPieces) {
            val verdict = StationIdentifier.identify(emptyList(), unnamed(marks), swildons)
            if (verdict is Verdict.Sure) assertEquals(truth(marks.keys.toList()), verdict.answer.names)
        }
    }

    @Test
    fun theOrderTheMarksWereMadeInMakesNoDifference() {
        for (marks in threeMarkPieces) {
            val order = marks.keys.toList()
            for (shuffled in listOf(order, order.reversed(), listOf(order[1], order[2], order[0]))) {
                val verdict = StationIdentifier.identify(emptyList(), unnamed(marks, shuffled), swildons)
                assertEquals(truth(shuffled), answerOf(verdict))
            }
        }
    }

    @Test
    fun twoMarksAreNeverEnough() {
        val marks = threeMarkPieces.first().entries.take(2).associate { it.key to it.value }
        assertEquals(Verdict.TooFew, StationIdentifier.identify(emptyList(), unnamed(marks), swildons))
    }

    @Test
    fun twoMarksCanBeWeighedWhenTheSurveyorAsksThough() {
        val marks = threeMarkPieces.first().entries.take(2).associate { it.key to it.value }
        val verdict = StationIdentifier.identify(emptyList(), unnamed(marks), swildons, marksNeeded = 2)
        assertTrue(verdict is Verdict.Sure || verdict is Verdict.Unsure)
    }

    @Test
    fun oneNewMarkAmongNamedOnesIsTheStationItSitsOn() {
        val marks = threeMarkPieces[6]
        val named = listOf(StationTouch("13", marks.getValue("13")), StationTouch("17", marks.getValue("17")))
        val verdict = StationIdentifier.identify(named, listOf(StationTouch("?C-1", marks.getValue("19"))), swildons)
        assertEquals(mapOf("?C-1" to "19"), assertIs<Verdict.Sure>(verdict).answer.names)
    }

    /** A sticker already paired with its station, and two dabs of tippex marked as just stations. */
    @Test
    fun aKnownStickerAndUnnamedTippexWorkTogether() {
        for (marks in threeMarkPieces) {
            val (sticker, first, second) = marks.keys.toList()
            val named = listOf(StationTouch(sticker, marks.getValue(sticker)))
            val tippex = listOf(StationTouch("?B-1", marks.getValue(first)), StationTouch("?C-1", marks.getValue(second)))
            val verdict = StationIdentifier.identify(named, tippex, swildons)
            assertEquals(mapOf("?B-1" to first, "?C-1" to second), assertIs<Verdict.Sure>(verdict).answer.names)
        }
    }

    @Test
    fun aMarkOnAStationNotYetShotFitsNothing() {
        val known = swildons.filterKeys { it != "19" }
        val marks = threeMarkPieces[6]
        val named = listOf(StationTouch("13", marks.getValue("13")), StationTouch("17", marks.getValue("17")))
        val verdict = StationIdentifier.identify(named, listOf(StationTouch("?C-1", marks.getValue("19"))), known)
        assertEquals(Verdict.NoFit, verdict)
    }

    @Test
    fun aStationAlreadyMarkedIsNotOfferedAgain() {
        val marks = threeMarkPieces[0]
        val named = listOf(StationTouch("1", marks.getValue("1")), StationTouch("2", marks.getValue("2")))
        val verdict = StationIdentifier.identify(named, listOf(StationTouch("?C-1", marks.getValue("3"))), swildons)
        assertFalse(answerOf(verdict)!!.values.any { it == "1" || it == "2" })
    }

    @Test
    fun theMirrorImageOfTheStationsDoesNotFit() {
        val stations = listOf(c(0f, 0f, 0f), c(4f, 0f, 0f), c(4f, 3f, 0f))
        val mirrored = stations.map { c(it.x, -it.y, it.z) }
        assertTrue(StationIdentifier.fitOf(stations, stations) < 0.001f)
        assertTrue(StationIdentifier.fitOf(mirrored, stations) > 1f)
    }

    @Test
    fun aMarkTurnedAndMovedStillFits() {
        val stations = listOf(swildons.getValue("5"), swildons.getValue("6"), swildons.getValue("7"))
        val moved = stations.map { c(it.x * cos(1f) - it.y * sin(1f) + 9f, it.x * sin(1f) + it.y * cos(1f) - 3f, it.z + 2f) }
        assertTrue(StationIdentifier.fitOf(moved, stations) < 0.001f)
    }

    /** Marks of three stations in a row, 10 cm out each way, in a frame turned any way at all. */
    @Test
    fun withTenCentimetresOfErrorItIsRarelySureAndWrong() {
        val random = Random(1)
        val names = swildons.keys.toList()
        var right = 0
        var wrong = 0
        val rounds = 200
        repeat(rounds) {
            val start = random.nextInt(names.size - 3)
            val true3 = names.subList(start, start + 3)
            val turn = random.nextFloat() * 6.28f
            val marks = true3.associateWith {
                val p = swildons.getValue(it)
                fun noise() = (random.nextFloat() - 0.5f) * 0.2f * 1.7f
                c(p.x * cos(turn) - p.y * sin(turn) + noise(), p.x * sin(turn) + p.y * cos(turn) + noise(), p.z + noise())
            }
            val verdict = StationIdentifier.identify(emptyList(), unnamed(marks), swildons)
            if (verdict is Verdict.Sure) {
                if (verdict.answer.names == truth(true3)) right++ else wrong++
            }
        }
        assertTrue(wrong <= rounds / 100, "sure and wrong $wrong times of $rounds")
        assertTrue(right >= rounds * 8 / 10, "sure and right only $right times of $rounds")
    }

    /** A long survey: thousands of tries at most, not a thousand million. */
    @Test
    fun aKilometreOfSurveyIsQuick() {
        val random = Random(2)
        val long = mutableMapOf<String, Coord3D>()
        var x = 0f
        var y = 0f
        var z = 0f
        var bearing = 0f
        for (i in 1..400) {
            bearing += (random.nextFloat() - 0.5f) * 1.5f
            val length = 1.2f + random.nextFloat() * 4f
            x += length * cos(bearing)
            y += length * sin(bearing)
            z += (random.nextFloat() - 0.5f) * 2f
            long["$i"] = c(x, y, z)
        }
        val marks = listOf("300", "301", "302").associateWith { long.getValue(it) }
        val verdict = StationIdentifier.identify(emptyList(), unnamed(marks), long, near = long["298"])
        assertEquals(truth(listOf("300", "301", "302")), answerOf(verdict))
    }

    /** How often it answers by itself on the real marks, rather than asking. */
    @Test
    fun mostRealPiecesNeedNoQuestion() {
        val sure = threeMarkPieces.count { StationIdentifier.identify(emptyList(), unnamed(it), swildons) is Verdict.Sure }
        assertEquals(threeMarkPieces.size, sure)
    }

    /** The stations the marks are really on not in the survey yet: better no answer than a wrong one. */
    @Test
    fun marksAheadOfTheSurveyAreNotTakenForOtherStations() {
        for (marks in threeMarkPieces) {
            val known = swildons.filterKeys { it !in marks }
            assertFalse(StationIdentifier.identify(emptyList(), unnamed(marks), known) is Verdict.Sure, "marks of ${marks.keys}")
        }
    }

    @Test
    fun anUnnamedStationKnowsItIsOne() {
        val name = UnnamedStations.name(4821, 2)
        assertTrue(UnnamedStations.isUnnamed(name))
        assertEquals("C?", UnnamedStations.shown(name))
        assertEquals("12", UnnamedStations.shown("12"))
        assertFalse(UnnamedStations.isUnnamed("12"))
        assertTrue(UnnamedStations.name(1, 0) != UnnamedStations.name(2, 0), "another session's A is another mark")
    }
}
