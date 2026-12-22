package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Past this the ball leaves the ground too, and only the toe is left. */
private const val TOE_ONLY = 0.6
private val UP = P3(0.0, 1.0, 0.0)

private infix fun P3.cross(o: P3) = P3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
private fun P3.unit() = this * (1 / length)
private fun P3.squareTo(way: P3) = (this - way * dot(way)).unit()

internal class Sole(val ankle: P3, val heel: P3, val ball: P3, val toe: P3) {
    fun moved(by: P3) = Sole(ankle + by, heel + by, ball + by, toe + by)
}

internal fun Build.sole(foot: Foot): Sole {
    val ahead = forward(foot.yaw)
    val length = heel + ball
    val rise = ((foot.ballY - foot.heelY) / length).coerceIn(-0.9, 0.9)
    val level = sqrt(1 - rise * rise)
    val along = P3(ahead.x * level, rise, ahead.y * level)
    val out = P3(-ahead.x * rise, level, -ahead.y * rise)
    val origin = (foot.at + ahead * -heel).at(foot.heelY + foot.lift)
    val sin = StrictMath.sin(foot.pitch)
    val cos = StrictMath.cos(foot.pitch)
    if (foot.pitch >= 0) {
        fun turned(x: Double, y: Double) = origin + along * (x * cos - y * sin) + out * (x * sin + y * cos)
        return Sole(turned(heel, ankle), origin, turned(length, 0.0), turned(heel + toe, 0.0))
    }
    // The heel rises about the ball, and late in the push the ball rises about the toe.
    val curl = max(0.0, -foot.pitch - TOE_ONLY)
    val tip = toe - ball
    val ballX = length + tip * (1 - StrictMath.cos(curl))
    val ballY = tip * StrictMath.sin(curl)
    fun turned(x: Double, y: Double) = origin + along * (ballX + x * cos - y * sin) + out * (ballY + x * sin + y * cos)
    return Sole(turned(-ball, ankle), turned(-length, 0.0), turned(0.0, 0.0), origin + along * (heel + toe))
}

/** The middle of the hips and both hip joints. */
internal class Hips(val middle: P3, val across: P3, build: Build) {
    val left = middle - across * build.hip
    val right = middle + across * build.hip
    fun of(side: Side) = if (side == Side.LEFT) left else right
}

/** How far the right boot is ahead of the left. Arms, hips and shoulders swing with it. */
internal fun Plan.stride() = ((right.at - left.at) dot forward(hips)).coerceIn(-0.9, 0.9)

internal fun Build.hips(plan: Plan): Hips {
    // The hip goes forward with its own foot, and the side without support hangs a little.
    val across = right(plan.hips - 0.14 * plan.stride())
    val drop = (plan.offset dot across) * 1.2
    val level = sqrt(1 - drop * drop)
    return Hips((plan.root + plan.offset).at(plan.height), P3(across.x * level, drop, across.y * level), this)
}

/** The bend of a two-part limb. It keeps both lengths and bends toward [way]. */
private fun hinge(from: P3, to: P3, upper: Double, lower: Double, way: P3): P3 {
    val line = to - from
    val distance = line.length
    val axis = line * (1 / distance)
    val along = (distance * distance + upper * upper - lower * lower) / (2 * distance)
    val out = sqrt(max(0.0, upper * upper - along * along))
    return from + axis * along + way.squareTo(axis) * out
}

/** Places every joint so that the bones keep their length and the loaded parts of the boots stay where they are. */
internal fun Build.solve(plan: Plan): Figure {
    val soles = arrayOf(sole(plan.left), sole(plan.right))
    val loaded = java.util.EnumSet.noneOf(Joint::class.java)
    var hips = hips(plan)
    var drop = 0.0
    for (side in Side.entries) if (plan.foot(side).planted) {
        val gap = hips.of(side) - soles[side.ordinal].ankle
        val level = min(reach, Vec2(gap.x, gap.z).length)
        drop = max(drop, gap.y - sqrt(reach * reach - level * level))
    }
    if (drop > 0) hips = Hips(hips.middle - UP * drop, hips.across, this)

    val joints = java.util.EnumMap<Joint, P3>(Joint::class.java)
    val front = forward(plan.hips).at(0.0)
    for (side in Side.entries) {
        val left = side == Side.LEFT
        val foot = plan.foot(side)
        val hip = hips.of(side)
        var sole = soles[side.ordinal]
        if (!foot.planted) {
            // A leg that swings far slows down before it is straight. Close to the ground the boot goes where it will land.
            val far = sole.ankle - hip
            val easy = reach * 0.96
            val over = max(0.0, far.length - easy)
            val slack = reach - easy
            val soft = over - slack * (1 - StrictMath.exp(-over / slack))
            val back = max(soft * min(1.0, foot.lift / 0.03), far.length - reach)
            if (back > 0) sole = sole.moved(far * (-back / far.length))
        }
        joints[if (left) LEFT_HIP else RIGHT_HIP] = hip
        joints[if (left) LEFT_KNEE else RIGHT_KNEE] = hinge(hip, sole.ankle, thigh, shin, forward(foot.yaw).at(0.0) + front * 0.5)
        joints[if (left) LEFT_ANKLE else RIGHT_ANKLE] = sole.ankle
        joints[if (left) LEFT_HEEL else RIGHT_HEEL] = sole.heel
        joints[if (left) LEFT_BALL else RIGHT_BALL] = sole.ball
        joints[if (left) LEFT_TOE else RIGHT_TOE] = sole.toe
        if (!foot.planted) continue
        if (foot.pitch >= 0) loaded += if (left) LEFT_HEEL else RIGHT_HEEL
        if (foot.pitch <= 0) loaded += if (left) LEFT_TOE else RIGHT_TOE
        if (foot.pitch <= 0 && foot.pitch >= -TOE_ONLY) loaded += if (left) LEFT_BALL else RIGHT_BALL
    }
    trunk(plan, hips.middle, joints)
    return Figure(joints, loaded)
}

/** The direction a leaning trunk points at a share of the whole lean. */
private fun leaning(lean: Vec2, share: Double): P3 {
    val angle = lean.length * share
    if (angle < 1e-9) return UP
    val out = lean * (StrictMath.sin(angle) / lean.length)
    return P3(out.x, StrictMath.cos(angle), out.y)
}

private fun Build.trunk(plan: Plan, pelvis: P3, joints: MutableMap<Joint, P3>) {
    val stride = plan.stride()
    val middle = pelvis + leaning(plan.lean, 0.7) * waist
    val spine = leaning(plan.lean, 1.0)
    val neckBase = middle + spine * chest
    // The shoulders turn against the hips.
    val across = right(plan.chest + 0.12 * stride * plan.arms).at(0.0).squareTo(spine)
    val front = spine cross across
    joints[PELVIS] = pelvis
    joints[CHEST] = middle
    joints[NECK] = neckBase

    // He keeps his eyes level, so the head leans less than the trunk.
    val upright = leaning(plan.lean, 0.3)
    val gaze = forward(plan.head).at(0.0).squareTo(upright)
    val head = neckBase + (upright * 0.97 + gaze * 0.25).unit() * neck
    joints[HEAD] = head
    joints[CROWN] = head + upright * crown
    joints[FACE] = head + gaze * 0.1

    val shrug = plan.breath
    val rise = StrictMath.atan2(chest - 0.04, shoulder) + shrug
    val span = StrictMath.hypot(chest - 0.04, shoulder)
    for (side in Side.entries) {
        val left = side == Side.LEFT
        val sign = if (left) -1.0 else 1.0
        val out = across * sign
        val top = middle + out * (span * StrictMath.cos(rise)) + spine * (span * StrictMath.sin(rise))
        // Each arm goes forward with the opposite leg.
        val swing = -sign * plan.arms * stride + 0.06
        val flex = plan.elbow + 0.5 * swing
        fun hanging(angle: Double, aside: Double) =
            (spine * -StrictMath.cos(angle) + front * StrictMath.sin(angle) + out * aside).unit()
        val elbow = top + hanging(swing, 0.2) * upperArm
        joints[if (left) LEFT_SHOULDER else RIGHT_SHOULDER] = top
        joints[if (left) LEFT_ELBOW else RIGHT_ELBOW] = elbow
        joints[if (left) LEFT_WRIST else RIGHT_WRIST] = elbow + hanging(swing + flex, -0.12) * forearm
    }
}
