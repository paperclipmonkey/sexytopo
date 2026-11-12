package org.hwyl.sexytopo.shared.scan

import kotlinx.serialization.json.Json
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Stickers for survey stations that the scanner can recognise by sight.
 *
 * Each is a QR code with a number, printed large beside it for people. The phone's barcode
 * reader finds the code in the camera picture, the lidar says how far away its middle is, and
 * the station the sticker is on is marked there: no aiming, and a mark every time the sticker
 * comes into view. The number is the sticker's own, not a station's: a laminated set is used
 * again trip after trip, and which station each is on is kept for the session; see
 * StickerPairings.
 *
 * Micro QR codes, which Apple's barcode reader finds as readily as QR codes and which say a few
 * digits in thirteen squares across rather than twenty-one: the same reading range from a
 * sticker less than half the area, twenty to a page rather than six. ARKit's own image
 * recognition was tried first and could only find a sticker from a hand's breadth away.
 */
object StationStickers {

    /** White modules round the code, which readers need to find its edge: two, for Micro QR. */
    const val QUIET_MODULES = 2

    /**
     * The printed size of the code, quiet margin included, edge to edge: 2.7 mm squares, a
     * little bigger than the first stickers' and so read from a little further.
     */
    const val SIZE_METRES = (MicroQrCode.SIZE + 2 * QUIET_MODULES) * 0.0027f

    /** Every sticker's code begins with these digits, so any other code in view is not taken for one. */
    private const val PREFIX = "73"
    private const val NUMBER_DIGITS = 3
    const val MOST_STICKERS = 999

    /** The first stickers, QR codes saying this and the number. Still read, so none need reprinting. */
    private const val OLD_PREFIX = "SEXYTOPO "

    /** What sticker [number]'s code says. */
    fun payloadFor(number: Int): String {
        require(number in 1..MOST_STICKERS) { "stickers are numbered 1 to $MOST_STICKERS, not $number" }
        return PREFIX + number.toString().padStart(NUMBER_DIGITS, '0')
    }

    /** The sticker number a code says, or null for a code that is not a sticker. */
    fun numberIn(payload: String): Int? =
        when {
            payload.length == PREFIX.length + NUMBER_DIGITS && payload.startsWith(PREFIX) ->
                payload.drop(PREFIX.length).toIntOrNull()?.takeIf { it >= 1 }
            payload.startsWith(OLD_PREFIX) -> payload.removePrefix(OLD_PREFIX).trim().toIntOrNull()
            else -> null
        }

    /** Which modules of sticker [number]'s code are dark; see MicroQrCode. */
    fun code(number: Int): List<BooleanArray> = MicroQrCode.encode(payloadFor(number))
}

/**
 * Which station each sticker is on, this session. A sticker is paired the first time the
 * scanner sees it, with the station chosen in its picker, which follows the surveyor to the
 * nearest; Undo of that mark undoes the pairing. One sticker to a station: pairing another to
 * the same station unpairs the first. Clearing them all, at the end of a trip, frees the set to
 * be stuck on new stations next time; scans keep station names, not sticker numbers, so nothing
 * already captured changes.
 */
class StickerPairings(pairs: Map<Int, String> = emptyMap()) {

    private val pairs = pairs.toMutableMap()

    val all: Map<Int, String> get() = pairs.toMap()

    fun stationOf(sticker: Int): String? = pairs[sticker]

    fun pair(sticker: Int, station: String) {
        pairs.entries.removeAll { it.value == station }
        pairs[sticker] = station
    }

    fun unpair(sticker: Int) {
        pairs.remove(sticker)
    }

    /** A sticker on an unnamed station takes the station's name once it is worked out. */
    fun rename(from: String, to: String) {
        val sticker = pairs.entries.firstOrNull { it.value == from }?.key ?: return
        pair(sticker, to)
    }

    /** Frees stickers still on unnamed stations, whose scan is over; whether there were any. */
    fun forgetUnnamed(): Boolean = pairs.entries.removeAll { UnnamedStations.isUnnamed(it.value) }

    fun clear() = pairs.clear()

    fun toJson(): String =
        buildJsonObject { for ((sticker, station) in pairs.entries.sortedBy { it.key }) put(sticker.toString(), station) }
            .toString()

    companion object {
        /** Pairings as toJson wrote them; none, rather than a failure, for anything unreadable. */
        fun fromJson(text: String): StickerPairings =
            StickerPairings(
                runCatching {
                    Json.parseToJsonElement(text).jsonObject.mapNotNull { (key, value) ->
                        val sticker = key.toIntOrNull() ?: return@mapNotNull null
                        sticker to value.jsonPrimitive.content
                    }.toMap()
                }.getOrDefault(emptyMap()),
            )
    }
}

/**
 * Whether a sticker seen, or a mark aimed, at a place fits the station it is about to mark, by its distances to
 * the stations already marked in this scan, which must be the legs' distances between them: a
 * scan doesn't stretch. See StationAnchoring.keepingShape, which leaves such a mark out of the
 * placement afterwards; this catches it as it happens, so the sticker isn't paired wrongly.
 *
 * Found in Goat Church Cavern. A sticker seen for the first time took the station the chooser
 * showed, 12, though it was on 10; the pairing then marked 12 wherever the sticker was seen, and
 * turned every scan placed by it.
 */
object StickerCheck {

    class Misfit(val against: String, val apartMetres: Float, val legsMetres: Float)

    /**
     * How far a mark's distance to another may be from the legs' before it is asked about: a
     * metre, or a tenth of the distance, as the placement leaves one out; see
     * StationAnchoring.keepingShape. Two metres was tried first, and let through the Goat Church
     * marks taken for the next station along, which were 1.7 and 1.8 m out where the legs were
     * short.
     */
    const val MISS_METRES = StationAnchoring.SHAPE_METRES
    const val MISS_SHARE = StationAnchoring.SHAPE_SHARE

    /**
     * The worst way a mark of [station] at [at] disagrees with [marks], the marks already made in
     * the scan's frame, or null if it fits them all, or there is nothing to tell by.
     */
    fun misfit(station: String, at: Coord3D, marks: List<StationTouch>, stationPositions: Map<String, Coord3D>): Misfit? {
        val here = stationPositions[station] ?: return null
        var worst: Misfit? = null
        var worstMiss = 0f
        for (mark in marks) {
            val there = stationPositions[mark.stationName] ?: continue
            val apart = StationAnchoring.distance(at, mark.inScan)
            val legs = StationAnchoring.distance(here, there)
            val miss = kotlin.math.abs(apart - legs)
            if (miss > maxOf(MISS_METRES, MISS_SHARE * legs) && miss > worstMiss) {
                worst = Misfit(mark.stationName, apart, legs)
                worstMiss = miss
            }
        }
        return worst
    }

    /**
     * The stations a mark at [at] fits, best first and at most [most]: those of [stations] whose
     * distances to [marks] match the legs', leaving out any already marked. Empty when there is
     * nothing to tell by.
     */
    fun fits(
        at: Coord3D,
        marks: List<StationTouch>,
        stationPositions: Map<String, Coord3D>,
        stations: List<String>,
        most: Int = 3,
    ): List<String> {
        val known = marks.filter { it.stationName in stationPositions }
        if (known.isEmpty()) return emptyList()
        val marked = marks.map { it.stationName }.toSet()
        return stations
            .filter { it in stationPositions && it !in marked && misfit(it, at, known, stationPositions) == null }
            .sortedBy { candidate ->
                val here = stationPositions.getValue(candidate)
                known.sumOf { mark ->
                    kotlin.math.abs(
                        StationAnchoring.distance(at, mark.inScan) - StationAnchoring.distance(here, stationPositions.getValue(mark.stationName)),
                    ).toDouble()
                }
            }
            .take(most)
    }
}
