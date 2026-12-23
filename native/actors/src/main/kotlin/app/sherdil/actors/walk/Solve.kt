package app.sherdil.actors.walk

import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.clavicle
import app.sherdil.actors.rig.forearm
import app.sherdil.actors.rig.heel
import app.sherdil.actors.rig.plantFoot
import app.sherdil.actors.rig.raiseArm
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.toe
import app.sherdil.actors.rig.toeTip
import app.sherdil.actors.rig.turnZ
import app.sherdil.actors.rig.upperArm
import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** The parts of a boot that can carry weight. */
enum class Sole { HEEL, BALL, TOE }

/** The parts of him other than his boots that can carry weight. */
enum class Prop { KNEE, SEAT, BACK, ELBOW, PALM }

/** One such part. The seat and the back have no side. */
data class Load(val prop: Prop, val side: Side?)

/** One drawable moment: the pose, where it stands and what carries it. A loaded part of a boot does not move over the ground. */
class Moment internal constructor(
    val pose: Pose, val placement: Placement, private val left: Set<Sole>, private val right: Set<Sole>,
    /** How far a standing boot is from its place because a joint cannot go further, or how far the hips must drop to hold it. A good plan has none. */
    internal val miss: Double = 0.0,
    /** What else bears on the ground, and the place in the world under it. That place holds still while it carries. */
    val props: Map<Load, Vec3> = emptyMap(),
) {
    fun loaded(side: Side) = if (side == Side.LEFT) left else right

    /** The same moment on a floor so many metres above the ground of the map. */
    internal fun raised(by: Double) =
        if (by == 0.0) this
        else Moment(pose, placement.copy(feet = placement.feet + Vec3.UP * by), left, right, miss, props.mapValues { (_, at) -> at + Vec3.UP * by })
}

private val HIP = Bone.THIGH_R.rest
private val HIP_DROP = Bone.PELVIS.rest.y - HIP.y
internal val HIP_ASIDE = HIP.x
private val ANKLE = Bone.FOOT_R.rest
private val BALL_JOINT = Bone.TOE_R.rest

/** How far heel, ball joint and toe tip are from the ankle along the sole. */
internal val HEEL_BACK = Socket.HEEL_R.rest.at.z - ANKLE.z
private val BALL_AHEAD = ANKLE.z - BALL_JOINT.z
internal val TIP_AHEAD = ANKLE.z - Socket.TOE_R.rest.at.z
internal val SOLE = HEEL_BACK + BALL_AHEAD

/** From hip to ankle with the knee bent by about seven degrees. No leg goes further, so no knee locks. */
internal val REACH = (Bone.SHIN_R.offset.length + Bone.FOOT_R.offset.length) * 0.998

/** Past this the ball leaves the ground too, and only the toe is left. */
private const val TOE_ONLY = 0.6

/** A boot in the world: the ankle, the way it lies, how far the toes bend up from it and the parts of its sole. */
internal class Boot(val ankle: Vec3, val turn: Quat, val bend: Double, val heel: Vec3, val ball: Vec3)

internal fun boot(foot: Foot): Boot {
    val ahead = forward(foot.yaw)
    val rise = ((foot.ballY - foot.heelY) / SOLE).coerceIn(-0.9, 0.9)
    val level = sqrt(1 - rise * rise)
    val along = Vec3(ahead.x * level, rise, ahead.y * level)
    val out = Vec3(-ahead.x * rise, level, -ahead.y * rise)
    val heel = (foot.at + ahead * -HEEL_BACK).at(foot.heelY + foot.lift)
    val sin = StrictMath.sin(foot.pitch)
    val cos = StrictMath.cos(foot.pitch)
    val front = along * cos + out * sin
    val up = out * cos - along * sin
    val turn = Quat.ofAxes(front cross up, up, -front)
    if (foot.pitch >= 0) return Boot(heel + front * HEEL_BACK + up * ANKLE.y, turn, 0.0, heel, heel + front * SOLE)

    // The heel rises about the ball joint while the toes lie flat. Late in the push they roll over the tip as well.
    val curl = max(0.0, -foot.pitch - TOE_ONLY)
    val toes = along * StrictMath.cos(curl) - out * StrictMath.sin(curl)
    val toesUp = out * StrictMath.cos(curl) + along * StrictMath.sin(curl)
    val ball = heel + along * (HEEL_BACK + TIP_AHEAD) - toes * (TIP_AHEAD - BALL_AHEAD)
    val ankle = ball + toesUp * BALL_JOINT.y - front * BALL_AHEAD + up * (ANKLE.y - BALL_JOINT.y)
    return Boot(ankle, turn, -foot.pitch - curl, ankle - front * HEEL_BACK - up * ANKLE.y, ball)
}

/** The pelvis in the world and both hip joints. */
internal class Hips(val pelvis: Frame) {
    fun of(side: Side) = pelvis * Vec3(side.sign * HIP.x, -HIP_DROP, 0.0)
}

/** How far the right boot is ahead of the left. Arms, hips and shoulders swing with it. */
internal fun Plan.stride(): Double {
    val apart = (right.at - left.at) dot forward(hips)
    // It eases toward a most of one metre and never stops short.
    return apart / sqrt(1 + apart * apart)
}

internal fun hips(plan: Plan): Hips {
    // The hip goes forward with its own foot, and the side without support hangs a little.
    val stride = plan.stride()
    val across = right(plan.hips - 0.14 * stride)
    val drop = plan.sway * 1.2
    // A long stride tips the pelvis forward, which lets the hind leg go further back.
    val tip = plan.lean * 0.35 + forward(plan.hips) * (0.25 * stride * stride)
    val turn = attitude(leaning(tip, 1.0), Vec3(across.x, drop, across.y))
    val middle = (plan.root + plan.drift + right(plan.hips) * plan.sway).at(plan.height)
    return Hips(Frame(middle + turn * Vec3(0.0, HIP_DROP, 0.0), turn))
}

/** The attitude with this way up whose right side comes as near to [across] as it can. */
private fun attitude(up: Vec3, across: Vec3): Quat {
    val x = (across - up * (across dot up)).unit()
    return Quat.ofAxes(x, up, x cross up)
}

/** The direction a leaning trunk points at a share of the whole lean. */
private fun leaning(lean: Vec2, share: Double): Vec3 {
    val angle = lean.length * share
    if (angle < 1e-9) return Vec3.UP
    val out = lean * (StrictMath.sin(angle) / lean.length)
    return Vec3(out.x, StrictMath.cos(angle), out.y)
}

/** Poses the whole body so that the loaded parts of the boots stay where they are. */
internal fun solve(plan: Plan, arms: Boolean = true): Moment {
    val boots = Side.entries.map { boot(plan.foot(it)) }
    var hips = hips(plan)
    val drop = Side.entries.filter { plan.foot(it).planted }.maxOfOrNull { tooHigh(hips.of(it), boots[it.ordinal].ankle) } ?: 0.0
    if (drop > 0) hips = Hips(hips.pelvis.copy(at = hips.pelvis.at - Vec3.UP * drop))

    val placement = Placement(plan.root.at(plan.ground), plan.hips)
    val model = placement.frame.inverse()
    val pose = AT_EASE.copy()
    var miss = max(0.0, drop)
    val pelvis = model * hips.pelvis
    pose.pelvis = pelvis.at - Bone.PELVIS.rest
    pose[Bone.PELVIS] = pelvis.turn
    for (side in Side.entries) {
        val foot = plan.foot(side)
        val boot = boots[side.ordinal]
        val ankle = if (foot.planted) boot.ankle else eased(boot.ankle, hips.of(side), foot.lift)
        val sole = Frame(ankle - boot.turn * Vec3(0.0, ANKLE.y, 0.0), boot.turn)
        // Hip and ankle share the turn between pelvis and boot, the hip most of it.
        val knee = forward(plan.hips + 0.72 * turn(plan.hips, foot.yaw)).at(0.0)
        val gap = pose.plantFoot(side, model * sole, pole = model.turn * knee).metres
        if (foot.planted) miss = max(miss, gap)
        else {
            // An ankle that bends no further lets the heel or the toes hang, so the whole boot goes up by as much.
            // Each end is measured from the ground under it, because on a slope one of them is lower.
            val tipY = foot.ballY + (foot.ballY - foot.heelY) * ((TIP_AHEAD - BALL_AHEAD) / SOLE)
            fun sunk() = listOf(heel(side) to foot.heelY, toeTip(side) to tipY).maxOf { (end, ground) -> ground + foot.lift * 0.7 - (placement.frame * (pose.frame(end.bone) * end.local.at)).y }
            // On a steep hill it can be a long way. A leg folded up as far as it goes only gets worse by it, so there the best height counts.
            val highest = if (foot.slope != 0.0) 0.27 else 0.10
            fun lift(by: Double) = pose.plantFoot(side, model * sole.copy(at = sole.at + Vec3.UP * by), pole = model.turn * knee)
            var up = 0.0
            var best = 0.0 to sunk()
            var tries = 0
            while (gap > 1e-3 && sunk() > 5e-4 && tries++ < highest * 60 && up < highest) {
                up = min(highest + 0.01, up + sunk())
                lift(up)
                if (sunk() < best.second) best = up to sunk()
            }
            if (up != best.first) lift(best.first)
        }
        pose.bend(toe(side), flex = Math.toDegrees(boot.bend))
    }
    pose.trunk(plan, model.turn, pelvis.turn, arms)
    return Moment(pose, placement, carries(plan.left), carries(plan.right), miss)
}

/** What [solve] answers as the miss if the other boot is off the ground: only this one can miss its place then. */
internal fun missOf(plan: Plan, side: Side): Double {
    val foot = plan.foot(side)
    if (!foot.planted) return 0.0
    val boot = boot(foot)
    val hips = hips(plan)
    val drop = max(0.0, tooHigh(hips.of(side), boot.ankle))
    val at = if (drop > 0) hips.pelvis.at - Vec3.UP * drop else hips.pelvis.at
    val model = Placement(plan.root.at(plan.ground), plan.hips).frame.inverse()
    val pose = AT_EASE.copy()
    pose.pelvis = model * at - Bone.PELVIS.rest
    pose[Bone.PELVIS] = model.turn * hips.pelvis.turn
    val sole = Frame(boot.ankle - boot.turn * Vec3(0.0, ANKLE.y, 0.0), boot.turn)
    val knee = forward(plan.hips + 0.72 * turn(plan.hips, foot.yaw)).at(0.0)
    return max(drop, pose.plantFoot(side, model * sole, pole = model.turn * knee).metres)
}

/** How far the hip must come down for the leg to reach. */
internal fun tooHigh(hip: Vec3, ankle: Vec3): Double {
    val gap = hip - ankle
    val level = min(REACH, Vec2(gap.x, gap.z).length)
    return gap.y - sqrt(REACH * REACH - level * level)
}

/** A leg that swings far slows down before it is straight. Close to the ground the boot goes where it will land. */
private fun eased(ankle: Vec3, hip: Vec3, lift: Double): Vec3 {
    val far = ankle - hip
    val slack = REACH * 0.04
    val over = max(0.0, far.length - REACH + slack)
    val soft = over - slack * (1 - StrictMath.exp(-over / slack))
    val back = max(soft * min(1.0, lift / 0.03), far.length - REACH)
    return if (back > 0) ankle - far * (back / far.length) else ankle
}

private fun carries(foot: Foot): Set<Sole> = when {
    !foot.planted -> emptySet()
    foot.pitch > 0 -> setOf(Sole.HEEL)
    foot.pitch == 0.0 -> setOf(Sole.HEEL, Sole.BALL, Sole.TOE)
    foot.pitch >= -TOE_ONLY -> setOf(Sole.BALL, Sole.TOE)
    else -> setOf(Sole.TOE)
}

private fun Pose.trunk(plan: Plan, model: Quat, pelvis: Quat, arms: Boolean) {
    val stride = plan.stride()
    // The shoulders turn against the hips. The three joints of the back share the way evenly.
    val chest = model * attitude(leaning(plan.lean + forward(plan.chest) * plan.stoop, 1.0), right(plan.chest + 0.12 * stride * plan.arms).at(0.0))
    val back = slerp(Quat.IDENTITY, pelvis.inverse() * chest, 1.0 / 3)
    for (bone in listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST)) this[bone] = back
    // He keeps his eyes level, so the head leans less than the trunk.
    val head = model * attitude(leaning(plan.lean, 0.15), right(plan.head).at(0.0))
    val neck = slerp(Quat.IDENTITY, chest.inverse() * head, 0.5)
    this[Bone.NECK] = neck
    this[Bone.HEAD] = neck

    if (arms) for (side in Side.entries) {
        // Each arm goes forward with the opposite leg.
        val free = -side.sign * plan.arms * stride + 0.06
        val swing = free + 0.9 * plan.bow
        val arm = Quat.ofRotationVector(Vec3(swing, 0.0, side.sign * 0.17))
        raiseArm(side, arm)
        // A full chest lifts the shoulders, and the arms hang as before.
        this[clavicle(side)] = turnZ(side.sign * plan.breath) * this[clavicle(side)]
        this[upperArm(side)] = this[clavicle(side)].inverse() * arm
        bend(forearm(side), flex = Math.toDegrees(plan.elbow + 0.5 * min(swing, max(free, 0.8))), twist = 12.0)
    }
}
