package app.sherdil.game.night

import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.BIND
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.turnZ
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardContactTest {
    @Test fun capsuleUsesCylinderAndCapsAtDifferentViewAngles() {
        val a = Vec3.ZERO
        val b = Vec3.UP
        assertEquals(1.8, capsuleEntry(Vec3(-2.0,.5,.0), Vec3.RIGHT, a,b,.2)!!, 1e-8)
        assertEquals(1.8, capsuleEntry(Vec3(.0,-2.0,.0), Vec3.UP, a,b,.2)!!, 1e-8)
        assertEquals(1.8, capsuleEntry(Vec3(2.0,.0,.0), -Vec3.RIGHT, a,a,.2)!!, 1e-8)
        assertEquals(1.15, capsuleEntry(Vec3(.0,.05,.0), Vec3.UP, a,b,.2)!!, 1e-8)
        assertEquals(2.0, capsuleEntry(Vec3(-2.0,.5,.2), Vec3.RIGHT, a,b,.2)!!, 1e-8)
        assertNull(capsuleEntry(Vec3(-2.0,.5,.21), Vec3.RIGHT, a,b,.2))
        assertNull(capsuleEntry(Vec3(-2.0,.5,.0), -Vec3.RIGHT, a,b,.2))
    }

    @Test fun nearArmRemovesTorsoOcclusionAndFollowsThePose() {
        val old = BIND.copy()
        // Fold the right shoulder towards the outer side of the view.
        val pose = old.copy()
        pose[Bone.CHEST] = turnZ(-15.0)
        val anchor = pose.frame(Bone.UPPER_ARM_R).at * .56 + pose.frame(Bone.FOREARM_R).at * .44
        val side = animatedGuardContact(pose, false, Vec3.ZERO, anchor, -Vec3.RIGHT)
        assertNotNull(side)
        assertEquals(StrikeZone.RIGHT_ARM, side!!.zone)
        assertTrue(side.point.x > anchor.x + .03)
        assertEquals(anchor.y, side.point.y, 1e-9)
        val opposite = animatedGuardContact(pose, false, anchor, anchor, Vec3.RIGHT)
        assertNotNull(opposite)
        assertTrue(opposite!!.point.x < side.point.x - .1)
        val unposed = animatedGuardContact(old, false, anchor, anchor, -Vec3.RIGHT)
        assertNotNull(unposed)
        assertTrue((unposed!!.point-side.point).length > .027)
    }

    @Test fun animationAnchorWinsAndMapColumnRecoversAMiss() {
        val pose = BIND
        val arm = pose.frame(Bone.UPPER_ARM_R).at * .65 + pose.frame(Bone.FOREARM_R).at * .35
        val forward = -Vec3.FORWARD
        assertEquals(StrikeZone.RIGHT_ARM, animatedGuardContact(pose, false, Vec3.ZERO, arm, forward)?.zone)
        val chest = pose.frame(Bone.CHEST).at
        val noArm = Vec3(1.4,chest.y,.0)
        assertEquals(StrikeZone.CHEST, animatedGuardContact(pose, false, Vec3.ZERO, noArm, forward)?.zone)
    }

    @Test fun confirmedHeadAndBodyEffectsNeverSwapClasses() {
        val avatar = AT_EASE
        val head = avatar.frame(Bone.HEAD) * Vec3(.0,.08,.0)
        val chest = avatar.frame(Bone.CHEST) * Vec3(.0,.04,.0)
        val forward = -Vec3.FORWARD
        assertEquals(StrikeZone.HEAD, animatedGuardContact(avatar, true, head, head, forward)?.zone)
        assertNotNull(animatedGuardContact(avatar, false, chest, chest, forward))
        assertNull(animatedGuardContact(avatar, false, head, head, forward))
        assertNull(animatedGuardContact(avatar, true, chest, chest, forward))
    }

    @Test fun theStrikeFollowsTheLowerPartOfABentLimb() {
        val pose = BIND
        val shin = pose.frame(Bone.SHIN_L).at * .35 + pose.frame(Bone.FOOT_L).at * .65
        val strike = animatedGuardContact(pose, false, shin, shin, -Vec3.FORWARD)!!
        assertEquals(StrikeZone.LEFT_LEG, strike.zone)
        assertEquals(Bone.SHIN_L, strike.bone)
    }
}
