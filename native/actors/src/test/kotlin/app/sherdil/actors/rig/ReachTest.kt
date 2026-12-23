package app.sherdil.actors.rig

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.math.max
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

    /** A rifle in the shoulder: the trunk turns first, then the gun goes to the pocket and the hands to the gun. */
    private fun shouldered(): Triple<Pose, Frame, Frame> {
        val pose = Pose().apply {
            for (bone in listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST)) bend(bone, flex = 3.0, twist = 13.0)
            bend(Bone.HEAD, twist = -30.0)
        }
        val butt = solve(pose)[Socket.SHOULDER_POCKET].at
        val right = Frame(butt + Vec3(0.0, -0.06, -0.33))
        return Triple(pose, right, foreEnd(Side.LEFT, butt + Vec3(0.0, -0.03, -0.60), Vec3.FORWARD))
    }

    @Test
    fun `both hands close on a shouldered rifle at the angle asked`() {
        val (pose, right, left) = shouldered()
        for ((side, grip) in listOf(Side.RIGHT to right, Side.LEFT to left)) {
            val miss = pose.reachHand(side, grip)
            val palm = solve(pose)[palm(side)]
            assertTrue(miss.metres < 0.002, "$side misses by $miss")
            assertEquals((palm.at - grip.at).length, miss.metres, 1e-6)
            assertEquals(palm.turn.degreesTo(grip.turn), miss.degrees, 1e-3)
            assertTrue(miss.degrees < 15, "$side is turned $miss")
        }
    }

    @Test
    fun `the hand under a barrel lies across it with the palm up and the first finger ahead`() {
        for (side in Side.entries) {
            val grip = foreEnd(side, Vec3(0.0, 1.3, -0.5), Vec3.FORWARD, under = 90.0, slant = 0.0)
            val man = grip * palm(side).local.inverse()
            fun joint(digit: Digit) = man * (knuckle(side, digit, 1).rest - hand(side).rest)
            assertTrue(joint(Digit.INDEX).z < joint(Digit.LITTLE).z - 0.05, "$side first finger toward the muzzle")
            assertTrue(joint(Digit.MIDDLE).y < grip.at.y - 0.02, "$side palm under the barrel")
        }
    }

    @Test
    fun `a handle too steep for either wrist stays in the palm and reports the angle`() {
        for (side in Side.entries) {
            val pose = Pose()
            val grip = Frame(Vec3(0.12 * side.sign, 1.32, -0.24), turnX(-60.0))
            val miss = pose.reachHand(side, grip)
            assertTrue(miss.metres < 0.002, "$miss")
            assertTrue(miss.degrees > 10, "$miss")
            assertTrue(pose.copy().apply { clamp() }[hand(side)].degreesTo(pose[hand(side)]) < 0.01, "$side wrist bends too far")
        }
    }

    @Test
    fun `a hand finds the crown of the head and high places beside and behind it`() {
        for (side in Side.entries) assertTrue(Pose().reachWrist(side, Vec3(0.07 * side.sign, 1.79, 0.0)) < 0.002)
        val random = Random(3)
        var tried = 0
        var missed = 0
        repeat(4000) {
            val target = Vec3(random.nextDouble(-0.05, 0.55), random.nextDouble(1.6, 1.95), random.nextDouble(0.0, 0.15))
            if ((target - Bone.UPPER_ARM_R.rest).length !in 0.2..ARM_REACH * 0.98) return@repeat
            tried++
            if (Pose().reachWrist(Side.RIGHT, target) > 0.01) missed++
        }
        assertTrue(missed < tried / 20, "$missed of $tried high places missed")
    }

    @Test
    fun `a planted boot stays flat under a lowered pelvis`() {
        val pose = Pose().apply { pelvis = Vec3(0.02, -0.18, 0.05); this[Bone.TOE_R] = turnX(30.0) }
        for (side in Side.entries) {
            val sole = Frame(Vec3(0.12 * side.sign, 0.0, 0.05), turnY(-6.0 * side.sign))
            val miss = pose.plantFoot(side, sole)
            assertTrue(miss.metres < 1e-3 && miss.degrees < 0.1, "$miss")
            val man = solve(pose)
            assertTrue(abs(man[heel(side)].at.y) < 1e-3 && abs(man[toeTip(side)].at.y) < 1e-3, "${man[heel(side)].at}")
            assertTrue(man[shin(side)].at.z < man[thigh(side)].at.z, "the knee points forward")
        }
    }

    @Test
    fun `a lifted heel pivots on a forefoot that stays in its print`() {
        for (side in Side.entries) {
            val sole = Frame(Vec3(0.11 * side.sign, 0.0, 0.02), turnY(-8.0 * side.sign))
            val flat = solve(Pose().apply { pelvis = Vec3(0.0, -0.05, 0.0); plantFoot(side, sole) })
            val pose = Pose().apply { pelvis = Vec3(0.0, -0.05, -0.10) }
            val miss = pose.plantFoot(side, sole, heelUp = 40.0)
            val man = solve(pose)
            assertTrue(miss.metres < 1e-3 && miss.degrees < 0.1, "$miss")
            assertNear(flat[toeTip(side)].at, man[toeTip(side)].at, 1e-3)
            assertTrue(man[heel(side)].at.y > 0.10, "the heel is ${man[heel(side)].at.y} up")
        }
    }

    @Test
    fun `an ankle asked to go too far leaves a straight leg and the true gap`() {
        for (side in Side.entries) for (extra in listOf(0.005, 0.10, 1.0)) {
            val hip = thigh(side).rest
            val target = hip + (foot(side).rest - hip).unit() * (LEG_REACH + extra)
            val pose = Pose()
            val gap = pose.reachAnkle(side, target)
            assertEquals(extra, gap, 1e-4)
            assertEquals(gap, (solve(pose)[foot(side)].at - target).length, 1e-9)
            val miss = Pose().plantFoot(side, Frame(target - Vec3(0.0, foot(side).rest.y, 0.0)))
            assertTrue(miss.metres >= extra - 1e-4, "$miss")
        }
    }

    @Test
    fun `a slope steeper than the ankle shows as an angle`() {
        val pose = Pose().apply { pelvis = Vec3(0.0, -0.12, 0.0) }
        val miss = pose.plantFoot(Side.RIGHT, Frame(Vec3(0.1, 0.0, -0.05), turnX(45.0)))
        assertTrue(miss.degrees > 3 && miss.metres > 0.005, "$miss")
    }

    private fun Pose.assertLegal(what: String) {
        val held = copy().apply { clamp() }
        for (bone in Bone.entries) assertTrue(held[bone].degreesTo(this[bone]) < 0.01, "$what leaves $bone ${held[bone].degreesTo(this[bone])} degrees past its limit")
    }

    @Test
    fun `no reach leaves a joint past its limit and every gap is the true one`() {
        val random = Random(8)
        repeat(400) {
            fun near(reach: Double) = Vec3(random.nextDouble(-reach, reach), random.nextDouble(-reach, reach), random.nextDouble(-reach, reach))
            val turn = Quat.ofRotationVector(near(1.8))
            for (side in Side.entries) {
                val pose = Pose()
                val target = upperArm(side).rest + near(0.6)
                val short = pose.reachWrist(side, target)
                assertEquals((solve(pose)[hand(side)].at - target).length, short, 1e-9)
                pose.assertLegal("a wrist at $target")
                val grip = Frame(target, turn)
                val gap = pose.reachHand(side, grip).metres
                assertEquals((solve(pose)[palm(side)].at - target).length, gap, 1e-9)
                pose.assertLegal("a palm at $grip")
                pose.raiseArm(side, turn * turn)
                pose.assertLegal("an arm lifted to $turn")
            }
        }
    }

    @Test
    fun `a planted boot respects the ankle and owns up to the heel or toe left in the air`() {
        for (side in Side.entries) for (tilt in listOf(-70.0, -20.0, 0.0, 20.0, 60.0)) {
            val pose = Pose().apply { pelvis = Vec3(0.0, -0.12, 0.0) }
            val sole = Frame(Vec3(0.1 * side.sign, 0.0, -0.1), turnX(tilt))
            val gap = pose.plantFoot(side, sole).metres
            pose.assertLegal("a boot tilted $tilt")
            val man = solve(pose)
            // The boot's own contacts, measured from the point under its ankle.
            val under = Vec3(foot(side).rest.x, 0.0, foot(side).rest.z)
            val worst = listOf(heel(side), toeTip(side)).fold(0.0) { most, contact -> max(most, (man[contact].at - sole * (contact.rest.at - under)).length) }
            assertEquals(worst, gap, 1e-6, "tilt $tilt")
        }
        assertTrue(Pose().apply { pelvis = Vec3(0.0, -0.12, 0.0) }.plantFoot(Side.RIGHT, Frame(Vec3(0.1, 0.0, -0.1), turnX(80.0))).metres > 0.02, "no ankle bends that far")
    }

    @Test
    fun `a pole along the arm still gives an answer`() {
        for (side in Side.entries) {
            val down = Vec3(0.03 * side.sign, -0.42, 0.02)
            val target = upperArm(side).rest + down
            for (pole in listOf(down, down * 3.0, Vec3.ZERO)) {
                val pose = Pose()
                assertTrue(pose.reachWrist(side, target, pole) < 0.002, "$pole")
                assertNear(target, solve(pose)[hand(side)].at, 0.002)
            }
        }
    }

    @Test
    fun `the left arm is the mirror of the right`() {
        for (target in listOf(Vec3(0.1, 1.3, -0.35), Vec3(0.3, 1.1, -0.2), Vec3(0.25, 1.7, -0.2))) {
            val right = solve(Pose().apply { reachWrist(Side.RIGHT, target) })
            val left = solve(Pose().apply { reachWrist(Side.LEFT, target.mirrored()) })
            for (bone in listOf(Bone.CLAVICLE_R, Bone.UPPER_ARM_R, Bone.FOREARM_R, Bone.HAND_R)) assertNear(right[bone].at.mirrored(), left[bone.twin].at, 1e-6)
        }
    }

    @Test
    fun `a hand reaches the brow and the front of the helmet`() {
        for (side in Side.entries) for (x in listOf(-0.05, 0.0, 0.05)) for (y in listOf(1.60, 1.70, 1.75)) {
            val target = Vec3(x * side.sign, y, -0.15)
            val gap = Pose().reachWrist(side, target)
            assertTrue(gap < 0.02, "$side misses $target by ${"%.0f".format(gap * 1000)} mm, ${"%.2f".format((target - upperArm(side).rest).length)} m from the shoulder")
        }
    }

    @Test
    fun `an elbow never leaps while the hand slides along the helmet`() {
        var last: Vec3? = null
        for (i in 0..200) {
            val pose = Pose()
            pose.reachWrist(Side.RIGHT, mix(Vec3(0.12, 1.68, -0.12), Vec3(-0.08, 1.72, -0.17), i / 200.0))
            val elbow = solve(pose)[Bone.FOREARM_R].at
            last?.let { assertTrue((elbow - it).length < 0.015, "${"%.0f".format((elbow - it).length * 1000)} mm for 1 mm of hand at step $i") }
            last = elbow
        }
    }

    @Test
    fun `a blend between two legal arms never bends an elbow sideways`() {
        val aim = Pose().apply {
            reachHand(Side.RIGHT, Frame(Vec3(0.12, 1.42, -0.26)))
            reachHand(Side.LEFT, Frame(Vec3(0.06, 1.42, -0.50), turnZ(60.0)))
        }
        for (side in Side.entries) for (step in 1..19) {
            val pose = AT_EASE.blend(aim, step / 20.0)
            val held = pose.copy().apply { clamp(forearm(side)) }
            val off = held[forearm(side)].degreesTo(pose[forearm(side)])
            assertTrue(off < 2, "$side forearm ${"%.1f".format(off)} degrees off its hinge at ${step / 20.0}")
        }
    }

    @Test
    fun `a joint pushed past its last degree stays there and does not spring to the other end`() {
        for (degrees in 170..200) {
            val held = Bone.UPPER_ARM_R.limits!!.clamp(turnZ(degrees.toDouble()))
            val off = held.degreesTo(turnZ(180.0))
            assertTrue(off < 11, "at $degrees degrees the arm springs to ${"%.0f".format(off)} degrees from the top")
        }
    }

    @Test
    fun `asking for the same grip again moves nothing`() {
        for (side in Side.entries) {
            val grip = Frame(Vec3(0.12 * side.sign, 1.42, -0.26))
            val pose = Pose().apply { reachHand(side, grip) }
            val once = solve(pose)[forearm(side)].at
            // Whatever he did before must not matter either.
            pose.reachWrist(side, Vec3(0.3 * side.sign, 1.9, 0.0))
            repeat(3) { pose.reachHand(side, grip) }
            assertNear(once, solve(pose)[forearm(side)].at, 1e-9)
        }
    }

    @Test
    fun `a hand goes over its own shoulder to the top of the pack with the elbow high`() {
        for (side in Side.entries) for (target in listOf(Vec3(0.10, 1.52, 0.17), Vec3(0.07, 1.50, 0.18), Vec3(0.05, 1.54, 0.17))) {
            val pose = Pose()
            val gap = pose.reachWrist(side, if (side == Side.RIGHT) target else target.mirrored())
            assertTrue(gap < 0.01, "$side misses $target by $gap")
            assertTrue(solve(pose)[forearm(side)].at.y > 1.42, "the elbow is at ${solve(pose)[forearm(side)].at}")
        }
    }

    @Test
    fun `one man a frame costs little memory`() {
        val bean = java.lang.management.ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        val (aim, right, left) = shouldered()
        val pose = Pose()
        val solved = Solved()
        val out = FloatArray(PALETTE_FLOATS)
        fun cost(what: String, share: Double): Long {
            fun frame() {
                AT_EASE.blend(aim, share, Mask.UPPER, pose)
                for (side in Side.entries) pose.plantFoot(side, Frame(Vec3(0.1 * side.sign, 0.0, 0.0)))
                pose.reachHand(Side.RIGHT, right)
                pose.reachHand(Side.LEFT, left)
                palette(solve(pose, Placement(), solved), out)
            }
            repeat(30_000) { frame() }
            // Other suites run beside this one, so only this thread is counted and the middle one of nine runs is kept.
            val runs = List(9) {
                val before = bean.currentThreadAllocatedBytes
                val start = System.nanoTime()
                repeat(1000) { frame() }
                (bean.currentThreadAllocatedBytes - before) / 1000 to (System.nanoTime() - start) / 1e6
            }
            val bytes = runs.map { it.first }.sorted()[4]
            val micros = runs.map { it.second }.sorted()[4]
            println("One man a frame on this machine, $what: $bytes bytes, %.1f microseconds".format(micros))
            return bytes
        }
        // The compiler moves these figures by a third from run to run, so the limit is loose.
        assertTrue(cost("rifle in the shoulder", 1.0) < 40_000)
        assertTrue(cost("trunk square and the left hand straining", 0.0) < 80_000)
    }

    @Test
    fun `a hand across the front keeps the arm out of the trunk`() {
        var clear = 0
        var all = 0
        for (side in Side.entries) for (x in listOf(0.10, 0.05, 0.0, -0.05, -0.10, -0.15)) for (y in listOf(1.0, 1.1, 1.2, 1.3, 1.4)) for (ahead in listOf(0.18, 0.22, 0.28)) {
            val pose = Pose()
            val wrist = Vec3(x * side.sign, y, -ahead)
            val gap = pose.reachWrist(side, wrist)
            if ((wrist - upperArm(side).rest).length > 0.97 * ARM_REACH) continue
            assertTrue(gap < 0.002, "$side misses $wrist")
            val man = solve(pose)
            val elbow = man[forearm(side)].at
            // Outside the jacket when positive. The shoulder end of the upper arm belongs to the trunk.
            fun room(p: Vec3) = (hypot(p.x / 0.166, p.z / 0.124) - 1) * 0.124
            val least = minOf((8..20).minOf { room(mix(man[upperArm(side)].at, elbow, it / 20.0)) }, (0..20).minOf { room(mix(elbow, wrist, it / 20.0)) })
            all++
            if (least > 0.03) clear++
            assertTrue(least > -0.005, "$side runs ${-least} into the trunk for $wrist")
        }
        // A sleeve is 3 cm thick round the bone. Far across and low down he has to press it against himself.
        println("Arms across the front with room for the sleeve: $clear of $all")
        assertTrue(clear > all * 0.8, "$clear of $all")
    }
}
