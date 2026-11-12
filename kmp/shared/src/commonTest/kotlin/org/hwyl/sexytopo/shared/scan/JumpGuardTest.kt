package org.hwyl.sexytopo.shared.scan

import org.hwyl.sexytopo.shared.model.graph.Coord3D
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * ARKit's jumps taken out of the track. The first test is the real thing: samples 300 to 310 of
 * the phone's track from the first lap of a house, half a second apart, where the phone moved
 * 1.2 m and then 3.2 m in a second with tracking reported normal.
 */
class JumpGuardTest {

    private val lapOfAHouse =
        listOf(
            Coord3D(2.17f, -3.69f, 0.73f),
            Coord3D(2.15f, -3.70f, 0.73f),
            Coord3D(2.13f, -3.70f, 0.73f),
            Coord3D(2.21f, -3.68f, 0.74f),
            Coord3D(2.08f, -3.78f, 0.75f),
            Coord3D(3.06f, -3.06f, 0.75f),
            Coord3D(4.39f, -0.15f, 0.75f),
            Coord3D(4.49f, 0.27f, 0.76f),
            Coord3D(4.62f, 0.40f, 0.77f),
            Coord3D(4.79f, 0.42f, 0.80f),
        )

    @Test
    fun theJumpOnTheFirstLapOfAHouseIsTakenOut() {
        val guard = JumpGuard()

        val corrected = lapOfAHouse.mapIndexed { i, raw -> guard.camera(raw, i * 0.5) }

        assertEquals(2, guard.jumps.size)
        assertEquals(4.4f, guard.jumps.sum(), 0.05f)
        for (i in 1 until corrected.size) {
            assertTrue(
                StationAnchoring.distance(corrected[i - 1], corrected[i]) < 0.5f,
                "still a jump between $i and the one before",
            )
        }
    }

    @Test
    fun everythingAfterAJumpMovesWithTheCamera() {
        val guard = JumpGuard()
        guard.camera(Coord3D(0f, 0f, 0f), 0.0)
        guard.camera(Coord3D(3f, 0f, 0f), 0.1)

        // A wall point seen just after the jump, a metre in front of the camera: it is a metre in
        // front of where the camera really was.
        val wall = guard.correct(Coord3D(4f, 0f, 0f))

        assertEquals(1f, wall.x, 1e-5f)
    }

    @Test
    fun walkingAndSweepingAreNotJumps() {
        val guard = JumpGuard()
        // Walking a metre a second, sampled ten times a second, with the hand shaking.
        for (i in 0..100) {
            val shake = if (i % 2 == 0) 0.05f else -0.05f
            guard.camera(Coord3D(i * 0.1f, shake, 0f), i * 0.1)
        }

        assertTrue(guard.jumps.isEmpty())
    }

    @Test
    fun theSameFrameReadTwiceIsNotMovement() {
        val guard = JumpGuard()
        guard.camera(Coord3D(0f, 0f, 0f), 1.0)
        guard.camera(Coord3D(5f, 0f, 0f), 1.0)
        guard.camera(Coord3D(0.01f, 0f, 0f), 1.1)

        assertTrue(guard.jumps.isEmpty())
    }

    /**
     * The fourth lap: standing still while ARKit eased a jump in over half a second, a tenth of a
     * second at a time, in steps of 12, 4, 27 and 77 cm. With the floor at half a metre only the
     * last is taken out, and the 43 cm before it stays. That is the price of not mistaking ARKit's
     * small drift corrections for jumps; see [JumpGuard.minimumJump].
     */
    @Test
    fun aJumpEasedInOverSeveralFramesLosesOnlyItsBigStep() {
        val guard = JumpGuard()
        val steps = listOf(0.12f, 0.04f, 0.27f, 0.77f)
        var x = 0f
        guard.camera(Coord3D(x, 0f, 0f), 0.0)
        var corrected = Coord3D.ORIGIN
        for ((i, step) in steps.withIndex()) {
            x += step
            corrected = guard.camera(Coord3D(x, 0f, 0f), (i + 1) * 0.1)
        }

        assertEquals(1, guard.jumps.size)
        assertEquals(0.43f, corrected.x, 0.01f)
    }

    /**
     * The fifth lap: holding steady, ARKit snapped the camera 15 cm in one frame, correcting its
     * own drift. Left in, the lap closed to 2.4 cm; so it is left in.
     */
    @Test
    fun aDriftCorrectionOfAFewCentimetresIsLeftIn() {
        val guard = JumpGuard()
        guard.camera(Coord3D(-0.234f, -0.067f, -0.033f), 50.237)
        val after = guard.camera(Coord3D(-0.101f, -0.084f, 0.04f), 50.337)

        assertTrue(guard.jumps.isEmpty())
        assertEquals(-0.101f, after.x, 1e-5f)
    }

    /**
     * The fourth lap's other half: after the jump, a line traced along a wall set off at forty-five
     * degrees to it. Here the phone walks due north the whole time, facing north; at the jump ARKit
     * moves its world and turns it 45 degrees, so its readings after say the phone is somewhere
     * else and facing north-east. Corrected, the walk carries on due north from where it was.
     */
    @Test
    fun aJumpThatTurnsTheWorldIsTurnedBack() {
        val guard = JumpGuard()
        val wrongWorld = ScanPlacement(45f, Coord3D(6f, -2f, 0f))
        val corrected = mutableListOf<Coord3D>()
        for (i in 0..40) {
            val truth = Coord3D(0f, i * 0.05f, 0f)
            val afterJump = i > 20
            val raw = if (afterJump) wrongWorld.place(truth) else truth
            val heading = if (afterJump) 45f else 0f
            corrected += guard.camera(raw, i * 0.1, heading)
        }

        assertEquals(1, guard.jumps.size)
        assertEquals(-45f, guard.jumpTurns.single(), 0.01f)
        for (point in corrected) {
            assertEquals(0f, point.x, 0.01f)
        }
        assertEquals(2f, corrected.last().y, 0.06f)
        // A bearing measured after the jump is turned back by the same amount.
        assertEquals(0f, (45f + guard.headingCorrection + 360) % 360, 0.01f)
    }

    @Test
    fun turningRoundIsNotAJumpAndIsLeftAlone() {
        val guard = JumpGuard()
        for (i in 0..20) guard.camera(Coord3D(0f, 0f, 0f), i * 0.1, i * 18f)

        assertTrue(guard.jumps.isEmpty())
        assertEquals(0f, guard.headingCorrection)
    }
}
