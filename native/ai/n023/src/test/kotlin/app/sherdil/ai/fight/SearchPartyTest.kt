package app.sherdil.ai.fight

import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.raise
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.crossing
import app.sherdil.rules.distance
import java.util.Random
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue

/** N022 sends the men to search and the routes of N023 lead them. Both together have to look right. */
class SearchPartyTest {
    @Test
    fun `Search party · five men go through a gap of one metre and never walk inside each other for long`() {
        val chance = Random(5)
        repeat(12) { start ->
            val world = World(7, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
            repeat(5) { world.addFoe(FoeKind.BANDOOKCHI, Vec2(22 + 16 * chance.nextDouble(), 6 + 10 * chance.nextDouble())) }
            // The soldier crouches behind two walls in the corner, and the men are told of the place only once, at the start.
            for (shape in listOf(Shape.Box(5.0, 20.0, 24.5, 0.4), Shape.Box(30.5, 20.0, 24.5, 0.4), Shape.Box(56.0, 56.0, 4.0, 0.4), Shape.Box(56.0, 56.0, 0.4, 4.0))) {
                world.addCover(CoverKind.BRICK_WALL, shape)
            }
            for (at in listOf(Vec2(33.0, 30.0), Vec2(27.0, 34.0))) world.addCover(CoverKind.CRATE, Shape.Box(at.x - 0.5, at.y - 0.5, 1.0, 1.0))
            val place = Vec2(30.0, 30.0)
            for (foe in world.foes) {
                Senses.of(world)[foe].heard = Heard(place, world.tick, 60.0, blur = 0.0)
                raise(world, foe, Notice.ALERT, place)
            }
            val touching = mutableMapOf<Pair<Long, Long>, Int>()
            var longest = 0
            val beyond = mutableSetOf<Long>()
            repeat(900) {
                rules.step(world, Input(holdFire = true))
                for (a in world.foes) for (b in world.foes) if (a.id < b.id) {
                    val ticks = if (distance(a.pos, b.pos) < 0.7) (touching[a.id to b.id] ?: 0) + 1 else 0
                    touching[a.id to b.id] = ticks
                    longest = max(longest, ticks)
                }
                for (foe in world.foes) if (foe.pos.y > 21.0) beyond += foe.id
            }
            assertTrue(longest <= 90, "Start $start: two men are inside each other for $longest ticks")
            assertTrue(beyond.size == 5, "Start $start: only $beyond came through the gap")
        }
    }

    private val rules = Rules.BASE.withFighting()

    /** One calm man, and the soldier behind two walls in the corner. */
    private fun alone(at: Vec2, vararg cover: Pair<CoverKind, Shape>): World {
        val world = World(7, Size(120.0, 120.0), Soldier(0, Vec2(119.0, 119.0), Player.HP), nextId = 1)
        world.addFoe(FoeKind.PEHREDAR, at)
        for (shape in listOf(Shape.Box(116.0, 116.0, 4.0, 0.4), Shape.Box(116.0, 116.0, 0.4, 4.0))) world.addCover(CoverKind.BRICK_WALL, shape)
        for ((kind, shape) in cover) world.addCover(kind, shape)
        rules.step(world, Input(holdFire = true))
        return world
    }

    private fun World.sound(at: Vec2, radius: Double) = rules.with(Stage.NOISE) { it.events += Event.Noise(0, at, radius) }.step(this, Input(holdFire = true))

    @Test
    fun `Search · a rough place that lies in a piece of cover still brings him near`() {
        val middle = Vec2(30.0, 34.0)
        for (level in listOf(Notice.SUSPICIOUS, Notice.ALERT)) for (box in listOf(Shape.Box(29.5, 33.5, 1.0, 1.0), Shape.Box(27.0, 31.0, 6.0, 6.0))) {
            val world = alone(Vec2(30.0, 10.0), CoverKind.CRATE to box)
            val man = world.foes[0]
            Senses.of(world)[man].heard = Heard(middle, world.tick, if (level == Notice.ALERT) 60.0 else 30.0, blur = 5.6)
            raise(world, man, level, middle)
            var nearest = 99.0
            repeat(800) {
                rules.step(world, Input(holdFire = true))
                nearest = min(nearest, distance(man.pos, middle))
            }
            assertTrue(nearest <= 5.6 + 1e-9, "$level, ${box.w} m wide: he stays $nearest m away")
        }
    }

    @Test
    fun `Search · a noise behind a wall brings him round it, also when a crate stands in the middle of the rough place`() {
        for (crate in listOf(false, true)) for (radius in listOf(30.0, 60.0)) {
            val wall = CoverKind.BRICK_WALL to Shape.Box(20.0, 28.0, 20.0, 0.4)
            val world = if (crate) alone(Vec2(30.0, 12.0), wall, CoverKind.CRATE to Shape.Box(32.5, 32.5, 1.0, 1.0)) else alone(Vec2(30.0, 12.0), wall)
            world.sound(Vec2(31.0, 35.0), radius)
            val man = world.foes[0]
            var nearest = 99.0
            repeat(900) {
                rules.step(world, Input(holdFire = true))
                if (man.pos.y > 28.4) nearest = min(nearest, distance(man.pos, Vec2(33.0, 33.0)))
            }
            assertTrue(nearest <= 5.0, "Crate $crate, $radius m: behind the wall he is never nearer than $nearest m")
        }
    }

    @Test
    fun `Search · a kick inside a room brings him to its door and not to the wall outside`() {
        // The middle of the rough place, (45, 45), lies close behind the walls in the north and the west.
        for (start in listOf(Vec2(45.0, 30.0), Vec2(30.0, 45.0), Vec2(70.0, 48.0))) for (at in listOf(Vec2(43.5, 44.0), Vec2(45.0, 45.0), Vec2(47.0, 47.0))) {
            // From 43 to 53 m each way, with a door of 2 m in the south.
            val world = alone(
                start, *listOf(
                    Shape.Box(42.6, 42.6, 10.8, 0.4), Shape.Box(42.6, 43.0, 0.4, 10.0), Shape.Box(53.0, 43.0, 0.4, 10.0),
                    Shape.Box(42.6, 53.0, 4.4, 0.4), Shape.Box(49.0, 53.0, 4.4, 0.4),
                ).map { CoverKind.BRICK_WALL to it }.toTypedArray(),
            )
            world.sound(at, 30.0)
            val man = world.foes[0]
            var looks = false
            repeat(1500) {
                rules.step(world, Input(holdFire = true))
                // From the doorway he sees the middle of the room.
                looks = looks || distance(man.pos, Vec2(45.0, 45.0)) < 4.3 && world.cover.none { crossing(man.pos, Vec2(45.0, 45.0), it.shape) != null }
            }
            assertTrue(looks, "From $start to $at: he never looked in")
        }
    }

    /** What the two men hear at the same time. */
    private enum class Step { CLEAR, ROUGH_FOR_ONE, REAL }

    @Test
    fun `Search party · a pair that hears a new step goes to it, however clearly each of them hears it`() {
        val (first, step) = Vec2(30.0, 50.0) to Vec2(48.0, 28.0)
        for (how in Step.entries) for (apart in listOf(3.0, 5.0, 9.0)) {
            val world = alone(Vec2(30.0, 30.0))
            world.addFoe(FoeKind.PEHREDAR, Vec2(30.0, 30.0 - apart))
            fun play(ticks: Int) = repeat(ticks) { rules.step(world, Input(holdFire = true)) }
            fun beliefs() = world.foes.map { (mindOf(world, it).state as State.Alert).lastKnown }
            play(2)
            for (man in world.foes) {
                Senses.of(world)[man].heard = Heard(first, world.tick, 25.0, blur = 0.0)
                raise(world, man, Notice.ALERT, first)
            }
            play(5)
            assertTrue(beliefs().all { it == first })
            if (how == Step.REAL) world.sound(step, 25.0)
            else for ((index, man) in world.foes.withIndex()) {
                val rough = how == Step.ROUGH_FOR_ONE && index == 1
                Senses.of(world)[man].heard = if (rough) Heard(Vec2(45.0, 27.0), world.tick, 25.0, blur = 4.24) else Heard(step, world.tick, 25.0, blur = 0.0)
            }
            play(5)
            assertTrue(beliefs().all { distance(it, step) <= 4.3 }, "$how, $apart m apart: ${beliefs()}")
        }
    }
}
