package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private val CENTRE = Vec3(0.0, 1.640, 0.012)
private val RADII = Vec3(0.114, 0.138, 0.141)
private const val FULL = 2.35

/** The lower edge: high over the brow, down over the ear and lower still behind. */
private fun rim(z: Double) = 1.652 - 0.036 * smooth(-0.075, -0.015, z) - 0.030 * smooth(0.03, 0.12, z)

/** Rounder than an egg: the sides stand up before they close over the crown. */
private fun dome(p: Vec3): Double {
    val x = abs(p.x) / RADII.x
    val y = abs(p.y - CENTRE.y) / RADII.y
    val z = abs(p.z - CENTRE.z) / RADII.z
    val k = (x.pow(FULL) + y.pow(FULL) + z.pow(FULL)).coerceAtLeast(1e-6).pow(1 / FULL)
    val steep = Vec3((x / k).pow(FULL - 1) / RADII.x, (y / k).pow(FULL - 1) / RADII.y, (z / k).pow(FULL - 1) / RADII.z).length
    return (k - 1) / steep.coerceAtLeast(1.0)
}

private val SHELL = Field { p ->
    val q = p.onRight()
    // Behind, the skirt draws in to the nape.
    join(dome(q), ellipsoid(q, Vec3(0.088, 1.640, 0.018), Vec3(0.032, 0.060, 0.066)), 0.035) + 0.011 * smooth(0.03, 0.09, p.z) * smooth(1.68, 1.61, p.y)
}

private val TUCKS = Creases(41, 9, -1.72..-1.63, 0.0, 3.1, -0.03..0.03, 0.006..0.010, 0.0010..0.0024, 0.3..0.7)

private val COVERED = Field { p ->
    val q = p.onRight()
    val d = SHELL.at(p)
    if (abs(d) > 0.03 && q.y > rim(q.z) + 0.03) return@Field d
    var cloth = TUCKS.at(-p.y, around(p)) + 0.0010 * hills(p * 28.0)
    // Two seams run fore and aft and one across, where the cover is cut to follow the dome.
    cloth -= 0.0014 * bell(q.x - 0.045 - 0.10 * (q.z - 0.01) * (q.z - 0.01), 0.004) * smooth(1.68, 1.70, p.y)
    overlap(d - cloth, rim(q.z) - q.y, 0.006)
}

private fun coverColour(p: Vec3, normal: Vec3): Vec3 {
    // Inside the shell is dark padding.
    val padding = smooth(-0.006, -0.010, SHELL.at(p))
    val seam = stitched(p.onRight().x - 0.045 - 0.10 * (p.z - 0.01) * (p.z - 0.01))
    return LIGHT * ((if (p.y > 1.69) seam else 1.0) * (1 - 0.8 * padding))
}

/** The cover, pressed flat from above. */
private val COVER_CUT: Cut = { _, _ -> { p ->
    val d = p - CENTRE
    val level = hypot(d.x, d.z)
    val out = 0.13 * atan2(level, d.y) / level.coerceAtLeast(1e-6)
    d.x * out to d.z * out
} }

val HELMET_PIECE = Piece("helmet", Surface.CAMOUFLAGE, 0.005, 800, Vec3(-0.15, 1.55, -0.16), Vec3(0.15, 1.80, 0.18), Follows.HEAD, ::coverColour, COVER_CUT, COVERED)

/** Points round the shell at a height that may vary with depth, counted from the brow over his right side and back. */
private fun round(steps: Int, height: (Double) -> Double) = (0..steps).map { i ->
    val angle = 2 * PI * i / steps
    var z = 0.0
    var at = Vec3.ZERO
    repeat(8) {
        val y = height(z)
        val wide = sqrt(1 - ((y - CENTRE.y) / RADII.y).let { it * it })
        at = Vec3(RADII.x * wide * sin(angle), y, CENTRE.z - RADII.z * wide * cos(angle))
        z = at.z
    }
    at
}

fun MeshBuilder.helmetTrim() {
    val rubber = Trim(Surface.RUBBER, Follows.HEAD, colour(0x24241f))
    val web = Trim(Surface.WEBBING, Follows.HEAD, colour(0x4b4837))
    val metal = Trim(Surface.METAL, Follows.HEAD, colour(0x2b2b2a))

    val (edge, away) = SHELL.drape(round(40) { rim(it) + 0.002 }, 0.0)
    cord(rubber, edge, away, 0.0042, 5)
    val (band, out) = SHELL.drape(round(40) { rim(it) + 0.040 }, 0.0012)
    strap(web, band, out, 0.021, 0.0022)

    // Where night glasses would hang.
    val plate = SHELL.drape(listOf(Vec3(0.0, 1.725, -0.12)), 0.001)
    val (at, front) = plate.first[0] to plate.second[0]
    val up = (front cross Vec3.RIGHT).unit().let { if (it.y < 0) -it else it }
    lug(metal, at - front * 0.004, at + front * 0.007, up, listOf(-0.017 to -0.021, 0.017 to -0.021, 0.014 to 0.021, -0.014 to 0.021))
    lug(rubber, at + front * 0.005, at + front * 0.012, up, listOf(-0.009 to -0.012, 0.009 to -0.012, 0.009 to 0.008, -0.009 to 0.008))

    chinStrap(web)
    for (side in listOf(1.0, -1.0)) {
        // Rails bolted over the ears.
        val (rail, face) = SHELL.drape((0..6).map { Vec3(0.13 * side, 1.655 - 0.0035 * it, -0.045 + 0.018 * it) }, 0.0005)
        strap(rubber, rail, face, 0.016, 0.006)
    }
}

/** From the shell in front of each ear down the cheeks and under the chin, with a second strap from behind each ear. */
private fun MeshBuilder.chinStrap(web: Trim) {
    val under = GAITER_FIELD.drape(through(listOf(Vec3(0.0, 1.5115, -0.100), Vec3(0.024, 1.520, -0.090), Vec3(0.050, 1.545, -0.060), Vec3(0.070, 1.580, -0.036)), 3), 0.0008)
    val cheek = pulled(under.first, under.second, Vec3(0.1125, 1.632, -0.026))
    val whole = cheek.reversed().map { (a, b) -> a.mirrored() to b.mirrored() } + cheek.drop(1)
    strap(web, whole.map { it.first }, whole.map { it.second }, 0.018, 0.0024)

    val behind = GAITER_FIELD.drape(through(listOf(Vec3(0.060, 1.562, -0.048), Vec3(0.074, 1.566, -0.012), Vec3(0.076, 1.578, 0.022)), 2), 0.0016)
    val rear = pulled(behind.first, behind.second, Vec3(0.1075, 1.622, 0.050))
    for (line in listOf(rear, rear.map { (a, b) -> a.mirrored() to b.mirrored() })) strap(web, line.map { it.first }, line.map { it.second }, 0.015, 0.0022)
    val buckle = GAITER_FIELD.drape(listOf(Vec3(0.056, 1.553, -0.052)), 0.003)
    lug(Trim(Surface.RUBBER, Follows.HEAD, colour(0x1f1f1c)), buckle.first[0], buckle.first[0] + buckle.second[0] * 0.005, Vec3(0.4, 0.8, 0.3).unit(), listOf(-0.011 to -0.013, 0.011 to -0.013, 0.011 to 0.013, -0.011 to 0.013))
}

/** A strap that lies on the cloth and leaves it for its [anchor]. Being pulled tight it bridges the small folds and turns little by little. */
private fun pulled(laid: List<Vec3>, out: List<Vec3>, anchor: Vec3): List<Pair<Vec3, Vec3>> {
    val free = 3
    val path = laid + (1..free).map { mix(laid.last(), anchor, it / free.toDouble()) }
    val along = (anchor - laid.last()).unit()
    // Broad side outward, square to the way it is pulled.
    val end = (Vec3.RIGHT - along * along.x).unit()
    fun List<Vec3>.eased() = (1..6).fold(this) { line, _ -> line.mapIndexed { i, p -> if (i == 0 || i == line.lastIndex) p else p * 0.5 + (line[i - 1] + line[i + 1]) * 0.25 } }
    val faces = (out + (1..free).map { mix(out.last(), end, it / free.toDouble()).unit() }).eased()
    // Easing cuts corners, so the cloth pushes the strap out again.
    return path.eased().zip(faces).map { (p, face) -> p + face.unit() * max(0.0, 0.0012 - GAITER_FIELD.at(p)) to face.unit() }
}
