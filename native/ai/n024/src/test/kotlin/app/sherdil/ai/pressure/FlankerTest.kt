package app.sherdil.ai.pressure

import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A man who runs round the soldier. */
class FlankerTest {
    private val place = Vec2(50.0, 50.0)
    private val rules = Rules.BASE.withPressure()

    /** The soldier faces north with a blade in his hand, so he turns to nobody. The men north of him look at him. */
    private fun hunt(vararg at: Vec2, kind: FoeKind = FoeKind.DHAAVA, zones: List<Zone> = emptyList()) = field(zones = zones).also {
        it.soldier.hand = Slot.KHUKRI
        it.soldier.hp = 1e9
        for (each in at) it.man(each.x, each.y, kind).heading = PI
    }

    /** What every tick brought. */
    private fun World.run(ticks: Int, each: World.() -> Unit = {}): List<List<Event>> = List(ticks) {
        rules.step(this, Input(holdFire = true))
        each()
        events.toList()
    }

    private fun World.runUntil(done: World.() -> Boolean) {
        repeat(600) { if (!done()) run(1) }
        assertTrue(done(), "It never happened")
    }

    private fun World.isBeside(foe: Foe) = !inFrontArc(place, 0.0, foe.pos) && distance(foe.pos, place) in 9.0..11.0
    private fun World.goalOf(foe: Foe) = Pressure.of(this).flanks[foe.id]?.goal

    @Test
    fun `Flank · a dhaava arrives from the side`() {
        val start = Vec2(50.0, 25.0)
        val world = hunt(start)
        val man = world.foes[0]
        var before = man.pos
        var fastest = 0.0
        var arrived: Long? = null
        var nearest = 99.0
        val shots = mutableListOf<Vec2>()
        world.run(400) {
            fastest = maxOf(fastest, distance(before, man.pos))
            before = man.pos
            if (inFrontArc(place, 0.0, man.pos)) nearest = minOf(nearest, distance(man.pos, place))
            if (arrived == null && isBeside(man)) arrived = tick
            if (events.any { it is Event.Shot }) shots += man.pos
        }
        assertTrue(checkNotNull(arrived) < 340, "He notices the soldier and then runs about 50 m. He arrives at tick $arrived")
        assertEquals(5.2 / 30, fastest, 1e-9, "He runs at his own speed and never faster")
        assertTrue(nearest > 20, "He keeps out of the soldier's front, but came to $nearest m")
        assertTrue(shots.isNotEmpty() && shots.none { inFrontArc(place, 0.0, it) }, "He fires only from the side: $shots")

        for (kind in FoeKind.entries - FoeKind.DHAAVA) {
            val other = hunt(start, kind = kind).also { it.run(400) }
            assertTrue(!other.isBeside(other.foes[0]), "A ${kind.id} does not flank")
        }
        val held = hunt(start).also {
            Pressure.of(it).hold = true
            it.run(400)
        }
        assertTrue(!held.isBeside(held.foes[0]), "Told to hold, he does not start")
        val covering = hunt(start).also { it.run(400) { fighterOf(this, foes[0]).holds = true } }
        assertTrue(!covering.isBeside(covering.foes[0]), "While he covers the others he does not start")
        val late = hunt(start).also {
            it.run(90)
            Pressure.of(it).hold = true
            it.run(310)
        }
        assertTrue(late.isBeside(late.foes[0]), "A run that has begun is finished")
    }

    @Test
    fun `Flank · running steps and one yell`() {
        val world = hunt(Vec2(50.0, 25.0))
        val man = world.foes[0]
        val steps = mutableListOf<Pair<Long, Vec2>>()
        val yells = mutableListOf<Pair<Long, Vec2>>()
        var set: Long? = null
        var arrived: Long? = null
        var sawHim: Long? = null
        // His eyes come before his feet in each tick.
        var stood = man.pos
        world.run(500) {
            val flank = Pressure.of(this).flanks[man.id]
            if (set == null && flank != null) set = tick
            if (arrived == null && flank?.runs == false) arrived = tick
            if (sawHim == null && flank != null && Senses.of(this)[man].seesNow && !inFrontArc(place, 0.0, stood)) sawHim = tick
            stood = man.pos
            events.filterIsInstance<Event.Step>().filter { it.who != soldier.id }.forEach {
                assertEquals(Event.Step(man.id, man.pos, Surface.GROUND, 14.0), it)
                steps += tick to man.pos
            }
            events.filterIsInstance<Yell>().forEach {
                assertEquals(man.id, it.who)
                yells += tick to it.at
            }
        }
        assertEquals(sawHim, yells.single().first, "One yell, when he first sees the soldier from the side")
        val ran = checkNotNull(arrived) - checkNotNull(set)
        assertTrue(steps.size in (ran * 2 / 21).let { it - 1..it + 1 }, "${steps.size} steps in $ran ticks")
        assertTrue(steps.last().first <= arrived!!, "At his place he is quiet")
        val gaps = steps.zipWithNext { (one), (next) -> next - one }
        assertTrue(gaps.all { it in 10L..11L }, "One step each 0.35 s: $gaps")

        val (one, two) = hunt(Vec2(50.0, 25.0)).let { hold -> Pressure.of(hold).hold = true; hold.run(400).flatten() }.partition { it is Yell }
        assertEquals(emptyList(), one, "Whoever does not go round does not yell")
        assertTrue(two.none { it is Event.Step })

        val snow = hunt(Vec2(50.0, 25.0), zones = listOf(Zone(Shape.Box(0.0, 0.0, 100.0, 100.0), Surface.SNOW, ground = 0.0)))
        assertEquals(setOf(14.0 * 1.2), snow.run(200).flatten().filterIsInstance<Event.Step>().map { it.radius }.toSet())
    }

    @Test
    fun `Flank · he chooses again only when the soldier moved or turned`() {
        val world = hunt(Vec2(50.0, 25.0))
        val man = world.foes[0]
        // By then he has come round far enough to see the soldier again.
        world.run(100)
        world.runUntil { Senses.of(this)[man].seesNow }
        world.run(5)
        val goal = checkNotNull(world.goalOf(man))
        world.soldier.pos = Vec2(51.5, 50.0)
        world.soldier.heading = if (goal.x > 50.0) -0.2 else 0.2
        world.run(10)
        assertEquals(goal, world.goalOf(man), "A step and a glance are not worth a new plan")
        world.soldier.heading = headingOf(man.pos - world.soldier.pos)
        world.run(10)
        assertEquals(null, world.goalOf(man), "Faced, he stays and fights")
        assertEquals(null, fighterOf(world, man).avoid, "And any cover will do")
        world.soldier.heading += PI
        world.runUntil { goalOf(man) != null }
        val other = world.goalOf(man)
        world.soldier.pos = Vec2(56.0, 50.0)
        world.runUntil { goalOf(man) != other }
    }

    @Test
    fun `Flank · at the side he takes cover when the soldier turns to him, and runs again when he moves off`() {
        for ((held, waits) in listOf(45 to 200, 60 to 200, 90 to 200, 150 to 200) + (10..80 step 10).map { 150 to it }) {
            val world = hunt(Vec2(50.0, 25.0)).also {
                // Each side has cover, and so has the place he comes from.
                for (x in listOf(32.0, 65.0)) it.piece(CoverKind.ROCK, x, 46.0, x + 3, 48.0)
                it.piece(CoverKind.ROCK, 48.0, 28.0, 52.0, 30.0)
            }
            val man = world.foes[0]
            Pressure.of(world).hold = true
            world.run(held)
            assertTrue(fighterOf(world, man).spot != null, "First he has cover in front of the soldier")
            Pressure.of(world).hold = false
            world.runUntil { Pressure.of(this).flanks[man.id]?.runs == false }
            world.soldier.heading = if (man.pos.x > 50.0) PI / 2 else -PI / 2
            var before = man.pos
            fun World.walk(ticks: Int) = run(ticks) {
                assertTrue(distance(before, man.pos) <= 5.2 / 30 + 1e-9, "He takes one step in each tick")
                before = man.pos
            }
            world.walk(waits)
            if (waits == 200) assertTrue(world.cover.any { it.shape.metresTo(man.pos) < 1.5 } && distance(man.pos, place) < 21, "Held for $held, he is in cover at that side: ${man.pos}")
            world.soldier.pos = Vec2(50.0, 58.0)
            world.walk(200)
            assertEquals(world.soldier.pos, Pressure.of(world).flanks[man.id]?.front?.at)
        }
    }

    @Test
    fun `Flank · a new plan may lead to the same good place`() {
        val world = hunt(Vec2(50.0, 25.0)).also { it.piece(CoverKind.ROCK, 57.6, 51.0, 58.9, 53.2) }
        val man = world.foes[0]
        world.run(100)
        val old = checkNotNull(world.goalOf(man))
        world.soldier.heading = -16 * PI / 180
        world.runUntil { Pressure.of(this).flanks[man.id]?.front?.heading == soldier.heading }
        assertTrue(distance(old, checkNotNull(world.goalOf(man))) < 1.5, "The rock still covers him: $old, ${world.goalOf(man)}")
    }

    @Test
    fun `Flank · a new plan does not make him yell again`() {
        val world = hunt(Vec2(50.0, 25.0))
        val yells = world.run(600) { if (tick % 30 == 0L) soldier.heading += 20 * PI / 180 }.flatten().count { it is Yell }
        assertEquals(1, yells)
    }

    @Test
    fun `Flank · a soldier who keeps turning to him gets a fight, not a runner`() {
        for (x in 20..80 step 10) {
            val world = hunt(Vec2(x.toDouble(), 25.0))
            val man = world.foes[0]
            world.soldier.heading = headingOf(man.pos - place)
            val shots = world.run(600) { soldier.heading = headingOf(man.pos - place) }.flatten().count { it is Event.Shot }
            assertTrue(shots > 0, "From $x m he fired $shots rounds")
        }
    }

    @Test
    fun `Flank · walls round the soldier do not take a rusher out of the fight`() {
        val world = hunt(Vec2(50.0, 25.0))
        // Nobody comes near, but every wall is low enough to fire over.
        for (side in listOf(-20.0, 19.4)) {
            world.piece(CoverKind.SANDBAG_WALL, 30.0, 50.0 + side, 70.0, 50.6 + side)
            world.piece(CoverKind.SANDBAG_WALL, 50.0 + side, 30.0, 50.6 + side, 70.0)
        }
        val shots = world.run(900).flatten().count { it is Event.Shot }
        assertTrue(shots > 0, "He fires over the wall")
    }

    @Test
    fun `Flank · two men take two places`() {
        val world = hunt(Vec2(55.0, 25.0), Vec2(57.0, 25.0))
        world.run(100)
        val (one, other) = world.foes.map { checkNotNull(world.goalOf(it)) }
        assertTrue(distance(one, other) > 1.5, "$one and $other")
    }

    @Test
    fun `Flank · he drops the plan when he is out of the fight`() {
        val ways = listOf<(World) -> Unit>({ it.foes[0].surrendered = true }, { it.foes[0].hp = 0.0 }, { it.foes.clear() })
        for (way in ways) {
            val world = hunt(Vec2(50.0, 25.0))
            world.run(60)
            way(world)
            world.run(2)
            val at = world.foes.firstOrNull()?.pos
            world.run(30)
            assertEquals(at, world.foes.firstOrNull()?.pos)
            assertTrue(Pressure.of(world).flanks.isEmpty())
        }
    }
}
