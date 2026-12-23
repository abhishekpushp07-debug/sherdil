package app.sherdil.actors.rig

import kotlin.math.cos
import kotlin.math.sin

private val BARREL_DOWN = turnX(-90.0)

/**
 * Named places on the body, written in model space at rest.
 * A palm frame lies in what the hand holds. Its origin is the middle of the handle, +Y is the axis the fingers wrap around, with the
 * thumb and first finger at the top, and -Z points where a pistol barrel would.
 * So a weapon drawn with its grip at the origin, grip upright and muzzle toward -Z, sits in the right hand when it takes the palm's frame.
 * See [foreEnd] for the hand under a barrel.
 */
enum class Socket(val bone: Bone, val rest: Frame) {
    PALM_R(Bone.HAND_R, Frame(Vec3(0.145, 0.775, 0.008), BARREL_DOWN)),
    PALM_L(Bone.HAND_L, PALM_R.rest.mirrored()),
    /** Where a rifle butt presses. */
    SHOULDER_POCKET(Bone.CHEST, Frame(Vec3(0.125, 1.36, -0.105))),
    EYES(Bone.HEAD, Frame(Vec3(0.0, 1.61, -0.082))),
    HEAD(Bone.HEAD, Frame(Vec3(0.0, 1.64, 0.0))),
    // The back, the slings and the holster are provisional until the packs and guns are fitted in N018.21.
    BACK(Bone.CHEST, Frame(Vec3(0.0, 1.30, 0.15))),
    SLING_R(Bone.CHEST, Frame(Vec3(0.17, 1.25, 0.19), BARREL_DOWN)),
    SLING_L(Bone.CHEST, SLING_R.rest.mirrored()),
    HOLSTER(Bone.THIGH_R, Frame(Vec3(0.20, 0.83, 0.0), BARREL_DOWN)),
    PATCH(Bone.UPPER_ARM_L, Frame(Vec3(-0.240, 1.30, 0.015), turnY(90.0))),
    HEEL_R(Bone.FOOT_R, Frame(Vec3(0.09, 0.0, 0.09))),
    /** The tread really ends 18 mm further on. The walk of N019 has to be tuned again before this moves there (N018.10). */
    TOE_R(Bone.TOE_R, Frame(Vec3(0.095, 0.0, -0.165))),
    HEEL_L(Bone.FOOT_L, HEEL_R.rest.mirrored()),
    TOE_L(Bone.TOE_L, TOE_R.rest.mirrored());

    /** The same frame measured from the bone it rides on. */
    val local = Frame(rest.at - bone.rest, rest.turn)
}

fun palm(side: Side) = if (side == Side.RIGHT) Socket.PALM_R else Socket.PALM_L
fun heel(side: Side) = if (side == Side.RIGHT) Socket.HEEL_R else Socket.HEEL_L
fun toeTip(side: Side) = if (side == Side.RIGHT) Socket.TOE_R else Socket.TOE_L

/**
 * The palm frame of a hand that carries a fore-end, for a [barrel] direction through [at].
 * The fingers wrap across the barrel, first finger toward the muzzle. [under] is how far below the barrel the palm sits: at 0 it presses
 * from the hand's own side, at 90 from straight below. [slant] lays the hand along the barrel. Both in degrees, as a wrist needs them.
 */
fun foreEnd(side: Side, at: Vec3, barrel: Vec3, under: Double = 50.0, slant: Double = 45.0): Frame {
    val ahead = barrel.unit()
    val left = (Vec3.UP cross ahead).unit()
    val low = Math.toRadians(under)
    val press = left * (cos(low) * side.sign) + (ahead cross left) * sin(low)
    // The palm faces -X on the right hand and +X on the left.
    val x = press * -side.sign
    return Frame(at, Quat.ofAxes(x, ahead, x cross ahead) * turnX(slant))
}
