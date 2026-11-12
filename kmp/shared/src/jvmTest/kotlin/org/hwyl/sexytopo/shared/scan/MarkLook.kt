package org.hwyl.sexytopo.shared.scan

import kotlin.math.hypot
import kotlin.test.Test

/** Every mark of every scan in SEXYTOPO_SURVEY_DIR, placed, against the survey's stations. */
class MarkLook {
    @Test
    fun marks() {
        val disk = SurveyOnDisk.fromEnvironment() ?: return
        val stations = disk.frame.stationPositions
        println("STATIONS " + stations.entries.sortedBy { it.key.toIntOrNull() ?: 0 }.joinToString { "${it.key}=(%.1f,%.1f,%.1f)".format(it.value.x, it.value.y, it.value.z) })
        for (leg in disk.survey.getAllLegs().filter { it.hasDestination() }) {
            val from = disk.survey.getOriginatingStation(leg) ?: continue
            println("LEG ${from.name}->${leg.destination.name} %.2f m %.1f° %.1f°".format(leg.distance, leg.azimuth, leg.inclination))
        }
        for (record in disk.scans) {
            val placement = record.review.placement ?: record.result?.placement ?: continue
            val line = record.scan.touches.joinToString("  ") { touch ->
                val at = placement.place(touch.inScan)
                val named = stations[touch.stationName]
                val off = named?.let { hypot(it.x - at.x, it.y - at.y) }
                val nearest = stations.minByOrNull { (_, p) -> hypot(p.x - at.x, p.y - at.y) + kotlin.math.abs(p.z - at.z) }
                val nd = nearest?.value?.let { hypot(it.x - at.x, it.y - at.y) }
                "${touch.stationName}: off %.1f, nearest ${nearest?.key} %.1f".format(off ?: -1f, nd ?: -1f)
            }
            println("SCAN ${record.id}: $line")
        }
        // Each mark as it was made, against those before it in the scan: would the scanner ask?
        for (record in disk.scans) {
            val touches = record.effectiveTouches()
            for ((i, touch) in touches.withIndex()) {
                val before = touches.take(i).filter { it.stationName != touch.stationName }.reversed().distinctBy { it.stationName }
                val misfit = StickerCheck.misfit(touch.stationName, touch.inScan, before, stations) ?: continue
                val fits = StickerCheck.fits(touch.inScan, before, stations, stations.keys.toList())
                println("ASK ${record.id}: mark ${touch.stationName} is %.1f m from ${misfit.against}, legs %.1f; fits $fits".format(misfit.apartMetres, misfit.legsMetres))
            }
        }
        // Placed again as the app places them now.
        for (record in disk.scans) {
            record.review.placement = null
            val report = WallScanApplier.rebuild(disk.survey, record, refit = true)
            println("NOW ${record.id}: ${report.message}")
        }
    }
}
