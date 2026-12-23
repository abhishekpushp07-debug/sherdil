package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val LEG = BOUND[Bone.THIGH_R]
private val KNEE = -Bone.SHIN_R.offset.y

private val HIPS = Limb(
    MODEL,
    Section(0.850, 0.105, 0.100, z = 0.018), Section(0.890, 0.165, 0.123, z = 0.016), Section(0.945, 0.171, 0.125, z = 0.012),
    Section(1.010, 0.156, 0.112, z = 0.005), Section(1.080, 0.146, 0.104),
)
private val LEGS = Limb(
    LEG,
    Section(0.020, 0.071, 0.100, x = -0.004, z = 0.004), Section(-0.060, 0.092, 0.107, x = 0.000, z = 0.008), Section(-0.140, 0.104, 0.108, x = 0.005, z = 0.003),
    Section(-0.240, 0.092, 0.099, x = 0.003, z = -0.003), Section(-0.340, 0.077, 0.083, z = -0.003), Section(-KNEE, 0.069, 0.077, z = -0.002),
    Section(-KNEE - 0.055, 0.068, 0.073, z = 0.006), Section(-KNEE - 0.125, 0.0775, 0.079, z = 0.020), Section(-KNEE - 0.200, 0.071, 0.074, z = 0.024),
    Section(-KNEE - 0.265, 0.070, 0.076, z = 0.026), Section(-KNEE - 0.300, 0.066, 0.072, z = 0.027), Section(-KNEE - 0.322, 0.052, 0.058, z = 0.028),
)

/** Work trousers fall straight over the boots. */
private val STRAIGHT = Limb(
    LEG,
    Section(0.020, 0.071, 0.100, x = -0.004, z = 0.004), Section(-0.060, 0.092, 0.107, x = 0.000, z = 0.008), Section(-0.140, 0.104, 0.108, x = 0.005, z = 0.003),
    Section(-0.240, 0.094, 0.100, x = 0.003, z = -0.003), Section(-0.340, 0.082, 0.087, z = -0.003), Section(-KNEE, 0.076, 0.082, z = -0.002),
    Section(-KNEE - 0.055, 0.075, 0.080, z = 0.006), Section(-KNEE - 0.150, 0.076, 0.081, z = 0.018), Section(-KNEE - 0.260, 0.074, 0.082, z = 0.021),
    Section(-KNEE - 0.360, 0.071, 0.087, z = 0.016), Section(-KNEE - 0.440, 0.071, 0.095, z = 0.008), Section(-KNEE - 0.480, 0.071, 0.096, z = 0.007),
)

private val KNEES = listOf(11, 12).map { Creases(it, 9, KNEE - 0.09..KNEE + 0.09, PI, 0.8, -0.04..0.04, 0.009..0.015, 0.003..0.0070) }
private val SHINS = listOf(13, 14).map { Creases(it, 7, KNEE - 0.05..KNEE + 0.18, 0.0, 1.6, -0.075..0.075, 0.009..0.015, 0.002..0.0045, 0.5..1.0) }
private val BLOUSE = listOf(15, 16).map { Creases(it, 11, KNEE + 0.20..KNEE + 0.31, 0.0, 3.1, -0.045..0.045, 0.008..0.013, 0.003..0.0065, 0.5..1.2) }
private val BREAK = listOf(21, 22).map { Creases(it, 6, KNEE + 0.29..KNEE + 0.43, 0.0, 2.2, -0.040..0.040, 0.010..0.016, 0.003..0.0070, 0.6..1.4) }
private val GROIN = listOf(17, 18).map { Creases(it, 6, -0.02..0.12, -0.5, 0.7, 0.03..0.09, 0.010..0.016, 0.003..0.0055, 0.6..1.1) }
private val SEAT = listOf(19, 20).map { Creases(it, 7, 0.06..0.30, PI - 0.3, 0.6, -0.10..-0.03, 0.012..0.020, 0.0025..0.005, 0.5..1.0) }

private const val POCKET = 0.27

val TROUSERS = trousers(field = true)

/** The same cut for work: no pockets on the thighs, no patches on the knees, and the legs hang over the boots. */
val WORK_TROUSERS = trousers(field = false)

private fun trousers(field: Boolean) = Field { p ->
    val q = p.onRight()
    val leg = LEG.inverse() * q
    val down = -leg.y
    // Under the jacket they end in a flat lid: what nobody sees is not sewn.
    var d = overlap(join(HIPS.at(q), (if (field) LEGS else STRAIGHT).at(q), 0.035), p.y - 0.935, 0.004)
    // The hem ends above the heel, and higher over the instep.
    if (!field) d = overlap(d, 0.052 + 0.10 * (0.06 - q.z).coerceAtLeast(0.0) - q.y, 0.004)
    if (abs(d) > 0.03) return@Field d
    val side = if (p.x > 0) 0 else 1
    val angle = around(leg)
    var cloth = 1.2 * lie(p + Vec3(3.0, 0.0, 0.0))
    cloth += KNEES[side].at(down, angle) + SHINS[side].at(down, angle) + (if (field) BLOUSE else BREAK)[side].at(down, angle)
    cloth += (GROIN[side].at(down, angle) + SEAT[side].at(down, angle)) * smooth(0.0, 0.02, q.x)
    if (field) {
        cloth += sewn(pocket(angle, down), 0.0085) + sewn(panel(turned(angle - PI / 2) * 0.09, down - POCKET + 0.058, 0.062, 0.022), 0.004)
        cloth += sewn(kneePatch(angle, down), 0.0030)
    }
    d -= cloth
    // Tucked cloth keeps clear of the jacket. Below the hem the jacket has no say.
    if (p.y > 0.86) d = max(d, JACKET.at(Vec3(p.x, max(p.y, 0.905), p.z)) + tucked(p))
    d
}

/** How far tucked cloth keeps inside the jacket. In front it slopes away, or a raised thigh would press it out through the fold of the lap. */
private fun tucked(p: Vec3) = 0.007 + 0.010 * smooth(0.02, 0.08, p.z) + 0.050 * smooth(0.886, 0.912, p.y) * smooth(0.02, -0.05, p.z) - 0.05 * smooth(0.885, 0.862, p.y)

private fun pocket(angle: Double, down: Double) = panel(turned(angle - PI / 2) * 0.09, down - POCKET, 0.058, 0.078)
private fun kneePatch(angle: Double, down: Double) = panel(turned(angle) * 0.075, down - KNEE - 0.005, 0.062, 0.085, 0.02)

private fun trouserColour(field: Boolean): (Vec3, Vec3) -> Vec3 = { p, _ ->
    val leg = LEG.inverse() * p.onRight()
    val angle = around(leg)
    val seam = stitched(turned(angle - PI / 2) * 0.09)
    val line = if (field) min(stitched(pocket(angle, -leg.y)), min(stitched(kneePatch(angle, -leg.y)), seam)) else seam
    val mud = 0.5 * smooth(0.42, 0.18, p.y + 0.12 * hills(p * 15.0)) + 0.25 * bell(leg.y + KNEE, 0.06) * smooth(0.0, -0.05, leg.z)
    mix(LIGHT, Vec3(1.25, 1.10, 0.95), mud) * line
}

/** Each leg is one roll with its seam inside. */
private val TROUSERS_CUT: Cut = { middle, normal ->
    val side = if (middle.x < 0) Side.LEFT else Side.RIGHT
    val leg = BOUND[thigh(side)].inverse()
    rolled(0.088, -PI / 2 * side.sign) { leg * it }(middle, normal)
}

private fun trouserPiece(name: String, surface: Surface, field: Boolean) =
    Piece(name, surface, 0.008, if (field) 2500 else 2650, Vec3(-0.31, if (field) 0.16 else 0.02, -0.17), Vec3(0.31, 1.11, 0.19), Follows.LEGS, trouserColour(field), TROUSERS_CUT, if (field) TROUSERS else WORK_TROUSERS)

val TROUSERS_PIECE = trouserPiece("trousers", Surface.CAMOUFLAGE, field = true)
val WORK_TROUSERS_PIECE = trouserPiece("work trousers", Surface.CANVAS, field = false)
