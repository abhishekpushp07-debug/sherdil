package app.sherdil.game.night

import app.sherdil.firstnight.*
import app.sherdil.rules.*
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class FlareLookTest {
    private val mission = chowki7()
    private val attempt = Attempt(mission.copy(scenario = mission.scenario.copy(soldier = Vec2(74.0, 116.5))), Rules.BASE, 7L)
    private val world = attempt.world
    private val defence = mission.steps.filterIsInstance<Step.Defend>().single()
    private val dark = attempt.view()
    private val lit = dark.copy(step = defence)
    private fun tick() = attempt.step(Input(holdFire = true))
    private fun camera(width: Int, yaw: Double) = ChaseCamera().apply {
        resize(width, 540)
        turn(yaw - yawDegrees, -3.0)
        follow(world, dark)
    }

    @Test fun letTheFlareClimbThenFrameTheSaddleAndReturnBySixSeconds() {
        val wide = camera(960, 25.0)
        val fold = camera(540, 25.0)
        val other = camera(960, 88.0)
        val initialY = wide.forwardY
        var previousFov = wide.fov
        repeat(20) { tick() }
        var previous = other.yawDegrees
        for (age in 0..600) {
            tick()
            val view = lit.copy(flareTicks = 600 - age)
            val before = world.fingerprint()
            for (camera in listOf(wide, fold, other)) {
                camera.follow(world, view)
                val yaw = camera.yawDegrees
                val pitch = camera.forwardY
                camera.follow(world, view)
                assertEquals(yaw, camera.yawDegrees, .0)
                assertEquals(pitch, camera.forwardY, .0)
                if (age <= 30 || age >= 180) {
                    assertEquals(if (camera === fold) 54.0 else 46.0, camera.fov, 1e-8)
                    assertEquals(if (camera === other) 88.0 else 25.0, yaw, 1e-8)
                    assertEquals(initialY, pitch, 1e-8)
                }
                if (age in 90..105) {
                    val width = if (camera === fold) 540 else 960
                    val saddle = camera.project(3.0, 5.6, 118.0)
                    val light = camera.project(defence.flare.x, 17.6, defence.flare.y)
                    val defenceLine = camera.project(74.0, 5.0, 115.8)
                    val crown = camera.project(3.0, 5.8, 118.0)
                    val ground = camera.project(3.0, 4.0, 118.0)
                    val height = ground.y - crown.y
                    assertTrue("guard $height on $width", height > (if (width == 960) 19f else 16f))
                    assertTrue("saddle $saddle", saddle.depth > .0 && saddle.x / width in .39f.. .61f)
                    for (p in listOf(saddle, light, defenceLine)) {
                        assertTrue("frustum $p at $age", p.depth > 0 && p.x in 12f..width - 12f && p.y in 12f..528f)
                    }
                }
            }
            assertTrue(abs(Math.IEEEremainder(other.yawDegrees - previous, 360.0)) <= 4.00001)
            assertTrue("lens step at $age", abs(wide.fov - previousFov) < .8)
            previousFov = wide.fov
            previous = other.yawDegrees
            assertEquals(before, world.fingerprint())
        }
    }

    @Test fun tapDragAndHitYieldImmediatelyWithoutReentryOrASecondBurn() {
        val tap = camera(960, 14.0)
        val drag = camera(960, 14.0)
        val hit = camera(960, 14.0)
        val quiet = camera(960, 14.0).apply { assistance.reducedMotion = true }
        repeat(20) { tick() }
        var released = .0
        var lastHit = -1L
        for (age in 0..600) {
            tick()
            val view = lit.copy(flareTicks = 600 - age)
            if (age == 60) {
                released = tap.yawDegrees
                assertTrue("camera was turning", abs(released - 14.0) > 20.0)
                tap.interruptGlance()
                drag.turn(11.0, 2.0)
                lastHit = world.tick
            }
            tap.follow(world, view)
            drag.follow(world, view)
            // Catch-up skips the impact frame itself.
            if (age != 60) hit.follow(world, view, lastHit)
            quiet.follow(world, view)
            assertEquals(14.0, quiet.yawDegrees, .0)
            if (age >= 60) {
                assertEquals(released, tap.yawDegrees, 1e-8)
                assertEquals((released + 11.0).mod(360.0), drag.yawDegrees, 1e-8)
                assertEquals(released, hit.yawDegrees, 1e-8)
                if (age >= 75) assertEquals(46.0, drag.fov, 1e-8)
            }
            assertEquals(600 - age, view.flareTicks)
        }
    }
}
