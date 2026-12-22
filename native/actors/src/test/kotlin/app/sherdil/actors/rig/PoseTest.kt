package app.sherdil.actors.rig

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PoseTest {
    @Test
    fun `standing at 12 east and 8 south he faces east with his right hand to the south`() {
        val man = solve(Pose(), Placement(Vec3(12.0, 3.0, 8.0), PI / 2))
        // At rest his toes are 165 mm ahead of the root and his right side is on local +X.
        assertNear(Vec3(12.165, 3.0, 8.095), man[Socket.TOE_R].at)
        assertNear(Vec3(12.165, 3.0, 7.905), man[Socket.TOE_L].at)
        assertNear(Vec3(12.082, 4.61, 8.0), man[Socket.EYES].at)
        assertNear(Vec3(1.0, 0.0, 0.0), man[Socket.EYES].turn * Vec3.FORWARD)
        assertNear(Vec3(0.0, 0.0, 1.0), man[Socket.EYES].turn * Vec3.RIGHT)
        assertNear(Vec3(-0.095, 0.0, -0.165), Placement(Vec3(12.0, 3.0, 8.0), PI / 2).frame.inverse() * man[Socket.TOE_L].at)
    }

    @Test
    fun `headings turn clockwise from north`() {
        val toes = listOf(0.0, PI / 2, PI, 1.5 * PI).map { Placement(heading = it).frame * Vec3.FORWARD }
        val expected = listOf(Vec3(0.0, 0.0, -1.0), Vec3(1.0, 0.0, 0.0), Vec3(0.0, 0.0, 1.0), Vec3(-1.0, 0.0, 0.0))
        for ((want, got) in expected.zip(toes)) assertNear(want, got)
    }

    @Test
    fun `positive turns swing the arm forward and to the right`() {
        val pose = Pose()
        pose[Bone.FOREARM_R] = turnX(90.0)
        assertNear(Vec3(0.177, 1.105, 0.015 - 0.25), solve(pose)[Bone.HAND_R].at)
        pose[Bone.UPPER_ARM_R] = turnZ(90.0)
        assertNear(Vec3(0.177 + 0.285, 1.39, 0.015), solve(pose)[Bone.FOREARM_R].at)
    }

    @Test
    fun `anatomical degrees move the end of the limb the natural way on both sides`() {
        fun moved(end: Socket, bone: Bone, flex: Double = 0.0, aside: Double = 0.0, twist: Double = 0.0) =
            solve(Pose().apply { bend(bone, flex, aside, twist) })[end].at - end.rest.at
        fun moved(end: Bone, bone: Bone, flex: Double = 0.0, aside: Double = 0.0, twist: Double = 0.0) =
            solve(Pose().apply { bend(bone, flex, aside, twist) })[end].at - end.rest

        for (side in Side.entries) {
            val out = side.sign
            assertTrue(moved(hand(side), upperArm(side), flex = 40.0).z < -0.2, "the arm lifts forward")
            assertTrue(moved(hand(side), upperArm(side), aside = 40.0).x * out > 0.2, "the arm lifts outward")
            assertTrue(moved(hand(side), forearm(side), flex = 40.0).z < -0.1, "the elbow folds forward")
            assertTrue(moved(foot(side), thigh(side), flex = 40.0).z < -0.2, "the thigh lifts forward")
            assertTrue(moved(foot(side), thigh(side), aside = 20.0).x * out > 0.1, "the leg opens outward")
            assertTrue(moved(foot(side), shin(side), flex = 40.0).z > 0.2, "the knee folds back")
            assertTrue(moved(toeTip(side), foot(side), flex = 20.0).y > 0.03, "the toes come up")
            assertTrue(moved(toeTip(side), foot(side), twist = 20.0).x * out < -0.03, "the toes turn in")
            assertTrue(moved(knuckle(side, Digit.MIDDLE, 3), hand(side), flex = 40.0).x * out < -0.05, "the wrist folds to the palm")
            assertTrue(moved(knuckle(side, Digit.MIDDLE, 3), hand(side), aside = 15.0).z < -0.02, "the hand tilts to the thumb")
            assertTrue(moved(knuckle(side, Digit.INDEX, 3), knuckle(side, Digit.INDEX, 1), flex = 60.0).x * out < -0.03, "a finger folds to the palm")
            assertTrue(moved(palm(side), forearm(side), twist = 80.0).z > 0.02, "palm down turns a hanging palm to the rear")
        }
        for (bone in listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST, Bone.NECK, Bone.HEAD)) {
            assertTrue(moved(Socket.HEAD, bone, flex = 20.0).z < -0.02, "$bone bows forward")
            assertTrue(moved(Socket.HEAD, bone, aside = 15.0).x > 0.02, "$bone leans to his right")
            assertTrue(moved(Socket.EYES, bone, twist = 30.0).x > 0.02, "$bone turns to his right")
        }
    }

    @Test
    fun `mirroring an action swaps the two hands`() {
        val pose = Pose().apply { reachWrist(Side.RIGHT, Vec3(0.2, 1.5, -0.4)) }
        assertNear(Vec3(-0.2, 1.5, -0.4), solve(pose.mirrored())[Bone.HAND_L].at)
    }

    @Test
    fun `a blend turns the short way and ends exactly on each pose`() {
        val from = Pose().apply { this[Bone.HEAD] = turnY(170.0) }
        val to = Pose().apply { this[Bone.HEAD] = turnY(-170.0); pelvis = Vec3(0.0, -0.4, 0.0) }
        val half = from.blend(to, 0.5)
        assertTrue(half[Bone.HEAD].degreesTo(turnY(180.0)) < 1e-6)
        assertNear(Vec3(0.0, -0.2, 0.0), half.pelvis)
        assertTrue(from.blend(to, 0.0)[Bone.HEAD].degreesTo(from[Bone.HEAD]) < 1e-6)
        assertTrue(from.blend(to, 1.0)[Bone.HEAD].degreesTo(to[Bone.HEAD]) < 1e-6)
    }

    @Test
    fun `an upper body blend keeps the legs of the walk`() {
        val walk = Pose().apply { both(Bone.THIGH_R, turnX(30.0)); pelvis = Vec3(0.0, -0.03, 0.0) }
        val aim = Pose().apply { both(Bone.THIGH_R, turnX(90.0)); both(Bone.UPPER_ARM_R, turnX(70.0)); pelvis = Vec3(0.0, -0.5, 0.0) }
        val both = walk.blend(aim, 1.0, Mask.UPPER)
        assertEquals(walk[Bone.THIGH_L], both[Bone.THIGH_L])
        assertEquals(walk.pelvis, both.pelvis)
        assertTrue(both[Bone.UPPER_ARM_L].degreesTo(aim[Bone.UPPER_ARM_L]) < 1e-6)
    }

    @Test
    fun `changing a copy leaves the original alone`() {
        val first = Pose()
        first.copy()[Bone.HEAD] = turnY(40.0)
        assertEquals(Quat.IDENTITY, first[Bone.HEAD])
    }

    @Test
    fun `an elbow and a knee only bend their own way`() {
        val pose = Pose()
        pose[Bone.FOREARM_L] = turnX(-40.0) * turnZ(30.0)
        pose[Bone.SHIN_R] = turnX(30.0) * turnZ(20.0)
        pose[Bone.UPPER_ARM_L] = turnX(80.0)
        pose[Bone.HEAD] = turnY(120.0)
        pose.clamp()
        assertTrue(pose[Bone.FOREARM_L].let { abs(it.x) + abs(it.z) } < 1e-9, "a forearm may roll but not bend backward or sideways")
        assertTrue(pose[Bone.SHIN_R].let { abs(it.x) + abs(it.z) } < 1e-9)
        assertTrue(pose[Bone.UPPER_ARM_L].degreesTo(turnX(80.0)) < 1e-6)
        assertTrue(pose[Bone.HEAD].degreesTo(turnY(40.0)) < 1e-6)
    }

    @Test
    fun `a turn past half a circle stops at the nearer end`() {
        val pose = Pose()
        pose[Bone.UPPER_ARM_R] = turnZ(185.0)
        pose[Bone.UPPER_ARM_L] = turnZ(-185.0)
        pose[Bone.SHIN_R] = turnX(-185.0)
        pose[Bone.FOREARM_L] = turnX(200.0)
        pose.clamp()
        val man = solve(pose)
        for (side in Side.entries) assertTrue((man[forearm(side)].at - man[upperArm(side)].at).unit().y > 0.99, "the arm stays up")
        assertTrue(pose[Bone.SHIN_R].degreesTo(turnX(-150.0)) < 1e-6)
        assertTrue(pose[Bone.FOREARM_L].degreesTo(turnX(150.0)) < 1e-6)
    }

    @Test
    fun `a lifted shoulder leaves the arm less to lift`() {
        val pose = Pose().apply {
            bend(Bone.CLAVICLE_R, aside = 40.0)
            bend(Bone.UPPER_ARM_R, aside = 180.0)
            clamp()
        }
        val man = solve(pose)
        val arm = (man[Bone.FOREARM_R].at - man[Bone.UPPER_ARM_R].at).unit()
        assertTrue(arm.y > 0.9, "within 25 degrees of straight up, not 40 across the head: $arm")
    }

    @Test
    fun `the chest turns 45 degrees either way over still hips`() {
        for (way in listOf(-1.0, 1.0)) {
            val pose = Pose().apply {
                bend(Bone.WAIST, twist = 12 * way)
                bend(Bone.SPINE, twist = 15 * way)
                bend(Bone.CHEST, twist = 18 * way)
                clamp()
            }
            assertTrue(solve(pose)[Bone.CHEST].turn.degreesTo(turnY(-45 * way)) < 1e-6)
        }
    }

    @Test
    fun `clamping twice changes nothing more`() {
        val random = kotlin.random.Random(5)
        fun any() = random.nextDouble(-1.0, 1.0)
        repeat(500) {
            val once = Pose().apply { for (bone in Bone.entries) this[bone] = Quat(any(), any(), any(), any()).unit(); clamp() }
            val twice = once.copy().apply { clamp() }
            for (bone in Bone.entries) assertTrue(once[bone].degreesTo(twice[bone]) < 0.01, "$bone moves ${once[bone].degreesTo(twice[bone])}")
        }
    }

    @Test
    fun `memory given back is written over completely`() {
        val solved = solve(BIND)
        val there = Placement(Vec3(1.0, 2.0, 3.0), 1.0)
        solve(AT_EASE, there, solved)
        for (bone in Bone.entries) assertEquals(solve(AT_EASE, there)[bone], solved[bone])
        val pose = BIND.copy()
        AT_EASE.blend(BIND, 0.3, Mask.UPPER, pose)
        for (bone in Bone.entries) assertEquals(AT_EASE.blend(BIND, 0.3, Mask.UPPER)[bone], pose[bone])
    }

    @Test
    fun `a clamp mirrors its range for the left side`() {
        val pose = Pose()
        pose[Bone.THIGH_R] = turnZ(80.0)
        pose[Bone.THIGH_L] = turnZ(-80.0)
        pose.clamp()
        assertTrue(pose[Bone.THIGH_R].degreesTo(turnZ(55.0)) < 1e-6)
        assertTrue(pose[Bone.THIGH_L].degreesTo(turnZ(-55.0)) < 1e-6)
    }

    @Test
    fun `the two stances the rig ships with respect every joint limit`() {
        for (stance in listOf(BIND, AT_EASE)) {
            val held = stance.copy().apply { clamp() }
            for (bone in Bone.entries) assertTrue(held[bone].degreesTo(stance[bone]) < 0.01, "$bone")
        }
    }

    @Test
    fun `his eyes are at the height the rules see from`() {
        val standing = app.sherdil.rules.StanceRow.STAND.eyes
        assertTrue(abs(solve(AT_EASE)[Socket.EYES].at.y - standing) < 0.02)
    }

    @Test
    fun `in the sculpted attitude the palette moves nothing`() {
        val joints = palette(BIND)
        val still = FloatArray(JOINT_FLOATS) { if (it % 5 == 0) 1f else 0f }
        for (joint in 0 until JOINTS) for (i in still.indices) assertEquals(still[i], joints[joint * JOINT_FLOATS + i], 1e-5f)
    }

    @Test
    fun `a half bend helper sits midway between shin and thigh`() {
        val pose = BIND.copy().apply { this[Bone.SHIN_R] = turnX(-100.0) }
        val out = palette(pose)
        // The knee's hinge lies across the body, so the last corner of the matrix is the cosine of the bend.
        assertEquals(cos(Math.toRadians(50.0)).toFloat(), out[Helper.KNEE_R.joint * JOINT_FLOATS + 10], 1e-4f)
    }

    @Test
    fun `a man off balance keeps his whole attitude when he is placed and turned`() {
        val pose = Pose().apply {
            pelvis = Vec3(0.12, -0.25, -0.3)
            this[Bone.PELVIS] = turnX(-15.0) * turnZ(8.0)
            raiseArm(Side.RIGHT, turnX(70.0))
        }
        val still = solve(pose)
        for (heading in listOf(0.7, 1.5707963267948966, 3.0, -2.0)) {
            val man = solve(pose, Placement(Vec3(12.0, 3.0, 8.0), heading))
            for (bone in Bone.entries) {
                val p = still[bone].at
                // Written out, so that it shares nothing with Placement.
                val want = Vec3(12 + p.x * cos(heading) - p.z * sin(heading), 3 + p.y, 8 + p.x * sin(heading) + p.z * cos(heading))
                assertNear(want, man[bone].at, 1e-9)
            }
        }
    }
}

fun assertNear(want: Vec3, got: Vec3, within: Double = 1e-6) = assertTrue((want - got).length < within, "wanted $want, got $got")
