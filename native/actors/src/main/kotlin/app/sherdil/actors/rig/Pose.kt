package app.sherdil.actors.rig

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

    /** A new pose [amount] of the way to [to], each joint turning the short way. */
    fun blend(to: Pose, amount: Double, mask: Mask? = null) = Pose().also { out ->
        for (bone in Bone.entries) out[bone] = slerp(this[bone], to[bone], amount * (mask?.get(bone) ?: 1.0))
        out.pelvis = mix(pelvis, to.pelvis, amount * (mask?.get(Bone.PELVIS) ?: 1.0))
    }

    /** One bone in model space, for posing. [solve] does all of them at once. */
    fun frame(bone: Bone): Frame = bone.parent.let { if (it == null) root(this) else hang(frame(it), bone, this) }
}

/** Fingers fold across the palm. The thumb folds over them. */
fun curlAxis(digit: Digit) = if (digit == Digit.THUMB) Vec3(-0.35, 0.55, -0.75).unit() else Vec3.FORWARD

/** Where a man stands: [feet] is the ground between his soles in world axes, [heading] is clockwise from north in radians. */
data class Placement(val feet: Vec3 = Vec3.ZERO, val heading: Double = 0.0) {
    val frame get() = Frame(feet, Quat.about(Vec3.UP, -heading))
}

/** Every bone of a pose, placed. */
class Solved internal constructor(private val frames: Array<Frame>) {
    operator fun get(bone: Bone) = frames[bone.ordinal]
    operator fun get(socket: Socket) = this[socket.bone] * socket.local
}

fun solve(pose: Pose, placement: Placement = Placement()): Solved {
    val frames = arrayOfNulls<Frame>(Bone.entries.size)
    for (bone in Bone.entries) {
        frames[bone.ordinal] = bone.parent.let {
            if (it == null) placement.frame * root(pose) else hang(frames[it.ordinal]!!, bone, pose)
        }
    }
    @Suppress("UNCHECKED_CAST")
    return Solved(frames as Array<Frame>)
}

private fun root(pose: Pose) = Frame(Bone.PELVIS.rest + pose.pelvis, pose[Bone.PELVIS])
private fun hang(parent: Frame, bone: Bone, pose: Pose) = Frame(parent * bone.offset, parent.turn * pose[bone])
