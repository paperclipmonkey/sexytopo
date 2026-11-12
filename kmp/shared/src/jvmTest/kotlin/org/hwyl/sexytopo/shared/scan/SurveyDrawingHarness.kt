package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.io.SketchJson
import org.hwyl.sexytopo.shared.io.SurveyJson
import org.hwyl.sexytopo.shared.model.graph.Coord2D
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import org.hwyl.sexytopo.shared.model.survey.Survey
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * A survey and its wall scans, read from a folder copied off a phone, for working on what can be
 * drawn from the rock away from the cave. Not a test of anything by itself: the drawing tests
 * that use it run only when SEXYTOPO_SURVEY_DIR names such a folder.
 */
class SurveyOnDisk(val folder: File, val name: String) {
    val survey: Survey = SurveyJson.parse(File(folder, "$name.data.json").readText()).also { survey ->
        File(folder, "$name.plan.json").takeIf { it.exists() }?.let { survey.planSketch = SketchJson.parse(it.readText(), survey) }
        File(folder, "$name.ext-elevation.json").takeIf { it.exists() }?.let { survey.elevationSketch = SketchJson.parse(it.readText(), survey) }
    }
    val frame = SurveyFrame(survey)

    val scans: List<WallScanRecord> =
        folder.listFiles { f -> f.name.matches(Regex("${Regex.escape(name)}\\.scan-\\d+\\.json")) }!!
            .sortedBy { it.name.substringAfter("scan-").substringBefore('.').toInt() }
            .map { json ->
                val points = File(json.path.removeSuffix(".json") + ".points").takeIf { it.exists() }?.readBytes()
                WallScanStore.read(json.readText(), points?.let { PointsCodec.decode(it) } ?: emptyList())
            }

    /** Each scan's rock and walk, placed as it last was. Scans never placed are left out. */
    fun placed(): List<Pair<WallScanRecord, ScanPlacement>> =
        scans.mapNotNull { record -> (record.review.placement ?: record.result?.placement)?.let { record to it } }

    companion object {
        fun fromEnvironment(): SurveyOnDisk? {
            val dir = System.getenv("SEXYTOPO_SURVEY_DIR") ?: return null
            val folder = File(dir)
            val name = folder.listFiles()!!.first { it.name.endsWith(".data.json") }.name.removeSuffix(".data.json")
            return SurveyOnDisk(folder, name)
        }
    }
}

/** Draws plans to PNG for a person to look at. */
class PlanPicture(minimum: Coord2D, maximum: Coord2D, private val pixelsPerMetre: Double = 60.0) {
    private val margin = 1.0
    private val left = minimum.x - margin
    private val top = minimum.y - margin
    val image = BufferedImage(
        ((maximum.x - minimum.x + 2 * margin) * pixelsPerMetre).toInt(),
        ((maximum.y - minimum.y + 2 * margin) * pixelsPerMetre).toInt(),
        BufferedImage.TYPE_INT_RGB,
    )
    val g: Graphics2D = image.createGraphics().apply {
        color = Color.WHITE
        fillRect(0, 0, image.width, image.height)
        setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        font = Font("SansSerif", Font.BOLD, 14)
    }

    fun x(p: Coord2D) = ((p.x - left) * pixelsPerMetre).toInt()
    fun y(p: Coord2D) = ((p.y - top) * pixelsPerMetre).toInt()

    fun dot(p: Coord2D, colour: Color, radius: Int = 1) {
        g.color = colour
        g.fillRect(x(p) - radius / 2, y(p) - radius / 2, maxOf(1, radius), maxOf(1, radius))
    }

    fun line(points: List<Coord2D>, colour: Color, width: Float = 2f, dashed: Boolean = false) {
        g.color = colour
        g.stroke = if (dashed) BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, floatArrayOf(8f, 6f), 0f) else BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        for ((a, b) in points.zipWithNext()) g.drawLine(x(a), y(a), x(b), y(b))
    }

    fun label(p: Coord2D, text: String, colour: Color) {
        g.color = colour
        g.drawString(text, x(p) + 4, y(p) - 4)
    }

    fun save(file: File) {
        file.parentFile.mkdirs()
        ImageIO.write(image, "png", file)
    }
}

fun planBounds(points: List<Coord2D>): Pair<Coord2D, Coord2D> =
    Coord2D(points.minOf { it.x }, points.minOf { it.y }) to Coord2D(points.maxOf { it.x }, points.maxOf { it.y })

fun Projection2D.of(p: Coord3D) = project(p)
