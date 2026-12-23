package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.tools.Gloves
import app.sherdil.actors.hold.tools.HIPS
import app.sherdil.actors.hold.tools.Misses
import app.sherdil.actors.hold.tools.SHOULDERED
import app.sherdil.actors.hold.tools.STEEPEST
import app.sherdil.actors.hold.tools.SWEEP
import app.sherdil.actors.hold.tools.faceHidden
import app.sherdil.actors.hold.tools.noseBelowAim
import app.sherdil.actors.hold.tools.playerEye
import app.sherdil.actors.hold.tools.skinOf
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Solved
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.DT
import app.sherdil.rules.Weapon
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The farthest an elbow may go in a tick of a fast sweep. The turn of the body alone takes about 2 cm. */
private const val ELBOW_LIMIT = 0.03

/** Gloves and flesh give this much where two hands press, in millimetres. It is mostly one thumb root on the other. */
private const val GLOVES_GIVE = 12.0

class HoldTest {
    private val bearings = generateSequence(SWEEP.start) { it + 1 }.takeWhile { it <= SWEEP.endInclusive }

    @Test
    fun `the stock stays in the same shoulder through a slow aim sweep`() {
        for (weapon in SHOULDERED) for (bearing in bearings) {
            val hold = shoulder(weapon, stand(), 0.0, 0.0, bearing)
            val said = "$weapon at $bearing"
            val man = solve(hold.pose)
            val butt = hold.gun * SOCKETS.getValue(weapon).butt!!
            assertTrue(Misses(weapon, hold).buttMm < 1.0, "$said left the shoulder")
            // The rig marks the pocket. The butt keeps one place beside it, on the right of the breastbone.
            val fromPocket = man[Bone.CHEST].inverse() * butt - Socket.SHOULDER_POCKET.local.at
            assertTrue(fromPocket.y in -0.01..0.041 && abs(fromPocket.x) < 0.031 && abs(fromPocket.z) < 0.031, "$said is $fromPocket from the pocket")
            assertTrue((man[Bone.CHEST].inverse() * butt).x > 0.05, "$said crossed the chest")
            assertTrue((hold.gun.turn * Vec3.FORWARD - turnY(AHEAD - bearing) * Vec3.FORWARD).length < 0.001, "$said points elsewhere")
        }
    }

    @Test
    fun `the butt plate stays clear of his neck and jaw`() {
        for (weapon in SHOULDERED) for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-STEEPEST, 0.0, STEEPEST)) for (bearing in listOf(-70.0, AHEAD, 5.0)) {
            val hold = shoulder(weapon, stand(crouch), crouch, pitch, bearing)
            val plate = hold.gun * Frame(SOCKETS.getValue(weapon).butt!!)
            // From each point of the skin to a plate 42 mm wide, 125 mm high and 20 mm thick.
            val nearest = skinOf(hold.pose, setOf(Bone.NECK, Bone.HEAD)).minOf { point ->
                val at = plate.inverse() * point.at
                Vec3(max(0.0, abs(at.x) - 0.021), max(0.0, abs(at.y) - 0.0625), max(0.0, abs(at.z + 0.01) - 0.01)).length
            }
            assertTrue(nearest > if (pitch == 0.0) 0.01 else 0.005, "$weapon crouch $crouch, $pitch up, $bearing right: $nearest m from his neck or jaw")
        }
    }

    @Test
    fun `raising a gun leaves the walk's legs alone`() {
        val legs = stand()
        val pose = shoulder(SHOULDERED.first(), legs, 0.0, 20.0, 5.0).pose
        assertEquals(legs.pelvis, pose.pelvis)
        for (bone in listOf(Bone.PELVIS, Bone.THIGH_L, Bone.THIGH_R, Bone.SHIN_L, Bone.SHIN_R, Bone.FOOT_L, Bone.FOOT_R)) {
            assertEquals(legs[bone], pose[bone], "$bone")
        }
    }

    @Test
    fun `the firing glove stays on its grip however steeply he aims`() {
        everyAim { weapon, hold, said ->
            val missed = Misses(weapon, hold)
            assertTrue(missed.rightMm < 1.0, "$said $missed")
            assertTrue(missed.rightDegrees < 30, "$said $missed")
        }
    }

    @Test
    fun `the support glove stays on the fore-end through every sweep`() {
        everyAim { weapon, hold, said ->
            val missed = Misses(weapon, hold)
            assertTrue(missed.leftMm < 1.0, "$said $missed")
            assertTrue(missed.leftDegrees < 27, "$said $missed")
            assertTrue(missed.leftElbow < 155, "$said his left arm is ${missed.leftElbow} degrees straight")
        }
    }

    @Test
    fun `neither elbow flips or darts while he sweeps`() {
        for (weapon in SHOULDERED) for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-STEEPEST, 0.0, STEEPEST)) {
            var before: Pair<Vec3, Vec3>? = null
            // Three degrees a tick is 90 a second.
            for (bearing in bearings.filterIndexed { i, _ -> i % 3 == 0 }) {
                val hold = shoulder(weapon, stand(crouch), crouch, pitch, bearing)
                val said = "$weapon crouch $crouch at $pitch up, $bearing right"
                val man = solve(hold.pose)
                val left = man.elbow(Bone.UPPER_ARM_L, Bone.FOREARM_L, Bone.HAND_L)
                val right = man.elbow(Bone.UPPER_ARM_R, Bone.FOREARM_R, Bone.HAND_R)
                assertTrue((hold.gun.turn.inverse() * left).y < -0.02, "$said: the left elbow left the underside, $left")
                assertTrue((hold.gun.turn.inverse() * right).x > 0.1, "$said: the right elbow came in, $right")
                val now = man[Bone.FOREARM_L].at to man[Bone.FOREARM_R].at
                before?.let { (l, r) ->
                    val fastest = maxOf(gap(l, now.first), gap(r, now.second))
                    assertTrue(fastest < ELBOW_LIMIT, "$said: an elbow went $fastest m in one tick")
                }
                before = now
            }
        }
    }

    @Test
    fun `his eye, the rear sight and the front sight lie on one line once he has settled`() {
        everyAim { weapon, hold, said ->
            val sight = SOCKETS.getValue(weapon).sight!!
            val eye = solve(hold.pose)[Bone.HEAD] * AIMING_EYE
            val (rear, front) = listOf(sight.rear, sight.front).map { hold.gun * it }
            val along = (front - eye).unit()
            val aside = (rear - eye) - along * ((rear - eye) dot along)
            assertTrue(aside.length < 0.001, "$said the rear sight is ${aside.length} m off the line")
            assertTrue((rear - eye) dot along in 0.05..0.45, "$said the rear sight is ${(rear - eye) dot along} m ahead of his eye")
            assertTrue(hold.pose[Bone.HEAD].degreesTo(Pose().also { it[Bone.HEAD] = hold.pose[Bone.HEAD]; it.clamp(Bone.HEAD) }[Bone.HEAD]) < 0.01, said)
            val missed = Misses(weapon, hold)
            assertTrue(missed.faceDown < 26 && missed.faceAside < 20, "$said $missed")
        }
    }

    /** With the gun down he looks where the legs' pose looks, and here that is at the target. */
    private fun watching(crouch: Double, pitch: Double): Pose = stand(crouch).also {
        val half = slerp(Quat.IDENTITY, it.frame(Bone.CHEST).turn.inverse() * it.facing(AHEAD) * turnX(pitch), 0.5)
        for (bone in listOf(Bone.NECK, Bone.HEAD)) it[bone] = half
    }

    @Test
    fun `raising the gun brings the eye down to the sights without a jerk, and the hands never let go`() {
        for (weapon in SHOULDERED) for (crouch in listOf(0.0, 0.5, 1.0)) for (pitch in listOf(-STEEPEST, 0.0, STEEPEST)) {
            // He raises it in the time the rules give this gun to settle.
            val ticks = ceil(weapon.settle / DT).toInt()
            var before: Hold? = null
            var last = Double.MAX_VALUE
            for (tick in 0..ticks) {
                val hold = shoulder(weapon, watching(crouch, pitch), crouch, pitch, AHEAD, tick.toDouble() / ticks)
                val missed = Misses(weapon, hold)
                val said = "$weapon crouch $crouch, $pitch up, tick $tick: $missed"
                assertTrue(missed.rightMm < 1.0 && missed.leftMm < 1.0 && missed.buttMm < 1.0, said)
                assertTrue(missed.eyeMm < last + 0.5, "$said, from $last")
                before?.let {
                    assertTrue(gap(it.gun * SOCKETS.getValue(weapon).support!!.at, hold.gun * SOCKETS.getValue(weapon).support!!.at) < PALM_LIMIT, said)
                    assertTrue(solve(it.pose)[Bone.HEAD].turn.degreesTo(solve(hold.pose)[Bone.HEAD].turn) < 12, said)
                }
                before = hold
                last = missed.eyeMm
            }
            assertTrue(last < 1.0, "$weapon ends $last mm off the sights")
        }
    }

    @Test
    fun `every weapon stays in his hands to the edge of its range, whichever way his hips stand`() {
        for (weapon in Weapon.entries) for (legs in HIPS) for (pitch in listOf(-STEEPEST, 0.0, STEEPEST)) {
            val range = AIM_RANGES.getValue(weapon)
            assertTrue(range.best in range)
            for (bearing in listOf(range.least, range.best, range.most)) {
                val hold = hold(weapon, legs, 0.0, pitch, bearing)
                assertTrue(hold.palmGap < 0.001, "$weapon, hips ${legs.hips}, $bearing from them, $pitch up: ${hold.palmGap} m off")
                if (weapon != Weapon.KHUKRI) {
                    val aim = turnY(-(legs.hips + bearing)) * turnX(pitch) * Vec3.FORWARD
                    assertTrue((hold.gun.turn * Vec3.FORWARD - aim).length < 0.001, "$weapon points elsewhere")
                }
            }
        }
    }

    @Test
    fun `an aim beyond his reach tells how far the hand is off the gun`() {
        for (weapon in SHOULDERED) {
            val hold = shoulder(weapon, stand(hips = 0.0), 0.0, 0.0, 60.0)
            assertTrue(hold.palmGap > 0.02, "$weapon says ${hold.palmGap}")
            val missed = Misses(weapon, hold)
            assertEquals(maxOf(missed.leftMm, missed.rightMm) / 1000, hold.palmGap, 1e-6, "$weapon")
        }
    }

    @Test
    fun `the firing palm leans with the grip, and a level aim asks little of the wrist`() {
        for (weapon in SHOULDERED) {
            val hold = shoulder(weapon, stand(), 0.0, 0.0, AIM_RANGES.getValue(weapon).best)
            val grip = SOCKETS.getValue(weapon)
            val off = ((hold.gun * grip.grip).turn.inverse() * solve(hold.pose)[Socket.PALM_R].turn).toRotationVector() * (180 / Math.PI)
            // An upright grip suits the wrist. A raked one turns it as far as it goes, and the lean suffers with it.
            assertTrue(abs(off.z) < if (grip.rake <= 15) 4.0 else 10.5, "$weapon: the palm leans ${off.z} degrees away from the grip")
            assertTrue(abs(off.x) < 22 && abs(off.y) < 4, "$weapon: the palm is turned by $off")
        }
    }

    @Test
    fun `the barrel hangs low, is still low halfway and is level only at the end`() {
        for (weapon in SHOULDERED) {
            fun barrel(raised: Double) = Math.toDegrees(asin((shoulder(weapon, stand(), 0.0, 0.0, AHEAD, raised).gun.turn * Vec3.FORWARD).y))
            assertEquals(-35.0, barrel(0.0), 2.0, "$weapon")
            assertTrue(barrel(0.5) < -10, "$weapon is at ${barrel(0.5)} halfway")
            assertTrue(barrel(0.9) < -0.5, "$weapon is up early")
            assertEquals(0.0, barrel(1.0), 0.01, "$weapon")
        }
    }

    @Test
    fun `he looks at the target while the gun is low, and his head goes down only as the stock comes up`() {
        for (weapon in SHOULDERED) for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-20.0, 0.0, 20.0)) {
            fun nose(raised: Double) = noseBelowAim(shoulder(weapon, watching(crouch, pitch), crouch, pitch, AHEAD, raised), pitch)
            assertEquals(0.0, nose(0.0), 1.0, "$weapon, crouch $crouch, $pitch up")
            for ((raised, share) in listOf(0.25 to 0.25, 0.5 to 0.6, 0.75 to 0.95)) {
                assertTrue(nose(raised) < share * nose(1.0), "$weapon, crouch $crouch, $pitch up, $raised of the way: ${nose(raised)} of ${nose(1.0)} degrees down")
            }
        }
    }

    @Test
    fun `from the player's camera the gun leaves his face free`() {
        for (weapon in SHOULDERED) for (turned in listOf(45.0, 90.0, 135.0, 180.0, 270.0)) {
            val hidden = faceHidden(shoulder(weapon, stand(), 0.0, 0.0, AHEAD), weapon, playerEye(turned))
            assertTrue(hidden < 0.05, "$weapon hides $hidden of the face of a man turned $turned from the camera")
        }
    }

    @Test
    fun `the support palm presses on the firing hand and neither glove goes into the other`() {
        for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-STEEPEST, 0.0, STEEPEST)) {
            val gloves = Gloves(pistol(stand(crouch), crouch, pitch, AHEAD))
            assertTrue(gloves.touching > 0.3 && gloves.fingersTouching > 0.1, "crouch $crouch, $pitch up: $gloves")
            assertTrue(gloves.fingersInside < 0.15, "crouch $crouch, $pitch up: $gloves")
            assertTrue(gloves.palmDeep < GLOVES_GIVE && gloves.fingersDeep < GLOVES_GIVE, "crouch $crouch, $pitch up: $gloves")
        }
    }

    @Test
    fun `both thumbs stay clear of the pistol's slide`() {
        for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-STEEPEST, 0.0, STEEPEST)) for (bearing in listOf(-50.0, AHEAD, 35.0)) {
            val hold = pistol(stand(crouch), crouch, pitch, bearing)
            val man = solve(hold.pose)
            val slide = SOCKETS.getValue(Weapon.PISTOL).muzzle.y
            for (side in Side.entries) for (joint in 2..3) for (along in listOf(0.0, 0.5, 1.0)) {
                val bone = knuckle(side, Digit.THUMB, joint)
                val at = hold.gun.inverse() * (man[bone] * (bone.offset * along))
                // The block slide is 28 mm wide and 32 mm high, and a gloved thumb is 9 mm thick to each side.
                val clear = abs(at.x) > 0.014 + 0.009 || at.y < slide - 0.016 - 0.009
                assertTrue(clear, "$side thumb at $at, aiming $pitch up and $bearing right")
                assertTrue(at.x < 0.02, "$side thumb went round to the right, $at")
            }
        }
    }

    @Test
    fun `the support palm lies on the firing hand and the pistol stays before his eye`() {
        for (crouch in listOf(0.0, 1.0)) for (pitch in -9..9) for (bearing in listOf(-50.0, AHEAD, 10.0, 35.0)) {
            val missed = Misses(Weapon.PISTOL, pistol(stand(crouch), crouch, pitch * STEEPEST / 9, bearing))
            val said = "crouch $crouch, ${pitch * 5} up, $bearing right: $missed"
            assertTrue(missed.rightMm < 1.0 && missed.leftMm < 1.0 && missed.eyeMm < 1.0, said)
            assertTrue(missed.rightDegrees < 20 && missed.leftDegrees < 20, said)
            assertTrue(abs(missed.faceDown) < 5 && missed.faceAside < 5, said)
        }
    }

    /** From the straight line between shoulder and wrist to the elbow. It turns to zero on the way through a flip. */
    private fun Solved.elbow(shoulder: Bone, elbow: Bone, wrist: Bone): Vec3 {
        val line = (this[wrist].at - this[shoulder].at).unit()
        val out = this[elbow].at - this[shoulder].at
        return out - line * (out dot line)
    }

    private fun everyAim(check: (Weapon, Hold, String) -> Unit) {
        for (weapon in SHOULDERED) for (crouch in listOf(0.0, 1.0)) for (pitch in -9..9) for (bearing in bearings.filterIndexed { i, _ -> i % 5 == 0 }) {
            val up = pitch * STEEPEST / 9
            check(weapon, shoulder(weapon, stand(crouch), crouch, up, bearing), "$weapon crouch $crouch at $up up, $bearing right:")
        }
    }
}
