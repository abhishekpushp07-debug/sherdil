package app.sherdil.firstnight

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.n026.NerveLost
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.n027.withDirector
import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.Told
import app.sherdil.rules.Cause
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The men of a group fight as one squad: they warn each other, and they lose heart together. */
class SquadsTest {
    private val groups = listOf(103L..106L, 107L..111L, 112L..115L).map { it.toList() }
    private val far = Vec2(20.0, 20.0)

    /** What happens in the damage stage of the next tick, and only there. */
    private var now: (World) -> Unit = {}

    /** The attack begins with the next tick, and he cannot fall. */
    private fun night(at: Vec2 = far, seed: Long = 5) = Attempt(chowki7(), Rules.BASE.with(Stage.DAMAGE) { world -> now(world).also { now = {} } }.withDirector().withOrders(), seed).apply {
        world.soldier.pos = at
        world.soldier.hp = 1e9
        with(Night.of(world)) {
            arrived = 0
            spotStates.fill(SpotState.SPENT)
        }
    }

    private fun Attempt.wait(ticks: Int, each: () -> Unit = {}) = repeat(ticks) {
        assertEquals(Status.PLAYING, world.status, "The night is over too early")
        step(Input(holdFire = true))
        Night.of(world).hutLoss = 0
        each()
    }

    private fun Attempt.squads() = Squads.of(world).all.map { squad -> squad.members.map { it.id } }

    @Test
    fun `Squads · the two guards are one squad from the first tick, and nobody can call for help`() {
        val attempt = Attempt(chowki7(), NIGHT_RULES, seed = 5)
        assertEquals(listOf(listOf(101L, 102L)), attempt.squads())
        assertEquals(emptyList(), Squads.of(attempt.world).entries)
        assertEquals(emptyList(), Squads.of(attempt.world).due)
    }

    @Test
    fun `Squads · each group is one squad from the tick it comes`() {
        val attempt = night()
        attempt.wait(ticks(80)) {
            for (group in groups) {
                val here = group.filter { id -> attempt.world.foe(id) != null }
                assertTrue(here.isEmpty() || here in attempt.squads(), "$here stand in ${attempt.squads()}")
            }
        }
        assertEquals((listOf(listOf(101L, 102L)) + groups).toSet(), attempt.squads().toSet())
    }

    @Test
    fun `Squads · a group whose entry he sees comes later and whole, by another way, and nobody stands on another`() {
        val attempt = night(Vec2(150.0, 178.0))
        attempt.world.foes.clear()
        attempt.wait(ticks(79))
        assertTrue(groups[1].none { attempt.world.foe(it) != null })
        while (attempt.world.foe(107) == null && attempt.world.tick < ticks(90)) attempt.wait(1)
        val men = groups[1].map { assertNotNull(attempt.world.foe(it), "Man $it did not come with the others") }
        assertTrue(men.all { it.pos.x < 100.0 })
        for (a in men) for (b in men) if (a.id < b.id) assertTrue(distance(a.pos, b.pos) >= 1.0, "${a.id} and ${b.id} at ${a.pos}")
        assertTrue(groups[1] in attempt.squads())
    }

    @Test
    fun `Squads · if he sees only one man's place, the group still comes in time and whole by its own entry`() {
        val attempt = night(Vec2(94.5, 114.3))
        attempt.world.foes.clear()
        attempt.wait(ticks(75))
        val men = groups[1].map { assertNotNull(attempt.world.foe(it), "Man $it is late") }
        assertTrue(men.all { it.pos.x > 120.0 }, "They come from ${men.map { it.pos }}")
        assertTrue(groups[1] in attempt.squads())
    }

    @Test
    fun `Squads · every group can walk to its goal from every entry of this night`() {
        val attempt = night()
        val probes = Night.of(attempt.world).defend.probes
        for (group in probes) for (entry in probes) for (place in group.placesAt(entry)) {
            assertNotNull(findPath(gridOf(attempt.world), place, group.goal), "Nobody can walk from $place to ${group.goal}")
        }
    }

    @Test
    fun `Squads · who sees him warns the others of his group`() {
        val attempt = night(Vec2(84.0, 114.3))
        val warned = mutableSetOf<Long>()
        attempt.wait(ticks(60)) { attempt.world.events.filterIsInstance<Told>().mapTo(warned) { it.receiver } }
        assertTrue(warned.any { it in groups[0] }, "Nobody warned anyone")
        assertTrue(warned.none { it in groups[2] }, "The men in the west are too far away to hear it")
    }

    @Test
    fun `Squads · the last man of a group that was blown apart loses heart, and he can give up`() {
        val gaveUp = (1L..12L).count { seed ->
            val attempt = night(seed = seed)
            attempt.world.foes.clear()
            attempt.wait(ticks(30))
            val squad = assertNotNull(Squads.of(attempt.world)[attempt.world.foe(103)!!]).id
            attempt.world.soldier.pos = attempt.world.foe(106)!!.pos + Vec2(4.0, 0.0)
            while (!Senses.of(attempt.world)[106].seesNow && attempt.world.tick < ticks(40)) attempt.wait(1)
            // Bullets alone do not break the last man of four. Three grenades among them do.
            now = { world ->
                for (id in 103L..105L) applyHit(world, Hit(id, 999.0, Cause.BLAST, world.soldier.pos, by = world.soldier.id))
                repeat(3) { world.events += Exploded(world.soldier.id, world.foe(106)!!.pos, 5.0, world.tick) }
            }
            val events = mutableListOf<Any>()
            attempt.wait(ticks(20)) { events.addAll(attempt.world.events) }
            assertTrue(events.any { it is NerveLost && it.squad == squad }, "Seed $seed: the group keeps its nerve")
            events.any { it is Surrendered && it.who == 106L }
        }
        assertTrue(gaveUp > 0, "Nobody ever gives up")
    }

    @Test
    fun `Squads · after a retry they are the same squads`() {
        val attempt = Attempt(chowki7(), NIGHT_RULES, seed = 5)
        attempt.world.soldier.pos = ARMOURY
        repeat(ticks(60) + 40) { attempt.step(Input(holdFire = true)) }
        fun goOn(): String {
            while (attempt.world.tick < ticks(75) && attempt.world.status == Status.PLAYING) attempt.step(Input(holdFire = true))
            return attempt.world.fingerprint()
        }
        val straight = goOn()
        attempt.world.soldier.hp = 0.0
        attempt.step(Input())
        attempt.retry()
        assertEquals(1, attempt.run)
        assertEquals(straight, goOn())
        assertTrue(groups[0] in attempt.squads())
    }
}
