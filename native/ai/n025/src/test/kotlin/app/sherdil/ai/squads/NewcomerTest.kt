package app.sherdil.ai.squads

import app.sherdil.ai.minds.State
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NewcomerTest {
    private val help = listOf(FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.DHAAVA)
    private val entry = Vec2(150.0, 100.0)
    private val rules = real.withArrivals()

    /** Man 1 fights the soldier in the west and calls. The entry lies in the east, behind the wall. */
    private fun fight(seed: Long) = walled("new", man(1, 50.0, 60.0, FoeKind.RADIOWALA))
        .with(SquadPlan(listOf(PlannedSquad(1, listOf(1))), listOf(EntryPoint(1, entry, EntryKind.DOOR)), Reinforcements(listOf(help)))).world(seed)

    /** The call that went out. */
    private fun called(world: World): HelpCall {
        until<HelpCall>(world)
        return until<HelpCall>(world) { it.stage == CallStage.SENT }
    }

    /** Plays until the squad stands at its entry, and answers with the ids of its men. The event names the call that brought them. */
    private fun arrival(world: World, call: HelpCall?): List<Long> {
        repeat(2_400) {
            val arrived = play(world, 1, rules).only<Arrived>().singleOrNull()?.second
            if (arrived != null) assertEquals(call?.contact, arrived.call)
            if (arrived != null) return world.foes.takeLast(help.size).map { it.id }
        }
        error("Nobody came")
    }

    private fun member(world: World, foe: Long) = Squads.of(world)[world.foe(foe)!!]!!.members.single { it.id == foe }

    @Test
    fun `Squad · newcomers arrive alert and briefed`() {
        for (seed in 1L..5L) {
            val world = fight(seed)
            val call = called(world)
            // The fight goes on for a moment, so man 1 knows more than he radioed. Then the soldier is far away, and nobody sees him.
            play(world, 60, rules)
            world.soldier.pos = Vec2(190.0, 20.0)
            val now = world.soldier.pos

            val men = arrival(world, call)
            val called = call.contact.place
            val start = men.associateWith { world.foe(it)!!.pos }
            assertTrue(start.values.all { distance(it, entry) <= 5.0 }, "One entry")
            for (man in men) assertEquals(call.contact, member(world, man).contact, "Seed $seed, man $man knows what was radioed")
            assertEquals(call.contact, Squads.of(world)[world.foe(men[0])!!]!!.lastKnown)

            // They turn alert at once, leave the entry and walk to the called place, not to where he is.
            play(world, 1, rules)
            for (man in men) assertEquals(State.Alert(called), world.state(man), "Seed $seed, man $man")
            play(world, 20 * 30, rules)
            for (man in men) {
                val at = world.foe(man)!!.pos
                val gained = distance(start.getValue(man), called) - distance(at, called)
                assertTrue(gained > 25.0, "Seed $seed, man $man came $gained m nearer")
                assertNull(Senses.of(world)[man].lastSeenTick)
            }
            assertEquals(now, world.soldier.pos)
        }
    }

    @Test
    fun `Squad · newcomers walk all the way, and search only there`() {
        val far = Scenario(
            "far", Size(400.0, 200.0), soldier = Vec2(50.0, 40.0),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(56.0, 50.0, 340.0, 1.0))), foes = listOf(man(1, 50.0, 60.0, FoeKind.RADIOWALA)),
        )
        val gate = Vec2(160.0, 100.0)
        val world = far.with(SquadPlan(listOf(PlannedSquad(1, listOf(1))), listOf(EntryPoint(1, gate, EntryKind.DOOR)), Reinforcements(listOf(help)))).world(1)
        val call = called(world)
        world.soldier.pos = Vec2(390.0, 20.0)
        val men = arrival(world, call)
        val place = call.contact.place
        val nearest = men.associateWith { Double.MAX_VALUE }.toMutableMap()
        repeat(100 * 30) {
            play(world, 1, rules)
            for (man in men) nearest[man] = minOf(nearest.getValue(man), distance(world.foe(man)!!.pos, place))
        }
        // It is more than 100 m, a minute on foot. Three men cannot all stand on one spot.
        for ((man, metres) in nearest) assertTrue(metres < 5.0, "Man $man came within $metres m only")
        // They found nobody, so it ends.
        play(world, 60 * 30, rules)
        for (man in men) assertEquals(State.Routine, world.state(man))
    }

    @Test
    fun `Squad · newcomers nobody called know nothing`() {
        val world = walled("new").with(SquadPlan(emptyList(), listOf(EntryPoint(1, entry, EntryKind.DOOR)))).world(1)
        world.soldier.pos = Vec2(190.0, 20.0)
        expectSquad(world, help, Vec2(50.0, 60.0), listOf(entry))
        val men = arrival(world, call = null)
        play(world, 300, rules)
        for (man in men) {
            assertNull(member(world, man).contact)
            assertEquals(State.Routine, world.state(man))
            assertEquals(0.0, Senses.of(world)[man].aware)
        }
        assertNull(Squads.of(world)[world.foe(men[0])!!]!!.lastKnown)
    }

    @Test
    fun `Squad · a newcomer believes his own eyes and tells the others`() {
        val world = fight(1)
        val call = called(world)
        world.soldier.pos = Vec2(190.0, 20.0)
        val men = arrival(world, call)
        // The soldier steps out in front of them, far from the called place.
        world.soldier.pos = Vec2(150.0, 75.0)
        val shout = until<Shout>(world) { it.who in men }
        assertNotEquals(call.contact.place, shout.contact.place)
        assertTrue(shout.contact.seen > call.contact.seen)
        // One who had a glimpse of his own needs no telling, and calls out himself a moment later.
        play(world, 30, rules)
        for (man in men) assertTrue(assertNotNull(member(world, man).contact).seen > call.contact.seen, "Man $man")
    }

    private val gate = Vec2(200.0, 100.0)

    /** Two men come in at tick 20 with this news from their caller. */
    private fun arrived(news: Contact) = Trial(field()).also {
        it.step(20)
        it.squads.waiting += Waiting(7, Vec2(100.0, 100.0), listOf(gate), List(2) { FoeKind.BANDOOKCHI }, since = 20, optional = true, call = news)
        arrive(it.world, it.squads.due.single(), listOf(gate, Vec2(201.0, 100.0)))
    }

    @Test
    fun `Squad · newcomers who were told do not call out what they were told`() {
        val trial = arrived(Contact(Vec2(150.0, 90.0), seen = 1, message = 9))
        trial.step(5)
        assertEquals(listOf(Alarm.ALERT, Alarm.ALERT), trial.world.foes.map { trial.alarm(it.id) })
        assertEquals(emptyList(), trial.all<Shout>())
    }

    @Test
    fun `Squad · newer news leads a newcomer on, although it is from before he came`() {
        val trial = arrived(Contact(Vec2(150.0, 90.0), seen = 1, message = 9))
        trial.step(5)
        val man = trial.world.foes[0]
        val squad = trial.squads[man]!!
        assertEquals(true, brief(trial.world, man, squad.members[0], squad, Contact(Vec2(170.0, 60.0), seen = 10, message = 12)))
        assertEquals(Vec2(170.0, 60.0), trial.sense(man.id).heard?.at)
    }

    @Test
    fun `Squad · a call that was vague stays vague for the newcomers`() {
        val news = Contact(Vec2(150.0, 90.0), seen = 1, message = 9, blur = 15.0)
        val trial = arrived(news)
        assertEquals(List(2) { news to 15.0 }, trial.world.foes.map { trial.member(it.id).contact to trial.sense(it.id).heard?.blur })
    }
}
