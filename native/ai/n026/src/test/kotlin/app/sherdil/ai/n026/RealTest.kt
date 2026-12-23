package app.sherdil.ai.n026

import app.sherdil.ai.n026.tools.MARKED
import app.sherdil.ai.n026.tools.breakingScene
import app.sherdil.ai.n026.tools.steadyPlayer
import app.sherdil.ai.squads.Mood
import app.sherdil.ai.squads.Squads
import app.sherdil.rules.Event
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals

/** The whole chain of real phases, from a scenario as an author writes it. Only the player's buttons are played. */
class RealTest {
    @Test
    fun `Real · a squad breaks and a man near the soldier gives up`() {
        val world = breakingScene().world(35)
        val rules = Rules.BASE.withMorale()
        val player = steadyPlayer()
        val log = mutableListOf<Event>()
        var broken = false
        var brokenAt = 0L
        var engagedTicks = 0
        var before = 100.0
        while (world.status == Status.PLAYING && world.tick < 60 * 30 && Escaped(8) !in log) {
            rules.step(world, player(world))
            log += world.events
            val breaks = NerveLost(1, NerveLevel.BROKEN) in world.events
            if (breaks) brokenAt = world.tick
            assertEquals(breaks, Surrendered(7) in world.events, "He gives up in the very tick")
            val morale = Morale.of(world)[1]!!.morale
            val quiet = world.events.none { it is Event.Kill || it is Event.Hit || it is Escaped }
            if (!broken && quiet && Squads.of(world).all.single().state == Mood.ENGAGED) {
                engagedTicks++
                assertEquals(before, morale, "Nobody recovers in the middle of a fight")
            }
            before = morale
            broken = broken || breaks
        }

        assertEquals(Status.PLAYING, world.status, "The soldier lives, at ${world.tick}")
        val shots = log.count { it is Event.Shot && it.who != world.soldier.id }
        assertEquals(true, shots >= 10 && log.any { it is Event.Hit && it.target == world.soldier.id }, "They shoot back and hit him, with $shots rounds")
        assertEquals(MARKED.toList(), log.filterIsInstance<Event.Kill>().map { it.target }.sorted())
        assertEquals(listOf(NerveLevel.SHAKEN, NerveLevel.BROKEN), log.filterIsInstance<NerveLost>().map { it.level })
        assertEquals(true, engagedTicks > 30, "They saw him and fought for $engagedTicks ticks")
        assertEquals(listOf(7L), log.filterIsInstance<Surrendered>().map { it.who })
        assertEquals(true, distance(world.foe(7)!!.pos, world.soldier.pos) <= 20.0)
        assertEquals(listOf("ak"), world.items.filter { distance(it.pos, world.foe(7)!!.pos) < 0.01 }.map { it.itemId })
        assertEquals(listOf(8L), log.filterIsInstance<Escaped>().map { it.who }, "The far one runs for the door")
        // Over forty seeds the longest took 221 ticks, search and turn included.
        assertEquals(true, world.tick - brokenAt in 1..225, "He takes ${world.tick - brokenAt} ticks to the door")
        assertEquals(emptyList(), Morale.of(world).deeds)
    }
}
