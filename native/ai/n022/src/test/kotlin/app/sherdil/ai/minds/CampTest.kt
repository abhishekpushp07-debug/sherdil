package app.sherdil.ai.minds

import app.sherdil.ai.minds.scenarios.camp
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The camp as every phase opens it, with the real senses and a soldier who waits in his corner. */
class CampTest {
    private val rules = Rules.BASE.withMinds()
    private fun World.step() = rules.step(this, Input(holdFire = true))
    private inline fun <reified D : Duty> World.on(): List<Foe> = foes.filter { mind(it).duty is D }

    /** Where he is told to be. */
    private fun World.place(foe: Foe) = mind(foe).route.single()

    @Test
    fun `Camp · the author's plan has no mistakes`() {
        assertEquals(emptyList(), camp().problems())
        val world = camp().world(seed = 1)
        assertEquals(6, world.foes.size)
        for (foe in world.on<Duty.Fire>() + world.on<Duty.Chat>() + world.on<Duty.Work>()) {
            assertTrue(distance(foe.pos, world.place(foe)) > 3.0, "Foe ${foe.id} is at his place already, so he shows no walk")
        }
    }

    @Test
    fun `States · the camp keeps its routines for two minutes`() {
        for (seed in 1L..5L) {
            val world = camp().world(seed)
            val patrol = world.on<Duty.Patrol>().single()
            val ends = world.mind(patrol).route
            assertEquals(20.0, distance(ends[0], ends[1]), 1e-9)
            val visits = mutableListOf<Int>()
            var talked = 0
            var twin: World? = null
            repeat(3600) { index ->
                world.step()
                twin?.step()
                assertEquals(emptyList(), world.events.filterIsInstance<Changed>(), "Seed $seed, tick $index")
                talked += world.events.count { it is Chatter }
                val end = ends.indexOfFirst { distance(it, patrol.pos) < 0.01 }
                if (end >= 0 && visits.lastOrNull() != end) visits += end
                assertTrue(patrol.pos.let { distance(it, ends[0]) + distance(it, ends[1]) } < 20.1, "He leaves his beat at ${patrol.pos}")
                if (index == 1799) twin = world.copy()
                if (index >= 299 && (index + 1) % 300 == 0) {
                    for (foe in world.foes - patrol) assertTrue(distance(foe.pos, world.place(foe)) < 2.0, "Seed $seed: foe ${foe.id} is at ${foe.pos} at $index")
                    fun poses(men: List<Foe>) = men.map { world.mind(it).pose }
                    assertEquals(listOf(Pose.WARM), poses(world.on<Duty.Fire>()))
                    assertEquals(listOf(Pose.LIE), poses(world.on<Duty.Sleep>()))
                    assertEquals(listOf(Pose.WORK), poses(world.on<Duty.Work>()))
                    assertEquals(listOf(Pose.TALK, Pose.TALK), poses(world.on<Duty.Chat>()))
                    val (one, other) = world.on<Duty.Chat>()
                    assertEquals(PI, abs(turn(one.heading, other.heading)), 1e-6, "They do not face each other")
                }
            }
            assertTrue(visits.count { it == 0 } >= 2 && visits.count { it == 1 } >= 2, "He came to $visits")
            assertTrue(talked >= 10, "They said only $talked things")
            assertEquals(world.fingerprint(), twin?.fingerprint())
        }
    }

    @Test
    fun `Camp · men on one beat walk side by side and not in each other`() {
        for (copies in 1..3) {
            val plan = camp()
            val first = plan.foes.first()
            val more = (1..copies).associate { 20L + it to first.id }
            val crowded = plan.copy(
                foes = plan.foes + more.keys.map { first.copy(id = it, pos = first.pos + Vec2(0.0, 1.0 * (it - 20))) },
                setups = plan.setups.map { it.withMen(emptySet(), more) },
            )
            assertEquals(emptyList(), crowded.problems())
            val world = crowded.world(seed = 1)
            val men = world.on<Duty.Patrol>()
            assertEquals(copies + 1, men.size)
            val close = mutableListOf<Int>()
            val far = mutableMapOf<Long, Double>()
            repeat(3000) { tick ->
                world.step()
                for (a in men) for (b in men) if (a.id < b.id && distance(a.pos, b.pos) < 2 * BODY_RADIUS) close += tick
                for (man in men) far.merge(man.id, man.pos.x, ::maxOf)
            }
            // They start in a row and cross once to reach their lanes. From then on nobody touches another.
            assertTrue(close.all { it < 60 }, "$copies copies: two men are in each other at $close")
            assertTrue(far.values.all { it > 25.0 }, "Somebody does not walk the whole beat: $far")
        }
    }

    @Test
    fun `Camp · the soldier can walk out of his corner, and the crate is the bench`() {
        val world = camp().world(seed = 1)
        val worker = world.place(world.on<Duty.Work>().single())
        assertTrue(world.cover.any { it.kind == CoverKind.CRATE && metres(worker, it.shape) < 0.6 }, "He works at nothing")
        repeat(600) {
            val at = world.soldier.pos
            // First along the wall to the gap, and then through it.
            if (at.y > 30.0) rules.step(world, Input(mx = if (at.x < 39.0) 1.0 else 0.0, my = if (at.x < 39.0) 0.0 else -1.0, holdFire = true))
        }
        assertTrue(world.soldier.pos.y <= 30.0, "He is still at ${world.soldier.pos}")
    }
}
