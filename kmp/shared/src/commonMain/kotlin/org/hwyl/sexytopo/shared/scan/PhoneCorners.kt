package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D

/**
 * Where a phone's bottom-left corner is from its camera, for marking a station by touching it.
 *
 * Touching with the lens itself put the lens, the most delicate part of the phone, on wet rock,
 * and hid what it was touching. The bottom-left corner, as the surveyor sees the screen, is what
 * a hand naturally puts on a mark, and the screen shows where it is. Its offset from the camera is
 * known from the phone's size, which Apple publishes, and from where the camera sits in its bump,
 * which is near enough the same across every Pro since the 12; [CASE_METRES] is added on both
 * edges for the case nearly every phone underground is in.
 *
 * The camera's position in the bump is measured from photographs rather than drawings, so the
 * corner is good to about a centimetre, well inside what a touch on a rough station mark is good
 * to anyway. A phone not in the table touches with its lens, as before.
 */
object PhoneCorners {

    /** Added beyond the phone's own edges, for a case. */
    const val CASE_METRES = 0.003f

    /**
     * The wide camera, which ARKit tracks with, from the top edge and from the long edge it is
     * nearest, seen from the back: about the same on every Pro, the bump having grown around it.
     */
    private const val LENS_FROM_TOP_METRES = 0.017f
    private const val LENS_FROM_SIDE_METRES = 0.017f

    /** From the lens on the back to the middle of the phone's edge, towards the screen. */
    private const val LENS_TO_MID_EDGE_METRES = 0.004f

    /** Height and width in metres, by the model identifier iOS reports (uname's machine). */
    private val SIZES: Map<String, Pair<Float, Float>> =
        mapOf(
            "iPhone13,3" to (0.1467f to 0.0715f), // 12 Pro
            "iPhone13,4" to (0.1608f to 0.0781f), // 12 Pro Max
            "iPhone14,2" to (0.1467f to 0.0715f), // 13 Pro
            "iPhone14,3" to (0.1608f to 0.0781f), // 13 Pro Max
            "iPhone15,2" to (0.1475f to 0.0715f), // 14 Pro
            "iPhone15,3" to (0.1607f to 0.0776f), // 14 Pro Max
            "iPhone16,1" to (0.1466f to 0.0706f), // 15 Pro
            "iPhone16,2" to (0.1599f to 0.0767f), // 15 Pro Max
            "iPhone17,1" to (0.1496f to 0.0715f), // 16 Pro
            "iPhone17,2" to (0.1630f to 0.0776f), // 16 Pro Max
            "iPhone18,1" to (0.1500f to 0.0719f), // 17 Pro
            "iPhone18,2" to (0.1634f to 0.0780f), // 17 Pro Max
        )

    fun knows(model: String): Boolean = model in SIZES

    /**
     * The corner's offset from the camera in ARKit's camera axes, or the lens itself for a phone
     * not in the table.
     *
     * ARKit's camera axes are the sensor's, which is landscape with the top of the phone to the
     * left: x runs towards the bottom of the phone, y towards its right edge as the screen is seen,
     * and z out of the screen. Seen from the front the lens is at the top right, so the
     * bottom-left corner is the phone's height less the lens's distance from the top along x, and
     * its width less the lens's distance from the side, the other way, along y.
     */
    fun bottomLeftInCamera(model: String): Coord3D {
        val (height, width) = SIZES[model] ?: return Coord3D.ORIGIN
        return Coord3D(
            height - LENS_FROM_TOP_METRES + CASE_METRES,
            -(width - LENS_FROM_SIDE_METRES + CASE_METRES),
            LENS_TO_MID_EDGE_METRES,
        )
    }
}
