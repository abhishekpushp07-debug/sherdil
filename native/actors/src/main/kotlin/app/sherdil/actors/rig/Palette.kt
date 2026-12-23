package app.sherdil.actors.rig

/**
 * Joints that exist only to keep cloth full when skin follows its bones in straight lines. Nobody poses them:
 * the palette derives each from its neighbours. Half bends round an elbow, knee, hip and shoulder. Tops and middles let a limb twist gradually.
 */
enum class Helper(val at: Bone) {
    SHOULDER_R(Bone.UPPER_ARM_R), UPPER_ARM_TOP_R(Bone.UPPER_ARM_R), UPPER_ARM_MIDDLE_R(Bone.UPPER_ARM_R),
    ELBOW_R(Bone.FOREARM_R), FOREARM_TOP_R(Bone.FOREARM_R), FOREARM_MIDDLE_R(Bone.FOREARM_R),
    HIP_R(Bone.THIGH_R), KNEE_R(Bone.SHIN_R),
    SHOULDER_L(Bone.UPPER_ARM_L), UPPER_ARM_TOP_L(Bone.UPPER_ARM_L), UPPER_ARM_MIDDLE_L(Bone.UPPER_ARM_L),
    ELBOW_L(Bone.FOREARM_L), FOREARM_TOP_L(Bone.FOREARM_L), FOREARM_MIDDLE_L(Bone.FOREARM_L),
    HIP_L(Bone.THIGH_L), KNEE_L(Bone.SHIN_L);

    /** Its place in the palette, after the bones. */
    val joint get() = Bone.entries.size + ordinal
}

val Bone.joint get() = ordinal
val JOINTS = Bone.entries.size + Helper.entries.size
const val JOINT_FLOATS = 16
val PALETTE_FLOATS = JOINTS * JOINT_FLOATS

// Each helper's sculpted turn and the direction its limb twists about, seen from its parent.
private val HELPER_BIND = Helper.entries.map { BIND[it.at] }
private val HELPER_AXIS = HELPER_BIND.map { it * Vec3.UP }

private val INVERSE_BIND: List<Frame> = solve(BIND).let { bind ->
    Bone.entries.map { bind[it].inverse() } + Helper.entries.map { Frame(bind[it.at].at, bind.limb(it).turn(it)).inverse() }
}

/**
 * Writes the skinning matrices into [out], sixteen floats a joint in columns as Filament wants them.
 * Each actor owns its own array. They carry the sculpted body straight to where [solved] put the bones, world placement included.
 */
fun palette(solved: Solved, out: FloatArray) {
    require(out.size == PALETTE_FLOATS) { "A palette holds $PALETTE_FLOATS floats" }
    val f = solved.frames
    val moved = DoubleArray(7)
    var limb: Limb? = null
    for (joint in 0 until JOINTS) {
        val inverse = INVERSE_BIND[joint]
        if (joint < Bone.entries.size) {
            val o = joint * 7
            compose(f[o], f[o + 1], f[o + 2], f[o + 3], f[o + 4], f[o + 5], f[o + 6], inverse.at, inverse.turn, moved, 0)
        } else {
            val helper = Helper.entries[joint - Bone.entries.size]
            val o = helper.at.ordinal * 7
            // The helpers of one limb follow each other and share how it moved.
            if (limb?.at != helper.at) limb = solved.limb(helper)
            val turn = limb!!.turn(helper)
            compose(f[o], f[o + 1], f[o + 2], turn.x, turn.y, turn.z, turn.w, inverse.at, inverse.turn, moved, 0)
        }
        write(moved, out, joint * JOINT_FLOATS)
    }
}

fun palette(pose: Pose, placement: Placement = Placement()) = FloatArray(PALETTE_FLOATS).also { palette(solve(pose, placement), it) }

private class Limb(val at: Bone, val parent: Quat, val bind: Quat, val moved: Quat, val twist: Quat)

private fun Solved.turn(bone: Bone) = (bone.ordinal * 7).let { Quat(frames[it + 3], frames[it + 4], frames[it + 5], frames[it + 6]) }

private fun Solved.limb(helper: Helper): Limb {
    val parent = turn(helper.at.parent!!)
    // Measured from the sculpted attitude, a twist stays well defined even with the arm straight up.
    val bind = HELPER_BIND[helper.ordinal]
    val moved = parent.inverse() * turn(helper.at) * bind.inverse()
    return Limb(helper.at, parent, bind, moved, moved.twistAbout(HELPER_AXIS[helper.ordinal]))
}

private fun Limb.turn(helper: Helper): Quat {
    val turn = when (helper) {
        Helper.SHOULDER_R, Helper.SHOULDER_L, Helper.ELBOW_R, Helper.ELBOW_L -> half(moved * twist.inverse())
        // A raised arm may roll by a right angle. Shoulder, top and middle share it, or the sleeve would wring itself thin.
        Helper.UPPER_ARM_TOP_R, Helper.UPPER_ARM_TOP_L -> moved * slerp(Quat.IDENTITY, twist, 2 / 3.0).inverse()
        Helper.UPPER_ARM_MIDDLE_R, Helper.UPPER_ARM_MIDDLE_L -> moved * slerp(Quat.IDENTITY, twist, 1 / 3.0).inverse()
        Helper.FOREARM_TOP_R, Helper.FOREARM_TOP_L -> moved * twist.inverse()
        Helper.FOREARM_MIDDLE_R, Helper.FOREARM_MIDDLE_L -> moved * half(twist).inverse()
        Helper.HIP_R, Helper.HIP_L, Helper.KNEE_R, Helper.KNEE_L -> half(moved)
    }
    return parent * turn * bind
}

/** Halfway from no turn at all, the short way. */
private fun half(turn: Quat) = Quat(turn.x, turn.y, turn.z, turn.w + if (turn.w < 0) -1.0 else 1.0).unit()

private fun write(frame: DoubleArray, out: FloatArray, o: Int) {
    val x = frame[3]
    val y = frame[4]
    val z = frame[5]
    val w = frame[6]
    out[o] = (1 - 2 * (y * y + z * z)).toFloat()
    out[o + 1] = (2 * (x * y + z * w)).toFloat()
    out[o + 2] = (2 * (x * z - y * w)).toFloat()
    out[o + 3] = 0f
    out[o + 4] = (2 * (x * y - z * w)).toFloat()
    out[o + 5] = (1 - 2 * (x * x + z * z)).toFloat()
    out[o + 6] = (2 * (y * z + x * w)).toFloat()
    out[o + 7] = 0f
    out[o + 8] = (2 * (x * z + y * w)).toFloat()
    out[o + 9] = (2 * (y * z - x * w)).toFloat()
    out[o + 10] = (1 - 2 * (x * x + y * y)).toFloat()
    out[o + 11] = 0f
    out[o + 12] = frame[0].toFloat()
    out[o + 13] = frame[1].toFloat()
    out[o + 14] = frame[2].toFloat()
    out[o + 15] = 1f
}
