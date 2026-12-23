package app.sherdil.game.night

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.DoorOpened
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class ArmouryHingeTest {
    private class Approach(val lane: Double = 54.3, val sign: Int = 1, val speed: Double = .85) {
        val game = NightSession()
        val world get() = game.world
        val man get() = world.soldier
        val lens = ChaseCamera().apply { resize(960, 540) }
        val closed get() = world.cover.any { it.id == ARMOURY_DOOR }
        val angle get() = game.armouryLeaf.radians
        var time = 0L

        init {
            man.pos = Vec2(lane, if (sign > 0) 91.0 else 93.3)
            game.toggleAutoFire()
            game.move(0.0, -sign * speed, 0.0)
            assertEquals(0, game.frame(0L))
        }

        fun advance(n: Int = 1) {
            time += n * 33_333_334L
            assertEquals(n, game.frame(time))
        }

        fun reachDoor() {
            while (closed) {
                assertTrue("Did not reach the closed panel", world.tick < 30)
                assertEquals(0.0, angle, 0.0)
                advance()
            }
            assertEquals(1, world.events.count { it is DoorOpened && it.door == ARMOURY_DOOR })
        }

        fun clearLeaf() {
            val before = world.fingerprint()
            lens.turn((if (sign > 0) 180.0 else 0.0) - lens.yawDegrees, 0.0)
            lens.follow(world)
            assertTrue("The opening panel vanished", game.armouryLeaf.shown(lens, world))
            // Transform the soldier into the packed leaf's original frame.
            val m = FloatArray(16)
            game.armouryLeaf.writeMatrix(m)
            val x = man.pos.x - m[12]
            val z = man.pos.y - m[14]
            val u = m[0] * x + m[2] * z
            val v = m[8] * x + m[10] * z
            val gap = hypot(u - u.coerceIn(53.51, 55.09), v - v.coerceIn(92.085, 92.215))
            assertTrue("Door crosses body at ${man.pos} angle $angle gap $gap", gap >= BODY_RADIUS - .0001)
            assertEquals(1f, m[0]*m[10] - m[8]*m[2], .00001f)
            assertEquals(before, world.fingerprint())
        }
    }

    @Test fun twoFacesAndBothJambsKeepTheSoldierClearThroughoutTheSwing() {
        for (speed in listOf(.45, .85)) for (side in listOf(-1, 1)) for (x in listOf(53.86, 54.3, 54.74)) {
            val pass = Approach(x, side, speed)
            pass.reachDoor()
            var last = 0.0
            var samples = 0
            repeat(30) {
                pass.clearLeaf()
                val angle = pass.angle * side
                assertTrue("Jump or reversal at $angle from $last", angle >= last && angle - last < .78)
                if (angle > 0 && angle < Math.PI) samples++
                last = angle
                pass.advance()
            }
            assertTrue("Only $samples intermediate poses", samples >= if (speed > .65) 8 else 15)
            assertEquals(Math.PI, last, 1e-6)
            assertTrue((pass.man.pos.y - 92.15) * side > .4)
        }
    }

    @Test fun aQuietPushTakesLongerAndTheCurveSurvivesCatchUpAndPause() {
        val kick = Approach()
        val push = Approach(speed = .4)
        val batched = Approach()
        kick.reachDoor()
        push.reachDoor()
        assertTrue(kick.angle > push.angle)
        // Put the interaction in the middle of a frame. At the final tick the
        // world's event buffer no longer contains the DoorOpened notification.
        repeat(kick.world.tick.toInt() - 2) { batched.advance() }
        batched.advance(5)
        repeat(3) { kick.advance() }
        assertTrue(batched.world.events.none { it is DoorOpened })
        assertEquals(kick.angle, batched.angle, 0.0)
        val frozen = batched.angle
        batched.game.pause()
        assertEquals(0, batched.game.frame(10_000_000_000L))
        assertEquals(frozen, batched.angle, 0.0)
    }

    @Test fun sprintingOnTheHingeSideAndBackingOutNeverPullsTheLeafShut() {
        val rush = Approach(54.745, speed = 1.0)
        rush.game.toggleSprint()
        rush.reachDoor()
        repeat(5) {
            rush.advance()
            rush.clearLeaf()
        }
        rush.game.move(0.0, .85, 0.0)
        repeat(8) {
            val before = rush.angle
            rush.advance()
            assertTrue(rush.angle >= before)
            rush.clearLeaf()
        }
        assertEquals(Math.PI, rush.angle, 1e-6)
    }

    @Test fun removingTheCoverWithoutAnInteractionNeverCreatesAnOpenLeaf() {
        val pass = Approach()
        pass.world.removeCover(ARMOURY_DOOR)
        pass.advance()
        assertFalse(pass.closed)
        assertFalse(pass.game.armouryLeaf.shown(pass.lens, pass.world))
        assertEquals(0.0, pass.angle, 0.0)
    }

    @Test fun retryReconcilesTheSwingWithBothClosedAndOpenCheckpoints() {
        val pass = Approach()
        fun lose() {
            pass.man.hp = 0.0
            pass.advance()
            assertEquals(Status.LOST, pass.world.status)
            pass.game.retry()
            pass.time = 0L
            pass.game.frame(0L)
        }
        pass.reachDoor()
        lose()
        assertTrue(pass.closed)
        assertEquals(0.0, pass.angle, 0.0)
        pass.man.pos = Vec2(54.3, 91.0)
        pass.game.move(0.0, -.85, 0.0)
        pass.reachDoor()
        repeat(24) { pass.advance() }
        lose()
        assertFalse(pass.closed)
        assertEquals(Math.PI, pass.angle, 1e-6)
    }
}
