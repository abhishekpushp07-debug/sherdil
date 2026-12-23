package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import app.sherdil.rules.FoeKind
import kotlin.math.abs

internal val IRON = Finish(Surface.METAL, 0x44474a)
internal val BLACK = Finish(Surface.RUBBER, 0x202223)
internal val GREY_PAINT = Finish(Surface.RUBBER, 0x34373a)
internal val GREY = Finish(Surface.RUBBER, 0x3b403a)
internal val ROUNDS = Finish(Surface.METAL, 0x7d6230)
internal val GLASS = Finish(Surface.GLASS, 0x18222b)
/** Brighter than white, so it glows also in shade. */
internal val FLAME = Finish(Surface.SKIN, Vec3(6.0, 3.4, 1.0))

private fun spot(x: Double, y: Double, z: Double, turn: Quat = Quat.IDENTITY) = Frame(Vec3(x, y, z), turn)
private fun made(work: Smith.() -> Unit) = Smith(true).apply(work).build()

/**
 * A stiff thing that hangs on one [bone], drawn where it hangs. [out] points from him to it. What is strapped on stays there.
 * Anything else [slips] off when he goes down and lies on the ground beside him with the side [up] on top.
 */
class Load(val bone: Bone, val out: Vec3, val slips: Boolean, val mesh: Mesh, private val spent: Mesh = mesh, private val up: Vec3 = out) {
    private val corners = (0 until mesh.vertices).map { Vec3(mesh.places[it * 3].toDouble(), mesh.places[it * 3 + 1].toDouble(), mesh.places[it * 3 + 2].toDouble()) }
    private val middle = Vec3((corners.minOf { it.x } + corners.maxOf { it.x }) / 2, (corners.minOf { it.y } + corners.maxOf { it.y }) / 2, (corners.minOf { it.z } + corners.maxOf { it.z }) / 2)
    private val along = if (abs(up.y) > 0.5) Vec3.FORWARD else Vec3.UP
    private val long = corners.maxOf { abs((it - middle) dot along) }
    private val wide = corners.maxOf { abs((it - middle) dot (up cross along)) }

    /** Where it is on the man in this pose, or beside him. */
    fun on(man: Solved, ground: Double): Item {
        val hips = man[Bone.PELVIS]
        val rides = man[bone] * BOUND[bone].inverse()
        val outward = rides.turn * out
        val falls = if (slips) down(man) else 0.0
        if (falls == 0.0) return (if (down(man) > 0.5) spent else mesh).at(rides)

        // It lies along him.
        val spine = (hips.turn * Vec3.UP).flat().unit()
        val turn = Quat.aligning(up, along, Vec3.UP, spine)
        val aside = hips.turn * (if (abs(out.x) > 0.5) -Vec3.FORWARD else -Vec3.RIGHT)
        val way = (outward.flat() + aside.flat() * 0.35).let { it - spine * (it dot spine) }.unit()
        val from = rides * middle
        val near = Bone.entries.maxOf { bone -> (man[bone].at - from).let { (it dot way) - 1.5 * (abs(it dot spine) - long).coerceAtLeast(0.0) } } + FLESH + wide
        val low = corners.minOf { (turn * (it - middle)).y }
        val place = from + way * near
        val lying = Frame(Vec3(place.x, ground - low, place.z) - turn * middle, turn)

        val between = slerp(rides.turn, lying.turn, falls)
        val at = mix(from, lying * middle, falls) - between * middle
        // On the way down it does not go through the ground either.
        val sunk = (ground - corners.minOf { (at + between * it).y }).coerceAtLeast(0.0)
        return (if (falls > 0.5) spent else mesh).at(Frame(at + Vec3.UP * sunk, between))
    }
}

private fun Vec3.flat() = Vec3(x, 0.0, z)

/** From a bone to the outside of his clothes. */
private const val FLESH = 0.09

/** From 0 for a man on his feet or a knee to 1 for one who lies. */
internal fun down(man: Solved) = smooth(0.75, 0.15, (man[Bone.PELVIS].turn * Vec3.UP).y)

private val LEFT = -Vec3.RIGHT
private val BEHIND = -Vec3.FORWARD

/** A storm lantern on a hook. */
private fun lantern(burns: Boolean) = made {
    on(spot(-0.315, 0.0, -0.030)) {
        val down = Vec3(0.0, 1.0, 0.0)
        turned(IRON, Vec3(0.0, 0.640, 0.0), 0.0 to 62.0, 34.0 to 62.0, 46.0 to 44.0, axis = down)
        turned(if (burns) FLAME else GLASS, Vec3(0.0, 0.684, 0.0), 0.0 to 40.0, 40.0 to 52.0, 80.0 to 40.0, axis = down)
        turned(IRON, Vec3(0.0, 0.764, 0.0), 0.0 to 52.0, 14.0 to 52.0, 44.0 to 26.0, 62.0 to 26.0, axis = down)
        for (z in listOf(-0.058, 0.058)) rod(IRON, Vec3(0.0, 0.660, z), Vec3(0.0, 0.800, z), 4.0)
        for (z in listOf(-0.050, 0.050)) rod(IRON, Vec3(0.0, 0.800, z), Vec3(0.0, 0.910, z * 0.3), 3.5)
        rod(IRON, Vec3(0.0, 0.905, 0.0), Vec3(0.110, 0.930, 0.0), 5.0)
    }
}

/** Once he is down the [whip] of the radio lies flat along his back. */
private fun radio(whip: List<Vec3>) = made {
    on(spot(0.0, 0.965, 0.226)) {
        on(spot(0.0, 0.0, 0.0, turnY(90.0))) {
            plate(GREY, mm(-165, 70, 165, 70, 165, 470, -165, 470), 80.0, 14.0)
            plate(BLACK, mm(-150, 462, 150, 462, 150, 500, -150, 500), 62.0, 8.0)
            fine {
                for (k in 0..3) mark(BLACK, mm(-120, 130 + k * 26, 40, 130 + k * 26, 40, 142 + k * 26, -120, 142 + k * 26), 80.0)
                for (k in 0..2) mark(IRON, mm(70, 300 + k * 50, 110, 300 + k * 50, 110, 335 + k * 50, 70, 335 + k * 50), 80.0)
            }
        }
        for (x in listOf(-0.09, -0.02, 0.05)) turned(BLACK, Vec3(x, 0.495, 0.0), 0.0 to 13.0, 24.0 to 11.0, axis = Vec3.UP, sides = 8)
        turned(BLACK, whip[0], 0.0 to 16.0, 90.0 to 13.0, 110.0 to 8.0, axis = Vec3.UP, sides = 8)
        for ((a, b) in through(whip, 3).zipWithNext()) rod(BLACK, a, b, 11.0, 5)
    }
}

/** The whip leans back and bows under its own weight. */
private val WHIP = listOf(Vec3(0.120, 0.48, 0.0), Vec3(0.125, 0.90, 0.030), Vec3(0.130, 1.30, 0.130), Vec3(0.135, 1.62, 0.300))
private val BENT = listOf(Vec3(0.120, 0.48, 0.0), Vec3(0.125, 0.90, 0.005), Vec3(0.130, 1.30, 0.010), Vec3(0.130, 1.62, 0.015))

/** The tube of the mortar rides slantwise on his back. */
private val TUBE by lazy { made {
    val along = Vec3(0.50, 0.87, 0.0).unit()
    turned(GREY, Vec3(0.0, 1.22, 0.214) - along * 0.52, 0.0 to 40.0, 20.0 to 58.0, 90.0 to 58.0, 100.0 to 50.0, 1000.0 to 50.0, 1000.0 to 56.0, 1040.0 to 56.0, 1040.0 to 42.0, 700.0 to 42.0, axis = along)
    for (k in listOf(0.22, 0.80)) turned(BLACK, Vec3(0.0, 1.22, 0.214) + along * (k - 0.52), 0.0 to 55.0, 35.0 to 55.0, axis = along)
} }

/** The control tablet lies on a tray before his chest, its two horns up. */
private val TABLET by lazy { made {
    on(spot(0.0, 1.095, -0.245, turnX(-24.0))) {
        on(spot(0.0, 0.0, 0.0, turnZ(90.0))) {
            plate(BLACK, mm(-125, -165, 125, -165, 125, 165, -125, 165), 16.0, 5.0)
            mark(GLASS, mm(-95, -110, 95, -110, 95, 110, -95, 110), 16.0, listOf(1.0))
        }
        for (x in listOf(-0.140, 0.140)) {
            rod(BLACK, Vec3(x, 0.010, 0.020), Vec3(x, 0.052, 0.020), 5.0)
            rod(BLACK, Vec3(x * 0.85, 0.010, -0.110), Vec3(x * 1.05, 0.190, -0.130), 6.0)
        }
    }
    for (x in listOf(-0.085, 0.085)) rod(BLACK, Vec3(x, 1.115, -0.125), Vec3(x * 1.2, 1.080, -0.150), 6.0)
} }

private val GLASSES by lazy { made {
    for (x in listOf(-0.036, 0.036)) {
        turned(BLACK, Vec3(x, 1.285, -0.178), 0.0 to 21.0, 60.0 to 24.0, 74.0 to 34.0, 150.0 to 36.0, axis = Vec3(0.0, -1.0, -0.12).unit())
        turned(GLASS, Vec3(x, 1.285, -0.178) + Vec3(0.0, -1.0, -0.12).unit() * 0.148, 0.0 to 30.0, 4.0 to 30.0, axis = Vec3(0.0, -1.0, -0.12).unit())
    }
    rod(BLACK, Vec3(-0.040, 1.235, -0.184), Vec3(0.040, 1.235, -0.184), 16.0, 8)
} }

/** A flat case for maps. */
private val CASE by lazy { made {
    on(spot(-0.262, 0.0, 0.030)) { plate(Finish(Surface.GLOVE, 0x3a2c1e), mm(-120, 700, 110, 700, 110, 930, -120, 930), 28.0, 10.0) }
} }

private val LOADS: Map<FoeKind, List<Load>> by lazy { mapOf(
    FoeKind.PEHREDAR to listOf(Load(Bone.PELVIS, LEFT, slips = true, lantern(burns = true), lantern(burns = false))),
    FoeKind.GOLABAAZ to listOf(Load(Bone.PELVIS, LEFT, slips = true, Garment.SATCHEL.mesh.stiff())),
    FoeKind.RADIOWALA to listOf(Load(Bone.CHEST, BEHIND, slips = false, radio(WHIP), radio(BENT))),
    FoeKind.TOPWALA to listOf(Load(Bone.CHEST, BEHIND, slips = false, TUBE)),
    FoeKind.DRONEWALA to listOf(Load(Bone.CHEST, Vec3.FORWARD, slips = true, TABLET, up = Vec3.UP)),
    FoeKind.SARDAR to listOf(Load(Bone.CHEST, Vec3.FORWARD, slips = true, GLASSES), Load(Bone.PELVIS, LEFT, slips = true, CASE)),
) }

/** The stiff things that a foe of this kind carries, each a mesh of its own. */
fun foeLoads(kind: FoeKind): List<Load> = LOADS[kind].orEmpty()

/** The same mesh hung wholly on one joint. */
internal fun Mesh.stiff(joint: Int = 0) = Mesh(places, normals, uvs, colours, IntArray(joints.size) { joint }, FloatArray(weights.size) { if (it % 4 == 0) 1f else 0f }, parts)

/**
 * The tall shield in the frame of the pistol fired round its edge: the corner at his right is cut away for hand and barrel,
 * and he looks through a slit. It stands upright however he aims.
 */
val SHIELD: Mesh by lazy {
    Smith(true).apply {
        on(Frame(Vec3(0.0, 0.0, -0.100), turnY(90.0))) {
            plate(GREY_PAINT, mm(400, -1050, -175, -1050, -175, -75, 48, -75, 60, 240, 90, 270, 370, 270, 400, 240), 5.0, 2.0)
            mark(GLASS, mm(120, 30, 345, 30, 345, 92, 120, 92), 5.0)
            for (up in listOf(20, 92)) plate(IRON, mm(108, up, 357, up, 357, up + 10, 108, up + 10), 11.0, 2.0)
            for (a in listOf(-165, 380)) plate(IRON, mm(a - 8, -1040, a + 10, -1040, a + 10, if (a < 0) -85 else 235, a - 8, if (a < 0) -85 else 235), 12.0, 3.0)
            for (up in listOf(-930, -520, -140)) plate(IRON, mm(-160, up, 385, up, 385, up + 22, -160, up + 22), 9.0, 2.0)
        }
        // An upright handle on his side, and a pad for the forearm below it.
        val (x, y, z) = SHIELD_GRIP.at
        rod(BLACK, Vec3(x, y - 0.075, z), Vec3(x, y + 0.075, z), 14.0, 8)
        for (end in listOf(-0.070, 0.070)) rod(BLACK, Vec3(x, y + end, -0.100), Vec3(x, y + end, z), 9.0)
    }.build()
}

/** Where his left palm holds the shield, in the shield's frame. */
val SHIELD_GRIP = Frame(Vec3(-0.215, -0.170, -0.020), turnY(-25.0))
private const val SHIELD_FOOT = 1.05

/** The shield stands upright before the [gun] however he aims, and never sinks into the [ground]. */
fun shieldFrame(gun: Frame, ground: Double): Frame {
    val ahead = (gun.turn * Vec3.FORWARD).let { Vec3(it.x, 0.0, it.z).unit() }
    return Frame(Vec3(gun.at.x, maxOf(gun.at.y, ground + SHIELD_FOOT + 0.005), gun.at.z), Quat.aligning(Vec3.FORWARD, Vec3.UP, ahead, Vec3.UP))
}

/** The same man with his left hand on the handle of the [shield], given in the world. The pistol stays in his right hand alone. */
fun Pose.holdingShield(shield: Frame, placement: Placement = Placement()): Pose = copy().apply {
    reachHand(Side.LEFT, placement.frame.inverse() * shield * SHIELD_GRIP)
    curl(Side.LEFT, Digit.THUMB, 35.0)
    for (digit in Digit.entries.drop(1)) curl(Side.LEFT, digit, 65.0, 75.0, 45.0)
}

/**
 * Everything drawn of a foe but his gun: his clothes, what he carries, and the shield in his left hand while he has a [gun].
 * A man who lies has his things on the ground beside him. [ground] is how high that is. Whoever lets go of the gun lets go of the shield,
 * and then it is drawn by whoever knows where it fell.
 */
fun foeItems(kind: FoeKind, pose: Pose, placement: Placement = Placement(), gun: Frame? = null, ground: Double = placement.frame.at.y): List<Item> {
    val clothes = foeClothes(kind)
    val man = solve(pose, placement)
    if (kind != FoeKind.DHAALWALA || gun == null) return listOf(clothes.posed(pose, placement)) + foeLoads(kind).map { it.on(man, ground) }
    val shield = shieldFrame(gun, ground)
    return listOf(clothes.posed(pose.holdingShield(shield, placement), placement), SHIELD.at(shield))
}
