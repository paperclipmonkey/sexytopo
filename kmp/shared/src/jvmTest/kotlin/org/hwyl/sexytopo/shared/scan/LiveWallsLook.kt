package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord2D
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import java.awt.Color
import java.io.File
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.test.Test

/**
 * What the scanner's map would show as a made-up passage is scanned: forty metres, winding, three
 * wide and two high, with a pillar and three metres of its north wall never looked at. Draws the
 * footprint, see SeenFootprint, and times the rock drawing on the scan as it grows, for deciding
 * how often the live map can afford it. Run with SEXYTOPO_LIVE_WALLS set.
 */
class LiveWallsLook {

    private val step = 0.05f

    private fun centre(s: Float) = Coord2D(s, 3f * sin(s / 6f))

    private fun normal(s: Float): Coord2D {
        val dx = 1f
        val dy = 0.5f * cos(s / 6f)
        val l = hypot(dx, dy)
        return Coord2D(-dy / l, dx / l)
    }

    private fun passage(length: Float): List<Coord3D> = buildList {
        var s = 0f
        while (s <= length) {
            val c = centre(s)
            val n = normal(s)
            var z = 0f
            while (z <= 2f) {
                if (s !in 14f..17f) add(Coord3D(c.x + 1.5f * n.x, c.y + 1.5f * n.y, z))
                add(Coord3D(c.x - 1.5f * n.x, c.y - 1.5f * n.y, z))
                z += step
            }
            var w = -1.5f
            while (w <= 1.5f) {
                add(Coord3D(c.x + w * n.x, c.y + w * n.y, 0f))
                add(Coord3D(c.x + w * n.x, c.y + w * n.y, 2f))
                w += step
            }
            s += step
        }
        // A pillar, 0.7 m across, half a metre north of the middle at 25 m.
        if (length >= 25f) {
            val p = centre(25f).let { Coord2D(it.x + 0.5f * normal(25f).x, it.y + 0.5f * normal(25f).y) }
            var z = 0f
            while (z <= 2f) {
                for (i in 0 until 44) {
                    val a = i * 2 * Math.PI / 44
                    add(Coord3D(p.x + 0.35f * cos(a).toFloat(), p.y + 0.35f * sin(a).toFloat(), z))
                }
                z += step
            }
        }
    }

    @Test
    fun look() {
        System.getenv("SEXYTOPO_LIVE_WALLS") ?: return
        val out = File(System.getenv("SEXYTOPO_PICTURES") ?: "build/pictures")
        out.mkdirs()
        val rock = passage(40f)
        val footprint = SeenFootprint()
        // Fed one point per 5 cm box, as the scanner feeds it.
        val boxes = mutableSetOf<Triple<Int, Int, Int>>()
        for (p in rock) {
            if (boxes.add(Triple((p.x / 0.05f).toInt(), (p.y / 0.05f).toInt(), (p.z / 0.05f).toInt()))) footprint.add(p.x, p.y)
        }
        val shape = footprint.shape()
        println("LIVE footprint: ${rock.size} points, ${footprint.size} cells, ${shape.seen.size} runs, ${shape.walls.size} wall runs, ${shape.open.size} open runs")
        val picture = PlanPicture(Coord2D(-2f, -6f), Coord2D(42f, 6f), 40.0)
        val cell = footprint.cellMetres
        for ((runs, colour) in listOf(shape.seen to Color(205, 205, 205), shape.walls to Color(90, 90, 90), shape.open to Color(255, 140, 0))) {
            for (run in runs) for (x in run.fromX..run.toX) picture.dot(Coord2D((x + 0.5f) * cell, -(run.y + 0.5f) * cell), colour, 4)
        }

        // The rock drawing, on the scan as it would be after ten, twenty and forty metres.
        for (length in listOf(10f, 20f, 40f)) {
            val part = passage(length)
            val walk = (0..(length * 4).toInt()).map { centre(it / 4f).let { c -> Coord3D(c.x, c.y, 1.4f) } }
            val legs = (0 until (length / 5f).toInt()).map { i ->
                SurveyLeg(centre(i * 5f).let { Coord3D(it.x, it.y, 1.4f) }, centre(i * 5f + 5f).let { Coord3D(it.x, it.y, 1.4f) })
            }
            RockDrawer.draw(listOf(PlacedScan(part, walk)), legs)
            val started = System.nanoTime()
            val drawing = RockDrawer.draw(listOf(PlacedScan(part, walk)), legs)
            val ms = (System.nanoTime() - started) / 1_000_000
            println("LIVE rock drawing at ${length.toInt()} m: ${part.size} points, $ms ms, ${drawing.walls.size} walls, ${drawing.unseen.size} unseen, ${drawing.boulders.size} boulders")
            val bare = RockDrawer.draw(listOf(PlacedScan(part, walk)), emptyList())
            println("LIVE without legs at ${length.toInt()} m: ${bare.walls.size} walls, ${bare.unseen.size} unseen, ${bare.boulders.size} boulders, ${bare.walls.sumOf { it.size }} wall points")
            if (length == 40f) {
                for (w in drawing.walls) picture.line(w.map { Coord2D(it.x, -it.y) }, Color(20, 20, 20), 2f)
                for (u in drawing.unseen) picture.line(u.map { Coord2D(it.x, -it.y) }, Color(200, 40, 40), 2f, dashed = true)
                for (b in drawing.boulders) picture.line((b + b.first()).map { Coord2D(it.x, -it.y) }, Color(20, 20, 20), 2f)
            }
        }
        picture.save(File(out, "live-walls.png"))
    }
}
