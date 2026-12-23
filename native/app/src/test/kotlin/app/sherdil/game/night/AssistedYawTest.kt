package app.sherdil.game.night

import app.sherdil.rules.*
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class AssistedYawTest {
    private class Rig(origin: Double, bearing: Double, reduced: Boolean = false) {
        private val angle = Math.toRadians(bearing)
        private val place = Vec2(73.0 + 22 * sin(angle), 95.0 - 22 * cos(angle))
        val world = Scenario("yard", Size(160.0, 180.0), Vec2(73.0, 95.0),
            foes = listOf(ScenarioFoe(30L, FoeKind.PEHREDAR, place))).world(7L)
        val foe = world.foes.single()
        val lens = ChaseCamera().apply {
            resize(864, 720)
            turn(origin - yawDegrees, .0)
            assistance.reducedMotion = reduced
            follow(world)
        }

        init {
            world.visible.clear()
            world.visible.add(foe.id)
            lens.select(world, foe)
        }

        fun step(n: Int = 1, seen: Boolean = true): Double {
            repeat(n) {
                Rules.BASE.step(world, Input(holdFire = true))
                // Supply a stable sensing result to isolate the turn clock.
                world.visible.clear()
                if (seen) world.visible.add(foe.id)
            }
            lens.follow(world)
            val heading = lens.yawDegrees
            lens.follow(world)
            assertEquals(heading, lens.yawDegrees, 0.0)
            return heading
        }
    }

    @Test fun levelYardKeepsItsCalibratedOffsetAndPitch() {
        for (yaw in listOf(0.0, 46.0, 90.0, 180.0, 270.0, 358.0)) {
            val rig = Rig(yaw, yaw)
            val lens = rig.lens
            assertEquals(73.0 - 10.1 * sin(Math.toRadians(yaw)), lens.eyeX, 1e-9)
            assertEquals(95.0 + 10.1 * cos(Math.toRadians(yaw)), lens.eyeZ, 1e-9)
            assertEquals(4.65, lens.eyeY - snowHeight(95.0), 1e-9)
            assertEquals(-PI / 19.0, asin(lens.forwardY), 1e-9)
        }
    }

    @Test fun northCrossingAlwaysTakesTheShortArcInBothDirections() {
        for (direction in listOf(-1.0, 1.0)) {
            val rig = Rig((-direction * 10).mod(360.0), (direction * 10).mod(360.0))
            for (i in 1..6) {
                val expected = direction * min(10.0, -10.0 + 4 * i)
                assertEquals(expected, Math.IEEEremainder(rig.step(), 360.0), 1e-8)
            }
        }
    }

    @Test fun ninetyDegreesTakesTwentyThreeOrFortyFiveTicksEvenWithSkippedDraws() {
        for (reduced in listOf(false, true)) {
            val rig = Rig(.0, 90.0, reduced)
            val count = if (reduced) 45 else 23
            assertEquals(.0, rig.step(0), .0)
            assertEquals(if (reduced) 6.0 else 12.0, rig.step(3), 1e-7)
            assertEquals(88.0, rig.step(count - 4), 1e-7)
            assertEquals(90.0, rig.step(), 1e-7)
            assertEquals(90.0, rig.step(), 1e-7)
        }
    }

    @Test fun manualPitchLostSightAndReplacedActorsAllEndTheTurn() {
        for (cause in 0..3) {
            val rig = Rig(.0, 90.0)
            assertEquals(4.0, rig.step(), .0)
            when (cause) {
                0 -> rig.lens.turn(.0, .5)
                1 -> rig.step(seen = false)
                2 -> rig.world.foes[0] = Rig(.0, 270.0).foe
                3 -> rig.foe.surrendered = true
            }
            assertEquals(4.0, rig.step(), .0)
        }
    }

    @Test fun selectingAnotherGuardInTheCentreStopsThePreviousTurn() {
        val rig = Rig(.0, 90.0)
        assertEquals(4.0, rig.step(), .0)
        val next = Rig(.0, 5.0).foe
        rig.lens.select(rig.world, next)
        assertEquals(4.0, rig.step(), .0)
    }
}
