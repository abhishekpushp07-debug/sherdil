package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** What foes wear over the common jacket and trousers. Plain cloth without marks. Each piece changes the outline by a hand's breadth or more. */

private val ARM = BOUND[Bone.UPPER_ARM_R]

private fun piece(
    name: String, triangles: Int, low: Vec3, high: Vec3, follows: Follows, hex: Int, cell: Double = 0.007, surface: Surface = Surface.CANVAS, uneven: Double = 0.14, dye: (Vec3, Vec3) -> Vec3 = plain(hex, uneven), field: Field,
) = Piece(name, surface, cell, triangles, low, high, follows, dye, field = field)

/** Three earth colours in soft patches, so that no edge of him stands out against rock. */
private val BROKEN: (Vec3, Vec3) -> Vec3 = listOf(0x23241d, 0x35352a, 0x46402f).map { colour(it) }.let { (dark, middle, pale) ->
    { p, _ -> (hills(p * 8.0) + 0.5 * hills(p * 19.0)).let { mix(mix(dark, middle, smooth(-0.30, -0.10, it)), pale, smooth(0.20, 0.40, it)) } }
}

private fun skull(q: Vec3, more: Double) = ellipsoid(q, Vec3(0.0, 1.640, 0.007), Vec3(0.0765, 0.0950, 0.0990)) - more

private val CAP_LOW = Vec3(-0.17, 1.49, -0.22)
private val CAP_HIGH = Vec3(0.17, 1.82, 0.19)

/** A watch cap: ribbed, with a thick cuff and a loose crown. */
private fun woolCap(hex: Int) = piece("wool cap", 500, CAP_LOW, CAP_HIGH, Follows.HEAD, hex, 0.0055) { p ->
    val line = 1.647 - 0.10 * (p.z + 0.09)
    val cuff = smooth(0.050, 0.042, p.y - line)
    val rib = 0.0016 * sin(around(p) * 34)
    var d = join(skull(p, 0.010), ellipsoid(p, Vec3(0.0, 1.725, 0.022), Vec3(0.060, 0.045, 0.066)), 0.05)
    d -= 0.010 * cuff + rib
    overlap(d, line - p.y, 0.008)
}

/** A close knitted cap without a cuff, drawn down over the tops of his ears. */
private fun closeCap(hex: Int) = piece("close cap", 420, CAP_LOW, CAP_HIGH, Follows.HEAD, hex, 0.0055) { p ->
    val line = 1.640 - 0.22 * (p.z + 0.09)
    overlap(join(skull(p, 0.010), ellipsoid(p, Vec3(0.0, 1.700, 0.020), Vec3(0.070, 0.050, 0.080)), 0.04) - 0.0010 * hills(p * 40.0), line - p.y, 0.010)
}

/** A cap with a long peak over the eyes. */
private fun peakedCap(hex: Int) = piece("peaked cap", 550, CAP_LOW, CAP_HIGH, Follows.HEAD, hex, 0.0050) { p ->
    val q = p.onRight()
    val crown = overlap(join(skull(p, 0.010), box(q, Vec3(0.0, 1.712, 0.004), Vec3(0.074, 0.026, 0.084), 0.024), 0.02), 1.652 - 0.10 * (p.z + 0.09) - p.y, 0.006)
    val drop = 1.657 + 0.30 * (p.z + 0.10) - 2.2 * q.x * q.x
    val peak = overlap(abs(p.y - drop) - 0.0045, hypot(q.x / 0.072, (p.z + 0.090) / 0.082) * 0.075 - 0.075, 0.004)
    join(crown, max(peak, p.z + 0.05), 0.008)
}

/** A soft hat with a wide brim. */
private fun brimHat(hex: Int) = piece("brim hat", 700, CAP_LOW, CAP_HIGH, Follows.HEAD, hex, 0.0055) { p ->
    val out = hypot(p.x, p.z - 0.005)
    val crown = overlap(join(skull(p, 0.010), ellipsoid(p, Vec3(0.0, 1.710, 0.006), Vec3(0.080, 0.050, 0.088)), 0.02), 1.660 - p.y, 0.006)
    val wave = 1.668 - 0.25 * (out - 0.09) + 0.010 * sin(around(p) * 2 + 0.7)
    join(crown, overlap(abs(p.y - wave) - 0.0055, out - 0.152, 0.004), 0.012)
}

/** A soft beret: a slack bag of cloth that stands a little on his left and falls to his right ear. */
private fun beret(hex: Int) = piece("beret", 500, Vec3(-0.17, 1.54, -0.17), Vec3(0.19, 1.83, 0.19), Follows.HEAD, hex, 0.0055) { p ->
    val band = overlap(overlap(skull(p, 0.008), 1.655 - p.y, 0.004), p.y - 1.690, 0.004)
    val bag = ellipsoid(turnZ(20.0) * (p - Vec3(0.012, 1.708, 0.006)), Vec3.ZERO, Vec3(0.106, 0.042, 0.110))
    val fall = ellipsoid(p, Vec3(0.090, 1.680, 0.010), Vec3(0.030, 0.034, 0.066))
    join(band, join(bag, fall, 0.05) - 0.004 * hills(p * 24.0), 0.030)
}

/** A plain modern helmet: no brim, close to the head, high over the brow and down over the ears. */
private fun plainHelmet(hex: Int) = piece("plain helmet", 550, Vec3(-0.17, 1.55, -0.18), Vec3(0.17, 1.83, 0.20), Follows.HEAD, hex, 0.0055, Surface.RUBBER, 0.06) { p ->
    val line = 1.668 - 0.070 * smooth(-0.066, -0.030, p.z) + 0.012 * smooth(0.05, 0.10, p.z)
    // The sides stand straight down from the crown.
    val shell = ellipsoid(Vec3(p.x, max(p.y, 1.655), p.z), Vec3(0.0, 1.655, 0.010), Vec3(0.104, 0.124, 0.128)) + 0.12 * max(1.655 - p.y, 0.0)
    overlap(shell, line - p.y, 0.005)
}

/** Knitted over the whole head with a gap for the eyes. */
internal val MASK = Field { p ->
    val q = p.onRight()
    var d = join(skull(p, 0.006), GAITER_FIELD.at(Vec3(p.x, p.y.coerceAtMost(1.555), p.z)) + max(p.y - 1.555, 0.0) * 0.7, 0.030)
    d = join(d, HEAD.at(p) - 0.006, 0.012)
    d = carve(d, ellipsoid(q, Vec3(0.0, 1.612, -0.105), Vec3(0.060, 0.0165, 0.050)), 0.006)
    overlap(d, 1.465 - p.y, 0.006)
}
private fun balaclava(hex: Int) = piece("balaclava", 800, Vec3(-0.12, 1.44, -0.15), Vec3(0.12, 1.77, 0.14), Follows.NECK, hex, 0.0050, field = MASK)

private val WRAPS = Creases(51, 7, -1.545..-1.455, 0.0, 3.1, -0.030..0.030, 0.011..0.016, 0.006..0.011, 1.2..2.4)
private val ROUND_NECK = Limb(
    MODEL,
    Section(1.440, 0.112, 0.112, z = 0.010), Section(1.475, 0.112, 0.117, z = 0.004), Section(1.510, 0.099, 0.110, z = -0.004),
    Section(1.540, 0.084, 0.098, z = -0.010), Section(1.552, 0.078, 0.090, z = -0.010),
)

internal val SCARF_FIELD = Field { p -> ROUND_NECK.at(p) - WRAPS.at(-p.y, around(p)) }

/** A thick scarf wound round neck and chin, one end down on his chest. */
private fun scarf(hex: Int, end: Boolean = true) = piece("scarf", 700, Vec3(-0.17, 1.10, -0.24), Vec3(0.17, 1.59, 0.17), Follows.JACKET, hex, 0.0065) { p ->
    var d = SCARF_FIELD.at(p)
    if (end) d = join(d, overlap(FORM.at(p) - 0.018 - 0.004 * sin(p.x * 160), max(panel(p.x + 0.045, p.y - 1.33, 0.045, 0.155), p.z), 0.010), 0.02)
    d
}

private val SKIRT = Limb(
    MODEL,
    Section(0.440, 0.262, 0.225, z = 0.012), Section(0.620, 0.246, 0.205, z = 0.012), Section(0.780, 0.236, 0.190, z = 0.012),
    Section(0.900, 0.214, 0.163, z = 0.011), Section(0.990, 0.182, 0.135, z = 0.006),
)

/** Long soft folds that fall from the waist and widen toward the hem. */
private fun falls(p: Vec3, seed: Double) = smooth(0.95, 0.55, p.y) * 0.014 * hills(Vec3(around(p) * 2.2, p.y * 0.9, seed))

/** A coat down to its [hem], parted in front. It takes the place of the jacket. */
private fun coat(hex: Int, hem: Double = 0.46) = piece("coat", 3600, Vec3(-0.64, 0.40, -0.27), Vec3(0.64, 1.62, 0.29), Follows.SKIRT, hex, 0.0085) { p ->
    val skirt = SKIRT.at(p) - falls(p, 3.0)
    val hollow = overlap(skirt + 0.015, p.y - 0.86, 0.02)
    // Open below the last button, and wide enough for a stride.
    val slit = max(abs(p.x - 0.02) - 0.010 - 0.10 * smooth(0.80, 0.40, p.y), max(p.z, p.y - 0.80))
    val tail = overlap(carve(carve(skirt, hollow, 0.010), slit, 0.012), hem - p.y, 0.010)
    var d = join(JACKET.at(p) - 0.007, tail, 0.035)
    // A broad collar turned up against the wind, a belt and two rows of buttons.
    val collar = overlap(abs(hypot(p.x / 1.02, p.z - 0.012) - 0.130 - 0.22 * (1.50 - p.y)) - 0.008, max(1.42 - p.y, p.y - 1.535 - 0.25 * p.z), 0.008)
    d = join(d, carve(collar, max(abs(p.x) - 0.060, p.z), 0.01), 0.012)
    d - 0.006 * smooth(0.026, 0.020, abs(p.y - 0.985)) * smooth(0.30, 0.26, abs(p.x))
}

/** Rags hang from this edge, no two alike. */
private fun tatters(p: Vec3, count: Double) = 0.055 * abs(sin(around(p) * count + 1.5 * hills(p * 7.0))) + 0.020 * hills(p * 30.0)

/** A ragged cloak over shoulders and back that ends in tatters at mid thigh. */
private fun cloak() = piece("cloak", 2600, Vec3(-0.64, 0.50, -0.30), Vec3(0.64, 1.58, 0.36), Follows.SKIRT, 0, 0.0085, dye = BROKEN) { p ->
    val q = p.onRight()
    val arm = ARM.inverse() * q
    val over = overlap(FORM.at(p) - 0.020 - 0.007 * hills(p * 14.0), max(-arm.y - 0.225 + 0.8 * tatters(p, 11.0), 0.80 - p.y), 0.010)
    val back = Vec3(p.x / 1.06, p.y, (p.z - 0.01) / 1.10)
    val skirt = SKIRT.at(back) - 0.006 - 1.6 * falls(p, 9.0)
    val shell = carve(skirt, overlap(skirt + 0.014, p.y - 0.92, 0.02), 0.008)
    val behind = overlap(shell, max(0.63 + tatters(p, 6.5) - p.y, -0.02 - p.z + 0.10 * (0.95 - p.y)), 0.010)
    var d = join(over, behind, 0.06)
    d = join(d, overlap(cone(q, Vec3(0.0, 1.46, 0.040), Vec3(0.10, 1.43, 0.030), 0.084, 0.056), 1.40 - p.y, 0.01), 0.04)
    // Open in front, held by a clasp at the throat.
    carve(d, max(abs(p.x) - 0.030 - 0.14 * smooth(1.40, 1.05, p.y), max(p.z, p.y - 1.40)), 0.016)
}

/** The cloak's hood, round and close about the head, bunched at the neck. */
private fun hood() = piece("hood", 900, Vec3(-0.20, 1.38, -0.19), Vec3(0.20, 1.82, 0.21), Follows.NECK, 0, 0.0065, dye = BROKEN) { p ->
    val q = p.onRight()
    var d = ellipsoid(p, Vec3(0.0, 1.640, 0.012), Vec3(0.104, 0.122, 0.128))
    d = join(d, cone(q, Vec3(0.0, 1.545, 0.020), Vec3(0.040, 1.450, 0.022), 0.090, 0.098), 0.05)
    d -= 0.005 * hills(p * 19.0) + 0.004 * smooth(1.56, 1.50, p.y) * sin(p.y * 210 + 2 * hills(p * 9.0))
    d = carve(d, ellipsoid(q, Vec3(0.0, 1.605, -0.145), Vec3(0.070, 0.092, 0.140)), 0.012)
    overlap(d, 1.41 - p.y, 0.01)
}

/** A hood lying down behind the neck. */
private fun hoodDown(hex: Int) = piece("hood down", 350, Vec3(-0.20, 1.34, -0.12), Vec3(0.20, 1.58, 0.24), Follows.JACKET, hex, 0.0070) { p ->
    val q = p.onRight()
    val roll = join(cone(q, Vec3(0.100, 1.468, -0.030), Vec3(0.085, 1.470, 0.070), 0.012, 0.034), cone(q, Vec3(0.085, 1.470, 0.070), Vec3(0.0, 1.440, 0.125), 0.034, 0.050), 0.03)
    roll - 0.004 * hills(p * 22.0)
}

/** Cloth or armour laid [tall] metres thick on the jacket wherever [where] is negative. */
private fun laid(p: Vec3, tall: Double, where: Double, round: Double = 0.012) = overlap(FORM.at(p) - tall, where, round)

/** Four long pouches before his belly and a smaller one at each side. */
private fun chestRig(hex: Int) = piece("chest rig", 900, Vec3(-0.30, 0.98, -0.27), Vec3(0.30, 1.40, 0.22), Follows.JACKET, hex, 0.0070) { p ->
    val q = p.onRight()
    var d = laid(p, 0.010, max(abs(p.y - 1.165) - 0.105, q.x - 0.215), 0.006)
    for (x in listOf(0.043, 0.128)) {
        d = minOf(d, laid(p, 0.080, max(panel(q.x - x, p.y - 1.150, 0.036, 0.085), p.z + 0.02)))
        d = minOf(d, laid(p, 0.088, max(panel(q.x - x, p.y - 1.215, 0.038, 0.026), p.z + 0.02)))
    }
    minOf(d, laid(p, 0.070, max(panel(p.z - 0.030, p.y - 1.110, 0.060, 0.075), max(0.13 - q.x, q.x - 0.250))))
}

/** A quilted waistcoat, thick and without sleeves. */
private fun waistcoat(hex: Int) = piece("waistcoat", 1100, Vec3(-0.30, 0.84, -0.24), Vec3(0.30, 1.52, 0.24), Follows.JACKET, hex, 0.0080) { p ->
    val q = p.onRight()
    val quilt = 0.010 * abs(sin(PI * p.y / 0.085))
    val trunk = max(q.x - 0.158 - 0.25 * (1.36 - p.y).coerceIn(0.0, 0.16), max(0.870 - p.y, p.y - 1.475))
    carve(laid(p, 0.024 + quilt, trunk, 0.016), max(abs(p.x) - 0.006, max(p.z, p.y - 1.50)), 0.008)
}

/** A stuffed bag on his left hip. */
private fun satchel(hex: Int) = piece("satchel", 450, Vec3(-0.42, 0.70, -0.24), Vec3(-0.14, 1.12, 0.26), Follows.PELVIS, hex, 0.0075) { p ->
    val at = Vec3(-0.252, 0.915, 0.010)
    val bag = box(p, at, Vec3(0.068, 0.120, 0.165), 0.040) - 0.007 * hills(p * 15.0)
    minOf(bag, box(p, at + Vec3(-0.010, 0.055, 0.0), Vec3(0.068, 0.075, 0.170), 0.035) - 0.004)
}

/** Hard plates over chest, belly and back, a high collar and guards on the shoulders. */
private fun plates(hex: Int) = piece("plates", 1800, Vec3(-0.52, 0.80, -0.30), Vec3(0.52, 1.62, 0.32), Follows.JACKET, hex, 0.0085, Surface.RUBBER, 0.07) { p ->
    val q = p.onRight()
    val arm = ARM.inverse() * q
    var d = laid(p, 0.060, max(panel(p.x, p.y - 1.245, 0.165, 0.150, 0.03), -abs(p.z) + 0.02))
    d = minOf(d, laid(p, 0.048, max(panel(p.x, p.y - 1.040, 0.175, 0.050, 0.02), -abs(p.z) + 0.02)))
    d = minOf(d, laid(p, 0.054, max(panel(p.x, p.y - 0.915, 0.150, 0.065, 0.03), p.z + 0.02)))
    d = minOf(d, laid(p, 0.030, max(abs(p.y - 1.160) - 0.150, q.x - 0.24), 0.02))
    for ((from, to, tall) in listOf(Triple(-0.030, 0.085, 0.058), Triple(0.075, 0.175, 0.046)))
        d = minOf(d, overlap(FORM.at(p) - tall, max(abs(-arm.y - (from + to) / 2) - (to - from) / 2, 0.135 - q.x), 0.014))
    val collar = overlap(abs(hypot(p.x, p.z - 0.010) - 0.142) - 0.011, max(1.425 - p.y, p.y - 1.545 - 0.20 * p.z), 0.010)
    minOf(d, collar)
}

private fun guards(hex: Int) = piece("thigh guards", 700, Vec3(-0.36, 0.40, -0.26), Vec3(0.36, 0.90, 0.20), Follows.LEGS, hex, 0.0080, Surface.RUBBER, 0.07) { p ->
    val q = p.onRight()
    val thigh = max(abs(p.y - 0.700) - 0.110, p.z + 0.35 * (0.13 - q.x))
    val knee = max(abs(p.y - 0.500) - 0.060, p.z + 0.02)
    minOf(overlap(TROUSERS.at(p) - 0.040, thigh, 0.014), overlap(TROUSERS.at(p) - 0.034, knee, 0.014))
}

/** A curved shield before the face, [out] metres from the middle of the head, inside [edge]. */
private fun visor(p: Vec3, out: Double, thick: Double, edge: (Double, Double) -> Double) =
    overlap(abs(hypot(p.x, p.z - 0.014) - out) - thick, edge(turned(around(p - Vec3(0.0, 0.0, 0.014))) * out, p.y), 0.005)

private val VISOR_LOW = Vec3(-0.20, 1.46, -0.20)
private val VISOR_HIGH = Vec3(0.20, 1.73, 0.12)
private fun faceShield(hex: Int) = piece("face shield", 700, VISOR_LOW, VISOR_HIGH, Follows.HEAD, hex, 0.0055, Surface.RUBBER, 0.05) { p ->
    visor(p, 0.170, 0.0065) { u, v -> max(panel(u, v - 1.590, 0.185, 0.095, 0.03), -panel(u, v - 1.614, 0.105, 0.015)) }
}
private fun window() = piece("window", 150, VISOR_LOW, VISOR_HIGH, Follows.HEAD, 0x18222b, 0.0060, Surface.GLASS, 0.0) { p ->
    visor(p, 0.165, 0.0065) { u, v -> panel(u, v - 1.614, 0.115, 0.024) }
}

/** A deep helmet that comes down over ears and nape. */
private fun heavyHelmet(hex: Int) = piece("heavy helmet", 700, Vec3(-0.19, 1.50, -0.20), Vec3(0.19, 1.86, 0.23), Follows.HEAD, hex, 0.0060, Surface.RUBBER, 0.06) { p ->
    val line = 1.665 - 0.115 * smooth(-0.075, -0.020, p.z)
    val shell = ellipsoid(p, Vec3(0.0, 1.650, 0.014), Vec3(0.142, 0.158, 0.166))
    carve(overlap(shell, line - p.y, 0.010), ellipsoid(p, Vec3(0.0, 1.575, 0.0), Vec3(0.118, 0.110, 0.135)), 0.010)
}

/** Named pieces, sculpted once and shared by every kind that wears them. */
enum class Garment(make: () -> Piece) {
    WOOL_CAP({ woolCap(0x3a3530) }), CLOSE_CAP({ closeCap(0x33342c) }), PEAKED_CAP({ peakedCap(0x3b3a30) }), BRIM_HAT({ brimHat(0x51483a) }),
    BERET({ beret(0x302f2c) }), PLAIN_HELMET({ plainHelmet(0x34383a) }), BALACLAVA({ balaclava(0x24262a) }), HOOD({ hood() }), HOOD_DOWN({ hoodDown(0x3a4046) }),
    HEAVY_HELMET({ heavyHelmet(0x2e3032) }), FACE_SHIELD({ faceShield(0x3a3d40) }), WINDOW({ window() }), SCARF({ scarf(0x6b5a40) }), SHORT_SCARF({ scarf(0x4a4c44, end = false) }), WIDE_SCARF({ scarf(0x55463a) }),
    COAT({ coat(0x4a443c) }), TUNIC({ coat(0x41453c, hem = 0.680) }), CLOAK({ cloak() }), CHEST_RIG({ chestRig(0x4b4330) }), WAISTCOAT({ waistcoat(0x54503f) }), SATCHEL({ satchel(0x5a4d36) }),
    PLATES({ plates(0x34373a) }), GUARDS({ guards(0x34373a) });

    /** Without the side that lies unseen against the body. */
    val mesh by lazy { make().let { piece -> sculpted(listOf(piece)).without { JACKET.at(it) < -0.006 || TROUSERS.at(it) < -0.006 } } }
}
