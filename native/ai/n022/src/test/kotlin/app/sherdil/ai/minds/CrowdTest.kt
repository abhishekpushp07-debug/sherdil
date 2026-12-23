package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Player
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.turn
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue

private const val SEARCHES = 100

/** Up to five men who search one narrow place. They have to look like people who know what they do. */
class CrowdTest {
    private val last = Vec2(30.0, 30.0)
    private fun crate(x: Double, y: Double) = Shape.Box(x - 0.5, y - 0.5, 1.0, 1.0)

    private fun alarmed(men: List<Vec2>, cover: List<Shape>): World {
        val world = World(7, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
        for (man in men) world.mind(world.foe(world.addFoe(FoeKind.BANDOOKCHI, man))!!).enter(State.Alert(last))
        for (foe in world.foes) foe.heading = PI
        for (shape in cover) world.addCover(CoverKind.BRICK_WALL, shape)
        return world
    }

    private val four = listOf(Vec2(30.0, 12.0), Vec2(30.0, 8.0), Vec2(32.0, 10.0), Vec2(28.0, 10.0))

    /** A long wall with one gap between the men and the place. */
    private fun gap(metres: Double, men: Int) = alarmed(
        four.take(men),
        listOf(
            Shape.Box(5.0, 20.0, 25.0 - metres / 2, 0.4), Shape.Box(30.0 + metres / 2, 20.0, 25.0 - metres / 2, 0.4),
            crate(30.0, 14.0), crate(33.0, 30.0),
        ),
    )

    /** The place is in a room with one door of 1 m. */
    private fun room(men: Int) = alarmed(
        listOf(Vec2(30.0, 15.0), Vec2(30.0, 10.0), Vec2(34.0, 12.0), Vec2(26.0, 12.0)).take(men),
        listOf(
            Shape.Box(25.0, 25.0, 4.5, 0.4), Shape.Box(30.5, 25.0, 4.5, 0.4), Shape.Box(25.0, 33.0, 10.0, 0.4), Shape.Box(25.0, 25.0, 0.4, 8.4),
            Shape.Box(34.6, 25.0, 0.4, 8.4),
        ),
    )

    private fun camp(men: List<Vec2>) = alarmed(
        men,
        listOf(
            crate(36.0, 29.0), crate(24.0, 33.0), crate(37.5, 36.0), Shape.Circle(27.0, 41.0, 0.4), Shape.Box(16.0, 25.0, 6.0, 0.4),
            Shape.Circle(30.0, 24.0, 0.9),
        ),
    )

    /** What one man does too often: he turns back in his walk within half a second, or with his head while he covers the other one. */
    private class Fidgets(var steps: Int = 0, var looks: Int = 0)

    private class Watched(val fidgets: List<Fidgets>, val standing: Int, val touching: Int)

    /** Plays one search. Two men stand in each other when neither of them moves. */
    private fun watched(world: World): Watched {
        val fidgets = world.foes.map { Fidgets() }
        val walked = MutableList(world.foes.size) { Vec2(0.0, 0.0) to -99 }
        val turned = MutableList(world.foes.size) { 0.0 to -99 }
        var standing = 0
        var touching = 0
        repeat(890) { tick ->
            val before = world.foes.map { it.heading }
            world.play()
            for ((index, foe) in world.foes.withIndex()) {
                if (foe.velocity.length > 1e-6) {
                    val (way, at) = walked[index]
                    if (way.x * foe.velocity.x + way.y * foe.velocity.y < 0 && tick - at < 15) fidgets[index].steps++
                    walked[index] = foe.velocity to tick
                }
                val turn = turn(before[index], foe.heading)
                if (abs(turn) > PI / 180) {
                    val (way, at) = turned[index]
                    if (world.mind(foe).covers && way * turn < 0 && tick - at < 15) fidgets[index].looks++
                    turned[index] = turn to tick
                }
            }
            for (a in world.foes) for (b in world.foes) if (a.id < b.id && distance(a.pos, b.pos) < 0.7) {
                touching++
                if (a.velocity.length < 1e-6 && b.velocity.length < 1e-6) standing++
            }
        }
        return Watched(fidgets, standing, touching)
    }

    @Test
    fun `Crowd · men at a gap and at a door do not step to and fro`() {
        val scenes = buildMap {
            for (men in 2..4) {
                for (metres in listOf(1.0, 1.4, 2.0)) put("$men men at a gap of $metres m", gap(metres, men))
                put("$men men at a door", room(men))
            }
        }
        val report = StringBuilder()
        var bad = 0
        for ((name, world) in scenes) {
            val seen = watched(world)
            val fine = seen.fidgets.all { it.steps <= 5 && it.looks <= 5 } && seen.standing <= 20 && seen.touching <= 90
            if (!fine) bad++
            if (!fine) report.append("\n$name: steps ${seen.fidgets.map { it.steps }}, looks ${seen.fidgets.map { it.looks }}, standing in each other ${seen.standing}, touching ${seen.touching}")
        }
        assertTrue(bad == 0, "$report")
    }

    @Test
    fun `Crowd · up to five men search the camp calmly`() {
        val report = StringBuilder()
        var bad = 0
        for (men in 2..5) {
            val chance = Random(77)
            var steps = 0
            var looks = 0
            var most = 0
            var standing = 0
            var touching = 0
            repeat(SEARCHES) {
                val seen = watched(camp(List(men) { Vec2(12 + 36 * chance.nextDouble(), 8 + 44 * chance.nextDouble()) }))
                steps += seen.fidgets.sumOf { it.steps }
                looks += seen.fidgets.sumOf { it.looks }
                most = max(most, seen.fidgets.maxOf { max(it.steps, it.looks) })
                standing = max(standing, seen.standing)
                touching = max(touching, seen.touching)
            }
            if (steps > 5.5 * SEARCHES || looks > 5 * SEARCHES || most > 20 || standing > 60 || touching > 180) bad++
            report.append("\n$men men: ${steps.toDouble() / SEARCHES} steps and ${looks.toDouble() / SEARCHES} looks back in a search, at most $most, standing in each other $standing, touching $touching")
        }
        assertTrue(bad == 0, "$report")
    }

    @Test
    fun `Crowd · whoever has looked round once looks on, also when another man stands close by`() {
        val spot = Vec2(30.0, 30.0)
        for (men in listOf(3, 5)) for (seed in 1L..10L) {
            val chance = Random(seed)
            val world = field(*Array(men) { Vec2(24 + 12 * chance.nextDouble(), 10 + 6 * chance.nextDouble()) })
            world.play()
            for (foe in world.foes) world.mind(foe).enter(State.Alert(spot))
            // They come to the place, and the time of their search is not over.
            world.play(560)
            val turned = mutableMapOf<Long, Double>()
            repeat(35) {
                val before = world.foes.map { it.heading }
                world.play()
                world.foes.forEachIndexed { index, foe -> turned.merge(foe.id, abs(turn(before[index], foe.heading)), Double::plus) }
            }
            for (foe in world.foes) if (world.mind(foe).state is State.Alert && !world.mind(foe).covers) {
                assertTrue(turned.getValue(foe.id) > 0.1, "$men men, seed $seed: foe ${foe.id} stands ${distance(foe.pos, spot)} m from the place and does not look round")
            }
        }
    }

    @Test
    fun `Crowd · a man who waited in a row goes to his new place at once`() {
        val world = field(Vec2(30.0, 25.0), Vec2(30.0, 20.0), Vec2(30.0, 12.0))
        world.play()
        for (foe in world.foes) world.mind(foe).enter(State.Alert(Vec2(30.0, 30.0)))
        world.play(560)
        val lone = world.foes.first { world.mind(it).partner == null }
        val at = lone.pos
        // The others stand behind him now, on the way that he has walked until here.
        world.sense(lone).hear(world, Vec2(30.0, 10.0))
        world.play(150)
        assertTrue(distance(at, lone.pos) > 3.0, "He moved only ${distance(at, lone.pos)} m")
    }
}
