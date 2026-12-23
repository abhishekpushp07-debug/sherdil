package app.sherdil.actors.rig

import kotlin.math.atan2

/** How far each bone follows the second pose of a blend, from 0 to 1. The pelvis entry also carries the pelvis offset. */
class Mask(share: (Bone) -> Double) {
    private val shares = DoubleArray(Bone.entries.size) { share(Bone.entries[it]) }
    operator fun get(bone: Bone) = shares[bone.ordinal]

    companion object {
        /** Arms, chest and head over somebody else's legs. The turn is shared along the back so the waist does not crease. */
        val UPPER = Mask { bone ->
            when {
                bone == Bone.WAIST -> 1.0 / 3
                bone == Bone.SPINE -> 2.0 / 3
                else -> if (generateSequence(bone) { it.parent }.any { it == Bone.CHEST }) 1.0 else 0.0
            }
        }
    }
}

/** An attitude of the whole body: one turn per bone relative to rest, and how far the pelvis has moved from rest. */
class Pose private constructor(var pelvis: Vec3, private val turns: Array<Quat>) {
    constructor() : this(Vec3.ZERO, Array(Bone.entries.size) { Quat.IDENTITY })

    operator fun get(bone: Bone) = turns[bone.ordinal]
    operator fun set(bone: Bone, turn: Quat) { turns[bone.ordinal] = turn }

    /** Sets the right bone and gives its left twin the mirrored turn. */
    fun both(right: Bone, turn: Quat) {
        this[right] = turn
        this[right.twin] = turn.mirrored()
    }

    /** Bends all three joints of a finger toward the palm. */
    fun curl(side: Side, digit: Digit, degrees: Double) = curl(side, digit, degrees, degrees, degrees * 0.65)

    fun curl(side: Side, digit: Digit, first: Double, second: Double, third: Double) {
        for ((i, degrees) in listOf(first, second, third).withIndex()) bend(knuckle(side, digit, i + 1), flex = degrees)
    }

    fun copy() = Pose(pelvis, turns.copyOf())

    fun mirrored() = Pose().also { out ->
        out.pelvis = pelvis.mirrored()
        for (bone in Bone.entries) out[bone.twin] = this[bone].mirrored()
    }

    /** The pose [amount] of the way to [to], each joint turning the short way. Written over [into], which may be one of the two. */
    fun blend(to: Pose, amount: Double, mask: Mask? = null, into: Pose = Pose()): Pose {
        into.pelvis = mix(pelvis, to.pelvis, amount * (mask?.get(Bone.PELVIS) ?: 1.0))
        for (i in turns.indices) {
            val bone = Bone.entries[i]
            val share = amount * (mask?.get(bone) ?: 1.0)
            into.turns[i] = if (bone.hinged) mixHinge(turns[i], to.turns[i], share) else slerp(turns[i], to.turns[i], share)
        }
        return into
    }

    /** One bone in model space, for posing. [solve] does all of them at once. */
    fun frame(bone: Bone): Frame = bone.parent.let { if (it == null) root(this) else hang(frame(it), bone, this) }

    /** The turn of that frame alone. */
    fun turn(bone: Bone): Quat = bone.parent.let { if (it == null) this[bone] else turn(it) * this[bone] }
}

/** Blends the bend of an elbow and the roll of its forearm apart. Together they would tilt the arm off its hinge on the way. */
private fun mixHinge(a: Quat, b: Quat, t: Double): Quat {
    if (t == 0.0) return a
    if (t == 1.0) return b
    // bend * roll is (sin b cos r, cos b sin r, sin b sin r, cos b cos r) in half angles.
    fun bend(q: Quat) = if (q.w < 0) atan2(-q.x, -q.w) else atan2(q.x, q.w)
    fun roll(q: Quat) = if (q.w < 0) atan2(-q.y, -q.w) else atan2(q.y, q.w)
    return turnX(Math.toDegrees(2 * mix(bend(a), bend(b), t))) * turnY(Math.toDegrees(2 * mix(roll(a), roll(b), t)))
}

/** Fingers fold across the palm. The thumb folds over them. */
fun curlAxis(digit: Digit) = if (digit == Digit.THUMB) Vec3(-0.80, 0.30, -0.50).unit() else Vec3.FORWARD

/** Where a man stands: [feet] is the ground between his soles in world axes, [heading] is clockwise from north in radians. */
data class Placement(val feet: Vec3 = Vec3.ZERO, val heading: Double = 0.0) {
    val frame get() = Frame(feet, Quat.about(Vec3.UP, -heading))
}

/** Every bone of a pose, placed. Give it back to [solve] to use its memory again. */
class Solved {
    /** Seven numbers a bone: its place, then its turn. */
    internal val frames = DoubleArray(Bone.entries.size * 7)

    operator fun get(bone: Bone) = (bone.ordinal * 7).let { o ->
        Frame(Vec3(frames[o], frames[o + 1], frames[o + 2]), Quat(frames[o + 3], frames[o + 4], frames[o + 5], frames[o + 6]))
    }

    operator fun get(socket: Socket) = this[socket.bone] * socket.local
}

fun solve(pose: Pose, placement: Placement = Placement(), into: Solved = Solved()): Solved {
    val out = into.frames
    val man = placement.frame
    compose(man.at.x, man.at.y, man.at.z, man.turn.x, man.turn.y, man.turn.z, man.turn.w, Bone.PELVIS.rest + pose.pelvis, pose[Bone.PELVIS], out, 0)
    for (i in 1 until Bone.entries.size) {
        val bone = Bone.entries[i]
        val o = bone.parent!!.ordinal * 7
        compose(out[o], out[o + 1], out[o + 2], out[o + 3], out[o + 4], out[o + 5], out[o + 6], bone.offset, pose[bone], out, i * 7)
    }
    return into
}

/** Hangs a frame on another and writes it down, seven numbers from [o]. The phone does this for every bone of every man, so it makes no objects. */
internal fun compose(px: Double, py: Double, pz: Double, x: Double, y: Double, z: Double, w: Double, at: Vec3, turn: Quat, out: DoubleArray, o: Int) {
    val tx = 2 * (y * at.z - z * at.y)
    val ty = 2 * (z * at.x - x * at.z)
    val tz = 2 * (x * at.y - y * at.x)
    out[o] = px + at.x + w * tx + y * tz - z * ty
    out[o + 1] = py + at.y + w * ty + z * tx - x * tz
    out[o + 2] = pz + at.z + w * tz + x * ty - y * tx
    out[o + 3] = w * turn.x + x * turn.w + y * turn.z - z * turn.y
    out[o + 4] = w * turn.y - x * turn.z + y * turn.w + z * turn.x
    out[o + 5] = w * turn.z + x * turn.y - y * turn.x + z * turn.w
    out[o + 6] = w * turn.w - x * turn.x - y * turn.y - z * turn.z
}

private fun root(pose: Pose) = Frame(Bone.PELVIS.rest + pose.pelvis, pose[Bone.PELVIS])
private fun hang(parent: Frame, bone: Bone, pose: Pose) = Frame(parent * bone.offset, parent.turn * pose[bone])
