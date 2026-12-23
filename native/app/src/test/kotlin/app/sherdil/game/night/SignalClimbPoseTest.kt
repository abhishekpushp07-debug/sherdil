package app.sherdil.game.night

import app.sherdil.actors.hold.hold
import app.sherdil.actors.rig.*
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import kotlin.math.PI
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class SignalClimbPoseTest {
    private fun soldier(tick: Int, direction: Int = -1) =
        Soldier(1L, Vec2(88.2 - .02 * tick, 98.05), 100.0).apply {
            heading = direction * PI / 2
            raised = tick / 20.0
        }

    private fun Soldier.place() = Placement(Vec3(pos.x, 4.0 + raised, pos.y), heading)

    @Test fun theLeadBootClearsTheFirstBoardBeforeTheBodyStartsToRise() {
        val base = AT_EASE.copy().apply { pelvis = Vec3(0.0, -.025, 0.0) }
        val man = soldier(0)
        man.velocity = Vec2(-4.2, .0)
        for (dx in listOf(.021, .0, -.02, -.04)) {
            man.pos = Vec2(88.2 + dx, 98.05)
            man.raised = maxOf(.0, -dx * 2.5)
            val place = man.place()
            val pose = signalClimbPose(base, place, man)
            val toe = solve(pose, place)[toeTip(Side.LEFT)].at
            assertEquals("Front tread at x=${man.pos.x}", 4.25, toe.y, .009)
            assertTrue("Boot belongs on the first tread", abs(toe.x - 88.15) < .085)
        }
        for (velocity in listOf(Vec2(.0, .0), Vec2(.0, 3.0), Vec2(4.2, .0))) {
            val passing = soldier(0).apply { this.velocity = velocity }
            assertSame(base, signalClimbPose(base, passing.place(), passing))
        }
    }

    @Test fun theStandingBootAlternatesAndHoldsEachTreadWhileItsPartnerClearsTheNextEdge() {
        val base = AT_EASE.copy().apply { pelvis = Vec3(0.0, -.025, 0.0) }
        // The first and last steps fade into the ground and roof gait.
        for (direction in listOf(-1, 1)) for (low in 1..10) {
            val stance = if (low % 2 == 0) Side.LEFT else Side.RIGHT
            val swing = if (stance == Side.LEFT) Side.RIGHT else Side.LEFT
            fun contact(side: Side) = if (direction < 0) toeTip(side) else heel(side)
            val centre = 88.2 - .10 * (low + .5)
            var anchor: Vec3? = null
            for (phase in 0..4) {
                val man = soldier(low * 5 + phase, direction)
                val place = man.place()
                val pose = signalClimbPose(base, place, man)
                val solved = solve(pose, place)
                val load = solved[contact(stance)].at
                assertEquals(4.0 + .25 * (low + 1), load.y, .008)
                assertTrue("Contact on the 18 cm board", abs(load.x - centre) < .085)
                assertTrue("Feet stay on their own side", (load.z - 98.05) * direction * stance.sign > .085)
                if (anchor == null) anchor = load
                assertTrue("No slide on a planted boot", (load - anchor).length < .008)
                val moving = solved[contact(swing)].at
                if (phase == 2) assertTrue("Knee lifts before advancing", moving.y > load.y + .015)
                if (phase == 4) assertTrue("Clear the upper tread", moving.y > load.y + .25)
            }
        }
    }

    @Test fun revisitingAnyHeightPreservesTheGaitAndTheAimedRifle() {
        val base = AT_EASE.copy()
        val before = base.copy()
        val weapon = hold(Weapon.INSAS, base, .0, pitch = 8.0, bearing = 26.0)
        val first = soldier(23)
        val paused = signalClimbPose(base, first.place(), first)
        assertNotEquals(base[Bone.THIGH_R], paused[Bone.THIGH_R])
        for (tick in listOf(23, 47, 37, 6, 23)) {
            val man = soldier(tick)
            val pose = signalClimbPose(base, man.place(), man)
            assertEquals(before.pelvis, pose.pelvis)
            for (bone in Bone.entries) {
                assertEquals(before[bone], base[bone])
                if (tick == 23) assertEquals(paused[bone], pose[bone])
                if (bone !in legs) assertEquals(before[bone], pose[bone])
            }
            assertEquals(weapon.gun, hold(Weapon.INSAS, pose, .0, pitch = 8.0, bearing = 26.0).gun)
        }
    }

    @Test fun theStairOverrideDoesNotOwnTheCourtyardRoofOrAnotherAction() {
        for (man in listOf(
            soldier(0), soldier(60), soldier(25).apply { hp = 0.0 },
            soldier(25).apply { stance = Stance.CROUCH },
            soldier(25).apply { pos = pos.copy(x = 88.1) },
            soldier(25).apply { pos = pos.copy(y = 98.35) },
        )) assertSame(AT_EASE, signalClimbPose(AT_EASE, man.place(), man))
    }

    private val legs = Side.entries.flatMap { listOf(thigh(it), shin(it), foot(it), toe(it)) }.toSet()
}
