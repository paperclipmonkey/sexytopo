package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.survey.Station
import org.hwyl.sexytopo.shared.model.survey.Survey

/**
 * Keeping wall scans' marks and sticker pairings with the stations they were made on when the
 * survey's stations are deleted or renamed.
 *
 * Marks and pairings name their station, and a name is only a name: a station deleted and shot
 * again gets the same one back, since a new station takes the first number not in use. Found in
 * Goat Church Cavern: stations 8 to 10 were deleted and shot again, and the marks of 9 and 10
 * made before, and a sticker paired with 9, went on to mean the new 9 and 10, which were metres
 * from the old ones. The scans placed by them drew the passage twice, side by side, as a loop
 * that isn't there.
 *
 * So the survey's stations are compared, by the Station itself rather than its name, with how
 * they were: a station gone is deleted, and its marks are set aside under a name no station can
 * have, to be named again by hand in review if they were right; a station whose name changed is
 * renamed, and its marks follow it.
 */
class StationChanges(val deleted: Set<String>, val renamed: Map<String, String>) {

    val isEmpty: Boolean get() = deleted.isEmpty() && renamed.isEmpty()

    /**
     * Applies the changes to [records]' marks, through each one's review so the scan as captured
     * is untouched. Returns the records changed, to be drawn again and saved.
     */
    fun applyTo(records: List<WallScanRecord>): List<WallScanRecord> =
        records.filter { record ->
            var changed = false
            for ((index, touch) in record.scan.touches.withIndex()) {
                val name = record.review.renamedTouches[index] ?: touch.stationName
                val now =
                    when (name) {
                        in deleted -> setAside(name)
                        in renamed -> renamed.getValue(name)
                        else -> continue
                    }
                record.review.renamedTouches[index] = now
                changed = true
            }
            changed
        }

    /** Stickers on deleted stations freed, and those on renamed ones following. Whether any changed. */
    fun applyTo(stickers: StickerPairings): Boolean {
        var changed = false
        for ((sticker, station) in stickers.all) {
            when (station) {
                in deleted -> {
                    stickers.unpair(sticker)
                    changed = true
                }
                in renamed -> {
                    stickers.pair(sticker, renamed.getValue(station))
                    changed = true
                }
            }
        }
        return changed
    }

    companion object {
        val NONE = StationChanges(emptySet(), emptyMap())

        private const val SET_ASIDE = " (deleted)"

        /** The name a mark of deleted station [name] is set aside under: not one a station can have. */
        fun setAside(name: String): String = "$name$SET_ASIDE"

        fun isSetAside(name: String): Boolean = name.endsWith(SET_ASIDE)
    }
}

/**
 * The survey's stations as they are, each with its name, to compare with as they change; see
 * StationChanges. Held by identity, so a station deleted and shot again under the same name is
 * a different station.
 */
class StationSnapshot private constructor(private val stations: List<Pair<Station, String>>) {

    /** What has happened to the stations held here, in [survey] as it is now. */
    fun changesIn(survey: Survey): StationChanges {
        val now = survey.getAllStations()
        val deleted = mutableSetOf<String>()
        val renamed = mutableMapOf<String, String>()
        for ((station, name) in stations) {
            val still = now.firstOrNull { it === station }
            when {
                still == null -> deleted += name
                still.name != name -> renamed[name] = still.name
            }
        }
        // A name both deleted and taken by a rename is the renamed station's now.
        return StationChanges(deleted - renamed.values.toSet(), renamed)
    }

    companion object {
        fun of(survey: Survey): StationSnapshot = StationSnapshot(survey.getAllStations().map { it to it.name })
    }
}
