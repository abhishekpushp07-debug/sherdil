package app.sherdil.actors.hold

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.kneePole
import app.sherdil.actors.rig.reachAnkle
import app.sherdil.actors.rig.reachHand
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.Event
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.minus
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * What the wounds of the last half second do to a man at one moment. [way] points where the rounds went, seen from the
 * model, and is as long as they are hard: 1 for a common rifle round. [head] is the same for his head, which goes further.
 */
class Flinch(val way: Vec3, val head: Vec3 = way, internal val twist: Double = 0.0) {
    operator fun times(share: Double) = Flinch(way * share, head * share, twist * share)

    companion object {
        val NONE = Flinch(Vec3.ZERO)
    }
}

/** A wound takes so many ticks to bend him, holds him there until the second time, and lets go of him by the third. Much like the jolts of a foe. */
private const val BENDS = 4.2
private const val HOLDS = 6.0
private const val WOUND_TICKS = 16.0

/** A round that takes so much of his health pushes with a force of 1. */
private const val COMMON = 25.0
private const val LIGHTEST = 0.45
private const val HARDEST = 1.5

/** However many rounds hit him at once, they push no harder than this. */
private const val MOST = 1.4

/** A round in the head throws the head so many times as far. */
private const val HEAD_SHOT = 1.7

/** The push ahead of a wound that came from nowhere, such as a fall. He only bows a little. */
private const val WINCE = 0.4

/** A force of 1 tilts his back so far, and his head so far again on top of it, in degrees. */
private const val TILT = 26.0
private const val NOD = 12.0

/** A round from ahead throws his left shoulder back, which is the one in front, and a round from behind throws the right one forward. In degrees. */
private const val TWIST = 18.0

/** His knees give by so many metres. From behind and above nothing shows a push from ahead better. */
private const val SINK = 0.08

/** The wounds of one actor. Each push depends only on its age, so a new one joins those that still run. */
internal class Wounds(private val who: Long) {
    private class Wound(val from: Double, val east: Double, val south: Double, val force: Double, val head: Double)

    private val wounds = ArrayList<Wound>()

    fun observe(world: World) {
        wounds.removeAll { world.tick - it.from > WOUND_TICKS + 1 }
        for (event in world.events) if (event is Event.Hit && event.target == who) {
            // The hit has its own muzzle, so nobody has to find the shot that belongs to it.
            val way = event.at - event.from
            val metres = hypot(way.x, way.y)
            val known = metres > 1e-6
            val ahead = forward(world.soldier.heading)
            val force = if (known) sqrt(event.damage / COMMON).coerceIn(LIGHTEST, HARDEST) else WINCE
            val (east, south) = if (known) way.x / metres to way.y / metres else ahead.x to ahead.y
            wounds += Wound(world.tick - 1.0, east, south, force, if (event.head) HEAD_SHOT else 1.0)
        }
    }

    /** [time] counts completed ticks. */
    fun at(time: Double, placement: Placement): Flinch {
        var way = Vec3.ZERO
        var head = Vec3.ZERO
        var all = 0.0
        for (it in wounds) {
            val now = it.force * smooth(0.0, BENDS, time - it.from) * (1 - smooth(HOLDS, WOUND_TICKS, time - it.from))
            val push = Vec3(it.east, 0.0, it.south) * now
            way += push
            head += push * it.head
            all += now
        }
        if (all == 0.0) return Flinch.NONE
        val share = 1 / sqrt(1 + all * all / (MOST * MOST))
        val toModel = placement.frame.turn.inverse()
        return Flinch(toModel * way * share, toModel * head * share)
    }
}

/** Tips over what stands upright, so many degrees for each metre of [way]. */
private fun tip(way: Vec3, degrees: Double) = Quat.ofRotationVector((Vec3.UP cross way) * Math.toRadians(degrees))

/** Bends his back the way the rounds went and lets his knees give. His boots stay where the walk has them. */
internal fun Pose.flinch(by: Flinch) {
    if (by === Flinch.NONE) return
    val boots = Side.entries.map { frame(foot(it)) }
    val knees = Side.entries.map { frame(shin(it)).at - (frame(thigh(it)).at + frame(foot(it)).at) * 0.5 + this[Bone.PELVIS] * kneePole(it) * 0.01 }
    pelvis -= Vec3.UP * (by.way.length * SINK)
    for (side in Side.entries) {
        val boot = boots[side.ordinal]
        reachAnkle(side, boot.at, knees[side.ordinal])
        this[foot(side)] = frame(shin(side)).turn.inverse() * boot.turn
    }
    for ((bone, share) in BACK) {
        val under = frame(bone.parent!!).turn
        this[bone] = under.inverse() * tip(by.way, TILT * share) * under * this[bone] * turnY(by.twist * TWIST * share)
        clamp(bone)
    }
}

private fun Pose.nod(by: Flinch) {
    val neck = frame(Bone.NECK).turn
    this[Bone.HEAD] = neck.inverse() * tip(by.head, NOD) * neck * this[Bone.HEAD]
    clamp(Bone.HEAD)
}

/** The same seen from the way he aims. Behind cover a round from ahead would throw his head up over the edge, so there he bows to it instead. */
private fun Flinch.toward(ahead: Vec3, ducked: Double): Flinch {
    fun low(way: Vec3) = (way dot ahead).let { way + ahead * ((abs(it) - it) * ducked) }
    return Flinch(low(way), low(head), -(way dot ahead) * (1 - ducked))
}

/** A palm has to stay this near to its place, in metres. */
private const val HELD = 0.0008
private const val HALVES = 6

/** So far the gun may slip in his shoulder when a wound takes the fore-end out of his reach, in metres. */
private const val SLIPS = 0.08

/** The same man with the gun as much nearer as his left hand asks for. The barrel keeps its aim. A pistol has no shoulder to slip in. */
private fun Hold.slipping(weapon: Weapon, facing: Quat): Hold {
    val sockets = SOCKETS.getValue(weapon)
    val support = sockets.support
    if (support == null || weapon == Weapon.PISTOL || left.metres <= HELD) return this
    val short = pose.frame(Socket.PALM_L.bone) * Socket.PALM_L.local.at - gun * support.at
    val nearer = Frame(gun.at + short * minOf(1.0, SLIPS / short.length), gun.turn)
    val pose = pose.copy()
    val right = pose.reachHand(Side.RIGHT, nearer * sockets.grip, facing * RIGHT_ELBOW)
    return Hold(pose, nearer, right, pose.reachHand(Side.LEFT, nearer * support, facing * LEFT_ELBOW))
}

/** The man that [make] gives for a flinch, bent as far as both hands can keep the gun. [facing] is the way he aims on level ground. */
internal fun flinching(by: Flinch, ducked: Double, weapon: Weapon, facing: Quat, make: (Flinch) -> Hold): Hold {
    if (by === Flinch.NONE) return make(by)
    val low = by.toward(facing * Vec3.FORWARD, ducked)
    fun bent(share: Double) = make(low * share).slipping(weapon, facing)
    var hold = bent(1.0)
    if (hold.palmGap > HELD) {
        var least = 0.0
        var most = 1.0
        repeat(HALVES) {
            val share = (least + most) / 2
            if (bent(share).palmGap > HELD) most = share else least = share
        }
        hold = bent(least)
    }
    hold.pose.nod(low)
    return hold
}
