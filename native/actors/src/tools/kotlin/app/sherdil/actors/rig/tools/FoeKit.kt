package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import app.sherdil.actors.rig.tools.Garment.*
import app.sherdil.rules.FoeKind
import kotlin.math.PI
import kotlin.math.sin

/** A foe's clothes and gear by kind, each known by his outline from afar. Work clothes in earth colours, without marks and without anything that belongs to an army or a faith. */
private class Kit(
    val jacket: Int, val trousers: Int, vararg val worn: Garment,
    /** How much bigger than other men he is, in metres of flesh and padding. */
    val bulk: Double = 0.0,
    val gear: MeshBuilder.() -> Unit = {}, val rigid: Map<Bone, Smith.() -> Unit> = emptyMap(),
)

private val IRON = Finish(Surface.METAL, 0x44474a)
private val BLACK = Finish(Surface.RUBBER, 0x202223)
private val PAINT = Finish(Surface.RUBBER, 0x34373a)
private val GREY = Finish(Surface.RUBBER, 0x3b403a)
private val ROUNDS = Finish(Surface.METAL, 0x7d6230)
private val GLASS = Finish(Surface.GLASS, 0x18222b)
/** Brighter than white, so it glows also in shade. */
private val FLAME = Finish(Surface.SKIN, Vec3(6.0, 3.4, 1.0))
private val LEATHER = Trim(Surface.GLOVE, Follows.JACKET, colour(0x2e241a))
private val BAND = Trim(Surface.WEBBING, Follows.JACKET, colour(0x45402f))

/** Over one shoulder and round to the other hip. [side] 1 lays it on his right shoulder. */
private fun across(side: Double, above: Double, bulk: Double = 0.0) = JACKET.drape(through(listOf(
    Vec3(-0.175, 0.960, -0.060), Vec3(-0.130, 1.040, -0.115), Vec3(-0.040, 1.180, -0.140), Vec3(0.050, 1.320, -0.130), Vec3(0.098, 1.420, -0.060), Vec3(0.104, 1.440, 0.020),
    Vec3(0.080, 1.380, 0.120), Vec3(0.000, 1.240, 0.140), Vec3(-0.100, 1.080, 0.120), Vec3(-0.175, 0.960, 0.060),
).map { Vec3(it.x * side, it.y, it.z) }, 6), above).let { (path, out) -> path.indices.map { path[it] + out[it] * (bulk * padded(path[it])) } to out }.let { (path, out) ->
    // Its own weight pulls it straight over pockets and folds.
    path.eased(10).mapIndexed { i, p -> p + out[i].unit() * maxOf(0.0, above + bulk * padded(p) - JACKET.at(p)) }.eased(2) to out.eased(20).map { it.unit() }
}

/** Where a bigger man is bigger: on trunk and thighs, not at the neck. */
private fun padded(p: Vec3) = smooth(1.46, 1.38, p.y) * smooth(0.40, 0.62, p.y)

private fun MeshBuilder.sling(trim: Trim, side: Double, wide: Double, above: Double = 0.002) = across(side, above).let { (path, out) -> strap(trim, path, out, wide, 0.004) }

private fun MeshBuilder.belt(trim: Trim, height: Double, above: Double) {
    val round = (0..28).map { i -> (2 * PI * i / 28).let { Vec3(0.20 * sin(it), height, -0.15 * kotlin.math.cos(it)) } }
    JACKET.drape(round, above).let { (path, out) -> strap(trim, path, out, 0.048, 0.004) }
}

private fun spot(x: Double, y: Double, z: Double, turn: Quat = Quat.IDENTITY) = Frame(Vec3(x, y, z), turn)

private val KITS: Map<FoeKind, Kit> = mapOf(
    FoeKind.PEHREDAR to Kit(0x4a443c, 0x37332c, COAT, WOOL_CAP, SHORT_SCARF, rigid = mapOf(Bone.PELVIS to {
        // A storm lantern hangs on a hook at his left hip.
        on(spot(-0.315, 0.0, -0.030)) {
            val down = Vec3(0.0, 1.0, 0.0)
            turned(IRON, Vec3(0.0, 0.640, 0.0), 0.0 to 62.0, 34.0 to 62.0, 46.0 to 44.0, axis = down)
            turned(FLAME, Vec3(0.0, 0.684, 0.0), 0.0 to 40.0, 40.0 to 52.0, 80.0 to 40.0, axis = down)
            turned(IRON, Vec3(0.0, 0.764, 0.0), 0.0 to 52.0, 14.0 to 52.0, 44.0 to 26.0, 62.0 to 26.0, axis = down)
            for (z in listOf(-0.058, 0.058)) rod(IRON, Vec3(0.0, 0.660, z), Vec3(0.0, 0.800, z), 4.0)
            for (z in listOf(-0.050, 0.050)) rod(IRON, Vec3(0.0, 0.800, z), Vec3(0.0, 0.910, z * 0.3), 3.5)
            rod(IRON, Vec3(0.0, 0.905, 0.0), Vec3(0.110, 0.930, 0.0), 5.0)
        }
    })),
    FoeKind.BANDOOKCHI to Kit(0x50452f, 0x3d3629, CHEST_RIG, SHORT_SCARF),
    FoeKind.DHAAVA to Kit(0x3c352c, 0x2c2822, BALACLAVA, HOOD_DOWN, bulk = -0.006),
    FoeKind.GOLABAAZ to Kit(0x564a38, 0x3d382f, SATCHEL, WOOL_CAP, gear = {
        sling(BAND, 1.0, 0.065)
        // Grenades ride on the strap across his chest.
        val (path, out) = across(1.0, 0.030)
        for (k in listOf(10, 16, 22)) {
            val lean = (path[k + 1] - path[k - 1]).unit()
            val spin = Quat.aligning(Vec3.FORWARD, Vec3.UP, lean, out[k])
            grenade(path[k], spin)
        }
    }),
    FoeKind.MACHINEGUN to Kit(0x47423a, 0x35322d, WOOL_CAP, WIDE_SCARF, bulk = BIG, gear = { bandolier(1.0) }),
    FoeKind.NISHANCHI to Kit(0x3a3427, 0x2e2920, CLOAK, RAGGED_HOOD, WOOL_CAP, SHORT_SCARF),
    FoeKind.DHAALWALA to Kit(0x403a32, 0x302c26, PLAIN_HELMET, WAISTCOAT, SHORT_SCARF),
    FoeKind.RADIOWALA to Kit(0x4a4030, 0x38322a, SHORT_SCARF, gear = {
        for (side in listOf(1.0, -1.0)) {
            val line = listOf(Vec3(0.105, 1.10, -0.13), Vec3(0.105, 1.25, -0.13), Vec3(0.098, 1.40, -0.07), Vec3(0.098, 1.445, 0.01), Vec3(0.095, 1.40, 0.10), Vec3(0.100, 1.30, 0.13))
            JACKET.drape(through(line.map { Vec3(it.x * side, it.y, it.z) }, 5), 0.002).let { (path, out) -> strap(BAND, path, out, 0.050, 0.010) }
        }
    }, rigid = mapOf(Bone.CHEST to {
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
            // The whip leans back and bows under its own weight.
            val whip = through(listOf(Vec3(0.120, 0.48, 0.0), Vec3(0.125, 0.90, 0.030), Vec3(0.130, 1.30, 0.130), Vec3(0.135, 1.62, 0.300)), 3)
            turned(BLACK, whip[0], 0.0 to 16.0, 90.0 to 13.0, 110.0 to 8.0, axis = Vec3.UP, sides = 8)
            for ((a, b) in whip.zipWithNext()) rod(BLACK, a, b, 11.0, 5)
        }
    }, Bone.HEAD to {
        for (x in listOf(-1.0, 1.0)) turned(BLACK, Vec3(x * 0.078, 1.600, 0.012), 0.0 to 40.0, 24.0 to 38.0, 32.0 to 26.0, axis = Vec3(x, 0.0, 0.0))
        rod(BLACK, Vec3(-0.095, 1.590, -0.020), Vec3(-0.045, 1.548, -0.115), 4.0)
        turned(BLACK, Vec3(-0.050, 1.548, -0.112), 0.0 to 9.0, 22.0 to 9.0, axis = Vec3.RIGHT, sides = 8)
    })),
    FoeKind.TOPWALA to Kit(0x554b3b, 0x3f3a31, WAISTCOAT, SLACK_CAP, SHORT_SCARF, gear = { sling(BAND, -1.0, 0.050, 0.036) }, rigid = mapOf(Bone.CHEST to {
        // The tube of the mortar rides slantwise on his back.
        val along = Vec3(0.50, 0.87, 0.0).unit()
        turned(GREY, Vec3(0.0, 1.22, 0.214) - along * 0.52, 0.0 to 40.0, 20.0 to 58.0, 90.0 to 58.0, 100.0 to 50.0, 1000.0 to 50.0, 1000.0 to 56.0, 1040.0 to 56.0, 1040.0 to 42.0, 700.0 to 42.0, axis = along)
        for (k in listOf(0.22, 0.80)) turned(BLACK, Vec3(0.0, 1.22, 0.214) + along * (k - 0.52), 0.0 to 55.0, 35.0 to 55.0, axis = along)
    })),
    FoeKind.DRONEWALA to Kit(0x40392f, 0x322d26, HOOD_DOWN, gear = {
        for (side in listOf(1.0, -1.0)) {
            val line = listOf(Vec3(0.090, 1.12, -0.13), Vec3(0.095, 1.28, -0.13), Vec3(0.098, 1.41, -0.06), Vec3(0.098, 1.445, 0.02), Vec3(0.060, 1.40, 0.11), Vec3(0.0, 1.30, 0.13))
            JACKET.drape(through(line.map { Vec3(it.x * side, it.y, it.z) }, 5), 0.002).let { (path, out) -> strap(BAND, path, out, 0.035, 0.004) }
        }
    }, rigid = mapOf(Bone.CHEST to {
        // The control tablet lies on a tray before his chest, its two horns up.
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
    })),
    FoeKind.SARDAR to Kit(0x3a2f25, 0x2f2a24, TUNIC, WIDE_SCARF, gear = { belt(LEATHER, 0.985, 0.014); sling(LEATHER, 1.0, 0.030, 0.010) }, rigid = mapOf(
        Bone.CHEST to {
            for (x in listOf(-0.036, 0.036)) {
                turned(BLACK, Vec3(x, 1.285, -0.178), 0.0 to 21.0, 60.0 to 24.0, 74.0 to 34.0, 150.0 to 36.0, axis = Vec3(0.0, -1.0, -0.12).unit())
                turned(GLASS, Vec3(x, 1.285, -0.178) + Vec3(0.0, -1.0, -0.12).unit() * 0.148, 0.0 to 30.0, 4.0 to 30.0, axis = Vec3(0.0, -1.0, -0.12).unit())
            }
            rod(BLACK, Vec3(-0.040, 1.235, -0.184), Vec3(0.040, 1.235, -0.184), 16.0, 8)
        },
        Bone.PELVIS to {
            // A flat case for maps at his left hip.
            on(spot(-0.262, 0.0, 0.030)) { plate(Finish(Surface.GLOVE, 0x3a2c1e), mm(-120, 700, 110, 700, 110, 930, -120, 930), 28.0, 10.0) }
        },
    )),
    FoeKind.BHAARI to Kit(0x35312b, 0x2b2824, PLATES, GUARDS, HEAVY_HELMET, FACE_SHIELD, WINDOW, bulk = 0.016, rigid = mapOf(Bone.HEAD to {
        for (x in listOf(-1.0, 1.0)) turned(IRON, Vec3(x * 0.150, 1.620, 0.000), 0.0 to 24.0, 28.0 to 22.0, axis = Vec3(x, 0.0, 0.0))
    })),
)

private fun MeshBuilder.grenade(at: Vec3, turn: Quat) {
    val iron = Trim(Surface.RUBBER, Follows.JACKET, colour(0x33382c))
    val along = turn * Vec3.FORWARD
    val out = turn * Vec3.UP
    // A round body of three rings, then the neck and its lever.
    val rings = listOf(-0.042 to 0.016, -0.026 to 0.033, 0.0 to 0.038, 0.026 to 0.031, 0.042 to 0.015, 0.064 to 0.013)
    for ((a, b) in rings.zipWithNext()) cord(iron, listOf(at + along * a.first, at + along * b.first), listOf(out, out), (a.second + b.second) / 2, 8)
    strap(iron, listOf(at + along * 0.062 + out * 0.012, at + along * 0.030 + out * 0.032, at - along * 0.01 + out * 0.040), listOf(out, out, out), 0.012, 0.003)
}

/** A belt of rounds from one shoulder to the other hip, each round lying across it. */
private fun MeshBuilder.bandolier(side: Double) {
    val brass = Trim(Surface.METAL, Follows.JACKET, ROUNDS.colour)
    val (path, out) = across(side, 0.004, BIG)
    strap(BAND, path, out, 0.052, 0.005)
    val run = path.zipWithNext().runningFold(0.0) { sum, (a, b) -> sum + (b - a).length }
    var next = 0.012
    for (i in 1 until path.size) while (next < run[i]) {
        val t = (next - run[i - 1]) / (run[i] - run[i - 1])
        val at = mix(path[i - 1], path[i], t)
        val face = mix(out[i - 1], out[i], t).unit()
        val cross = (face cross (path[i] - path[i - 1])).unit()
        lug(brass, at - cross * 0.038 + face * 0.007, at + cross * 0.040 + face * 0.007, face, listOf(-0.0075 to 0.0, 0.0075 to 0.0, 0.004 to 0.010, -0.004 to 0.010))
        next += 0.024
    }
}

/** The same cloth in one plain colour, on a body [bulk] metres bigger all round. Neck, hands and feet stay as they are. */
private fun Mesh.cloth(hex: Int, bulk: Double): Mesh {
    val dye = colour(hex)
    val grown = FloatArray(places.size)
    for (i in 0 until vertices) {
        val p = Vec3(places[i * 3].toDouble(), places[i * 3 + 1].toDouble(), places[i * 3 + 2].toDouble())
        val arm = BOUND[upperArm(if (p.x < 0) Side.LEFT else Side.RIGHT)].inverse() * p
        val more = bulk * padded(p) * smooth(0.46, 0.28, -arm.y)
        for (axis in 0..2) grown[i * 3 + axis] = places[i * 3 + axis] + (more * normals[i * 3 + axis]).toFloat()
    }
    val tint = FloatArray(colours.size) { (colours[it] * dye.axis(it % 3)).toFloat() }
    return Mesh(grown, normals, uvs, tint, joints, weights, parts)
}

/** The machine-gunner is a big man in a padded jacket. */
private const val BIG = 0.045
private val HEADWEAR = setOf(WOOL_CAP, SLACK_CAP, PLAIN_HELMET, HEAVY_HELMET)
private val SCARVES = setOf(SCARF, SHORT_SCARF, WIDE_SCARF)
private val WORK_JACKET_MESH by lazy { sculpted(listOf(WORK_JACKET_PIECE)) }
private val WORK_TROUSERS_MESH by lazy { sculpted(listOf(WORK_TROUSERS_PIECE)) }
private val COMMON = PARTS.filterKeys { it.startsWith("boot") || it.startsWith("glove") }.values

private fun dressed(kit: Kit): Mesh {
    val coated = COAT in kit.worn || TUNIC in kit.worn
    // Skin and hair under a cap, a mask or cloth are never seen.
    val hidden = listOfNotNull(MASK.takeIf { BALACLAVA in kit.worn }, JACKET)
    // The chin moves over a scarf, so the skin goes on well below its edge.
    val scarf = kit.worn.any { it in SCARVES }
    val head = PARTS.getValue("head").without { p -> hidden.minOf { it.at(p) } < -0.002 || scarf && SCARF_FIELD.at(p) < -0.002 && p.y < 1.455 || kit.worn.any { it in HEADWEAR } && p.y > 1.665 - 0.10 * (p.z + 0.09) && HAIR.at(p) < 0.010 }
    val parts = COMMON + head + WORK_TROUSERS_MESH.cloth(kit.trousers, kit.bulk * 0.6) +
        listOfNotNull(WORK_JACKET_MESH.takeIf { !coated }?.cloth(kit.jacket, kit.bulk)) + kit.worn.map { it.mesh } +
        MeshBuilder().apply(kit.gear).build() + kit.rigid.map { (bone, work) -> Smith(true, bone.joint).apply(work).build() }
    return merged(parts.filter { it.triangles > 0 })
}

private val FIRM = setOf(CHEST_RIG, WAISTCOAT, PLATES, GUARDS)

/** The parts of it that a man who lies on them cannot press flat, for the table in Bulk.kt. */
fun foeFirm(kind: FoeKind): List<Mesh> = KITS.getValue(kind).let { kit ->
    val loads = if (kind == FoeKind.RADIOWALA || kind == FoeKind.TOPWALA) kit.rigid.map { (bone, work) -> Smith(true, bone.joint).apply(work).build() } else emptyList()
    listOf(WORK_JACKET_MESH.cloth(kit.jacket, kit.bulk), WORK_TROUSERS_MESH.cloth(kit.trousers, kit.bulk * 0.6), MeshBuilder().apply(kit.gear).build()) + kit.worn.filter { it in FIRM }.map { it.mesh } + loads
}

private val WARDROBE = FoeKind.entries.associateWith { lazy { dressed(KITS.getValue(it)) } }

/** A man in a jacket and trousers with nothing on his head and nothing on his back, to compare them with. */
val PLAIN_MAN: Mesh by lazy { dressed(Kit(0x50452f, 0x3d3629)) }

/** What a foe of this kind wears and carries on his body, as one mesh on the common skeleton. */
fun foeClothes(kind: FoeKind): Mesh = WARDROBE.getValue(kind).value

/**
 * The tall shield in the frame of the pistol fired round its edge: the corner at his right is cut away for hand and barrel,
 * and he looks through a slit. It stands upright however he aims.
 */
val SHIELD: Mesh by lazy {
    Smith(true).apply {
        on(Frame(Vec3(0.0, 0.0, -0.100), turnY(90.0))) {
            plate(PAINT, mm(400, -1050, -175, -1050, -175, -75, 48, -75, 60, 240, 90, 270, 370, 270, 400, 240), 5.0, 2.0)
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

/** Everything drawn of a foe but his gun: his clothes, and the shield in his left hand while he holds a [gun]. */
fun foeItems(kind: FoeKind, pose: Pose, placement: Placement = Placement(), gun: Frame? = null): List<Item> {
    val clothes = foeClothes(kind)
    if (kind != FoeKind.DHAALWALA || gun == null) return listOf(clothes.posed(pose, placement))
    val shield = shieldFrame(gun, placement.frame.at.y)
    return listOf(clothes.posed(pose.holdingShield(shield, placement), placement), SHIELD.at(shield))
}
