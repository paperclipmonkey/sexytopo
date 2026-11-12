package org.hwyl.sexytopo.shared.scan

/**
 * How much ground the scanner's map shows, in steps, each about twice the last: how far it reaches
 * from the phone to its edge, in metres. Three metres is for drawing the wall in front of you, and
 * the widest for seeing where you are in the passage.
 */
object MapZoom {

    val STEPS = listOf(3.0, 6.0, 12.0, 25.0, 50.0)
    val DEFAULT = STEPS.first()

    /** The next step closer in, or [metres] if it is already as close as it goes. */
    fun closer(metres: Double): Double = STEPS.lastOrNull { it < metres } ?: DEFAULT

    /** The next step further out, or the furthest. */
    fun further(metres: Double): Double = STEPS.firstOrNull { it > metres } ?: STEPS.last()

    /** A setting read back from storage: the default for one never set, or no longer a step. */
    fun stored(metres: Double): Double = if (metres in STEPS) metres else DEFAULT
}
