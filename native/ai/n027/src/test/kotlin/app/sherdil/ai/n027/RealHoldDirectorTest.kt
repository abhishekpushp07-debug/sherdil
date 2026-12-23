package app.sherdil.ai.n027

import app.sherdil.ai.fight.Avoid
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.pressure.Pressure
import app.sherdil.ai.pressure.flankGoal
import app.sherdil.ai.pressure.inFrontArc
import app.sherdil.ai.pressure.throwGrenade
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.Cause
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** What the director holds back in real fights, with the grenades and flanks of N024 and nothing forced but the soldier's health. */
class RealHoldDirectorTest {
    private val grenadier = FoeKind.GOLABAAZ
    private val rusher = FoeKind.DHAAVA

    private fun fight(soldier: Vec2, level: Difficulty, vararg men: Pair<FoeKind, Vec2>): World {
        val foes = men.mapIndexed { index, (kind, at) -> ScenarioFoe(1L + index, kind, at, Routine.Patrol(listOf(at, Vec2(at.x, at.y + 12.0)))) }
        return camp(men = 1).copy(soldier = soldier, foes = foes, setups = listOf(SquadPlan(listOf(PlannedSquad(1, foes.map { it.id })))))
            .world(1, Options(level))
    }

    /** He has far too much health to die, apart from one tick in which he is nearly dead. That tick makes the director ease. */
    private fun hurtAt(tick: Long?) = Rules.BASE.withDirector().with(Stage.INPUT) { it.soldier.hp = if (it.tick == tick) 29.0 else 1_000.0 }

    /** The ticks in which an arm went back, a grenade burst and the hold was on. */
    private class Story(val throws: List<Long>, val blasts: List<Long>, val holds: List<Long>)

    private fun duck(level: Difficulty, hurt: Long?): Story {
        // Right behind the sandbags. He shoots to be heard, shows himself for two seconds and then stays down.
        val world = fight(Vec2(100.0, 120.0), level, grenadier to Vec2(94.0, 88.0), grenadier to Vec2(106.0, 86.0), rusher to Vec2(90.0, 74.0))
        val rules = hurtAt(hurt)
        val throws = mutableListOf<Long>()
        val blasts = mutableListOf<Long>()
        val holds = mutableListOf<Long>()
        repeat(1_200) { tick ->
            rules.step(world, Input(holdFire = tick > 10, aad = tick > 60))
            for (event in world.events) if (event is Tell && event.act == Act.THROW) throws += tick.toLong() else if (event is Exploded) blasts += tick.toLong()
            if (Pressure.of(world).hold) holds += tick.toLong()
        }
        assertEquals(Status.PLAYING, world.status)
        return Story(throws, blasts, holds)
    }

    @Test
    fun `Director · in a real fight the hold stops a new grenade and lets the running throw finish`() {
        val free = duck(Difficulty.JAWAN, hurt = null)
        assertEquals(emptyList(), free.holds)
        val first = free.throws[0]
        // His arm goes back for more than a second, so five ticks later it is still up.
        val low = first + 5
        val held = duck(Difficulty.JAWAN, low)
        println("throws without the hold ${free.throws}, with it ${held.throws}; blasts ${free.blasts} and ${held.blasts}; held ${held.holds.firstOrNull()} to ${held.holds.lastOrNull()}")
        assertEquals((low until low + 300).toList(), held.holds)
        assertEquals(first, held.throws[0])
        assertEquals(free.blasts[0], held.blasts[0], "The throw that had begun still comes")
        assertTrue(free.blasts[0] > low)
        assertTrue(free.throws.any { it in low + 1..low + 300 }, "Without the hold somebody throws again in those ten seconds")
        assertEquals(emptyList(), held.throws.filter { it in low + 1..low + 300 }, "The hold stops every new throw")
        assertTrue(held.throws.any { it > low + 300 }, "Afterwards they throw again")

        val hard = duck(Difficulty.COMMANDO, duck(Difficulty.COMMANDO, hurt = null).throws[0] + 5)
        assertEquals(emptyList(), hard.holds, "A hard level never eases")
    }

    /** Every new front that a rusher plans by, with its tick, and when each man reached the place he ran to. */
    private class Runs(val world: World, val plans: List<Triple<Long, Long, Avoid>>, val holds: Int, val beside: List<Pair<Long, Long>>, val prints: List<String>)

    private fun walk(hurt: Long?): Runs {
        val world = fight(Vec2(100.0, 122.0), Difficulty.JAWAN, rusher to Vec2(90.0, 74.0), rusher to Vec2(112.0, 74.0), rusher to Vec2(84.0, 62.0))
        val rules = hurtAt(hurt)
        val plans = mutableListOf<Triple<Long, Long, Avoid>>()
        val old = hashMapOf<Long, Avoid?>()
        val goals = hashMapOf<Long, Pair<Vec2, Avoid>>()
        val beside = mutableListOf<Pair<Long, Long>>()
        val prints = mutableListOf<String>()
        var holds = 0
        repeat(700) { tick ->
            // He stands until they come round him, and then goes east.
            rules.step(world, Input(holdFire = true, mx = if (tick in 240..400) 0.5 else 0.0))
            prints += world.fingerprint()
            if (Pressure.of(world).hold) holds++
            for (foe in world.foes) {
                val front = fighterOf(world, foe).avoid
                if (front != null && front != old[foe.id]) {
                    plans += Triple(tick.toLong(), foe.id, front)
                    flankGoal(world, foe.pos, front.at, front.heading)?.let { goals[foe.id] = it to front }
                }
                old[foe.id] = front
                val (goal, by) = goals[foe.id] ?: continue
                if (distance(foe.pos, goal) >= 1.0 || inFrontArc(by.at, by.heading, foe.pos)) continue
                beside += foe.id to tick.toLong()
                goals -= foe.id
            }
        }
        assertEquals(Status.PLAYING, world.status)
        return Runs(world, plans, holds, beside, prints)
    }

    @Test
    fun `Director · in a real fight the hold starts no new flank and lets the running one arrive`() {
        val free = walk(hurt = null)
        val low = free.plans[0].first + 5
        val held = walk(low)
        fun Runs.told() = plans.map { (tick, id, _) -> "$tick:$id" }
        println("flanks without the hold ${free.told()}, with it ${held.told()}; hurt at $low; arrived ${free.beside} and ${held.beside}")
        assertEquals(300, held.holds)
        assertEquals(free.prints.take(low.toInt()), held.prints.take(low.toInt()), "The two fights are one until he is hurt")
        assertNotEquals(free.prints.last(), held.prints.last())
        val window = low + 1..low + 300
        assertTrue(free.plans.any { it.first in window }, "Without the hold somebody plans a new way round")
        assertEquals(emptyList(), held.plans.filter { it.first in window }, "The hold lets nobody start")
        val runner = held.plans[0].second
        assertTrue(held.beside.any { (id, tick) -> id == runner && tick in window }, "He who already ran came round him")
    }

    @Test
    fun `Director · in a real fight a grenade that hurts the soldier heats it`() {
        val world = fight(Vec2(100.0, 125.0), Difficulty.JAWAN, grenadier to Vec2(94.0, 88.0))
        val man = world.foes[0]
        // N024's own throw, fuse and blast. Only the moment is staged.
        val rules = HeatByHand("The grenade").beside(hurtAt(null)).with(Stage.AI) { if (it.tick == 30L) throwGrenade(it, man.id, man.pos, it.soldier.pos) }
        var before = 0.0
        var blast = 0.0
        while (blast == 0.0 && world.tick < 300) {
            before = Director.of(world).intensity
            rules.step(world, Input(holdFire = true))
            blast = world.events.filterIsInstance<Event.Hit>().filter { it.target == world.soldier.id && it.cause == Cause.BLAST }.sumOf { it.damage }
        }
        println("the blast took $blast, and the heat went from $before to ${Director.of(world).intensity}")
        assertTrue(blast > 0.0, "The grenade never hurt him")
        assertTrue(Director.of(world).intensity >= minOf(Heat.MOST, before + blast) - 1e-9)
    }

    @Test
    fun `Director · in a real fight help waits until the heat has drained`() {
        val world = camp(men = 2).world(1)
        val heat = HeatByHand("The short fight")
        val rules = heat.beside(Rules.BASE.withDirector().with(Stage.INPUT) { it.soldier.hp = 1_000.0 })
        // First he only stands there, until it cannot get hotter. Then he fights until nobody is left.
        var ticks = 0
        while (Director.of(world).intensity < Heat.MOST && ticks++ < 6_000) rules.step(world, Input(holdFire = true))
        assertEquals(Heat.MOST, Director.of(world).intensity)
        while (world.foes.any { threatOf(world, it) != Threat.OUT } && ticks++ < 12_000) rules.step(world, hunter(world))
        assertTrue(world.foes.all { threatOf(world, it) == Threat.OUT }, "Somebody is left")
        val hot = Director.of(world).intensity
        assertTrue(hot >= 70.0, "The heat was only $hot when the last man fell")
        val help = world.expect(world.soldier.pos, CAMP_ENTRIES, men = 4)
        while (heat.arrivals.isEmpty() && world.tick < help.since + 900) rules.step(world, Input(holdFire = true))
        println("heat $hot at ${help.since}, held back ${heat.held} ticks, arrivals ${heat.arrivals}")
        val (then, waited) = heat.arrivals.single()
        assertTrue(then in 59.0..<60.0, "Help came at heat $then")
        assertEquals(waited, heat.held.getValue(help.id).toLong(), "It had a fair way in all that time")
        assertTrue(waited in 150L..<900L, "The heat let it in after $waited ticks, and not the longest wait")
    }

    @Test
    fun `Director · in a real fight that stays hot the wait of thirty seconds lets the help in`() {
        val world = camp(men = 8).world(1)
        val heat = HeatByHand("The long fight")
        val rules = heat.beside(Rules.BASE.withDirector().with(Stage.INPUT) { it.soldier.hp = 1_000.0 })
        // He shows himself and does not shoot, so they keep fighting him.
        val stands = Input(holdFire = true)
        var ticks = 0
        while (Director.of(world).intensity < 100.0 && ticks++ < 3_000) rules.step(world, stands)
        assertEquals(100.0, Director.of(world).intensity)
        val help = world.expect(world.soldier.pos, CAMP_ENTRIES, men = 4)
        var came: Long? = null
        repeat(1_000) {
            rules.step(world, stands)
            if (world.events.any { it is Arrived && it.squad == help.id }) came = world.tick - 1
        }
        println("asked at ${help.since}, came at $came, held back ${heat.held} ticks, arrivals ${heat.arrivals}")
        assertEquals(help.since + 900, came, "Exactly thirty seconds")
        assertTrue(heat.arrivals.single().first >= 60.0, "It was still hot")
        assertEquals(900, heat.held[help.id], "It had a fair way in all that time")
    }
}
