package app.sherdil.actors.hold

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.clamp

/** Forward, aside and twist of the neck and then of the head, in degrees, within what the rig allows. Plain arrays, because ranges would box every number. */
private val LEAST = doubleArrayOf(-30.0, -20.0, -35.0, -30.0, -20.0, -40.0)
private val MOST = doubleArrayOf(35.0, 20.0, 35.0, 30.0, 20.0, 40.0)

/** Near the answer for most guns, so a few steps are enough. */
private val START = doubleArrayOf(30.0, 12.0, -13.0, -12.0, -16.0, -12.0)

/**
 * What a degree of a face turned down, aside or tilted costs, against a millimetre between the eye and the line. A face
 * turned down looks at the ground, so he would sooner tilt it.
 */
private val CROOKED = Vec3(0.15, 0.06, 0.03)
private const val BEND = 0.02
private const val STEPS = 4
private const val SWEEPS = 12

/**
 * Brings the aiming eye onto the line that runs along -z through the sight, with the head as straight as that allows.
 *
 * Six angles have to meet two lengths and three tilts. Each step solves for the least sum of squares inside the
 * joints' limits.
 */
internal fun Pose.lookAlong(chest: Frame, sight: Frame) {
    val angles = START.copyOf()
    fun turn() {
        bend(Bone.NECK, angles[0], angles[1], angles[2])
        bend(Bone.HEAD, angles[3], angles[4], angles[5])
        clamp(Bone.NECK)
        clamp(Bone.HEAD)
    }

    fun miss(): DoubleArray {
        turn()
        val head = chest * Frame(Bone.NECK.offset, this[Bone.NECK]) * Frame(Bone.HEAD.offset, this[Bone.HEAD])
        val eye = sight.inverse() * (head * AIMING_EYE)
        val tilt = (sight.turn.inverse() * head.turn).toRotationVector() * Math.toDegrees(1.0)
        return doubleArrayOf(eye.x * 1000, eye.y * 1000, tilt.x * CROOKED.x, tilt.y * CROOKED.y, tilt.z * CROOKED.z)
    }

    repeat(STEPS) {
        val now = miss()
        val slopes = Array(6) { i ->
            // Try the way that stays inside the limits.
            val nudge = if (angles[i] > 0) -0.5 else 0.5
            angles[i] += nudge
            val then = miss()
            angles[i] -= nudge
            DoubleArray(5) { (then[it] - now[it]) / nudge }
        }
        val change = DoubleArray(6)
        repeat(SWEEPS) {
            for (i in 0 until 6) {
                var push = -BEND * BEND * angles[i]
                for (k in 0 until 5) {
                    var rest = now[k]
                    for (j in 0 until 6) if (j != i) rest += slopes[j][k] * change[j]
                    push -= slopes[i][k] * rest
                }
                val stiffness = slopes[i].sumOf { it * it } + BEND * BEND
                change[i] = (angles[i] + push / stiffness).coerceIn(LEAST[i], MOST[i]) - angles[i]
            }
        }
        for (i in 0 until 6) angles[i] += change[i]
    }
    turn()
}
