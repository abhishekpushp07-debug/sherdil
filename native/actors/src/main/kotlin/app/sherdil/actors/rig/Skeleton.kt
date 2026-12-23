package app.sherdil.actors.rig

enum class Side(val sign: Double) { RIGHT(1.0), LEFT(-1.0) }
enum class Digit { THUMB, INDEX, MIDDLE, RING, LITTLE }

/**
 * The joints of a man 1.70 m tall in boots with a 30 mm sole, standing straight with his arms hanging and his palms to his thighs.
 * [rest] is the joint in model space. At rest every bone's own axes are parallel to the model's, so a pose reads like anatomy.
 * Lengths follow the segment ratios of Drillis and Contini, with the shoulder at the centre of its joint, 35 mm under the bony point,
 * and the upper arm shortened by as much.
 */
enum class Bone(val parent: Bone?, val rest: Vec3) {
    PELVIS(null, 0.0, 0.97, 0.0),
    WAIST(PELVIS, 0.0, 1.06, 0.01),
    SPINE(WAIST, 0.0, 1.17, 0.02),
    CHEST(SPINE, 0.0, 1.29, 0.025),
    NECK(CHEST, 0.0, 1.465, 0.02),
    HEAD(NECK, 0.0, 1.555, 0.005),

    CLAVICLE_R(CHEST, 0.02, 1.415, -0.03),
    UPPER_ARM_R(CLAVICLE_R, 0.177, 1.39, 0.015),
    FOREARM_R(UPPER_ARM_R, 0.177, 1.105, 0.015),
    HAND_R(FOREARM_R, 0.177, 0.855, 0.015),
    THUMB_1_R(HAND_R, 0.168, 0.829, -0.013),
    THUMB_2_R(THUMB_1_R, 0.155, 0.795, -0.041),
    THUMB_3_R(THUMB_2_R, 0.147, 0.768, -0.056),
    INDEX_1_R(HAND_R, 0.177, 0.764, -0.018),
    INDEX_2_R(INDEX_1_R, 0.177, 0.722, -0.021),
    INDEX_3_R(INDEX_2_R, 0.177, 0.697, -0.022),
    MIDDLE_1_R(HAND_R, 0.179, 0.761, 0.004),
    MIDDLE_2_R(MIDDLE_1_R, 0.179, 0.716, 0.004),
    MIDDLE_3_R(MIDDLE_2_R, 0.179, 0.688, 0.004),
    RING_1_R(HAND_R, 0.178, 0.766, 0.025),
    RING_2_R(RING_1_R, 0.178, 0.725, 0.027),
    RING_3_R(RING_2_R, 0.178, 0.699, 0.028),
    LITTLE_1_R(HAND_R, 0.175, 0.775, 0.044),
    LITTLE_2_R(LITTLE_1_R, 0.175, 0.743, 0.048),
    LITTLE_3_R(LITTLE_2_R, 0.175, 0.724, 0.050),
    THIGH_R(PELVIS, 0.09, 0.93, 0.0),
    SHIN_R(THIGH_R, 0.09, 0.515, 0.0),
    FOOT_R(SHIN_R, 0.09, 0.10, 0.03),
    TOE_R(FOOT_R, 0.095, 0.04, -0.105),

    CLAVICLE_L(CHEST, CLAVICLE_R),
    UPPER_ARM_L(CLAVICLE_L, UPPER_ARM_R),
    FOREARM_L(UPPER_ARM_L, FOREARM_R),
    HAND_L(FOREARM_L, HAND_R),
    THUMB_1_L(HAND_L, THUMB_1_R),
    THUMB_2_L(THUMB_1_L, THUMB_2_R),
    THUMB_3_L(THUMB_2_L, THUMB_3_R),
    INDEX_1_L(HAND_L, INDEX_1_R),
    INDEX_2_L(INDEX_1_L, INDEX_2_R),
    INDEX_3_L(INDEX_2_L, INDEX_3_R),
    MIDDLE_1_L(HAND_L, MIDDLE_1_R),
    MIDDLE_2_L(MIDDLE_1_L, MIDDLE_2_R),
    MIDDLE_3_L(MIDDLE_2_L, MIDDLE_3_R),
    RING_1_L(HAND_L, RING_1_R),
    RING_2_L(RING_1_L, RING_2_R),
    RING_3_L(RING_2_L, RING_3_R),
    LITTLE_1_L(HAND_L, LITTLE_1_R),
    LITTLE_2_L(LITTLE_1_L, LITTLE_2_R),
    LITTLE_3_L(LITTLE_2_L, LITTLE_3_R),
    THIGH_L(PELVIS, THIGH_R),
    SHIN_L(THIGH_L, SHIN_R),
    FOOT_L(SHIN_L, FOOT_R),
    TOE_L(FOOT_L, TOE_R);

    constructor(parent: Bone?, x: Double, y: Double, z: Double) : this(parent, Vec3(x, y, z))
    constructor(parent: Bone, right: Bone) : this(parent, right.rest.mirrored())

    /** The joint measured from its parent's joint. */
    val offset = rest - (parent?.rest ?: Vec3.ZERO)

    /** Null for the bones on the middle line. */
    val side = when {
        name.endsWith("_R") -> Side.RIGHT
        name.endsWith("_L") -> Side.LEFT
        else -> null
    }

    val digit = Digit.entries.firstOrNull { name.startsWith(it.name) }

    /** The same bone on the other side of the body. */
    val twin get() = TWINS[ordinal]

    companion object {
        private val TWINS = entries.map { bone ->
            when (bone.side) {
                Side.RIGHT -> valueOf(bone.name.dropLast(1) + "L")
                Side.LEFT -> valueOf(bone.name.dropLast(1) + "R")
                null -> bone
            }
        }
    }
}

private fun Bone.on(side: Side) = if (side == Side.RIGHT) this else twin

fun clavicle(side: Side) = Bone.CLAVICLE_R.on(side)
fun upperArm(side: Side) = Bone.UPPER_ARM_R.on(side)
fun forearm(side: Side) = Bone.FOREARM_R.on(side)
fun hand(side: Side) = Bone.HAND_R.on(side)
fun thigh(side: Side) = Bone.THIGH_R.on(side)
fun shin(side: Side) = Bone.SHIN_R.on(side)
fun foot(side: Side) = Bone.FOOT_R.on(side)
fun toe(side: Side) = Bone.TOE_R.on(side)

/** Knuckle 1 joins the hand and 3 carries the fingertip. */
fun knuckle(side: Side, digit: Digit, number: Int) = Bone.entries[Bone.THUMB_1_R.ordinal + digit.ordinal * 3 + number - 1].on(side)
