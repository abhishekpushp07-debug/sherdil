package app.sherdil.ai.n026

import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.Mood
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.world
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The whole chain of real phases, from a scenario as an author writes it. Only the player's buttons are played. */
class RealTest {
    @Test
    fun `Real · a squad breaks and a man near the soldier gives up`() {
        val rifle = FoeKind.BANDOOKCHI
        // He comes up behind them. They look north, away from him, all but one sentry in the east.
        val men = listOf(
            ScenarioFoe(1, FoeKind.SARDAR, Vec2(50.0, 46.0)),
            ScenarioFoe(2, rifle, Vec2(44.0, 46.0)), ScenarioFoe(3, rifle, Vec2(56.0, 46.0)), ScenarioFoe(4, rifle, Vec2(38.0, 46.0)),
            ScenarioFoe(5, rifle, Vec2(62.0, 46.0)), ScenarioFoe(6, rifle, Vec2(68.0, 46.0)),
            ScenarioFoe(7, rifle, Vec2(53.0, 45.0)), ScenarioFoe(8, rifle, Vec2(50.0, 20.0)),
        )
        val sandbags = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(46.0, 58.6, 8.0, 0.6))
        val gate = Vec2(50.0, 2.0)
        val plan = SquadPlan(listOf(PlannedSquad(1, men.map { it.id })), listOf(EntryPoint(1, gate, EntryKind.EDGE)))
        val world = Scenario("breaking", Size(100.0, 100.0), soldier = Vec2(50.0, 60.0), cover = listOf(sandbags), foes = men).world(1, plan)
        with(world.foe(6)!!) { heading = headingOf(world.soldier.pos - pos) }
        val rules = Rules.BASE.withMorale()

        // The player shoots the nearest of these six, stays down for a while whenever he is hit, and lowers his rifle when they break.
        val marked = 1L..6L
        var hitAt: Long? = null
        val log = mutableListOf<Event>()
        var broken = false
        var brokenAt = 0L
        var engagedTicks = 0
        var before = 100.0
        while (world.status == Status.PLAYING && world.tick < 60 * 30 && log.none { it is Escaped }) {
            val mark = marked.mapNotNull(world::foe).filter { it.hp > 0.0 && it.id in world.visible }.minByOrNull { distance(it.pos, world.soldier.pos) }
            val down = hitAt.let { it != null && world.tick - it < 45 }
            rules.step(world, Input(tap = mark?.id, holdFire = broken || mark == null, aad = down))
            if (world.events.any { it is Event.Hit && it.target == world.soldier.id }) hitAt = world.tick
            log += world.events
            val breaks = NerveLost(1, NerveLevel.BROKEN) in world.events
            if (breaks) brokenAt = world.tick
            assertEquals(breaks, Surrendered(7) in world.events, "He gives up in the very tick")
            val morale = Morale.of(world)[1]!!.morale
            val quiet = world.events.none { it is Event.Kill || it is Event.Hit }
            if (!broken && quiet && Squads.of(world).all.single().state == Mood.ENGAGED) {
                engagedTicks++
                assertEquals(before, morale, "Nobody recovers in the middle of a fight")
            }
            before = morale
            broken = broken || breaks
        }

        assertEquals(Status.PLAYING, world.status, "The soldier lives, at ${world.tick}")
        val shots = log.count { it is Event.Shot && it.who != world.soldier.id }
        assertEquals(true, shots >= 10 && hitAt != null, "They shoot back and hit him, with $shots rounds")
        assertEquals(marked.toSet(), log.filterIsInstance<Event.Kill>().map { it.target }.toSet())
        assertEquals(listOf(NerveLevel.SHAKEN, NerveLevel.BROKEN), log.filterIsInstance<NerveLost>().map { it.level })
        assertEquals(true, engagedTicks > 30, "They saw him and fought for $engagedTicks ticks")
        assertEquals(listOf(7L), log.filterIsInstance<Surrendered>().map { it.who })
        assertEquals(true, distance(world.foe(7)!!.pos, world.soldier.pos) <= 20.0)
        assertEquals(listOf("ak"), world.items.filter { distance(it.pos, world.foe(7)!!.pos) < 0.01 }.map { it.itemId })
        assertEquals(listOf(8L), log.filterIsInstance<Escaped>().map { it.who }, "The far one runs for the gate")
        assertEquals(true, world.tick - brokenAt in 1..210, "Eighteen metres at four a second and the turn, not ${world.tick - brokenAt} ticks")
        assertEquals(emptyList(), Morale.of(world).deeds)
    }
}
