package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Player
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Men who talk with each other, and men at work. */
class CompanyTest {
    private val well = Place("well", Vec2(20.0, 20.0))
    private val bench = Place("bench", Vec2(30.0, 20.0))

    private fun camp(vararg men: Pair<Vec2, Duty>, seed: Long = 7): World {
        val world = World(seed, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
        for ((at, _) in men) world.addFoe(FoeKind.PEHREDAR, at)
        world.addCover(CoverKind.CRATE, Shape.Box(29.5, 19.6, 1.0, 0.8))
        world.assign(Roster(listOf(well, bench), world.foes.map { it.id }.zip(men.map { it.second }).toMap()))
        return world
    }

    private fun pair(seed: Long = 7) = camp(Vec2(24.0, 20.0) to Duty.Chat("well", 2), Vec2(17.0, 24.0) to Duty.Chat("well", 1), seed = seed)

    private fun World.poses() = foes.map { mind(it).pose }

    /** Degrees between where he looks and where a place lies. */
    private fun World.aside(index: Int, at: Vec2) = foes[index].let { abs(turn(it.heading, headingOf(at - it.pos))) * 180 / PI }

    /** The ticks in which someone talks. */
    private fun World.chatter(ticks: Int): List<Pair<Int, Chatter>> =
        List(ticks) { tick -> play().filterIsInstance<Chatter>().map { tick to it } }.flatten()

    @Test
    fun `States · a pair faces each other and talks`() {
        val gaps = mutableListOf<Int>()
        for (seed in 1L..10L) {
            val world = pair(seed)
            val (one, two) = world.foes
            assertEquals(emptyList(), world.chatter(60), "They talk before both are there")
            val said = world.chatter(3000)
            assertEquals(1.5, distance(one.pos, two.pos), 1e-6)
            assertTrue(world.aside(0, two.pos) < 10.0 && world.aside(1, one.pos) < 10.0)
            assertEquals(listOf(Pose.TALK, Pose.TALK), world.poses())
            assertEquals(setOf(Chatter(1, 2)), said.map { it.second }.toSet(), "One of them speaks for the pair")
            gaps += said.zipWithNext { a, b -> b.first - a.first }
        }
        assertTrue(gaps.min() in 180..195 && gaps.max() in 285..300, "Gaps from ${gaps.min()} to ${gaps.max()} ticks")
    }

    @Test
    fun `States · a man at work faces his place`() {
        val world = camp(Vec2(35.0, 24.0) to Duty.Work("bench"))
        val foe = world.foes[0]
        world.watch(300) { if (world.mind().pose == Pose.WORK) assertTrue(world.aside(0, bench.pos) < 10.0) }
        assertEquals(Pose.WORK, world.mind().pose)
        assertTrue(distance(foe.pos, bench.pos) <= 1.5)
    }

    @Test
    fun `Talk · nobody talks to a man who is not there yet`() {
        val world = camp(Vec2(20.0, 21.0) to Duty.Chat("well", 2), Vec2(50.0, 20.0) to Duty.Chat("well", 1))
        world.watch(300) { assertTrue(Pose.TALK !in world.poses()) }
        assertEquals(Vec2(19.25, 20.0), world.foes[0].pos)
    }

    @Test
    fun `Talk · a man whose partner is gone keeps watch alone`() {
        val ends = listOf<(World) -> Unit>(
            { it.foes[1].hp = 0.0 }, { it.foes[1].surrendered = true }, { it.mind(it.foes[1]).out = true }, { it.foes.removeAt(1) },
            { it.assign(Roster(listOf(well), mapOf(2L to Duty.Post("well", 0.0)))) },
        )
        for ((index, end) in ends.withIndex()) {
            val world = pair()
            world.play(600)
            end(world)
            world.play(30)
            assertEquals(Pose.STAND, world.mind().pose, "Case $index")
            val sides = mutableListOf<Double>()
            assertEquals(emptyList(), List(400) { world.play().also { sides += turn(PI / 2, world.foes[0].heading) } }.flatten().filterIsInstance<Chatter>())
            assertTrue(sides.max() > PI / 5 && sides.min() < -PI / 5, "Case $index: he does not look round")
        }
    }

    @Test
    fun `Talk · it stops while one of them is suspicious and goes on when he is back`() {
        val world = pair()
        world.play(600)
        world.sense(world.foes[1]).aware = 35.0
        world.sense(world.foes[1]).hear(world, Vec2(20.0, 26.0))
        world.play(2)
        world.sense(world.foes[1]).aware = 0.0
        var silent = 0
        while (world.mind(world.foes[1]).state != State.Routine && silent < 1500) {
            assertEquals(emptyList(), world.play().filterIsInstance<Chatter>())
            assertTrue(world.mind().pose != Pose.TALK || silent < 2)
            assertEquals(Duty.Chat("well", 2), world.mind().duty)
            silent++
        }
        assertTrue(silent in 300..1400)
        assertEquals(1, world.chatter(600).map { it.second }.toSet().size)
    }

    @Test
    fun `Talk · with one of them far away it waits, and he does not become a guard`() {
        for (away in 0..1) {
            val world = pair()
            world.play(600)
            world.sense(world.foes[away]).far = true
            val heading = world.foes[1 - away].heading
            assertEquals(emptyList(), world.chatter(900))
            assertEquals(heading, world.foes[1 - away].heading, "He looks round like a guard")
            world.sense(world.foes[away]).far = false
            assertTrue(world.chatter(320).isNotEmpty())
        }
    }

    @Test
    fun `Talk · far away they take their places without a word and without chance`() {
        val near = pair()
        val far = pair()
        near.play()
        far.play()
        far.foes.forEach { far.sense(it).far = true }
        val draw = far.rng.copy().next()
        repeat(600) {
            assertEquals(emptyList<Event>(), far.play())
            for (foe in far.foes) walkRoutine(far, foe, 1)
            near.play()
        }
        assertEquals(near.foes.map { it.pos to it.heading }, far.foes.map { it.pos to it.heading })
        assertEquals(near.poses(), far.poses())
        assertEquals(draw, far.rng.copy().next())
    }

    @Test
    fun `Talk · he does not talk to a man who is stuck somewhere else`() {
        val world = pair()
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(5.0, 22.0, 30.0, 0.4))
        world.play(600)
        assertTrue(world.mind(world.foes[1]).there && world.foes[1].pos.y > 22.0)
        assertEquals(Pose.STAND, world.mind().pose)
        assertEquals(emptyList(), world.chatter(600))
    }

    @Test
    fun `Talk · a far man says nothing to a near one`() {
        for (gone in 0..1) {
            val world = pair()
            world.play(600)
            world.sense(world.foes[gone]).far = true
            world.play()
            val chance = world.rng.copy().next()
            repeat(700) {
                assertEquals(emptyList(), world.play().filterIsInstance<Chatter>())
                walkRoutine(world, world.foes[gone], 1)
                assertEquals(emptyList(), world.events.filterIsInstance<Chatter>())
            }
            assertEquals(chance, world.rng.copy().next())
        }
    }

    @Test
    fun `Talk · nobody talks to a man who is suspicious on his own place`() {
        val world = pair()
        world.play(600)
        val partner = world.foes[1]
        world.sense(partner).aware = 35.0
        world.sense(partner).hear(world, partner.pos + Vec2(0.3, 0.0))
        world.play(2)
        world.sense(partner).aware = 0.0
        var beside = 0
        while (world.mind(partner).state != State.Routine) {
            assertEquals(emptyList(), world.play().filterIsInstance<Chatter>())
            // The other one sees it one tick later.
            if (world.mind(partner).state == State.Routine || !world.mind(partner).there) continue
            beside++
            assertEquals(Pose.STAND, world.mind().pose)
        }
        assertTrue(beside > 60, "He was there for $beside ticks")
    }
}
