package app.sherdil.firstnight

import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.n026.Escaped
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.n026.Tied
import app.sherdil.ai.n026.TookUpArms
import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Cause
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Hard cases for the walk to the hut, with the whole enemy. Fear, noises and deaths come from outside, everything else is the game's own. */
class BreakOrdersTest {
    private val farAway = Vec2(20.0, 20.0)

    /** The attack begins with the next tick. What the test does to the world happens when shots would hit. */
    private inner class Raid(at: Vec2 = farAway, private val only: Set<Long> = (103L..115L).toSet()) {
        var act: World.() -> Unit = {}
        private val rules = NIGHT_RULES.with(Stage.FIRE) { it.act() }.withNight()
        var world = chowki7().start(5).apply {
            foes.clear()
            soldier.pos = at
            soldier.hp = 1e9
            with(Night.of(this)) {
                arrived = 0
                spotStates.fill(SpotState.SPENT)
            }
        }
        val night get() = Night.of(world)
        val log = mutableListOf<Event>()

        fun man(id: Long) = world.foe(id)!!
        fun state(id: Long) = mindOf(world, man(id)).state
        fun toOrder(id: Long) = distance(man(id).pos, night.orders.getValue(id))

        /** The hut never burns down here, so nothing ends the night too early. */
        fun step(input: Input = Input(holdFire = true)) {
            rules.step(world, input)
            world.foes.removeAll { it.id !in only }
            night.hutLoss = 0
            log += world.events
            act = {}
        }

        fun play(ticks: Int, input: Input = Input(holdFire = true), each: () -> Unit = {}) = repeat(ticks) {
            step(input)
            each()
        }

        /** Nine grenades at his feet break any man's nerve. */
        fun scare(id: Long) {
            act = { repeat(9) { events += Exploded(soldier.id, foe(id)!!.pos, 5.0, tick) } }
            step()
        }
    }

    @Test
    fun `Break · a man who runs away from grenades runs off the map and not to his order`() {
        val raid = Raid(only = setOf(104))
        raid.play(ticks(10))
        raid.scare(104)
        assertTrue(mindOf(raid.world, raid.man(104)).out)
        var last = raid.toOrder(104)
        while (raid.world.foe(104) != null && raid.world.tick < ticks(120)) raid.step().also {
            raid.world.foe(104)?.let { assertTrue(raid.toOrder(104) >= last - 1e-9, "He turned towards the hut at ${it.pos}") }
            raid.world.foe(104)?.let { last = raid.toOrder(104) }
        }
        assertEquals(1, raid.log.count { it == Escaped(104) })
        raid.play(ticks(40))
        assertEquals(null, raid.world.foe(104), "His order does not bring him back")
        assertEquals(1, raid.log.count { it == NightEvent.Entered(104) })
    }

    /** He gives up in front of the soldier, on open ground on his way to the hut. */
    private fun prisoner() = Raid(only = setOf(104)).apply {
        play(ticks(10))
        // He walks north, and he gives up only to a soldier he sees.
        world.soldier.pos = man(104).pos + Vec2(0.0, -1.0)
        while (!Senses.of(world)[man(104)].seesNow && world.tick < ticks(12)) step()
        world.soldier.pos = man(104).pos + Vec2(0.0, -1.0)
        scare(104)
        assertTrue(Surrendered(104) in log)
    }

    @Test
    fun `Break · a tied man stays tied, and the night does not send for him again`() {
        val raid = prisoner()
        raid.play(70, Input(tie = true))
        assertTrue(Tied(104) in raid.log)
        raid.world.soldier.pos = farAway
        raid.play(ticks(60)) { assertEquals(null, raid.world.foe(104)) }
        assertEquals(1, raid.log.count { it == NightEvent.Entered(104) })
    }

    @Test
    fun `Break · a prisoner stays where he gave up, and goes to the hut when he has taken up arms again`() {
        val raid = prisoner()
        val at = raid.man(104).pos
        raid.world.soldier.pos = farAway
        while (TookUpArms(104) !in raid.log && raid.world.tick < ticks(60)) {
            raid.step()
            if (raid.man(104).surrendered) assertEquals(at, raid.man(104).pos)
        }
        assertTrue(TookUpArms(104) in raid.log)
        raid.play(ticks(90))
        assertTrue(raid.night.isAtHut(raid.man(104).pos), "He is at ${raid.man(104).pos}")
    }

    @Test
    fun `Break · a man who heard something looks there first and goes on to the hut later`() {
        for ((radius, expected) in mapOf(30.0 to State.Suspicious::class, 150.0 to State.Alert::class)) {
            val raid = Raid(only = setOf(104))
            raid.play(ticks(12))
            // Behind him, so whoever goes to look there turns away from the hut.
            val noise = raid.man(104).pos + Vec2(0.0, 12.0)
            raid.act = { events += Event.Noise(soldier.id, noise, radius) }
            raid.step()
            while (raid.state(104) == State.Routine && raid.world.tick < ticks(14)) raid.step()
            assertEquals(expected, raid.state(104)::class)
            val before = raid.toOrder(104)
            raid.play(ticks(6))
            assertEquals(expected, raid.state(104)::class)
            assertTrue(raid.toOrder(104) > before + 1.0, "He went on to the hut: from $before to ${raid.toOrder(104)}")
            raid.play(ticks(110))
            assertTrue(raid.night.isAtHut(raid.man(104).pos), "$expected: he is at ${raid.man(104).pos}")
        }
    }

    @Test
    fun `Break · nobody moves twice in a tick while he sees, hears and hunts the soldier`() {
        val raid = Raid(at = Vec2(84.0, 112.0))
        val states = mutableSetOf<String?>()
        val before = mutableMapOf<Long, Vec2>()
        raid.play(ticks(100)) {
            for (foe in raid.world.foes) {
                states += raid.state(foe.id)::class.simpleName
                before.put(foe.id, foe.pos)?.let {
                    assertTrue(distance(it, foe.pos) <= foe.kind.speed * DT + 1e-9, "Man ${foe.id} moved ${distance(it, foe.pos)} m at ${raid.world.tick}")
                }
            }
            if (raid.world.tick == ticks(60).toLong()) raid.world.soldier.pos = Vec2(60.0, 120.0)
        }
        assertTrue(states.containsAll(listOf("Routine", "Combat", "Lost", "Alert")), "$states")
    }

    @Test
    fun `Break · every man of a group reaches his own place in the row`() {
        val raid = Raid()
        fun settled(probe: Int) {
            for (man in raid.night.defend.probes[probe].men) assertTrue(raid.toOrder(man.id) <= 0.3 + 1e-9, "Man ${man.id} is ${raid.toOrder(man.id)} m from his place at ${raid.world.tick}")
        }
        raid.play(600)
        settled(2)
        raid.play(ticks(140) - 600)
        for (probe in 0..2) settled(probe)
        raid.play(ticks(60))
        for (probe in 0..2) settled(probe)
        val places = raid.night.orders.values.toList()
        assertEquals(places.size, places.toSet().size)
    }

    @Test
    fun `Break · the west group turns on tick 600 and on tick 4200, and not one tick away from them`() {
        val raid = Raid(only = (112L..115L).toSet())
        val west = raid.night.defend.probes[2]
        fun middle() = raid.night.orders.filterKeys { it >= 112 }.values.let { all -> Vec2(all.sumOf { it.x } / 4, all.sumOf { it.y } / 4) }
        val turns = mutableListOf<Pair<Long, Vec2>>()
        raid.play(4300) {
            val now = middle()
            if (turns.isEmpty() || distance(turns.last().second, now) > 0.01) turns += raid.world.tick - 1 - raid.night.pressure!! to now
        }
        assertEquals(listOf(0L, 600L, 4200L), turns.map { it.first })
        // Two of the four burn the hut and two guard them, 3 m farther west.
        for ((turn, place) in turns.zip(listOf(west.wait, west.hide, west.goal + Vec2(-1.5, 0.0)))) assertTrue(distance(turn.second, place) < 1e-6)
    }

    @Test
    fun `Break · a man who falls on the tick his order changes stays down and nobody takes his place`() {
        val raid = Raid(only = (112L..115L).toSet())
        raid.play(600)
        val at = raid.man(113).pos
        raid.act = { applyHit(this, Hit(113, 999.0, Cause.FALL, foe(113)!!.pos, by = null)) }
        raid.step()
        assertEquals(0.0, raid.man(113).hp)
        raid.play(ticks(150))
        assertEquals(at, raid.man(113).pos)
        assertEquals(4, raid.log.count { it is NightEvent.Entered && it.foe >= 112 })
        assertEquals(4, raid.world.foes.size)
    }

    @Test
    fun `Break · a copy made in the middle of the walk goes on exactly like the night itself`() {
        // The first ticks hold the path searches, and the others the walk, a noise and the turn of the west group.
        for (at in (1..12) + listOf(300, 599, 601, ticks(71))) {
            val raid = Raid()
            raid.play(at)
            val copy = Raid().also { it.world = raid.world.copy() }
            assertEquals(raid.world.fingerprint(), copy.world.fingerprint())
            for (tick in 1..90) {
                if (tick == 20) for (one in listOf(raid, copy)) one.act = { events += Event.Noise(soldier.id, Vec2(84.0, 150.0), 60.0) }
                raid.step()
                copy.step()
                assertEquals(raid.world.fingerprint(), copy.world.fingerprint(), "Copied at $at, $tick ticks later")
            }
        }
    }

    @Test
    fun `Break · the same night twice is the same in every tick, wherever the soldier stands`() {
        for (at in listOf(farAway, Vec2(84.0, 112.0))) {
            val one = Raid(at)
            val two = Raid(at)
            one.play(ticks(80)) {
                two.step()
                if (one.world.tick % 10 == 0L) assertEquals(one.world.fingerprint(), two.world.fingerprint())
            }
        }
    }

    @Test
    fun `Break · when the post is safe the men at the hut and the men still on their way stay where they are`() {
        val raid = Raid()
        raid.play(ticks(75))
        raid.night.pressure = raid.world.tick - ticks(210)
        raid.step()
        assertTrue(raid.night.postHeld)
        val places = raid.world.foes.associate { it.id to it.pos }
        assertTrue(raid.world.foes.any { raid.night.isAtHut(it.pos) } && raid.world.foes.any { !raid.night.isAtHut(it.pos) })
        raid.play(ticks(30)) { assertFalse(raid.night.orders.isNotEmpty()) }
        for (foe in raid.world.foes) assertTrue(distance(places.getValue(foe.id), foe.pos) < 1.0, "Man ${foe.id} went from ${places[foe.id]} to ${foe.pos}")
        assertEquals(0, raid.night.hutLoss)
    }

    @Test
    fun `Break · a man on his way is drawn walking, and upright even if he crouched before`() {
        val raid = Raid(only = setOf(104))
        raid.play(ticks(5))
        raid.man(104).stance = Stance.CROUCH
        raid.play(ticks(5)) {
            assertEquals(Pose.WALK to Stance.STAND, mindOf(raid.world, raid.man(104)).pose to raid.man(104).stance)
        }
    }
}
