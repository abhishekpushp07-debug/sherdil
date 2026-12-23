package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Avoid
import app.sherdil.ai.fight.Spot
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.fight.giveGun
import app.sherdil.ai.fight.takeGun
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.gap
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.shootAt
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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

    /** A round that passes him 0.8 m off, or a wound. The soldier need not look at him. */
    private fun World.fire(at: Foe, hits: Boolean) {
        if (hits) {
            applyHit(this, Hit(at.id, 5.0, Cause.BULLET, soldier.pos, soldier.id))
            return
        }
        val beside = foe(addFoe(FoeKind.DHAAVA, at.pos + forward(headingOf(at.pos - soldier.pos) + PI / 2) * 0.8))!!
        shootAt(this, soldier, Weapon.INSAS, beside, chance = 1.0)
        foes -= beside
    }

    @Test
    fun `Flank · a soldier who only turns does not change his way`() {
        val world = hunt(Vec2(50.0, 25.0))
        val man = world.foes[0]
        world.run(60)
        val goal = checkNotNull(world.goalOf(man))
        var arrived = false
        world.run(400) {
            // Straight at him, and now and then the other way.
            soldier.heading = headingOf(man.pos - soldier.pos) + if (tick % 20 == 0L) PI else 0.0
            assertEquals(goal, goalOf(man), "Tick $tick")
            arrived = arrived || !plan().runs
        }
        assertTrue(arrived, "He gets there")
    }

    @Test
    fun `Flank · one hit or one round close by ends his run, and he fights from cover`() {
        for (hits in listOf(true, false)) {
            val world = hunt(Vec2(50.0, 25.0))
            for (x in listOf(30.0, 68.0)) world.piece(CoverKind.ROCK, x, 34.0, x + 2, 35.0)
            val man = world.foes[0]
            val fires = Rules.BASE.with(Stage.FIRE) { it.fire(man, hits) }.withPressure()
            world.run(90)
            assertTrue(world.plan().runs)
            fires.step(world, Input(holdFire = true))
            val there = man.pos
            assertEquals(null, world.goalOf(man), "It ends in the same tick, hit: $hits")
            assertEquals(null, fighterOf(world, man).avoid, "Any cover will do")
            assertEquals(null, fighterOf(world, man).spot, "The cover he had is far away now")
            var shots = 0
            world.run(200) {
                soldier.heading = headingOf(man.pos - place)
                assertEquals(null, goalOf(man), "While the soldier looks at him he does not run on")
                shots += events.count { it is Event.Shot && it.who == man.id }
            }
            assertTrue(distance(there, man.pos) < 15, "He looks for cover near him, and is at ${man.pos}")
            assertTrue(shots > 0, "He fights")
            world.soldier.heading += PI
            world.runUntil { goalOf(man) != null }
            assertTrue(world.plan().ticks <= 1, "This run has its own time")
        }
    }

    @Test
    fun `Flank · who has arrived keeps his plan when he is hit`() {
        val world = hunt(Vec2(50.0, 25.0))
        val man = world.foes[0]
        world.runUntil { Pressure.of(this).flanks[man.id]?.runs == false }
        val goal = checkNotNull(world.goalOf(man))
        Rules.BASE.with(Stage.FIRE) { it.fire(man, hits = true) }.withPressure().step(world, Input(holdFire = true))
        assertEquals(goal, world.goalOf(man))
    }

    @Test
    fun `Flank · the rounds of his own side and the wounds of others do not stop him`() {
        val world = hunt(Vec2(50.0, 25.0), Vec2(50.0, 20.0))
        val (man, mate) = world.foes
        fighterOf(world, mate).role = SquadRole.LINE
        val fires = Rules.BASE.with(Stage.FIRE) {
            it.fire(mate, hits = true)
            shootAt(it, mate, Weapon.AK, man, chance = 0.0)
        }.withPressure()
        world.run(90)
        fires.step(world, Input(holdFire = true))
        assertTrue(world.plan().runs)
    }

    @Test
    fun `Flank · he does not run for ever after a soldier who moves and turns with him`() {
        val world = hunt(Vec2(50.0, 25.0))
        val man = world.foes[0]
        var row = 0
        var longest = 0
        world.run(1800) {
            soldier.heading = headingOf(man.pos - soldier.pos)
            // To and fro on the far side.
            if (tick % 15 == 0L) soldier.pos = place + forward(headingOf(place - man.pos)) * if (tick % 30 == 0L) 6.0 else 1.0
            row = if (Pressure.of(this).flanks[man.id]?.runs == true) row + 1 else 0
            longest = maxOf(longest, row)
        }
        assertTrue(longest in 1..600, "He ran for $longest ticks")
        assertFalse(world.plan().runs)
    }

    /** He runs, and before his magazine is full it is empty again. */
    private fun World.runUnarmed(man: Foe, ticks: Int = 600, done: World.() -> Boolean): List<Event> {
        val events = mutableListOf<Event>()
        for (tick in 0 until ticks) {
            if (done()) break
            if (tick % 30 == 0) giveGun(this, man, checkNotNull(takeGun(this, man)).also { it.rounds = 0 })
            events += run(1).flatten()
        }
        return events
    }

    @Test
    fun `Flank · only his own shot gives him new time to run, and not that he was there or that another fires`() {
        val world = hunt(Vec2(50.0, 25.0), Vec2(50.0, 20.0))
        val (man, mate) = world.foes
        fun plan() = Pressure.of(world).flanks.getValue(man.id)
        fighterOf(world, mate).role = SquadRole.LINE
        world.runUntil { man.id in Pressure.of(this).flanks }
        val events = world.runUnarmed(man) { !plan().runs }
        assertTrue(events.any { it is Event.Shot && it.who == mate.id })
        assertTrue(world.isBeside(man))
        val first = plan().ticks
        assertTrue(first > 100, "He ran for $first ticks")
        world.soldier.pos = Vec2(50.0, 70.0)
        world.runUnarmed(man) { plan().runs }
        assertTrue(plan().ticks in first..first + 1, "He goes on counting: $first, ${plan().ticks}")
        world.runUntil { world.events.any { it is Event.Shot && it.who == man.id } }
        assertEquals(0, plan().ticks)
    }

    @Test
    fun `Flank · whoever has run for 20 seconds without a shot stands for 5 before he runs again`() {
        // Whether the soldier looks at him by then or not.
        for (heading in listOf(0.0, PI)) {
            val world = hunt(Vec2(50.0, 25.0))
            val man = world.foes[0]
            world.run(30)
            Pressure.of(world).flanks[man.id] = world.plan().copy(ticks = 598)
            world.runUnarmed(man, 1) { false }
            assertTrue(world.plan().runs)
            world.runUnarmed(man, 1) { false }
            world.soldier.pos = Vec2(53.0, 50.0)
            world.soldier.heading = heading
            world.runUnarmed(man, 150) {
                assertFalse(plan().runs)
                assertEquals(null, plan().goal)
                false
            }
            assertEquals(Avoid(world.soldier.pos, heading), world.plan().front, "He keeps track of him")
            assertEquals(750, world.plan().ticks)
            world.runUnarmed(man, 3) { false }
            assertTrue(world.plan().ticks <= 2)
            assertTrue(world.plan().runs, "He tries again")
        }
    }

    @Test
    fun `Flank · that he comes upon him gives him no new time to run, but the wait does`() {
        for ((before, after) in listOf(300 to 300, 750 to 0)) {
            val world = hunt(Vec2(59.0, 50.0))
            val man = world.foes[0]
            man.heading = -PI / 2
            world.runUntil { Senses.of(this)[man].seesNow && man.id in Pressure.of(this).flanks }
            Pressure.of(world).flanks[man.id] = Flank(Avoid(Vec2(20.0, 50.0), 0.0), Vec2(10.0, 50.0), ticks = before)
            world.run(1)
            assertEquals(man.pos, world.goalOf(man), "He is there")
            assertEquals(after, world.plan().ticks)
        }
    }

    /** The soldier runs in a circle and holds his fire. */
    @Test
    fun `Flank · a rusher fires at least once in 30 seconds at a soldier who only keeps moving`() {
        val world = hunt(Vec2(50.0, 25.0))
        val man = world.foes[0]
        var last = 0L
        repeat(3600) {
            val way = forward(it * PI / 90)
            rules.step(world, Input(mx = way.x, my = way.y, stance = Stance.STAND, holdFire = true))
            if (world.events.any { event -> event is Event.Shot && event.who == man.id }) last = world.tick
            assertTrue(world.tick - last <= 900, "No shot since tick $last")
        }
    }

    @Test
    fun `Flank · he chooses again when the soldier moved, but not for a step`() {
        val world = hunt(Vec2(50.0, 25.0))
        val man = world.foes[0]
        // By then he has come round far enough to see the soldier again.
        world.run(100)
        world.runUntil { Senses.of(this)[man].seesNow }
        world.run(5)
        val goal = checkNotNull(world.goalOf(man))
        world.soldier.pos = Vec2(51.5, 50.0)
        world.run(10)
        assertEquals(goal, world.goalOf(man))
        world.soldier.pos = Vec2(56.0, 50.0)
        world.runUntil { goalOf(man) != goal }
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
            if (waits == 200) assertTrue(world.cover.any { it.shape.gap(man.pos) < 1.5 } && distance(man.pos, place) < 21, "Held for $held, he is in cover at that side: ${man.pos}")
            world.soldier.pos = Vec2(50.0, 58.0)
            world.walk(200)
            assertEquals(world.soldier.pos, Pressure.of(world).flanks[man.id]?.front?.at)
        }
    }

    @Test
    fun `Flank · a new plan does not make him yell again`() {
        val world = hunt(Vec2(50.0, 25.0))
        val yells = world.run(600) { if (tick % 100 == 0L) soldier.pos = if (soldier.pos == place) Vec2(50.0, 54.0) else place }.flatten().count { it is Yell }
        assertEquals(1, yells)
    }

    @Test
    fun `Flank · a soldier who keeps turning to him still gets a fight`() {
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

    @Test
    fun `Flank · with rocks all about, his first shot comes from the side`() {
        for (seed in 1L..12L) {
            val random = Random(seed)
            val world = field(seed = seed).also {
                it.soldier.hand = Slot.KHUKRI
                it.soldier.hp = 1e9
            }
            repeat(14) {
                val at = Vec2(random.nextDouble(30.0, 70.0), random.nextDouble(28.0, 70.0))
                if (distance(at, place) > 4) world.piece(CoverKind.ROCK, at.x - 0.75, at.y - 0.5, at.x + 0.75, at.y + 0.5)
            }
            val man = world.man(50.0, 25.0, FoeKind.DHAAVA).also { it.heading = PI }
            var from: Vec2? = null
            // The soldier stands still, so the plan of the man holds.
            world.run(900) { if (from == null && events.any { it is Event.Shot && it.who == man.id }) from = man.pos }
            val angle = abs(turn(0.0, headingOf(checkNotNull(from) { "Seed $seed: no shot" } - place))) * 180 / PI
            assertTrue(angle > 60, "Seed $seed: his first shot comes from $angle degrees off the front")
        }
    }

    @Test
    fun `Flank · a soldier who rocks to and fro behind his sandbags does not keep him running`() {
        val world = hunt(Vec2(50.0, 25.0))
        var ran = 0
        repeat(1800) { tick ->
            // Each time he goes 3 metres, more than the step that nobody minds.
            world.soldier.pos = Vec2(if (tick / 45 % 2 == 0) 48.5 else 51.5, 50.0)
            world.run(1)
            if (Pressure.of(world).flanks.values.any { it.runs }) ran++
        }
        assertTrue(ran < 450, "He runs for $ran of 1800 ticks")
    }

    @Test
    fun `Flank · which change makes a plan useless`() {
        val front = Avoid(place, 0.0)
        fun turned(degrees: Int) = Avoid(place, degrees * PI / 180)
        val running = Flank(front, Vec2(60.0, 50.0))
        fun suits(x: Double, y: Double) = running.suits(Avoid(Vec2(x, y), 0.0))
        assertEquals(listOf(true, false), listOf(54.9, 55.1).map { suits(it, 50.0) }, "The soldier comes too near to his place")
        assertEquals(listOf(true, false), listOf(45.1, 44.9).map { suits(it, 50.0) }, "It is too far away")
        assertEquals(listOf(true, false), listOf(55.5, 56.0).map { suits(50.0, it) }, "It lies in the front")
        assertTrue(running.copy(goal = Vec2(50.0, 53.0)).suits(Avoid(Vec2(50.0, 51.0), 0.0)), "A step changes nothing, however near he is")
        assertTrue(running.suits(turned(180)), "On his way he does not care where the soldier looks")
        assertTrue(running.copy(runs = false).suits(turned(90)), "He is there already")
        assertEquals(listOf(false, true, true, false), listOf(-16, -14, 14, 16).map { Flank(front, null).suits(turned(it)) }, "Who fights from the front looks again")
    }

    @Test
    fun `Flank · he does not know that the soldier turned behind a wall`() {
        val world = hunt(Vec2(50.0, 25.0))
        world.run(60)
        val front = world.plan().front
        world.piece(CoverKind.BRICK_WALL, 10.0, 44.0, 90.0, 44.5)
        world.run(3)
        world.soldier.heading = PI
        world.run(3)
        assertEquals(front, world.plan().front)
    }

    @Test
    fun `Flank · told to hold on the way he keeps his plan, even when the soldier moves`() {
        val world = hunt(Vec2(50.0, 25.0))
        world.run(60)
        val goal = checkNotNull(world.plan().goal)
        Pressure.of(world).hold = true
        world.soldier.pos = Vec2(56.0, 50.0)
        world.run(200) { assertEquals(goal, plan().goal, "Tick $tick") }
    }

    @Test
    fun `Flank · he keeps out of the front after he has arrived, and forgets it when he runs away`() {
        val world = hunt(Vec2(50.0, 25.0))
        val man = world.foes[0]
        world.runUntil { Pressure.of(this).flanks[man.id]?.runs == false }
        world.run(5)
        assertEquals(world.plan().front, fighterOf(world, man).avoid)
        mindOf(world, man).out = true
        world.run(2)
        assertEquals(null, fighterOf(world, man).avoid)
    }

    @Test
    fun `Flank · a rusher who has gone round shoots at the place where the soldier was`() {
        for (seed in 1L..5L) {
            var hits = 0
            wall(CoverKind.STONE_WALL_HIGH, seed, Vec2(50.0, 64.0)).ducks { hits += events.count { it is Event.Hit && it.target == 0L } }
            assertTrue(hits > 0, "Seed $seed")
        }
    }

    @Test
    fun `Flank · two rushers do not stand in the same place`() {
        wall(CoverKind.SANDBAG_WALL, seed = 1, Vec2(57.0, 63.0), Vec2(50.0, 67.0)).ducks {
            val (one, other) = foes
            assertTrue(distance(one.pos, other.pos) >= 0.6, "Tick $tick: both at ${one.pos}")
        }
    }

    @Test
    fun `Flank · a rusher whose place cannot be reached does something else`() {
        val start = Vec2(55.0, 25.0)
        val world = hunt(start)
        // Walls on all four sides of the nearest place at the soldier's flank.
        for (side in listOf(-1.6, 1.0)) {
            world.piece(CoverKind.SANDBAG_WALL, 58.06, 47.41 + side, 61.26, 48.01 + side)
            world.piece(CoverKind.SANDBAG_WALL, 59.66 + side, 45.81, 60.26 + side, 49.01)
        }
        val shots = world.run(900).flatten().count { it is Event.Shot }
        assertTrue(shots > 0 || distance(start, world.foes[0].pos) > 5, "He has stood there for 30 seconds without a shot")
    }

    @Test
    fun `Flank · who sees the soldier from the side near him is there already`() {
        fun runs(from: Vec2, wall: Boolean): Boolean {
            val world = hunt(from)
            world.foes[0].heading = headingOf(place - from)
            // On hold he makes no plan yet.
            Pressure.of(world).hold = true
            world.run(20)
            if (wall) world.piece(CoverKind.BRICK_WALL, 53.0, 40.0, 53.5, 60.0)
            world.run(3)
            Pressure.of(world).hold = false
            // He first fires the shot he may have warned of.
            repeat(90) { if (Pressure.of(world).flanks.isEmpty()) world.run(1) }
            return world.plan().runs
        }
        assertFalse(runs(Vec2(58.0, 52.0), wall = false))
        assertTrue(runs(Vec2(58.0, 52.0), wall = true), "He lost sight of him behind the wall")
        assertTrue(runs(Vec2(65.0, 52.0), wall = false), "Too far away")
        assertTrue(runs(Vec2(50.0, 42.0), wall = false), "In front")
    }

    /** The plan of the only man. */
    private fun World.plan() = Pressure.of(this).flanks.getValue(foes[0].id)

    /** The soldier stands north of a wall, and rushers are south of it. */
    private fun wall(kind: CoverKind, seed: Long, vararg men: Vec2) = Scenario(
        "wall", Size(100.0, 100.0), Vec2(43.5, 40.0),
        cover = listOf(ScenarioCover(kind, Shape.Box(45.0, 40.7, 10.0, 0.6))),
        foes = men.mapIndexed { i, at -> ScenarioFoe(10L + i, FoeKind.DHAAVA, at) },
    ).world(seed)

    /** He walks behind the wall and stays ducked there. */
    private fun World.ducks(each: World.() -> Unit) {
        while (tick < 960 && status == Status.PLAYING) {
            rules.step(this, Input(mx = if (tick in 40..59) 1.0 else 0.0, aad = tick >= 60, holdFire = true))
            each()
        }
    }

    @Test
    fun `Flank · who gets which place does not depend on the order of the list`() {
        fun goals(reversed: Boolean): Map<Long, Vec2?> {
            val world = field().also { it.soldier.hand = Slot.KHUKRI; it.soldier.hp = 1e9 }
            for (x in listOf(53.0, 56.0)) world.man(x, 28.0, FoeKind.DHAAVA).heading = PI
            if (reversed) world.foes.reverse()
            world.run(40)
            return Pressure.of(world).flanks.mapValues { it.value.goal }
        }
        assertEquals(2, goals(false).size)
        assertEquals(goals(false), goals(true))
    }

    @Test
    fun `Flank · who takes over the line stops at once and fights from where he is`() {
        val world = hunt(Vec2(50.0, 25.0))
        for ((x, y) in listOf(41.0 to 31.0, 58.0 to 31.0)) world.piece(CoverKind.ROCK, x, y, x + 2, y + 1)
        val man = world.foes[0]
        world.runUntil { Pressure.of(this).flanks[man.id]?.runs == true }
        world.run(20)
        val there = man.pos
        // The cover he had before is behind him now.
        fighterOf(world, man).spot = Spot(world.cover[0].id, Vec2(42.0, 30.0), Vec2(43.5, 30.0))
        fighterOf(world, man).role = SquadRole.LINE
        world.run(1)
        assertEquals(there, man.pos, "He stops in this tick")
        assertEquals(null, fighterOf(world, man).avoid)
        assertEquals(null, fighterOf(world, man).spot)
        var shots = 0
        world.run(300) {
            assertEquals(emptyMap(), Pressure.of(this).flanks, "Tick $tick")
            shots += events.count { it is Event.Shot && it.who == man.id }
        }
        assertTrue(shots > 0, "He fights")
        assertTrue(distance(there, man.pos) < 12, "He looks for cover near him, and is at ${man.pos}")

        // His squad needs him on the flank again.
        fighterOf(world, man).role = null
        world.runUntil { Pressure.of(this).flanks[man.id]?.runs == true }
    }

    @Test
    fun `Flank · a rifleman who takes over the flank runs round`() {
        val world = hunt(Vec2(50.0, 25.0), kind = FoeKind.BANDOOKCHI)
        world.run(120)
        assertEquals(emptyMap(), Pressure.of(world).flanks)
        fighterOf(world, world.foes[0]).role = SquadRole.FLANK
        world.runUntil { isBeside(foes[0]) }
    }

    @Test
    fun `Flank · while his warning runs he keeps his plan, though the soldier moves off, and does not yell twice`() {
        val world = hunt(Vec2(50.0, 25.0))
        val man = world.foes[0]
        var yells = 0
        fun go(ticks: Int) = world.run(ticks) { yells += events.count { it is Yell } }
        repeat(600) { if (yells == 0) go(1) }
        assertEquals(1, yells)
        repeat(600) { if (!mindOf(world, man).telling) go(1) }
        assertTrue(mindOf(world, man).telling)
        // Straight away from him, so the soldier shows him his side and is more than 10 m away.
        val away = (place - man.pos) * (1 / distance(place, man.pos))
        world.soldier.pos = place + away * 6.0
        go(3)
        assertTrue(mindOf(world, man).telling, "The warning still runs")
        assertTrue(man.id in Pressure.of(world).flanks, "He keeps his plan")
        go(400)
        assertEquals(1, yells)
    }
}
