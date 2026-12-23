package app.sherdil.game.bake

import app.sherdil.actors.hold.tools.blockGun
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.firstnight.DEVICE
import app.sherdil.firstnight.Night
import app.sherdil.rules.Item
import app.sherdil.rules.Surface
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** Only items still on this floor at bake time. The renderer can hide a pickup by its original id. */
internal fun nightLoot(world: World): Map<Long, Geometry> = buildMap {
    val night = Night.of(world)
    for (item in world.items) {
        if (item.count <= 0 || (item.id == night.mission.cache && !night.cacheFound)) continue
        val decking = if (world.terrain.surface(item.pos) == Surface.WOOD) .015 else .0
        val floor = nightLevel(item.pos.y) + item.raised + decking
        val pickup = Pickup(item, floor)
        pickup.draw()
        if (pickup.mesh.size == 0) continue
        if (item.id in 301L..309L && decking > .0 && item.raised == .0 &&
            item.pos.x in 49.79..58.21 && item.pos.y in 92.29..99.71
        ) pickup.boardContact()
        put(item.id, pickup.mesh)
    }
}

private class Pickup(private val item: Item, private val floor: Double) {
    val mesh = Geometry(205)
    private fun add(x: Double, y: Double, z: Double, colour: Int) =
        mesh.vertex((item.pos.x + x).toFloat(), (floor + y).toFloat(), (item.pos.y + z).toFloat(), colour)

    /** Fade to the board tint in this pickup's own draw, so taking it removes the contact.
     * The 1.4 mm lift clears the decking while keeping the same plank grain and moving shadow. */
    fun boardContact() {
        val box = mesh.bounds()
        val x = box[0] - item.pos.x + .015
        val z = box[2] - item.pos.y + .006
        val rx = 1.28 * box[3] + .032
        val rz = 1.28 * box[5] + .032
        val centre = add(x, .0014, z, 0x301C10)
        for (i in 0..11) {
            val angle = i * PI / 6
            add(x + rx * cos(angle), .0014, z + rz * sin(angle), 0x7B5A3D)
        }
        for (i in 0..11) mesh.face(centre, centre + 1 + (i + 1) % 12, centre + 1 + i)
    }

    // Four corners for a box, eight for curved containers. The underside rests on the ground.
    private fun piece(
        y: Double, width: Double, height: Double, depth: Double, tint: Int,
        x: Double = .0, z: Double = .0, taper: Double = 1.0, sides: Int = 4,
    ) {
        val first = mesh.size
        for (row in 0..1) {
            val radius = if (row == 0) .5 else .5 * taper
            for (i in 0 until sides) {
                val angle = 2 * PI * i / sides
                val a = if (sides == 4) (if (i == 0 || i == 3) -1.0 else 1.0) else cos(angle)
                val b = if (sides == 4) (if (i < 2) -1.0 else 1.0) else sin(angle)
                val light = .66 + .38 * row - .12 * a - .05 * b
                fun channel(k: Int) = (((tint shr k and 255) * light).toInt().coerceIn(0, 255)) shl k
                add(x + width * radius * a, y + row * height, z + depth * radius * b, channel(16) or channel(8) or channel(0))
            }
        }
        for (i in 0 until sides) {
            val a = first + i
            val b = first + (i + 1) % sides
            mesh.face(a, a + sides, b)
            mesh.face(b, a + sides, b + sides)
        }
        val top = first + sides
        for (i in 1 until sides - 1) mesh.face(top, top + i + 1, top + i)
    }

    private val olive = 0x68704C
    private val canvas = 0x93805A
    private val leather = 0x493926
    private val steel = 0x494F4F

    /** Folded upright on the broad waist belt. The two padded shoulder loops frame open air. */
    private fun vest() {
        piece(.0, .462, .19, .246, 0x515842, taper = .94)
        piece(.18, .443, .153, .23, olive, taper = .72)
        piece(.061, .495, .085, .232, 0x414936)
        for (side in listOf(-1, 1)) {
            val x = side * .118
            piece(.294, .107, .134, .176, 0x555D41, x, taper = .87)
            piece(.423, .098, .041, .165, olive, x, taper = .65)
            piece(.331, .078, .049, .036, canvas, x, -.081)
            piece(.345, .084, .017, .041, steel, x, -.082)
        }
        // Broad flap, small webbing pull and a sewn identification patch facing the door.
        for (x in listOf(-.132, .0, .132)) {
            piece(.032, .119, .128, .088, 0x596045, x, -.136, taper = .94)
            piece(.131, .122, .054, .096, 0x85805A, x, -.136, taper = .90)
            piece(.09, .026, .067, .016, leather, x, -.18)
        }
        piece(.221, .178, .061, .039, 0x3C4231, z = -.101)
        piece(.232, .148, .039, .012, 0xC2AD79, z = -.12)
    }

    private fun helmet() {
        piece(.0, .281, .064, .30, leather, sides = 12)
        piece(.06, .37, .024, .395, 0x414537, taper = .95, sides = 12)
        piece(.084, .347, .096, .37, olive, taper = .83, sides = 12)
        piece(.18, .288, .068, .307, olive, taper = .43, sides = 12)
        piece(.099, .346, .036, .369, 0x4D5239, taper = .95, sides = 12)
        for (x in listOf(-.141, .141)) {
            piece(.012, .043, .11, .067, 0x554B31, x)
            piece(.026, .049, .025, .073, steel, x)
        }
    }

    private fun ammunition(type: String) {
        // A small pistol reload is a flat waxed-canvas packet. A full tin
        // here used to hide a crouching soldier's shin at the snowbank.
        if (type == "ammo_9mm_ball" && item.count <= 20) {
            piece(.0, .27, .041, .154, leather, taper = .94)
            piece(.039, .259, .012, .148, canvas, taper = .94)
            piece(.048, .158, .008, .115, 0x3B392D)
            for (side in listOf(-1, 1)) {
                piece(.008, .031, .05, .16, olive, side * .10)
                piece(.055, .035, .01, .03, 0xCCC2A5, side * .10, -.031)
                for (x in listOf(.019, .055)) {
                    piece(.054, .021, .022, .065, 0xDFB253, side * x)
                    piece(.055, .017, .018, .018, 0xBA7843, side * x, -.039, taper = .75)
                }
            }
            return
        }
        val label = when {
            type.endsWith("subsonic") -> 0x80ABB2
            type.startsWith("ammo_9mm") -> 0xD4C5A1
            type.startsWith("ammo_7.62") -> 0xC6814E
            else -> 0xD7BA75
        }
        piece(.0, .418, .166, .226, 0x596044)
        piece(.164, .437, .048, .243, 0x383F35)
        piece(.065, .174, .062, .014, label, z = -.116)
        for (x in listOf(-.149, .149)) {
            piece(.014, .041, .205, .251, steel, x)
            piece(.137, .055, .064, .03, 0xA6996E, x, -.13)
        }
        piece(.21, .202, .026, .071, 0x34342D, z = -.04)
        for (x in listOf(-.062, .0, .062)) {
            piece(.232, .026, .043, .026, 0xE1B552, x, -.04)
            piece(.275, .021, .021, .021, 0xB97947, x, -.04, taper = .16)
        }
    }

    /** Rubber feet, protective ribs and an amber instrument panel under the carrying bar. */
    private fun equipmentCase() {
        piece(.0, .455, .04, .254, 0x2E3431)
        piece(.037, .449, .179, .244, 0x585C4A)
        piece(.211, .463, .047, .258, 0x353C38)
        for (side in listOf(-1, 1)) {
            val x = side * .183
            piece(.028, .046, .235, .266, 0x353632, x)
            piece(.172, .051, .06, .036, 0x9F9B80, x, -.13)
            piece(.21, .024, .036, .014, 0x5F605C, x, -.148)
            piece(.25, .032, .115, .042, steel, side * .092)
        }
        piece(.343, .225, .046, .061, 0x292D2A)
        piece(.341, .143, .051, .065, 0x937454)
        piece(.066, .255, .124, .038, 0x272E2E, z = -.126)
        piece(.083, .207, .092, .011, 0xFFAB38, z = -.148)
        for (x in listOf(-.034, .034)) piece(.082, .009, .094, .01, steel, x, -.154)
    }

    fun draw() {
        val linen = 0xE3D9BE
        val type = item.itemId
        when {
            item.gun != null -> droppedGun(requireNotNull(item.gun).weapon)
            type.startsWith("ammo_") -> ammunition(type)
            type == "vest1" -> vest()
            type == "helmet1" -> helmet()
            type == DEVICE -> equipmentCase()
            type == "pack1" -> {
                val height = .23
                piece(.0, .43, height, .52, canvas, taper = .91)
                for (side in listOf(-1, 1)) {
                    piece(height, .066, .021, .48, leather, .135 * side, -.036)
                    piece(height + .021, .073, .013, .042, 0xBAA478, .135 * side, .12)
                }
                piece(height, .18, .046, .26, olive)
            }
            type == "bandage" || type == "firstaid" -> {
                val kit = type == "firstaid"
                val height = if (kit) .14 else .08
                val mark = if (kit) linen else 0x46796A
                piece(.0, if (kit) .32 else .21, height, .21, if (kit) 0x527266 else linen, taper = .92)
                piece(height, .13, .005, .043, mark)
                piece(height, .043, .006, .13, mark)
            }
            type == "chai" || type == "painkiller" -> {
                val flask = type == "chai"
                val height = if (flask) .265 else .106
                val w = if (flask) .133 else .081
                piece(.0, w, height, w, if (flask) 0xAC6434 else 0xB2823B, sides = 8)
                piece(height * .42, w + .006, height * .22, w + .006, linen, sides = 8)
                piece(height, w * .84, height * .20, w * .84, if (flask) steel else linen, sides = 8)
            }
            type == "smoke" || type == "frag" -> {
                val smoke = type == "smoke"
                val height = if (smoke) .155 else .097
                piece(.0, .104, height, .104, if (smoke) 0x718487 else olive, taper = if (smoke) 1.0 else .74, sides = 8)
                piece(height, .057, .038, .057, steel, sides = 8)
                piece(height + .038, .101, .011, .029, canvas, .019)
            }
            type == "att_suppressor" -> piece(.0, .22, .042, .042, steel)
        }
    }

    /** Lay the same actor weapon on its side, centre its bounds and seat the lowest corner. */
    private fun droppedGun(weapon: Weapon) {
        val parts = blockGun(weapon, Frame(Vec3.ZERO, turnY(-68.0) * turnZ(90.0)))
        val points = parts.map { part ->
            val p = part.mesh.places
            val m = part.palette
            List(part.mesh.vertices) { i ->
                fun axis(k: Int) = (m[k] * p[i * 3] + m[4 + k] * p[i * 3 + 1] + m[8 + k] * p[i * 3 + 2] + m[12 + k]).toDouble()
                Vec3(axis(0), axis(1), axis(2))
            }
        }
        val all = points.flatten()
        val x = (all.minOf { it.x } + all.maxOf { it.x }) / 2
        val z = (all.minOf { it.z } + all.maxOf { it.z }) / 2
        val y = all.minOf { it.y }
        for ((j, part) in parts.withIndex()) {
            val base = mesh.size
            for ((i, p) in points[j].withIndex()) {
                fun colour(k: Int): Int {
                    val c = part.mesh.colours[3 * i + k].toDouble().coerceIn(.0, 1.0)
                    return (255 * c.pow(1 / 2.2)).roundToInt()
                }
                add(p.x - x, p.y - y, p.z - z, (colour(0) shl 16) or (colour(1) shl 8) or colour(2))
            }
            for (indices in part.mesh.parts.values) for (i in indices.indices step 3) {
                mesh.face(base + indices[i], base + indices[i + 1], base + indices[i + 2])
            }
        }
    }
}
