package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve

typealias P3 = Vec3

enum class Joint {
    PELVIS, CHEST, NECK, HEAD, CROWN, FACE,
    LEFT_HIP, LEFT_KNEE, LEFT_ANKLE, LEFT_HEEL, LEFT_BALL, LEFT_TOE,
    RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE, RIGHT_HEEL, RIGHT_BALL, RIGHT_TOE,
    LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST,
    RIGHT_SHOULDER, RIGHT_ELBOW, RIGHT_WRIST,
}

/** One drawable moment: where every joint is, and which joints carry weight and so must not slide. */
data class Figure(val joints: Map<Joint, P3>, val loaded: Set<Joint>) {
    operator fun get(joint: Joint) = joints.getValue(joint)
}

/** Reads the joints from the solved skeleton, so the measures see exactly what is drawn. */
fun figure(moment: Moment): Figure {
    val man = solve(moment.pose, moment.placement)
    val joints = java.util.EnumMap<Joint, P3>(Joint::class.java)
    fun put(joint: Joint, bone: Bone) { joints[joint] = man[bone].at }
    put(Joint.PELVIS, Bone.PELVIS)
    put(Joint.CHEST, Bone.CHEST)
    put(Joint.NECK, Bone.NECK)
    put(Joint.HEAD, Bone.HEAD)
    joints[Joint.CROWN] = man[Bone.HEAD] * Vec3(0.0, 1.70 - Bone.HEAD.rest.y, 0.0)
    joints[Joint.FACE] = man[Socket.EYES].at
    val loaded = mutableSetOf<Joint>()
    for (side in Side.entries) {
        fun joint(name: String) = Joint.valueOf("${side}_$name")
        fun bone(right: Bone) = if (side == Side.RIGHT) right else right.twin
        put(joint("HIP"), bone(Bone.THIGH_R))
        put(joint("KNEE"), bone(Bone.SHIN_R))
        put(joint("ANKLE"), bone(Bone.FOOT_R))
        joints[joint("HEEL")] = man[if (side == Side.RIGHT) Socket.HEEL_R else Socket.HEEL_L].at
        // The ball of the sole lies under the toe joint.
        joints[joint("BALL")] = man[bone(Bone.TOE_R)] * Vec3(0.0, -Bone.TOE_R.rest.y, 0.0)
        joints[joint("TOE")] = man[if (side == Side.RIGHT) Socket.TOE_R else Socket.TOE_L].at
        put(joint("SHOULDER"), bone(Bone.UPPER_ARM_R))
        put(joint("ELBOW"), bone(Bone.FOREARM_R))
        put(joint("WRIST"), bone(Bone.HAND_R))
        for (part in moment.loaded(side)) loaded += joint(part.name)
        for ((prop, part) in listOf(Prop.KNEE to "KNEE", Prop.ELBOW to "ELBOW", Prop.PALM to "WRIST")) if (Load(prop, side) in moment.props) loaded += joint(part)
    }
    return Figure(joints, loaded)
}
