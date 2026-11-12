package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.io.SketchJson
import org.hwyl.sexytopo.shared.io.export.Th2Exporter
import org.hwyl.sexytopo.shared.model.graph.Coord2D
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import org.hwyl.sexytopo.shared.model.sketch.Colour
import org.hwyl.sexytopo.shared.model.sketch.PathDetail
import org.hwyl.sexytopo.shared.model.survey.Survey
import org.hwyl.sexytopo.shared.survey.TestSurveys
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Line kinds and painted areas: where each is drawn, what Therion calls it, and that it is kept. */
class ScanFeaturesTest {

    private fun stroke(points: List<Coord3D>): PenStroke = PenStroke().also { s -> points.forEach { s.add(it) } }

    private fun along(x: Float, z: Float) = List(150) { Coord3D(x, it * 0.04f, z) }

    private fun draw(survey: Survey, lines: List<PenLine> = emptyList(), areas: List<ScanArea> = emptyList()) {
        val scan = WallScan(emptyList(), emptyList(), emptyList(), lines, emptyList(), null, areas = areas)
        val record = WallScanRecord("1", scan)
        record.review.placement = ScanPlacement.IDENTITY
        WallScanApplier.rebuild(survey, record)
    }

    @Test
    fun eachKindGoesOnTheViewsItBelongsOn() {
        for (kind in LineKind.entries) {
            val survey = TestSurveys.createStraightNorth()
            draw(survey, listOf(PenLine(stroke(along(1f, 0f)), kind)))

            val plan = survey.getSketch(Projection2D.PLAN).pathDetails
            val elevation = survey.getSketch(Projection2D.EXTENDED_ELEVATION).pathDetails
            assertEquals(kind.onPlan, plan.isNotEmpty(), "$kind on the plan")
            assertEquals(kind.onElevation, elevation.isNotEmpty(), "$kind on the elevation")
            for (path in plan + elevation) {
                assertEquals(kind.therion, path.lineType)
                assertEquals(kind.sketchColour, path.colour)
            }
        }
    }

    @Test
    fun aStepSweptRoughlyAlongALedgeIsDrawnOnItsEdge() {
        // A ledge 0.8 m up, north of y = 0.4, with the canyon floor south of it.
        val rock = buildList {
            for (i in 0..100) for (j in 0..60) {
                val y = -1f + j * 0.04f
                add(Coord3D(i * 0.04f, y, if (y < 0.4f) 0f else 0.8f))
            }
            for (i in 0..100) for (k in 0..20) add(Coord3D(i * 0.04f, 0.4f, k * 0.04f))
        }
        val sweep = List(100) { Coord3D(it * 0.04f, 0.7f, 0.8f) }
        val scan = WallScan(rock, emptyList(), emptyList(), listOf(PenLine(stroke(sweep), LineKind.PITCH, DrawnOn.PLAN)), emptyList(), null)
        val record = WallScanRecord("1", scan)
        record.review.placement = ScanPlacement.IDENTITY
        val survey = TestSurveys.createStraightNorth()
        WallScanApplier.rebuild(survey, record)
        
        val line = survey.getSketch(Projection2D.PLAN).pathDetails.single { it.lineType != LineKind.WALL.therion }
        assertEquals("floor-step", line.lineType, "typed by the drop measured, not the kind chosen")
        assertEquals(Colour.GREY, line.colour)
        assertTrue(line.path.all { abs(abs(it.y) - 0.4f) < 0.08f }, "on the edge: ${line.path}")
    }

    @Test
    fun aWallDrawnInElevationGoesOnTheElevationOnly() {
        val survey = TestSurveys.createStraightNorth()
        // A roof line, a metre and a half up along the passage, drawn with the scanner in elevation.
        draw(survey, listOf(PenLine(stroke(along(0f, 1.5f)), LineKind.WALL, DrawnOn.ELEVATION)))

        assertTrue(survey.getSketch(Projection2D.PLAN).pathDetails.isEmpty())
        val roof = survey.getSketch(Projection2D.EXTENDED_ELEVATION).pathDetails.single()
        assertEquals(LineKind.WALL.therion, roof.lineType)
        // Above the centreline, which the sketch keeps as minus.
        assertTrue(roof.path.all { kotlin.math.abs(it.y + 1.5f) < 0.05f })
    }

    @Test
    fun theViewALineWasDrawnInIsKept() {
        val line = PenLine(stroke(along(0f, 1.5f)), LineKind.WALL, DrawnOn.ELEVATION)
        val scan = WallScan(emptyList(), emptyList(), emptyList(), listOf(line), emptyList(), null)

        val back = WallScanStore.read(WallScanStore.write(WallScanRecord("1", scan)), emptyList()).scan

        assertEquals(DrawnOn.ELEVATION, back.penLines.single().view)
    }

    @Test
    fun aBoulderOutlineIsClosed() {
        val survey = TestSurveys.createStraightNorth()
        val ring = List(60) { i ->
            val a = i * 6.0 * kotlin.math.PI / 180
            Coord3D(2f + kotlin.math.cos(a).toFloat(), 5f + kotlin.math.sin(a).toFloat(), 0f)
        }
        draw(survey, listOf(PenLine(stroke(ring), LineKind.BOULDER)))

        val outline = survey.getSketch(Projection2D.PLAN).pathDetails.single().path
        assertEquals(outline.first().x, outline.last().x)
        assertEquals(outline.first().y, outline.last().y)
    }

    @Test
    fun aPaintedAreaIsAnOutlineFilledWithItsSediment() {
        val survey = TestSurveys.createStraightNorth()
        // A metre and a half by two of floor, swept back and forth.
        val hits = List(400) { i -> Coord3D(1f + (i % 20) * 0.075f, 2f + (i / 20) * 0.1f, -1f) }
        draw(survey, areas = listOf(ScanArea(Sediment.SAND, hits)))

        val plan = survey.getSketch(Projection2D.PLAN)
        val border = plan.pathDetails.single()
        assertEquals("sand", border.areaType)
        assertEquals(ScanSketchWriter.AREA_BORDER, border.lineType)
        assertEquals(border.path.first().x, border.path.last().x)
        assertTrue(plan.symbolDetails.size in 4..AreaOutline.MOST_FILL, "${plan.symbolDetails.size} fill symbols")
        assertTrue(plan.symbolDetails.all { it.symbolName == Sediment.SAND.fill!!.therionName })
        assertTrue(plan.symbolDetails.all { AreaOutline.contains(border.path.dropLast(1), it.position) })
        assertTrue(survey.getSketch(Projection2D.EXTENDED_ELEVATION).pathDetails.isEmpty())
    }

    @Test
    fun aPoolIsAnOutlineWithNoFill() {
        val survey = TestSurveys.createStraightNorth()
        val hits = List(100) { i -> Coord3D((i % 10) * 0.1f, (i / 10) * 0.1f, -1f) }
        draw(survey, areas = listOf(ScanArea(Sediment.POOL, hits)))

        val plan = survey.getSketch(Projection2D.PLAN)
        assertEquals("water", plan.pathDetails.single().areaType)
        assertEquals(Colour.BLUE, plan.pathDetails.single().colour)
        assertTrue(plan.symbolDetails.isEmpty())
    }

    @Test
    fun aPatchPaintedRoundACornerKeepsItsCornerAndTwoPatchesStayTwo() {
        // An L: two metres east along the bottom, two north up the left, each half a metre wide.
        val l = buildList {
            for (i in 0..40) for (j in 0..10) add(Coord2D(i * 0.05f, j * 0.05f))
            for (i in 0..10) for (j in 0..40) add(Coord2D(i * 0.05f, j * 0.05f))
        }
        val outline = AreaOutline.outlines(l).single()
        assertTrue(l.all { AreaOutline.contains(outline, it) }, "everything painted is inside")
        assertFalse(AreaOutline.contains(outline, Coord2D(1.5f, 1.5f)), "the corner is not filled in")

        val apart = l.filter { it.y <= 0.5f && it.x <= 0.5f } + l.filter { it.y <= 0.5f && it.x <= 0.5f }.map { Coord2D(it.x + 3f, it.y) }
        assertEquals(2, AreaOutline.outlines(apart).size)
    }

    @Test
    fun theScrapLeavesTheFillToTherionsOwnPattern() {
        val survey = TestSurveys.createStraightNorth()
        val hits = List(400) { i -> Coord3D(1f + (i % 20) * 0.075f, 2f + (i / 20) * 0.1f, -1f) }
        draw(survey, areas = listOf(ScanArea(Sediment.SAND, hits)))
        survey.planSketch.addSymbolDetail(Coord2D(1.5f, -2.5f), Sediment.SAND.fill!!.therionName, 0.5f, 0f, Colour.BROWN)
        assertTrue(survey.planSketch.symbolDetails.size > 4)

        val projection = Projection2D.PLAN
        val scale = org.hwyl.sexytopo.shared.io.export.SvgExporter.SCALE.toFloat()
        val grid = org.hwyl.sexytopo.shared.io.export.SvgExporter.addBorder(org.hwyl.sexytopo.shared.io.export.SvgExporter.exportFrame(survey, projection)).scale(scale)
        val th2 = Th2Exporter.export(
            survey = survey,
            projection = projection,
            innerFrame = org.hwyl.sexytopo.shared.io.export.SvgExporter.exportFrame(survey, projection).scale(scale),
            outerFrame = grid,
            scale = scale,
            options = org.hwyl.sexytopo.shared.io.export.TherionExport.DEFAULT.th2Options("x.xvi", projection),
        )
        assertEquals(1, th2.lines().count { it.startsWith("point") && it.contains(" sand") }, "only the one stamped by hand:\n$th2")
        assertTrue(th2.contains("area sand"))
    }

    @Test
    fun theHullOfASquareIsItsCorners() {
        val square = listOf(Coord2D(0f, 0f), Coord2D(1f, 0f), Coord2D(1f, 1f), Coord2D(0f, 1f), Coord2D(0.5f, 0.5f))
        assertEquals(4, AreaOutline.hull(square).size)
        assertTrue(AreaOutline.contains(AreaOutline.hull(square), Coord2D(0.5f, 0.5f)))
        assertFalse(AreaOutline.contains(AreaOutline.hull(square), Coord2D(1.5f, 0.5f)))
    }

    @Test
    fun kindsAndAreasAreSavedWithTheScan() {
        val scan =
            WallScan(
                emptyList(),
                emptyList(),
                emptyList(),
                listOf(PenLine(stroke(along(1f, 0f)), LineKind.STEP)),
                emptyList(),
                null,
                areas = listOf(ScanArea(Sediment.MUD, along(0f, -1f))),
            )
        val record = WallScanRecord("1", scan)
        record.review.removedAreas += 0

        val back = WallScanStore.read(WallScanStore.write(record), emptyList())

        assertEquals(LineKind.STEP, back.scan.penLines.single().kind)
        assertEquals(Sediment.MUD, back.scan.areas.single().sediment)
        assertEquals(150, back.scan.areas.single().hits.size)
        assertEquals(setOf(0), back.review.removedAreas)
    }

    @Test
    fun aLineSavedBeforeKindsKeepsItsColourAsAKind() {
        val json =
            WallScanStore.write(
                WallScanRecord("1", WallScan(emptyList(), emptyList(), emptyList(), listOf(PenLine(stroke(along(1f, 0f)), Colour.BLUE)), emptyList(), null)),
            ).replace("\"kind\": \"WATER\",", "")

        assertEquals(LineKind.WATER, WallScanStore.read(json, emptyList()).scan.penLines.single().kind)
    }

    @Test
    fun lineAndAreaTypesSurviveTheSketchFileAndAnEdit() {
        val survey = TestSurveys.createStraightNorth()
        val path = PathDetail(listOf(Coord2D(0f, 0f), Coord2D(2f, 0f)), Colour.GREY)
        path.lineType = "rock-border"
        path.areaType = "blocks"
        survey.planSketch.pathDetails.add(path)

        val back = SketchJson.parse(SketchJson.write(survey.planSketch, "Cave"), survey).pathDetails.single()
        val moved = back.translate(Coord2D(1f, 1f))

        assertEquals("rock-border", moved.lineType)
        assertEquals("blocks", moved.areaType)
        val plain = SketchJson.parse(SketchJson.write(TestSurveys.createStraightNorth().planSketch.also {
            it.pathDetails.add(PathDetail(listOf(Coord2D(0f, 0f), Coord2D(1f, 0f)), Colour.BLACK))
        }, "Cave"), survey).pathDetails.single()
        assertNull(plain.lineType)
    }

    @Test
    fun theTherionScrapCarriesScanLinesAndAreasButNotHandDrawing() {
        val survey = TestSurveys.createStraightNorth()
        survey.planSketch.pathDetails.add(PathDetail(listOf(Coord2D(0f, 0f), Coord2D(1f, 1f)), Colour.BLACK))
        val hits = List(100) { i -> Coord3D(1f + (i % 10) * 0.1f, (i / 10) * 0.1f, -1f) }
        draw(
            survey,
            listOf(PenLine(stroke(along(1.5f, 0f)), LineKind.WALL), PenLine(stroke(along(-1.5f, 0f)), LineKind.STEP)),
            listOf(ScanArea(Sediment.PEBBLES, hits)),
        )

        val commands = Th2Exporter.typedLines(survey.planSketch, 1f)
        val text = commands.joinToString("\n")

        assertTrue(text.contains("line wall\n"), text)
        assertTrue(text.contains("line floor-step\n"), text)
        assertTrue(text.contains("line border -subtype invisible -id scan_area_1 -close on"), text)
        assertTrue(text.contains("area pebbles\n  scan_area_1\nendarea"), text)
        assertEquals(3, text.split("endline").size - 1, "the hand-drawn stroke stays out")
    }
}
