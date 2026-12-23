package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Player
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.turn
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A beat under rough treatment: closed yards, times far away, alarms and pauses of every length. */
class BeatTest {
    private val start = Vec2(10.0, 12.0)
    private val places = listOf(
        Place("a", Vec2(10.0, 10.0)), Place("b", Vec2(15.0, 10.0)), Place("c", Vec2(12.0, 14.0)),
        Place("corner", Vec2(0.35, 0.35)),
        // Nobody can get to this one, because it lies in a closed yard.
        Place("closed", Vec2(30.0, 30.0)),
    )
    private val yard = listOf(
        Shape.Box(27.0, 27.0, 6.0, 0.4), Shape.Box(27.0, 32.6, 6.0, 0.4), Shape.Box(27.0, 27.0, 0.4, 6.0), Shape.Box(32.6, 27.0, 0.4, 6.0),
    )

    private fun beat(vararg points: String, pause: Double? = 3.0) = Duty.Patrol(points.toList(), pause)

    private fun camp(duty: Duty, at: Vec2 = start, kind: FoeKind = FoeKind.PEHREDAR): World {
        val world = World(7, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
        world.addFoe(kind, at)
        for (wall in yard) world.addCover(CoverKind.BRICK_WALL, wall)
        world.assign(Roster(places, mapOf(1L to duty)))
        return world
    }

    private fun World.body() = foes[0].let { listOf(it.pos, it.velocity, it.heading, it.stance, mind().pose, mind().leg, mind().there, mind().ticksLeft) }

    @Test
    fun `Routines · a man at one point does not slowly spin`() {
        for (kind in listOf(FoeKind.PEHREDAR, FoeKind.MACHINEGUN)) for (pause in listOf(0.3, 0.5, 1.0, 2.0)) for (points in listOf(listOf("b"), listOf("b", "b"))) {
            val world = camp(Duty.Patrol(points, pause), at = Vec2(10.0, 10.0), kind = kind)
            world.play(400)
            val middle = world.mind().facing
            world.play(3000)
            assertTrue(abs(turn(middle, world.mind().facing)) < 1e-6, "$kind, $pause s: ${turn(middle, world.mind().facing) * 180 / PI} degrees")
        }
    }

    @Test
    fun `Routines · a pinned man at one point keeps his middle, although he cannot follow the look`() {
        val world = camp(beat("b", pause = 0.5), at = Vec2(10.0, 10.0))
        world.play(400)
        val middle = world.mind().facing
        world.play(1000, RULES.with(Stage.AI) { world.mind().pinned = true })
        assertEquals(middle, world.mind().facing)
    }

    @Test
    fun `Routines · a man who turns slowly looks less far aside but always comes back to the middle`() {
        val world = camp(beat("b", pause = 1.0), at = Vec2(10.0, 10.0), kind = FoeKind.MACHINEGUN)
        world.play(400)
        val middle = world.mind().facing
        val sides = mutableListOf<Double>()
        world.watch(120) { sides += turn(middle, world.foes[0].heading) * 180 / PI }
        assertTrue(sides.max() in 8.0..10.0 && sides.min() in -10.0..-8.0, "${sides.min()} to ${sides.max()}")
        assertTrue(sides.count { abs(it) < 1e-6 } >= 4)
    }

    @Test
    fun `Routines · far calls of any size keep the beat of a near man`() {
        val duties = listOf(
            beat("a", "b", "c"), beat("b"), beat("b", "b"), beat("a", "closed", "b"), beat("closed"), beat("a", "corner", pause = 0.0),
            beat("a", "b", pause = null), Duty.Stand,
        )
        for (duty in duties) for (size in listOf(1, 7, 30)) {
            val near = camp(duty)
            near.addCover(CoverKind.CRATE, Shape.Box(12.0, 9.6, 1.0, 1.0))
            near.play()
            val far = near.copy()
            far.sense().far = true
            repeat(2100 / size) {
                near.play(size)
                walkRoutine(far, far.foes[0], size)
                assertEquals(near.body(), far.body(), "$duty in calls of $size, call $it")
            }
        }
    }

    @Test
    fun `Routines · near and far by turns he keeps the order and the pauses`() {
        for (duty in listOf(beat("a", "b", "c"), beat("a", "closed", "b"), beat("a", "b", "b", "c"))) for (seed in 1L..10L) {
            val chance = Random(seed)
            val world = camp(duty)
            val foe = world.foes[0]
            var leg = 0
            var stood = 0
            var visits = 0
            fun check() {
                if (world.mind().leg != leg) {
                    assertEquals((leg + 1) % duty.points.size, world.mind().leg, "$duty, seed $seed")
                    if (duty.points[leg] != "closed") {
                        assertTrue(stood in 88..92, "$duty, seed $seed: he stood $stood ticks")
                        visits++
                    }
                    stood = 0
                    leg = world.mind().leg
                }
                if (world.mind().there) stood = 90 - (world.mind().ticksLeft ?: 90)
            }
            repeat(80) {
                val ticks = 1 + chance.nextInt(60)
                world.sense().far = chance.nextBoolean()
                if (world.sense().far) repeat(ticks) {
                    val from = foe.pos
                    world.play()
                    walkRoutine(world, foe, 1)
                    assertTrue(distance(from, foe.pos) < 0.067)
                    check()
                } else world.watch(ticks, speed = 1.4) { check() }
            }
            assertTrue(visits >= 2, "$duty, seed $seed: only $visits")
        }
    }

    @Test
    fun `Routines · points he cannot reach do not change the order of the others`() {
        val beats = mapOf(listOf("a", "closed", "b") to listOf("a", "b", "a", "b"), listOf("a", "closed", "closed", "b") to listOf("a", "b", "a", "b"), listOf("closed", "a") to listOf("a", "a"))
        for ((points, order) in beats) {
            val world = camp(Duty.Patrol(points, 1.0))
            val visits = mutableListOf<String>()
            world.watch(5400, speed = 1.4) {
                val place = places.firstOrNull { distance(it.pos, world.foes[0].pos) < 0.01 }
                if (place != null && world.mind().there && world.mind().ticksLeft == 1) visits += place.id
            }
            assertEquals(order, visits.take(order.size), "$points")
        }
    }

    @Test
    fun `Routines · an alarm at any tick of his beat leaves him on that leg`() {
        for (tick in 1..330 step 7) {
            val world = camp(beat("a", "b", "c", pause = 1.0), at = places[0].pos)
            world.play(tick)
            val leg = world.mind().leg
            world.sense().hear(world, world.foes[0].pos)
            world.sense().aware = 35.0
            world.watch(2)
            assertTrue(world.mind().state is State.Suspicious)
            world.sense().aware = 0.0
            var next: Int? = null
            world.watch(900) { if (next == null && world.mind().state == State.Routine && world.mind().there) next = world.mind().leg }
            assertEquals(leg, next, "Alarm at tick $tick")
        }
    }

    @Test
    fun `Routines · far away nobody walks who is dead, has surrendered or runs for an exit`() {
        for (stop in listOf<(World) -> Unit>({ it.foes[0].hp = 0.0 }, { it.foes[0].surrendered = true }, { it.mind().out = true })) {
            val world = camp(beat("a", "b"))
            world.play(5)
            stop(world)
            val before = world.fingerprint()
            walkRoutine(world, world.foes[0], 30)
            assertEquals(before, world.fingerprint())
        }
    }

    @Test
    fun `Routines · far away he uses the walker he is given`() {
        val world = camp(beat("a", "b"))
        var calls = 0
        walkRoutine(world, world.foes[0], 7) { world, foe, to, speed -> walkTo(world, foe, to, speed).also { calls++ } }
        assertEquals(7, calls)
    }

    @Test
    fun `Routines · a new duty does not calm a man on alert`() {
        val world = camp(beat("a", "b"))
        world.play()
        world.mind().enter(State.Alert(places[2].pos))
        world.play(10)
        val left = world.mind().ticksLeft
        world.assign(Roster(places, mapOf(1L to beat("b"))))
        assertEquals(State.Alert(places[2].pos) to left, world.mind().state to world.mind().ticksLeft)
    }
}
