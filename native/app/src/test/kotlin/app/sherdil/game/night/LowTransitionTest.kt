package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.*
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class LowTransitionTest {
    private class Rig {
        val world = Scenario("posture", Size(140.0, 140.0), Vec2(70.0, 60.0)).world(7L)
        val man = world.soldier
        val actor = PatrolPose(man.id, true)
        val low = LowStancePose()
        val walk = Walker(man.id)
        var height = 1.54

        init {
            actor.observe(world)
            low.observe(world)
            walk.observe(world)
        }

        fun advance(wish: Stance?, walking: Boolean = false) {
            Rules.BASE.step(world, Input(stance = wish, my = if (walking) -.75 else .0))
            val before = world.fingerprint()
            low.observe(world)
            val split = low.prone
            low.observe(world)
            assertEquals("Duplicate observation", split, low.prone, .0)
            walk.observe(world)
            val sample = walk.sample(1.0)
            val adjusted = low.apply(sample.pose, man, sample.placement.heading)
            for (side in Side.entries) {
                for (joint in listOf(thigh(side), shin(side), foot(side), toe(side))) {
                    val constrained = adjusted.copy().apply { clamp(joint) }
                    val angle = adjusted[joint].degreesTo(constrained[joint])
                    assertEquals("Exceeded $joint on tick ${world.tick}", .0, angle, .001)
                }
            }
            actor.observe(world)
            val draw = actor.matrices(world)
            val joint = Bone.HEAD
            val i = joint.joint * JOINT_FLOATS + 1
            val rest = joint.rest
            val head = draw[i] * rest.x + draw[i + 4] * rest.y + draw[i + 8] * rest.z + draw[i + 12]
            val current = head - snowHeight(man.pos.y)
            assertTrue("Jump $height to $current on tick ${world.tick}", abs(current - height) < .16)
            height = current
            assertEquals(before, world.fingerprint())
        }
    }

    @Test fun standCrouchProneAndBackAtRestAndInMotion() {
        for (moving in listOf(false, true)) for (start in listOf(Stance.STAND, Stance.CROUCH)) {
            val rig = Rig()
            for ((next, count) in listOf(start to 18, Stance.PRONE to PRONE_TICKS,
                    Stance.PRONE to 22, start to PRONE_TICKS, start to 18)) {
                for (t in 1..count) rig.advance(next.takeIf { t == 1 }, moving)
                assertEquals(next, rig.man.stance)
                assertEquals(if (next == Stance.PRONE) 1.0 else .0, rig.low.prone, .000001)
                if (next == Stance.PRONE) assertTrue("Head ${rig.height}", rig.height < .50)
            }
        }
    }

    @Test fun reverseOnEveryTickAndReturnToStanding() {
        for (cancel in 1 until PRONE_TICKS) {
            val rig = Rig()
            for (t in 1..cancel) rig.advance(Stance.PRONE.takeIf { t == 1 })
            val previous = rig.low.prone
            rig.advance(Stance.STAND)
            assertTrue(rig.low.prone <= previous)
            repeat(PRONE_TICKS) { rig.advance(null) }
            assertEquals(.0, rig.low.prone, .0)
        }
    }

    @Test fun restartingCannotCarryTheLastPronePoseIntoTheNewAttempt() {
        val rig = Rig()
        for (t in 1..PRONE_TICKS) rig.advance(Stance.PRONE.takeIf { t == 1 })
        assertEquals(1.0, rig.low.prone, .0)
        val clean = Rig()
        rig.low.observe(clean.world)
        assertEquals(.0, rig.low.prone, .0)
        val base = AT_EASE.copy()
        assertSame(base, rig.low.apply(base, clean.man))
        rig.low.observe(rig.world)
        assertEquals(1.0, rig.low.prone, .0)
    }
}
