package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

val MODEL = Frame(Vec3.ZERO)

/** Fields are drawn for the right side and read through a mirror on the left. */
fun Vec3.onRight() = if (x < 0) mirrored() else this

private val ARM = BOUND[Bone.UPPER_ARM_R]
private val ELBOW = -Bone.FOREARM_R.offset.y

private val TRUNK = Limb(
    MODEL,
    Section(0.885, 0.189, 0.137, z = 0.010), Section(0.935, 0.185, 0.137, z = 0.011), Section(0.990, 0.175, 0.128, z = 0.006),
    Section(1.050, 0.166, 0.121, z = 0.000), Section(1.130, 0.171, 0.124, z = -0.002), Section(1.220, 0.1970, 0.134, z = -0.001),
    Section(1.300, 0.190, 0.138, z = 0.003), Section(1.365, 0.162, 0.127, z = 0.009), Section(1.415, 0.130, 0.105, z = 0.016),
    Section(1.450, 0.088, 0.086, z = 0.017), Section(1.475, 0.069, 0.074, z = 0.013), Section(1.492, 0.064, 0.070, z = 0.010),
    square = 2.35,
)
private val SLEEVE = Limb(
    ARM,
    Section(0.014, 0.056, 0.060), Section(-0.045, 0.077, 0.073, x = 0.002), Section(-0.100, 0.074, 0.072, x = 0.001), Section(-0.190, 0.060, 0.064),
    Section(-ELBOW, 0.054, 0.058, z = 0.003), Section(-ELBOW - 0.065, 0.057, 0.058, z = -0.002), Section(-ELBOW - 0.150, 0.049, 0.051),
    Section(-ELBOW - 0.200, 0.044, 0.047), Section(-ELBOW - 0.216, 0.038, 0.042), Section(-ELBOW - 0.246, 0.037, 0.041),
)

private const val INSIDE = 0.2
private val ELBOWS = listOf(3, 4).map { Creases(it, 9, ELBOW - 0.075..ELBOW + 0.065, INSIDE, 0.7, -0.028..0.028, 0.007..0.012, 0.003..0.0062) }
private val WRISTS = listOf(5, 6).map { Creases(it, 6, ELBOW + 0.11..ELBOW + 0.20, 0.0, 3.0, -0.022..0.022, 0.007..0.011, 0.0018..0.004) }
private val ARMPITS = listOf(7, 8).map { Creases(it, 5, 0.02..0.13, -1.2, 0.9, -0.05..0.05, 0.009..0.014, 0.002..0.0045) }
private val WAIST = Creases(9, 15, -1.12..-0.95, 0.0, 3.1, -0.035..0.035, 0.009..0.015, 0.002..0.005, 0.4..1.0)

private const val POCKET_X = 0.086
private const val POCKET_Y = 1.262

/** The jacket's shape without folds, pockets and seams. What is worn over it takes this for its measure. */
val FORM = Field { p ->
    val q = p.onRight()
    var d = TRUNK.at(q)
    // One line runs from the neck over the trapezius into the deltoid. Chest and shoulder blade carry the armhole.
    d = join(d, cone(q, Vec3(0.030, 1.424, 0.020), Vec3(0.166, 1.373, 0.016), 0.050, 0.056), 0.060)
    d = join(d, cone(q, Vec3(0.070, 1.345, -0.045), Vec3(0.166, 1.361, 0.000), 0.070, 0.058), 0.045)
    d = join(d, cone(q, Vec3(0.070, 1.360, 0.055), Vec3(0.166, 1.361, 0.028), 0.066, 0.056), 0.045)
    join(d, SLEEVE.at(q), 0.035)
}

val JACKET = jacket(field = true)

/** The same cut for work: no yoke and no breast pockets, but two plain patches at the hips. */
val WORK_JACKET = jacket(field = false)

private fun jacket(field: Boolean) = Field { p ->
    val d = FORM.at(p)
    if (abs(d) > 0.03) return@Field d
    val q = p.onRight()
    val arm = ARM.inverse() * q
    val down = -arm.y

    val side = if (p.x > 0) 0 else 1
    val angle = around(arm)
    val front = smooth(0.0, -0.05, p.z)
    val onArm = smooth(-0.01, 0.05, down) * (1 - smooth(0.085, 0.12, hypot(arm.x, arm.z)))
    var cloth = lie(p)
    cloth += onArm * (ELBOWS[side].at(down, angle) + WRISTS[side].at(down, angle) + ARMPITS[side].at(down, angle))
    cloth += (1 - onArm) * WAIST.at(-p.y, around(p)) * smooth(0.90, 0.93, p.y)
    // Collar, cuffs and hem are sewn double and stay flat.
    cloth *= smooth(0.006, 0.03, min(min(abs(down - ELBOW - 0.231), abs(p.y - 0.895)), abs(p.y - 1.48)))
    cloth += 0.0035 * smooth(0.030, 0.022, abs(p.x)) * front * smooth(1.495, 1.48, p.y)
    if (field) {
        cloth += sewn(panel(q.x - POCKET_X, q.y - POCKET_Y, 0.048, 0.062), 0.0060) * front
        cloth += sewn(panel(q.x - POCKET_X, q.y - POCKET_Y - 0.047, 0.051, 0.020), 0.0035) * front
    } else cloth += sewn(panel(q.x - 0.100, q.y - 1.000, 0.052, 0.056), 0.0045) * front
    cloth += sewn(hypot(turned(angle - PI) * 0.055 / 0.046, (down - ELBOW) / 0.066) * 0.05 - 0.05, 0.0010) * onArm
    cloth += 0.0022 * smooth(0.006, 0.0, abs(p.y - 0.905) - 0.014) * (1 - onArm)
    cloth -= (if (field) 0.0018 * bell(yoke(q), 0.006) * (1 - onArm) else 0.0) + 0.0020 * bell(down - 0.012, 0.008) * onArm
    d - cloth
}

/** The seam across chest and shoulder blades. */
private fun yoke(q: Vec3) = q.y - (if (q.z < 0) 1.365 else 1.345) - 0.10 * q.x

private fun jacketColour(field: Boolean): (Vec3, Vec3) -> Vec3 = { p, _ ->
    val q = p.onRight()
    val arm = ARM.inverse() * q
    val front = p.z < -0.03
    var line = if (field) stitched(yoke(q)) else 1.0
    if (front && !field) line = min(stitched(abs(p.x) - 0.026), stitched(panel(q.x - 0.100, q.y - 1.000, 0.052, 0.056)))
    if (front && field) line = min(line, min(stitched(abs(p.x) - 0.026), min(stitched(panel(q.x - POCKET_X, q.y - POCKET_Y, 0.048, 0.062)), stitched(panel(q.x - POCKET_X, q.y - POCKET_Y - 0.047, 0.051, 0.020)))))
    if (hypot(arm.x, arm.z) < 0.09 && arm.y < 0) line = min(stitched(arm.y + 0.012), stitched(-arm.y - ELBOW - 0.214))
    // Elbows and cuffs are rubbed pale.
    val worn = bell(-arm.y - ELBOW, 0.05) * smooth(0.02, 0.05, arm.z)
    LIGHT * (line * (1 + 0.10 * worn))
}

/** Sleeves are cut apart from the body, which opens down the front. */
private val JACKET_CUT: Cut = { middle, normal ->
    val side = if (middle.x < 0) Side.LEFT else Side.RIGHT
    val sleeve = BOUND[upperArm(side)].inverse()
    val arm = sleeve * middle
    if (arm.y < -0.01 && hypot(arm.x, arm.z) < 0.085) rolled(0.060, -PI / 2 * side.sign) { sleeve * it }(middle, normal)
    else rolled(0.160, 0.0) { it }(middle, normal)
}


private fun jacketPiece(name: String, surface: Surface, field: Boolean) =
    Piece(name, surface, 0.007, 2950, Vec3(-0.64, 0.86, -0.20), Vec3(0.64, 1.55, 0.20), Follows.JACKET, jacketColour(field), JACKET_CUT, if (field) JACKET else WORK_JACKET)

val JACKET_PIECE = jacketPiece("jacket", Surface.CAMOUFLAGE, field = true)
val WORK_JACKET_PIECE = jacketPiece("work jacket", Surface.CANVAS, field = false)
