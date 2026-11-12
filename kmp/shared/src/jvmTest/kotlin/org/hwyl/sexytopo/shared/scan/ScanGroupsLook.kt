package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Projection2D
import java.awt.Color
import java.io.File
import kotlin.test.Test

/**
 * The rock of SEXYTOPO_SCAN_GROUPS' groups of scans in their own colours, e.g. "8-11;19-20", over
 * the survey in SEXYTOPO_SURVEY_DIR: which scans disagree about where a passage is. Skipped without.
 */
class ScanGroupsLook {
    @Test
    fun groups() {
        val disk = SurveyOnDisk.fromEnvironment() ?: return
        val spec = System.getenv("SEXYTOPO_SCAN_GROUPS") ?: return
        val out = File(System.getenv("SEXYTOPO_PICTURES") ?: "build/pictures", "scan-groups.png")
        val groups = spec.split(';').map { part ->
            val (a, b) = part.split('-').map { it.trim().toInt() } + listOf(-1)
            (a..(if (b < 0) a else b)).map { it.toString() }.toSet()
        }
        val colours = listOf(Color(220, 60, 60), Color(40, 120, 220), Color(40, 160, 70), Color(200, 140, 0))
        val plan = Projection2D.PLAN
        // Placed as the app places them now, with whatever review says.
        for (record in disk.scans) if (record.result?.placement != null) WallScanApplier.rebuild(disk.survey, record)
        val placed = disk.placed()
        val all = placed.flatMap { (r, p) -> r.scan.points.filterIndexed { i, _ -> i % 20 == 0 }.map { plan.of(p.place(it)) } }
        val (lo, hi) = planBounds(all + disk.frame.stationPositions.values.map { plan.of(it) })
        val picture = PlanPicture(lo, hi, 40.0)
        for (p in all) picture.dot(p, Color(225, 225, 225))
        for ((g, ids) in groups.withIndex()) {
            for ((record, placement) in placed.filter { it.first.id in ids }) {
                record.scan.points.filterIndexed { i, _ -> i % 4 == 0 }.forEach { picture.dot(plan.of(placement.place(it)), colours[g % colours.size]) }
            }
        }
        for (leg in disk.survey.getAllLegs()) {
            if (!leg.hasDestination()) continue
            val from = disk.survey.getOriginatingStation(leg) ?: continue
            val a = disk.frame.stationPositions[from.name] ?: continue
            val b = disk.frame.stationPositions[leg.destination.name] ?: continue
            picture.line(listOf(plan.of(a), plan.of(b)), Color.BLACK, 2f)
        }
        for ((name, at) in disk.frame.stationPositions) picture.label(plan.of(at), name, Color.BLACK)
        picture.save(out)
    }
}
