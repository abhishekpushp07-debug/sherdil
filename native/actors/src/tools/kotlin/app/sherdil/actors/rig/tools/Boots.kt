package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.abs
import kotlin.math.max

// Boots are drawn round a right foot that stands flat at its place at rest.

private val FLAT = Frame(Bone.FOOT_R.rest) * BOUND[Bone.FOOT_R].inverse()
private const val BALL = -0.105
private const val WELT = 0.034

private val LAST = Limb(
    Frame(Vec3(0.090, 0.030, 0.0), turnX(-90.0)),
    Section(-0.094, 0.027, 0.046), Section(-0.072, 0.035, 0.074), Section(-0.020, 0.036, 0.096), Section(0.030, 0.039, 0.076),
    Section(0.080, 0.047, 0.056, x = 0.002), Section(0.115, 0.051, 0.047, x = 0.003), Section(0.148, 0.048, 0.043, x = 0.001),
    Section(0.172, 0.040, 0.037, x = -0.002), Section(0.189, 0.027, 0.027, x = -0.004),
)
private val SHAFT = Limb(
    MODEL,
    Section(0.050, 0.039, 0.049, 0.090, 0.028), Section(0.100, 0.038, 0.050, 0.090, 0.030), Section(0.150, 0.040, 0.050, 0.090, 0.029),
    Section(0.200, 0.045, 0.053, 0.090, 0.026), Section(0.240, 0.048, 0.055, 0.090, 0.023),
)

private fun leather(q: Vec3): Double {
    var d = join(LAST.at(q), SHAFT.at(q), 0.024)
    if (abs(d) > 0.03) return d
    val instep = smooth(0.0, -0.02, q.z) * smooth(0.065, 0.08, q.y)
    val across = abs(q.x - 0.090)
    // The tongue swells between two facings that carry the eyelets.
    d -= instep * (0.0035 * smooth(0.013, 0.007, across) + 0.0030 * smooth(0.012, 0.015, across) * smooth(0.032, 0.029, across))
    // A second layer of leather at toe and heel.
    d -= 0.0020 * smooth(-0.138, -0.142, q.z) + 0.0018 * smooth(0.050, 0.055, q.z) * smooth(0.105, 0.10, q.y)
    // The vamp has learnt to fold where the toes bend.
    val top = smooth(0.045, 0.06, q.y)
    for ((at, lean, deep) in CREASES) d += deep * top * bell(q.z - at - lean * (q.x - 0.09), 0.0045)
    // The ankle gives in soft rolls.
    d -= 0.0022 * hills(Vec3(q.x * 12, q.y * 45, q.z * 14)) * bell(q.y - 0.125, 0.04)
    return d
}
private val CREASES = listOf(Triple(BALL + 0.004, 0.20, 0.0030), Triple(BALL + 0.017, -0.12, 0.0022), Triple(BALL - 0.010, -0.05, 0.0016))

private val UPPERS = Field { p -> (FLAT * p.onRight()).let { overlap(leather(it), 0.020 - it.y, 0.006) } }

/** Seen from above, the edge of the sole. */
private fun outline(q: Vec3) = LAST.at(Vec3(q.x, 0.034, q.z)) - 0.006

/** The rubber above the lugs, which stand 6 mm deep below it. */
private val SOLES = Field { p ->
    val q = FLAT * p.onRight()
    val slab = overlap(outline(q), abs(q.y - (WELT + LUG) / 2) - (WELT - LUG) / 2, 0.004)
    carve(slab, max(abs(q.z + 0.008) - 0.024, q.y - 0.011), 0.004)
}
private const val LUG = 0.006

fun pair(name: String, surface: Surface, cell: Double, triangles: Int, low: Vec3, high: Vec3, follows: Follows, colour: (Vec3, Vec3) -> Vec3, field: Field) = listOf(
    Piece("$name right", surface, cell, triangles, low, high, follows, colour, field = field),
    Piece("$name left", surface, cell, triangles, Vec3(-high.x, low.y, low.z), Vec3(-low.x, high.y, high.z), follows, colour, field = field),
)

private fun leatherColour(p: Vec3, normal: Vec3): Vec3 {
    val q = FLAT * p.onRight()
    val snowMark = smooth(0.075, 0.040, q.y + 0.012 * hills(p * 45.0))
    val scuffed = smooth(-0.14, -0.18, q.z) * 0.4
    return colour(0x3f3226) * (1 + 0.12 * hills(p * 40.0) + 0.5 * snowMark + scuffed)
}

val BOOT_PIECES = pair("boot", Surface.GLOVE, 0.0055, 600, Vec3(0.09, 0.0, -0.22), Vec3(0.27, 0.28, 0.12), Follows.LEGS, ::leatherColour, UPPERS) +
    pair("sole", Surface.RUBBER, 0.005, 160, Vec3(0.09, -0.02, -0.22), Vec3(0.27, 0.06, 0.12), Follows.LEGS, plain(0x1f1e1c), SOLES)

/** Lugs under the sole and laces up the front. */
fun MeshBuilder.bootTrim(side: Side) {
    val back = FLAT.inverse()
    fun place(q: Vec3) = (back * q).let { if (side == Side.RIGHT) it else it.mirrored() }
    fun way(d: Vec3) = (back.turn * d).let { if (side == Side.RIGHT) it else it.mirrored() }
    val rubber = Trim(Surface.RUBBER, Follows.LEGS, colour(0x1f1e1c))

    /** One lug with its foot on the ground at ([x], [z]), slightly narrower there. */
    fun block(x: Double, z: Double, wide: Double, long: Double, slant: Double) {
        val top = 0.009
        val path = listOf(place(Vec3(x, 0.0, z)), place(Vec3(x, top, z)))
        val out = way(Vec3(slant * side.sign, 0.0, 1.0).unit())
        lug(rubber, path[0], path[1], out, listOf(-wide / 2 to -long / 2, wide / 2 to -long / 2, wide / 2 to long / 2, -wide / 2 to long / 2))
    }
    var z = 0.092
    while (z > -0.185) {
        val arch = z < 0.018 && z > -0.034
        if (!arch) {
            // Walk outward from the middle until the edge of the sole.
            fun edge(way: Double) = generateSequence(0.0) { it + 0.001 }.first { outline(Vec3(0.09 + way * it, 0.034, z)) > -0.002 }
            for (way in listOf(-1.0, 1.0)) {
                val room = edge(way)
                if (room < 0.012) continue
                block(0.09 + way * (room - 0.0085), z, 0.015, 0.0105, 0.25 * way)
                if (room > 0.026) block(0.09 + way * (room - 0.026) / 2, z - 0.007, (room - 0.026).coerceAtMost(0.018), 0.0085, -0.3 * way)
            }
        }
        z -= 0.0195
    }

    val lace = Trim(Surface.WEBBING, Follows.LEGS, colour(0x2a2620))
    val field = Field { p -> leather(FLAT * p.onRight()) }
    val rows = 8
    fun eyelet(row: Int, way: Double) = (row / (rows - 1.0)).let { Vec3(0.09 + way * 0.0205, 0.088 + 0.112 * it, -0.075 + 0.050 * smooth(0.0, 0.55, it)) }
    for (row in 0 until rows - 1) for (way in listOf(-1.0, 1.0)) {
        val (path, out) = field.drape(through(listOf(place(eyelet(row, way)), place(eyelet(row + 1, -way))), 2), -0.0004 + 0.0007 * way)
        cord(lace, path, out, 0.0021, 3)
    }
}
