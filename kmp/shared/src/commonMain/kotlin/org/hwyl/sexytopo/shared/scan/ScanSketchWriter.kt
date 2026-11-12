package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.graph.Projection2D
import org.hwyl.sexytopo.shared.model.sketch.Colour
import org.hwyl.sexytopo.shared.model.sketch.PathDetail
import org.hwyl.sexytopo.shared.model.sketch.SketchDetail
import org.hwyl.sexytopo.shared.model.sketch.Symbol
import org.hwyl.sexytopo.shared.model.survey.Survey
import org.hwyl.sexytopo.shared.sketch.colourForSymbol

/**
 * A symbol the surveyor stamped on the rock: which one, where the crosshair met the rock, in the
 * scan's frame, and for a directional symbol such as water flow, which way it points as a bearing
 * in the scan's frame.
 */
class SymbolStamp(val symbol: Symbol, val inScan: Coord3D, val bearingInScan: Float = 0f)

/** A pen sweep and what it is a line of; see [LineKind]. */
class PenLine(
    val stroke: PenStroke,
    val kind: LineKind,
    /**
     * Which drawing the line was drawn for: the scanner draws in plan or in elevation, and a wall
     * line goes on whichever it was drawn in. Null for a line from before that, which goes where
     * its kind says, so a floor line saved then still lands on the elevation.
     */
    val view: DrawnOn? = null,
) {
    /** A line from before kinds: blue was water, anything else a wall. */
    constructor(stroke: PenStroke, colour: Colour) : this(stroke, LineKind.ofOld(colour))

    val colour: Colour get() = kind.colour

    /** A step or pitch line on the plan, which is put on the rock's edge where there is one. */
    val snapsToEdge: Boolean
        get() = (kind == LineKind.STEP || kind == LineKind.PITCH) && goesOn(Projection2D.PLAN) && !goesOn(Projection2D.EXTENDED_ELEVATION)

    fun goesOn(projection: Projection2D): Boolean =
        view?.let { it.projection == projection }
            ?: if (projection == Projection2D.PLAN) kind.onPlan else kind.onElevation
}

/** The two drawings the scanner draws in. */
enum class DrawnOn(val projection: Projection2D) {
    PLAN(Projection2D.PLAN),
    ELEVATION(Projection2D.EXTENDED_ELEVATION),
}

/**
 * What a scan has put into a survey's sketches, so it can be taken out again.
 *
 * Generated content is not hand drawing. When the placement is corrected, or the smoothing
 * changed in review, everything the scan drew is rebuilt; a hand-drawn stroke must survive that.
 * The sketch model has no layers, so instead the scan remembers exactly which details it added,
 * by identity, and removes only those.
 */
class DerivedContent internal constructor(
    internal val plan: List<SketchDetail>,
    internal val elevation: List<SketchDetail>,
) {
    val size: Int get() = plan.size + elevation.size

    companion object {
        val NONE = DerivedContent(emptyList(), emptyList())
    }
}

/**
 * Drawing a placed scan into the survey: pen lines and generated walls as strokes, stamps as
 * symbols, on both the plan and the extended elevation.
 *
 * A symbol goes on the elevation too, where its point falls when unrolled, because that is where
 * a drawer would look for it; its direction there is meaningless and is dropped.
 */
object ScanSketchWriter {

    /**
     * How big a stamped symbol is drawn, in metres. A symbol stamped by hand is 25 dp across at
     * whatever zoom the surveyor is drawing at, which at the zoom a passage is drawn at is about
     * half a metre. This was the demo cave's 2.5 m, sized for a whole cave on one screen, and on
     * a first real scan of a house every symbol came out bigger than the room it was in.
     */
    const val SYMBOL_SIZE_METRES = 0.5f

    /** An area's fill symbols are smaller than a stamp: a pattern rather than a feature. */
    const val FILL_SIZE_METRES = 0.3f

    /** The Therion line an area is bounded by: there to be the area's edge, not drawn itself. */
    const val AREA_BORDER = "border -subtype invisible"

    /**
     * Replaces whatever [previous] drew with what the scan draws now, and returns what that is.
     *
     * [walls] are generated wall lines already in survey coordinates; pen lines and stamps are in
     * the scan's frame and are placed here with [placement].
     */
    fun write(
        survey: Survey,
        frame: SurveyFrame,
        placement: ScanPlacement,
        penLines: List<PenLine>,
        stamps: List<SymbolStamp>,
        walls: List<List<Coord3D>> = emptyList(),
        wallColour: Colour = Colour.BLACK,
        previous: DerivedContent = DerivedContent.NONE,
        scanId: String? = null,
    ): DerivedContent {
        remove(survey, previous)
        return draw(
            survey,
            frame,
            placement,
            penLines.map { it.stroke.line() to it },
            stamps,
            walls,
            wallColour,
            scanId,
        )
    }

    /**
     * Draws a placed scan: [lines] are already smoothed and in the scan's frame, each with its
     * pen line, which says its kind, its colour and which of the plan and elevation it goes on; [walls] are in
     * survey coordinates. Everything drawn carries [scanId], so it can be found and taken out
     * again after the survey has been saved and opened, and every line its Therion type.
     */
    fun draw(
        survey: Survey,
        frame: SurveyFrame,
        placement: ScanPlacement,
        lines: List<Pair<List<Coord3D>, PenLine>>,
        stamps: List<SymbolStamp>,
        walls: List<List<Coord3D>> = emptyList(),
        wallColour: Colour = Colour.BLACK,
        scanId: String? = null,
        /**
         * Roof and floor lines in survey coordinates, drawn on the elevation only, as [walls] are
         * drawn on the plan only: each is what its own view can show of the passage.
         */
        roofAndFloor: List<List<Coord3D>> = emptyList(),
        areas: List<ScanArea> = emptyList(),
        /**
         * The scan's rock, placed: a step or pitch line drawn on the plan is put on the edge in it
         * that it was swept along, and typed by how far it drops; see LipSnap.
         */
        rock: PointGrid? = null,
    ): DerivedContent {
        val plan = mutableListOf<SketchDetail>()
        val elevation = mutableListOf<SketchDetail>()
        val both = listOf(Projection2D.PLAN to plan, Projection2D.EXTENDED_ELEVATION to elevation)

        fun drawLine(
            points: List<Coord3D>,
            colour: Colour,
            onto: List<Pair<Projection2D, MutableList<SketchDetail>>> = both,
            lineType: String? = null,
            closed: Boolean = false,
        ) {
            for ((projection, added) in onto) {
                val sketch = survey.getSketch(projection)
                for (stroke in frame.toStrokes(points, projection)) {
                    val drawn = if (closed && stroke.size >= 3) stroke + stroke.first() else stroke
                    val detail = PathDetail(drawn, colour)
                    detail.scanId = scanId
                    detail.lineType = lineType
                    sketch.pathDetails.add(detail)
                    added.add(detail)
                }
            }
        }

        for ((line, pen) in lines) {
            val onto = both.filter { (projection, _) -> pen.goesOn(projection) }
            val kind = pen.kind
            val placed = line.map { placement.place(it) }
            val snapped =
                if (rock != null && pen.snapsToEdge) LipSnap.snap(placed, rock) else null
            if (snapped != null) {
                drawLine(snapped.line, kind.sketchColour, onto, snapped.therion)
            } else {
                drawLine(placed, kind.sketchColour, onto, kind.therion, kind.closed)
            }
        }
        for (wall in walls) drawLine(wall, wallColour, both.take(1), LineKind.WALL.therion)
        for (line in roofAndFloor) drawLine(line, wallColour, both.drop(1), LineKind.WALL.therion)

        // A painted area: its outlines on the plan, closed, as Therion's border of that area, with
        // its sediment's symbol stamped across each as a fill pattern. The fill is for the
        // sketch: Therion draws the area's own pattern, so the export leaves it out.
        val planSketch = survey.getSketch(Projection2D.PLAN)
        for (area in areas) {
            for (outline in AreaOutline.outlines(area.hits.map { frame.toPlan(placement.place(it)) })) {
                val border = PathDetail(outline + outline.first(), area.sediment.colour)
                border.scanId = scanId
                border.lineType = AREA_BORDER
                border.areaType = area.sediment.therionArea
                planSketch.pathDetails.add(border)
                plan.add(border)
                val fill = area.sediment.fill ?: continue
                for (at in AreaOutline.fillPoints(outline)) {
                    val stamp = planSketch.addSymbolDetail(at, fill.therionName, FILL_SIZE_METRES, 0f, area.sediment.colour)
                    stamp.scanId = scanId
                    plan.add(stamp)
                }
            }
        }

        for (stamp in stamps) {
            val point = placement.place(stamp.inScan)
            val name = stamp.symbol.therionName
            val colour = colourForSymbol(name, Colour.BLACK, blueWater = true)
            val angle =
                if (stamp.symbol.isDirectional) {
                    (stamp.bearingInScan + placement.headingDegrees) % 360
                } else {
                    0f
                }
            val onPlan =
                survey
                    .getSketch(Projection2D.PLAN)
                    .addSymbolDetail(frame.toPlan(point), name, SYMBOL_SIZE_METRES, angle, colour)
            onPlan.scanId = scanId
            plan.add(onPlan)
            frame.toExtendedElevation(point)?.let { position ->
                val onElevation =
                    survey
                        .getSketch(Projection2D.EXTENDED_ELEVATION)
                        .addSymbolDetail(position, name, SYMBOL_SIZE_METRES, 0f, colour)
                onElevation.scanId = scanId
                elevation.add(onElevation)
            }
        }

        return DerivedContent(plan, elevation)
    }

    /** Takes out of the sketches exactly what [content] put in, and nothing a surveyor drew. */
    fun remove(survey: Survey, content: DerivedContent) {
        removeFrom(survey, Projection2D.PLAN, content.plan)
        removeFrom(survey, Projection2D.EXTENDED_ELEVATION, content.elevation)
    }

    /**
     * Takes out everything scan [scanId] drew, on both sketches, by the id each detail carries.
     * Returns how many details went. Works on a survey just opened from disk, where the
     * [DerivedContent] the drawing was made with is long gone.
     */
    fun removeScan(survey: Survey, scanId: String): Int {
        var removed = 0
        for (projection in listOf(Projection2D.PLAN, Projection2D.EXTENDED_ELEVATION)) {
            val sketch = survey.getSketch(projection)
            val before = sketch.pathDetails.size + sketch.symbolDetails.size + sketch.crossSectionDetails.size + sketch.textDetails.size
            sketch.pathDetails.removeAll { it.scanId == scanId }
            sketch.symbolDetails.removeAll { it.scanId == scanId }
            sketch.crossSectionDetails.removeAll { it.scanId == scanId }
            sketch.textDetails.removeAll { it.scanId == scanId }
            removed += before - (sketch.pathDetails.size + sketch.symbolDetails.size + sketch.crossSectionDetails.size + sketch.textDetails.size)
        }
        return removed
    }

    /** How many details on either sketch scan [scanId] drew. */
    fun countDrawnBy(survey: Survey, scanId: String): Int =
        listOf(Projection2D.PLAN, Projection2D.EXTENDED_ELEVATION).sumOf { projection ->
            val sketch = survey.getSketch(projection)
            sketch.pathDetails.count { it.scanId == scanId } +
                sketch.symbolDetails.count { it.scanId == scanId } +
                sketch.crossSectionDetails.count { it.scanId == scanId } +
                sketch.textDetails.count { it.scanId == scanId }
        }

    private fun removeFrom(survey: Survey, projection: Projection2D, details: List<SketchDetail>) {
        if (details.isEmpty()) return
        // Sketch details do not override equals, so a set of them is a set of identities: a
        // hand-drawn stroke with the same points as a generated one is still kept.
        val generated = details.toHashSet()
        val sketch = survey.getSketch(projection)
        sketch.pathDetails.removeAll { it in generated }
        sketch.symbolDetails.removeAll { it in generated }
    }
}
