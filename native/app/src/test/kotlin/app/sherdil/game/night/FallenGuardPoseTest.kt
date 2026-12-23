package app.sherdil.game.night

import app.sherdil.actors.hold.hold
import app.sherdil.actors.rig.*
import app.sherdil.rules.Weapon
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class FallenGuardPoseTest {
    @Test fun lossOfBalanceLeavesOneBootLoadedBeforeTheKneesDrop() {
        val at = Placement(Vec3(80.0, snowHeight(112.0), 112.0), .0)
        for (side in Side.entries) for (forward in listOf(false, true)) {
            val support = if (side == Side.LEFT) Side.RIGHT else Side.LEFT
            val body = fallenGuardPose(AT_EASE, at, .30, side.sign, forward)
            val rig = solve(body, at)
            fun gap(which: Side) = minOf(rig[heel(which)].at.y, rig[toeTip(which)].at.y) - at.feet.y
            assertTrue("sliding both feet $side $forward", gap(side) > .070)
            assertTrue("lost supporting boot $side $forward", gap(support) in -.002.. .03)
            for (limb in Side.entries) {
                assertTrue(body[shin(limb)].degreesTo(Quat.IDENTITY) <= 150.001)
            }
        }
    }

    @Test fun theHitKneeFoldsEarlierEvenWhenTheTorsoFallsToTheOtherSide() {
        for ((zone, limb) in listOf(StrikeZone.LEFT_LEG to Side.LEFT, StrikeZone.RIGHT_LEG to Side.RIGHT)) {
            val other = if (limb == Side.LEFT) Side.RIGHT else Side.LEFT
            val place = Placement(Vec3(80.0, snowHeight(118.5), 118.5), .0)
            for (forward in listOf(false, true)) for (tick in 0..30) {
                val pose = fallenGuardPose(AT_EASE, place, tick / 30.0, -limb.sign, forward, zone)
                val angle = pose[shin(limb)].degreesTo(Quat.IDENTITY)
                val otherAngle = pose[shin(other)].degreesTo(Quat.IDENTITY)
                if (tick == 7) assertTrue("$zone $angle versus $otherAngle", angle > otherAngle + 12.0)
                assertTrue(angle <= 150.001)
                val rig = solve(pose, place)
                for (boot in listOf(heel(limb), toeTip(limb))) {
                    val p = rig[boot].at
                    assertTrue("$zone at $tick under floor", p.y >= snowHeight(p.z) - .003)
                }
            }
        }
    }

    @Test fun collapsePreservesTheLastLivePoseAndSettlesOnBothSidesOfTheSlope() {
        val start = hold(Weapon.AK, AT_EASE, .0, .0, .0, 1.0).pose
        val live = palette(start)
        for (z in listOf(105.0, 118.5, 133.0, 142.5)) for (forward in listOf(false, true)) {
            val base = Placement(Vec3(20.0, snowHeight(z), z), .31)
            val raised = base.copy(feet = base.feet + Vec3.UP * 2.2)
            fun pose(t: Double, side: Double = 1.0, p: Placement = base) = fallenGuardPose(start, p, t, side, forward)
            assertArrayEquals(live, palette(pose(.0)), .0f)
            val half = pose(.5)
            assertTrue(half.frame(Bone.PELVIS).at.y in 0.19..0.64)
            assertTrue(half[Bone.SHIN_R].degreesTo(Quat.IDENTITY) > 60.0)
            val final = pose(1.0)
            val head = final.frame(Bone.HEAD).at
            assertTrue(if (forward) head.z < -.94 else head.z > .74)
            assertTrue(abs(head.x - pose(1.0, -1.0).frame(Bone.HEAD).at.x) > .15)
            assertArrayEquals(palette(final), palette(pose(2.0)), .0f)
            assertArrayEquals(palette(final), palette(pose(1.0, p = raised)), .00001f)
            val onSnow = solve(final, raised)
            fun clearance(point: Vec3) = point.y - snowHeight(point.z) - 2.2
            assertTrue(clearance(onSnow[Bone.PELVIS].at) in 0.14..0.26)
            assertTrue(clearance(onSnow[Socket.HEAD].at) in 0.125..0.26)
            for (side in Side.entries) {
                assertTrue(clearance(onSnow[heel(side)].at) >= -.001)
                assertTrue(clearance(onSnow[toeTip(side)].at) >= -.001)
                assertTrue(clearance(onSnow[palm(side)].at) >= .025)
            }
        }
        assertArrayEquals(live, palette(start), .0f)
    }

    @Test fun startingLowDoesNotStraightenTheLegsAndBothHingesStayInRange() {
        val base = AT_EASE.copy()
        base.pelvis -= Vec3.UP * .355
        for (side in Side.entries) {
            val boot = AT_EASE.frame(foot(side))
            base.reachAnkle(side, boot.at)
            base[foot(side)] = base.frame(shin(side)).turn.inverse() * boot.turn
            base.clamp(foot(side))
        }
        val start = hold(Weapon.AK, base, 1.0, .0, .0).pose
        for (forward in listOf(false, true)) for (tick in 0..30) {
            val pose = fallenGuardPose(start, Placement(), tick / 30.0, -1.0, forward)
            val clamped = pose.copy().apply { clamp() }
            for (bone in Bone.entries) assertTrue(pose[bone].degreesTo(clamped[bone]) < .001)
            assertTrue(pose.frame(Bone.PELVIS).at.y <= start.frame(Bone.PELVIS).at.y + .060)
        }
    }
}
