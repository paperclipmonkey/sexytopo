package org.hwyl.sexytopo.shared.model.sketch

import org.hwyl.sexytopo.shared.math.getDistanceFromLine
import org.hwyl.sexytopo.shared.model.graph.Coord2D

/**
 * The sketch model uses no platform graphics types at all: a path is a list of [Coord2D] in survey
 * space (metres, never pixels) and a colour is a packed RGB int.
 */

/**
 * In dark mode black ink is drawn white.
 *
 * A property of the colour rather than of the thing drawn in it, so a toolbar swatch can show what
 * the brush will actually put on the page.
 */
fun Colour.forDarkMode(isDarkModeActive: Boolean): Colour =
    if (isDarkModeActive && this == Colour.BLACK) Colour.WHITE else this

abstract class SketchDetail(val colour: Colour) {

    /**
     * The wall scan that drew this, by its id, or null for anything drawn by hand.
     *
     * A scan's drawing is rebuilt whenever its placement or smoothing is changed in review, and
     * the rebuild must take out what the scan drew before and nothing else. The sketch has no
     * layers, so each generated detail carries the id of the scan that made it.
     *
     * It is carried by translate and scale and by an eraser's fragments, so a generated line that
     * has been moved or partly rubbed out is still the scan's, and the next rebuild replaces it
     * whole. The other way round, the edited pieces would be left behind and the rebuild would draw
     * the line again beside them: two walls, one of them with a gap in it. So editing a scan's
     * drawing is for after its review is finished; review says so.
     */
    var scanId: String? = null

    fun getDrawColour(isDarkModeActive: Boolean): Colour = colour.forDarkMode(isDarkModeActive)

    abstract fun getDistanceFrom(point: Coord2D): Float

    abstract fun translate(translation: Coord2D): SketchDetail

    abstract fun scale(scale: Float): SketchDetail
}

class PathDetail(path: List<Coord2D>, colour: Colour) : SketchDetail(colour) {

    /**
     * Therion's line type for this stroke, such as `wall` or `rock-border`, when it was drawn as
     * one: a wall scan's pen lines are. Null for ordinary hand drawing, which the Therion export
     * leaves to the tracing image as it always has. Carried by edits, as [scanId] is.
     */
    var lineType: String? = null

    /** Therion's area type, such as `sand`, when this stroke outlines an area; else null. */
    var areaType: String? = null

    private fun carry(to: PathDetail): PathDetail {
        to.scanId = scanId
        to.lineType = lineType
        to.areaType = areaType
        return to
    }

    constructor(start: Coord2D, colour: Colour) : this(listOf(start), colour)

    private val points: MutableList<Coord2D> = path.toMutableList()

    val path: List<Coord2D>
        get() = points

    fun lineTo(point: Coord2D) {
        points.add(point)
    }

    override fun getDistanceFrom(point: Coord2D): Float {
        var minDistance = Float.MAX_VALUE
        for (i in 0 until points.size - 1) {
            minDistance = minOf(minDistance, getDistanceFromLine(point, points[i], points[i + 1]))
        }
        return minDistance
    }

    override fun translate(translation: Coord2D): PathDetail =
        carry(PathDetail(points.map { it + translation }, colour))

    override fun scale(scale: Float): PathDetail =
        carry(PathDetail(points.map { it.scale(scale) }, colour))

    /**
     * Erasing splits a path rather than deleting it: the fragments that survive are the runs of
     * the polyline further than [radius] from the eraser.
     */
    fun getPathFragmentsOutsideRadius(targetPoint: Coord2D, radius: Float): List<PathDetail> {
        val fragments = mutableListOf<PathDetail>()
        var currentLine = mutableListOf<Coord2D>()

        for (currentPoint in points) {
            if (currentLine.isEmpty()) {
                currentLine.add(currentPoint)
                continue
            }
            val lastPoint = currentLine[currentLine.size - 1]
            val distance = getDistanceFromLine(targetPoint, lastPoint, currentPoint)
            if (distance < radius) {
                if (currentLine.size > 1) {
                    fragments.add(carry(PathDetail(currentLine, colour)))
                }
                currentLine = mutableListOf()
            }
            currentLine.add(currentPoint)
        }

        if (currentLine.size > 1) {
            fragments.add(carry(PathDetail(currentLine, colour)))
        }
        return fragments
    }
}

class SymbolDetail(
    val position: Coord2D,
    val symbolName: String,
    val size: Float,
    val angle: Float,
    colour: Colour,
) : SketchDetail(colour) {

    override fun getDistanceFrom(point: Coord2D): Float =
        org.hwyl.sexytopo.shared.math.getDistance(position, point)

    override fun translate(translation: Coord2D): SymbolDetail =
        SymbolDetail(position + translation, symbolName, size, angle, colour).also { it.scanId = scanId }

    /**
     * Grows the stamp but leaves it where it is — deliberately, not a bug. Scaling the position too
     * would be right if `scale` meant "zoom the whole sketch about the origin", but its callers mean
     * "make the marks bigger", so moving them would drag every symbol away from the passage it
     * annotates.
     */
    override fun scale(scale: Float): SymbolDetail =
        SymbolDetail(position, symbolName, size * scale, angle, colour).also { it.scanId = scanId }
}

class TextDetail(
    val position: Coord2D,
    val text: String,
    val size: Float,
    colour: Colour,
) : SketchDetail(colour) {

    override fun getDistanceFrom(point: Coord2D): Float =
        org.hwyl.sexytopo.shared.math.getDistance(position, point)

    override fun translate(translation: Coord2D): TextDetail =
        TextDetail(position + translation, text, size, colour)

    /** Grows the lettering in place; see [SymbolDetail.scale] for why the position is untouched. */
    override fun scale(scale: Float): TextDetail =
        TextDetail(position, text, size * scale, colour)
}

/**
 * A photograph pinned to the sketch.
 *
 * Only the id of the picture is held here: the image itself lives beside the survey's other files
 * as `<surveyName>.photo-<photoId>.jpg` (see PhotoStore), so a sketch stays small and wholly
 * text-serialisable however many photographs hang off it, and a pin can be undone without touching
 * the file on disc.
 *
 * Otherwise this is a stamp with a picture on it, and behaves exactly like [SymbolDetail].
 */
class PhotoDetail(
    val position: Coord2D,
    val photoId: String,
    val size: Float,
    val angle: Float,
    val caption: String,
    colour: Colour,
) : SketchDetail(colour) {

    override fun getDistanceFrom(point: Coord2D): Float =
        org.hwyl.sexytopo.shared.math.getDistance(position, point)

    override fun translate(translation: Coord2D): PhotoDetail =
        PhotoDetail(position + translation, photoId, size, angle, caption, colour)

    /** Grows the pin in place; see [SymbolDetail.scale] for why the position is untouched. */
    override fun scale(scale: Float): PhotoDetail =
        PhotoDetail(position, photoId, size * scale, angle, caption, colour)
}

class Sketch {

    var pathDetails: MutableList<PathDetail> = mutableListOf()
    var symbolDetails: MutableList<SymbolDetail> = mutableListOf()
    var textDetails: MutableList<TextDetail> = mutableListOf()
    var photoDetails: MutableList<PhotoDetail> = mutableListOf()
    var crossSectionDetails: MutableList<CrossSectionDetail> = mutableListOf()

    /** How much bigger than life a cross-section is drawn. */
    var crossSectionScale: Float = 1f

    var activeColour: Colour = Colour.BLACK

    /**
     * A working copy: new lists, the same details.
     *
     * Shallow copies are fine because editing a sketch adds, removes or replaces details in the
     * list rather than mutating a detail in place. (`PathDetail.lineTo` is the exception, and it is
     * only ever called on a path the editor is still drawing, which by definition is not in a copy
     * taken beforehand.)
     */
    fun copy(): Sketch {
        val copy = Sketch()
        copy.pathDetails = pathDetails.toMutableList()
        copy.symbolDetails = symbolDetails.toMutableList()
        copy.textDetails = textDetails.toMutableList()
        copy.photoDetails = photoDetails.toMutableList()
        copy.crossSectionDetails = crossSectionDetails.toMutableList()
        copy.crossSectionScale = crossSectionScale
        copy.activeColour = activeColour
        return copy
    }

    /**
     * Everything in this sketch scaled about the origin, and everything in it moved.
     *
     * Cross-sections themselves are carried across unchanged, and do not nest anyway.
     */
    fun scale(factor: Float): Sketch {
        val scaled = Sketch()
        scaled.pathDetails = pathDetails.map { it.scale(factor) }.toMutableList()
        scaled.symbolDetails = symbolDetails.map { it.scale(factor) }.toMutableList()
        scaled.textDetails = textDetails.map { it.scale(factor) }.toMutableList()
        scaled.photoDetails = photoDetails.map { it.scale(factor) }.toMutableList()
        scaled.crossSectionDetails = crossSectionDetails.toMutableList()
        scaled.crossSectionScale = crossSectionScale
        scaled.activeColour = activeColour
        return scaled
    }

    fun translate(translation: Coord2D): Sketch {
        val moved = Sketch()
        moved.pathDetails = pathDetails.map { it.translate(translation) }.toMutableList()
        moved.symbolDetails = symbolDetails.map { it.translate(translation) }.toMutableList()
        moved.textDetails = textDetails.map { it.translate(translation) }.toMutableList()
        moved.photoDetails = photoDetails.map { it.translate(translation) }.toMutableList()
        moved.crossSectionDetails =
            crossSectionDetails.map { it.translate(translation) }.toMutableList()
        moved.crossSectionScale = crossSectionScale
        moved.activeColour = activeColour
        return moved
    }

    fun startNewPath(start: Coord2D, colour: Colour = activeColour): PathDetail {
        val path = PathDetail(start, colour)
        pathDetails.add(path)
        return path
    }

    fun addSymbolDetail(
        position: Coord2D,
        symbolName: String,
        size: Float,
        angle: Float,
        colour: Colour = activeColour,
    ): SymbolDetail {
        val detail = SymbolDetail(position, symbolName, size, angle, colour)
        symbolDetails.add(detail)
        return detail
    }

    fun addTextDetail(
        position: Coord2D,
        text: String,
        size: Float,
        colour: Colour = activeColour,
    ): TextDetail {
        val detail = TextDetail(position, text, size, colour)
        textDetails.add(detail)
        return detail
    }

    fun addPhotoDetail(
        position: Coord2D,
        photoId: String,
        size: Float,
        angle: Float,
        caption: String = "",
        colour: Colour = activeColour,
    ): PhotoDetail {
        val detail = PhotoDetail(position, photoId, size, angle, caption, colour)
        photoDetails.add(detail)
        return detail
    }

    fun addCrossSection(crossSection: CrossSection, position: Coord2D): CrossSectionDetail {
        val detail = CrossSectionDetail(position, crossSection)
        crossSectionDetails.add(detail)
        return detail
    }

    fun isEmpty(): Boolean =
        pathDetails.isEmpty() &&
            symbolDetails.isEmpty() &&
            textDetails.isEmpty() &&
            photoDetails.isEmpty() &&
            crossSectionDetails.isEmpty()
}
