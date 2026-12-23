package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.abs
import kotlin.math.min

private val HAND = BOUND[Bone.HAND_R]
private val PALM = Limb(
    HAND,
    Section(0.070, 0.032, 0.035), Section(0.015, 0.029, 0.033), Section(-0.018, 0.022, 0.037, z = -0.002), Section(-0.050, 0.0180, 0.0445, z = -0.003),
    Section(-0.078, 0.0165, 0.0455, z = -0.002), Section(-0.100, 0.0125, 0.0400, z = 0.000),
    square = 2.3,
)
/** Half the thickness of each gloved finger. */
val THICKNESS = mapOf(Digit.THUMB to 0.0130, Digit.INDEX to 0.0112, Digit.MIDDLE to 0.0114, Digit.RING to 0.0110, Digit.LITTLE to 0.0099)
private val JOINTS_OF = Digit.entries.associateWith { digit -> (1..3).map { BOUND[knuckle(Side.RIGHT, digit, it)].at } }

private val GLOVES = Field { p ->
    val q = p.onRight()
    val hand = HAND.inverse() * q
    var fingers = 1.0
    for (digit in Digit.entries) {
        val thick = THICKNESS.getValue(digit)
        val (a, b, c) = JOINTS_OF.getValue(digit)
        val root = cone(q, a, b, if (digit == Digit.THUMB) 0.0170 else thick, thick)
        val finger = join(join(root, cone(q, b, c, thick, thick * 0.95), 0.003), cone(q, c, fingertip(Side.RIGHT, digit), thick * 0.95, thick * 0.86), 0.003)
        fingers = min(fingers, finger)
    }
    var d = join(PALM.at(q), fingers, 0.010)
    val thumb = JOINTS_OF.getValue(Digit.THUMB)
    // The ball of the thumb, and the web that ties it to the first finger.
    d = join(d, cone(q, HAND * Vec3(-0.008, -0.020, -0.012), thumb[1], 0.017, 0.013), 0.012)
    d = join(d, cone(q, thumb[0], JOINTS_OF.getValue(Digit.INDEX)[0] + Vec3(-0.012, 0.018, 0.0), 0.012, 0.009), 0.014)
    // A pad over the knuckles and a strap round the wrist.
    val back = smooth(0.0, 0.008, hand.x)
    d -= sewn(panel(hand.z + 0.001, hand.y + 0.079, 0.038, 0.014, 0.008), 0.0026) * back
    d -= 0.0022 * smooth(0.002, 0.0, abs(hand.y + 0.004) - 0.011)
    d - 0.0006 * hills(p * 75.0) - 0.0012 * hills(p * 38.0) * smooth(-0.03, -0.05, hand.y)
}

private fun gloveColour(p: Vec3, normal: Vec3): Vec3 {
    val hand = HAND.inverse() * p.onRight()
    val leather = smooth(0.0, -0.006, hand.x)
    val strap = smooth(0.002, 0.0, abs(hand.y + 0.004) - 0.011)
    val base = mix(colour(0x46443a), colour(0x39332a), maxOf(leather, 0.8 * strap))
    return base * (1 + 0.12 * hills(p * 45.0))
}

val GLOVE_PIECES = pair("glove", Surface.GLOVE, 0.0038, 850, Vec3(0.44, 0.78, -0.12), Vec3(0.75, 1.12, 0.12), Follows.HANDS, ::gloveColour, GLOVES)
