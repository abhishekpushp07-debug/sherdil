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
        if (pickup.mesh.size > 0) put(item.id, pickup.mesh)
    }
}

private class Pickup(private val item: Item, private val floor: Double) {
    val mesh = Geometry(205)
    private fun add(x: Double, y: Double, z: Double, colour: Int) =
        mesh.vertex((item.pos.x + x).toFloat(), (floor + y).toFloat(), (item.pos.y + z).toFloat(), colour)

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

    fun draw() {
        val olive = 0x68704C
        val canvas = 0x93805A
        val leather = 0x493926
        val steel = 0x494F4F
        val linen = 0xE3D9BE
        val type = item.itemId
        when {
            item.gun != null -> droppedGun(requireNotNull(item.gun).weapon)
            type.startsWith("ammo_") -> {
                piece(.0, .32, .137, .18, olive)
                piece(.137, .33, .032, .193, 0x424837)
                piece(.169, .13, .006, .077, if (type.endsWith("subsonic")) 0x80ABB2 else 0xD7BA75)
                for (x in listOf(-.11, .11)) piece(.136, .022, .042, .194, steel, x)
            }
            type == "vest1" || type == "pack1" -> {
                val pack = type == "pack1"
                val height = if (pack) .23 else .096
                piece(.0, .43, height, .52, if (pack) canvas else olive, taper = .91)
                for (side in listOf(-1, 1)) {
                    piece(height, .066, .021, if (pack) .48 else .60, leather, .135 * side, -.036)
                    piece(height + .021, .073, .013, .042, 0xBAA478, .135 * side, .12)
                }
                piece(height, .18, .046, .26, if (pack) olive else canvas)
            }
            type == "helmet1" -> {
                piece(.0, .31, .032, .34, leather, sides = 10)
                piece(.032, .30, .092, .33, olive, taper = .84, sides = 10)
                piece(.124, .252, .066, .277, olive, taper = .52, sides = 10)
            }
            type == DEVICE -> {
                piece(.0, .31, .11, .19, 0x4C5C42, taper = .94)
                for (side in listOf(-.09, .09)) piece(.108, .024, .015, .19, canvas, side)
                piece(.11, .083, .006, .06, 0xD0B765)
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
