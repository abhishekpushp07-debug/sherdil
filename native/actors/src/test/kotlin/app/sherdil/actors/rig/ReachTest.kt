package app.sherdil.actors.rig

import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReachTest {
    private val upper = 0.285
    private val lower = 0.250

    @Test
    fun `a wrist asked to go too far straightens the arm and stretches nothing`() {
        for (side in Side.entries) for (target in listOf(Vec3(1.0, 1.4, -2.0), Vec3(-1.0, 1.4, -2.0), Vec3(0.3 * side.sign, 3.0, -0.4))) {
            val pose = Pose()
            val gap = pose.reachWrist(side, target)
            val man = solve(pose)
            assertEquals(upper, (man[forearm(side)].at - man[upperArm(side)].at).length, 1e-9)
            assertEquals(lower, (man[hand(side)].at - man[forearm(side)].at).length, 1e-9)
            assertEquals((man[hand(side)].at - target).length, gap, 1e-9)
            assertEquals(upper + lower, (man[hand(side)].at - man[upperArm(side)].at).length, 1e-6)
            assertEquals((target - man[upperArm(side)].at).length - upper - lower, gap, 1e-6)
        }
    }

    @Test
    fun `a wrist lands on every mark in front of the chest`() {
        val random = Random(18)
        repeat(300) {
            val target = Vec3(random.nextDouble(-0.1, 0.4), random.nextDouble(1.0, 1.7), random.nextDouble(-0.45, -0.2))
            if ((target - Bone.UPPER_ARM_R.rest).length > upper + lower - 0.005) return@repeat
            val pose = Pose()
            assertTrue(pose.reachWrist(Side.RIGHT, target) < 0.002, "$target misses by ${pose.copy().reachWrist(Side.RIGHT, target)}")
            assertNear(target, solve(pose)[Bone.HAND_R].at, 0.002)
        }
    }

    @Test
    fun `lifting an arm overhead lifts the shoulder too`() {
        for (side in Side.entries) {
            val hanging = Pose().apply { raiseArm(side, Quat.IDENTITY) }
            assertTrue(hanging[clavicle(side)].degreesTo(Quat.IDENTITY) < 1e-6)
            val level = Pose().apply { raiseArm(side, turnZ(90.0 * side.sign)) }
            assertEquals(20.0, level[clavicle(side)].degreesTo(Quat.IDENTITY), 1e-6)
            val high = Pose().apply { reachWrist(side, Vec3(0.2 * side.sign, 2.0, -0.1)) }
            val rise = solve(high)[upperArm(side)].at.y - upperArm(side).rest.y
            assertTrue(rise in 0.05..0.12, "rose $rise")
        }
    }

    @Test
    fun `an elbow follows its pole`() {
        val target = Vec3(0.2, 1.4, -0.4)
        fun elbow(pole: Vec3) = Pose().apply { reachWrist(Side.RIGHT, target, pole) }.let { solve(it)[Bone.FOREARM_R].at }
        assertTrue(elbow(Vec3(0.2, -1.0, 0.0)).y < 1.25)
        assertTrue(elbow(Vec3(1.0, 0.0, 0.0)).x > 0.35)
    }

    @Test
    fun `a target against the shoulder folds the arm and tells the truth about the gap`() {
        val pose = Pose()
        val gap = pose.reachWrist(Side.RIGHT, Bone.UPPER_ARM_R.rest)
        assertEquals((solve(pose)[Bone.HAND_R].at - Bone.UPPER_ARM_R.rest).length, gap, 1e-9)
        assertTrue(gap in 0.1..0.2, "$gap")
    }

    @Test
    fun `both palms close on one level rifle`() {
        val pose = Pose()
        val right = Frame(Vec3(0.12, 1.32, -0.26))
        val left = Frame(Vec3(0.06, 1.34, -0.50), turnZ(60.0))
        pose.reachHand(Side.RIGHT, right).let { assertTrue(it < 0.01, "the right palm misses by $it") }
        pose.reachHand(Side.LEFT, left).let { assertTrue(it < 0.01, "the left palm misses by $it") }
        val man = solve(pose)
        assertNear(right.at, man[Socket.PALM_R].at, 0.01)
        assertTrue(man[Socket.PALM_R].turn.degreesTo(right.turn) < 20.0, "${man[Socket.PALM_R].turn.degreesTo(right.turn)}")
    }

    @Test
    fun `a handle too steep for the wrist still stays in the palm`() {
        val pose = Pose()
        val grip = Frame(Vec3(0.12, 1.32, -0.24), turnX(-60.0))
        assertTrue(pose.reachHand(Side.RIGHT, grip) < 0.01)
        val wrist = pose[Bone.HAND_R]
        assertTrue(pose.copy().apply { clamp() }[Bone.HAND_R].degreesTo(wrist) < 0.01)
    }

    @Test
    fun `a planted boot stays flat under a lowered pelvis`() {
        val pose = Pose().apply { pelvis = Vec3(0.02, -0.18, 0.05) }
        for (side in Side.entries) {
            val sole = Frame(Vec3(0.12 * side.sign, 0.0, 0.05), turnY(-6.0 * side.sign))
            assertTrue(pose.plantFoot(side, sole) < 1e-3)
            val man = solve(pose)
            assertTrue(abs(man[heel(side)].at.y) < 2e-3 && abs(man[toeTip(side)].at.y) < 2e-3, "${man[heel(side)].at}")
            assertTrue(man[shin(side)].at.z < man[thigh(side)].at.z, "the knee points forward")
        }
    }
}
