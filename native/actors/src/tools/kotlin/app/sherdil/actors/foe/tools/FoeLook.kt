package app.sherdil.actors.foe.tools

import app.sherdil.actors.foe.Carried
import app.sherdil.actors.foe.Fall
import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.foe.FoeMoment
import app.sherdil.actors.foe.Yard
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.tools.blockGun
import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Cell
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.MeshBuilder
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.actors.rig.tools.draw
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.rig.tools.sheet
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.Cover
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.shootAt
import java.awt.image.BufferedImage
import java.io.File
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

private val EARTH = colour(0x6E6455)
private val WALL = colour(0x8A8378)
private const val WIDE = 290
private const val TALL = 230

/** What stands and lies round a man. Heights are in metres above sea level. */
class Ground(val height: (Vec2) -> Double = { 0.0 }, val cover: List<Cover> = emptyList())

/** Where the camera stands: degrees clockwise from his face, and degrees above the ground. */
private enum class View(val from: Double, val above: Double) { SIDE(90.0, 6.0), FRONT(0.0, 6.0), ABOVE(180.0, 88.0) }

/**
 * One motion as a sheet with the time on every frame: first from his right side, then from the front, then from above.
 * The cameras stand still, so everything that moves on the sheet really moves. With [follow] they go along with his feet, for a man who runs.
 * [motion] answers for the seconds from 0 on.
 */
fun film(name: String, seconds: Double, frames: Int = 12, ground: Ground = Ground(), follow: Boolean = false, motion: (Double) -> FoeMoment): File {
    require(frames >= 2) { "A motion needs two frames" }
    val times = List(frames) { seconds * it / (frames - 1) }
    val moments = times.map(motion)
    val shot = Shot(moments, ground, follow)
    val columns = minOf(6, frames)
    return sheet(name, columns, View.entries.flatMap { view ->
        val row = times.zip(moments) { time, moment -> Cell("%s %.2f s".format(view.name.lowercase(), time), shot.draw(moment, view)) }
        // Every view begins on a new line.
        row + List((columns - row.size % columns) % columns) { Cell("", BufferedImage(WIDE, TALL, row[0].image.type)) }
    })
}

/** The end of many motions side by side, each from above and behind its feet, with its name. */
fun ends(name: String, ends: List<Pair<String, FoeMoment>>, ground: Ground = Ground(), columns: Int = 6): File =
    sheet(name, minOf(columns, ends.size), ends.map { (label, moment) -> Cell(label, Shot(listOf(moment), ground).draw(moment, 215.0, 42.0)) })

/** Holds everything that these moments show in one picture. */
private class Shot(moments: List<FoeMoment>, private val ground: Ground, private val follow: Boolean = false) {
    private val start = moments[0].placement.feet
    private val heading = Math.toDegrees(moments[0].placement.heading)
    private val spots = moments.flatMap { moment ->
        val man = solve(moment.pose, moment.placement)
        val gun = moment.gun?.let { listOf(it.frame.at, it.frame * SOCKETS.getValue(it.weapon).muzzle) }.orEmpty()
        (Bone.entries.map { man[it].at } + gun).map { it - gone(moment) }
    }
    private val low = Vec3(spots.minOf { it.x }, spots.minOf { it.y }, spots.minOf { it.z })
    private val high = Vec3(spots.maxOf { it.x }, spots.maxOf { it.y }, spots.maxOf { it.z })
    private val middle = (low + high) * 0.5
    private val reach = maxOf(hypot(high.x - low.x, high.z - low.z), 1.6)
    private val patch = patch()

    /** The renderer's own ground lies at 0, so the scene comes down until its lowest ground touches that. */
    private val down = Vec3(0.0, -patch.minOf { it.y }, 0.0)
    private val stage: List<Item> = buildList {
        if (patch.any { it.y + down.y > 0.001 }) add(field().at(Frame(Vec3.ZERO)))
        for (piece in ground.cover) addAll(built(piece))
    }

    fun draw(moment: FoeMoment, view: View) = draw(moment, view.from, view.above)

    fun draw(moment: FoeMoment, from: Double, above: Double): BufferedImage {
        val placed = moment.placement.copy(feet = moment.placement.feet + down)
        val gun = moment.gun?.let { blockGun(it.weapon, Frame(it.frame.at + down, it.frame.turn)) }.orEmpty()
        val tall = maxOf(high.y - low.y, reach) + 0.6
        return draw(listOf(BODY.posed(moment.pose, placed)) + gun + stage, Camera.around(middle + down + gone(moment), from + heading, tall, max(above, clear(from) + 6)), WIDE, TALL)
    }

    /** How far the camera has gone along with him. */
    private fun gone(moment: FoeMoment) = if (follow) moment.placement.feet - start else Vec3.ZERO

    /** How steeply the ground rises toward the camera, in degrees. A camera inside the hill would see him from below. */
    private fun clear(from: Double): Double {
        val turn = Math.toRadians(from + heading)
        val rise = ground.height(Vec2(middle.x + 3 * sin(turn), middle.z - 3 * cos(turn))) - ground.height(Vec2(middle.x, middle.z))
        return Math.toDegrees(atan2(rise, 3.0))
    }

    private fun corner(i: Int, j: Int) = Vec2(middle.x + (i - HALF) * STEP, middle.z + (j - HALF) * STEP)
    private fun patch() = List(SIDE * SIDE) { i -> corner(i % SIDE, i / SIDE).let { Vec3(it.x, ground.height(it), it.y) } }

    private fun field() = MeshBuilder().apply {
        val points = patch.map { it + down }
        for (i in points.indices) {
            fun near(di: Int, dj: Int) = points[(i / SIDE + dj).coerceIn(0, SIDE - 1) * SIDE + (i % SIDE + di).coerceIn(0, SIDE - 1)]
            val normal = ((near(0, 1) - near(0, -1)) cross (near(1, 0) - near(-1, 0))).unit()
            vertex(points[i], normal, points[i].x, points[i].z, EARTH)
        }
        for (j in 0 until SIDE - 1) for (i in 0 until SIDE - 1) {
            val a = j * SIDE + i
            triangle(Surface.RUBBER, a, a + SIDE, a + 1)
            triangle(Surface.RUBBER, a + 1, a + SIDE, a + SIDE + 1)
        }
    }.build()

    /** A round piece is drawn as turned blocks that fill its circle. */
    private fun built(piece: Cover): List<Item> {
        val tall = piece.kind.height.metres
        fun put(x: Double, y: Double, w: Double, h: Double, turn: Quat = Quat.IDENTITY) =
            block(Vec3.ZERO, Vec3(w, tall, h), WALL).at(Frame(Vec3(x, ground.height(Vec2(x, y)) + down.y + tall / 2, y), turn))
        return when (val shape = piece.shape) {
            is Shape.Box -> listOf(put(shape.x + shape.w / 2, shape.y + shape.h / 2, shape.w, shape.h))
            is Shape.Circle -> (0..5).map { put(shape.x, shape.y, shape.r * 1.932, shape.r * 0.518, turnY(it * 30.0)) }
        }
    }

    private companion object {
        const val STEP = 0.1
        const val HALF = 30
        const val SIDE = 2 * HALF + 1
    }
}

/** A foe who is shot in the real world, drawn by [FoeBody]. He dies in the first tick. */
fun shot(kind: FoeKind = FoeKind.BANDOOKCHI, seconds: Double = 1.6): List<FoeMoment> {
    val world = World(
        seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 10,
        foes = listOf(Foe(1, kind, Vec2(30.0, 30.0), 100.0, Routine.Stand)),
    )
    val body = FoeBody(1)
    repeat(5) { Rules.EMPTY.step(world, Input()); body.observe(world) }
    val man = world.foes[0].also { it.hp = 1.0 }
    shootAt(world, world.soldier, Weapon.SNIPER, man, chance = 1.0)
    check(man.hp <= 0) { "He should be dead" }
    return List(ceil(seconds / DT).toInt()) {
        Rules.EMPTY.step(world, Input())
        body.observe(world)
        listOf(0.5, 1.0).map { fraction -> body.sample(fraction)!! }
    }.flatten()
}

/** A man at the middle of the map who stands and aims to the north. */
fun aiming(weapon: Weapon = Weapon.AK): FoeMoment {
    val held = hold(weapon, AT_EASE, crouch = 0.0, pitch = 0.0, bearing = 0.0)
    val placement = Placement(Vec3(30.0, 0.0, 30.0))
    return FoeMoment(held.pose, placement, Carried(weapon, placement.frame * held.gun))
}

/** The fall of [aiming], shot by nobody in particular. */
fun fall(seed: Long, ground: Ground = Ground()) =
    Fall(aiming(), Vec2(0.0, 0.0), Stance.STAND, null, Yard(ground.height, ground.cover, Size(60.0, 60.0)), seed)

private val LOOKS: Map<String, () -> Unit> = mapOf(
    "today" to { shot().let { take -> film("foe-today", 1.6) { take[(it * 60).toInt().coerceAtMost(take.lastIndex)] } } },
    "side" to { fall(9).let { film("foe-side", it.seconds) { t -> it.at(t) } } },
    "side ends" to { ends("foe-side-ends", (1L..12L).map { "seed $it" to fall(it).at(9.0) }) },
    "ends" to { ends("foe-ends", FoeKind.entries.map { it.name.lowercase() to shot(it).last() }) },
)

/** Draws the named looks, or all of them. */
fun main(args: Array<String>) {
    for (name in args.ifEmpty { LOOKS.keys.toTypedArray() }) requireNotNull(LOOKS[name]) { "No look called $name. There are ${LOOKS.keys}" }()
}
