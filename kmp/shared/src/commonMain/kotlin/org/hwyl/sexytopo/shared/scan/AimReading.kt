package org.hwyl.sexytopo.shared.scan

/**
 * How far the crosshair's distance can be believed, from the small patch of the depth map under
 * it, for its colour to say. A mark or stamp is still made on a poor reading, as it always was;
 * the surveyor is told, and can look again.
 */
enum class AimReading {
    GOOD,

    /** A distance, but from little, from readings the lidar doubts, or across an edge. */
    POOR,

    /** Nothing in range: Aim and the pen have nothing to work with. */
    NONE,
    ;

    companion object {
        /**
         * The reading from a patch of [patchSize] pixels, of which [depths] were in range and
         * [trusted] of those the lidar did not grade low. Below [minimum] there is no reading.
         */
        fun of(patchSize: Int, depths: List<Float>, trusted: Int, minimum: Int): AimReading {
            if (depths.size < minimum) return NONE
            val sorted = depths.sorted()
            val spread = sorted[sorted.size * 9 / 10] - sorted[sorted.size / 10]
            return if (depths.size * 2 < patchSize || trusted * 2 < depths.size || spread > MOST_SPREAD_METRES) POOR else GOOD
        }

        /** Across more depth than this the patch is on an edge, and the distance could be either side. */
        private const val MOST_SPREAD_METRES = 0.15f
    }
}
