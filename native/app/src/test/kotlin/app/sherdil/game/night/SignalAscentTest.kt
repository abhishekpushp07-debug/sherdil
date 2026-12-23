package app.sherdil.game.night

import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Status
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.applyHit
import app.sherdil.rules.fingerprint
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalAscentTest {
    // The only relocation is the fixture's starting point, before tick zero.
    // Run the default session and all its live mission rules, including the guards.
    private class Flight(start: Vec2 = STAIR_FOOT, val sixtyHz: Boolean = false) {
        val game = NightSession()
        val man get() = game.world.soldier
        val floor get() = Night.of(game.world).floor
        val camera = ChaseCamera().apply {
            resize(if (sixtyHz) 864 else 1280, 720)
            turn(290.0 - yawDegrees, 0.0)
        }

        init {
            man.pos = start
            game.frame(0L)
            camera.follow(game.world)
        }

        fun tick(right: Double, forward: Double = 0.0) {
            game.move(right, forward, 0.0)
            val oldY = man.raised
            val x = camera.eyeX
            val y = camera.eyeY
            val z = camera.eyeZ
            val time = game.world.tick * 33_333_334L
            if (sixtyHz) assertEquals(0, game.frame(time + 16_666_667L))
            assertEquals(1, game.frame(time + 33_333_334L))
            assertEquals(Status.PLAYING, game.world.status)
            assertTrue("Height jump at ${man.pos}: $oldY to ${man.raised}",
                abs(man.raised - oldY) <= .090001)
            camera.follow(game.world)
            val shift = hypot(hypot(camera.eyeX - x, camera.eyeZ - z), camera.eyeY - y)
            assertTrue("Lens jumped $shift m at ${man.pos}", shift < .50)
            val boot = camera.project(man.pos.x, 4.0 + man.raised, man.pos.y)
            assertTrue("Cropped feet at ${man.pos}: $boot", boot.depth > 0 && boot.y in 360f..695f)
        }

        fun traverse(up: Boolean) {
            val start = game.world.tick
            var partial = 0
            var contacts = 0
            while (if (up) man.pos.x > 86.8 else man.pos.x < 88.4) {
                assertTrue("Stuck at ${man.pos} on ${man.raised} m", game.world.tick - start < 160)
                val old = man.raised
                tick(if (up) -.85 else .85)
                if (man.raised != old) {
                    for (step in game.world.events.filterIsInstance<Event.Step>().filter { it.who == man.id }) {
                        assertEquals(Surface.WOOD, step.surface)
                        assertEquals(man.raised, step.raised, 1e-6)
                        contacts++
                        val level = if (up) contacts else 12 - contacts
                        assertEquals("Noise on tread $level", level * .25, step.raised, 1e-6)
                    }
                }
                assertTrue("Wrong direction", if (up) man.raised >= old else man.raised <= old)
                when {
                    man.pos.x <= 87.0 -> {
                        assertEquals(Floor.ROOF, floor)
                        assertEquals(3.0, man.raised, 1e-6)
                        assertTrue(camera.showPiece(-2L, game.world))
                    }
                    man.pos.x < STAIR_FOOT.x - .000001 -> {
                        assertEquals(Floor.OUTSIDE, floor)
                        assertTrue("The height must advance between landings", man.raised > 0 && man.raised < 3)
                        assertTrue(abs(man.pos.y - STAIR_FOOT.y) <= .20)
                        partial++
                    }
                    else -> {
                        assertEquals(Floor.OUTSIDE, floor)
                        assertEquals(0.0, man.raised, 1e-6)
                    }
                }
            }
            assertTrue("Only $partial ticks on the flight", partial + 1 >= 40)
            assertEquals(12, contacts)
        }
    }

    @Test fun continuousRoundTripKeepsTheMarkerAndBootsInFrameAtBothDisplayRates() {
        fun run(sixtyHz: Boolean): String {
            val flight = Flight(sixtyHz = sixtyHz)
            flight.traverse(up = true)
            val mark = Night.of(flight.game.world).mark.at
            val signal = flight.camera.project(mark.x, 7.35, mark.y)
            val width = if (sixtyHz) 864 else 1280
            assertTrue("Roof signal leaves view: $signal", signal.depth > 0 && signal.x > 0 &&
                signal.x < width && signal.y in 0f..720f)
            flight.traverse(up = false)
            return flight.game.world.fingerprint()
        }
        assertEquals(run(false), run(true))
    }

    @Test fun releasingAndReversingTheStickOnTheFlightReturnsToGround() {
        val flight = Flight()
        repeat(20) { flight.tick(-.85) }
        val rest = flight.man.pos
        val height = flight.man.raised
        assertTrue("No intermediate stance", height > 0 && height < 3)
        repeat(8) {
            flight.tick(0.0)
            assertTrue(!flight.man.bumped)
            assertTrue(flight.game.world.events.none { it is Event.Step && it.who == flight.man.id })
            assertEquals(rest, flight.man.pos)
            assertEquals(height, flight.man.raised, 1e-6)
        }
        repeat(36) {
            flight.tick(.85)
            assertEquals(Floor.OUTSIDE, flight.floor)
        }
        assertTrue(flight.man.pos.x > STAIR_FOOT.x)
        assertEquals(0.0, flight.man.raised, 1e-6)
    }

    @Test fun passingTheFootAndApproachingEitherRailFromTheSideNeverMountTheStair() {
        for (sign in listOf(-1.0, 1.0)) for (x in listOf(STAIR_FOOT.x, 87.60)) {
            val flight = Flight(Vec2(x, STAIR_FOOT.y - sign * 1.6))
            repeat(25) {
                flight.tick(0.0, -sign * .85)
                assertEquals(Floor.OUTSIDE, flight.floor)
                assertEquals(0.0, flight.man.raised, .0)
            }
            if (x == STAIR_FOOT.x)
                assertTrue("Ground route blocked", (flight.man.pos.y - STAIR_FOOT.y) * sign > 1.0)
        }
    }

    @Test fun diagonalMovementSlidesAlongTheRailToTheFootWithoutBoardingFromTheSide() {
        for (side in listOf(-1.0, 1.0)) {
            val flight = Flight(Vec2(87.46, STAIR_FOOT.y + side * .82))
            val man = flight.man
            val start = man.pos
            val stride = man.stride
            repeat(4) {
                val x = man.pos.x
                flight.tick(.56, .79 * side)
                assertTrue("The rail trapped the diagonal stick at ${man.pos}", man.pos.x > x)
                assertTrue(abs(man.pos.y - STAIR_FOOT.y) >= .76)
                assertTrue(man.bumped)
                assertEquals(0.0, man.raised, .0)
            }
            assertEquals(man.pos.x - start.x, man.stride - stride, .00001)
            assertEquals(start.y, man.pos.y, .0)
            repeat(12) { flight.tick(.56, .79 * side) }
            assertTrue(man.pos.x > STAIR_FOOT.x && (man.pos.y - STAIR_FOOT.y) * side < .4)
            assertEquals(0.0, man.raised, .0)
        }
    }

    @Test fun retryAfterALethalHitMidFlightDropsAllClimbState() {
        val flight = Flight()
        repeat(20) { flight.tick(-.85) }
        val game = flight.game
        val old = game.world
        assertTrue(flight.man.raised > 0 && flight.man.raised < 3)
        // Inject only the lethal event. The session must lose and restore its own checkpoint.
        applyHit(old, Hit(flight.man.id, 1000.0, Cause.FALL, flight.man.pos, null))
        game.frame((old.tick + 1) * 33_333_334L)
        assertEquals(Status.LOST, old.status)
        game.retry()
        assertNotSame(old, game.world)
        assertEquals(0, game.frame(0L))
        assertEquals(1, game.frame(33_333_334L))
        assertEquals(Status.PLAYING, game.world.status)
        assertEquals(Floor.OUTSIDE, flight.floor)
        assertEquals(Vec2(80.0, 138.0), flight.man.pos)
        assertEquals(0.0, flight.man.raised, .0)
    }
}
