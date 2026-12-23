package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import java.nio.FloatBuffer
import kotlin.math.acos
import org.junit.Assert.*
import org.junit.Test

class RollFollowTest {
    // Subtract movement and torso rotation using the actual chest matrix.
    private fun FloatBuffer.grip(): Vec3 {
        val i = Bone.CHEST.joint * JOINT_FLOATS
        val x = get(PALETTE_FLOATS + 12) - get(i + 12)
        val y = get(PALETTE_FLOATS + 13) - get(i + 13)
        val z = get(PALETTE_FLOATS + 14) - get(i + 14)
        fun axis(j: Int) = (get(i + j) * x + get(i + j + 1) * y + get(i + j + 2) * z).toDouble()
        return Vec3(axis(0), axis(4), axis(8))
    }

    private fun follow(stance: Stance, slot: Slot) {
        val world = Scenario("follow", Size(160.0, 220.0), Vec2(80.0, 161.0)).world(7L)
        val man = world.soldier
        man.stance = stance
        man.hand = slot
        val actor = PatrolPose(man.id, true)
        actor.observe(world)
        val last = FloatArray(PALETTE_FLOATS)
        val arms = listOf(Bone.UPPER_ARM_R, Bone.UPPER_ARM_L, Bone.FOREARM_R, Bone.FOREARM_L)
        var prior = Vec3.ZERO
        for (tick in -16..ROLL_TICKS + RECOVER_TICKS) {
            Rules.BASE.step(world, Input(holdFire = true, roll = tick == 1))
            actor.observe(world)
            if (tick < 0) continue
            val draw = actor.matrices(world)
            val grip = draw.grip()
            if (tick > 0) {
                val shift = (grip - prior).length
                val recovering = tick > ROLL_TICKS
                val bound = if (recovering) .075 else .17
                assertTrue("Grip moved $shift m against the chest at tick $tick", shift < bound)
                for (bone in arms) {
                    var trace = .0
                    for (col in 0..2) for (row in 0..2) {
                        val i = bone.joint * JOINT_FLOATS + 4 * col + row
                        trace += draw.get(i) * last[i]
                    }
                    val turn = Math.toDegrees(acos(((trace - 1.0) * .5).coerceIn(-1.0, 1.0)))
                    assertTrue("$bone turned $turn degrees at tick $tick", turn < if (recovering) 20.0 else 65.0)
                }
            }
            prior = grip
            draw.duplicate().get(last)
            if (tick == 1) assertTrue(man.action is Action.Roll)
            if (tick == ROLL_TICKS) assertTrue(man.action is Action.Recover)
        }
    }

    @Test fun rifleFromProne() = follow(Stance.PRONE, Slot.LONG0)
    @Test fun pistolFromStanding() = follow(Stance.STAND, Slot.SIDE)
    @Test fun pistolFromProne() = follow(Stance.PRONE, Slot.SIDE)
    @Test fun pistolFromCrouch() = follow(Stance.CROUCH, Slot.SIDE)
    @Test fun rifleFromStanding() = follow(Stance.STAND, Slot.LONG0)
}
