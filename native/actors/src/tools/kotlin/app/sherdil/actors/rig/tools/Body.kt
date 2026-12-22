package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.BIND
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.turnX
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The dressed man without his kit. Every measurement is in the sculpted attitude and includes the cloth. */
val BODY: Mesh by lazy {
    MeshBuilder().apply { for (piece in PIECES) sculpt(piece, ::occlusion) }.build()
}

private val ORIGIN = Frame(Vec3.ZERO)
private val ARM = BOUND[Bone.UPPER_ARM_R]
private val LEG = BOUND[Bone.THIGH_R]
private val UPPER = -Bone.FOREARM_R.offset.y
private val THIGH = -Bone.SHIN_R.offset.y

/** Fields are drawn for the right side and read through a mirror on the left. */
private fun Vec3.onRight() = if (x < 0) mirrored() else this

// Cloth

private fun wrinkles(p: Vec3) =
    0.0032 * hills(Vec3(p.x / 0.075, p.y / 0.10, p.z / 0.075)) + 0.0016 * (1 - 2 * abs(hills(Vec3(p.x / 0.045, p.y / 0.03, p.z / 0.045) + Vec3(7.0, 3.0, 1.0))))

/** Ridges that run round a limb, unevenly, strongest at [along] = 0. */
private fun gathers(p: Vec3, along: Double, lean: Double, reach: Double, pitch: Double, tall: Double) =
    tall * bell(along, reach) * smooth(-0.6, 0.5, hills(p * 11.0 + Vec3(9.0, 4.0, 2.0))) * sin(2 * PI * (along + lean) / pitch + 4.5 * hills(p * 9.0))

private val TRUNK = Limb(
    ORIGIN,
    Section(0.800, 0.203, 0.143, z = 0.004), Section(0.860, 0.203, 0.145, z = 0.008), Section(0.930, 0.192, 0.141, z = 0.011),
    Section(1.000, 0.174, 0.126, z = 0.006), Section(1.060, 0.163, 0.118, z = 0.000), Section(1.140, 0.166, 0.122, z = -0.002),
    Section(1.230, 0.174, 0.133, z = 0.000), Section(1.310, 0.176, 0.135, z = 0.006), Section(1.370, 0.160, 0.122, z = 0.012),
    Section(1.420, 0.122, 0.096, z = 0.018), Section(1.455, 0.078, 0.080, z = 0.016), Section(1.490, 0.070, 0.074, z = 0.010),
    Section(1.518, 0.071, 0.075, z = 0.004),
)
private val SLEEVE = Limb(
    ARM,
    Section(0.022, 0.046, 0.054), Section(-0.030, 0.061, 0.066), Section(-0.090, 0.064, 0.068), Section(-0.190, 0.057, 0.061),
    Section(-UPPER, 0.053, 0.056, z = 0.003), Section(-UPPER - 0.070, 0.055, 0.056), Section(-UPPER - 0.150, 0.047, 0.050),
    Section(-UPPER - 0.200, 0.044, 0.047), Section(-UPPER - 0.216, 0.038, 0.042), Section(-UPPER - 0.246, 0.037, 0.041),
)

private val JACKET = Field { p ->
    val q = p.onRight()
    val arm = ARM.inverse() * q
    val down = -arm.y
    var d = TRUNK.at(q)
    d = join(d, cone(q, Vec3(0.045, 1.440, 0.022), Vec3(0.158, 1.390, 0.016), 0.040, 0.050), 0.050)
    d = join(d, SLEEVE.at(q), 0.030)
    val inside = 0.35 + 0.65 * smooth(0.03, -0.04, arm.z)
    var cloth = wrinkles(p)
    cloth += gathers(p, down - UPPER, 0.4 * arm.x, 0.055, 0.036, 0.0052) * inside
    cloth += gathers(p, down - UPPER - 0.165, -0.3 * arm.x, 0.035, 0.026, 0.0034)
    cloth += gathers(p, p.y - 1.05, 0.25 * p.x, 0.06, 0.045, 0.0036)
    cloth += gathers(p, q.x - 0.15, 0.8 * (p.y - 1.30), 0.035, 0.05, 0.004) * bell(p.y - 1.29, 0.07)
    // The collar, the cuffs and the hem are sewn double and stay flat.
    val sewn = min(min(abs(down - UPPER - 0.231), abs(p.y - 0.815)), abs(p.y - 1.51))
    cloth *= smooth(0.008, 0.03, sewn)
    // The placket stands a little proud down the front.
    d - cloth - 0.0025 * smooth(0.030, 0.024, abs(p.x)) * smooth(0.0, -0.05, p.z)
}

private val HIPS = Limb(
    ORIGIN,
    Section(0.855, 0.120, 0.112, z = 0.008), Section(0.900, 0.168, 0.126, z = 0.012), Section(0.950, 0.166, 0.124, z = 0.012),
    Section(1.020, 0.150, 0.108, z = 0.004), Section(1.080, 0.142, 0.100),
)
private val TROUSER = Limb(
    LEG,
    Section(0.020, 0.074, 0.098, x = -0.004), Section(-0.060, 0.086, 0.104, x = -0.006, z = 0.006), Section(-0.140, 0.087, 0.101, x = -0.003, z = 0.004),
    Section(-0.240, 0.082, 0.091), Section(-0.340, 0.072, 0.080, z = -0.002), Section(-THIGH, 0.069, 0.077, z = -0.002),
    Section(-THIGH - 0.080, 0.069, 0.075, z = 0.010), Section(-THIGH - 0.160, 0.071, 0.077, z = 0.018),
    Section(-THIGH - 0.220, 0.074, 0.080, z = 0.022), Section(-THIGH - 0.255, 0.069, 0.074, z = 0.024), Section(-THIGH - 0.285, 0.052, 0.058, z = 0.025),
)

private val TROUSERS = Field { p ->
    val q = p.onRight()
    val leg = LEG.inverse() * q
    val down = -leg.y
    val d = join(HIPS.at(q), TROUSER.at(q), 0.03)
    val behind = 0.4 + 0.6 * smooth(-0.03, 0.04, leg.z)
    var cloth = 1.2 * wrinkles(p + Vec3(3.0, 0.0, 0.0))
    cloth += gathers(p, down - THIGH, 0.45 * leg.x, 0.075, 0.046, 0.0062) * behind
    cloth += gathers(p, down - THIGH - 0.215, 0.35 * leg.x, 0.050, 0.034, 0.0060)
    cloth += gathers(p, down - 0.03, 0.9 * leg.x, 0.055, 0.050, 0.0045) * smooth(0.02, -0.05, leg.z)
    d - cloth
}

// Boots are drawn round a foot that stands flat at its place at rest.

private val FLAT_FOOT = Frame(Bone.FOOT_R.rest) * BOUND[Bone.FOOT_R].inverse()
private val LAST = Limb(
    Frame(Vec3(0.090, 0.030, 0.0), turnX(-90.0)),
    Section(-0.096, 0.026, 0.050), Section(-0.072, 0.036, 0.076), Section(-0.020, 0.037, 0.098), Section(0.030, 0.039, 0.076),
    Section(0.080, 0.047, 0.055, x = 0.002), Section(0.115, 0.051, 0.046, x = 0.003), Section(0.148, 0.047, 0.041, x = 0.001),
    Section(0.174, 0.036, 0.034, x = -0.002), Section(0.190, 0.022, 0.023, x = -0.004),
)
private val SHAFT = Limb(
    ORIGIN,
    Section(0.050, 0.040, 0.050, 0.090, 0.028), Section(0.100, 0.039, 0.052, 0.090, 0.030), Section(0.160, 0.043, 0.053, 0.090, 0.030),
    Section(0.215, 0.049, 0.057, 0.090, 0.026), Section(0.255, 0.052, 0.060, 0.090, 0.022),
)

private val UPPERS = Field { p ->
    val q = FLAT_FOOT * p.onRight()
    var d = join(LAST.at(q), SHAFT.at(q), 0.022)
    // Laces cross a tongue that runs up the instep.
    val front = smooth(0.026, 0.016, abs(q.x - 0.090)) * smooth(0.0, -0.02, q.z) * smooth(0.070, 0.085, q.y)
    d -= front * (0.0012 + 0.0022 * max(0.0, sin(2 * PI * (q.y - 0.6 * q.z) / 0.024)))
    d -= 0.0016 * smooth(-0.128, -0.133, q.z)
    d -= 0.0018 * hills(p * 40.0) * smooth(0.05, 0.10, q.y)
    overlap(d, 0.020 - q.y, 0.006)
}

private val SOLES = Field { p ->
    val q = FLAT_FOOT * p.onRight()
    val outline = LAST.at(Vec3(q.x, 0.034, q.z)) - 0.006
    val slab = overlap(outline, abs(q.y - 0.017) - 0.017, 0.005)
    val arch = max(abs(q.z + 0.012) - 0.030, q.y - 0.010)
    carve(slab, arch, 0.005)
}

// Gloves

private val PALM = Limb(
    BOUND[Bone.HAND_R],
    Section(0.055, 0.031, 0.034), Section(0.010, 0.027, 0.031), Section(-0.020, 0.021, 0.036, z = -0.002), Section(-0.055, 0.0165, 0.043, z = -0.004),
    Section(-0.080, 0.0150, 0.043, z = -0.003), Section(-0.098, 0.0110, 0.038, z = -0.001),
)
private val THICKNESS = mapOf(Digit.THUMB to 0.0128, Digit.INDEX to 0.0106, Digit.MIDDLE to 0.0109, Digit.RING to 0.0105, Digit.LITTLE to 0.0094)

private val GLOVES = Field { p ->
    val q = p.onRight()
    var fingers = 1.0
    for (digit in Digit.entries) {
        val thick = THICKNESS.getValue(digit)
        val (a, b, c) = KNUCKLES.getValue(digit)
        val tip = fingertip(Side.RIGHT, digit)
        val first = cone(q, a, b, if (digit == Digit.THUMB) 0.0165 else thick * 1.04, thick)
        fingers = min(fingers, join(join(first, cone(q, b, c, thick, thick * 0.94), 0.003), cone(q, c, tip, thick * 0.94, thick * 0.84), 0.003))
    }
    var d = join(PALM.at(q), fingers, 0.012)
    d = join(d, cone(q, KNUCKLES.getValue(Digit.THUMB)[0], KNUCKLES.getValue(Digit.INDEX)[0] + Vec3(0.0, 0.02, 0.0), 0.012, 0.008), 0.012)
    d - 0.0007 * hills(p * 70.0)
}
private val KNUCKLES = Digit.entries.associateWith { digit -> (1..3).map { BOUND[knuckle(Side.RIGHT, digit, it)].at } }

// Head

private val EYE = Vec3(0.031, 1.610, -0.0698)
private val NECK = Limb(
    ORIGIN,
    Section(1.400, 0.066, 0.062, z = 0.022), Section(1.450, 0.060, 0.060, z = 0.018), Section(1.500, 0.057, 0.058, z = 0.012), Section(1.570, 0.055, 0.056, z = 0.010),
)

private val HEAD = Field { p ->
    val q = p.onRight()
    var d = ellipsoid(q, Vec3(0.0, 1.637, 0.006), Vec3(0.0745, 0.0935, 0.0965))
    d = join(d, ellipsoid(q, Vec3(0.0, 1.576, -0.034), Vec3(0.058, 0.066, 0.058)), 0.030)
    d = join(d, NECK.at(q), 0.022)
    d = join(d, cone(q, Vec3(0.049, 1.546, 0.000), Vec3(0.013, 1.519, -0.074), 0.013, 0.014), 0.022)
    d = join(d, ellipsoid(q, Vec3(0.047, 1.586, -0.053), Vec3(0.015, 0.010, 0.020)), 0.024)
    d = join(d, cone(q, Vec3(0.043, 1.590, -0.015), Vec3(0.041, 1.552, -0.012), 0.021, 0.018), 0.020)
    d = join(d, cone(q, Vec3(0.009, 1.627, -0.0865), Vec3(0.045, 1.627, -0.070), 0.0070, 0.0055), 0.012)
    d = carve(d, ellipsoid(q, Vec3(0.031, 1.609, -0.0935), Vec3(0.0185, 0.0115, 0.0150)), 0.010)
    d = join(d, cone(q, Vec3(0.0, 1.619, -0.088), Vec3(0.0, 1.577, -0.1075), 0.0060, 0.0090), 0.012)
    d = join(d, ellipsoid(q, Vec3(0.0110, 1.5715, -0.0985), Vec3(0.0062, 0.0062, 0.0090)), 0.006)
    d = carve(d, ellipsoid(q, Vec3(0.0065, 1.5665, -0.1050), Vec3(0.0030, 0.0030, 0.0050)), 0.003)
    d = join(d, ellipsoid(q, Vec3(0.0, 1.516, -0.081), Vec3(0.019, 0.012, 0.013)), 0.014)
    d = join(d, cone(q, Vec3(0.004, 1.5485, -0.0935), Vec3(0.022, 1.5455, -0.0800), 0.0046, 0.0025), 0.007)
    d = join(d, cone(q, Vec3(0.000, 1.5400, -0.0920), Vec3(0.019, 1.5435, -0.0800), 0.0050, 0.0025), 0.006)
    d = carve(d, cone(q, Vec3(0.0, 1.5445, -0.0995), Vec3(0.024, 1.5445, -0.0835), 0.0010, 0.0008), 0.004)
    d = join(d, ellipsoid(q, Vec3(0.0765, 1.597, 0.012), Vec3(0.0065, 0.0300, 0.0175)), 0.006)
    d = carve(d, ellipsoid(q, Vec3(0.0850, 1.601, 0.008), Vec3(0.0050, 0.0170, 0.0090)), 0.004)
    // The lids are a thin shell over the ball with an almond cut from it.
    val open = ellipsoid(q, Vec3(EYE.x, EYE.y - 0.0008, EYE.z - 0.014), Vec3(0.0142, 0.0046, 0.0200))
    join(d, carve((q - EYE).length - 0.0140, open, 0.0015), 0.003)
}

private val EYES = Field { p -> (p.onRight() - EYE).length - 0.0122 }

// Colour

/** A screen colour as the renderer and the phone want it. */
fun colour(hex: Int): Vec3 {
    fun channel(shift: Int) = ((hex shr shift and 255) / 255.0).let { if (it < 0.04045) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
    return Vec3(channel(16), channel(8), channel(0))
}

private val OLIVE = colour(0x6d6b4c)
private val EARTH = colour(0x7a6a4e)
private val MOSS = colour(0x4d5138)
private val BARK = colour(0x4a4030)

/** Soft blotches of olive and earth, faded by wear. */
private fun camouflage(p: Vec3): Vec3 {
    val big = hills(p * 9.0 + Vec3(5.0, 1.0, 2.0)) + 0.5 * hills(p * 21.0)
    val small = hills(p * 13.0 + Vec3(1.0, 8.0, 4.0)) + 0.5 * hills(p * 30.0)
    var c = mix(OLIVE, EARTH, smooth(-0.1, 0.15, big))
    c = mix(c, MOSS, smooth(0.28, 0.42, small))
    c = mix(c, BARK, smooth(0.42, 0.52, -small))
    return c * (1 + 0.10 * hills(p * 60.0))
}

private fun trouserColour(p: Vec3, normal: Vec3): Vec3 {
    val mud = smooth(0.45, 0.15, p.y + 0.10 * hills(p * 17.0)) * 0.55
    return mix(camouflage(p + Vec3(2.0, 0.0, 0.0)), colour(0x6e5f4a), mud)
}

private fun headColour(p: Vec3, normal: Vec3): Vec3 {
    val q = p.onRight()
    val ruddy = bell((q - Vec3(0.045, 1.575, -0.07)).length, 0.03) + bell((q - Vec3(0.0, 1.575, -0.11)).length, 0.02)
    var c = mix(colour(0x9c7154), colour(0x9a5c42), 0.45 * ruddy.coerceAtMost(1.0))
    val lips = bell(q.y - 1.5445, 0.007) * smooth(0.026, 0.018, q.x) * smooth(-0.075, -0.085, q.z)
    c = mix(c, colour(0x8a4f3c), 0.7 * lips)
    val hairline = 1.655 + 0.012 * hills(p * 60.0) - 0.105 * smooth(-0.055, 0.02, q.z) - 0.05 * smooth(0.03, 0.09, q.z)
    val hair = smooth(-0.004, 0.004, q.y - hairline) * smooth(0.081, 0.078, q.x)
    val brow = bell(q.y - 1.6305 - 0.05 * (q.x - 0.03) * 0.5, 0.0042) * smooth(0.008, 0.013, q.x) * smooth(0.053, 0.045, q.x) * smooth(-0.05, -0.065, q.z)
    val stubble = 0.35 * smooth(1.572, 1.55, q.y) * smooth(1.47, 1.51, q.y) * smooth(0.01, -0.02, q.z)
    return mix(c, colour(0x1c1713), max(max(hair, 0.9 * brow), stubble))
}

private fun eyeColour(p: Vec3, normal: Vec3): Vec3 {
    val q = p.onRight() - EYE
    val out = Vec3(q.x, q.y, 0.0).length
    return if (q.z > 0) colour(0xb0a498) else mix(mix(colour(0x0a0808), colour(0x3d2415), smooth(0.0020, 0.0028, out)), colour(0xb8aca0), smooth(0.0054, 0.0064, out))
}

private fun plain(hex: Int, uneven: Double = 0.12): (Vec3, Vec3) -> Vec3 = colour(hex).let { c -> { p, _ -> c * (1 + uneven * hills(p * 30.0)) } }

private fun pair(name: String, surface: Surface, cell: Double, low: Vec3, high: Vec3, follows: Follows, colour: (Vec3, Vec3) -> Vec3, field: Field) = listOf(
    Piece("$name right", surface, cell, low, high, follows, colour, field),
    Piece("$name left", surface, cell, Vec3(-high.x, low.y, low.z), Vec3(-low.x, high.y, high.z), follows, colour, field),
)

private val PIECES: List<Piece> = listOf(
    Piece("jacket", Surface.CANVAS, 0.010, Vec3(-0.64, 0.77, -0.19), Vec3(0.64, 1.55, 0.20), Follows.ARMS, { p, _ -> camouflage(p) }, JACKET),
    Piece("trousers", Surface.CANVAS, 0.010, Vec3(-0.30, 0.19, -0.16), Vec3(0.30, 1.11, 0.18), Follows.LEGS, ::trouserColour, TROUSERS),
    Piece("head", Surface.SKIN, 0.0028, Vec3(-0.10, 1.38, -0.13), Vec3(0.10, 1.75, 0.12), Follows.TRUNK, ::headColour, HEAD),
) + pair("boot", Surface.GLOVE, 0.006, Vec3(0.10, 0.0, -0.22), Vec3(0.27, 0.29, 0.12), Follows.LEGS, plain(0x4a3b2b), UPPERS) +
    pair("sole", Surface.RUBBER, 0.005, Vec3(0.10, -0.02, -0.22), Vec3(0.27, 0.06, 0.12), Follows.LEGS, plain(0x23211e), SOLES) +
    pair("glove", Surface.GLOVE, 0.004, Vec3(0.47, 0.80, -0.11), Vec3(0.75, 1.10, 0.11), Follows.HANDS, plain(0x3f3a2f), GLOVES) +
    pair("eye", Surface.GLASS, 0.0016, Vec3(0.014, 1.594, -0.086), Vec3(0.048, 1.626, -0.053), Follows.TRUNK, ::eyeColour, EYES)

/** How open a place is to the sky around it, from the cloth close by. */
private fun occlusion(p: Vec3, normal: Vec3): Double {
    var closed = 0.0
    var share = 0.5
    for (step in listOf(0.008, 0.02, 0.05)) {
        val at = p + normal * step
        val room = PIECES.minOf { if (it.holds(at, step)) it.field.at(at) else step }
        closed += share * (1 - (room / step).coerceIn(0.0, 1.0))
        share *= 0.6
    }
    return 1 - 0.75 * closed.coerceAtMost(1.0)
}

private fun Piece.holds(p: Vec3, margin: Double) =
    p.x > low.x - margin && p.y > low.y - margin && p.z > low.z - margin && p.x < high.x + margin && p.y < high.y + margin && p.z < high.z + margin
