package app.sherdil.actors.foe.tools

import app.sherdil.actors.foe.Carried
import app.sherdil.actors.foe.Fall
import app.sherdil.actors.foe.Deed
import app.sherdil.actors.foe.Doing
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
import app.sherdil.rules.Cause
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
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
import kotlin.math.roundToInt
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
        seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 100,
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

/** So high is a man on a phone at twenty metres, in pixels of 720, and so many times larger every pixel is shown. */
private const val FAR_PIXELS = 45
private const val LARGER = 4

/** Moments as the player sees them from behind the soldier: small, from a little above, every pixel drawn large. */
fun small(name: String, columns: Int, moments: List<Pair<String, FoeMoment>>): File = sheet(name, columns, moments.map { (label, moment) ->
    val (w, h) = 70 to 70
    val items = listOf(BODY.posed(moment.pose, moment.placement)) + moment.gun?.let { blockGun(it.weapon, it.frame) }.orEmpty()
    val image = draw(items, Camera.around(moment.placement.feet + Vec3(0.0, 0.95, 0.0), 180.0, 1.75 * h / FAR_PIXELS, 12.0), w, h)
    val large = BufferedImage(w * LARGER, h * LARGER, image.type)
    for (y in 0 until h * LARGER) for (x in 0 until w * LARGER) large.setRGB(x, y, image.getRGB(x / LARGER, y / LARGER))
    Cell(label, large)
})

/** Twelve men who only watch, and the same men when they aim. */
private fun crowd(kinds: List<Weapon>): List<Pair<String, FoeMoment>> = listOf(Deed.WATCH, Deed.AIM).flatMap { deed ->
    (1L..12L).map { id ->
        val weapon = kinds[(id % kinds.size).toInt()]
        "$id ${weapon.name.lowercase()}" to staged(weapon, 0.1, 1.0, { Doing(deed, 0, 1, Vec3(30.0, 1.6, 50.0).takeIf { deed == Deed.AIM }, weapon) }, id) { emptyList() }(0.0)
    }
}

/** One warning, from the tick before it on. */
private fun raise(weapon: Weapon, id: Long) =
    staged(weapon, 0.7, 1.0, { tick -> if (tick < 32) Doing(Deed.WATCH, 0, weapon = weapon) else Doing(Deed.AIM, 32, 15, Vec3(30.0, 1.6, 50.0), weapon) }, id) { emptyList() }

/**
 * A foe who faces south and does one thing, with the shots and hits that [events] puts into each tick. The rules under it stand still.
 * It answers for the seconds from [from] on, 60 pictures a second.
 */
fun staged(
    weapon: Weapon, seconds: Double, from: Double = 0.5, doing: (Long) -> Doing = { Doing(Deed.AIM, 0, 1, Vec3(30.0, 1.6, 50.0), weapon) }, id: Long = 1,
    cover: List<Cover> = emptyList(), stance: (Long) -> Stance = { Stance.STAND }, events: (Int) -> List<Event>,
): (Double) -> FoeMoment {
    val world = World(
        seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 100, cover = cover,
        foes = listOf(Foe(id, FoeKind.BANDOOKCHI, Vec2(30.0, 30.0), 100.0, Routine.Stand).also { it.heading = Math.PI }),
    )
    val body = FoeBody(id)
    val start = (from / DT).toInt()
    val take = (-start..ceil(seconds / DT).toInt()).flatMap { tick ->
        world.foes[0].stance = stance(world.tick + 1)
        Rules.EMPTY.with(Stage.FIRE) { it.events += events(tick) }.step(world, Input())
        body.observe(world, doing(world.tick))
        listOf(body.sample(0.5)!!, body.sample(1.0)!!)
    }.drop(start * 2 + 1)
    return { time -> take[(time * 60).roundToInt().coerceIn(take.indices)] }
}

private fun burst(weapon: Weapon, vararg ticks: Int) = staged(weapon, 0.5) { tick ->
    if (tick in ticks) listOf(Event.Shot(1, weapon, Vec2(30.0, 30.0), Vec2(30.0, 50.0), 0)) else emptyList()
}

private fun struck(from: Vec2, deed: Deed, vararg ticks: Int) = staged(Weapon.AK, 0.8, doing = { Doing(deed, 0, 1, null, Weapon.AK) }) { tick ->
    if (tick in ticks) listOf(Event.Hit(0, 1, Vec2(30.0, 30.0), 34.0, Cause.BULLET, from, Weapon.INSAS, null, false)) else emptyList()
}

/** Sandbags half a metre before his face. */
private val BAGS = listOf(Cover(500, CoverKind.SANDBAG_WALL, Shape.Box(28.5, 30.5, 3.0, 0.6), 1.0))

/** He crouches behind the bags, rises for a warning, and goes down again. */
private fun rising(weapon: Weapon, id: Long) = staged(
    weapon, 2.0, 1.0, { tick -> if (tick !in 35..62) Doing(Deed.WATCH, 0, target = Vec3(30.0, 1.6, 50.0), weapon = weapon) else Doing(Deed.AIM, 35, 15, Vec3(30.0, 1.6, 50.0), weapon) },
    id, BAGS, { if (it in 35..62) Stance.STAND else Stance.CROUCH },
) { emptyList() }

/**
 * A foe who gives up as the rules let him: on the first tick his gun lies at his feet, and [tied] seconds later he is tied.
 * [doing] is what he did until then. It answers for the seconds from there on.
 */
fun captive(kind: FoeKind = FoeKind.BANDOOKCHI, seconds: Double, tied: Double = 100.0, id: Long = 1, deed: Deed = Deed.AIM, stance: Stance = Stance.STAND): (Double) -> FoeMoment {
    val place = Vec2(30.0, 30.0)
    val foe = Foe(id, kind, place, 100.0, Routine.Stand).also { it.heading = Math.PI; it.stance = stance }
    val world = World(seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 10, foes = listOf(foe))
    val body = FoeBody(id)
    val bound = (tied / DT).roundToInt()
    val take = (-30..ceil(seconds / DT).toInt()).flatMap { tick ->
        Rules.EMPTY.with(Stage.FIRE) {
            if (tick == 1) {
                foe.surrendered = true
                foe.stance = Stance.STAND
                world.addItem(kind.drops.id, place, gun = world.newGun(kind.drops))
            }
            if (tick == bound) world.foes -= foe
        }.step(world, Input())
        body.observe(world, when {
            tick < 1 -> Doing(deed, 0, 1, Vec3(30.0, 1.6, 50.0), kind.weapon)
            tick < bound -> Doing(Deed.SURRENDER, 0, weapon = null)
            else -> Doing(Deed.TIED, 0, weapon = null, place = Placement(Vec3(place.x, 0.0, place.y), foe.heading))
        })
        listOf(body.sample(0.5)!!, body.sample(1.0)!!)
    }.drop(30 * 2 + 1)
    return { time -> take[(time * 60).roundToInt().coerceIn(take.indices)] }
}

/** Men side by side as the soldier sees them, each so many pixels high, and the same drawn four times larger under it. */
private fun outline(tall: Int) {
    val men = listOf(
        "aims" to aimed(Deed.AIM), "watches" to aimed(Deed.WATCH), "crouches" to captive(FoeKind.BANDOOKCHI, 1.0, deed = Deed.WATCH, stance = Stance.CROUCH)(0.0), "aims low" to captive(FoeKind.BANDOOKCHI, 1.0, stance = Stance.CROUCH)(0.0),
        "gives up 0.3" to captive(seconds = 1.0)(0.3), "0.6" to captive(seconds = 1.0)(0.6), "stands" to captive(seconds = 2.0)(2.0), "pistol man" to captive(FoeKind.PEHREDAR, 2.0, id = 4)(2.0), "tied" to captive(seconds = 6.0, tied = 2.0)(6.0), "another" to captive(seconds = 6.0, tied = 2.0, id = 3)(6.0),
    )
    sheet("foe-yield-far-$tall", men.size, men.map { (name, man) ->
        val items = listOf(BODY.posed(man.pose, man.placement)) + man.gun?.let { blockGun(it.weapon, it.frame) }.orEmpty()
        val high = 2.6
        val small = draw(items, Camera.around(Vec3(30.0, 1.05, 30.0), 180.0, high, 2.0), (tall * high / 1.7).roundToInt(), (tall * high / 1.7).roundToInt())
        val big = BufferedImage(small.width * 4, small.height * 5 + 24, BufferedImage.TYPE_INT_RGB)
        big.createGraphics().run {
            drawImage(small, (big.width - small.width) / 2, 24, null)
            drawImage(small, 0, small.height + 24, small.width * 4, small.height * 4, null)
            dispose()
        }
        Cell(name, big)
    })
}

private fun aimed(deed: Deed) = staged(Weapon.AK, 0.1, doing = { Doing(deed, 0, 1, Vec3(30.0, 1.6, 50.0), Weapon.AK) }) { emptyList() }(0.0)

private val LOOKS: Map<String, () -> Unit> = mapOf(
    "today" to { shot().let { take -> film("foe-today", 1.6) { take[(it * 60).toInt().coerceAtMost(take.lastIndex)] } } },
    "recoil-ak" to { film("foe-recoil-ak", 0.55, 12, motion = burst(Weapon.AK, 1, 4, 7)) },
    "recoil-lmg" to { film("foe-recoil-lmg", 0.55, 12, motion = burst(Weapon.LMG, 1, 4, 7, 10)) },
    "recoil-sniper" to { film("foe-recoil-sniper", 0.55, 12, motion = burst(Weapon.SNIPER, 1)) },
    "hit-front" to { film("foe-hit-front", 0.55, 12, motion = struck(Vec2(30.0, 50.0), Deed.WATCH, 1)) },
    "hit-left" to { film("foe-hit-left", 0.55, 12, motion = struck(Vec2(50.0, 30.0), Deed.AIM, 1)) },
    "hit-aiming" to { film("foe-hit-aiming", 0.55, 12, motion = struck(Vec2(30.0, 50.0), Deed.AIM, 1)) },
    "hit-burst" to { film("foe-hit-burst", 0.8, 18, motion = struck(Vec2(30.0, 50.0), Deed.WATCH, 1, 4, 7, 10)) },
    "side" to { fall(9).let { film("foe-side", it.seconds) { t -> it.at(t) } } },
    "side ends" to { ends("foe-side-ends", (1L..12L).map { "seed $it" to fall(it).at(9.0) }) },
    "crowd" to {
        val men = crowd(listOf(Weapon.AK, Weapon.AK, Weapon.SMG, Weapon.LMG, Weapon.PISTOL, Weapon.SNIPER))
        sheet("foe-crowd", 6, men.map { (label, man) -> Cell(label, Shot(listOf(man), Ground()).draw(man, 0.0, 6.0)) })
        small("foe-crowd-small", 6, men)
    },
    "raise" to {
        val rows = listOf(Weapon.AK to 1L, Weapon.AK to 2L, Weapon.LMG to 3L, Weapon.PISTOL to 4L).flatMap { (weapon, id) ->
            val motion = raise(weapon, id)
            List(8) { "%s %.2f s".format(weapon.name.lowercase(), it / 15.0) to motion(it / 15.0) }
        }
        small("foe-raise-small", 8, rows)
        film("foe-raise", 0.55, 12, motion = raise(Weapon.AK, 1))
    },
    "hit-small" to {
        val rows = listOf(struck(Vec2(30.0, 50.0), Deed.WATCH, 1), struck(Vec2(30.0, 50.0), Deed.AIM, 1), struck(Vec2(50.0, 30.0), Deed.WATCH, 1))
        small("foe-hit-small", 10, rows.flatMap { motion -> List(10) { "%.2f s".format(it / 15.0) to motion(it / 15.0) } })
    },
    "prone" to {
        val down = { tick: Long -> if (tick < 32) Stance.STAND else Stance.PRONE }
        fun aims(weapon: Weapon, from: Long): (Long) -> Doing = { tick -> if (tick < from) Doing(Deed.WATCH, 0, weapon = weapon) else Doing(Deed.AIM, from, 15, Vec3(30.0, 1.6, 50.0), weapon) }
        film("foe-prone-down", 0.9, 18, motion = staged(Weapon.AK, 0.9, 1.0, { Doing(Deed.WATCH, 0, weapon = Weapon.AK) }, stance = down) { emptyList() })
        for (weapon in listOf(Weapon.AK, Weapon.PISTOL, Weapon.LMG, Weapon.ROCKET, Weapon.KHUKRI)) {
            film("foe-prone-${weapon.name.lowercase()}", 0.6, 6, motion = staged(weapon, 0.6, 1.0, aims(weapon, 31), stance = { Stance.PRONE }) { emptyList() })
        }
        for (deed in listOf(Deed.WATCH, Deed.AIM)) film("foe-prone-hit-${deed.name.lowercase()}", 0.55, 6, motion = staged(Weapon.AK, 0.8, 1.0, { Doing(deed, 0, 1, null, Weapon.AK) }, stance = { Stance.PRONE }) { tick ->
            if (tick == 1) listOf(Event.Hit(0, 1, Vec2(30.0, 30.0), 34.0, Cause.BULLET, Vec2(30.0, 50.0), Weapon.INSAS, null, false)) else emptyList()
        })
    },
    "cover" to {
        film("foe-cover-ak", 1.6, 18, Ground(cover = BAGS), motion = rising(Weapon.AK, 1))
        film("foe-cover-pistol", 1.6, 12, Ground(cover = BAGS), motion = rising(Weapon.PISTOL, 2))
        film("foe-cover-lmg", 1.6, 12, Ground(cover = BAGS), motion = rising(Weapon.LMG, 3))
    },

    "yield" to { film("foe-yield", 1.3, 12, motion = captive(seconds = 1.3)) },
    "yield-crouched" to { film("foe-yield-crouched", 1.3, 12, motion = captive(FoeKind.DHAAVA, 1.3, deed = Deed.WATCH, stance = Stance.CROUCH)) },
    "tied" to { film("foe-tied", 2.4, 12, motion = captive(seconds = 5.0, tied = 2.0).let { take -> { t: Double -> take(1.95 + t) } }) },
    "yield-dies" to {
        val take = captive(seconds = 3.0)
        val fall = Fall(take(2.0).let { FoeMoment(it.pose, it.placement, null) }, Vec2(0.0, 0.0), Stance.STAND, null, Yard({ 0.0 }, emptyList(), Size(60.0, 60.0)), 3)
        film("foe-yield-dies", fall.seconds) { fall.at(it).let { man -> FoeMoment(man.pose, man.placement, take(3.0).gun) } }
    },
    "tied-many" to {
        sheet("foe-tied-many", 6, (1L..12L).map { id ->
            val man = captive(FoeKind.entries[(id % 4).toInt()], 9.0, tied = 2.0, id = id)(9.0)
            Cell("man $id", draw(listOf(BODY.posed(man.pose, man.placement)) + man.gun?.let { blockGun(it.weapon, it.frame) }.orEmpty(), Camera.around(Vec3(30.0, 0.45, 30.0), 165.0, 1.5, 12.0), 290, 230))
        })
    },
    "yield-far" to { outline(36); outline(60) },
    "ends" to { ends("foe-ends", FoeKind.entries.map { it.name.lowercase() to shot(it).last() }) },
)

/** Draws the named looks, or all of them. */
fun main(args: Array<String>) {
    for (name in args.ifEmpty { LOOKS.keys.toTypedArray() }) requireNotNull(LOOKS[name]) { "No look called $name. There are ${LOOKS.keys}" }()
}
