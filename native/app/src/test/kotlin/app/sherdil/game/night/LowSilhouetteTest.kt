package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import java.nio.FloatBuffer
import org.junit.Assert.*
import org.junit.Test

class LowSilhouetteTest {
    private fun FloatBuffer.point(bone: Bone, at: Vec3): Vec3 {
        fun axis(n: Int): Double {
            val i = bone.joint * JOINT_FLOATS + n
            return get(i) * at.x + get(i+4) * at.y + get(i+8) * at.z + get(i+12)
        }
        return Vec3(axis(0), axis(1), axis(2))
    }

    private fun checkHeight(stance: Stance, walk: Boolean = false, aim: Boolean = false) {
        val guards = if (aim) listOf(ScenarioFoe(3L, FoeKind.PEHREDAR, Vec2(50.0, 41.0))) else emptyList()
        val world = Scenario("poses", Size(100.0, 100.0), Vec2(50.0, 60.0), foes = guards).world(7L)
        val man = world.soldier
        val actor = PatrolPose(man.id, true)
        actor.observe(world)
        var fired = false
        var previous = 1.54
        for (tick in 1..70) {
            Rules.BASE.step(world, Input(stance = stance.takeIf { tick == 1 },
                holdFire = !aim || tick <= 30, my = if (walk && tick > 30) -.8 else .0))
            val before = world.fingerprint()
            actor.observe(world)
            val p = actor.matrices(world)
            val ground = snowHeight(man.pos.y) + man.raised
            val head = p.point(Bone.HEAD, Bone.HEAD.rest).y - ground
            val tip = requireNotNull(actor.muzzle(world))
            assertEquals(before, world.fingerprint())
            if (stance == Stance.PRONE) {
                assertTrue("Head discontinuity on tick $tick", kotlin.math.abs(head - previous) < .16)
                assertTrue("Buried muzzle on tick $tick", tip.y > ground + .10)
            }
            previous = head
            if (tick < 30) continue
            assertEquals(stance, man.stance)
            assertNull(man.change)
            val range = when (stance) {
                Stance.STAND -> 1.36..1.70
                Stance.CROUCH -> .84..1.15
                Stance.PRONE -> .25.. .50
            }
            assertTrue("$stance head $head at tick $tick", head in range)
            if (world.events.any { it is Event.Shot && it.who == man.id }) {
                fired = true
                if (stance == Stance.PRONE) {
                    assertTrue("Rifle lifted off the ground", tip.y - ground in .20.. .57)
                    assertTrue("Grip behind the chest", p.get(PALETTE_FLOATS+14) < man.pos.y - .35)
                }
            }
        }
        if (aim) assertTrue("No shot in $stance", fired)
    }

    @Test fun standing() = checkHeight(Stance.STAND)
    @Test fun crouching() = checkHeight(Stance.CROUCH)
    @Test fun prone() = checkHeight(Stance.PRONE)
    @Test fun standingInMotion() = checkHeight(Stance.STAND, walk = true)
    @Test fun crouchingInMotion() = checkHeight(Stance.CROUCH, walk = true)
    @Test fun crawling() = checkHeight(Stance.PRONE, walk = true)
    @Test fun standingShot() = checkHeight(Stance.STAND, aim = true)
    @Test fun crouchingShot() = checkHeight(Stance.CROUCH, aim = true)
    @Test fun proneShot() = checkHeight(Stance.PRONE, aim = true)
}
