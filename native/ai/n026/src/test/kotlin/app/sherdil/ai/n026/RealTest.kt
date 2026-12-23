package app.sherdil.ai.n026

import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.Mood
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.world
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals

/** The whole chain of real phases, from a scenario as an author writes it. Only the player's buttons are played. */
class RealTest {
    @Test
    fun `Real · a squad breaks and a man near the soldier gives up`() {
        val rifle = FoeKind.BANDOOKCHI
        // They all look north, where he stands.
        val men = listOf(
            ScenarioFoe(1, FoeKind.SARDAR, Vec2(50.0, 64.0)),
            ScenarioFoe(2, rifle, Vec2(44.0, 64.0)), ScenarioFoe(3, rifle, Vec2(56.0, 64.0)), ScenarioFoe(4, rifle, Vec2(41.0, 62.0)),
            ScenarioFoe(5, rifle, Vec2(59.0, 62.0)), ScenarioFoe(6, rifle, Vec2(62.0, 60.0)),
            ScenarioFoe(7, rifle, Vec2(53.0, 65.0)), ScenarioFoe(8, rifle, Vec2(50.0, 80.0)),
        )
        val gate = Vec2(50.0, 98.0)
        val plan = SquadPlan(listOf(PlannedSquad(1, men.map { it.id })), listOf(EntryPoint(1, gate, EntryKind.EDGE)))
        val world = Scenario("breaking", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0), foes = men).world(1, plan)
        val rules = Rules.BASE.withMorale()

        // The player shoots them in this order, and lowers his rifle when they break.
        val order = listOf(1L, 2L, 3L, 4L, 5L, 6L)
        val log = mutableListOf<Event>()
        var broken = false
        var brokenAt = 0L
        var engagedTicks = 0
        var before = 100.0
        while (world.status == Status.PLAYING && world.tick < 60 * 30 && log.none { it is Escaped }) {
            rules.step(world, Input(tap = order.find { world.foe(it)!!.hp > 0.0 }, holdFire = broken))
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
        assertEquals(order, log.filterIsInstance<Event.Kill>().map { it.target })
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
