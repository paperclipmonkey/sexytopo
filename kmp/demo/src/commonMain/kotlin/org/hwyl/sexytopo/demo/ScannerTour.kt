package org.hwyl.sexytopo.demo

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A short illustrated tour of the wall scanner: how to scan, what to draw, stamp and paint, and
 * what is made from it afterwards.
 *
 * Shown before the scanner opens whenever it has pages the surveyor hasn't seen: all of them the
 * first time, and after that only the pages added or changed since. Each page says in [Page.since]
 * which version of the tour it last changed in; a change to how the scanner is used goes with a
 * new or reworded page and [CURRENT] raised to its version, so whoever opens the scanner next is
 * shown just that. The whole tour is in Tools, Wall scans, and behind the scanner's ? button.
 */
object ScannerTour {

    /** The pictures, each a few seconds' loop of what the page describes. */
    enum class Picture { WALLS, LEGS, MARK, CROSSHAIR, SECTION, EDGES, PAINT, AFTER }

    class Page(val title: String, val body: String, val picture: Picture, val since: Int)

    val PAGES: List<Page> =
        listOf(
            Page(
                "Scan the walls as you go",
                "The lidar records the rock all the time the scanner is open. Walk each leg slowly, " +
                    "rock lit and between one and five metres away, and point the phone at the walls at " +
                    "their widest. The map fills in grey where rock has been seen, and draws the walls round " +
                    "you as it goes. Orange is a side of the passage not yet seen: point the phone there " +
                    "before you move on. If the status turns red, stop and hold still on lit rock.",
                Picture.WALLS,
                since = 3,
            ),
            Page(
                "Legs coming in",
                "Shoot legs on the instrument as usual. Each new station appears on the scanner's map, " +
                    "and splays show as faint red lines. The chooser stays on the station you are at: as you " +
                    "walk, it follows you to the nearest one; < and > choose another. A station can be marked " +
                    "before its leg is shot: choose \"not shot yet\", and the scan is placed when the leg " +
                    "arrives. Pinch the map, or + and -, to see further.",
                Picture.LEGS,
                since = 2,
            ),
            Page(
                "Marking stations",
                "Put the yellow ring on the station's mark and tap Aim, or put the phone's bottom-left " +
                    "corner on it and tap Touch corner. A station sticker in view marks itself. The first time " +
                    "a sticker is seen it takes the station chosen, but only if it fits the stations already " +
                    "marked; if it doesn't, the phone buzzes once and asks which it is on, and a sticker paired " +
                    "wrongly before can be freed there. An aimed or touched mark that fits another station " +
                    "better is asked about the same way. Mark each station as you arrive and again as you leave: " +
                    "the difference says how far the phone has drifted. On tippex, turn on Auto and just mark.",
                Picture.MARK,
                since = 2,
            ),
            Page(
                "The crosshair says what it can see",
                "Green and solid: a good reading, mark away. Orange and dashed: patchy rock, an edge, or " +
                    "half out of range; a mark may be a few centimetres out. Red with short dashes: nothing " +
                    "in range to measure. Aim at rock nearer or better lit before marking.",
                Picture.CROSSHAIR,
                since = 1,
            ),
            Page(
                "Scan round each station",
                "At each station, turn slowly on the spot, floor to roof and wall to wall. That slice of " +
                    "rock becomes the station's cross-section on the drawing. It is only drawn where the rock " +
                    "closes all the way round, so a slice with the roof or a wall missed is left for you.",
                Picture.SECTION,
                since = 1,
            ),
            Page(
                "Draw only the edges worth showing",
                "The walls draw themselves. What a drawn survey shows inside them is a choice, so make it " +
                    "underground: choose Step or Pitch and sweep roughly along a ledge, climb or pitch edge, " +
                    "from above or below. The line moves onto the lip in the rock, its ticks go on the low " +
                    "side, and the drop it measures makes it a border, a floor step or a pit. Boulder is for " +
                    "a single big block.",
                Picture.EDGES,
                since = 1,
            ),
            Page(
                "Paint the floor, stamp the features",
                "Choose a sediment and hold to paint boulder floors, sand, mud, pebbles and pools: sweep " +
                    "over them and the patch is outlined as you painted it. Tap a symbol to stamp flowstone, " +
                    "stalactites, water flow and the like where they are. Leave out each small rock: a survey " +
                    "shows the pattern of a floor, not every stone.",
                Picture.PAINT,
                since = 1,
            ),
            Page(
                "After the trip",
                "Tools, Wall scans: step through each leg and check it sits right. Then Draw passage from " +
                    "rock draws the walls, ? where the passage goes on unseen, and the cross-sections. Your " +
                    "swept edges, painted areas and stamps are already on the drawing. Floor contours and " +
                    "the steps the rock suggests go behind, in colour, to trace from. Export for Therion and " +
                    "tidy it in xTherion, with the contours behind the scrap.",
                Picture.AFTER,
                since = 1,
            ),
        )

    /** The tour's version: the highest any page has. */
    val CURRENT: Int = PAGES.maxOf { it.since }

    /** The pages to show someone who last saw version [seen]: those since, or none. */
    fun newSince(seen: Int, pages: List<Page> = PAGES): List<Page> = pages.filter { it.since > seen }
}

/**
 * The tour as a dialog over the app: [pages] one at a time, with Back, Next and Skip. [whatsNew]
 * says it is showing what changed rather than the whole tour. [animate] is off in tests, where a
 * picture that never stops moving would never let the screen settle.
 */
@Composable
fun ScannerTourDialog(
    pages: List<ScannerTour.Page>,
    whatsNew: Boolean,
    onDone: () -> Unit,
    animate: Boolean = true,
) {
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ScannerTourContent(pages, whatsNew, onDone, animate, Modifier.padding(16.dp).widthIn(max = 560.dp))
    }
}

/** The tour itself, for a dialog in the app or a screen of its own over the scanner. */
@Composable
fun ScannerTourContent(
    pages: List<ScannerTour.Page>,
    whatsNew: Boolean,
    onDone: () -> Unit,
    animate: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var index by remember(pages) { mutableIntStateOf(0) }
    val page = pages.getOrNull(index) ?: return
    val last = index == pages.lastIndex
    Surface(
        modifier = modifier.testTag("scanner-tour"),
        shape = RoundedCornerShape(12.dp),
        color = TOUR_BACKGROUND,
        contentColor = Color.White,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (whatsNew) Strings.tourWhatsNew else Strings.tourTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = TOUR_ACCENT,
                )
                Spacer(Modifier.weight(1f))
                Text(Strings.tourPageOf(index + 1, pages.size), style = MaterialTheme.typography.labelMedium, color = Color.LightGray)
            }
            Spacer(Modifier.height(8.dp))
            TourPicture(
                page.picture,
                animate,
                Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(8.dp)).background(PICTURE_BACKGROUND)
                    .testTag("scanner-tour-picture-${page.picture.name.lowercase()}"),
            )
            Spacer(Modifier.height(12.dp))
            Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                Text(page.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("scanner-tour-title"))
                Spacer(Modifier.height(6.dp))
                Text(page.body, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!last) {
                    TextButton(onClick = onDone, modifier = Modifier.testTag("scanner-tour-skip")) { Text(Strings.tourSkip, color = Color.LightGray) }
                }
                Spacer(Modifier.weight(1f))
                if (index > 0) {
                    TextButton(onClick = { index-- }, modifier = Modifier.testTag("scanner-tour-back")) { Text(Strings.tourBack, color = Color.White) }
                }
                Button(
                    onClick = { if (last) onDone() else index++ },
                    modifier = Modifier.testTag(if (last) "scanner-tour-done" else "scanner-tour-next"),
                ) { Text(if (last) Strings.tourDone else Strings.tourNext) }
            }
        }
    }
}

private val TOUR_BACKGROUND = Color(0xFF202124)
private val TOUR_ACCENT = Color(0xFFFFD54F)
private val PICTURE_BACKGROUND = Color(0xFF111214)
private val ROCK = Color(0xFF8D8D8D)
private val WALL = Color(0xFFEDEDED)
private val WALK = Color(0xFFFFD54F)
private val LEG = Color(0xFFE57373)
private val GOOD = Color(0xFF66BB6A)
private val PATCHY = Color(0xFFFFA726)
private val NOTHING = Color(0xFFEF5350)
private val SEDIMENT = Color(0xFFA1887F)
private val WATER = Color(0xFF64B5F6)

/** How long one loop of a picture takes. */
private const val LOOP_MILLIS = 5000

@Composable
private fun TourPicture(picture: ScannerTour.Picture, animate: Boolean, modifier: Modifier) {
    val t =
        if (animate) {
            val transition = rememberInfiniteTransition()
            val value by transition.animateFloat(
                0f,
                1f,
                infiniteRepeatable(tween(LOOP_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            )
            value
        } else {
            // A still: the end of the loop, where everything has happened.
            1f
        }
    TourPictureAt(picture, t, modifier)
}

/** A picture at one moment of its loop, [t] from 0 to 1. */
@Composable
internal fun TourPictureAt(picture: ScannerTour.Picture, t: Float, modifier: Modifier) {
    Canvas(modifier) {
        val box = Box(this)
        when (picture) {
            ScannerTour.Picture.WALLS -> box.walls(t)
            ScannerTour.Picture.LEGS -> box.legs(t)
            ScannerTour.Picture.MARK -> box.mark(t)
            ScannerTour.Picture.CROSSHAIR -> box.crosshairs()
            ScannerTour.Picture.SECTION -> box.section(t)
            ScannerTour.Picture.EDGES -> box.edges(t)
            ScannerTour.Picture.PAINT -> box.paint(t)
            ScannerTour.Picture.AFTER -> box.after(t)
        }
    }
}

/**
 * Drawing in a picture's own units: twelve across and six down, whatever the size on screen, so
 * a picture is written once in numbers a person can picture.
 */
private class Box(val scope: DrawScope) {
    val unit = minOf(scope.size.width / 12f, scope.size.height / 6f)
    val left = (scope.size.width - unit * 12f) / 2

    fun p(x: Float, y: Float) = Offset(left + x * unit, y * unit)

    fun line(points: List<Pair<Float, Float>>, colour: Color, width: Float = 2f, dashes: FloatArray? = null) {
        if (points.size < 2) return
        val path = Path()
        points.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(p(x, y).x, p(x, y).y) else path.lineTo(p(x, y).x, p(x, y).y) }
        scope.drawPath(path, colour, style = Stroke(width * scope.density, pathEffect = dashes?.let { PathEffect.dashPathEffect(it.map { d -> d * scope.density }.toFloatArray()) }))
    }

    fun dot(x: Float, y: Float, colour: Color, radius: Float = 2f) = scope.drawCircle(colour, radius * scope.density, p(x, y))

    fun ring(x: Float, y: Float, colour: Color, radius: Float = 0.5f, dashes: FloatArray? = null, width: Float = 2.5f) {
        scope.drawCircle(
            colour,
            radius * unit,
            p(x, y),
            style = Stroke(width * scope.density, pathEffect = dashes?.let { PathEffect.dashPathEffect(it.map { d -> d * scope.density }.toFloatArray()) }),
        )
    }

    fun disc(x: Float, y: Float, colour: Color, radius: Float) = scope.drawCircle(colour, radius * unit, p(x, y))

    /** A passage running across the picture, its walls wandering a little. */
    fun north(x: Float) = 1.2f + 0.35f * sin(x * 1.3f)

    fun south(x: Float) = 4.8f + 0.3f * sin(x * 0.9f + 1f)

    fun along(from: Float, to: Float, f: (Float) -> Float, step: Float = 0.1f): List<Pair<Float, Float>> {
        val out = mutableListOf<Pair<Float, Float>>()
        var x = from
        while (x <= to + 1e-3f) {
            out += x to f(x)
            x += step
        }
        return out
    }

    /** The phone walks the passage; the rock it has seen fills in behind and ahead of it. */
    fun walls(t: Float) {
        val phone = 0.5f + 11f * t
        val reach = 4f
        val seen = minOf(12f, phone + reach)
        // A stretch of north wall behind a corner, passed without looking: seen only at the end.
        fun hidden(x: Float) = x in 6.5f..8f && t < 0.97f
        // The floor seen, filled in grey as the phone goes.
        var x = 0f
        while (x <= seen) {
            line(listOf(x to north(x), x to south(x)), ROCK.copy(alpha = 0.18f), 3f)
            x += 0.1f
        }
        x = 0f
        while (x <= seen) {
            for (k in 0..2) {
                if (!hidden(x)) dot(x, north(x) - k * 0.12f, ROCK, 1.6f)
                dot(x, south(x) + k * 0.12f, ROCK, 1.6f)
            }
            x += 0.15f
        }
        line(along(0f, 12f, { 3f + 0.2f * sin(it) }), WALK.copy(alpha = 0.35f), 1.5f, floatArrayOf(4f, 4f))
        val y = 3f + 0.2f * sin(phone)
        // What the lidar sees from here: both walls, a few metres either way.
        for (side in listOf(north(phone + 1f), south(phone + 1f))) line(listOf(phone to y, phone + 1.5f to side), WALK.copy(alpha = 0.5f), 1f)
        // The walls, drawn round the phone as it goes; the side not seen orange.
        val behind = maxOf(0f, phone - 1f)
        line(along(0f, minOf(behind, 6.5f), ::north), WALL, 2f)
        if (behind > 8f) line(along(8f, behind, ::north), WALL, 2f)
        if (behind > 6.5f) {
            val gap = along(6.5f, minOf(behind, 8f), ::north)
            if (t < 0.97f) line(gap, PATCHY, 2.5f, floatArrayOf(5f, 4f)) else line(gap, WALL, 2f)
        }
        line(along(0f, behind, ::south), WALL, 2f)
        disc(phone, y, WALK, 0.18f)
    }

    /** Legs arrive one by one, each with its splays, and the newest station is chosen. */
    fun legs(t: Float) {
        val stations = listOf(1f to 3.2f, 3.5f to 2.6f, 6f to 3.3f, 8.5f to 2.8f, 11f to 3.1f)
        val shown = 1 + (t * (stations.size - 1) * 1.05f).toInt().coerceAtMost(stations.size - 1)
        line(along(0f, 12f, ::north), ROCK, 1.5f)
        line(along(0f, 12f, ::south), ROCK, 1.5f)
        for (i in 0 until shown) {
            val (x, y) = stations[i]
            if (i > 0) line(listOf(stations[i - 1], x to y), LEG, 2.5f)
            for (a in 0 until 6) {
                val angle = a * PI.toFloat() / 3 + 0.3f
                val dx = cos(angle)
                val dy = sin(angle)
                val wall = if (dy < 0) north(x) else south(x)
                val length = minOf(1.4f, kotlin.math.abs((wall - y) / dy.coerceIn(-1f, 1f).let { if (kotlin.math.abs(it) < 0.2f) 0.2f else it }))
                line(listOf(x to y, x + dx * length to y + dy * length), LEG.copy(alpha = 0.35f), 1f)
            }
            dot(x, y, LEG, 3.5f)
        }
        val (cx, cy) = stations[shown - 1]
        ring(cx, cy, WALK, 0.4f)
    }

    /** The ring is brought onto a tippex mark and goes green; a sticker beside marks itself. */
    fun mark(t: Float) {
        // A rock face, seen from the front.
        val face = listOf(0.5f to 0.6f, 11.5f to 0.4f, 11.6f to 5.6f, 0.4f to 5.5f, 0.5f to 0.6f)
        line(face, ROCK, 1.5f)
        for (i in 0..30) dot(0.8f + (i * 37 % 107) / 10f, 0.9f + (i * 53 % 46) / 10f, ROCK.copy(alpha = 0.4f), 1.5f)
        disc(5f, 3f, Color.White, 0.16f)
        // A sticker, which needs no aiming.
        scope.drawRect(Color.White, p(8.6f, 2.4f), androidx.compose.ui.geometry.Size(unit * 0.9f, unit * 0.9f))
        for (i in 0..3) for (j in 0..3) {
            if ((i + j * 3) % 2 == 0) scope.drawRect(Color.Black, p(8.68f + i * 0.2f, 2.48f + j * 0.2f), androidx.compose.ui.geometry.Size(unit * 0.18f, unit * 0.18f))
        }
        val travel = (t / 0.5f).coerceAtMost(1f)
        val x = 2f + (5f - 2f) * travel
        val y = 4.6f + (3f - 4.6f) * travel
        val on = t >= 0.5f
        ring(x, y, if (on) GOOD else WALK, 0.55f)
        if (on) {
            line(listOf(5.9f to 2.1f, 6.15f to 2.4f, 6.6f to 1.7f), GOOD, 3f)
            ring(9.05f, 2.85f, GOOD, 0.75f)
        }
    }

    /** The three crosshairs: a good reading, a patchy one, and nothing to measure. */
    fun crosshairs() {
        for ((i, style) in listOf(GOOD to null, PATCHY to floatArrayOf(8f, 5f), NOTHING to floatArrayOf(3f, 5f)).withIndex()) {
            val x = 2f + i * 4f
            ring(x, 3f, style.first, 1f, style.second, 3f)
            line(listOf(x - 1.4f to 3f, x - 0.6f to 3f), style.first, 2f, style.second)
            line(listOf(x + 0.6f to 3f, x + 1.4f to 3f), style.first, 2f, style.second)
            line(listOf(x to 1.6f, x to 2.4f), style.first, 2f, style.second)
            line(listOf(x to 3.6f, x to 4.4f), style.first, 2f, style.second)
        }
    }

    /** Turning on the spot: the ray sweeps round and the section closes behind it. */
    fun section(t: Float) {
        val centre = 6f to 3.1f
        fun radius(a: Float) = 2.2f + 0.35f * sin(3 * a) + 0.2f * cos(5 * a + 1)
        fun point(a: Float) = (centre.first + cos(a) * radius(a) * 1.25f) to (centre.second + sin(a) * radius(a))
        val sweep = 2 * PI.toFloat() * t
        var a = 0f
        while (a < 2 * PI) {
            val (x, y) = point(a)
            dot(x, y, ROCK, 1.6f)
            a += 0.08f
        }
        val drawn = mutableListOf<Pair<Float, Float>>()
        a = 0f
        while (a <= sweep) {
            drawn += point(a)
            a += 0.05f
        }
        line(drawn, WALL, 3f)
        val (rx, ry) = point(sweep)
        line(listOf(centre, rx to ry), WALK.copy(alpha = 0.6f), 1.5f)
        disc(centre.first, centre.second, WALK, 0.18f)
    }

    /** A rough sweep along a ledge, then the line on its lip with ticks on the low side. */
    fun edges(t: Float) {
        line(along(0f, 12f, ::north), WALL, 2f)
        line(along(0f, 12f, ::south), WALL, 2f)
        // The ledge, higher, between the north wall and its lip.
        fun lip(x: Float) = 2.6f + 0.25f * sin(x * 0.8f)
        var x = 0.2f
        while (x < 12f) {
            var y = north(x) + 0.2f
            while (y < lip(x)) {
                dot(x, y, ROCK.copy(alpha = 0.35f), 1.2f)
                y += 0.25f
            }
            x += 0.25f
        }
        val sweep = along(1f, 1f + 10f * (t / 0.5f).coerceAtMost(1f), { lip(it) - 0.55f + 0.25f * sin(it * 4.3f) }, 0.05f)
        line(sweep, WALK, 2f)
        if (t >= 0.5f) {
            val snapped = along(1f, 11f, ::lip, 0.05f)
            line(snapped, WALL, 2.5f)
            // Ticks down the face, on the low side.
            var tx = 1f
            while (tx <= 11f) {
                line(listOf(tx to lip(tx), tx to lip(tx) + 0.35f), WALL, 1.5f)
                tx += 0.4f
            }
        }
    }

    /** Patches painted as the brush passes, outlined as painted; then the symbols stamped. */
    fun paint(t: Float) {
        line(along(0f, 12f, ::north), WALL, 2f)
        line(along(0f, 12f, ::south), WALL, 2f)
        val brush = mutableListOf<Pair<Float, Float>>()
        var s = 0f
        while (s <= 1f) {
            // Back and forth across a patch of floor, then a second patch round a corner.
            val x = 1.5f + 4.5f * s
            val y = 3.4f + 0.8f * sin(s * 30f)
            brush += x to y
            s += 0.01f
        }
        val painted = brush.take((brush.size * (t / 0.6f).coerceAtMost(1f)).toInt())
        for ((x, y) in painted) disc(x, y, SEDIMENT.copy(alpha = 0.35f), 0.35f)
        if (t >= 0.6f) {
            val outline = along(1.2f, 6.3f, { 2.3f + 0.1f * sin(it * 3) }) + along(1.2f, 6.3f, { 4.5f + 0.1f * cos(it * 2) }).reversed()
            line(outline + outline.first(), SEDIMENT, 2f, floatArrayOf(6f, 4f))
            for (i in 0..14) dot(1.6f + (i * 7 % 15) * 0.32f, 2.7f + (i * 5 % 6) * 0.3f, SEDIMENT, 2.2f)
        }
        // A pool and a flowstone stamp beyond.
        if (t >= 0.75f) disc(9f, 3.6f, WATER.copy(alpha = 0.6f), 0.6f)
        if (t >= 0.85f) {
            for (k in 0..2) line(along(8.4f, 9.8f, { 2.0f + k * 0.18f + 0.08f * sin(it * 9) }, 0.05f), WALL, 1.5f)
        }
    }

    /** Rock, then the outline and ?, then what was swept and painted, then the contours behind. */
    fun after(t: Float) {
        val stage = (t * 4).toInt().coerceAtMost(3)
        val contours = listOf(Color(0xFF7E57C2), Color(0xFF26A69A), Color(0xFFD4E157), Color(0xFFFF7043))
        if (stage >= 3) {
            for ((k, colour) in contours.withIndex()) line(along(0.5f, 11.5f, { 2.0f + k * 0.55f + 0.2f * sin(it + k) }), colour.copy(alpha = 0.7f), 1.2f)
        }
        if (stage == 0) {
            var x = 0f
            while (x <= 12f) {
                for (k in 0..2) {
                    dot(x, north(x) - k * 0.12f, ROCK, 1.6f)
                    dot(x, south(x) + k * 0.12f, ROCK, 1.6f)
                }
                x += 0.15f
            }
            return
        }
        line(along(0f, 9.5f, ::north), WALL, 2.5f)
        line(along(9.5f, 12f, ::north), ROCK, 2f, floatArrayOf(6f, 5f))
        line(along(0f, 12f, ::south), WALL, 2.5f)
        // A ? where the passage goes on unseen, drawn as a hook and a dot: no text is drawn here.
        line(
            listOf(10.42f to 0.55f, 10.48f to 0.36f, 10.65f to 0.28f, 10.82f to 0.36f, 10.86f to 0.52f, 10.74f to 0.66f, 10.65f to 0.78f, 10.65f to 0.92f),
            Color.Magenta,
            2.2f,
        )
        dot(10.65f, 1.1f, Color.Magenta, 2.5f)
        if (stage >= 2) {
            fun lip(x: Float) = 2.6f + 0.2f * sin(x * 0.8f)
            line(along(1f, 8f, ::lip, 0.05f), WALL, 2f)
            var tx = 1f
            while (tx <= 8f) {
                line(listOf(tx to lip(tx), tx to lip(tx) + 0.3f), WALL, 1.2f)
                tx += 0.4f
            }
            val patch = along(2f, 5f, { 3.8f + 0.1f * sin(it * 3) }) + along(2f, 5f, { 4.4f }).reversed()
            line(patch + patch.first(), SEDIMENT, 2f, floatArrayOf(6f, 4f))
            disc(9f, 3.8f, WATER.copy(alpha = 0.6f), 0.5f)
        }
    }
}
