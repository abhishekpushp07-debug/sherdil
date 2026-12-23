package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.min
import kotlin.math.hypot
import kotlin.math.max

val EYE = Vec3(0.031, 1.610, -0.0698)
const val EYE_RADIUS = 0.0122

private val NECK = Limb(
    MODEL,
    Section(1.400, 0.064, 0.061, z = 0.022), Section(1.450, 0.059, 0.060, z = 0.018), Section(1.500, 0.056, 0.058, z = 0.012), Section(1.570, 0.054, 0.056, z = 0.010),
)

/** The mass of the head without features, which is also what lies under a gaiter. */
private fun bones(q: Vec3): Double {
    var d = ellipsoid(q, Vec3(0.0, 1.637, 0.006), Vec3(0.0745, 0.0935, 0.0965))
    d = join(d, ellipsoid(q, Vec3(0.0, 1.576, -0.034), Vec3(0.055, 0.066, 0.058)), 0.030)
    d = join(d, NECK.at(q), 0.022)
    d = join(d, cone(q, Vec3(0.043, 1.549, 0.000), Vec3(0.012, 1.519, -0.073), 0.013, 0.014), 0.024)
    return join(d, ellipsoid(q, Vec3(0.0, 1.516, -0.081), Vec3(0.018, 0.012, 0.013)), 0.016)
}

/** The line between the lips. Its ends rise a little, or he scowls. */
private fun parting(x: Double) = 1.5434 + 2.6 * x * x

val HEAD = Field { p ->
    val q = p.onRight()
    var d = bones(q)
    d = join(d, ellipsoid(q, Vec3(0.046, 1.587, -0.053), Vec3(0.015, 0.010, 0.020)), 0.024)
    d = join(d, cone(q, Vec3(0.042, 1.590, -0.018), Vec3(0.036, 1.556, -0.020), 0.020, 0.017), 0.022)
    d = join(d, cone(q, Vec3(0.009, 1.627, -0.0865), Vec3(0.045, 1.627, -0.070), 0.0070, 0.0055), 0.012)
    d = carve(d, ellipsoid(q, Vec3(0.031, 1.609, -0.0935), Vec3(0.0185, 0.0115, 0.0150)), 0.010)
    // Nose, its wings, and the lip that rises to meet it.
    d = join(d, cone(q, Vec3(0.0, 1.619, -0.088), Vec3(0.0, 1.578, -0.1060), 0.0060, 0.0088), 0.012)
    d = join(d, ellipsoid(q, Vec3(0.0105, 1.5735, -0.0975), Vec3(0.0062, 0.0062, 0.0090)), 0.007)
    d = join(d, cone(q, Vec3(0.0, 1.568, -0.0905), Vec3(0.0, 1.553, -0.0885), 0.0075, 0.0060), 0.018)
    d = join(d, cone(q, Vec3(0.003, 1.5478, -0.0905), Vec3(0.021, 1.5466, -0.0790), 0.0050, 0.0026), 0.012)
    d = join(d, cone(q, Vec3(0.000, 1.5385, -0.0893), Vec3(0.017, 1.5432, -0.0790), 0.0060, 0.0026), 0.012)
    d += 0.0020 * bell(q.y - parting(q.x), 0.0022) * smooth(0.026, 0.018, q.x) * smooth(-0.07, -0.08, q.z)
    // The ear leans back: a rim round a hollow.
    val ear = Vec3(q.x - 0.0725 - 0.25 * smooth(-0.004, 0.022, q.z) * (q.z + 0.004), q.y - 1.598 - 0.25 * (q.z - 0.010), q.z - 0.010)
    d = join(d, ellipsoid(ear, Vec3.ZERO, Vec3(0.0065, 0.0270, 0.0150)), 0.005)
    d = carve(d, ellipsoid(ear, Vec3(0.0085, 0.003, -0.001), Vec3(0.0060, 0.0190, 0.0092)), 0.003)
    // The lids are a thin shell over the ball with an almond cut from it.
    val open = ellipsoid(q, Vec3(EYE.x, EYE.y - 0.0010, EYE.z - 0.014), Vec3(0.0142, 0.0043, 0.0200))
    // Under the hair the skin draws back, or it would show through once the surface is thinned.
    d += 0.004 * smooth(0.006, 0.020, aboveHairline(p)) * smooth(0.004, 0.0, bones(q))
    join(d, carve((q - EYE).length - 0.0140, open, 0.0015), 0.003)
}

private val EYES = Field { p -> (p.onRight() - EYE).length - EYE_RADIUS }

/** How far a place lies above the edge of the hair, which drops from the brow behind the ear to the nape. */
private fun aboveHairline(p: Vec3): Double {
    val q = p.onRight()
    val temple = 0.012 * bell(q.x - 0.055, 0.014) * smooth(-0.03, -0.05, q.z)
    return q.y - 1.664 - temple + 0.100 * smooth(-0.050, 0.020, q.z) + 0.050 * smooth(0.03, 0.085, q.z) + 0.003 * hills(p * 110.0)
}

/** Cropped hair thins out toward its edge. */
val HAIR = Field { p ->
    val q = p.onRight()
    ellipsoid(q, Vec3(0.0, 1.637, 0.006), Vec3(0.0745, 0.0935, 0.0965)).let { join(it, NECK.at(q), 0.022) } -
        mix(-0.004, 0.0042, smooth(-0.002, 0.020, aboveHairline(p))) - 0.0008 * hills(p * 160.0)
}

private val SCRUNCH = Creases(31, 9, -1.525..-1.462, 0.0, 3.1, -0.012..0.012, 0.005..0.008, 0.002..0.004, 0.8..1.8)
private val WRAP = Limb(
    MODEL,
    Section(1.456, 0.093, 0.094, z = 0.012), Section(1.472, 0.088, 0.091, z = 0.011), Section(1.495, 0.076, 0.082, z = 0.007),
    Section(1.520, 0.070, 0.076, z = 0.004), Section(1.545, 0.058, 0.062, z = 0.006),
)

/** A knitted tube drawn up over the nose and pulled down outside the collar. */
val GAITER_FIELD = Field { p ->
    val q = p.onRight()
    var d = join(bones(q), cone(q, Vec3(0.0, 1.598, -0.090), Vec3(0.0, 1.577, -0.1015), 0.007, 0.010), 0.024)
    d = join(d, cone(q, Vec3(0.044, 1.588, -0.045), Vec3(0.030, 1.556, -0.050), 0.018, 0.018), 0.026) - 0.0045
    // Lips and chin fill it out without printing through.
    d = min(join(d, ellipsoid(q, Vec3(0.0, 1.545, -0.071), Vec3(0.032, 0.034, 0.028)), 0.020), HEAD.at(p) - 0.0055)
    d = join(d, WRAP.at(q), 0.020)
    // Over the collar it takes the shape of the jacket and lies on it.
    d = min(d, overlap(JACKET.at(p) - 0.0075, hypot(q.x, q.z - 0.014) - 0.106, 0.010))
    if (d > 0.02) return@Field d
    d -= SCRUNCH.at(-p.y, around(p)) + 0.0008 * hills(p * 40.0)
    val top = 1.5915 - 0.022 * smooth(-0.085, -0.02, q.z) - 0.020 * smooth(0.0, 0.08, q.z)
    // The hem at the top is rolled.
    d -= 0.0015 * bell(q.y - top + 0.004, 0.004)
    overlap(overlap(d, q.y - top, 0.003), 1.452 - q.y, 0.006)
}

private fun skinColour(p: Vec3, normal: Vec3): Vec3 {
    val q = p.onRight()
    val ruddy = bell((q - Vec3(0.042, 1.578, -0.07)).length, 0.028) + bell((q - Vec3(0.0, 1.578, -0.11)).length, 0.018)
    var c = mix(colour(0x8f6a50), colour(0x92583f), 0.5 * ruddy.coerceAtMost(1.0))
    c = mix(c, colour(0x7d4b3a), 0.55 * bell(q.y - parting(q.x), 0.0060) * smooth(0.025, 0.016, q.x) * smooth(-0.07, -0.08, q.z))
    c *= 1 - 0.55 * bell(q.y - parting(q.x), 0.0015) * smooth(0.024, 0.018, q.x) * smooth(-0.07, -0.08, q.z)
    val stubble = 0.30 * smooth(1.570, 1.550, q.y) * smooth(1.48, 1.51, q.y) * smooth(0.0, -0.03, q.z) * smooth(0.0, 0.012, (q - Vec3(0.0, 1.5435, -0.095)).length - 0.012)
    val cropped = 0.9 * smooth(-0.008, 0.006, aboveHairline(p) + 0.004 * hills(p * 300.0)) * smooth(0.004, 0.0, bones(q))
    return mix(c, colour(0x1f1a16), max(stubble, cropped)) * (1 + 0.05 * hills(p * 120.0))
}

/** The eyebrow is hair of its own: thick by the nose, highest past the middle of the eye, thin at the temple. */
private val BROW = Field { p ->
    val q = p.onRight()
    val along = ((q.x - 0.010) / 0.040).coerceIn(0.0, 1.0)
    val line = 1.6275 + 0.0070 * bell(along - 0.62, 0.45)
    val off = hypot(q.y - line, max(max(0.010 - q.x, q.x - 0.050), 0.0)) - mix(0.0037, 0.0015, along)
    overlap(HEAD.at(p) - 0.0018, max(off, q.z + 0.045), 0.0015)
}

private fun eyeColour(p: Vec3, normal: Vec3): Vec3 {
    val q = p.onRight() - EYE
    val out = hypot(q.x, q.y)
    return if (q.z > 0) colour(0x9a9088) else mix(mix(colour(0x0a0808), colour(0x38220f), smooth(0.0020, 0.0028, out)), colour(0xa89c90), smooth(0.0054, 0.0066, out))
}

private fun knit(p: Vec3, normal: Vec3) = colour(0x48483b) * (1 + 0.10 * hills(p * 35.0) - 0.25 * bell(p.y - 1.460, 0.004))

val HEAD_PIECES = listOf(
    Piece("head", Surface.SKIN, 0.0028, 1700, Vec3(-0.10, 1.38, -0.13), Vec3(0.10, 1.75, 0.12), Follows.NECK, ::skinColour, field = HEAD),
    Piece("hair", Surface.CANVAS, 0.0045, 800, Vec3(-0.10, 1.38, -0.12), Vec3(0.10, 1.75, 0.13), Follows.NECK, plain(0x1d1916), field = HAIR),
) + pair("brow", Surface.CANVAS, 0.0018, 60, Vec3(0.002, 1.610, -0.110), Vec3(0.060, 1.650, -0.030), Follows.HEAD, plain(0x33291f, 0.25), BROW) + pair("eye", Surface.GLASS, 0.0016, 70, Vec3(0.014, 1.594, -0.086), Vec3(0.048, 1.626, -0.053), Follows.HEAD, ::eyeColour, EYES)

val GAITER_PIECE = Piece("gaiter", Surface.CANVAS, 0.0045, 640, Vec3(-0.13, 1.42, -0.15), Vec3(0.13, 1.62, 0.14), Follows.NECK, ::knit, field = GAITER_FIELD)
