package app.sherdil.watch

import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.rules.Body
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.row
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Graphics2D
import java.awt.Rectangle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Whose eyes a film looks through. [every] is how many ticks pass from one picture to the next. */
sealed class View(val name: String, val every: Int) {
    /** Men nearer to the lens than this are left out, or they would hide the one it shows. */
    open val nearest = 0.0

    /** The one man it shows, or null when it shows everybody. */
    open val man: Long? = null

    /** Called once after every tick, so that a camera can swing after somebody. Null when there is nobody left to show. */
    abstract fun follow(world: World, men: Map<Long, Man>): Camera?
    open fun mark(world: World, notes: List<Note>, camera: Camera, on: Graphics2D) = Unit
}

/** Turns after somebody a little late, as a hand on the screen does. */
private class Swing(private val share: Double) {
    private var heading: Double? = null
    fun toward(goal: Double): Double {
        val old = heading ?: goal
        return (old + Math.IEEEremainder(goal - old, 360.0) * share).also { heading = it }
    }
}

/** From behind the soldier's right shoulder, as the player sees it. */
class Shoulder : View("close", 1) {
    private val swing = Swing(0.15)

    override fun follow(world: World, men: Map<Long, Man>): Camera {
        val soldier = world.soldier
        val turn = Math.toRadians(swing.toward(men.getValue(soldier.id).heading(soldier)))
        val ahead = Vec3(sin(turn), 0.0, -cos(turn))
        val right = Vec3(cos(turn), 0.0, sin(turn))
        val beside = world.place(soldier.pos) + right * 0.6
        val eye = beside - ahead * 2.8 + Vec3.UP * 2.0
        val target = beside + ahead * 12.0 + Vec3.UP * 0.9
        return Camera(eye, target, height = 2 * (target - eye).length * tan(Math.toRadians(18.0)))
    }
}

/** Half the height of the player's view one metre ahead: 46 degrees from top to bottom. */
private val PLAYER_SPREAD = tan(Math.toRadians(23.0))

/** The height of the drawn man in his boots, in metres. */
private const val TALL = 1.70

private fun Camera.shows(at: Vec3) = (at - eye dot ahead) > 0 && pixel(at, WIDTH, HEIGHT).let { (x, y) -> x in 0.0..WIDTH.toDouble() && y in 0.0..HEIGHT.toDouble() }

/** How far the camera of N029.01 stands behind the soldier, in metres along the ground. */
const val PLAYER_BEHIND = 10.1

/** How far a shot lifts the view, in degrees, and how many ticks later it is back. */
private const val VIEW_KICK = 0.18
private const val VIEW_KICK_TICKS = 4

/**
 * The player's view goes up a little on every shot of his own and comes back at once. Only the picture moves: nobody asks this
 * for an aim. A new shot starts it again and adds nothing to the old one, so a long burst does not climb.
 */
class ViewKick {
    private var shot: Long? = null

    /** Degrees up. Call it once after every tick. */
    fun after(world: World): Double {
        if (world.events.any { it is Event.Shot && it.who == world.soldier.id }) shot = world.tick
        val since = shot?.let { world.tick - it } ?: return 0.0
        return VIEW_KICK * maxOf(0.0, 1 - since.toDouble() / VIEW_KICK_TICKS)
    }
}

/**
 * What the player sees: the offset of N029.01 and the angle of view of N029.02. Another [behind] brings the camera nearer along
 * the same line, so that the soldier stays in the same place on the picture.
 */
class Player(private val behind: Double = PLAYER_BEHIND, private val kicks: Boolean = true) :
    View("player" + (if (behind == PLAYER_BEHIND) "" else "$behind") + if (kicks) "" else "-still", 1) {
    private val swing = Swing(0.15)
    private val kick = ViewKick()

    override fun follow(world: World, men: Map<Long, Man>): Camera {
        val soldier = world.soldier
        val turn = Math.toRadians(swing.toward(men.getValue(soldier.id).heading(soldier)))
        val level = Vec3(sin(turn), 0.0, -cos(turn))
        val eye = world.place(soldier.pos) - level * behind + Vec3.UP * (4.65 * behind / PLAYER_BEHIND)
        val down = PI / 19 - if (kicks) Math.toRadians(kick.after(world)) else 0.0
        val ahead = level * cos(down) - Vec3.UP * sin(down)
        return Camera(eye, eye + ahead * 10.0, height = 2 * 10.0 * PLAYER_SPREAD)
    }

    /** What a nearer or farther camera wins and loses: how large the nearest standing foe is, and how much ground is seen beside the soldier. */
    override fun mark(world: World, notes: List<Note>, camera: Camera, on: Graphics2D) {
        val feet = world.place(world.soldier.pos)
        val side = ((feet - camera.eye) dot camera.ahead) * PLAYER_SPREAD * WIDTH / HEIGHT
        val foe = notes.map { it.foe }.filter { it.hp > 0 && it.stance == Stance.STAND && camera.shows(world.place(it.pos)) }.minByOrNull { distance(it.pos, world.soldier.pos) }
        val size = foe?.let {
            val (low, top) = listOf(0.0, TALL).map { up -> camera.pixel(world.place(foe.pos) + Vec3.UP * up, WIDTH, HEIGHT).second }
            "   man ${foe.id}, %.1f m from the soldier, is %.0f pixels high".format(distance(foe.pos, world.soldier.pos), low - top)
        }.orEmpty()
        on.font = on.font.deriveFont(20f)
        on.text("camera %.1f m behind and %.1f m up   %.1f m of ground to each side of the soldier$size".format(behind, camera.eye.y - feet.y, side), 8, HEIGHT - 12, Color.WHITE)
    }
}

/**
 * Beside one man wherever he goes, so that feet, hands and gun can all be judged. [round] is how many degrees the camera stands
 * clockwise from the way he faces, and [lens] is its angle of view: a narrow one stands far off, as the player does. It shows
 * [height] metres round a place [up] metres above his feet.
 */
class Follow(
    private val id: Long, name: String = "follow", private val round: Double = 45.0, private val lens: Double = 30.0,
    private val height: Double = 2.6, private val up: Double = 0.95,
) : View("$name$id", 1) {
    override val man = id
    override val nearest = height
    private val swing = Swing(0.05)
    private val footfalls = mutableListOf<Long>()

    override fun follow(world: World, men: Map<Long, Man>): Camera? {
        val body: Body = if (id == world.soldier.id) world.soldier else world.foe(id) ?: return null
        repeat(men.getValue(id).landed.size) { footfalls += world.tick }
        // The soldier has his cover in front of him, so he is seen half from behind.
        val from = swing.toward(Math.toDegrees(body.heading) + if (body is Foe) round else 180 - round)
        return Camera.around(world.place(body.pos) + Vec3.UP * up, from, height, above = 10.0, lens = lens)
    }

    override fun mark(world: World, notes: List<Note>, camera: Camera, on: Graphics2D) {
        val note = notes.find { it.foe.id == id }
        val steps = footfalls.count { it > world.tick - TICKS_PER_SECOND }
        val text = note?.toString()?.replace("  ", "   ") ?: "%.2f m/s   $steps footfalls in the last second".format(world.soldier.velocity.length)
        if (note == null) on.font = on.font.deriveFont(20f)
        on.text(text, 8, HEIGHT - 12, Color.WHITE)
    }
}

/**
 * One man as he looks from the soldier's eyes, but much larger than on the phone, so that a warning can be judged from the side
 * that has to read it. The eyes stay up even while the soldier ducks.
 */
class Eyes(private val id: Long) : View("eyes$id", 1) {
    override val man = id
    override val nearest = 2.0

    override fun follow(world: World, men: Map<Long, Man>): Camera? {
        val foe = world.foe(id) ?: return null
        return Camera(world.place(world.soldier.pos) + Vec3.UP * Stance.STAND.row.eyes, world.place(foe.pos) + Vec3.UP * 0.95, height = 2.8)
    }

    override fun mark(world: World, notes: List<Note>, camera: Camera, on: Graphics2D) {
        val note = notes.find { it.foe.id == id } ?: return
        val times = PLAYER_SPREAD * camera.distance / (camera.height / 2)
        on.font = on.font.deriveFont(20f)
        on.text("ZOOMED %.0f times from the player's view.  Man $id is %.0f m away.".format(times, camera.distance), 8, 50, Color(255, 235, 120))
        on.font = on.font.deriveFont(13f)
        on.text(note.toString().replace("  ", "   "), 8, HEIGHT - 12, Color.WHITE)
    }
}

/** From high on one side, standing still, to show how the men move together. */
class High(private val camera: Camera, ids: Set<Long>) : View("high" + ids.joinToString("-"), 3) {
    private val shots = mutableListOf<Event.Shot>()

    override fun follow(world: World, men: Map<Long, Man>): Camera {
        // Only what was fired since the last picture.
        if (world.tick % every == 1L) shots.clear()
        shots += world.events.filterIsInstance<Event.Shot>()
        return camera
    }

    override fun mark(world: World, notes: List<Note>, camera: Camera, on: Graphics2D) {
        fun pixel(at: Vec2, up: Double = 0.0) = camera.pixel(world.place(at) + Vec3.UP * up, WIDTH, HEIGHT).let { (x, y) -> x.toInt() to y.toInt() }
        fun line(from: Pair<Int, Int>, to: Pair<Int, Int>) = on.drawLine(from.first, from.second, to.first, to.second)
        for (note in notes) if (!note.dead) {
            on.color = colourOf(note).let { Color(it.red, it.green, it.blue, 150) }
            note.believes?.let {
                on.stroke = BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0f, floatArrayOf(3f, 7f), 0f)
                val (x, y) = pixel(it)
                line(pixel(note.foe.pos), x to y)
                on.stroke = BasicStroke(2f)
                line(x - 6 to y - 6, x + 6 to y + 6)
                line(x - 6 to y + 6, x + 6 to y - 6)
            }
            on.stroke = BasicStroke(1.5f)
            note.spot?.let { pixel(it) }?.let { (x, y) -> on.drawRect(x - 5, y - 3, 10, 6) }
        }
        on.stroke = BasicStroke(2f)
        on.color = Color(255, 240, 170)
        for (shot in shots) line(pixel(shot.from, 1.3), pixel(shot.to, 1.0))
        val taken = mutableListOf<Rectangle>()
        // From near to far, so that a label that has no room moves up and away from the men before it.
        for (note in notes.sortedByDescending { pixel(it.foe.pos).second }) {
            val act = note.warns?.let { "warns $it" } ?: note.does?.let { "$it!" } ?: if (note.foe.aims) "aims" else note.pose.lowercase()
            val name = "${note.foe.id} ${note.name}"
            val state = if (note.dead) "dead" else if (note.foe.surrendered) "gave up" else "${note.state}, $act"
            val (x, y) = pixel(note.foe.pos, 2.0)
            val wide = maxOf(on.fontMetrics.stringWidth(name), on.fontMetrics.stringWidth(state)) + 6
            val room = Rectangle(x - wide / 2, y - 34, wide, 34)
            while (taken.any(room::intersects)) room.y -= 4
            taken += room
            on.color = colourOf(note)
            on.stroke = BasicStroke(1f)
            on.drawLine(x, room.y + 34, x, y)
            on.text(name, room.x + 3, room.y + 14, colourOf(note))
            on.text(state, room.x + 3, room.y + 29, colourOf(note))
        }
        val (x, y) = pixel(world.soldier.pos, 2.0)
        on.text("soldier", x - 22, y - 4, Color(150, 230, 150))
        on.text("x  where a man believes the soldier is     []  the cover he has chosen     bright line  a shot", 8, HEIGHT - 12, Color.WHITE)
    }

    private fun colourOf(note: Note) = when {
        note.dead -> Color(170, 170, 170)
        note.state == "Routine" -> Color.WHITE
        note.state == "Suspicious" || note.state == "Lost" -> Color(250, 220, 90)
        note.state == "Alert" -> Color(255, 170, 70)
        else -> Color(255, 120, 100)
    }
}

/** The world stands still once the fight is won or lost, so the second may never come. */
fun Take.goesOn(until: Double) = world.status == Status.PLAYING && world.tick < until * TICKS_PER_SECOND

/**
 * The closest high camera that keeps the soldier and every living foe on the picture between the two seconds. It plays the
 * take once to see where they go. With [ids] only those foes count.
 */
fun high(take: Take, ids: Set<Long>, from: Double, until: Double): High {
    val world = take.world
    val places = mutableListOf<Vec3>()
    while (take.goesOn(until)) {
        take.step()
        if (world.tick < from * TICKS_PER_SECOND) continue
        places += world.place(world.soldier.pos)
        for (foe in world.foes) if (foe.hp > 0 && (ids.isEmpty() || foe.id in ids)) places += world.place(foe.pos)
    }
    require(places.isNotEmpty()) { "The fight is over before $from s" }
    fun looking(at: Vec3, height: Double) = Camera.around(at, take.side, height, above = 38.0, lens = 20.0)
    val level = looking(Vec3.ZERO, 10.0)
    fun span(axis: Vec3) = places.minOf { it dot axis } to places.maxOf { it dot axis }
    val (left, right) = span(level.right)
    val (low, top) = span(level.up)
    val (near, far) = span(level.ahead)
    val middle = level.right * ((left + right) / 2) + level.up * ((low + top) / 2) + level.ahead * ((near + far) / 2)
    // Room for the men themselves and their labels.
    val height = maxOf((top - low) * 1.15 + 5, ((right - left) * 1.1 + 5) * HEIGHT / WIDTH)
    return High(looking(middle, height), ids)
}

/** A camera that stands still. Its film ends when the man has left the world. */
class Still(name: String, override val man: Long, private val camera: Camera) : View("$name$man", 1) {
    override fun follow(world: World, men: Map<Long, Man>) = camera.takeIf { world.foe(man) != null }
}

/** At one side of the place where a man falls. It plays the take once to find it. */
fun fall(take: Take, id: Long, until: Double): Still {
    fun foe() = take.world.foe(id)
    while (take.goesOn(until) && foe().let { it == null || it.hp > 0 }) take.step()
    val foe = requireNotNull(foe()) { "Man $id does not come before $until s" }
    return Still("fall", id, Camera.around(take.world.place(foe.pos) + Vec3.UP * 0.7, Math.toDegrees(foe.heading) + 90, height = 3.2, above = 12.0, lens = 30.0))
}

/** Before the place where a man is when the film begins, a little to one side. */
fun stand(take: Take, id: Long, from: Double): Still {
    while (take.goesOn(from)) take.step()
    val foe = requireNotNull(take.world.foe(id)) { "Man $id is not there at $from s" }
    return Still("stand", id, Camera.around(take.world.place(foe.pos) + Vec3.UP * 0.95, Math.toDegrees(foe.heading) + 45, height = 2.8, above = 10.0, lens = 30.0))
}
