package app.sherdil.game.night

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.PALETTE_FLOATS
import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class StairCarryTest {
    private data class Draw(val tip: Vec3, val joints: FloatArray)

    private fun draw(distance: Double, firing: Boolean = false, south: Double = 8.0): Draw {
        val world = chowki7().start(7L)
        val man = world.soldier
        val foe = world.foes.first()
        man.pos = Vec2(STAIR_FOOT.x + distance, STAIR_FOOT.y)
        foe.pos = Vec2(man.pos.x - 8.0, man.pos.y + south)
        man.heading = headingOf(foe.pos - man.pos)
        man.aim.target = foe.id
        man.aim.settledOn = foe.id
        man.aim.settledGun = man.gun!!.serial
        Rules.EMPTY.step(world, Input())
        if (firing) world.events += Event.Shot(man.id, Weapon.INSAS, man.pos, foe.pos, foe.id)
        val before = world.fingerprint()
        val actor = PatrolPose(man.id, true)
        actor.observe(world)
        val tip = checkNotNull(actor.muzzle(world))
        val joints = FloatArray(PALETTE_FLOATS + 16)
        actor.matrices(world).get(joints)
        assertEquals(before, world.fingerprint())
        return Draw(tip, joints)
    }

    @Test fun aDiagonalAimClearsTheRailWithoutTurningTheBarrelOrShiftingEitherBoot() {
        val outside = draw(2.5)
        val near = draw(.55)
        assertTrue("Barrel did not draw in: ${outside.tip} to ${near.tip}", near.tip.z < outside.tip.z - .07)
        for (i in 8..10) assertEquals(outside.joints[PALETTE_FLOATS + i], near.joints[PALETTE_FLOATS + i], .00001f)
        for (foot in listOf(Bone.FOOT_L, Bone.FOOT_R)) {
            for (i in 0..15) {
                val j = 16 * foot.ordinal + i
                assertEquals(outside.joints[j] - if (i == 12) 1.95f else 0f, near.joints[j], .00002f)
            }
        }
        val steps = (0..18).map { draw(it * .14).tip.z }
        assertTrue(steps.zipWithNext().all { (a, b) -> abs(b - a) < .055 })
    }

    @Test fun aLiveShotAndAStraightApproachKeepTheOriginalMuzzle() {
        for ((firing, south) in listOf(true to 8.0, false to .0)) {
            val outside = draw(2.5, firing, south).tip
            val near = draw(.55, firing, south).tip
            assertTrue((outside - near - Vec3(1.95, .0, .0)).length < .00001)
        }
    }

    @Test fun aRightShoulderAimFarAcrossTheNorthRailKeepsItsNaturalReach() {
        val outside = draw(2.5, south = -8.0).tip
        assertTrue(STAIR_FOOT.y - outside.z > .75)
        val near = draw(.55, south = -8.0).tip
        assertTrue((outside - near - Vec3(1.95, .0, .0)).length < .00001)
    }
}
