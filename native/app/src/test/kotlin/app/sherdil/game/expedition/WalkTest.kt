package app.sherdil.game.expedition

import org.junit.Assert.*
import org.junit.Test

class WalkTest {
    @Test fun eyeFollowsTheTwoRenderedPlanes() {
        val heights = FloatArray(81 * 111)
        heights[82] = 4f
        val ground = WalkSurface(heights)
        assertEquals(0.0, ground.height(0.5, 0.5), 0.0)
        assertEquals(2.0, ground.height(1.5, 1.5), 0.0)
        assertEquals(0.0, ground.height(160.0, 220.0), 0.0)
    }

    @Test fun clockwiseTurnGoesEastAndDiagonalIsNoFaster() {
        val eye = Walk()
        val oldX = eye.x
        val oldZ = eye.z
        eye.turn(90.0 - eye.yaw, 220.0)
        eye.input(0f, -1f)
        repeat(30) { eye.step(1.0 / 30) }
        assertEquals(oldX + 4.0, eye.x, 0.0001)
        assertEquals(oldZ, eye.z, 0.0001)
        assertTrue(eye.pitch < 90)
        eye.input(1f, 1f)
        repeat(30) { eye.step(1.0 / 30) }
        assertEquals(4.0, kotlin.math.hypot(eye.x - oldX - 4, eye.z - oldZ), 0.0001)
    }

    @Test fun noMovementAfterCancelAndNoTeleportAfterSuspend() {
        val eye = Walk()
        eye.input(0f, -1f)
        val z = eye.z
        eye.step(3600.0)
        assertEquals(z, eye.z, 0.41)
        eye.cancel()
        val stop = eye.z
        eye.step(0.1)
        assertEquals(stop, eye.z, 0.0)
        eye.turn(-720.0, -720.0)
        assertTrue(eye.yaw in 0.0..360.0 && eye.pitch > -90.0)
    }
}
