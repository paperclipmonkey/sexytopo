package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Projection2D
import java.awt.Color
import java.io.File
import kotlin.test.Test

/** Pictures of what is drawn today, for SEXYTOPO_SURVEY_DIR's survey. Skipped without it. */
class SurveyDrawingLook {

    @Test
    fun drawWhatThereIs() {
        val disk = SurveyOnDisk.fromEnvironment() ?: return
        val out = File(System.getenv("SEXYTOPO_PICTURES") ?: "build/pictures")
        val placed = disk.placed()
        val rock = placed.flatMap { (record, placement) -> record.scan.points.map { placement.place(it) } }
        println("scans ${disk.scans.size}, placed ${placed.size}, points ${rock.size}")
        val plan = Projection2D.PLAN
        val stations = disk.frame.stationPositions
        val (lo, hi) = planBounds(rock.map { plan.of(it) } + stations.values.map { plan.of(it) })
        val picture = PlanPicture(lo, hi)
        for (p in rock) picture.dot(plan.of(p), Color(200, 200, 200))
        for (detail in disk.survey.planSketch.pathDetails) {
            picture.line(detail.path, if (detail.scanId != null) Color(30, 90, 220) else Color(0, 150, 0))
        }
        for (leg in disk.survey.getAllLegs()) {
            if (!leg.hasDestination()) continue
            val from = disk.survey.getOriginatingStation(leg) ?: continue
            val a = stations[from.name] ?: continue
            val b = stations[leg.destination.name] ?: continue
            picture.line(listOf(plan.of(a), plan.of(b)), Color.RED, 2f)
        }
        for ((name, at) in stations) picture.label(plan.of(at), name, Color.RED)
        picture.save(File(out, "now-plan.png"))

        // What review's generated walls draw today, on top of the rock.
        val existing = PlanPicture(lo, hi)
        for (p in rock) existing.dot(plan.of(p), Color(200, 200, 200))
        val grid = PointGrid(rock)
        for (wall in ScanProfiles.wallsAlongLegs(disk.frame, disk.survey, grid)) existing.line(wall.map { plan.of(it) }, Color.BLACK)
        for ((name, at) in stations) existing.label(plan.of(at), name, Color.RED)
        existing.save(File(out, "generated-today-plan.png"))
    }
}

/** What RockDrawer makes of SEXYTOPO_SURVEY_DIR's survey. Skipped without it. */
class RockDrawingLook {

    @Test
    fun drawFromTheRock() {
        val disk = SurveyOnDisk.fromEnvironment() ?: return
        val out = File(System.getenv("SEXYTOPO_PICTURES") ?: "build/pictures")
        val scans = disk.placed().map { (record, placement) ->
            PlacedScan(record.scan.points.map { placement.place(it) }, record.scan.trustedPath().map { placement.place(it) })
        }
        val stations = disk.frame.stationPositions
        val legs = disk.survey.getAllLegs().filter { it.hasDestination() }.mapNotNull { leg ->
            val from = disk.survey.getOriginatingStation(leg) ?: return@mapNotNull null
            SurveyLeg(stations[from.name] ?: return@mapNotNull null, stations[leg.destination.name] ?: return@mapNotNull null)
        }
        RockDrawer.debug = { name, grid, cells ->
            val image = java.awt.image.BufferedImage(grid.width, grid.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
            for (i in 0 until grid.size) image.setRGB(i % grid.width, grid.height - 1 - i / grid.width, if (cells[i]) 0x000000 else 0xFFFFFF)
            javax.imageio.ImageIO.write(image, "png", File(out, "debug-$name.png"))
        }
        var floorPictures = 0
        RockDrawer.floorDebug = { grid, floor ->
            val image = java.awt.image.BufferedImage(grid.width, grid.height, java.awt.image.BufferedImage.TYPE_INT_RGB)
            val known = floor.filter { !it.isNaN() }
            if (known.isNotEmpty()) {
                val lo = known.minOrNull()!!
                val hi = known.maxOrNull()!!
                for (i in 0 until grid.size) {
                    val f = floor[i]
                    val rgb = if (f.isNaN()) 0xFFFFFF else Color.HSBtoRGB(0.7f * (f - lo) / maxOf(0.01f, hi - lo), 0.8f, 0.9f)
                    image.setRGB(i % grid.width, grid.height - 1 - i / grid.width, rgb)
                }
                javax.imageio.ImageIO.write(image, "png", File(out, "debug-floor-${floorPictures++}.png"))
            }
        }
        val started = System.currentTimeMillis()
        val drawing = RockDrawer.draw(scans, legs)
        RockDrawer.debug = null
        RockDrawer.floorDebug = null
        println("drew in ${System.currentTimeMillis() - started} ms: walls ${drawing.walls.size}, unseen ${drawing.unseen.size}, boulders ${drawing.boulders.size}, steps ${drawing.steps.size}, leads ${drawing.leads.size}, low ${drawing.lowSections.size}, roof+floor ${drawing.roofAndFloor.size}")
        val plan = Projection2D.PLAN
        // How the walls found sit against the walls drawn by hand underground: for each point of
        // a hand line, the distance to the nearest wall found, and whether the hand line is
        // outside the outline found, in plan.
        val found = drawing.walls.flatMap { w -> w.zipWithNext() }
        val hand = disk.survey.planSketch.pathDetails.filter { it.scanId != null && it.scanId != RockDrawingWriter.ID }
            .flatMap { it.path }.map { org.hwyl.sexytopo.shared.model.graph.Coord3D(it.x, -it.y, 0f) }
        if (found.isNotEmpty() && hand.isNotEmpty()) {
            val distances = hand.map { p -> found.minOf { (a, b) -> segment(p, a, b) } }.sorted()
            // Outside: a ray east from the point crosses the outline an even number of times.
            val outline = (drawing.walls + drawing.unseen).flatMap { w -> w.zipWithNext() }
            val outside = hand.count { p -> outline.count { (a, b) -> (a.y > p.y) != (b.y > p.y) && p.x < a.x + (p.y - a.y) / (b.y - a.y) * (b.x - a.x) } % 2 == 0 }
            println("hand line points outside the outline found: ${outside * 100 / hand.size}%")
            println("hand lines to nearest wall found: median ${distances[distances.size / 2]} m, 80% within ${distances[distances.size * 8 / 10]} m")
            // Stations 1 to 14 only, where scans agree with each other.
            val east = stations["14"]?.x
            if (east != null) {
                val near = hand.filter { it.x > east }.map { p -> found.minOf { (a, b) -> segment(p, a, b) } }.sorted()
                if (near.isNotEmpty()) println("  east of 14: median ${near[near.size / 2]} m, 80% within ${near[near.size * 8 / 10]} m")
            }
        }
        println("wall pieces ${drawing.walls.size}, unseen ${drawing.unseen.size}, total wall length ${drawing.walls.sumOf { w -> w.zipWithNext { a, b -> kotlin.math.hypot(a.x - b.x, a.y - b.y).toDouble() }.sum() }}")
        val rock = scans.flatMap { it.rock }
        val (lo, hi) = planBounds(rock.map { plan.of(it) })
        for (withRock in listOf(true, false)) {
            val picture = PlanPicture(lo, hi)
            if (withRock) for (p in rock) picture.dot(plan.of(p), Color(215, 215, 215))
            for (s in scans) for (p in s.walk) picture.dot(plan.of(p), Color(120, 200, 120), 2)
            for (w in drawing.walls) picture.line(w.map { plan.of(it) }, Color.BLACK, 2.5f)
            for (w in drawing.unseen) picture.line(w.map { plan.of(it) }, Color(150, 150, 150), 1.5f, dashed = true)
            for (b in drawing.boulders) picture.line(b.map { plan.of(it) }, Color(110, 110, 110), 2f)
            for (s in drawing.steps) {
                val colour = when {
                    s.isPitch -> Color.RED
                    s.isBorder -> Color(150, 150, 150)
                    else -> Color(230, 140, 0)
                }
                picture.line(s.line.map { plan.of(it) }, colour, 2.5f)
                // A tick on the low side, the left, halfway along, as Therion draws them.
                val mid = s.line.size / 2
                if (s.line.size >= 2) {
                    val a = s.line[maxOf(0, mid - 1)]
                    val b = s.line[minOf(s.line.lastIndex, mid + 1)]
                    val l = kotlin.math.hypot(b.x - a.x, b.y - a.y)
                    if (l > 0f) {
                        val m = s.line[mid]
                        val tip = org.hwyl.sexytopo.shared.model.graph.Coord3D(m.x - (b.y - a.y) / l * 0.25f, m.y + (b.x - a.x) / l * 0.25f, m.z)
                        picture.line(listOf(plan.of(m), plan.of(tip)), colour, 2f)
                    }
                }
            }
            for (l in drawing.leads) picture.label(plan.of(l), "?", Color(200, 0, 200))
            for ((at, h) in drawing.lowSections) picture.label(plan.of(at), "low ${(h * 10).toInt() / 10f} m", Color(0, 120, 200))
            for (leg in legs) picture.line(listOf(plan.of(leg.from), plan.of(leg.to)), Color.RED, 1.5f)
            for ((name, at) in stations) picture.label(plan.of(at), name, Color.RED)
            picture.save(File(out, if (withRock) "rock-plan-over-points.png" else "rock-plan.png"))
            if (withRock) {
                // The floor's contours, as the XVI behind the scrap will show them.
                val contours = PlanPicture(lo, hi)
                val lowest = drawing.floorContours.minOfOrNull { it.first } ?: 0f
                val highest = drawing.floorContours.maxOfOrNull { it.first } ?: 1f
                for ((h, c) in drawing.floorContours) {
                    val share = if (highest > lowest) (h - lowest) / (highest - lowest) else 0f
                    contours.line(c.map { plan.of(it) }, Color(Color.HSBtoRGB(0.75f * (1 - share), 0.85f, 0.8f)), 1.2f)
                }
                for (w in drawing.walls) contours.line(w.map { plan.of(it) }, Color.BLACK, 2.5f)
                for (s in drawing.steps) contours.line(s.line.map { plan.of(it) }, Color.GRAY, 3f)
                for ((name, at) in stations) contours.label(plan.of(at), name, Color.RED)
                contours.save(File(out, "rock-floor-contours.png"))
            }
            if (!withRock) {
                // The lines drawn by hand underground, over the generated ones, to compare.
                for (detail in disk.survey.planSketch.pathDetails) picture.line(detail.path, Color(30, 90, 220, 170), 2f)
                picture.save(File(out, "rock-plan-vs-hand.png"))
            }
        }

        // The extended elevation: the survey's own drawing in blue, the floor and roof found in black.
        val elevation = drawing.roofAndFloor.mapNotNull { line -> line.mapNotNull { disk.frame.toExtendedElevation(it) }.takeIf { it.size >= 2 } }
        val legLines = legs.mapNotNull { leg -> listOfNotNull(disk.frame.toExtendedElevation(leg.from), disk.frame.toExtendedElevation(leg.to)).takeIf { it.size == 2 } }
        val all = elevation.flatten() + legLines.flatten()
        if (all.isNotEmpty()) {
            val (elo, ehi) = planBounds(all)
            val picture = PlanPicture(elo, ehi)
            for (p in rock.filterIndexed { i, _ -> i % 4 == 0 }) disk.frame.toExtendedElevation(p)?.let { picture.dot(it, Color(215, 215, 215)) }
            for (detail in disk.survey.elevationSketch.pathDetails) picture.line(detail.path, Color(30, 90, 220, 170), 2f)
            for (line in elevation) picture.line(line, Color.BLACK, 2.5f)
            for (leg in legLines) picture.line(leg, Color.RED, 1.5f)
            for ((name, at) in stations) disk.frame.toExtendedElevation(at)?.let { picture.label(it, name, Color.RED) }
            picture.save(File(out, "rock-elevation.png"))
        }
    }

    private fun segment(p: org.hwyl.sexytopo.shared.model.graph.Coord3D, a: org.hwyl.sexytopo.shared.model.graph.Coord3D, b: org.hwyl.sexytopo.shared.model.graph.Coord3D): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val l = dx * dx + dy * dy
        val t = if (l == 0f) 0f else (((p.x - a.x) * dx + (p.y - a.y) * dy) / l).coerceIn(0f, 1f)
        return kotlin.math.hypot(a.x + t * dx - p.x, a.y + t * dy - p.y)
    }
}

/** Cross-sections through the rock along the legs, to see what a passage's shape is. */
class SectionLook {

    @Test
    fun sectionsAlongTheLegs() {
        val disk = SurveyOnDisk.fromEnvironment() ?: return
        val out = File(System.getenv("SEXYTOPO_PICTURES") ?: "build/pictures", "sections")
        val rock = disk.placed().flatMap { (record, placement) -> record.scan.points.map { placement.place(it) } }
        val grid = PointGrid(rock)
        val stations = disk.frame.stationPositions
        val names = (1..19).map { "$it" }
        val panels = mutableListOf<Pair<String, List<Pair<Float, Float>>>>()
        for ((a, b) in names.zipWithNext()) {
            val from = stations[a] ?: continue
            val to = stations[b] ?: continue
            for (t in listOf(0.25f, 0.5f, 0.75f)) {
                val c = org.hwyl.sexytopo.shared.model.graph.Coord3D(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t, from.z + (to.z - from.z) * t)
                val dx = to.x - from.x
                val dy = to.y - from.y
                val l = kotlin.math.hypot(dx, dy)
                if (l < 0.3f) continue
                val pts = mutableListOf<Pair<Float, Float>>()
                grid.forEachNear(c.x, c.y, 6f) { p ->
                    val along = ((p.x - c.x) * dx + (p.y - c.y) * dy) / l
                    if (kotlin.math.abs(along) > 0.1f) return@forEachNear
                    val across = ((p.x - c.x) * dy - (p.y - c.y) * dx) / l
                    pts += across to (p.z - c.z)
                }
                panels += "$a-$b ${(t * 100).toInt()}%" to pts
            }
        }
        out.mkdirs()
        val size = 260
        val perRow = 6
        val image = java.awt.image.BufferedImage(size * perRow, size * ((panels.size + perRow - 1) / perRow), java.awt.image.BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, image.width, image.height)
        val scale = size / 8f
        for ((k, panel) in panels.withIndex()) {
            val ox = (k % perRow) * size
            val oy = (k / perRow) * size
            g.color = Color(220, 220, 220)
            g.drawRect(ox, oy, size - 1, size - 1)
            // A metre grid.
            for (m in -4..4) {
                g.drawLine(ox + (size / 2 + m * scale).toInt(), oy, ox + (size / 2 + m * scale).toInt(), oy + size)
                g.drawLine(ox, oy + (size / 2 + m * scale).toInt(), ox + size, oy + (size / 2 + m * scale).toInt())
            }
            g.color = Color.BLACK
            for ((u, z) in panel.second) {
                val x = ox + (size / 2 + u * scale).toInt()
                val y = oy + (size / 2 - z * scale).toInt()
                if (x in ox until ox + size && y in oy until oy + size) image.setRGB(x, y, 0)
            }
            g.color = Color.RED
            g.fillOval(ox + size / 2 - 3, oy + size / 2 - 3, 6, 6)
            g.drawString(panel.first, ox + 4, oy + 14)
        }
        javax.imageio.ImageIO.write(image, "png", File(out, "sections.png"))
    }
}

/**
 * The plan as it goes to Therion after Draw passage from rock, for SEXYTOPO_SURVEY_DIR's survey:
 * what is in the drawing, and the reference behind it, as two pictures. Skipped without it.
 */
class RockSurveyLook {

    @Test
    fun drawTheSurveyFromTheRock() {
        val disk = SurveyOnDisk.fromEnvironment() ?: return
        val out = File(System.getenv("SEXYTOPO_PICTURES") ?: "build/pictures")
        val survey = disk.survey
        survey.planSketch.crossSectionDetails.clear()
        for (record in disk.scans) {
            if ((record.review.placement ?: record.result?.placement) == null) continue
            // Each scan's own lines as the app draws them now, without walls along the legs.
            record.review.generateWalls = false
            WallScanApplier.rebuild(survey, record)
        }
        val frame = SurveyFrame(survey)
        val scans = RockDrawingWriter.scansOf(disk.scans)
        val drawing = RockDrawer.draw(scans, RockDrawingWriter.legsOf(survey, frame))
        val drawn = RockDrawingWriter.write(survey, frame, drawing, scans)
        println("walls ${drawn.walls}, leads ${drawn.leads}, sections ${drawn.sections}, reference ${drawn.reference}")
        val sketch = survey.planSketch
        for (p in sketch.pathDetails.filter { it.scanId != null && it.scanId != RockDrawingWriter.ID && it.lineType != null && it.lineType != "wall" }) {
            println("scan line ${p.lineType} ${p.path.size} points")
        }

        val plan = Projection2D.PLAN
        val stations = frame.stationPositions
        val everything = sketch.pathDetails.filter { it.scanId == RockDrawingWriter.ID }.flatMap { it.path } +
            sketch.crossSectionDetails.flatMap { s -> s.sketch.pathDetails.flatMap { p -> p.path.map { it + s.position } } }
        val (lo, hi) = planBounds(everything + stations.values.map { plan.of(it) })

        fun legs(picture: PlanPicture) {
            for (leg in survey.getAllLegs()) {
                if (!leg.hasDestination()) continue
                val from = survey.getOriginatingStation(leg) ?: continue
                val a = stations[from.name] ?: continue
                val b = stations[leg.destination.name] ?: continue
                picture.line(listOf(plan.of(a), plan.of(b)), Color(230, 120, 120), 1f)
            }
            for ((name, at) in stations) picture.label(plan.of(at), name, Color(200, 60, 60))
        }

        // The drawing: what Therion gets.
        val picture = PlanPicture(lo, hi, 50.0)
        legs(picture)
        for (p in sketch.pathDetails) {
            val type = p.lineType ?: continue
            if (p.scanId == null) continue
            if (p.scanId != RockDrawingWriter.ID && type == "wall") continue
            when {
                p.areaType != null -> picture.line(p.path, Color(150, 110, 60), 1.5f, dashed = true)
                type == "wall" -> picture.line(p.path, Color.BLACK, 2.5f)
                type.startsWith("wall") -> picture.line(p.path, Color.GRAY, 2f, dashed = true)
                else -> {
                    picture.line(p.path, Color.DARK_GRAY, 2f)
                    // Ticks on the left, every 20 cm, as Therion draws a step's.
                    for ((a, b) in p.path.zipWithNext()) {
                        val dx = b.x - a.x
                        val dy = b.y - a.y
                        val length = kotlin.math.hypot(dx, dy)
                        if (length < 1e-3f) continue
                        var t = 0f
                        while (t < length) {
                            val at = org.hwyl.sexytopo.shared.model.graph.Coord2D(a.x + dx * t / length, a.y + dy * t / length)
                            // Left of the way it runs, on screen with y down.
                            val tick = org.hwyl.sexytopo.shared.model.graph.Coord2D(at.x + dy / length * 0.12f, at.y - dx / length * 0.12f)
                            picture.line(listOf(at, tick), Color.DARK_GRAY, 1f)
                            t += 0.2f
                        }
                    }
                    picture.label(p.path.first(), type, Color.DARK_GRAY)
                }
            }
        }
        for (s in sketch.symbolDetails.filter { it.scanId != null }) picture.label(s.position, s.symbolName, Color(0, 120, 160))
        for (t in sketch.textDetails.filter { it.scanId == RockDrawingWriter.ID }) picture.label(t.position, t.text, Color.MAGENTA)
        for (s in sketch.crossSectionDetails) {
            for (p in s.sketch.pathDetails) picture.line(p.path.map { it + s.position }, Color.BLACK, 1.5f)
            plan.of(stations[s.station.name] ?: continue).let { picture.line(listOf(it, s.position), Color.LIGHT_GRAY, 1f, dashed = true) }
        }
        picture.save(File(out, "survey-drawing.png"))

        // The reference behind it.
        val reference = PlanPicture(lo, hi, 50.0)
        legs(reference)
        for (p in sketch.pathDetails) {
            if (p.scanId == RockDrawingWriter.ID && p.lineType == "wall") reference.line(p.path, Color(200, 200, 200), 2f)
        }
        for (p in sketch.pathDetails.filter { it.scanId == RockDrawingWriter.FLOOR_ID }) {
            val c = p.colour.toString()
            val colour = runCatching { Color(org.hwyl.sexytopo.shared.model.sketch.Colour.valueOf(c).baseValue) }.getOrDefault(Color.GRAY)
            reference.line(p.path, colour, 1.5f)
        }
        reference.save(File(out, "survey-reference.png"))
    }
}

/** A few stations' slices of rock with the section drawn from them. Skipped without a survey. */
class StationSectionLook {
    @Test
    fun slices() {
        val disk = SurveyOnDisk.fromEnvironment() ?: return
        val out = File(System.getenv("SEXYTOPO_PICTURES") ?: "build/pictures")
        val scans = RockDrawingWriter.scansOf(disk.scans)
        val grid = PointGrid(scans.flatMap { it.rock })
        val walks = scans.flatMap { it.walk }
        val names = listOf("4", "8", "9", "11", "3", "5")
        val pics = names.mapNotNull { name ->
            val station = disk.survey.getStationByName(name) ?: return@mapNotNull null
            val centre = disk.frame.stationPositions[name] ?: return@mapNotNull null
            val bearing = org.hwyl.sexytopo.shared.survey.CrossSectioner.angleOfSection(disk.survey, station)
            val r = bearing * Math.PI / 180
            val slice = mutableListOf<org.hwyl.sexytopo.shared.model.graph.Coord2D>()
            grid.forEachNear(centre.x, centre.y, 6f) { p ->
                val along = (p.x - centre.x) * Math.sin(r) + (p.y - centre.y) * Math.cos(r)
                if (Math.abs(along) > 0.15) return@forEachNear
                val across = (p.x - centre.x) * Math.cos(r) - (p.y - centre.y) * Math.sin(r)
                slice += org.hwyl.sexytopo.shared.model.graph.Coord2D(across.toFloat(), -(p.z - centre.z))
            }
            val picture = PlanPicture(org.hwyl.sexytopo.shared.model.graph.Coord2D(-5f, -5f), org.hwyl.sexytopo.shared.model.graph.Coord2D(5f, 5f), 40.0)
            for (p in slice) picture.dot(p, Color(170, 170, 170), 2)
            for (o in RockDrawer.section(grid, walks, centre, bearing)) picture.line(o, Color.BLACK, 2f)
            picture.dot(org.hwyl.sexytopo.shared.model.graph.Coord2D(0f, 0f), Color.RED, 6)
            picture.label(org.hwyl.sexytopo.shared.model.graph.Coord2D(-4.5f, -4.5f), "station $name, ${slice.size} points", Color.RED)
            picture.image
        }
        val all = java.awt.image.BufferedImage(pics.sumOf { it.width }, pics.maxOf { it.height }, java.awt.image.BufferedImage.TYPE_INT_RGB)
        var x = 0
        for (p in pics) { all.graphics.drawImage(p, x, 0, null); x += p.width }
        javax.imageio.ImageIO.write(all, "png", File(out, "station-sections.png"))
    }
}
