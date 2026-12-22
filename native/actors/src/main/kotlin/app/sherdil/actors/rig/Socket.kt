package app.sherdil.actors.rig

private val BARREL_DOWN = turnX(-90.0)

/**
 * Named places on the body, written in model space at rest.
 * A palm frame is the frame of what the hand holds: the handle passes through its origin, -Z is where the barrel points, +Y is the top.
 * So a weapon drawn with its grip at the origin, muzzle toward -Z, sits in the hand when it takes the palm's frame.
 */
enum class Socket(val bone: Bone, val rest: Frame) {
    PALM_R(Bone.HAND_R, Frame(Vec3(0.145, 0.775, 0.008), BARREL_DOWN)),
    PALM_L(Bone.HAND_L, PALM_R.rest.mirrored()),
    /** Where a rifle butt presses. */
    SHOULDER_POCKET(Bone.CHEST, Frame(Vec3(0.125, 1.36, -0.105))),
    EYES(Bone.HEAD, Frame(Vec3(0.0, 1.61, -0.082))),
    HEAD(Bone.HEAD, Frame(Vec3(0.0, 1.64, 0.0))),
    BACK(Bone.CHEST, Frame(Vec3(0.0, 1.30, 0.15))),
    SLING_R(Bone.CHEST, Frame(Vec3(0.17, 1.25, 0.19), BARREL_DOWN)),
    SLING_L(Bone.CHEST, SLING_R.rest.mirrored()),
    HOLSTER(Bone.THIGH_R, Frame(Vec3(0.20, 0.83, 0.0), BARREL_DOWN)),
    PATCH(Bone.UPPER_ARM_L, Frame(Vec3(-0.240, 1.30, 0.015), turnY(90.0))),
    HEEL_R(Bone.FOOT_R, Frame(Vec3(0.09, 0.0, 0.09))),
    TOE_R(Bone.TOE_R, Frame(Vec3(0.095, 0.0, -0.165))),
    HEEL_L(Bone.FOOT_L, HEEL_R.rest.mirrored()),
    TOE_L(Bone.TOE_L, TOE_R.rest.mirrored());

    /** The same frame measured from the bone it rides on. */
    val local = Frame(rest.at - bone.rest, rest.turn)
}

fun palm(side: Side) = if (side == Side.RIGHT) Socket.PALM_R else Socket.PALM_L
fun heel(side: Side) = if (side == Side.RIGHT) Socket.HEEL_R else Socket.HEEL_L
fun toeTip(side: Side) = if (side == Side.RIGHT) Socket.TOE_R else Socket.TOE_L
