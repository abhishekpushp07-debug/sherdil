package app.sherdil.game.night

import app.sherdil.rules.*
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class LowCameraTest {
    private fun slope() = Scenario("camera", Size(160.0, 180.0), Vec2(80.0, 137.0)).world(42L)

    @Test fun aCloserCrawlKeepsBothEndsInFrameOnPhoneAndFold() {
        for ((width, height) in listOf(2400 to 1080, 2176 to 1812)) {
            for (yaw in 0..315 step 45) {
                val world = slope()
                world.soldier.stance = Stance.PRONE
                val cam = ChaseCamera().apply { resize(width, height) }
                cam.turn(yaw - cam.yawDegrees, .0)
                cam.follow(world)
                val reach = hypot(cam.eyeX - 80, cam.eyeZ - 137)
                assertTrue("Far from prone soldier at $yaw ($reach)", reach in 4.3..5.1)
                assertTrue(cam.eyeY >= snowHeight(cam.eyeZ) + .75)
                for (z in listOf(135.85, 137.0, 138.15)) {
                    val screen = cam.project(80.0, snowHeight(z) + .12, z)
                    assertTrue("Outside frame at $yaw, $screen", screen.depth > 2.0 &&
                        screen.x / width in .1f.. .9f && screen.y / height in .38f.. .94f)
                }
            }
        }
    }

    @Test fun viewpointEasesOnGameTimeAndResetsAcrossAttempts() {
        for (reverse in listOf(7, 13, 30)) {
            val world = slope()
            val lens = ChaseCamera().apply { resize(960, 540) }
            fun view(scene: World): List<Double> {
                lens.follow(scene)
                return listOf(lens.eyeX, lens.eyeY, lens.eyeZ, lens.forwardY)
            }
            val start = view(world)
            var last = start
            for (t in 1..55) {
                val request = when (t) {
                    1 -> Stance.PRONE
                    reverse -> Stance.STAND
                    else -> null
                }
                Rules.BASE.step(world, Input(stance = request))
                val now = view(world)
                assertEquals(now, view(world))
                val jump = sqrt((0..2).sumOf { (now[it] - last[it]).pow(2) })
                assertTrue("Camera jumped $jump at tick $t", jump <= .22)
                if (reverse == 30 && t == 24) assertTrue(now[2] < start[2] - 1.4)
                last = now
            }
            assertEquals(start, last)
            val low = slope().also { it.soldier.stance = Stance.PRONE }
            assertNotEquals(start, view(low))
            assertEquals(start, view(slope()))
        }
    }
}
