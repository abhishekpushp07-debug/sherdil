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

private val INVERSE_BIND: List<Frame> = solve(BIND).let { bind ->
    Bone.entries.map { bind[it].inverse() } + Helper.entries.map { bind.helper(it).inverse() }
}

/**
 * Writes the skinning matrices into [out], sixteen floats a joint in columns as Filament wants them.
 * Each actor owns its own array. They carry the sculpted body straight to where [solved] put the bones.
 */
fun palette(solved: Solved, out: FloatArray) {
    require(out.size == PALETTE_FLOATS) { "A palette holds $PALETTE_FLOATS floats" }
    for (bone in Bone.entries) (solved[bone] * INVERSE_BIND[bone.joint]).write(out, bone.joint)
    for (helper in Helper.entries) (solved.helper(helper) * INVERSE_BIND[helper.joint]).write(out, helper.joint)
}

fun palette(pose: Pose, placement: Placement = Placement()) = FloatArray(PALETTE_FLOATS).also { palette(solve(pose, placement), it) }

private fun Solved.helper(helper: Helper): Frame {
    val bone = this[helper.at]
    val parent = this[helper.at.parent!!].turn
    // Measured from the sculpted attitude, a twist stays well defined even with the arm straight up.
    val bind = BIND[helper.at]
    val moved = parent.inverse() * bone.turn * bind.inverse()
    val twist = moved.twistAbout(bind * Vec3.UP)
    val swing = moved * twist.inverse()
    val turn = when (helper) {
        Helper.SHOULDER_R, Helper.SHOULDER_L, Helper.ELBOW_R, Helper.ELBOW_L -> half(swing)
        Helper.UPPER_ARM_TOP_R, Helper.UPPER_ARM_TOP_L, Helper.FOREARM_TOP_R, Helper.FOREARM_TOP_L -> swing
        Helper.UPPER_ARM_MIDDLE_R, Helper.UPPER_ARM_MIDDLE_L, Helper.FOREARM_MIDDLE_R, Helper.FOREARM_MIDDLE_L -> swing * half(twist)
        Helper.HIP_R, Helper.HIP_L, Helper.KNEE_R, Helper.KNEE_L -> half(moved)
    }
    return Frame(bone.at, parent * turn * bind)
}

private fun half(turn: Quat) = slerp(Quat.IDENTITY, turn, 0.5)

private fun Frame.write(out: FloatArray, joint: Int) {
    val o = joint * JOINT_FLOATS
    val x = turn * Vec3.RIGHT
    val y = turn * Vec3.UP
    val z = x cross y
    for ((column, v) in arrayOf(x, y, z, at).withIndex()) {
        out[o + column * 4] = v.x.toFloat()
        out[o + column * 4 + 1] = v.y.toFloat()
        out[o + column * 4 + 2] = v.z.toFloat()
        out[o + column * 4 + 3] = if (column == 3) 1f else 0f
    }
}
