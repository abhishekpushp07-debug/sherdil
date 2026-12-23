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
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Cause
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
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

    /** The men here whose order lies at the hut. */
    private fun Raid.burners() = world.foes.map { it.id }.filter { id -> night.orders[id]?.let(night::isAtHut) == true }.sorted()

    private fun Raid.kill(vararg ids: Long) {
        act = { for (id in ids) foe(id)!!.hp = 0.0 }
        step()
    }

    @Test
    fun `Break · whenever both burners of every group fall in one tick, the next two come, down to the last man`() {
        val raid = Raid()
        raid.play(ticks(190))
        val left = raid.night.defend.probes.map { probe -> probe.men.map { it.id }.toMutableList() }
        while (left.any { it.isNotEmpty() }) {
            assertEquals(left.flatMap { it.take(2) }.sorted(), raid.burners())
            val living = left.flatten().map(raid::man)
            for (man in living) assertTrue(raid.toOrder(man.id) < 0.05, "Man ${man.id} is ${raid.toOrder(man.id)} m from his place")
            for (a in living) for (b in living) if (a.id < b.id) assertTrue(distance(a.pos, b.pos) >= 2 * BODY_RADIUS, "Men ${a.id} and ${b.id}")
            raid.kill(*raid.burners().toLongArray())
            left.forEach { men -> repeat(minOf(2, men.size)) { men.removeFirst() } }
            raid.play(ticks(6))
        }
        assertEquals(emptyList(), raid.burners())
    }

    @Test
    fun `Break · a burner who gave up and takes up arms again guards the man who came for him, and is the next to move up`() {
        val raid = Raid(only = (103L..106L).toSet())
        raid.play(ticks(45))
        assertEquals(listOf(103L, 104L), raid.burners())
        raid.world.soldier.pos = raid.man(103).pos + Vec2(0.0, 6.0)
        while (!Senses.of(raid.world)[raid.man(103)].seesNow && raid.world.tick < ticks(50)) raid.step()
        raid.act = { repeat(9) { events += Exploded(soldier.id, foe(103)!!.pos, 0.5, tick) } }
        raid.step()
        assertTrue(Surrendered(103) in raid.log, "${raid.state(103)}")
        raid.step()
        assertEquals(listOf(104L, 105L), raid.burners())
        raid.world.soldier.pos = farAway
        while (TookUpArms(103) !in raid.log && raid.world.tick < ticks(150)) raid.step().also { assertEquals(listOf(104L, 105L), raid.burners()) }
        raid.play(ticks(90))
        assertEquals(listOf(104L, 105L), raid.burners())
        assertFalse(raid.night.isAtHut(raid.man(103).pos), "He is at ${raid.man(103).pos}")
        raid.kill(104)
        raid.play(ticks(10))
        assertEquals(listOf(103L, 105L), raid.burners())
        assertTrue(raid.night.isAtHut(raid.man(103).pos))
    }

    @Test
    fun `Break · a guard called up in the middle of a fight fights on, and comes to the hut when it is over`() {
        val raid = Raid(at = Vec2(84.0, 113.0), only = (103L..106L).toSet())
        while (raid.world.tick < ticks(60) && raid.world.foe(105)?.let { raid.state(105) is State.Combat } != true) raid.step()
        assertTrue(raid.state(105) is State.Combat)
        val pinned = raid.burners()
        raid.kill(103, 104)
        raid.play(30)
        assertEquals(listOf(103L, 104L) to listOf(105L, 106L), pinned to raid.burners())
        assertTrue(raid.state(105) is State.Combat)
        raid.world.soldier.pos = farAway
        raid.play(ticks(150))
        for (id in raid.burners()) assertTrue(raid.night.isAtHut(raid.man(id).pos), "Man $id is at ${raid.man(id).pos}, ${raid.state(id)}")
    }

    @Test
    fun `Break · a group that comes in by another group's entry burns the hut with two men as well`() {
        val raid = Raid(at = Vec2(150.0, 178.0), only = (107L..111L).toSet())
        raid.play(ticks(79))
        assertEquals(emptySet(), raid.world.foes.map { it.id }.toSet())
        raid.play(ticks(3))
        assertTrue(raid.world.foes.isNotEmpty() && raid.world.foes.all { it.pos.x < 100 }, "${raid.world.foes.map { it.id to it.pos }}")
        raid.world.soldier.pos = farAway
        raid.play(ticks(70))
        assertEquals((107L..111L).toSet(), raid.world.foes.map { it.id }.toSet())
        assertEquals(2, raid.burners().size)
        for (id in 107L..111L) assertTrue(raid.toOrder(id) < 0.05, "Man $id")
    }

    @Test
    fun `Break · a night copied while a man moves up goes on the same`() {
        val raid = Raid()
        raid.play(ticks(45))
        raid.kill(103)
        for (after in listOf(0, 1, 10)) {
            raid.play(after)
            val twin = Raid().also { it.world = raid.world.copy() }
            twin.play(60)
            val copy = Raid().also { it.world = raid.world.copy() }
            raid.play(60)
            assertEquals(twin.world.fingerprint(), raid.world.fingerprint())
            copy.play(60)
            assertEquals(raid.world.fingerprint(), copy.world.fingerprint())
        }
        assertTrue(raid.night.isAtHut(raid.man(105).pos))
    }

    @Test
    fun `Break · after a burnt hut the last step begins with the first two men again`() {
        val attempt = Attempt(chowki7(), NIGHT_RULES, 5)
        with(attempt.world) {
            foes.clear()
            soldier.pos = farAway
            Night.of(this).arrived = 0
            Night.of(this).spotStates.fill(SpotState.SPENT)
        }
        fun lose(): List<Set<Long>> {
            val pairs = mutableListOf<Set<Long>>()
            while (attempt.world.status == Status.PLAYING && attempt.world.tick < ticks(120)) {
                attempt.step(Input(holdFire = true))
                val night = Night.of(attempt.world)
                night.orders.filter { night.isAtHut(it.value) }.keys.let { if (it != pairs.lastOrNull()) pairs += it.toSet() }
                if (night.hutLoss == 10) attempt.world.foe(103)?.hp = 0.0
            }
            assertEquals(Status.LOST, attempt.world.status)
            return pairs
        }
        val first = lose()
        assertTrue(first.containsAll(listOf(setOf(103L, 104L), setOf(104L, 105L))), "$first")
        attempt.retry()
        assertEquals(first, lose())
    }

    @Test
    fun `Break · the scout burns the hut, and his radio can be taken where he falls there`() {
        val raid = Raid(only = setOf(112))
        raid.play(ticks(190))
        assertEquals(listOf(112L), raid.burners())
        val at = raid.man(112).pos
        assertTrue(raid.night.isAtHut(at))
        raid.kill(112)
        raid.step()
        assertEquals(at, raid.night.radioAt)
        raid.night.pressure = raid.world.tick - ticks(210)
        raid.world.soldier.pos = at + Vec2(-1.0, 0.0)
        raid.play(2)
        raid.step(Input(take = ChowkiId.RADIO, holdFire = true))
        raid.step()
        assertTrue(raid.night.radioHeld)
    }
}
