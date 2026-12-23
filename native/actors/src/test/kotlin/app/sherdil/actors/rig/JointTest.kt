package app.sherdil.actors.rig

import kotlin.math.max
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Breaks 8h, 8h2, 8k1, 8p3, A1, C8, C9b, E5, E6, F6b, F9, P1, P4 and P9. Clamping a pose to see whether it is legal cannot find a wrong clamp, so the travel is written out here. */
class JointTest {
    @Test
    fun `an arm rolls 95 degrees either way about its length and no further`() {
        for (side in Side.entries) {
            // The middle of the shoulder's travel, where the roll is counted from the shortest swing.
            val out = Vec3(0.93 * side.sign, -0.20, -0.31).unit()
            val swing = Quat.arc(-Vec3.UP, out)
            for ((asked, allowed) in listOf(60.0 to 60.0, 94.0 to 94.0, 130.0 to 95.0, 170.0 to 95.0, -60.0 to -60.0, -130.0 to -95.0)) {
                val held = upperArm(side).limits!!.clamp(swing * turnY(asked))
                assertTrue(held.degreesTo(swing * turnY(allowed)) < 0.01, "$side asked $asked is ${held.degreesTo(swing)} from the middle")
            }
        }
    }

    @Test
    fun `half a turn leaves every joint with a real attitude`() {
        for (bone in Bone.entries) for (turn in listOf(turnX(180.0), turnZ(180.0), turnX(-180.0), Quat(1.0, 0.0, 0.0, 0.0), Quat(0.0, 0.0, 1.0, 0.0), Quat(0.0, 1.0, 0.0, 0.0))) {
            val held = Pose().apply { this[bone] = turn; clamp(bone) }[bone]
            assertEquals(1.0, held dot held, 1e-9, "$bone after $turn is $held")
        }
    }

    @Test
    fun `a leg straight along its pole still finds the ankle`() {
        for (side in Side.entries) for (pole in listOf(Vec3.FORWARD, Vec3(0.0, -0.5, -0.4), Vec3(0.0, -1.0, 0.0))) {
            val target = thigh(side).rest + pole.unit() * 0.78
            val pose = Pose()
            assertTrue(pose.reachAnkle(side, target, pole) < 1e-6, "$side leg along $pole")
            assertNear(target, solve(pose)[foot(side)].at, 1e-6)
        }
    }

    @Test
    fun `a boot tells the worse of heel and toe and the worse of boot and toes`() {
        var heelWorse = 0
        for (side in Side.entries) for (up in listOf(0.0, 30.0, 60.0, 80.0)) for (tilt in listOf(-60.0, -30.0, 0.0, 30.0, 60.0)) for (ahead in listOf(-0.7, -0.1, 0.4)) {
            val sole = Frame(Vec3(0.1 * side.sign, 0.0, ahead), turnX(tilt))
            val pose = Pose().apply { pelvis = Vec3(0.0, -0.12, 0.0) }
            val miss = pose.plantFoot(side, sole, heelUp = up)
            val man = solve(pose)
            // Written out: the toes stay in the print and the boot turns about the ball of the foot.
            val ankle = foot(side).rest
            val ball = sole * (toe(side).rest - Vec3(ankle.x, 0.0, ankle.z))
            val boot = sole.turn * turnX(-up)
            val heel = (man[heel(side)].at - (ball + boot * (heel(side).rest.at - toe(side).rest))).length
            val toe = (man[toeTip(side)].at - (ball + sole.turn * (toeTip(side).rest.at - toe(side).rest))).length
            if (heel > toe + 1e-3) heelWorse++
            assertEquals(max(heel, toe), miss.metres, 1e-6, "tilt $tilt, heel up $up, ahead $ahead")
            assertEquals(max(man[foot(side)].turn.degreesTo(boot), man[toe(side)].turn.degreesTo(sole.turn)), miss.degrees, 1e-4, "tilt $tilt, heel up $up, ahead $ahead")
        }
        assertTrue(heelWorse > 0, "no case where the heel is the worse one")
    }

    @Test
    fun `a fore-end grip is upright and square whatever the length and slope of the barrel`() {
        for (side in Side.entries) for (barrel in listOf(Vec3(0.0, 0.0, -1.0), Vec3(0.3, 0.9, -1.2), Vec3(-0.4, -0.6, -0.5), Vec3(0.0, 0.0, -0.2))) {
            val flat = foreEnd(side, Vec3.ZERO, barrel, under = 90.0, slant = 0.0).turn
            assertEquals(1.0, flat dot flat, 1e-9)
            assertNear(barrel.unit(), flat * Vec3.UP, 1e-9)
            // From straight below, the palm faces up as far as the slope of the barrel lets it, and never sideways.
            val palm = flat * (Vec3.RIGHT * -side.sign)
            assertEquals(0.0, palm dot (Vec3.UP cross barrel).unit(), 1e-9)
            assertTrue(palm.y > 0.3, "$side palm faces $palm under $barrel")
            assertTrue(foreEnd(side, Vec3.ZERO, barrel).turn.degreesTo(foreEnd(side, Vec3.ZERO, barrel * 3.0).turn) < 1e-6)
        }
    }

    @Test
    fun `an arm goes with its trunk however the man leans and turns`() {
        for (side in Side.entries) for (at in listOf(Vec3(0.1, 1.3, -0.35), Vec3(0.3, 1.1, -0.2), Vec3(0.2, 1.7, -0.1), Vec3(0.3, 0.95, 0.1))) {
            val target = Vec3(at.x * side.sign, at.y, at.z)
            val still = Pose().apply { reachWrist(side, target) }
            val leant = Pose().apply {
                pelvis = Vec3(0.1, -0.3, 0.05)
                this[Bone.PELVIS] = turnY(35.0) * turnX(-20.0)
                this[Bone.CHEST] = turnY(-15.0) * turnX(-12.0)
            }
            val carry = leant.frame(Bone.CHEST) * Pose().frame(Bone.CHEST).inverse()
            leant.reachWrist(side, carry * target)
            assertNear(carry * solve(still)[forearm(side)].at, solve(leant)[forearm(side)].at, 1e-6)
        }
    }

    @Test
    fun `an elbow never leaps while the hand passes along its own pole`() {
        // The hand crosses the line from the shoulder down the pole, where the pole says nothing. Quick is allowed there, a leap is not.
        val pole = Vec3(0.5, -0.8, 0.2)
        val across = (pole cross Vec3(0.0, 0.0, 1.0)).unit()
        for (far in listOf(0.30, 0.45)) {
            var last: Vec3? = null
            for (i in -4000..4000) {
                val pose = Pose()
                pose.reachWrist(Side.RIGHT, Bone.UPPER_ARM_R.rest + pole.unit() * far + across * (i / 50_000.0), pole)
                val elbow = solve(pose)[Bone.FOREARM_R].at
                last?.let { assertTrue((elbow - it).length < 0.003, "%.1f mm for 0.02 mm of hand at %.2f mm".format((elbow - it).length * 1000, i / 50.0)) }
                last = elbow
            }
        }
    }

    @Test
    fun `a palm asked for a strained angle still stays on nearly every handle`() {
        val random = Random(3)
        val tries = 4000
        val off = (1..tries).count {
            val at = Vec3(random.nextDouble(-0.15, 0.4), random.nextDouble(1.0, 1.65), random.nextDouble(-0.5, -0.15))
            val easy = solve(Pose().apply { reachWrist(Side.RIGHT, at) })[palm(Side.RIGHT)].turn
            fun strain() = random.nextDouble(-60.0, 60.0)
            Pose().reachHand(Side.RIGHT, Frame(at, easy * turnX(strain()) * turnZ(strain()) * turnY(strain()))).metres > 0.002
        }
        // Eight rounds leave about 4 in 100 beyond 2 mm. Three rounds leave about 19.
        assertTrue(off < tries * 0.07, "$off of $tries palms are more than 2 mm off")
    }
}
