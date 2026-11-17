package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import java.awt.Color
import java.io.File
import kotlin.test.Test

/**
 * What the scanner's map shows of the rock seen, see SeenFootprint, for SEXYTOPO_FOOTPRINT_SCANS'
 * scans (e.g. "9,10,11") of the survey in SEXYTOPO_SURVEY_DIR, placed as the app places them.
 * Skipped without.
 */
class FootprintLook {
    @Test
    fun footprint() {
        val disk = SurveyOnDisk.fromEnvironment() ?: return
        val ids = System.getenv("SEXYTOPO_FOOTPRINT_SCANS")?.split(',')?.map { it.trim() }?.toSet() ?: return
        val wallBoxes = System.getenv("SEXYTOPO_WALL_BOXES")?.toInt() ?: SeenFootprint.DEFAULT_WALL_BOXES
        val out = File(System.getenv("SEXYTOPO_PICTURES") ?: "build/pictures", "footprint-${ids.joinToString("-")}-$wallBoxes.png")
        val plan = Projection2D.PLAN
        for (record in disk.scans) if (record.result?.placement != null) WallScanApplier.rebuild(disk.survey, record)
        val placed = disk.placed().filter { it.first.id in ids }
        val all = placed.flatMap { (r, p) -> r.scan.points.map { plan.of(p.place(it)) } }
        val (lo, hi) = planBounds(all)
        val picture = PlanPicture(lo, hi, 40.0)
        for ((record, placement) in placed) {
            val footprint = SeenFootprint(wallBoxes = wallBoxes)
            for (p in record.scan.points) footprint.add(p.x, p.y)
            val shape = footprint.shape()
            val cell = footprint.cellMetres
            fun fill(runs: List<SeenFootprint.Run>, colour: Color) {
                for (run in runs) for (x in run.fromX..run.toX) {
                    val at = Coord3D((x + 0.5f) * cell, (run.y + 0.5f) * cell, 0f)
                    picture.dot(plan.of(placement.place(at)), colour, 4)
                }
            }
            fill(shape.seen, Color(210, 210, 210))
            fill(shape.walls, Color(70, 70, 70))
            fill(shape.open, Color(255, 140, 0))
            val wallCells = shape.walls.sumOf { it.toX - it.fromX + 1 }
            val openCells = shape.open.sumOf { it.toX - it.fromX + 1 }
            println("FOOTPRINT ${record.id}: ${record.scan.points.size} boxes, ${footprint.size} cells, edge $wallCells wall / $openCells open")
        }
        // As the scanner now keeps it: one footprint for the stretch, fed every scan's rock in the
        // frame they shared, placed by the first. Only meaningful for scans of one stretch.
        if (System.getenv("SEXYTOPO_FOOTPRINT_MERGE") != null) {
            val merged = PlanPicture(lo, hi, 40.0)
            val footprint = SeenFootprint(wallBoxes = wallBoxes)
            for ((record, _) in placed) for (p in record.scan.points) footprint.add(p.x, p.y)
            val placement = placed.first().second
            val shape = footprint.shape()
            val cell = footprint.cellMetres
            for ((runs, colour) in listOf(shape.seen to Color(210, 210, 210), shape.walls to Color(70, 70, 70), shape.open to Color(255, 140, 0))) {
                for (run in runs) for (x in run.fromX..run.toX) {
                    merged.dot(plan.of(placement.place(Coord3D((x + 0.5f) * cell, (run.y + 0.5f) * cell, 0f))), colour, 4)
                }
            }
            for ((name, at) in disk.frame.stationPositions) merged.label(plan.of(at), name, Color.BLACK)
            merged.save(File(out.parentFile, "merged-" + out.name))
        }
        // Each threshold against RockDrawer's walls and gaps for the same scan, in its own frame:
        // edge cells within 30 cm of a wall line are wall, of an unseen line open.
        for ((record, _) in placed) {
            val rock = record.scan.points
            val drawn = RockDrawer.draw(listOf(PlacedScan(rock, record.scan.path)), emptyList())
            fun near(lines: List<List<Coord3D>>, x: Float, y: Float) =
                lines.any { line -> line.zipWithNext().any { (a, b) -> distanceToSegment(x, y, a, b) < 0.3f } }
            for (boxes in listOf(16, 24, 32, 48, 64, 96)) {
                val f = SeenFootprint(wallBoxes = boxes)
                for (p in rock) f.add(p.x, p.y)
                val shape = f.shape()
                var darkUnseen = 0; var darkWall = 0; var orangeWall = 0; var orangeUnseen = 0
                fun score(runs: List<SeenFootprint.Run>, dark: Boolean) {
                    for (run in runs) for (x in run.fromX..run.toX) {
                        val cx = (x + 0.5f) * f.cellMetres; val cy = (run.y + 0.5f) * f.cellMetres
                        val wall = near(drawn.walls + drawn.boulders, cx, cy)
                        val unseen = near(drawn.unseen, cx, cy)
                        if (dark && unseen && !wall) darkUnseen++
                        if (dark && wall) darkWall++
                        if (!dark && wall && !unseen) orangeWall++
                        if (!dark && unseen) orangeUnseen++
                    }
                }
                score(shape.walls, true)
                score(shape.open, false)
                println("SCORE ${record.id} boxes=$boxes: unseen drawn dark $darkUnseen, unseen orange $orangeUnseen, wall dark $darkWall, wall orange $orangeWall")
            }
        }
        for ((name, at) in disk.frame.stationPositions) picture.label(plan.of(at), name, Color.BLACK)
        picture.save(out)
    }
}

private fun distanceToSegment(x: Float, y: Float, a: Coord3D, b: Coord3D): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val l = dx * dx + dy * dy
    val t = if (l == 0f) 0f else (((x - a.x) * dx + (y - a.y) * dy) / l).coerceIn(0f, 1f)
    return kotlin.math.hypot(x - a.x - t * dx, y - a.y - t * dy)
}
