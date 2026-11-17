package org.hwyl.sexytopo.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CStructVar
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import kotlinx.cinterop.get
import kotlinx.cinterop.plus
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.useContents
import org.hwyl.sexytopo.shared.model.graph.Coord2D
import org.hwyl.sexytopo.shared.model.graph.Coord3D
import org.hwyl.sexytopo.shared.model.sketch.Colour
import org.hwyl.sexytopo.shared.model.sketch.Symbol
import org.hwyl.sexytopo.shared.scan.AimReading
import org.hwyl.sexytopo.shared.scan.AreaOutline
import org.hwyl.sexytopo.shared.scan.DrawnOn
import org.hwyl.sexytopo.shared.scan.JumpGuard
import org.hwyl.sexytopo.shared.scan.JumpReplay
import org.hwyl.sexytopo.shared.scan.LineKind
import org.hwyl.sexytopo.shared.scan.MapZoom
import org.hwyl.sexytopo.shared.scan.PenLine
import org.hwyl.sexytopo.shared.scan.PenStroke
import org.hwyl.sexytopo.shared.scan.PhoneCorners
import org.hwyl.sexytopo.shared.scan.RawScanLog
import org.hwyl.sexytopo.shared.scan.RawScanRecorder
import org.hwyl.sexytopo.shared.scan.ScanArea
import org.hwyl.sexytopo.shared.scan.ScanRecovery
import org.hwyl.sexytopo.shared.scan.Sediment
import org.hwyl.sexytopo.shared.scan.StationIdentifier
import org.hwyl.sexytopo.shared.scan.StationStickers
import org.hwyl.sexytopo.shared.scan.StickerCheck
import org.hwyl.sexytopo.shared.scan.StickerPairings
import org.hwyl.sexytopo.shared.scan.StationTouch
import org.hwyl.sexytopo.shared.scan.SeenFootprint
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.NSDate
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_get_global_queue
import platform.darwin.DISPATCH_QUEUE_PRIORITY_LOW
import platform.darwin.dispatch_async
import org.hwyl.sexytopo.shared.scan.PlacedScan
import org.hwyl.sexytopo.shared.scan.RockDrawing
import org.hwyl.sexytopo.shared.scan.RockDrawer
import org.hwyl.sexytopo.shared.scan.SurfaceTiles
import org.hwyl.sexytopo.shared.scan.SurveyBackdrop
import org.hwyl.sexytopo.shared.scan.ScanPlacement
import org.hwyl.sexytopo.shared.scan.guessPlacement
import org.hwyl.sexytopo.shared.scan.livePlacement
import org.hwyl.sexytopo.shared.scan.nearestStation
import org.hwyl.sexytopo.shared.scan.SymbolStamp
import org.hwyl.sexytopo.shared.scan.UnnamedStations
import org.hwyl.sexytopo.shared.scan.WallScan
import org.hwyl.sexytopo.shared.scan.touchPointInScan
import org.hwyl.sexytopo.shared.sketch.DepthCamera
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureTorchModeOff
import platform.AVFoundation.AVCaptureTorchModeOn
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.hasTorch
import platform.AVFoundation.torchMode
import platform.AVKit.AVCaptureEvent
import platform.AVKit.AVCaptureEventInteraction
import platform.AVKit.AVCaptureEventPhase
import platform.ARKit.ARDepthData
import platform.ARKit.ARFrame
import platform.ARKit.ARSessionRunOptionRemoveExistingAnchors
import platform.ARKit.ARSessionRunOptionResetTracking
import platform.ARKit.ARFrameSemanticNone
import platform.ARKit.ARFrameSemanticSceneDepth
import platform.ARKit.ARFrameSemanticSmoothedSceneDepth
import platform.ARKit.ARFrameSemantics
import platform.ARKit.ARSCNView
import platform.ARKit.ARTrackingState
import platform.ARKit.ARTrackingStateReason
import platform.ARKit.ARWorldAlignment
import platform.ARKit.ARWorldTrackingConfiguration
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.CoreLocation.CLLocationManager
import platform.CoreVideo.CVPixelBufferGetBaseAddress
import platform.CoreVideo.CVPixelBufferGetBytesPerRow
import platform.CoreVideo.CVPixelBufferGetHeight
import platform.CoreVideo.CVPixelBufferGetWidth
import platform.CoreVideo.CVPixelBufferLockBaseAddress
import platform.CoreVideo.CVPixelBufferUnlockBaseAddress
import platform.CoreVideo.kCVPixelBufferLock_ReadOnly
import platform.Foundation.NSClassFromString
import platform.Foundation.NSTimer
import platform.UIKit.UIAlertActionStyleDestructive
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertController
import platform.UIKit.UIModalPresentationPageSheet
import platform.UIKit.UIScrollView
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSNumber
import platform.QuartzCore.CAShapeLayer
import platform.QuartzCore.CATransaction
import platform.QuartzCore.CATextLayer
import platform.QuartzCore.kCALineCapRound
import platform.QuartzCore.kCALineJoinRound
import platform.posix.uname
import platform.posix.utsname
import platform.UIKit.NSTextAlignmentCenter
import platform.UIKit.UIApplication
import platform.UIKit.UIBezierPath
import platform.UIKit.UIButton
import platform.UIKit.UIButtonTypeSystem
import platform.UIKit.UIDevice
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventTouchCancel
import platform.UIKit.UIControlEventTouchDown
import platform.UIKit.UIControlEventTouchUpInside
import platform.UIKit.UIControlEventTouchUpOutside
import platform.UIKit.UIControlEventValueChanged
import platform.UIKit.UIControlStateNormal
import platform.UIKit.UIControlStateSelected
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.UIFont
import platform.UIKit.UIImage
import platform.UIKit.UIImageSymbolConfiguration
import platform.UIKit.UIImageSymbolWeightSemibold
import platform.UIKit.UIImpactFeedbackGenerator
import platform.Vision.VNBarcodeObservation
import platform.Vision.VNBarcodeSymbologyMicroQR
import platform.Vision.VNBarcodeSymbologyQR
import platform.Vision.VNDetectBarcodesRequest
import platform.Vision.VNImageRequestHandler
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UILabel
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UISegmentedControl
import platform.UIKit.UIGestureRecognizerStateChanged
import platform.UIKit.UIPinchGestureRecognizer
import platform.UIKit.UITapGestureRecognizer
import platform.UIKit.UITextField
import platform.UIKit.addInteraction
import platform.UIKit.setAccessibilityLabel
import platform.UIKit.UIModalPresentationFullScreen
import platform.UIKit.UIScreen
import platform.UIKit.UISlider
import platform.UIKit.UIView
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIViewController
import platform.darwin.sel_registerName
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi

/**
 * The wall scanner on iOS: ARKit's camera with a crosshair in the middle, and the controls to
 * mark stations, draw with the AR pen and stamp symbols, all while the LiDAR quietly records the
 * rock around the surveyor.
 *
 * Built the way `PassageScanner.ios.kt` is, and leaning on what that file found the hard way:
 * frames are read on a timer rather than through a session delegate, the Kotlin garbage collector
 * is run after every read so ARKit gets its frames back, and the depth map is turned into points by
 * `DepthCamera`, whose arithmetic is tested in the shared module. Where this file reads the depth
 * map it copies that file's walk of the pixel buffer rather than inventing another.
 *
 * ## What the surveyor does here
 *
 * Three tabs, one set of controls at a time, the hold button under the thumb of whichever hand
 * holds the phone:
 *
 * - **Stations**: choose the station with < and >, then *Aim* (put the crosshair on its mark from
 *   a metre or so away; the LiDAR says where the mark is) or *Touch corner* (put the phone's
 *   bottom-left corner on the mark; see PhoneCorners). Marking a second, different station hands
 *   the leg between them over as a scan of its own and carries on from that mark.
 * - **Draw**: pick a line kind, then hold the hold button, or a volume button, and sweep the
 *   crosshair along what the line follows.
 * - **Annotate**: tap a symbol to stamp it where the crosshair is, or pick a sediment and hold to
 *   paint the floor it covers.
 *
 * Done hands the last leg over; Cancel throws away what this leg has captured since the last.
 *
 * ## Status
 *
 * Run on an iPhone 17 Pro, round a house and its garden. The simulator has no ARKit depth, so
 * there this screen reports itself unavailable and the review panel's simulated scans stand in.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberWallScanner(onScanned: (WallScan) -> Boolean): WallScanner {
    val deliver = rememberUpdatedState(onScanned)
    return remember { ArKitWallScanner { scan -> deliver.value(scan) } }
}

@OptIn(ExperimentalForeignApi::class)
private class ArKitWallScanner(private val onScanned: (WallScan) -> Boolean) : WallScanner {

    /**
     * LiDAR only. The pen, the aim and the walls all read the depth map; a phone without one
     * would offer a screen on which nothing works.
     */
    override val available: Boolean =
        ARWorldTrackingConfiguration.isSupported() && WALL_DEPTH_SEMANTIC != ARFrameSemanticNone

    /** Held for the reason `ArKitScanner` holds its own: ARKit's north depends on location. */
    private val location = CLLocationManager()

    /** The scan open now, if any, to be told of stations made while it is. */
    private var open: WallScanViewController? = null

    override fun scan(
        surveyName: String,
        stations: List<String>,
        startStation: String?,
        backdrop: SurveyBackdrop,
        stickers: StickerPairings,
        onStickersChanged: () -> Unit,
    ) {
        if (!available) return
        location.requestWhenInUseAuthorization()
        val host = topmostViewController() ?: return
        // The app has already given any unfinished scan to a survey before calling this, so what
        // is cleared here is only what that left behind.
        runCatching { ScanRecovery.start(surveyFileStore, surveyName) }
        val screen = WallScanViewController(surveyName, stations, startStation, backdrop, stickers, onStickersChanged, onScanned) { open = null }
        screen.modalPresentationStyle = WALL_FULL_SCREEN
        open = screen
        host.presentViewController(screen, animated = true, completion = null)
    }

    override fun stationsChanged(stations: List<String>, newest: String?, centreline: SurveyBackdrop) {
        open?.stationsChanged(stations, newest, centreline)
    }
}

/** The three sets of controls, one on screen at a time. */
private enum class Tab(val title: String) {
    STATIONS("Stations"),
    DRAW("Draw"),
    ANNOTATE("Annotate"),
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class, NativeRuntimeApi::class)
private class WallScanViewController(
    private val surveyName: String,
    initialStations: List<String>,
    startStation: String?,
    /** What the survey already has: drawn on the map once two marks place the scan. */
    private var backdrop: SurveyBackdrop,
    /** Which station each sticker is on, the app's own, changed here as stickers are paired. */
    private val stickers: StickerPairings,
    private val onStickersChanged: () -> Unit,
    private val onScanned: (WallScan) -> Boolean,
    private val onClosed: () -> Unit,
) : UIViewController(nibName = null, bundle = null) {

    /** Where the scan sits in the survey, once two stations are marked; see livePlacement. */
    private var placement: ScanPlacement? = null

    /** The phone and a metre ahead of it, and where the crosshair meets the rock: the map's cursor. */
    private var phoneAt: Coord3D? = null
    private var phoneAhead: Coord3D? = null
    private var crosshairAt: Coord3D? = null

    /** The station last suggested, and when the surveyor last picked one by hand. */
    private var suggested: String? = null
    private var pickedAt = -1_000.0
    private var markedAt = -1_000.0
    private var penSamplesSinceMap = 0

    /**
     * What the picker offers: the survey's stations, kept up to date as a partner shoots legs on
     * the instrument, then the names the next few will get, so a station can be marked by its
     * sticker before its leg is shot.
     */
    private val stations = (initialStations + backdrop.upcoming.filter { it !in initialStations }).toMutableList()

    /** Whether a station exists in the survey yet, rather than being one the picker expects. */
    private fun isShot(name: String) = name in backdrop.stationPositions

    // ---------------------------------------------------------------------------------------
    // The piece being captured
    //
    // A scan is handed over a leg at a time: marking a station other than those already marked
    // ends the piece there, and the next one begins from that same mark. Each piece is then
    // anchored by the stations at its two ends, which gives it its direction from the survey
    // rather than from the phone's compass, and leaves drift no more than a leg to grow in.
    // ---------------------------------------------------------------------------------------

    /**
     * Tiles behind the surveyor go to files, so memory stays bounded however long the walk; the
     * same files are what [ScanRecovery] reads back if the app stops before Done.
     */
    private var tiles = SurfaceTiles(WALL_VOXEL_METRES, ScanRecovery.tileSink(surfaceStore()))

    /**
     * Where rock has been seen in this stretch of tracking, on the plan: drawn on the map as it
     * fills in; see SeenFootprint. One for each stretch, not each leg: legs handed over in one
     * stretch share ARKit's frame, and a footprint each drew one leg's edge through the middle of
     * the next, as orange where rock had since been seen. Tried on the Goat Church scans.
     */
    private var footprint = SeenFootprint()

    /** Every stretch's footprint, by its epoch, to draw each placed as its stretch was. */
    private val footprints = mutableMapOf(0 to footprint)

    /**
     * The passage's outline round the phone, as Draw passage from rock would draw it, worked out
     * in the background every few seconds from the rock in memory; see refreshOutline.
     */
    private var outline: RockDrawing? = null
    private var outlineBusy = false
    private var outlineAt = -1_000.0
    private var outlineOfVersion = -1

    /**
     * Goes up whenever tracking starts a new stretch, so an outline worked out in the last one's
     * frame is dropped.
     */
    private var outlineGeneration = 0

    /** The outline's gap between runs: OUTLINE_SECONDS, doubled each time one is slow. */
    private var outlineEvery = OUTLINE_SECONDS
    private var outlineSlowSaid = false
    private var samplesSinceCheckpoint = 0
    private val path = mutableListOf<Coord3D>()
    private val poorTracking = mutableSetOf<Int>()
    private val touches = mutableListOf<StationTouch>()
    private val penLines = mutableListOf<PenLine>()
    private val stamps = mutableListOf<SymbolStamp>()
    private val areas = mutableListOf<ScanArea>()

    /** The station this piece began from, which places it if nothing else is marked. */
    private var pieceFrom: String? = startStation
    private var piecesHandedOver = 0

    /** Marks this piece began with, carried from the last: not new, and not Undo's to take back. */
    private var carriedMarks = 0

    /**
     * What earlier legs captured, kept only to draw on the map: they share ARKit's one world with
     * this leg, so they line up with it, and without them a handover looked like losing the lot.
     */
    private val earlierLegs = mutableListOf<EarlierLeg>()

    /**
     * Which stretch of tracking this is. Each time tracking breaks (lost, interrupted, blind, or
     * jumped) the phone's frame may have moved under everything, so what comes after is placed
     * by its own marks and not by any made before; see frameBroke.
     */
    private var epoch = 0

    /** Where each earlier stretch was placed when it ended, for drawing it on the map. */
    private val epochPlacements = mutableMapOf<Int, ScanPlacement?>()

    /** Marks from earlier stretches, kept only for the map. */
    private val pastMarks = mutableListOf<Pair<Int, StationTouch>>()

    /** Whether the poor tracking now is the kind that moves the frame, to break it when it ends. */
    private var frameMayHaveMoved = false

    /** Samples since the scanner opened, to tell ARKit's start-up from a restart after a break. */
    private var samplesTaken = 0
    private var earlierLineCount = 0
    private var earlierStampCount = 0

    /** What was captured in this piece, in order, so Undo takes back the newest of whichever kind. */
    private val history = mutableListOf<Captured>()

    /** Takes ARKit's jumps out of everything as it is captured; see [JumpGuard]. */
    private var jumpGuard = JumpGuard()
    private var jumpsSaid = 0
    private var jumpsRecorded = 0

    /**
     * Everything the phone saw, raw, beside the scan: see [RawScanLog]. For working out how to
     * place and close scans from real walks; failing to write it never stops a scan.
     */
    private var recorder: RawScanRecorder? = newRecorder()

    /** Whether the recording has failed and said so, so it says so once rather than every frame. */
    private var recordingProblem = false

    /** The newest frame time seen, for events that happen between frames. */
    private var lastSeconds = 0.0

    /** Where the crosshair last met the rock, before any jump was taken out: for the recording. */
    private var lastRawHit: Coord3D? = null

    // ---------------------------------------------------------------------------------------
    // What the surveyor has chosen
    // ---------------------------------------------------------------------------------------

    private var stationIndex = maxOf(0, stations.indexOf(startStation ?: ""))
    private var tab = Tab.STATIONS
    private var kind = LineKind.WALL
    private var sediment = Sediment.SAND
    private var smoothing = PenStroke.DEFAULT_SMOOTHING
    private var leftHanded = NSUserDefaults.standardUserDefaults.boolForKey(LEFT_HANDED_KEY)
    private var statusOpen = false
    private var torchOn = false
    private var mapLarge = false

    /** How far the map reaches from the phone to its edge; kept from one scan to the next. */
    private var mapMetres = MapZoom.stored(NSUserDefaults.standardUserDefaults.doubleForKey(MAP_METRES_KEY))

    /** The line being drawn, while the hold button is held on the Draw tab. */
    private var activeStroke: PenStroke? = null

    /** The patch being painted, while it is held on the Annotate tab. */
    private var activeArea: MutableList<Coord3D>? = null

    // ---------------------------------------------------------------------------------------
    // The screen
    // ---------------------------------------------------------------------------------------

    private var arView: ARSCNView? = null
    private var statusPanel: UIView? = null
    private var status: UILabel? = null
    private var previewPanel: UIView? = null
    /** The map's layers, one per way of drawing, made as they are first needed and reused. */
    private val mapLayers = linkedMapOf<MapPen, CAShapeLayer>()
    private val mapLabels = mutableListOf<CATextLayer>()
    private var mapViewButton: UIButton? = null
    private var mapCloserButton: UIButton? = null
    private var mapFurtherButton: UIButton? = null
    private var mapScale: UILabel? = null

    /** Whether the map shows the extended elevation rather than the plan. */
    private var mapOnElevation = false

    /**
     * The drawing being drawn in: the switch in the map's corner chooses it, and a line goes on
     * that one alone. A wall drawn in elevation is the passage's floor or roof there.
     */
    private val drawingOn: DrawnOn get() = if (mapOnElevation) DrawnOn.ELEVATION else DrawnOn.PLAN

    /** The kinds of line on offer, in the order the chips show them. */
    private val kinds = LineKind.entries.filter { it.offered }
    private var tabs: UISegmentedControl? = null
    private var kindStrip: UIScrollView? = null
    private var symbolStrip: UIScrollView? = null
    private var sedimentStrip: UIScrollView? = null
    private var intro: UIView? = null
    private var introText: UILabel? = null
    private var tourButton: UIButton? = null
    private var introButton: UIButton? = null
    private var crosshair: CAShapeLayer? = null
    private var cornerMarker: CAShapeLayer? = null

    /** Which phone this is, for where its corner is; see [PhoneCorners]. */
    private val model = machineModel()
    private val cornerKnown = PhoneCorners.knows(model)
    private val buttons = mutableMapOf<String, UIButton>()
    private var slider: UISlider? = null
    private var sliderLabel: UILabel? = null

    private var sampleTimer: NSTimer? = null
    private var penTimer: NSTimer? = null
    private var finished = false
    private var lastSaid: String? = null
    private var tracking = ""

    /** Samples in a row in which the camera saw almost nothing to track. */
    private var blindSamples = 0

    /** Whether tracking is poor now, so the alarm goes off once as it goes, not every sample. */
    private var trackingPoor = false

    /**
     * Whether something has happened that the surveyor should check by marking a station again:
     * tracking lost or limited, or a jump taken out. Cleared by the next mark.
     */
    private var recheckWanted = false

    /**
     * Every mark since the scanner opened, in every leg. All legs share ARKit's one world, so a
     * station marked again can be compared with where it was marked before: the live check of how
     * far the phone has drifted.
     */
    private val allMarks = mutableListOf<StationTouch>()

    /**
     * Where in allMarks the marks still to be trusted begin. A station marked again far from its
     * last mark means tracking slipped somewhere between: on a walk round a room it slipped a
     * metre without saying so, and every leg after was placed by one mark from before the slip
     * and one from after, half a metre out each. So the marks before are set aside, for placing
     * and for carrying into the next leg, though not forgotten: Undo of the mark that found the
     * slip, which may have been a mis-aim, trusts them again. [slips] is where trust began before
     * each slip, for that.
     */
    private var trustedFrom = 0
    private val slips = mutableListOf<Int>()

    private fun trustedMarks(): List<StationTouch> = allMarks.drop(trustedFrom)

    /**
     * Auto: marks and new stickers say only that a station is here, and which is worked out from
     * their shape once there are three; see StationIdentifier. Off, everything goes by the picker.
     */
    private var autoStations = NSUserDefaults.standardUserDefaults.boolForKey(AUTO_STATIONS_KEY)
    private val unnamedSession = kotlin.random.Random.nextInt(100_000)
    private var unnamedMade = 0

    /** A naming worked out, and the mark that brought it about: Undo of that mark takes it back. */
    private class Identified(val trigger: StationTouch?, val names: Map<String, String>)
    private val identifications = mutableListOf<Identified>()

    /** How many marks there were when last asked, so one question is not asked over and over. */
    private var askedAtMarks = 0
    private var askedAtDone = false
    private var identifyNote: String? = null

    private fun latestMarks() = trustedMarks().reversed().distinctBy { it.stationName }.reversed()
    private fun pendingMarks() = latestMarks().filter { UnnamedStations.isUnnamed(it.stationName) }
    private fun namedMarks() = latestMarks().filter { !UnnamedStations.isUnnamed(it.stationName) && isShot(it.stationName) }
    private fun shown(station: String) = UnnamedStations.shown(station)

    private fun newUnnamed() = UnnamedStations.name(unnamedSession, unnamedMade++)

    /**
     * What to call a mark made in Auto at [at]: the station already marked there, so marking a
     * dab of tippex twice is one station and a check of drift, or a new unnamed one.
     */
    private fun unnamedAt(at: Coord3D): String =
        trustedMarks()
            .map { it to distanceBetween(it.inScan, at) }
            .filter { it.second <= SAME_STATION_METRES }
            .minByOrNull { it.second }?.first?.stationName
            ?: newUnnamed()

    /** Where the surveyor probably is: the station last chosen or shot, to look around first. */
    private fun probablyNear(): Coord3D? = stations.getOrNull(stationIndex)?.let { backdrop.stationPositions[it] }

    /**
     * Works out what it can of the unnamed marks, [trigger] being the mark that prompted it, and
     * says what it found. Null if nothing was named. Sure answers are taken; otherwise it waits
     * for more marks, and asks once more of them have not settled it.
     */
    private fun identifyPending(trigger: StationTouch? = null): String? {
        val pending = pendingMarks()
        identifyNote = null
        if (pending.isEmpty()) return null
        val named = namedMarks()
        val verdict = StationIdentifier.identify(named, pending, backdrop.stationPositions, probablyNear())
        when (verdict) {
            is StationIdentifier.Verdict.Sure -> return applyNames(verdict.answer.names, trigger)
            is StationIdentifier.Verdict.Unsure -> {
                identifyNote = SEVERAL_STATIONS_FIT
                val marks = named.size + pending.size
                if (marks >= ASK_AFTER_MARKS && marks != askedAtMarks && activeStroke == null && activeArea == null) {
                    askedAtMarks = marks
                    askWhich()
                }
            }
            StationIdentifier.Verdict.NoFit -> identifyNote = NO_STATIONS_FIT
            StationIdentifier.Verdict.TooFew -> Unit
        }
        return null
    }

    /** The unnamed stations in [names] named, everywhere they are kept; what to say about it. */
    private fun applyNames(names: Map<String, String>, trigger: StationTouch?): String {
        val after = rename(names)
        identifications.add(Identified(trigger?.let { after[it] ?: it }, names))
        record(RawScanLog.EventKind.TAB, "identified:" + names.entries.joinToString(",") { "${it.key}=${it.value}" })
        identifyNote = null
        placement = livePlacement(trustedMarks(), backdrop)
        // Round the station just named, for what comes next.
        names.values.lastOrNull()?.let { name -> stations.indexOf(name).takeIf { it >= 0 }?.let { stationIndex = it } }
        // After the beeps of the mark itself, so the two can be told apart.
        val banner = names.values.joinToString(" ")
        NSTimer.scheduledTimerWithTimeInterval(interval = IDENTIFIED_DELAY_SECONDS, repeats = false) { _ ->
            confirm(banner, IDENTIFIED_BEEPS)
        }
        return "Worked out: " + names.entries.joinToString(", ") { "${shown(it.key)} is ${it.value}" }
    }

    /** Marks of station keys in [names] take the station's name; old marks to their new ones. */
    private fun rename(names: Map<String, String>): Map<StationTouch, StationTouch> {
        val after = mutableMapOf<StationTouch, StationTouch>()
        fun renamed(touch: StationTouch): StationTouch {
            val name = names[touch.stationName] ?: return touch
            return after.getOrPut(touch) { StationTouch(name, touch.inScan) }
        }
        for (i in allMarks.indices) allMarks[i] = renamed(allMarks[i])
        for (i in touches.indices) touches[i] = renamed(touches[i])
        for ((old, new) in after) newPairings.remove(old)?.let { newPairings[new] = it }
        for ((from, to) in names) {
            stickers.rename(from, to)
            stickerMarkedAt.remove(from)?.let { stickerMarkedAt[to] = it }
            if (pieceFrom == from) pieceFrom = to
        }
        onStickersChanged()
        return after
    }

    /**
     * Asks which stations the unnamed marks are: the likeliest answers, or a station typed in.
     * Called by itself when marks have not settled it, by tapping the picker, and from Done, when
     * [then] carries on whatever is chosen. With two marks it will offer answers it would never
     * take for itself: the surveyor can see whether they are right.
     */
    private fun askWhich(then: (() -> Unit)? = null) {
        val pending = pendingMarks()
        if (pending.isEmpty() || presentedViewController != null) {
            then?.invoke()
            return
        }
        val verdict =
            StationIdentifier.identify(namedMarks(), pending, backdrop.stationPositions, probablyNear(), marksNeeded = 2)
        val answers =
            when (verdict) {
                is StationIdentifier.Verdict.Sure -> listOf(verdict.answer)
                is StationIdentifier.Verdict.Unsure -> verdict.answers
                else -> emptyList()
            }
        val marks = pending.joinToString(", ") { shown(it.stationName) }
        val ask = UIAlertController.alertControllerWithTitle("Which stations?", "Marks $marks", UIAlertControllerStyleAlert)
        for (answer in answers) {
            val title = pending.joinToString(", ") { "${shown(it.stationName)} = ${answer.names[it.stationName]}" }
            ask.addAction(
                UIAlertAction.actionWithTitle(title, UIAlertActionStyleDefault) { _ ->
                    say(applyNames(answer.names, null))
                    drawPreview()
                    then?.invoke()
                },
            )
        }
        ask.addAction(
            UIAlertAction.actionWithTitle("Type ${shown(pending.first().stationName)} myself", UIAlertActionStyleDefault) { _ ->
                typeStation(pending.first().stationName, then)
            },
        )
        ask.addAction(UIAlertAction.actionWithTitle(if (then != null) "Leave unnamed" else "Not now", UIAlertActionStyleCancel) { _ -> then?.invoke() })
        presentViewController(ask, animated = true, completion = null)
    }

    /** One unnamed mark named by hand, which may be all the rest need. */
    private fun typeStation(unnamed: String, then: (() -> Unit)?) {
        val ask =
            UIAlertController.alertControllerWithTitle("Which station is ${shown(unnamed)}?", null, UIAlertControllerStyleAlert)
        ask.addTextFieldWithConfigurationHandler(null)
        ask.addAction(
            UIAlertAction.actionWithTitle("OK", UIAlertActionStyleDefault) { _ ->
                val name = (ask.textFields?.firstOrNull() as? UITextField)?.text?.trim().orEmpty()
                val taken = latestMarks().any { it.stationName == name }
                when {
                    name !in stations -> say("No station called \"$name\"")
                    taken -> say("Station $name is already marked")
                    else -> {
                        val said = applyNames(mapOf(unnamed to name), null)
                        say(identifyPending() ?: said)
                        drawPreview()
                    }
                }
                then?.invoke()
            },
        )
        ask.addAction(UIAlertAction.actionWithTitle("Cancel", UIAlertActionStyleCancel) { _ -> then?.invoke() })
        presentViewController(ask, animated = true, completion = null)
    }

    @Suppress("unused")
    @ObjCAction
    fun toggleAuto() {
        autoStations = !autoStations
        NSUserDefaults.standardUserDefaults.setBool(autoStations, forKey = AUTO_STATIONS_KEY)
        record(RawScanLog.EventKind.TAB, "auto:$autoStations")
        say(if (autoStations) AUTO_ON else AUTO_OFF)
        drawPreview()
    }

    @Suppress("unused")
    @ObjCAction
    fun stationTapped() {
        askWhich()
    }
    private var aimingAt: Float? = null

    private val haptics = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val heavy = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
    private var markBanner: UILabel? = null
    private val notices = UINotificationFeedbackGenerator()
    private var notifiedAt = -1_000.0

    /**
     * A buzz that says something happened, no more than one every two seconds whatever happens:
     * when ARKit ran away, a buzz for every half-second jump left the phone vibrating until the
     * scanner was closed.
     */
    private fun notify(type: UINotificationFeedbackType) {
        if (lastSeconds - notifiedAt < NOTIFY_SECONDS) return
        notifiedAt = lastSeconds
        notices.notificationOccurred(type)
    }

    private fun newRecorder(): RawScanRecorder? =
        runCatching {
            RawScanRecorder(surfaceStore(), ScanRecovery.RAW, rawHeader(stations, pieceFrom))
        }.getOrNull()

    override fun viewDidLoad() {
        super.viewDidLoad()
        val root = view ?: return
        // Stickers left on unnamed stations by an earlier scan: their marks are gone from here.
        if (stickers.forgetUnnamed()) onStickersChanged()

        val camera = ARSCNView(frame = root.bounds)
        camera.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        root.addSubview(camera)
        arView = camera

        val cross = CAShapeLayer()
        cross.strokeColor = aimColour(aimReading).CGColor
        cross.lineDashPattern = listOf(NSNumber(double = 2.0), NSNumber(double = 3.0))
        cross.fillColor = null
        cross.lineWidth = CROSSHAIR_STROKE
        root.layer.addSublayer(cross)
        crosshair = cross

        // The confirmation that a station was marked: big, green, above the crosshair, gone again
        // in a second or two.
        val banner = UILabel(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        banner.textAlignment = NSTextAlignmentCenter
        banner.textColor = UIColor.whiteColor
        banner.font = UIFont.boldSystemFontOfSize(BANNER_FONT)
        banner.backgroundColor = UIColor.colorWithRed(0.1, green = 0.6, blue = 0.2, alpha = 0.9)
        banner.layer.cornerRadius = WALL_PANEL_CORNER * 2
        banner.layer.masksToBounds = true
        banner.adjustsFontSizeToFitWidth = true
        banner.hidden = true
        root.addSubview(banner)
        markBanner = banner

        // Where Touch measures from: the phone's bottom-left corner, marked in the screen's own.
        val corner = CAShapeLayer()
        corner.strokeColor = UIColor.yellowColor.CGColor
        corner.fillColor = null
        corner.lineWidth = CORNER_MARKER_STROKE
        corner.lineCap = kCALineCapRound
        root.layer.addSublayer(corner)
        cornerMarker = corner

        // The status: one line until tapped, then everything there is to say.
        val panel = UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        panel.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(WALL_PANEL_DIMNESS)
        panel.layer.cornerRadius = WALL_PANEL_CORNER
        panel.userInteractionEnabled = true
        panel.addGestureRecognizer(UITapGestureRecognizer(target = this, action = sel_registerName("toggleStatus")))
        root.addSubview(panel)
        statusPanel = panel

        val label = UILabel(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        label.textAlignment = NSTextAlignmentCenter
        label.textColor = UIColor.whiteColor
        label.font = UIFont.systemFontOfSize(STATUS_FONT)
        label.numberOfLines = 0
        label.text = START_SAYING
        panel.addSubview(label)
        status = label

        // The little map, on paper like the survey's own drawing: tapped, it grows.
        val map = UIView(frame = CGRectMake(0.0, 0.0, WALL_PREVIEW_SIZE, WALL_PREVIEW_SIZE))
        map.backgroundColor = UIColor.colorWithWhite(MAP_PAPER_WHITE, alpha = MAP_PAPER_ALPHA)
        map.layer.cornerRadius = WALL_PANEL_CORNER
        map.clipsToBounds = true
        map.userInteractionEnabled = true
        map.addGestureRecognizer(UITapGestureRecognizer(target = this, action = sel_registerName("toggleMap")))
        root.addSubview(map)
        previewPanel = map

        // Plan or extended elevation, in the map's corner.
        val viewSwitch = UIButton.buttonWithType(UIButtonTypeSystem)
        viewSwitch.setTitle("Plan", forState = UIControlStateNormal)
        viewSwitch.setTitleColor(UIColor.whiteColor, forState = UIControlStateNormal)
        viewSwitch.titleLabel?.font = UIFont.boldSystemFontOfSize(MAP_LABEL_FONT)
        viewSwitch.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
        viewSwitch.layer.cornerRadius = MAP_SWITCH_HEIGHT / 2
        viewSwitch.addTarget(this, sel_registerName("toggleMapView"), UIControlEventTouchUpInside)
        map.addSubview(viewSwitch)
        mapViewButton = viewSwitch

        // Zoom: buttons for gloves and muddy fingers, and a pinch for when neither.
        map.addGestureRecognizer(UIPinchGestureRecognizer(target = this, action = sel_registerName("mapPinched:")))
        fun zoomButton(title: String, action: String) =
            (UIButton.buttonWithType(UIButtonTypeSystem) as UIButton).also {
                it.setTitle(title, forState = UIControlStateNormal)
                it.setTitleColor(UIColor.whiteColor, forState = UIControlStateNormal)
                it.titleLabel?.font = UIFont.boldSystemFontOfSize(MAP_ZOOM_FONT)
                it.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
                it.layer.cornerRadius = MAP_ZOOM_BUTTON / 2
                it.addTarget(this, sel_registerName(action), UIControlEventTouchUpInside)
                map.addSubview(it)
            }
        mapFurtherButton = zoomButton("−", "mapFurther")
        mapCloserButton = zoomButton("+", "mapCloser")
        val scale = UILabel(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        scale.textColor = UIColor.blackColor
        scale.font = UIFont.boldSystemFontOfSize(MAP_LABEL_FONT)
        map.addSubview(scale)
        mapScale = scale
        showMapZoom()

        // Stations tab.
        addButton(BUTTON_PREVIOUS, "<", "previousStation")
        addButton(BUTTON_STATION, "", "stationTapped")
        addButton(BUTTON_NEXT, ">", "nextStation")
        addButton(BUTTON_AUTO, "Auto", "toggleAuto")
        addButton(BUTTON_AIM, "Aim", "aimStation").titleLabel?.font = UIFont.boldSystemFontOfSize(BUTTON_FONT + 2)
        addButton(BUTTON_TOUCH, if (cornerKnown) "Touch corner" else "Touch lens", "touchStation")

        // The hold button, the big one under the thumb: draws on the Draw tab, paints on Annotate.
        // Held, not tapped: down starts and any way of letting go ends.
        val hold = addButton(BUTTON_HOLD, "", "noOp")
        hold.titleLabel?.font = UIFont.boldSystemFontOfSize(BUTTON_FONT + 2)
        hold.titleLabel?.numberOfLines = 0
        hold.titleLabel?.textAlignment = NSTextAlignmentCenter
        hold.addTarget(this, sel_registerName("holdDown"), UIControlEventTouchDown)
        hold.addTarget(
            this,
            sel_registerName("holdUp"),
            UIControlEventTouchUpInside or UIControlEventTouchUpOutside or UIControlEventTouchCancel,
        )

        kindStrip = chipStrip(root, kinds.map { it.label }, "selectKind:")
        symbolStrip = chipStrip(root, PALETTE.map { symbolLabel(it) }, "stampSymbol:")
        sedimentStrip = chipStrip(root, Sediment.entries.map { it.label }, "selectSediment:")

        val smooth = UISlider(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        smooth.minimumValue = 0f
        smooth.maximumValue = 1f
        smooth.value = smoothing
        smooth.addTarget(this, sel_registerName("smoothingChanged"), UIControlEventValueChanged)
        root.addSubview(smooth)
        slider = smooth

        val smoothLabel = UILabel(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        smoothLabel.textColor = UIColor.whiteColor
        smoothLabel.font = UIFont.systemFontOfSize(STATUS_FONT)
        smoothLabel.textAlignment = NSTextAlignmentCenter
        smoothLabel.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
        smoothLabel.layer.cornerRadius = WALL_PANEL_CORNER
        smoothLabel.layer.masksToBounds = true
        root.addSubview(smoothLabel)
        sliderLabel = smoothLabel

        val segments = UISegmentedControl(items = Tab.entries.map { it.title })
        segments.selectedSegmentIndex = tab.ordinal.toLong()
        segments.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
        segments.selectedSegmentTintColor = UIColor.yellowColor
        segments.setTitleTextAttributes(
            mapOf<Any?, Any?>(NSForegroundColorAttributeName to UIColor.whiteColor),
            forState = UIControlStateNormal,
        )
        segments.setTitleTextAttributes(
            mapOf<Any?, Any?>(NSForegroundColorAttributeName to UIColor.blackColor),
            forState = UIControlStateSelected,
        )
        segments.addTarget(this, sel_registerName("tabChanged"), UIControlEventValueChanged)
        root.addSubview(segments)
        tabs = segments

        addButton(BUTTON_CANCEL, "Cancel", "cancelScan")
        addIcon(BUTTON_UNDO, "arrow.uturn.backward", "Undo", "undo")
        addIcon(BUTTON_HELP, "questionmark", "Help", "showIntro")
        addIcon(BUTTON_HAND, "hand.raised.fill", "Hand", "toggleHand")
        addIcon(BUTTON_LIGHT, "flashlight.off.fill", "Light", "toggleLight")
        addButton(BUTTON_DONE, "Done", "finish").titleLabel?.font = UIFont.boldSystemFontOfSize(BUTTON_FONT)

        listenToHardwareButtons(root)
        buildIntro(root)
        showTab()
        refreshLabels()
    }

    /** A scrolling row of chips, each tagged with its index and sent to [action] when tapped. */
    private fun chipStrip(root: UIView, titles: List<String>, action: String): UIScrollView {
        val strip = UIScrollView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        strip.showsHorizontalScrollIndicator = false
        for ((index, title) in titles.withIndex()) {
            val chip = UIButton.buttonWithType(UIButtonTypeSystem)
            chip.setTitle(title, forState = UIControlStateNormal)
            chip.setTitleColor(UIColor.whiteColor, forState = UIControlStateNormal)
            chip.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
            chip.layer.cornerRadius = WALL_PANEL_CORNER
            chip.titleLabel?.font = UIFont.systemFontOfSize(BUTTON_FONT)
            chip.tag = index.toLong()
            chip.addTarget(this, sel_registerName(action), UIControlEventTouchUpInside)
            strip.addSubview(chip)
        }
        root.addSubview(strip)
        return strip
    }

    /** Lights the chosen chip in a strip and dims the rest. */
    private fun highlight(strip: UIScrollView?, chosen: Int) {
        for (chip in strip?.subviews?.filterIsInstance<UIButton>().orEmpty()) {
            val on = chip.tag.toInt() == chosen
            chip.backgroundColor =
                if (on) UIColor.yellowColor else UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
            chip.setTitleColor(if (on) UIColor.blackColor else UIColor.whiteColor, forState = UIControlStateNormal)
        }
    }

    /**
     * The volume buttons, and the Camera Control on phones that have one, as the hold button: they
     * work through a waterproof pouch and with wet or gloved fingers, where a touchscreen often
     * does not. Through the system's own capture-button interface, which iOS offers only from
     * 17.2 and only to apps using the camera, as this one is through ARKit; on anything older this
     * does nothing and the screen's buttons are the only way.
     */
    private fun listenToHardwareButtons(root: UIView) {
        if (NSClassFromString("AVCaptureEventInteraction") == null) return
        val interaction =
            AVCaptureEventInteraction(
                eventHandler = { event: AVCaptureEvent? ->
                    when (event?.phase) {
                        AVCaptureEventPhase.AVCaptureEventPhaseBegan -> hardwareDown()
                        AVCaptureEventPhase.AVCaptureEventPhaseEnded,
                        AVCaptureEventPhase.AVCaptureEventPhaseCancelled,
                        -> hardwareUp()
                        else -> Unit
                    }
                },
            )
        root.addInteraction(interaction)
    }

    private fun hardwareDown() {
        record(RawScanLog.EventKind.TAB, "hardware-down")
        if (tab != Tab.STATIONS) holdDown()
    }

    /** On the Stations tab a press of the button is Aim, on release, so the phone is steady. */
    private fun hardwareUp() {
        record(RawScanLog.EventKind.TAB, "hardware-up")
        if (tab == Tab.STATIONS) aimStation() else holdUp()
    }

    /**
     * What the screen is for and how to use it, over everything else: shown the first time the
     * scanner opens and again from the ? button.
     */
    private fun buildIntro(root: UIView) {
        val cover = UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        cover.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(INTRO_DIMNESS)
        cover.layer.cornerRadius = WALL_PANEL_CORNER
        val text = UILabel(frame = CGRectMake(0.0, 0.0, 0.0, 0.0))
        text.textColor = UIColor.whiteColor
        text.font = UIFont.systemFontOfSize(STATUS_FONT)
        text.numberOfLines = 0
        text.text = INTRO
        cover.addSubview(text)
        val gotIt = UIButton.buttonWithType(UIButtonTypeSystem)
        gotIt.setTitle("Got it", forState = UIControlStateNormal)
        gotIt.setTitleColor(UIColor.blackColor, forState = UIControlStateNormal)
        gotIt.backgroundColor = UIColor.yellowColor
        gotIt.layer.cornerRadius = WALL_PANEL_CORNER
        gotIt.titleLabel?.font = UIFont.boldSystemFontOfSize(BUTTON_FONT)
        gotIt.addTarget(this, sel_registerName("hideIntro"), UIControlEventTouchUpInside)
        cover.addSubview(gotIt)
        val tour = UIButton.buttonWithType(UIButtonTypeSystem)
        tour.setTitle("Show the tour", forState = UIControlStateNormal)
        tour.setTitleColor(UIColor.whiteColor, forState = UIControlStateNormal)
        tour.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
        tour.layer.cornerRadius = WALL_PANEL_CORNER
        tour.titleLabel?.font = UIFont.boldSystemFontOfSize(BUTTON_FONT)
        tour.addTarget(this, sel_registerName("showTour"), UIControlEventTouchUpInside)
        cover.addSubview(tour)
        tourButton = tour
        cover.hidden = NSUserDefaults.standardUserDefaults.boolForKey(INTRO_SEEN_KEY)
        root.addSubview(cover)
        intro = cover
        introText = text
        introButton = gotIt
    }

    /** A button with one of the system's symbols on it rather than a word, named for VoiceOver. */
    private fun addIcon(name: String, symbol: String, label: String, action: String): UIButton {
        val button = addButton(name, "", action)
        setIcon(name, symbol)
        button.tintColor = UIColor.whiteColor
        button.setAccessibilityLabel(label)
        return button
    }

    private fun setIcon(name: String, symbol: String, mirrored: Boolean = false) {
        val configuration = UIImageSymbolConfiguration.configurationWithPointSize(ICON_POINTS, UIImageSymbolWeightSemibold)
        val image = UIImage.systemImageNamed(symbol, withConfiguration = configuration) ?: return
        buttons[name]?.setImage(if (mirrored) image.imageWithHorizontallyFlippedOrientation() else image, forState = UIControlStateNormal)
    }

    private fun addButton(name: String, title: String, action: String): UIButton {
        val button = UIButton.buttonWithType(UIButtonTypeSystem)
        button.setTitle(title, forState = UIControlStateNormal)
        button.setTitleColor(UIColor.whiteColor, forState = UIControlStateNormal)
        button.backgroundColor = UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
        button.layer.cornerRadius = WALL_PANEL_CORNER
        button.titleLabel?.font = UIFont.systemFontOfSize(BUTTON_FONT)
        if (action != "noOp") {
            button.addTarget(this, sel_registerName(action), UIControlEventTouchUpInside)
        }
        view?.addSubview(button)
        buttons[name] = button
        return button
    }

    /** Shows the current tab's controls and hides the others'. */
    private fun showTab() {
        val stationsShown = tab == Tab.STATIONS
        for (name in listOf(BUTTON_PREVIOUS, BUTTON_STATION, BUTTON_NEXT, BUTTON_AUTO, BUTTON_AIM, BUTTON_TOUCH)) {
            buttons[name]?.hidden = !stationsShown
        }
        cornerMarker?.hidden = !(stationsShown && cornerKnown)
        buttons[BUTTON_HOLD]?.hidden = stationsShown
        kindStrip?.hidden = tab != Tab.DRAW
        slider?.hidden = tab != Tab.DRAW
        sliderLabel?.hidden = tab != Tab.DRAW
        symbolStrip?.hidden = tab != Tab.ANNOTATE
        sedimentStrip?.hidden = tab != Tab.ANNOTATE
        highlight(kindStrip, kinds.indexOf(kind))
        highlight(sedimentStrip, sediment.ordinal)
        tabs?.selectedSegmentIndex = tab.ordinal.toLong()
        refreshLabels()
        view?.setNeedsLayout()
    }

    override fun viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        val root = view ?: return
        val bounds = root.bounds
        // Clear of the notch or Dynamic Island at the top and the home indicator at the bottom,
        // which on a Pro iPhone are taller than any fixed margin that also suits an iPad.
        val (top, bottom) = root.safeAreaInsets.useContents { this.top to this.bottom }
        layOut(
            bounds.useContents { size.width },
            bounds.useContents { size.height },
            maxOf(WALL_TOP, top + WALL_GAP),
            maxOf(WALL_BOTTOM, bottom + WALL_GAP),
        )
    }

    /**
     * From the bottom: Cancel, Undo, ? and Done; the tabs; and two rows of the current tab's
     * controls. On Draw and Annotate the hold button fills both rows on the side of the hand
     * holding the phone, under its thumb, and everything chosen rather than held goes on the
     * other side. The status and the map are at the top. Laid out by hand, as the passage
     * scanner's screen is, because there is no storyboard.
     */
    private fun layOut(width: Double, height: Double, topMargin: Double, bottomMargin: Double) {
        val inner = width - WALL_MARGIN * 2

        val textWidth = inner - WALL_INSET * 2 - (if (mapLarge) 0.0 else WALL_PREVIEW_SIZE + WALL_GAP)
        val textHeight =
            status?.sizeThatFits(CGSizeMake(textWidth, WALL_ROOM_FOR_ANY_TEXT))?.useContents { this.height } ?: 0.0
        val statusWidth = textWidth + WALL_INSET * 2
        // Status on the side away from the thumb, so the map is where the eye goes after it.
        val statusLeft = if (leftHanded) WALL_MARGIN + inner - statusWidth else WALL_MARGIN
        statusPanel?.setFrame(CGRectMake(statusLeft, topMargin, statusWidth, textHeight + WALL_INSET * 2))
        status?.setFrame(CGRectMake(WALL_INSET, WALL_INSET, textWidth, textHeight))
        val mapTop = if (mapLarge) topMargin + textHeight + WALL_INSET * 2 + WALL_GAP else topMargin
        // Large, it stops short of the crosshair: covering it made aiming at anything impossible.
        val roomAboveCrosshair = height / 2 - CROSSHAIR_SIZE - WALL_GAP - mapTop
        val mapSize = if (mapLarge) maxOf(WALL_PREVIEW_SIZE, minOf(inner, roomAboveCrosshair)) else WALL_PREVIEW_SIZE
        val mapLeft = if (leftHanded) WALL_MARGIN else width - WALL_MARGIN - mapSize
        previewPanel?.setFrame(CGRectMake(mapLeft, mapTop, mapSize, mapSize))
        mapViewButton?.setFrame(
            CGRectMake(MAP_SWITCH_INSET, mapSize - MAP_SWITCH_HEIGHT - MAP_SWITCH_INSET, MAP_SWITCH_WIDTH, MAP_SWITCH_HEIGHT),
        )
        mapViewButton?.let { previewPanel?.bringSubviewToFront(it) }
        // One above the other down the right: side by side they would run into the Plan switch.
        val zoomLeft = mapSize - MAP_ZOOM_BUTTON - MAP_SWITCH_INSET
        val furtherTop = mapSize - MAP_ZOOM_BUTTON - MAP_SWITCH_INSET
        mapFurtherButton?.setFrame(CGRectMake(zoomLeft, furtherTop, MAP_ZOOM_BUTTON, MAP_ZOOM_BUTTON))
        mapCloserButton?.setFrame(CGRectMake(zoomLeft, furtherTop - MAP_ZOOM_BUTTON - MAP_SWITCH_INSET, MAP_ZOOM_BUTTON, MAP_ZOOM_BUTTON))
        mapScale?.setFrame(CGRectMake(MAP_SWITCH_INSET + 2, MAP_SWITCH_INSET, MAP_SCALE_WIDTH, MAP_LABEL_FONT + 4))
        for (item in listOf(mapCloserButton, mapFurtherButton, mapScale)) item?.let { previewPanel?.bringSubviewToFront(it) }

        val centreX = width / 2
        val centreY = height / 2
        crosshair?.path =
            UIBezierPath.bezierPathWithOvalInRect(
                CGRectMake(centreX - CROSSHAIR_SIZE / 2, centreY - CROSSHAIR_SIZE / 2, CROSSHAIR_SIZE, CROSSHAIR_SIZE),
            ).CGPath

        // A quarter ring just inside the screen's rounded corner, and what it is for beside it.
        cornerMarker?.path =
            UIBezierPath.bezierPathWithArcCenter(
                CGPointMake(CORNER_MARKER_RADIUS, height - CORNER_MARKER_RADIUS),
                radius = CORNER_MARKER_RADIUS - CORNER_MARKER_STROKE,
                startAngle = kotlin.math.PI / 2,
                endAngle = kotlin.math.PI,
                clockwise = true,
            ).CGPath

        markBanner?.setFrame(
            CGRectMake(width / 2 - BANNER_WIDTH / 2, height / 2 - CROSSHAIR_SIZE - BANNER_HEIGHT - WALL_GAP, BANNER_WIDTH, BANNER_HEIGHT),
        )

        val bottomRow = height - bottomMargin - ROW_HEIGHT
        val tabRow = bottomRow - WALL_GAP - TAB_HEIGHT
        val secondRow = tabRow - WALL_GAP - ROW_HEIGHT
        val firstRow = secondRow - WALL_GAP - ROW_HEIGHT

        fun place(names: List<String>, weights: List<Double>, top: Double, left: Double = WALL_MARGIN, room: Double = inner) {
            val total = weights.sum()
            val space = room - WALL_GAP * (names.size - 1)
            var x = left
            for ((name, weight) in names.zip(weights)) {
                val w = space * weight / total
                buttons[name]?.setFrame(CGRectMake(x, top, w, ROW_HEIGHT))
                x += w + WALL_GAP
            }
        }

        // Mirrored for the left hand: whatever is under the thumb on the right goes to the left.
        fun mirrored(names: List<String>) = if (leftHanded) names.asReversed() else names
        fun mirroredWeights(weights: List<Double>) = if (leftHanded) weights.asReversed() else weights

        place(
            mirrored(listOf(BUTTON_CANCEL, BUTTON_UNDO, BUTTON_HELP, BUTTON_HAND, BUTTON_LIGHT, BUTTON_DONE)),
            mirroredWeights(listOf(1.3, 0.7, 0.7, 0.7, 0.7, 1.6)),
            bottomRow,
        )
        tabs?.setFrame(CGRectMake(WALL_MARGIN, tabRow, inner, TAB_HEIGHT))

        // Stations: the picker across the top row, then Aim, the one that matters, under the thumb.
        place(listOf(BUTTON_PREVIOUS, BUTTON_STATION, BUTTON_NEXT, BUTTON_AUTO), listOf(0.6, 2.0, 0.6, 0.9), firstRow)
        // Aim, the one used most, under the thumb; Touch beside it.
        place(mirrored(listOf(BUTTON_TOUCH, BUTTON_AIM)), mirroredWeights(listOf(1.0, 2.0)), secondRow)

        // Draw and Annotate: the hold button two rows tall under the thumb, the choices beside it.
        val holdWidth = inner * HOLD_SHARE
        val sideWidth = inner - holdWidth - WALL_GAP
        val holdLeft = if (leftHanded) WALL_MARGIN else WALL_MARGIN + sideWidth + WALL_GAP
        val sideLeft = if (leftHanded) WALL_MARGIN + holdWidth + WALL_GAP else WALL_MARGIN
        buttons[BUTTON_HOLD]?.setFrame(CGRectMake(holdLeft, firstRow, holdWidth, ROW_HEIGHT * 2 + WALL_GAP))
        layOutStrip(kindStrip, sideLeft, firstRow, sideWidth)
        layOutStrip(symbolStrip, sideLeft, firstRow, sideWidth)
        layOutStrip(sedimentStrip, sideLeft, secondRow, sideWidth)
        sliderLabel?.setFrame(CGRectMake(sideLeft, secondRow, SLIDER_LABEL_WIDTH, ROW_HEIGHT))
        slider?.setFrame(
            CGRectMake(sideLeft + SLIDER_LABEL_WIDTH + WALL_GAP, secondRow, sideWidth - SLIDER_LABEL_WIDTH - WALL_GAP, ROW_HEIGHT),
        )

        // The introduction over the camera, between the status panel and the controls.
        val introTextWidth = inner - WALL_INSET * 2
        val introTextHeight =
            introText?.sizeThatFits(CGSizeMake(introTextWidth, WALL_ROOM_FOR_ANY_TEXT))?.useContents { this.height } ?: 0.0
        val introHeight = introTextHeight + WALL_INSET * 3 + ROW_HEIGHT
        intro?.setFrame(CGRectMake(WALL_MARGIN, maxOf(topMargin, firstRow - WALL_GAP - introHeight), inner, introHeight))
        introText?.setFrame(CGRectMake(WALL_INSET, WALL_INSET, introTextWidth, introTextHeight))
        val halfButton = (introTextWidth - WALL_GAP) / 2
        tourButton?.setFrame(CGRectMake(WALL_INSET, WALL_INSET * 2 + introTextHeight, halfButton, ROW_HEIGHT))
        introButton?.setFrame(CGRectMake(WALL_INSET + halfButton + WALL_GAP, WALL_INSET * 2 + introTextHeight, halfButton, ROW_HEIGHT))
        intro?.let { view?.bringSubviewToFront(it) }
    }

    private fun layOutStrip(strip: UIScrollView?, left: Double, top: Double, width: Double) {
        strip ?: return
        strip.setFrame(CGRectMake(left, top, width, ROW_HEIGHT))
        var x = 0.0
        for (chip in strip.subviews.filterIsInstance<UIButton>()) {
            val fits = chip.sizeThatFits(CGSizeMake(WALL_ROOM_FOR_ANY_TEXT, ROW_HEIGHT)).useContents { this.width }
            val chipWidth = fits + CHIP_PADDING * 2
            chip.setFrame(CGRectMake(x, 0.0, chipWidth, ROW_HEIGHT))
            x += chipWidth + WALL_GAP
        }
        strip.setContentSize(CGSizeMake(maxOf(0.0, x - WALL_GAP), ROW_HEIGHT))
    }

    override fun viewDidAppear(animated: Boolean) {
        super.viewDidAppear(animated)
        arView?.session?.runWithConfiguration(configuration())
        sampleTimer = NSTimer.scheduledTimerWithTimeInterval(interval = WALL_SAMPLE_SECONDS, repeats = true) { _ -> sample() }
    }

    /** World tracking with depth. */
    private fun configuration(): ARWorldTrackingConfiguration {
        val configuration = ARWorldTrackingConfiguration()
        configuration.worldAlignment = WALL_GRAVITY_AND_HEADING
        configuration.frameSemantics = WALL_DEPTH_SEMANTIC
        return configuration
    }

    // ---------------------------------------------------------------------------------------
    // Station stickers
    //
    // See StationStickers. Twice a second the camera picture is read for QR codes; a station's
    // is marked where the lidar says the middle of the code is.
    // ---------------------------------------------------------------------------------------

    /** When each station was last marked by its sticker. */
    private val stickerMarkedAt = mutableMapOf<String, Double>()

    /** The sample at which ARKit was last restarted, which it takes a moment to find its feet after. */
    private var reconfiguredAt = -1_000

    // Micro QR for the stickers, and QR for the first ones printed, which still work.
    private val barcodes =
        VNDetectBarcodesRequest().apply { setSymbologies(listOf(VNBarcodeSymbologyMicroQR, VNBarcodeSymbologyQR)) }

    /**
     * Every station sticker in [frame], each marked where it is. Read from ARKit's own camera
     * picture with the system's barcode reader, so nothing else touches the camera; located by
     * the depth at the code's middle, as Aim locates the crosshair. A sticker marks its station
     * again no sooner than half a minute after it last did, and each time is another check of
     * drift.
     */
    private fun readStickers(frame: ARFrame) {
        val found =
            runCatching {
                VNImageRequestHandler(frame.capturedImage, mapOf<Any?, Any?>()).performRequests(listOf(barcodes), null)
                barcodes.results.orEmpty().filterIsInstance<VNBarcodeObservation>()
            }.getOrDefault(emptyList())
        for (code in found) {
            val number = code.payloadStringValue?.let { StationStickers.numberIn(it) } ?: continue
            // Vision measures from the bottom left of the picture; the depth map from the top left.
            val (u, v) = code.boundingBox.useContents { (origin.x + size.width / 2) to (1 - (origin.y + size.height / 2)) }
            stickerSeen(number, frame, u, v)
        }
    }

    /**
     * Sticker [number] at ([u], [v]) in [frame]. A sticker not yet paired takes the station
     * chosen in the picker, which follows the surveyor to the nearest station, so stickers can be
     * stuck on stations in any order and on only some of them. A paired one found far from its
     * station has been stuck somewhere new, a set used again without being freed, and is paired
     * afresh the same way rather than marking a station it is no longer on.
     */
    private fun stickerSeen(number: Int, frame: ARFrame, u: Double, v: Double) {
        val paired = stickers.stationOf(number)
        if (paired != null && lastSeconds - (stickerMarkedAt[paired] ?: -1e9) < STICKER_REPEAT_SECONDS) return
        // Asked about already, or being asked now: not again until the repeat is past.
        if (lastSeconds - (stickerAskedAt[number] ?: -1e9) < STICKER_REPEAT_SECONDS) return
        if (presentedViewController != null) return
        val at = depthHit(frame, u, v) ?: return
        val movedFrom =
            paired?.takeIf { station ->
                val known = backdrop.stationPositions[station] ?: return@takeIf false
                val placed = placement?.place(at) ?: return@takeIf false
                distanceBetween(known, placed) > STICKER_MOVED_METRES
            }
        if (paired != null && movedFrom == null) {
            // A pairing made wrongly, by an earlier scan or before this check, shows here.
            val misfit = StickerCheck.misfit(paired, at, namedMarks().filter { it.stationName != paired }, backdrop.stationPositions)
            if (misfit != null) {
                askAboutSticker(number, at, paired, misfit)
                return
            }
            stickerMarks(number, paired, at, "Sticker $number: marked ${shown(paired)}", newPairing = false, movedFrom = null)
            return
        }
        if (autoStations) {
            val unnamed = newUnnamed()
            stickerMarks(number, unnamed, at, "Sticker $number is now station ${shown(unnamed)}", newPairing = true, movedFrom)
            return
        }
        val chosen = stations.getOrNull(stationIndex) ?: return
        if (lastSeconds - (stickerMarkedAt[chosen] ?: -1e9) < STICKER_REPEAT_SECONDS) return
        // Paired with the chosen station only if it fits there: the chooser follows the surveyor,
        // and is not always on the station the sticker is on.
        val misfit = StickerCheck.misfit(chosen, at, namedMarks().filter { it.stationName != chosen }, backdrop.stationPositions)
        if (misfit != null) {
            askAboutSticker(number, at, null, misfit, chosen)
            return
        }
        val saying =
            if (movedFrom != null) {
                "Sticker $number was on $movedFrom, far from here: now station ${shown(chosen)}"
            } else {
                "Sticker $number is now station ${shown(chosen)}"
            }
        stickerMarks(number, chosen, at, saying, newPairing = true, movedFrom)
    }

    /** Sticker [number] marks [name] at [at], pairing them first if [newPairing]. */
    private fun stickerMarks(number: Int, name: String, at: Coord3D, saying: String, newPairing: Boolean, movedFrom: String?) {
        if (newPairing) {
            stickers.pair(number, name)
            onStickersChanged()
        }
        stickerMarkedAt[name] = lastSeconds
        stations.indexOf(name).takeIf { it >= 0 }?.let { stationIndex = it }
        record(RawScanLog.EventKind.STICKER, "$number:$name")
        val touch = StationTouch(name, at)
        // Undo of the mark that paired the sticker undoes the pairing, so a sticker paired with
        // the wrong station can be given the right one: choose it, and show the sticker again.
        if (newPairing) newPairings[touch] = number to movedFrom
        marked(touch, saying, beeps = STICKER_BEEPS)
    }

    /** When each sticker was last asked about, so a doubtful one in view isn't asked about twice a second. */
    private val stickerAskedAt = mutableMapOf<Int, Double>()

    /**
     * Sticker [number] at [at] doesn't fit [paired], the station it is paired with, or, new, the
     * [chosen] one: asks which station it is on, offering those that fit, rather than marking
     * a station where it can't be. Not now leaves it as it was; Free unpairs it.
     */
    private fun askAboutSticker(number: Int, at: Coord3D, paired: String?, misfit: StickerCheck.Misfit, chosen: String? = null) {
        stickerAskedAt[number] = lastSeconds
        val doubted = paired ?: chosen ?: return
        record(RawScanLog.EventKind.STICKER, "$number:doubt:$doubted:${misfit.against}:${misfit.apartMetres}:${misfit.legsMetres}")
        // One buzz and no beeps: not a mark, a question.
        heavy.impactOccurred()
        val metres = { m: Float -> "${(m * 10).roundToInt() / 10f} m" }
        val title = if (paired != null) "Sticker $number isn't on $paired?" else "Which station is sticker $number on?"
        val message =
            "Here it is ${metres(misfit.apartMetres)} from the mark of ${shown(misfit.against)}, " +
                "but $doubted is ${metres(misfit.legsMetres)} from it by the legs."
        val ask = UIAlertController.alertControllerWithTitle(title, message, UIAlertControllerStyleAlert)
        val marks = namedMarks().filter { it.stationName != doubted }
        for (station in StickerCheck.fits(at, marks, backdrop.stationPositions, stations)) {
            ask.addAction(
                UIAlertAction.actionWithTitle("Station $station", UIAlertActionStyleDefault) { _ ->
                    stickerMarks(number, station, at, "Sticker $number is now station $station", newPairing = true, movedFrom = paired)
                    drawPreview()
                },
            )
        }
        ask.addAction(
            UIAlertAction.actionWithTitle("Type the station", UIAlertActionStyleDefault) { _ -> typeStickerStation(number, at, paired) },
        )
        if (paired != null) {
            ask.addAction(
                UIAlertAction.actionWithTitle("Free sticker $number", UIAlertActionStyleDestructive) { _ ->
                    stickers.unpair(number)
                    onStickersChanged()
                    say("Sticker $number freed: it will be paired again when next seen")
                },
            )
        }
        ask.addAction(UIAlertAction.actionWithTitle("Not now", UIAlertActionStyleCancel) { _ -> say("Sticker $number not used") })
        presentViewController(ask, animated = true, completion = null)
    }

    private fun typeStickerStation(number: Int, at: Coord3D, paired: String?) {
        val ask = UIAlertController.alertControllerWithTitle("Which station is sticker $number on?", null, UIAlertControllerStyleAlert)
        ask.addTextFieldWithConfigurationHandler(null)
        ask.addAction(
            UIAlertAction.actionWithTitle("OK", UIAlertActionStyleDefault) { _ ->
                val name = (ask.textFields?.firstOrNull() as? UITextField)?.text?.trim().orEmpty()
                if (name !in stations) {
                    say("No station called \"$name\"")
                } else {
                    stickerMarks(number, name, at, "Sticker $number is now station $name", newPairing = true, movedFrom = paired)
                    drawPreview()
                }
            },
        )
        ask.addAction(UIAlertAction.actionWithTitle("Cancel", UIAlertActionStyleCancel, null))
        presentViewController(ask, animated = true, completion = null)
    }

    /** Marks that paired a sticker, with the sticker and what it was paired with before, for Undo. */
    private val newPairings = mutableMapOf<StationTouch, Pair<Int, String?>>()

    /**
     * Works out the outline round the phone again, if there is new rock and the last one is a few
     * seconds old: RockDrawer on the tiles in memory, about six metres either side, in the scan's
     * own frame, off the main thread. The legs only matter to the elevation, which the outline
     * isn't drawn on. 150 ms for forty metres of passage on a Mac, so a fraction of that here, and
     * more on the phone; how long it took goes in the raw log.
     */
    private fun refreshOutline() {
        if (outlineBusy || lastSeconds - outlineAt < outlineEvery || footprint.version == outlineOfVersion) return
        val rock = ArrayList<Coord3D>(footprint.size * 8)
        tiles.forEachResidentPoint { rock.add(it) }
        if (rock.size < OUTLINE_FEWEST_POINTS || path.size < 2) return
        val walk = path.toList()
        val generation = outlineGeneration
        outlineBusy = true
        outlineAt = lastSeconds
        outlineOfVersion = footprint.version
        dispatch_async(dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_LOW.toLong(), 0u)) {
            val started = NSDate().timeIntervalSince1970
            val drawn = runCatching { RockDrawer.draw(listOf(PlacedScan(rock, walk)), emptyList()) }.getOrNull()
            val took = ((NSDate().timeIntervalSince1970 - started) * 1000).roundToInt()
            dispatch_async(dispatch_get_main_queue()) {
                outlineBusy = false
                outlineTook(took)
                if (generation != outlineGeneration || drawn == null) return@dispatch_async
                outline = drawn
                record(RawScanLog.EventKind.TAB, "outline:${rock.size}:${took}ms")
                drawPreview()
            }
        }
    }

    /**
     * Backs the outline off when it is slow, so it never costs the phone more than about a
     * quarter of one core however it turns out underground: a run over OUTLINE_SLOW_MS doubles
     * the gap before the next, up to OUTLINE_LONGEST_SECONDS, said once; a quick one halves it
     * back towards OUTLINE_SECONDS.
     */
    private fun outlineTook(ms: Int) {
        if (ms > OUTLINE_SLOW_MS) {
            outlineEvery = minOf(outlineEvery * 2, OUTLINE_LONGEST_SECONDS)
            record(RawScanLog.EventKind.TAB, "outline-slow:${ms}ms:every-${outlineEvery.roundToInt()}s")
            if (!outlineSlowSaid) {
                outlineSlowSaid = true
                say("The wall outline is slow on this phone: now every ${outlineEvery.roundToInt()} seconds")
            }
        } else if (ms < OUTLINE_SLOW_MS / 2) {
            outlineEvery = maxOf(outlineEvery / 2, OUTLINE_SECONDS)
        }
    }

    /** Twice a second: gather rock, note where the phone is, keep memory bounded, say how it is going. */
    private fun sample() {
        UIApplication.sharedApplication.idleTimerDisabled = true
        val frame = arView?.session?.currentFrame
        if (frame != null) {
            val here = cameraAt(frame)
            path.add(here)
            tiles.moveTo(here.x, here.y, here.z)
            refreshOutline()
            val reason = frame.camera.trackingStateReason
            val features = frame.rawFeaturePoints?.count?.toInt() ?: 0
            val light = frame.lightEstimate?.ambientIntensity
            record(RawScanLog.EventKind.SEEING, "$features,${light?.roundToInt() ?: ""}")
            val dark = if (light != null) light < BLIND_LUX else features == 0
            blindSamples = if (dark && features < FEW_FEATURES) blindSamples + 1 else 0
            tracking =
                when (frame.camera.trackingState) {
                    ARTrackingState.ARTrackingStateNormal -> ""
                    ARTrackingState.ARTrackingStateLimited ->
                        when (reason) {
                            ARTrackingStateReason.ARTrackingStateReasonExcessiveMotion -> TRACKING_TOO_FAST
                            ARTrackingStateReason.ARTrackingStateReasonInsufficientFeatures -> TRACKING_TOO_PLAIN
                            ARTrackingStateReason.ARTrackingStateReasonRelocalizing -> TRACKING_RELOCATING
                            else -> TRACKING_LIMITED
                        }
                    else -> TRACKING_LOST
                }
            // ARKit carried on saying all was well with the lens covered, on the motion sensors
            // alone, then jumped nearly three metres when it could see again. Dark and seeing
            // almost nothing for a second together is the camera telling us so itself.
            if (tracking.isEmpty() && blindSamples >= BLIND_SAMPLES) tracking = CAMERA_BLIND
            if (tracking.isNotEmpty()) poorTracking.add(path.size - 1)
            samplesTaken++
            // ARKit finding its feet as the scanner opens, or after it was given a new set of
            // stickers to look for: neither is the frame moving.
            val starting =
                reason == ARTrackingStateReason.ARTrackingStateReasonInitializing &&
                    (samplesTaken <= STARTUP_SAMPLES || samplesTaken - reconfiguredAt <= STARTUP_SAMPLES)
            // Lost outright, starting again after an interruption, relocalising, or blind: the
            // frame may have moved. Too fast or too plain on their own are only a wobble.
            if (!starting &&
                (
                    tracking == TRACKING_LOST || tracking == TRACKING_RELOCATING || tracking == CAMERA_BLIND ||
                        reason == ARTrackingStateReason.ARTrackingStateReasonInitializing
                    )
            ) {
                frameMayHaveMoved = true
            }
            trackingChanged(starting = starting)
            gatherDepth(frame)
            crosshairAt = centreHit(frame)
            aimingAt = crosshairAt?.let { hit -> distanceBetween(hit, here) }
            phoneAt = here
            phoneAhead = aheadOf(frame)
            readStickers(frame)
            suggestStation()
            if (jumpGuard.jumps.size > jumpsSaid) {
                jumpsSaid = jumpGuard.jumps.size
                val jumped = "Tracking jumped ${(jumpGuard.jumps.last() * 10).roundToInt() / 10f} m"
                when {
                    jumpGuard.runningAway(lastSeconds) -> restartTracking()
                    // During poor tracking, the break comes when it ends; otherwise, now.
                    trackingPoor -> frameMayHaveMoved = true
                    else -> frameBroke(jumped)
                }
            }
        }
        GC.collect()
        if (++samplesSinceCheckpoint >= WALL_CHECKPOINT_SAMPLES) {
            samplesSinceCheckpoint = 0
            checkpoint()
        }
        refreshLabels()
        drawPreview()
    }

    /**
     * Sounds the alarm the moment ARKit is unsure where the phone is, rather than leaving it to be
     * noticed in the status: a strong buzz and the status turned red. Everything captured while
     * it is unsure is suspect, and the sooner the surveyor stops and steadies the phone the less
     * there is. When it is sure again the status asks for a station to be marked again, which
     * both checks where the phone thinks it is and gives the fit another point to hold on to.
     * The few seconds while ARKit first finds its feet are not worth an alarm.
     */
    private fun trackingChanged(starting: Boolean) {
        val poor = tracking.isNotEmpty() && !starting
        if (poor && !trackingPoor) {
            trackingPoor = true
            recheckWanted = true
            record(RawScanLog.EventKind.TAB, "tracking-poor:$tracking")
            notify(UINotificationFeedbackType.UINotificationFeedbackTypeError)
            lastSaid = null
        } else if (!poor && trackingPoor) {
            trackingPoor = false
            record(RawScanLog.EventKind.TAB, "tracking-back")
            if (frameMayHaveMoved) {
                frameMayHaveMoved = false
                frameBroke("Tracking was lost")
            } else {
                notify(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
                say(TRACKING_BACK)
            }
        }
        statusPanel?.backgroundColor =
            when {
                trackingPoor -> UIColor.redColor.colorWithAlphaComponent(WALL_ALARM_DIMNESS)
                recheckWanted && allMarks.isNotEmpty() ->
                    UIColor.orangeColor.colorWithAlphaComponent(WALL_ALARM_DIMNESS)
                else -> UIColor.blackColor.colorWithAlphaComponent(WALL_PANEL_DIMNESS)
            }
    }

    /** Everything this piece has captured, as a scan, the line or patch in progress included. */
    private fun pieceSoFar(withPoints: Boolean): WallScan {
        val lines = penLines.toMutableList()
        activeStroke?.let { if (it.rawHits.size >= 2) lines.add(PenLine(it, kind, drawingOn)) }
        val painted = areas.toMutableList()
        activeArea?.let { if (it.size >= MINIMUM_AREA_HITS) painted.add(ScanArea(sediment, it.toList())) }
        val points = mutableListOf<Coord3D>()
        if (withPoints) tiles.forEachPoint { points.add(it) }
        return WallScan(
            points,
            path.toList(),
            touches.toList(),
            lines,
            stamps.toList(),
            pieceFrom,
            poorTracking.toSet(),
            jumpGuard.jumps,
            painted,
        )
    }

    /**
     * Writes the scan down as it stands, so a crash or a flat battery loses seconds rather than
     * the trip. Failing to is not worth stopping a scan for: the scan in memory is still whole.
     */
    private fun checkpoint() {
        runCatching { recorder?.flush() }
        runCatching {
            tiles.flush()
            val piece = pieceSoFar(withPoints = false)
            ScanRecovery.checkpoint(
                surfaceStore(),
                piece.path,
                piece.touches,
                piece.penLines,
                piece.stamps,
                piece.startStation,
                piece.poorTracking,
                piece.trackingJumps,
                piece.areas,
            )
        }
    }

    /**
     * Where the phone is in [frame], with any jump since the last reading taken out. Every timer
     * that reads a frame comes through here first, so the correction is current for whatever is
     * worked out from that frame next.
     */
    private fun cameraAt(frame: ARFrame): Coord3D {
        val transform = frame.camera.transform.wallFloats(DepthCamera.TRANSFORM_FLOATS)
        lastSeconds = maxOf(lastSeconds, frame.timestamp)
        val corrected =
            jumpGuard.camera(
                Coord3D(transform[12], -transform[14], transform[13]),
                frame.timestamp,
                JumpReplay.headingOf(transform),
            )
        while (jumpsRecorded < jumpGuard.jumps.size) {
            record(
                RawScanLog.EventKind.JUMP,
                "${jumpGuard.jumps[jumpsRecorded]},${jumpGuard.jumpTurns[jumpsRecorded]}",
            )
            jumpsRecorded++
        }
        return corrected
    }

    private fun record(kind: RawScanLog.EventKind, text: String = "") {
        runCatching { recorder?.event(RawScanLog.Event(lastSeconds, kind, text)) }
    }

    /** A camera reading with where the crosshair met the rock, for the recording. */
    private fun recordPose(frame: ARFrame) {
        runCatching {
            recorder?.pose(
                RawScanLog.Pose(
                    frame.timestamp,
                    trackingOf(frame),
                    frame.camera.transform.wallFloats(DepthCamera.TRANSFORM_FLOATS),
                    lastRawHit?.let { floatArrayOf(it.x, it.y, it.z) },
                ),
            )
        }
    }

    private fun trackingOf(frame: ARFrame): RawScanLog.Tracking =
        when (frame.camera.trackingState) {
            ARTrackingState.ARTrackingStateNormal -> RawScanLog.Tracking.NORMAL
            ARTrackingState.ARTrackingStateLimited -> RawScanLog.Tracking.LIMITED
            else -> RawScanLog.Tracking.NOT_AVAILABLE
        }

    /** Ten times a second while the hold button is held: one hit from the crosshair. */
    private fun penSample() {
        val frame = arView?.session?.currentFrame
        val jumpsBefore = jumpGuard.jumps.size
        val hit = frame?.let { centreHit(it) }
        frame?.let { recordPose(it) }
        hit?.let { crosshairAt = it }
        // The line grows on the map as it is drawn, a few times a second rather than every hit.
        if (++penSamplesSinceMap >= PEN_SAMPLES_PER_MAP) {
            penSamplesSinceMap = 0
            drawPreview()
        }
        // No collection here, ten times a second: the twice-a-second sample's is enough to give
        // ARKit its frames back, and every collection stops every thread. A collection landing
        // while UIKit was reading a weak reference on the main thread and Compose's renderer was
        // writing one hung the app outright on the phone, so they are kept as few as will do.
        activeArea?.let { area ->
            hit?.let { area.add(it) }
            return
        }
        val stroke = activeStroke ?: return
        if (jumpGuard.jumps.size > jumpsBefore) {
            record(RawScanLog.EventKind.LINE_BREAK)
            // Tracking jumped between the last hit and this one. The jump is taken out, but what
            // is left of it is not worth a straight line across the gap: the line so far is kept
            // as it is and a new one carries on from here, still under the same press.
            if (stroke.rawHits.size >= 2) {
                penLines.add(PenLine(stroke, kind, drawingOn))
                history.add(Captured.LINE)
            }
            val next = PenStroke()
            next.smoothing = smoothing
            activeStroke = next
            hit?.let { next.add(it) }
            return
        }
        if (hit != null) stroke.add(hit)
    }

    /**
     * The point on the rock under the crosshair, from the middle of the depth map: the median of
     * a small patch, so a single bad pixel at the centre does not throw the pen a metre.
     *
     * The middle of the depth map is the middle of the camera image, and ARSCNView fills the
     * screen from the middle of that image, so the crosshair drawn at the screen's centre is
     * looking at this pixel whichever way up the phone is held.
     */
    private fun centreHit(frame: ARFrame): Coord3D? {
        lastRawHit = null
        var reading = AimReading.NONE
        val hit = depthHit(frame, 0.5, 0.5, keep = true) { reading = it }
        showAimReading(reading)
        return hit
    }

    /** How far the crosshair's distance can be believed, from the last look through it. */
    private var aimReading = AimReading.NONE

    /**
     * Green over rock measured well, amber dashed over a doubtful distance, red with short dashes
     * over nothing in range. Dashes as well as colour, for red and green that look alike, and for
     * rock that happens to be the same colour as the crosshair.
     */
    private fun showAimReading(reading: AimReading) {
        if (reading == aimReading) return
        aimReading = reading
        val cross = crosshair ?: return
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        cross.strokeColor = aimColour(reading).CGColor
        cross.lineDashPattern =
            when (reading) {
                AimReading.GOOD -> null
                AimReading.POOR -> listOf(NSNumber(double = 6.0), NSNumber(double = 3.0))
                AimReading.NONE -> listOf(NSNumber(double = 2.0), NSNumber(double = 3.0))
            }
        CATransaction.commit()
    }

    private fun aimColour(reading: AimReading): UIColor =
        when (reading) {
            AimReading.GOOD -> UIColor.greenColor
            AimReading.POOR -> UIColor.orangeColor
            AimReading.NONE -> UIColor.redColor
        }

    /**
     * The point on the rock at ([u], [v]) in the camera picture, each nought to one from its top
     * left, the median of a small patch of the depth map there. With [keep], the uncorrected hit
     * is kept for the recording.
     */
    private fun depthHit(
        frame: ARFrame,
        u: Double,
        v: Double,
        keep: Boolean = false,
        graded: ((AimReading) -> Unit)? = null,
    ): Coord3D? {
        cameraAt(frame)
        val depth = frame.smoothedSceneDepth ?: frame.sceneDepth ?: return null
        val map = depth.depthMap ?: return null
        val camera = frame.camera
        val (imageWidth, imageHeight) =
            camera.imageResolution.useContents { width.roundToInt() to height.roundToInt() }
        if (imageWidth <= 0 || imageHeight <= 0) return null

        CVPixelBufferLockBaseAddress(map, kCVPixelBufferLock_ReadOnly)
        try {
            val width = CVPixelBufferGetWidth(map).toInt()
            val height = CVPixelBufferGetHeight(map).toInt()
            if (width <= 0 || height <= 0) return null
            val bytes = CVPixelBufferGetBaseAddress(map)?.reinterpret<ByteVar>() ?: return null
            val rowBytes = CVPixelBufferGetBytesPerRow(map).toInt()
            val column = (u * width).roundToInt().coerceIn(CENTRE_PATCH, width - 1 - CENTRE_PATCH)
            val row = (v * height).roundToInt().coerceIn(CENTRE_PATCH, height - 1 - CENTRE_PATCH)
            val patch = mutableListOf<Float>()
            for (r in row - CENTRE_PATCH..row + CENTRE_PATCH) {
                val depths = (bytes + r.toLong() * rowBytes)!!.reinterpret<FloatVar>()
                for (c in column - CENTRE_PATCH..column + CENTRE_PATCH) {
                    val metres = depths[c]
                    if (metres.isFinite() && metres >= WALL_NEAREST_METRES && metres <= WALL_FURTHEST_METRES) {
                        patch.add(metres)
                    }
                }
            }
            if (graded != null) graded(gradePatch(depth, width, height, column, row, patch))
            if (patch.size < CENTRE_MINIMUM) return null
            patch.sort()
            val lens =
                DepthCamera.forDepthImage(
                    intrinsics = camera.intrinsics.wallFloats(DepthCamera.INTRINSICS_FLOATS),
                    imageWidth = imageWidth,
                    imageHeight = imageHeight,
                    depthWidth = width,
                    depthHeight = height,
                    transform = camera.transform.wallFloats(DepthCamera.TRANSFORM_FLOATS),
                )
            val raw = lens.pointAt(column, row, patch[patch.size / 2])
            if (keep) lastRawHit = raw
            return jumpGuard.correct(raw)
        } finally {
            CVPixelBufferUnlockBaseAddress(map, kCVPixelBufferLock_ReadOnly)
        }
    }

    /** The patch's reading: [depths] are those of it in range, with the lidar's confidence in the pixels. */
    private fun gradePatch(depth: ARDepthData, width: Int, height: Int, column: Int, row: Int, depths: List<Float>): AimReading {
        val size = (2 * CENTRE_PATCH + 1) * (2 * CENTRE_PATCH + 1)
        val confidence = depth.confidenceMap
        var doubted = 0
        if (confidence != null) {
            CVPixelBufferLockBaseAddress(confidence, kCVPixelBufferLock_ReadOnly)
            try {
                val bytes = CVPixelBufferGetBaseAddress(confidence)?.reinterpret<UByteVar>()
                if (bytes != null &&
                    CVPixelBufferGetWidth(confidence).toInt() == width &&
                    CVPixelBufferGetHeight(confidence).toInt() == height
                ) {
                    val rowBytes = CVPixelBufferGetBytesPerRow(confidence).toInt()
                    val map = depth.depthMap
                    CVPixelBufferGetBaseAddress(map)?.reinterpret<ByteVar>()?.let { depthBytes ->
                        val depthRowBytes = CVPixelBufferGetBytesPerRow(map).toInt()
                        for (r in row - CENTRE_PATCH..row + CENTRE_PATCH) {
                            val grades = bytes + r.toLong() * rowBytes
                            val metres = (depthBytes + r.toLong() * depthRowBytes)!!.reinterpret<FloatVar>()
                            for (c in column - CENTRE_PATCH..column + CENTRE_PATCH) {
                                val m = metres[c]
                                if (!m.isFinite() || m < WALL_NEAREST_METRES || m > WALL_FURTHEST_METRES) continue
                                if (grades!![c] <= WALL_LOW_CONFIDENCE) doubted++
                            }
                        }
                    }
                }
            } finally {
                CVPixelBufferUnlockBaseAddress(confidence, kCVPixelBufferLock_ReadOnly)
            }
        }
        return AimReading.of(size, depths, depths.size - doubted, CENTRE_MINIMUM)
    }

    /** The passage scanner's walk of the depth map, into the tiles instead of a list. */
    private fun gatherDepth(frame: ARFrame) {
        val depth = frame.smoothedSceneDepth ?: frame.sceneDepth ?: return
        val map = depth.depthMap ?: return
        val confidence = depth.confidenceMap
        val camera = frame.camera
        val (imageWidth, imageHeight) =
            camera.imageResolution.useContents { width.roundToInt() to height.roundToInt() }
        if (imageWidth <= 0 || imageHeight <= 0) return

        CVPixelBufferLockBaseAddress(map, kCVPixelBufferLock_ReadOnly)
        if (confidence != null) CVPixelBufferLockBaseAddress(confidence, kCVPixelBufferLock_ReadOnly)
        try {
            val width = CVPixelBufferGetWidth(map).toInt()
            val height = CVPixelBufferGetHeight(map).toInt()
            if (width <= 0 || height <= 0) return
            val depthBytes = CVPixelBufferGetBaseAddress(map)?.reinterpret<ByteVar>() ?: return
            val depthRowBytes = CVPixelBufferGetBytesPerRow(map).toInt()
            val gradeBytes = confidence?.let { CVPixelBufferGetBaseAddress(it)?.reinterpret<ByteVar>() }
            val gradeRowBytes = confidence?.let { CVPixelBufferGetBytesPerRow(it).toInt() } ?: 0
            val grades =
                if (gradeBytes != null &&
                    CVPixelBufferGetWidth(confidence).toInt() == width &&
                    CVPixelBufferGetHeight(confidence).toInt() == height
                ) {
                    gradeBytes
                } else {
                    null
                }
            val lens =
                DepthCamera.forDepthImage(
                    intrinsics = camera.intrinsics.wallFloats(DepthCamera.INTRINSICS_FLOATS),
                    imageWidth = imageWidth,
                    imageHeight = imageHeight,
                    depthWidth = width,
                    depthHeight = height,
                    transform = camera.transform.wallFloats(DepthCamera.TRANSFORM_FLOATS),
                )
            val columns = (width + WALL_PIXEL_STEP - 1) / WALL_PIXEL_STEP
            val rows = (height + WALL_PIXEL_STEP - 1) / WALL_PIXEL_STEP
            val rawDepths = if (recorder != null) FloatArray(columns * rows) { Float.NaN } else null
            val rawGrades = if (recorder != null && grades != null) ByteArray(columns * rows) else ByteArray(0)
            var row = 0
            while (row < height) {
                val depths = (depthBytes + row.toLong() * depthRowBytes)!!.reinterpret<FloatVar>()
                val rowGrades = grades?.let { (it + row.toLong() * gradeRowBytes)!!.reinterpret<UByteVar>() }
                var column = 0
                while (column < width) {
                    val metres = depths[column]
                    if (rawDepths != null) {
                        val at = (row / WALL_PIXEL_STEP) * columns + column / WALL_PIXEL_STEP
                        rawDepths[at] = metres
                        if (rowGrades != null && rawGrades.isNotEmpty()) rawGrades[at] = rowGrades[column].toByte()
                    }
                    val graded = rowGrades == null || rowGrades[column] > WALL_LOW_CONFIDENCE
                    if (graded && metres.isFinite() && metres >= WALL_NEAREST_METRES && metres <= WALL_FURTHEST_METRES) {
                        val point = lens.pointAt(column, row, metres)
                        val placed = jumpGuard.correct(point.x, point.y, point.z)
                        if (tiles.add(placed.x, placed.y, placed.z)) footprint.add(placed.x, placed.y)
                    }
                    column += WALL_PIXEL_STEP
                }
                row += WALL_PIXEL_STEP
            }
            if (rawDepths != null) {
                runCatching {
                    recorder?.frame(
                        RawScanLog.Frame(
                            frame.timestamp,
                            trackingOf(frame),
                            camera.transform.wallFloats(DepthCamera.TRANSFORM_FLOATS),
                            camera.intrinsics.wallFloats(DepthCamera.INTRINSICS_FLOATS),
                            imageWidth,
                            imageHeight,
                            width,
                            height,
                            WALL_PIXEL_STEP,
                            rawDepths,
                            rawGrades,
                        ),
                    )
                }.onFailure { problem ->
                    // Never worth stopping a scan for, but worth saying: the first recording on a
                    // phone lost every frame to an error nobody saw.
                    if (!recordingProblem) {
                        recordingProblem = true
                        lastSaid = "Raw recording stopped: ${problem.message}"
                    }
                }
            }
        } finally {
            CVPixelBufferUnlockBaseAddress(map, kCVPixelBufferLock_ReadOnly)
            if (confidence != null) CVPixelBufferUnlockBaseAddress(confidence, kCVPixelBufferLock_ReadOnly)
        }
    }

    /**
     * A plan of what has been captured, drawn as the survey's own plan is: on paper, north up,
     * each kind of line in the colour it will have in the drawing, areas shaded, the centreline
     * red. Until two stations are marked it shows only the scan, in the scan's own frame; once
     * they place it, it shows the survey's centreline, stations and existing drawing too, faded,
     * so what is still to draw stands out. It follows the phone, a blue dot with a line the way
     * it faces, and a ring where the crosshair meets the rock, which is where the next mark,
     * line or symbol will go.
     */
    private fun drawPreview() {
        val placed = placement
        // The elevation needs the scan placed among the legs it is unrolled along.
        val onElevation = mapOnElevation && placed != null
        val view = if (onElevation) backdrop.elevation else backdrop.plan
        var using: ScanPlacement? = placed
        fun viewOf(point: Coord3D): Coord2D? {
            val p = using?.place(point) ?: point
            return if (onElevation) backdrop.toElevation(p) else backdrop.toPlan(p)
        }
        fun planOf(point: Coord3D): Coord2D = viewOf(point) ?: Coord2D(0f, 0f)

        /**
         * A line in the current view, in runs: on the elevation, points nearest different legs
         * can land on opposite sides of the page, and are not joined across it.
         */
        fun runsOf(points: List<Coord3D>): List<List<Coord2D>> {
            val runs = mutableListOf<MutableList<Coord2D>>()
            var last: Coord2D? = null
            for (point in points) {
                val at = viewOf(point)
                if (at == null) {
                    last = null
                    continue
                }
                val previous = last
                if (previous == null || kotlin.math.hypot(at.x - previous.x, at.y - previous.y) > MAP_BREAK_METRES) {
                    runs.add(mutableListOf())
                }
                runs.last().add(at)
                last = at
            }
            return runs
        }

        /**
         * Draws [what] placed as its own stretch of tracking was: this one's live placement, or
         * an earlier one's as it was when tracking broke. An earlier stretch can only be shown
         * once this one is placed too, as there is otherwise nothing to line the two up by.
         */
        fun inEpoch(of: Int, what: () -> Unit) {
            using = if (of == epoch) placed else epochPlacements[of]
            if (of == epoch || (placed != null && using != null)) what()
            using = placed
        }

        val size = previewPanel?.frame?.useContents { this.size.width } ?: WALL_PREVIEW_SIZE
        // The same ground whatever the size: enlarged, the map is a magnifier, not a wider view,
        // so what was too small to read in the corner can be read.
        val metres = mapMetres
        val scale = size / (2 * metres)
        val centre = phoneAt?.let { viewOf(it) } ?: Coord2D(0f, 0f)
        fun screen(p: Coord2D) = CGPointMake(size / 2 + (p.x - centre.x) * scale, size / 2 + (p.y - centre.y) * scale)

        val paths = mutableMapOf<MapPen, UIBezierPath>()
        fun pathFor(pen: MapPen) = paths.getOrPut(pen) { UIBezierPath() }
        fun line(pen: MapPen, points: List<Coord2D>, close: Boolean = false) {
            if (points.size < 2) return
            val drawn = pathFor(pen)
            drawn.moveToPoint(screen(points.first()))
            for (p in points.drop(1)) drawn.addLineToPoint(screen(p))
            if (close) drawn.closePath()
        }
        fun dot(pen: MapPen, at: Coord2D, radius: Double) {
            val c = screen(at).useContents { x to y }
            pathFor(pen).appendPath(
                UIBezierPath.bezierPathWithOvalInRect(CGRectMake(c.first - radius, c.second - radius, radius * 2, radius * 2)),
            )
        }
        fun cross(pen: MapPen, at: Coord2D) {
            val (x, y) = screen(at).useContents { x to y }
            val drawn = pathFor(pen)
            drawn.moveToPoint(CGPointMake(x - MAP_STATION_CROSS, y))
            drawn.addLineToPoint(CGPointMake(x + MAP_STATION_CROSS, y))
            drawn.moveToPoint(CGPointMake(x, y - MAP_STATION_CROSS))
            drawn.addLineToPoint(CGPointMake(x, y + MAP_STATION_CROSS))
        }
        fun area(sediment: Sediment, hits: List<Coord3D>, faded: Boolean) {
            // Floor patches belong on the plan only.
            if (onElevation) return
            val outline = AreaOutline.hull(hits.map { planOf(it) })
            if (outline.size >= 3) line(MapPen.area(sediment.colour, faded), outline, close = true)
        }
        fun kindLine(points: List<Coord3D>, of: LineKind, drawnOn: DrawnOn?) {
            // Solid where the line belongs, dashed where it is only for finding your way.
            val belongs =
                drawnOn?.let { it == (if (onElevation) DrawnOn.ELEVATION else DrawnOn.PLAN) }
                    ?: if (onElevation) of.onElevation else of.onPlan
            val pen = MapPen.line(of.colour, faded = false, dashed = !belongs, width = MAP_LINE_WIDTH)
            val runs = runsOf(points)
            for (run in runs) line(pen, run, close = of.closed && runs.size == 1)
        }
        fun track(points: List<Coord3D>) {
            for (run in runsOf(points)) line(MapPen.TRACK, run)
        }
        fun dotAt(pen: MapPen, point: Coord3D, radius: Double) {
            viewOf(point)?.let { dot(pen, it, radius) }
        }

        // What the survey already has, only once the scan is placed among it.
        if (placed != null) {
            for (l in view.lines) {
                if (l.isArea) line(MapPen.area(l.colour, faded = true), l.points, close = true)
                else line(MapPen.line(l.colour, faded = true, dashed = false, width = MAP_BACKDROP_WIDTH), l.points)
            }
            for (s in view.symbols) dot(MapPen.SYMBOL_FADED, s, MAP_SYMBOL_RADIUS)
            for ((a, b) in view.splays) line(MapPen.SPLAY, listOf(a, b))
            for ((a, b) in view.legs) line(MapPen.CENTRELINE, listOf(a, b))
            for (at in view.stations.values) cross(MapPen.STATION, at)
        }

        // Station names, and the chosen station ringed: where to aim next. Before the scan is
        // placed, only the chosen one, where one mark and the compass guess it is.
        val labels = mutableListOf<Pair<CValue<CGPoint>, String>>()
        val chosen = if (autoStations) null else stations.getOrNull(stationIndex)
        val edge = size / 2 - MAP_EDGE_INSET
        fun inView(p: Coord2D): Boolean {
            val (x, y) = screen(p).useContents { x to y }
            return abs(x - size / 2) <= edge && abs(y - size / 2) <= edge
        }
        val chosenAt: Coord2D? =
            if (placed != null) {
                for ((name, at) in view.stations) {
                    if (name == chosen || !inView(at)) continue
                    // Zoomed out they would be on top of one another: one to each patch of map.
                    val point = screen(at)
                    val (x, y) = point.useContents { x to y }
                    val crowded =
                        metres > MapZoom.DEFAULT &&
                            labels.any { (other, _) ->
                                other.useContents { abs(this.x - x) < MAP_LABEL_SPACING_X && abs(this.y - y) < MAP_LABEL_SPACING_Y }
                            }
                    if (!crowded) labels.add(point to name)
                }
                chosen?.let { view.stations[it] }
            } else {
                val guess = guessPlacement(trustedMarks(), backdrop)
                chosen?.let { backdrop.stationPositions[it] }?.let { at -> guess?.unplace(at) }?.let { planOf(it) }
            }
        if (chosen != null && chosenAt != null) {
            if (inView(chosenAt)) {
                dot(MapPen.CHOSEN, chosenAt, MAP_CHOSEN_RADIUS)
                labels.add(screen(chosenAt) to chosen)
            } else {
                // Off the map: a pointer on its edge the way to go, with how far.
                val (x, y) = screen(chosenAt).useContents { x - size / 2 to y - size / 2 }
                val reach = edge / maxOf(abs(x), abs(y))
                val pointer = CGPointMake(size / 2 + x * reach, size / 2 + y * reach)
                val metresAway = kotlin.math.hypot(chosenAt.x - centre.x, chosenAt.y - centre.y)
                pathFor(MapPen.CHOSEN).appendPath(
                    pointer.useContents {
                        UIBezierPath.bezierPathWithOvalInRect(
                            CGRectMake(this.x - MAP_CHOSEN_RADIUS, this.y - MAP_CHOSEN_RADIUS, MAP_CHOSEN_RADIUS * 2, MAP_CHOSEN_RADIUS * 2),
                        )
                    },
                )
                labels.add(pointer to "$chosen ${metresAway.roundToInt()} m")
            }
        }
        // Unnamed stations, where they were marked, until they are worked out.
        for (mark in pendingMarks()) {
            val at = viewOf(mark.inScan) ?: continue
            if (!inView(at)) continue
            dot(MapPen.CHOSEN, at, MAP_CHOSEN_RADIUS)
            labels.add(screen(at) to shown(mark.stationName))
        }
        showLabels(labels, chosen, size)

        // The rock seen, on the plan only: a cell of the plan has no one place on the elevation.
        fun seen(of: SeenFootprint) {
            if (onElevation) return
            val shape = of.shape()
            val cell = of.cellMetres
            val up = phoneAt?.z ?: 0f
            fun runs(runs: List<SeenFootprint.Run>, pen: MapPen) {
                for (run in runs) {
                    val west = run.fromX * cell
                    val east = (run.toX + 1) * cell
                    val south = run.y * cell
                    val north = south + cell
                    val corners =
                        listOf(
                            planOf(Coord3D(west, south, up)),
                            planOf(Coord3D(east, south, up)),
                            planOf(Coord3D(east, north, up)),
                            planOf(Coord3D(west, north, up)),
                        )
                    // A long run can cross the map with every corner off it: its box is what counts.
                    val onScreen = corners.map { p -> screen(p).useContents { x to y } }
                    if (onScreen.maxOf { it.first } < 0 || onScreen.minOf { it.first } > size ||
                        onScreen.maxOf { it.second } < 0 || onScreen.minOf { it.second } > size
                    ) {
                        continue
                    }
                    line(pen, corners, close = true)
                }
            }
            runs(shape.seen, MapPen.SEEN)
            runs(shape.walls, MapPen.SEEN_WALL)
            runs(shape.open, MapPen.SEEN_OPEN)
        }
        for ((of, seenThere) in footprints) inEpoch(of) { seen(seenThere) }
        // The outline round the phone: walls solid, where the passage goes on unseen dashed.
        outline?.takeIf { !onElevation }?.let { drawn ->
            for (wall in drawn.walls) for (run in runsOf(wall)) line(MapPen.OUTLINE, run)
            for (boulder in drawn.boulders) for (run in runsOf(boulder + boulder.take(1))) line(MapPen.OUTLINE, run)
            for (gap in drawn.unseen) for (run in runsOf(gap)) line(MapPen.OUTLINE_UNSEEN, run)
        }

        for (leg in earlierLegs) {
            inEpoch(leg.epoch) {
                track(leg.path)
                for (a in leg.areas) area(a.sediment, a.hits, faded = false)
                for ((points, pen) in leg.lines) kindLine(points, pen.kind, pen.view)
                for (at in leg.stamps) dotAt(MapPen.SYMBOL, at, MAP_SYMBOL_RADIUS)
            }
        }
        for ((of, touch) in pastMarks) inEpoch(of) { dotAt(MapPen.MARK, touch.inScan, MAP_MARK_RADIUS) }
        track(path)
        for (a in areas) area(a.sediment, a.hits, faded = false)
        activeArea?.let { area(sediment, it, faded = false) }
        for (l in penLines) kindLine(l.stroke.line(), l.kind, l.view)
        activeStroke?.let { kindLine(it.line(), kind, drawingOn) }
        for (stamp in stamps) dotAt(MapPen.SYMBOL, stamp.inScan, MAP_SYMBOL_RADIUS)
        for (touch in allMarks) dotAt(MapPen.MARK, touch.inScan, MAP_MARK_RADIUS)

        // The cursor last, on top of everything. On the elevation the phone's facing is left out:
        // which way along the passage it points is not something the unrolled view can show.
        crosshairAt?.let { dotAt(MapPen.AIM, it, MAP_AIM_RADIUS) }
        val here = phoneAt?.let { viewOf(it) }
        val ahead = phoneAhead?.let { viewOf(it) }
        if (here != null) {
            if (ahead != null && !onElevation) line(MapPen.FACING, listOf(here, ahead))
            dot(MapPen.PHONE, here, MAP_PHONE_RADIUS)
        }
        mapViewButton?.setTitle(if (mapOnElevation) "Elevation" else "Plan", forState = UIControlStateNormal)
        mapViewButton?.backgroundColor =
            if (mapOnElevation) UIColor.purpleColor.colorWithAlphaComponent(0.85) else UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)

        for (pen in paths.keys) {
            if (pen !in mapLayers) {
                val layer = CAShapeLayer()
                pen.style(layer)
                previewPanel?.layer?.addSublayer(layer)
                mapLayers[pen] = layer
            }
        }
        // Back to front by the pen's order, whatever order they were first needed in.
        for ((pen, layer) in mapLayers.entries.sortedBy { it.key.order }) {
            layer.path = paths[pen]?.CGPath
            previewPanel?.layer?.addSublayer(layer)
        }
    }

    /**
     * Unmistakable that a station was marked, without looking: a pattern of buzzes, rising beeps
     * like the instrument's when a leg comes in, three for a sticker that marked itself and two
     * for a mark made by hand, and the station's name large in the middle of the screen. The
     * first sticker ever recognised was only said in the status panel, and went unnoticed.
     */
    private fun confirm(station: String, beeps: Int) {
        Beeper.play(beeps)
        for (i in 0 until beeps) {
            NSTimer.scheduledTimerWithTimeInterval(interval = i * BEEP_SPACING_SECONDS, repeats = false) { _ ->
                heavy.impactOccurred()
            }
        }
        val banner = markBanner ?: return
        banner.text = "✓ ${shown(station)}"
        banner.alpha = 1.0
        banner.hidden = false
        view?.bringSubviewToFront(banner)
        UIView.animateWithDuration(BANNER_FADE_SECONDS, delay = BANNER_SECONDS, options = 0u, animations = { banner.alpha = 0.0 }, completion = null)
    }

    /** Station names on the map, from a pool of text layers reused from one drawing to the next. */
    private fun showLabels(labels: List<Pair<CValue<CGPoint>, String>>, chosen: String?, size: Double) {
        val map = previewPanel ?: return
        while (mapLabels.size < labels.size) {
            val text = CATextLayer()
            text.fontSize = MAP_LABEL_FONT
            text.contentsScale = UIScreen.mainScreen.scale
            map.layer.addSublayer(text)
            mapLabels.add(text)
        }
        for ((i, text) in mapLabels.withIndex()) {
            val label = labels.getOrNull(i)
            text.hidden = label == null
            if (label == null) continue
            val (point, name) = label
            val isChosen = name.substringBefore(' ') == chosen
            text.string = name
            text.foregroundColor =
                (if (isChosen) MAP_CHOSEN_TEXT else MAP_STATION_TEXT).CGColor
            val (x, y) = point.useContents { x to y }
            val width = MAP_LABEL_WIDTH
            // Beside the point, kept inside the map.
            val left = (x + MAP_LABEL_GAP).coerceAtMost(size - width).coerceAtLeast(0.0)
            text.frame = CGRectMake(left, (y - MAP_LABEL_FONT - 2).coerceAtLeast(0.0), width, MAP_LABEL_FONT + 4)
            map.layer.addSublayer(text)
        }
    }

    /** A metre ahead of the phone, level, the way the camera faces: for the map's cursor. */
    private fun aheadOf(frame: ARFrame): Coord3D? {
        val m = frame.camera.transform.wallFloats(DepthCamera.TRANSFORM_FLOATS)
        // The camera looks along its minus z. In the scan's axes, east is ARKit's x, north its
        // minus z and up its y.
        val east = -m[8]
        val north = m[10]
        val level = kotlin.math.hypot(east, north)
        if (level < 0.2f) return null
        return jumpGuard.correct(Coord3D(m[12] + east / level, -m[14] + north / level, m[13]))
    }

    private fun viewName() = if (mapOnElevation) "elevation" else "plan"

    private fun refreshLabels() {
        val station = stations.getOrNull(stationIndex)
        val pending = pendingMarks()
        val waiting = pending.joinToString(" ") { shown(it.stationName) }
        buttons[BUTTON_STATION]?.setTitle(
            when {
                pending.isNotEmpty() -> waiting
                autoStations -> AUTO_PICKER
                else -> station?.let { if (isShot(it)) it else "$it (not shot yet)" } ?: NO_STATIONS
            },
            forState = UIControlStateNormal,
        )
        // Auto lit when on; the arrows have nothing to choose between.
        buttons[BUTTON_AUTO]?.backgroundColor =
            if (autoStations) {
                UIColor.colorWithRed(0.1, green = 0.6, blue = 0.2, alpha = 0.9)
            } else {
                UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
            }
        for (arrow in listOf(BUTTON_PREVIOUS, BUTTON_NEXT)) {
            buttons[arrow]?.enabled = !autoStations
            buttons[arrow]?.alpha = if (autoStations) DISABLED_ALPHA else 1.0
        }
        val canUndo = history.isNotEmpty() || activeStroke != null || activeArea != null
        buttons[BUTTON_UNDO]?.enabled = canUndo
        buttons[BUTTON_UNDO]?.alpha = if (canUndo) 1.0 else DISABLED_ALPHA
        // The hand holding the phone: its thumb points to the side the big buttons are on.
        setIcon(BUTTON_HAND, "hand.raised.fill", mirrored = leftHanded)
        buttons[BUTTON_HAND]?.setAccessibilityLabel(if (leftHanded) "Left handed" else "Right handed")
        buttons[BUTTON_HOLD]?.setTitle(
            when {
                activeStroke != null -> "Drawing\n${kind.label.lowercase()} (${viewName()})..."
                activeArea != null -> "Painting\n${sediment.label.lowercase()}..."
                tab == Tab.ANNOTATE -> "Hold to paint\n${sediment.label.lowercase()}"
                else -> "Hold to draw\n${kind.label.lowercase()} (${viewName()})"
            },
            forState = UIControlStateNormal,
        )
        sliderLabel?.text = "Smooth ${(smoothing * 100).roundToInt()}%"

        val marked = touches.map { it.stationName }.distinct()
        val leg = (if (piecesHandedOver > 0) "Leg ${piecesHandedOver + 1}" else "Scan") + (pieceFrom?.let { " from ${shown(it)}" } ?: "")
        val counts =
            "${penLines.size} lines · ${stamps.size} symbols" + (if (areas.isNotEmpty()) " · ${areas.size} areas" else "") +
                if (piecesHandedOver > 0) " (+$earlierLineCount lines, $earlierStampCount symbols in earlier legs)" else ""
        val lines = buildList {
            if (tracking.isNotEmpty()) add(tracking)
            add("$leg · $counts")
            if (statusOpen) {
                add("${tiles.boxCount} boxes of rock")
                add(if (marked.isEmpty()) "No stations marked" else "Marked: " + marked.joinToString(", ") { shown(it) })
                add(
                    aimingAt?.let {
                        "Crosshair on rock ${(it * 10).roundToInt() / 10f} m away" +
                            if (aimReading == AimReading.POOR) " (doubtful)" else ""
                    } ?: "Crosshair: no rock in range",
                )
            }
            // One station pins where the scan is but not which way it points: that comes from the
            // phone's compass, which indoors and underground can be tens of degrees out.
            if (marked.size == 1 && piecesHandedOver == 0 && pending.isEmpty()) add("Mark another station to fix the direction")
            if (pending.isNotEmpty()) {
                val more = StationIdentifier.MARKS_NEEDED - pending.size - namedMarks().size
                add(identifyNote ?: if (more > 0) "Mark $more more to work out which stations" else NO_STATIONS_FIT)
            }
            if (recheckWanted && allMarks.isNotEmpty() && !trackingPoor) add(RECHECK_WANTED)
            lastSaid?.let { add(it) }
            suggested?.takeIf { it == stations.getOrNull(stationIndex) && it !in allMarks.map { m -> m.stationName } }
                ?.let { add("Nearest station: $it") }
            if (!statusOpen) add("Tap for more")
        }
        status?.text = lines.joinToString("\n")
        view?.setNeedsLayout()
    }

    private fun say(message: String) {
        lastSaid = message
        haptics.prepare()
        haptics.impactOccurred()
        refreshLabels()
    }

    private fun currentFrame(): ARFrame? = arView?.session?.currentFrame

    // ---------------------------------------------------------------------------------------
    // Stations
    // ---------------------------------------------------------------------------------------

    /**
     * The survey has a new station: a partner shot a leg on the instrument while this was open.
     * It is offered to be marked next, with a buzz that says so, without leaving whatever tab the
     * surveyor is on: they may be halfway along a wall. Called for splays too, with no newest,
     * so they appear on the map as they are shot.
     */
    fun stationsChanged(names: List<String>, newest: String?, centreline: SurveyBackdrop) {
        // Before the new centreline: a station the picker already offered as upcoming is still
        // new when its leg is shot.
        val before = stations.filter { isShot(it) }.toSet()
        backdrop = centreline.keepingDrawingOf(backdrop)
        placement = livePlacement(trustedMarks(), backdrop)
        val chosen = stations.getOrNull(stationIndex)
        stations.clear()
        stations.addAll(names + backdrop.upcoming.filter { it !in names })
        if (newest != null && newest !in before) {
            // The chooser stays where it was. Whoever scans is usually behind the instrument,
            // still at the station before: in Goat Church the chooser jumped to each new station
            // as its leg came in, and the station being stood at was marked under the new name.
            // The nearest-station suggestion moves it on when they get there.
            stationIndex = stations.indexOf(chosen).takeIf { it >= 0 } ?: maxOf(0, stations.indexOf(newest))
            record(RawScanLog.EventKind.TAB, "station-added:$newest")
            notify(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
            say("Station $newest added: choose it when you reach it")
            refreshLabels()
        } else {
            // A splay: the same station stays chosen, and the map shows the new shot.
            stationIndex = stations.indexOf(chosen).takeIf { it >= 0 } ?: stationIndex.coerceIn(0, maxOf(0, stations.lastIndex))
            refreshLabels()
        }
        // A leg shot may be what an unnamed mark was waiting for.
        identifyPending()?.let { say(it) }
        drawPreview()
    }

    @Suppress("unused")
    @ObjCAction
    fun noOp() = Unit

    @Suppress("unused")
    @ObjCAction
    fun previousStation() {
        if (autoStations) return
        pickedAt = lastSeconds
        stepStation(-1)
    }

    @Suppress("unused")
    @ObjCAction
    fun nextStation() {
        if (autoStations) return
        pickedAt = lastSeconds
        stepStation(1)
    }

    private fun stepStation(by: Int) {
        if (stations.isEmpty()) return
        stationIndex = (stationIndex + by + stations.size) % stations.size
        refreshLabels()
        drawPreview()
    }

    /**
     * Picks the station the surveyor is most likely about to mark, so they need not page through
     * a few hundred to find it: the one nearest the crosshair, or failing that the phone, from
     * the marks so far and, with only one, the compass. Said once as it changes, and never
     * straight after the surveyor has chosen one themselves.
     */
    private fun suggestStation() {
        if (autoStations) return
        val guess = guessPlacement(trustedMarks(), backdrop) ?: return
        val near =
            nearestStation(backdrop, guess, phoneAt, crosshairAt, justMarked = allMarks.lastOrNull()?.stationName)
                ?: return
        if (near == suggested) return
        suggested = near
        // Not over the hand, and not straight after a mark, whose confirmation it would bury.
        if (lastSeconds - pickedAt < MANUAL_PICK_SECONDS || lastSeconds - markedAt < AFTER_MARK_SECONDS) return
        val index = stations.indexOf(near)
        if (index < 0 || index == stationIndex) return
        stationIndex = index
        record(RawScanLog.EventKind.TAB, "suggested:$near")
        haptics.impactOccurred()
        refreshLabels()
        drawPreview()
    }

    @Suppress("unused")
    @ObjCAction
    fun aimStation() {
        val picked = stations.getOrNull(stationIndex)
        if (picked == null && !autoStations) return
        val hit = currentFrame()?.let { centreHit(it) }
        GC.collect()
        if (hit == null) {
            say(NO_ROCK_UNDER_CROSSHAIR)
            return
        }
        val name = if (autoStations) unnamedAt(hit) else picked ?: return
        currentFrame()?.let { recordPose(it) }
        val doubt = if (aimReading == AimReading.POOR) ": the reading was doubtful (orange), so check it" else ""
        markChecked(name, hit, RawScanLog.EventKind.MARK_AIM) { station -> "Marked ${shown(station)} by aiming$doubt" }
    }

    /**
     * Marks [name] at [at], unless the mark doesn't fit the stations already marked and another
     * station does: then asks which it is first. The chooser can be on the wrong station, and
     * a mark under the wrong name turns the scan placed by it; see StickerCheck.
     */
    private fun markChecked(name: String, at: Coord3D, kind: RawScanLog.EventKind, said: (String) -> String) {
        val others = namedMarks().filter { it.stationName != name }
        val misfit = if (autoStations) null else StickerCheck.misfit(name, at, others, backdrop.stationPositions)
        val fits = if (misfit == null) emptyList() else StickerCheck.fits(at, others, backdrop.stationPositions, stations)
        if (misfit == null || fits.isEmpty()) {
            record(kind, name)
            marked(StationTouch(name, at), said(name))
            return
        }
        record(RawScanLog.EventKind.TAB, "mark-doubt:$name:${misfit.against}:${misfit.apartMetres}:${misfit.legsMetres}")
        heavy.impactOccurred()
        val metres = { m: Float -> "${(m * 10).roundToInt() / 10f} m" }
        val ask =
            UIAlertController.alertControllerWithTitle(
                "Is this ${fits.first()}, not $name?",
                "Here it is ${metres(misfit.apartMetres)} from the mark of ${shown(misfit.against)}, " +
                    "but $name is ${metres(misfit.legsMetres)} from it by the legs.",
                UIAlertControllerStyleAlert,
            )
        for (station in fits) {
            ask.addAction(
                UIAlertAction.actionWithTitle("Station $station", UIAlertActionStyleDefault) { _ ->
                    stations.indexOf(station).takeIf { it >= 0 }?.let { stationIndex = it }
                    record(kind, station)
                    marked(StationTouch(station, at), said(station))
                    drawPreview()
                },
            )
        }
        ask.addAction(
            UIAlertAction.actionWithTitle("$name anyway", UIAlertActionStyleDefault) { _ ->
                record(kind, name)
                marked(StationTouch(name, at), said(name))
                drawPreview()
            },
        )
        ask.addAction(UIAlertAction.actionWithTitle("Cancel", UIAlertActionStyleCancel) { _ -> say("Not marked") })
        presentViewController(ask, animated = true, completion = null)
    }

    @Suppress("unused")
    @ObjCAction
    fun touchStation() {
        val picked = stations.getOrNull(stationIndex)
        if (picked == null && !autoStations) return
        val frame = currentFrame()
        val transform = frame?.camera?.transform?.wallFloats(DepthCamera.TRANSFORM_FLOATS)
        frame?.let { cameraAt(it) }
        GC.collect()
        if (transform == null) return
        frame?.let { recordPose(it) }
        val corner = jumpGuard.correct(touchPointInScan(transform, PhoneCorners.bottomLeftInCamera(model)))
        val name = if (autoStations) unnamedAt(corner) else picked ?: return
        markChecked(name, corner, RawScanLog.EventKind.MARK_TOUCH) { station -> "Marked ${shown(station)} by touch" }
    }

    /**
     * A station marked. If this piece already has a mark of another station, the leg between them
     * is complete: it is handed over as a scan of its own, anchored at both ends, and the next
     * piece carries on from this same mark.
     */
    private fun marked(touch: StationTouch, said: String, beeps: Int = MARK_BEEPS) {
        confirm(touch.stationName, beeps)
        markedAt = lastSeconds
        // Ahead of the instrument: kept, and placed by once the leg to it is shot.
        val saying =
            if (isShot(touch.stationName) || UnnamedStations.isUnnamed(touch.stationName)) {
                said
            } else {
                "$said, not shot yet: it places the scan once it is"
            }
        // A station marked before, in this leg or an earlier one: how far apart the two marks are
        // is how far the phone has drifted between them, give or take the marking itself.
        val before = trustedMarks().lastOrNull { it.stationName == touch.stationName }
        val apart = before?.let { distanceBetween(it.inScan, touch.inScan) }
        val cm = apart?.let { (it * 100).roundToInt() }
        val check =
            when {
                apart == null -> ""
                apart > SLIP_METRES -> {
                    notify(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
                    ": $cm cm from its last mark. Tracking slipped, or the ring wasn't on the mark (Undo if so). " +
                        "Marks from before are set aside: mark another station"
                }
                apart > RECHECK_POOR_METRES -> {
                    notify(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
                    ": $cm cm from its last mark. If the ring wasn't on the mark, Undo and aim again"
                }
                else -> ": $cm cm from its last mark"
            }
        allMarks.add(touch)
        if (apart != null && apart > SLIP_METRES) {
            // Every mark made before this one was made in a frame that has since moved by this
            // much: from here on only this one and those after it place the scan.
            record(RawScanLog.EventKind.TAB, "slip:$cm")
            slips.add(trustedFrom)
            trustedFrom = allMarks.lastIndex
            recheckWanted = true
        }
        placement = livePlacement(trustedMarks(), backdrop)
        touches.add(touch)
        history.add(Captured.MARK)
        recheckWanted = false
        trackingChanged(starting = false)
        // A leg stays open while it has unnamed marks: saved now it would be placed without them.
        val workedOut = identifyPending(touch)
        val latest = touches.last()
        if (touches.any { it.stationName != latest.stationName } && worthALeg() && pendingMarks().isEmpty()) {
            handOverPiece(latest, check)
        } else {
            say((workedOut ?: saying) + check)
            if (autoStations) drawPreview() else stepStation(1)
        }
    }

    /**
     * Whether this piece has enough in it to be a leg of its own. Marking stations one after
     * another before drawing anything, as a surveyor does to fix the direction first, gave legs
     * of nothing but two marks, and left the drawing that followed in a leg with one mark and the
     * compass's direction. So a leg ends at a station only once something has been drawn,
     * stamped or painted in it, or the walk is long enough for drift to matter.
     */
    private fun worthALeg(): Boolean =
        penLines.isNotEmpty() || stamps.isNotEmpty() || areas.isNotEmpty() ||
            (activeStroke?.rawHits?.size ?: 0) >= 2 || !activeArea.isNullOrEmpty() ||
            walkedThisPiece() >= LEG_WALK_METRES

    private fun walkedThisPiece(): Float = path.zipWithNext { a, b -> distanceBetween(a, b) }.sum()

    private fun handOverPiece(endMark: StationTouch, check: String) {
        // A line or patch in progress is ended here, kept in this leg, and carried on in the next
        // from the same point, so a wall drawn past a station is one continuous line on paper.
        val drawing = activeStroke
        val painting = activeArea
        record(RawScanLog.EventKind.PIECE, endMark.stationName)
        // The next leg starts with the station before this one as well as this one, so its
        // direction is fixed by two stations from the start rather than by the compass.
        val trusted = trustedMarks()
        val before = touches.lastOrNull { it.stationName != endMark.stationName && trusted.any { mark -> mark === it } }
        if (!savePiece()) {
            say("Could not save the leg to ${endMark.stationName}: carrying on as one scan")
            return
        }
        before?.let { touches.add(it) }
        touches.add(endMark)
        carriedMarks = touches.size
        pieceFrom = endMark.stationName
        if (drawing != null) {
            val next = PenStroke()
            next.smoothing = smoothing
            drawing.rawHits.lastOrNull()?.let { next.add(it) }
            activeStroke = next
        }
        if (painting != null) activeArea = mutableListOf()
        notify(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
        val legName = (before?.stationName?.let { "$it to " } ?: "to ") + endMark.stationName
        say("Leg $legName saved$check. Carrying on: it stays on the map")
        if (!autoStations) stepStation(1)
        drawPreview()
    }

    /**
     * Hands this piece over as a scan and starts an empty one: the rock, track, marks and
     * drawing all begin again. False, with nothing changed, if it could not be saved.
     */
    private fun savePiece(): Boolean {
        runCatching { recorder?.flush() }
        val piece = pieceSoFar(withPoints = true)
        if (!onScanned(piece)) return false
        piecesHandedOver++
        earlierLegs.add(
            EarlierLeg(
                epoch,
                path.toList(),
                piece.penLines.map { it.stroke.line() to it },
                piece.stamps.map { it.inScan },
                piece.areas,
            ),
        )
        earlierLineCount += piece.penLines.size
        earlierStampCount += piece.stamps.size
        runCatching { ScanRecovery.start(surfaceStore(), surveyName) }
        tiles = SurfaceTiles(WALL_VOXEL_METRES, ScanRecovery.tileSink(surfaceStore()))
        path.clear()
        poorTracking.clear()
        touches.clear()
        carriedMarks = 0
        penLines.clear()
        stamps.clear()
        areas.clear()
        history.clear()
        recorder = newRecorder()
        return true
    }

    /** Whether this piece has anything of its own: marks made in it, drawing, or a walk. */
    private fun pieceHasAnything(): Boolean =
        touches.size > carriedMarks || penLines.isNotEmpty() || stamps.isNotEmpty() || areas.isNotEmpty() ||
            walkedThisPiece() >= BREAK_WALK_METRES

    /**
     * Tracking broke: it was lost, the camera was interrupted or blind, or the frame jumped. On a
     * walk round a house, a leg drawn well before such a break was dragged a metre off by the
     * mark made after it, because a leg is placed as one piece by marks at both ends and the
     * frame had moved between them. So the leg ends here, placed by the marks made before the
     * break, and what comes after is a new leg with nothing carried over, placed by marks made
     * after it.
     */
    private fun frameBroke(why: String) {
        if (activeArea != null) paintUp()
        if (activeStroke != null) penUp()
        record(RawScanLog.EventKind.PIECE, "break:$why")
        epochPlacements[epoch] = placement
        val unnamedLeft = pendingMarks().size
        if (pieceHasAnything()) {
            if (!savePiece()) {
                say("$why. Could not save what came before: carrying on as one scan")
                return
            }
        } else {
            touches.clear()
            carriedMarks = 0
            history.clear()
        }
        allMarks.mapTo(pastMarks) { epoch to it }
        allMarks.clear()
        trustedFrom = 0
        slips.clear()
        epoch++
        newStretch()
        placement = null
        pieceFrom = null
        recheckWanted = true
        notify(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
        say(
            "$why. What came before is saved as it was. Mark two stations to place what comes next" +
                if (unnamedLeft > 0) ". $unnamedLeft unnamed in that leg: name them in Wall scans" else "",
        )
        drawPreview()
    }

    /**
     * ARKit has lost itself and is not coming back: see JumpGuard.runningAway. Its tracking is
     * started again from nothing, which is the only cure, and whatever was captured since the
     * runaway began, a second or two of rock and track in no particular place, is thrown away.
     * What came before it was saved when the first jump broke the leg. Then, as after any break,
     * two stations place what comes next.
     */
    private fun restartTracking() {
        stopSampling()
        activeStroke = null
        activeArea = null
        record(RawScanLog.EventKind.TAB, "tracking-restart")
        epochPlacements[epoch] = placement
        discardPiece()
        allMarks.mapTo(pastMarks) { epoch to it }
        allMarks.clear()
        trustedFrom = 0
        slips.clear()
        epoch++
        newStretch()
        placement = null
        pieceFrom = null
        jumpGuard = JumpGuard()
        jumpsSaid = 0
        trackingPoor = false
        frameMayHaveMoved = false
        recheckWanted = true
        phoneAt = null
        phoneAhead = null
        crosshairAt = null
        // ARKit finds its feet again after this, which is not a fresh alarm.
        reconfiguredAt = samplesTaken
        arView?.session?.runWithConfiguration(
            configuration(),
            ARSessionRunOptionResetTracking or ARSessionRunOptionRemoveExistingAnchors,
        )
        notify(UINotificationFeedbackType.UINotificationFeedbackTypeError)
        say(TRACKING_RESTARTED)
        drawPreview()
    }

    /** A new stretch of tracking: a footprint of its own, and the last stretch's outline dropped. */
    private fun newStretch() {
        footprint = SeenFootprint()
        footprints[epoch] = footprint
        outline = null
        outlineOfVersion = -1
        outlineGeneration++
    }

    /** Starts this piece again empty, without handing over what it had: it is not to be trusted. */
    private fun discardPiece() {
        runCatching { recorder?.flush() }
        runCatching { ScanRecovery.start(surfaceStore(), surveyName) }
        tiles = SurfaceTiles(WALL_VOXEL_METRES, ScanRecovery.tileSink(surfaceStore()))
        path.clear()
        poorTracking.clear()
        touches.clear()
        carriedMarks = 0
        penLines.clear()
        stamps.clear()
        areas.clear()
        history.clear()
        recorder = newRecorder()
    }

    // ---------------------------------------------------------------------------------------
    // Drawing and painting
    // ---------------------------------------------------------------------------------------

    @Suppress("unused")
    @ObjCAction
    fun holdDown() {
        when (tab) {
            Tab.DRAW -> penDown()
            Tab.ANNOTATE -> paintDown()
            Tab.STATIONS -> Unit
        }
    }

    @Suppress("unused")
    @ObjCAction
    fun holdUp() {
        if (activeArea != null) paintUp() else penUp()
    }

    private fun startSampling() {
        if (penTimer == null) {
            penTimer = NSTimer.scheduledTimerWithTimeInterval(interval = PEN_SAMPLE_SECONDS, repeats = true) { _ -> penSample() }
        }
    }

    private fun stopSampling() {
        penTimer?.invalidate()
        penTimer = null
    }

    private fun penDown() {
        if (activeStroke != null || activeArea != null) return
        val stroke = PenStroke()
        stroke.smoothing = smoothing
        activeStroke = stroke
        record(RawScanLog.EventKind.PEN_DOWN, kind.name)
        startSampling()
        refreshLabels()
    }

    private fun penUp() {
        stopSampling()
        val stroke = activeStroke ?: return
        activeStroke = null
        record(RawScanLog.EventKind.PEN_UP)
        if (stroke.rawHits.size >= 2) {
            penLines.add(PenLine(stroke, kind, drawingOn))
            history.add(Captured.LINE)
            say("${kind.label} line drawn")
        } else {
            say(NO_LINE)
        }
    }

    private fun paintDown() {
        if (activeStroke != null || activeArea != null) return
        activeArea = mutableListOf()
        record(RawScanLog.EventKind.PAINT_DOWN, sediment.name)
        startSampling()
        refreshLabels()
    }

    private fun paintUp() {
        stopSampling()
        val hits = activeArea ?: return
        activeArea = null
        record(RawScanLog.EventKind.PAINT_UP)
        if (hits.size >= MINIMUM_AREA_HITS) {
            areas.add(ScanArea(sediment, hits.toList()))
            history.add(Captured.AREA)
            say("${sediment.label} painted")
        } else {
            say(NO_AREA)
        }
        drawPreview()
    }

    @Suppress("unused")
    @ObjCAction
    fun smoothingChanged() {
        smoothing = slider?.value ?: smoothing
        activeStroke?.smoothing = smoothing
        // The slider reaches the line being drawn, or the last one finished if none is.
        if (activeStroke == null) penLines.lastOrNull()?.stroke?.smoothing = smoothing
        refreshLabels()
        drawPreview()
    }

    @Suppress("unused")
    @ObjCAction
    fun selectKind(sender: UIButton) {
        kind = kinds.getOrNull(sender.tag.toInt()) ?: return
        record(RawScanLog.EventKind.KIND, kind.name)
        highlight(kindStrip, kinds.indexOf(kind))
        refreshLabels()
    }

    @Suppress("unused")
    @ObjCAction
    fun selectSediment(sender: UIButton) {
        sediment = Sediment.entries.getOrNull(sender.tag.toInt()) ?: return
        record(RawScanLog.EventKind.KIND, sediment.name)
        highlight(sedimentStrip, sediment.ordinal)
        refreshLabels()
    }

    /** A chip on the symbol row: stamps that symbol where the crosshair meets the rock. */
    @Suppress("unused")
    @ObjCAction
    fun stampSymbol(sender: UIButton) {
        val symbol = PALETTE.getOrNull(sender.tag.toInt()) ?: return
        val frame = currentFrame()
        val hit = frame?.let { centreHit(it) }
        val facing = frame?.camera?.transform?.wallFloats(DepthCamera.TRANSFORM_FLOATS)?.let { DepthCamera.bearingOf(it) }
        GC.collect()
        if (hit == null) {
            say(NO_ROCK_UNDER_CROSSHAIR)
            return
        }
        // Turned back by any jump too, so a water-flow arrow stamped after one still points downstream.
        stamps.add(SymbolStamp(symbol, hit, ((facing ?: 0f) + jumpGuard.headingCorrection + 360) % 360))
        history.add(Captured.STAMP)
        frame?.let { recordPose(it) }
        record(RawScanLog.EventKind.STAMP, symbol.name)
        say("Stamped ${symbolLabel(symbol)}")
        drawPreview()
    }

    @Suppress("unused")
    @ObjCAction
    fun tabChanged() {
        val chosen = Tab.entries.getOrNull(tabs?.selectedSegmentIndex?.toInt() ?: 0) ?: return
        // Changing tab mid-press would leave a line or patch with nothing to end it.
        holdUp()
        tab = chosen
        record(RawScanLog.EventKind.TAB, tab.name)
        showTab()
    }

    /**
     * The phone's torch, beside the camera. ARKit tracks by following detail in the camera
     * picture, which needs the rock lit; the lidar does not, but it is not what tracks the phone.
     */
    @Suppress("unused")
    @ObjCAction
    fun toggleLight() {
        torch(!torchOn)
    }

    private fun torch(on: Boolean) {
        val camera = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo) ?: return
        if (!camera.hasTorch) return
        if (!camera.lockForConfiguration(null)) return
        camera.torchMode = if (on) AVCaptureTorchModeOn else AVCaptureTorchModeOff
        camera.unlockForConfiguration()
        torchOn = on
        record(RawScanLog.EventKind.TAB, if (on) "light-on" else "light-off")
        setIcon(BUTTON_LIGHT, if (on) "flashlight.on.fill" else "flashlight.off.fill")
        buttons[BUTTON_LIGHT]?.tintColor = if (on) UIColor.blackColor else UIColor.whiteColor
        buttons[BUTTON_LIGHT]?.backgroundColor =
            if (on) UIColor.yellowColor else UIColor.blackColor.colorWithAlphaComponent(WALL_BUTTON_DIMNESS)
    }

    @Suppress("unused")
    @ObjCAction
    fun toggleHand() {
        leftHanded = !leftHanded
        NSUserDefaults.standardUserDefaults.setBool(leftHanded, forKey = LEFT_HANDED_KEY)
        refreshLabels()
        view?.setNeedsLayout()
    }

    @Suppress("unused")
    @ObjCAction
    fun toggleStatus() {
        statusOpen = !statusOpen
        refreshLabels()
    }

    /**
     * Drawing in plan or in elevation, and the map with it. Lines drawn in elevation can be drawn
     * at any time, as everything is captured in three dimensions; the map can only show the
     * elevation once two stations place the scan among the legs it unrolls along.
     */
    @Suppress("unused")
    @ObjCAction
    fun toggleMapView() {
        holdUp()
        mapOnElevation = !mapOnElevation
        record(RawScanLog.EventKind.TAB, if (mapOnElevation) "map-elevation" else "map-plan")
        say(
            when {
                !mapOnElevation -> "Drawing in plan: walls are the passage's sides"
                placement == null -> "Drawing in elevation: floor and roof. The map shows it once two stations are marked"
                else -> "Drawing in elevation: walls are the floor and roof"
            },
        )
        refreshLabels()
        drawPreview()
    }

    @Suppress("unused")
    @ObjCAction
    fun mapCloser() = zoomMap(MapZoom.closer(mapMetres))

    @Suppress("unused")
    @ObjCAction
    fun mapFurther() = zoomMap(MapZoom.further(mapMetres))

    /** A step for each time the fingers have moved half as far apart again, or two thirds as close. */
    @Suppress("unused")
    @ObjCAction
    fun mapPinched(pinch: UIPinchGestureRecognizer) {
        if (pinch.state != UIGestureRecognizerStateChanged) return
        when {
            pinch.scale >= MAP_PINCH_STEP -> zoomMap(MapZoom.closer(mapMetres))
            pinch.scale <= 1 / MAP_PINCH_STEP -> zoomMap(MapZoom.further(mapMetres))
            else -> return
        }
        pinch.scale = 1.0
    }

    private fun zoomMap(metres: Double) {
        if (metres == mapMetres) return
        mapMetres = metres
        NSUserDefaults.standardUserDefaults.setDouble(metres, forKey = MAP_METRES_KEY)
        record(RawScanLog.EventKind.TAB, "map-zoom:$metres")
        haptics.impactOccurred()
        showMapZoom()
        drawPreview()
    }

    private fun showMapZoom() {
        mapScale?.text = "±${mapMetres.roundToInt()} m"
        val canCloser = MapZoom.closer(mapMetres) != mapMetres
        val canFurther = MapZoom.further(mapMetres) != mapMetres
        mapCloserButton?.enabled = canCloser
        mapCloserButton?.alpha = if (canCloser) 1.0 else DISABLED_ALPHA
        mapFurtherButton?.enabled = canFurther
        mapFurtherButton?.alpha = if (canFurther) 1.0 else DISABLED_ALPHA
    }

    @Suppress("unused")
    @ObjCAction
    fun toggleMap() {
        mapLarge = !mapLarge
        view?.setNeedsLayout()
        view?.layoutIfNeeded()
        drawPreview()
    }

    /**
     * Takes back the newest thing captured in this leg: the line or patch in progress if the hold
     * button is still held, otherwise the last mark, line, symbol or area, whichever came last.
     * The rock is not touched: it is not something the surveyor added, and the scan needs all of
     * it. A leg already handed over is a scan of its own, reviewed in Tools, Wall scans.
     */
    @Suppress("unused")
    @ObjCAction
    fun undo() {
        record(RawScanLog.EventKind.UNDO, if (activeStroke != null) "drawing" else history.lastOrNull()?.name ?: "")
        if (activeStroke != null || activeArea != null) {
            stopSampling()
            activeStroke = null
            activeArea = null
            say("Dropped what was being drawn")
            drawPreview()
            return
        }
        when (history.removeLastOrNull()) {
            Captured.MARK -> touches.removeLastOrNull()?.let { touch ->
                stickerMarkedAt.remove(touch.stationName)
                newPairings.remove(touch)?.let { (sticker, before) ->
                    if (before != null) stickers.pair(sticker, before) else stickers.unpair(sticker)
                    onStickersChanged()
                }
                allMarks.removeLastOrNull()
                // Taking back the mark that let stations be worked out takes that back too.
                if (identifications.lastOrNull()?.trigger === touch) {
                    rename(identifications.removeLast().names.entries.associate { (from, to) -> to to from })
                }
                askedAtMarks = 0
                // Taking back the mark that said tracking slipped takes back the slip: it may have
                // been a mis-aim, and the marks before are trusted again.
                if (trustedFrom > allMarks.lastIndex && slips.isNotEmpty()) trustedFrom = slips.removeLast()
                placement = livePlacement(trustedMarks(), backdrop)
                // Back to that station, so marking it again is one tap.
                stations.indexOf(touch.stationName).takeIf { it >= 0 }?.let { stationIndex = it }
                say("Took back the mark on ${shown(touch.stationName)}")
            }
            Captured.LINE -> penLines.removeLastOrNull()?.let { say("Took back the ${it.kind.label.lowercase()} line") }
            Captured.STAMP -> stamps.removeLastOrNull()?.let { say("Took back ${symbolLabel(it.symbol)}") }
            Captured.AREA -> areas.removeLastOrNull()?.let { say("Took back the ${it.sediment.label.lowercase()}") }
            null -> say(if (piecesHandedOver > 0) NOTHING_TO_UNDO_IN_LEG else NOTHING_TO_UNDO)
        }
        drawPreview()
    }

    @Suppress("unused")
    @ObjCAction
    fun showIntro() {
        intro?.hidden = false
        intro?.let { view?.bringSubviewToFront(it) }
    }

    /**
     * The whole tour, the app's own (see ScannerTour), as a sheet over the scanner. A sheet, not
     * full screen, so the scanner underneath stays where it is: it doesn't disappear and appear
     * again, which would start a second sampling timer. Drawn on the main thread, as the app is.
     */
    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    @Suppress("unused")
    @ObjCAction
    fun showTour() {
        var sheet: UIViewController? = null
        val tour =
            androidx.compose.ui.window.ComposeUIViewController(configure = { parallelRendering = false }) {
                androidx.compose.material3.MaterialTheme {
                    ScannerTourContent(ScannerTour.PAGES, whatsNew = false, onDone = { sheet?.dismissViewControllerAnimated(true, completion = null) })
                }
            }
        sheet = tour
        tour.modalPresentationStyle = UIModalPresentationPageSheet
        presentViewController(tour, animated = true, completion = null)
    }

    @Suppress("unused")
    @ObjCAction
    fun hideIntro() {
        intro?.hidden = true
        NSUserDefaults.standardUserDefaults.setBool(true, forKey = INTRO_SEEN_KEY)
    }

    @Suppress("unused")
    @ObjCAction
    fun cancelScan() {
        if (finished) return
        // Cancel sits beside Undo, and throws away the rock as well as the marks; a scan with
        // anything in it is asked about first.
        if (history.isEmpty() && tiles.boxCount == 0) {
            discard()
            return
        }
        val ask =
            UIAlertController.alertControllerWithTitle(
                if (piecesHandedOver > 0) "Discard this leg?" else "Discard this scan?",
                if (piecesHandedOver > 0) {
                    "Legs already handed over are kept. What this one has captured since will be thrown away."
                } else {
                    "The rock, marks, lines and symbols captured so far will be thrown away."
                },
                UIAlertControllerStyleAlert,
            )
        ask.addAction(UIAlertAction.actionWithTitle("Keep scanning", UIAlertActionStyleCancel, null))
        ask.addAction(UIAlertAction.actionWithTitle("Discard", UIAlertActionStyleDestructive) { _ -> discard() })
        presentViewController(ask, animated = true, completion = null)
    }

    private fun discard() {
        if (finished) return
        finished = true
        record(RawScanLog.EventKind.CANCEL)
        stopEverything()
        runCatching { ScanRecovery.clear(surfaceStore()) }
        onClosed()
        dismissViewControllerAnimated(true, null)
    }

    @Suppress("unused")
    @ObjCAction
    fun finish() {
        if (finished) return
        if (pendingMarks().isNotEmpty() && !askedAtDone) {
            askedAtDone = true
            askWhich { finish() }
            return
        }
        finished = true
        val piece = pieceSoFar(withPoints = true)
        activeStroke = null
        activeArea = null
        stopEverything()
        record(RawScanLog.EventKind.DONE)
        // Written out before the scan is handed over, which is when it is moved beside the scan.
        runCatching { recorder?.flush() }
        // After a leg has been handed over, the last piece may be nothing but the mark it carried
        // on from: worth no scan of its own. Rock counts: this once left out the rock, and a
        // chamber swept past the last station marked was thrown away on Done without a word.
        val nothingNew =
            piecesHandedOver > 0 && piece.touches.size <= carriedMarks && piece.penLines.isEmpty() &&
                piece.stamps.isEmpty() && piece.areas.isEmpty() && piece.points.size < LEFTOVER_ROCK_BOXES
        onClosed()
        dismissViewControllerAnimated(true) {
            if (nothingNew) {
                runCatching { ScanRecovery.clear(surfaceStore()) }
            } else if (onScanned(piece)) {
                // Only once the scan is saved with the survey: if it could not be, the checkpoint
                // is what brings it back next time.
                runCatching { ScanRecovery.clear(surfaceStore()) }
            }
        }
    }

    private fun stopEverything() {
        if (torchOn) torch(false)
        sampleTimer?.invalidate()
        sampleTimer = null
        stopSampling()
        arView?.session?.pause()
    }

    override fun viewDidDisappear(animated: Boolean) {
        super.viewDidDisappear(animated)
        stopEverything()
    }
}

/** What the recording says about itself: enough to read it back and know what took it. */
private fun rawHeader(stations: List<String>, startStation: String?): String {
    fun quoted(text: String) = "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    val device = UIDevice.currentDevice
    return "{" +
        "\"format\":\"sexytopo-raw-wall-scan\"," +
        "\"device\":${quoted(device.model)}," +
        "\"machine\":${quoted(machineModel())}," +
        "\"system\":${quoted(device.systemName + " " + device.systemVersion)}," +
        "\"stations\":[${stations.joinToString(",") { quoted(it) }}]," +
        "\"startStation\":${startStation?.let { quoted(it) } ?: "null"}," +
        "\"depthStep\":$WALL_PIXEL_STEP," +
        "\"jumpGuard\":{\"maximumSpeed\":${JumpGuard.DEFAULT_MAXIMUM_SPEED}," +
        "\"minimumJump\":${JumpGuard.DEFAULT_MINIMUM_JUMP}}" +
        "}"
}

/** Where the app keeps its surveys, which is where an unfinished scan is kept too. */
private fun surfaceStore() = surveyFileStore

private fun distanceBetween(a: Coord3D, b: Coord3D): Float {
    val dx = a.x - b.x
    val dy = a.y - b.y
    val dz = a.z - b.z
    return kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
}

/** The model identifier, such as iPhone18,1, which is what tells one phone's size from another's. */
@OptIn(ExperimentalForeignApi::class)
private fun machineModel(): String =
    memScoped {
        val system = alloc<utsname>()
        uname(system.ptr)
        system.machine.toKString()
    }

private fun symbolLabel(symbol: Symbol): String = symbol.name.lowercase().replace('_', ' ')

/** A leg already handed over, kept to draw on the map, with the stretch of tracking it was in. */
private class EarlierLeg(
    val epoch: Int,
    val path: List<Coord3D>,
    val lines: List<Pair<List<Coord3D>, PenLine>>,
    val stamps: List<Coord3D>,
    val areas: List<ScanArea>,
)

/** What Undo can take back. */
private enum class Captured { MARK, LINE, STAMP, AREA }

/**
 * One way of drawing on the map: a colour, a width, dashed or not, filled or not, and where it
 * goes back to front. A data class, so pens that draw alike share one layer.
 */
@OptIn(ExperimentalForeignApi::class)
private data class MapPen(
    val order: Int,
    val rgb: Int,
    val alpha: Double,
    val width: Double,
    val dashed: Boolean = false,
    val fill: Boolean = false,
    val fillAlpha: Double = 0.0,
) {
    fun style(layer: CAShapeLayer) {
        val colour = colourOf(rgb, alpha)
        layer.strokeColor = colour.CGColor
        layer.fillColor = if (fill) colourOf(rgb, fillAlpha).CGColor else null
        layer.lineWidth = width
        layer.lineCap = kCALineCapRound
        layer.lineJoin = kCALineJoinRound
        if (dashed) layer.lineDashPattern = listOf(NSNumber(double = 3.0), NSNumber(double = 3.0))
    }

    companion object {
        private const val FADED = 0.45

        fun line(colour: Colour, faded: Boolean, dashed: Boolean, width: Double) =
            MapPen(if (faded) 1 else 5, colour.baseValue, if (faded) FADED else 1.0, width, dashed)

        fun area(colour: Colour, faded: Boolean) =
            MapPen(if (faded) 0 else 4, colour.baseValue, if (faded) FADED else 0.8, 1.0, fill = true,
                fillAlpha = if (faded) 0.12 else 0.25)

        /** Rock seen, filled in under everything; and the edge of what has been, darker. */
        val SEEN = MapPen(-3, 0x606060, 0.0, 0.0, fill = true, fillAlpha = 0.22)
        val SEEN_WALL = MapPen(-2, 0x303030, 0.0, 0.0, fill = true, fillAlpha = 0.55)

        /** The edge of what has been seen with no wall at it: the side not yet looked at. */
        val SEEN_OPEN = MapPen(-2, 0xFF8C00, 0.0, 0.0, fill = true, fillAlpha = 0.7)

        /** The live outline: what Draw passage from rock would draw round the phone. */
        val OUTLINE = MapPen(-1, 0x000000, 0.9, 1.6)
        val OUTLINE_UNSEEN = MapPen(-1, 0xFF8C00, 1.0, 1.6, dashed = true)

        val SYMBOL_FADED = MapPen(1, 0x8B4513, FADED, 1.0, fill = true, fillAlpha = FADED)
        val CENTRELINE = MapPen(2, 0xE00000, 0.9, 1.4)
        val SPLAY = MapPen(1, 0xE00000, 0.35, 0.8)
        val STATION = MapPen(2, 0xE00000, 0.9, 1.2)
        val TRACK = MapPen(3, 0x808080, 0.7, 1.0, dashed = true)
        val SYMBOL = MapPen(6, 0x8B4513, 1.0, 1.0, fill = true, fillAlpha = 1.0)
        val MARK = MapPen(7, 0xFF8C00, 1.0, 2.0)
        val AIM = MapPen(8, 0xD000D0, 1.0, 2.0)
        val CHOSEN = MapPen(8, 0xFF8C00, 1.0, 2.5)
        val FACING = MapPen(9, 0x0060FF, 1.0, 2.0)
        val PHONE = MapPen(9, 0x0060FF, 1.0, 1.0, fill = true, fillAlpha = 1.0)

        private fun colourOf(rgb: Int, alpha: Double): UIColor =
            UIColor.colorWithRed(
                ((rgb shr 16) and 0xFF) / 255.0,
                green = ((rgb shr 8) and 0xFF) / 255.0,
                blue = (rgb and 0xFF) / 255.0,
                alpha = alpha,
            )
    }
}

/** Formations first: what a surveyor in Swildon's will reach for most. */
private val PALETTE =
    listOf(
        Symbol.STALACTITE,
        Symbol.STALAGMITE,
        Symbol.COLUMN,
        Symbol.CURTAIN,
        Symbol.STRAWS,
        Symbol.HELICTITES,
        Symbol.CRYSTALS,
        Symbol.GOUR,
        Symbol.WATER_FLOW,
        Symbol.AIR_DRAUGHT,
        Symbol.BLOCKS,
        Symbol.DEBRIS,
        Symbol.SAND,
        Symbol.CLAY,
        Symbol.PEBBLES,
        Symbol.GUANO,
        Symbol.GRADIENT,
        Symbol.TOO_TIGHT,
        Symbol.ENTRANCE,
    )

@OptIn(ExperimentalForeignApi::class)
private inline fun <reified T : CStructVar> CValue<T>.wallFloats(count: Int): FloatArray =
    useContents {
        val floats = ptr.reinterpret<FloatVar>()
        FloatArray(count) { floats[it] }
    }

private val WALL_GRAVITY_AND_HEADING = ARWorldAlignment.ARWorldAlignmentGravityAndHeading

private val WALL_FULL_SCREEN = UIModalPresentationFullScreen

private val WALL_DEPTH_SEMANTIC: ARFrameSemantics =
    when {
        ARWorldTrackingConfiguration.supportsFrameSemantics(ARFrameSemanticSmoothedSceneDepth) ->
            ARFrameSemanticSmoothedSceneDepth
        ARWorldTrackingConfiguration.supportsFrameSemantics(ARFrameSemanticSceneDepth) ->
            ARFrameSemanticSceneDepth
        else -> ARFrameSemanticNone
    }

/** Five centimetres: fine enough to draw from, coarse enough for a long walk. */
private const val WALL_VOXEL_METRES = 0.05f

private const val WALL_PIXEL_STEP = 2
private const val WALL_NEAREST_METRES = 0.25f
private const val WALL_FURTHEST_METRES = 5f
private val WALL_LOW_CONFIDENCE: UByte = 0u

/** Two pixels either side of the centre: a five-by-five patch. */
private const val CENTRE_PATCH = 2
private const val CENTRE_MINIMUM = 5

private const val WALL_SAMPLE_SECONDS = 0.5

/** Ten samples at half a second: a checkpoint every five seconds. */
private const val WALL_CHECKPOINT_SAMPLES = 10
private const val PEN_SAMPLE_SECONDS = 0.1

private const val ROWS = 5
private const val ROW_HEIGHT = 48.0
private const val WALL_MARGIN = 16.0
private const val WALL_GAP = 8.0
private const val WALL_INSET = 8.0
/** The least room above the status panel and below the last row, where there is no safe area. */
private const val WALL_TOP = 24.0
private const val WALL_BOTTOM = 24.0
private const val WALL_PANEL_DIMNESS = 0.45
private const val WALL_BUTTON_DIMNESS = 0.6
private const val WALL_PANEL_CORNER = 10.0
private const val WALL_ROOM_FOR_ANY_TEXT = 10_000.0
private const val WALL_PREVIEW_SIZE = 120.0
private const val TAB_HEIGHT = 36.0

/** How much of the width the hold button takes, under the thumb. */
private const val HOLD_SHARE = 0.42

/** Fewest hits for a painted area: enough for an outline round them. */
private const val MINIMUM_AREA_HITS = 5
private const val LEFT_HANDED_KEY = "wallScanLeftHanded"
/** How far the map shows each way from the phone. */
private const val MAP_METRES_KEY = "wallScanMapMetres"
private const val MAP_ZOOM_BUTTON = 30.0
private const val MAP_ZOOM_FONT = 20.0
private const val MAP_SCALE_WIDTH = 60.0
private const val MAP_PINCH_STEP = 1.5
private const val MAP_LABEL_SPACING_X = 28.0
private const val MAP_LABEL_SPACING_Y = 14.0
private const val PEN_SAMPLES_PER_MAP = 3
private const val MAP_EDGE_INSET = 8.0
private const val MAP_BREAK_METRES = 2f

/** How often the live outline is worked out again, at most; see refreshOutline. */
private const val OUTLINE_SECONDS = 4.0

/**
 * Rock after the last leg handed over that is worth a scan of its own on Done, in 5 cm boxes:
 * 2,000 is about five square metres of wall, a few seconds of sweeping. Less is a glance back.
 */
private const val LEFTOVER_ROCK_BOXES = 2_000

/** A run of the outline slower than this backs it off; see outlineTook. */
private const val OUTLINE_SLOW_MS = 1_000

/** The longest gap the outline backs off to: still a fresh outline every leg or so. */
private const val OUTLINE_LONGEST_SECONDS = 32.0

/** Too little rock to outline: a phone pointed at one patch of wall. */
private const val OUTLINE_FEWEST_POINTS = 2_000
private const val MAP_SWITCH_WIDTH = 74.0
private const val MAP_SWITCH_HEIGHT = 24.0
private const val MAP_SWITCH_INSET = 4.0
private const val MAP_CHOSEN_RADIUS = 6.0
private const val MAP_LABEL_FONT = 10.0
private const val MAP_LABEL_WIDTH = 64.0
private const val MAP_LABEL_GAP = 5.0
private val MAP_STATION_TEXT = UIColor.colorWithRed(0.75, green = 0.0, blue = 0.0, alpha = 1.0)
private val MAP_CHOSEN_TEXT = UIColor.colorWithRed(0.85, green = 0.4, blue = 0.0, alpha = 1.0)
private const val MAP_PAPER_WHITE = 0.97
private const val MAP_PAPER_ALPHA = 0.9
private const val MAP_LINE_WIDTH = 2.0
private const val MAP_BACKDROP_WIDTH = 1.4
private const val MAP_STATION_CROSS = 3.0
private const val MAP_SYMBOL_RADIUS = 2.0
private const val MAP_MARK_RADIUS = 4.0
private const val MAP_AIM_RADIUS = 4.0
private const val MAP_PHONE_RADIUS = 3.5
private const val SLIDER_LABEL_WIDTH = 110.0
private const val STATUS_FONT = 14.0
private const val BUTTON_FONT = 16.0
private const val CROSSHAIR_SIZE = 24.0
private const val CROSSHAIR_STROKE = 2.0

private const val BUTTON_PREVIOUS = "previous"
private const val BUTTON_STATION = "station"
private const val BUTTON_NEXT = "next"
private const val BUTTON_AUTO = "auto"
private const val BUTTON_AIM = "aim"
private const val BUTTON_TOUCH = "touch"
private const val BUTTON_HOLD = "hold"
private const val BUTTON_HAND = "hand"
private const val BUTTON_LIGHT = "light"
private const val BUTTON_UNDO = "undo"
private const val BUTTON_HELP = "help"
private const val BUTTON_CANCEL = "cancel"
private const val BUTTON_DONE = "done"

private const val START_SAYING = "Starting the camera"
private const val TRACKING_LIMITED = "TRACKING UNSURE: hold still, more light"
private const val TRACKING_TOO_FAST = "TRACKING UNSURE: moving too fast, hold still"
private const val TRACKING_TOO_PLAIN = "TRACKING UNSURE: too dark or plain, light it or point at detail"
private const val TRACKING_RELOCATING = "TRACKING LOST: point back at somewhere you've already scanned"
private const val TRACKING_LOST = "TRACKING LOST: hold still, point at lit, detailed rock"
private const val CAMERA_BLIND = "CAMERA CAN'T SEE: uncover the lens, light the rock"

/**
 * When the camera is blind: ARKit's light estimate under BLIND_LUX with fewer than FEW_FEATURES
 * feature points, for two samples in a row, a second. Set from recordings in a lit room. There a
 * covered lens dropped the light estimate from about 1,000 to 4 at once, seconds before ARKit
 * itself said anything. The feature count alone was no use: holding the phone still in good
 * light, ARKit reports two or three features a frame for as long as nothing changes, which
 * raised the alarm over and over. Every scan records both (SEEING) so this can be checked
 * against caves, where a headtorch on dark rock may read lower than any room.
 */
private const val BLIND_LUX = 40.0

/** Stickers of this many of the latest stations are looked for, and this many numbers past them. */

private const val AUTO_STATIONS_KEY = "wallScanAutoStations"

/** Marks closer than this in Auto are of one station: the shortest leg in Swildon's was 1.17 m. */
private const val SAME_STATION_METRES = 0.5f

/** Once this many marks have not settled which stations they are, the surveyor is asked. */
private const val ASK_AFTER_MARKS = 4
private const val IDENTIFIED_BEEPS = 4
private const val IDENTIFIED_DELAY_SECONDS = 0.7
private const val AUTO_PICKER = "Auto: any station"
private const val AUTO_ON = "Auto: Aim, Touch and new stickers just mark a station. It works out which from three"
private const val AUTO_OFF = "Auto off: marks go to the station chosen here"
private const val SEVERAL_STATIONS_FIT = "Several stations fit: mark another, or tap the letters to choose"
private const val NO_STATIONS_FIT = "No stations fit yet: waiting for legs, or tap the letters to choose"

/** A sticker marks its station again no sooner than this after it last did. */
private const val STICKER_REPEAT_SECONDS = 30.0

/** A paired sticker seen further than this from its station has been stuck somewhere new. */
private const val STICKER_MOVED_METRES = 5f

/** Beeps and buzzes for a mark made by hand, and for a sticker that marked itself. */
private const val MARK_BEEPS = 2
private const val STICKER_BEEPS = 3
private const val BEEP_SPACING_SECONDS = 0.14
private const val BANNER_SECONDS = 1.5
private const val BANNER_FADE_SECONDS = 0.4
private const val BANNER_FONT = 40.0
private const val BANNER_WIDTH = 220.0
private const val BANNER_HEIGHT = 72.0

/** After a mark, the picker is left on it this long rather than moved to the next suggestion. */
private const val AFTER_MARK_SECONDS = 6.0

/** How big the expected picture of a sticker is drawn, in pixels: forty to a block. */

/** For this long after picking a station by hand, the scanner doesn't pick one for you. */
private const val MANUAL_PICK_SECONDS = 15.0

/** A walk this long since the leg began is worth a leg of its own, drawn in or not. */
private const val LEG_WALK_METRES = 15f

/** A piece with no marks or drawing of its own is still worth keeping after a walk this long. */
private const val BREAK_WALK_METRES = 1f

/** ARKit finding its feet when the scanner opens, which is not worth an alarm: five seconds. */
private const val STARTUP_SAMPLES = 10
private const val FEW_FEATURES = 20
private const val BLIND_SAMPLES = 2
private const val TRACKING_RESTARTED =
    "Tracking failed and was restarted. Hold still on lit detail, then mark two stations"
private const val NOTIFY_SECONDS = 2.0
private const val TRACKING_BACK = "Tracking back: mark a station again to check"
private const val RECHECK_WANTED = "Mark a station you've marked before, to check the drift"

/** Two marks of one station further apart than this have drifted, and are buzzed about. */
private const val RECHECK_POOR_METRES = 0.15f

/**
 * Further apart than this, tracking slipped: the marks from before are set aside. A good walk
 * drifted 15 cm at worst round a house; the slip that prompted this was 80 cm to a metre.
 */
private const val SLIP_METRES = 0.3f
private const val WALL_ALARM_DIMNESS = 0.7
private const val NO_STATIONS = "No stations"
private const val NO_ROCK_UNDER_CROSSHAIR = "No rock under the crosshair: move within 5 m"
private const val NO_LINE = "Too short to keep: hold Draw while sweeping"
private const val NOTHING_TO_UNDO = "Nothing to undo"
private const val NOTHING_TO_UNDO_IN_LEG = "Nothing to undo in this leg: earlier legs are in Tools, Wall scans"
private const val NO_AREA = "Too small to keep: hold while sweeping over the floor"

private const val CHIP_PADDING = 12.0
private const val CORNER_MARKER_RADIUS = 44.0
private const val CORNER_MARKER_STROKE = 5.0
private const val ICON_POINTS = 18.0

private const val DISABLED_ALPHA = 0.4
private const val INTRO_DIMNESS = 0.94
private const val INTRO_SEEN_KEY = "wallScanIntroSeen"

private const val INTRO =
    "Wall scanning\n\n" +
        "The lidar records the walls the whole time you are here. Move slowly, keep the rock lit " +
        "and within five metres. If the status turns red, stop and hold still on lit rock.\n\n" +
        "Crosshair: green, a good reading; orange and dashed, patchy; red, nothing to measure.\n\n" +
        "Stations: choose with < and >, put the yellow ring on the mark and tap Aim, or put the " +
        "phone's bottom-left corner on it and tap Touch corner. Marking the next station saves " +
        "the leg and carries on. Mark a station again to see how far the phone has drifted. " +
        "A station sticker in view marks its station by itself. Auto: don't choose at all, just " +
        "mark each station, and after three the phone works out which they were.\n\n" +
        "Map: tap it to enlarge, + and - or pinch to zoom.\n\n" +
        "Draw: pick the kind of line, then hold the big button or a volume button while you " +
        "sweep the ring along it.\n\n" +
        "Annotate: tap a symbol to stamp it, or pick a sediment and hold to paint the floor.\n\n" +
        "Undo takes back the newest thing in this leg. Right or Left puts the big buttons under " +
        "your thumb. Done saves the last leg; Tools, Wall scans reviews them. Tap ? to see this again, " +
        "and Show the tour for what to scan, draw and stamp, and what happens to it afterwards."
