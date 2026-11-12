package org.hwyl.sexytopo.demo

import androidx.compose.runtime.Composable
import org.hwyl.sexytopo.shared.scan.StickerPairings
import org.hwyl.sexytopo.shared.scan.SurveyBackdrop
import org.hwyl.sexytopo.shared.scan.WallScan

/**
 * The wall scanner: a full-screen camera on which the surveyor touches stations with the phone,
 * draws walls with an AR pen and stamps symbols on the rock, or an honest report that this device
 * has none.
 *
 * Shaped after [PassageScanner], for its reasons: the scan takes over the screen for as long as
 * the surveyor needs, and comes back through a callback when they tap Done.
 */
interface WallScanner {

    /** Whether this platform can scan at all. */
    val available: Boolean

    /**
     * Open the scanner.
     *
     * [surveyName] is the survey the scan is for, written down with its checkpoints so an
     * unfinished scan is recovered into that survey and no other. [stations] are the survey's
     * station names, in the order the surveyor will meet them, for the scanner's station picker.
     * [startStation] is the one the surveyor is beside now, which the picker starts on and which
     * places a scan that touches no stations. [backdrop] is what the survey already has, for the
     * scanner's map to show once the scan is placed. [stickers] says which station each sticker is
     * on; the scanner pairs new ones as it sees them, and calls [onStickersChanged] when it has.
     */
    fun scan(
        surveyName: String,
        stations: List<String>,
        startStation: String?,
        backdrop: SurveyBackdrop = SurveyBackdrop.EMPTY,
        stickers: StickerPairings = StickerPairings(),
        onStickersChanged: () -> Unit = {},
    )

    /**
     * The survey's stations have changed while a scan may be open: [newest] was just made, by a
     * leg shot on the instrument or typed in. An open scan offers it to be marked next, and takes
     * the stations and centreline of [centreline] for its map.
     */
    fun stationsChanged(stations: List<String>, newest: String?, centreline: SurveyBackdrop) = Unit
}

/**
 * Remembers a wall scanner, delivering what it captured to [onScanned]. Everything in the
 * [WallScan] is in the scan's own frame; `WallScanApplier` places it.
 *
 * [onScanned] says whether the scan is now safe, saved with the survey: only then does the scanner
 * throw away its own checkpoint of it, so a scan that could not be saved is recovered next time.
 */
@Composable
expect fun rememberWallScanner(onScanned: (WallScan) -> Boolean): WallScanner

/** The scanner for platforms without one, which is all of them but iOS. */
internal object NoWallScanner : WallScanner {

    override val available = false

    override fun scan(
        surveyName: String,
        stations: List<String>,
        startStation: String?,
        backdrop: SurveyBackdrop,
        stickers: StickerPairings,
        onStickersChanged: () -> Unit,
    ) = Unit
}
