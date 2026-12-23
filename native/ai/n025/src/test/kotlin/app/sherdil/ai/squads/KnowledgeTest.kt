package app.sherdil.ai.squads

import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stage
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Who knows what, and from whom. Everything runs on the real rules. */
class KnowledgeTest {
    private val away = Vec2(190.0, 20.0)

    /** Man 1 sees the soldier 20 m before him at tick 18, and his report is out at tick 78. */
    private val seer = man(1, 50.0, 60.0, FoeKind.RADIOWALA)
    private val called = Vec2(50.0, 40.0)

    /** Every man is a squad of his own, so only the radio joins them. */
    private fun alone(vararg men: ScenarioFoe) = walled("alone", *men).with(SquadPlan(men.map { PlannedSquad(it.id, listOf(it.id)) }))

    private fun World.member(id: Long) = Squads.of(this)[foe(id)!!]!!.members.single { it.id == id }

    private fun told(log: List<Pair<Long, Event>>, id: Long) = log.only<Told>().filter { it.second.receiver == id }

    @Test
    fun `Fingerprint · squad knowledge and calls count`() {
        val plan = SquadPlan(
            listOf(PlannedSquad(1, listOf(1, 2)), PlannedSquad(2, listOf(3))),
            listOf(EntryPoint(1, Vec2(100.0, 199.0), EntryKind.EDGE)), Reinforcements(listOf(listOf(FoeKind.DHAAVA))),
        )
        val scenario = walled("count", seer, man(2, 74.0, 60.0), man(3, 150.0, 60.0, FoeKind.RADIOWALA)).with(plan)
        val world = scenario.world(1)
        until<HelpCall>(world)
        play(world, 20)
        val squad = Squads.of(world).all.first()
        val contact = assertNotNull(squad.members[1].contact)
        val call = assertNotNull(squad.call)
        val due = Waiting(9, away, listOf(away), listOf(FoeKind.DHAAVA), since = 5_000, optional = true, call = contact)

        fun squads(change: Squads.() -> Unit): (World) -> Unit = { Squads.of(it).change() }
        fun first(change: Squad.() -> Unit) = squads { all.first().change() }
        fun mate(change: Member.() -> Unit) = first { members[1].change() }
        val others = listOf(contact.copy(place = away), contact.copy(seen = 1), contact.copy(message = 99), contact.copy(blur = 4.0))
        val changes = mapOf(
            "mood" to first { state = Mood.SEARCHING },
            "time in combat" to first { combatTicks++ },
            "nothing known" to first { lastKnown = null },
            "called before" to first { called = true },
            "no call" to first { this.call = null },
            "another caller" to first { this.call = call.copy(caller = 2) },
            "call from elsewhere" to first { this.call = call.copy(at = away) },
            "later call" to first { this.call = call.copy(due = call.due + 1) },
            "job" to mate { job = SquadRole.COMMAND },
            "half" to mate { half = Half.entries.first { it != half } },
            "order" to mate { order = Order.entries.first { it != order } },
            "man knows nothing" to mate { this.contact = null },
            "voice" to mate { voice = Voice.entries.first { it != voice } },
            "words" to mate { words = Heard(away, tick = 3, radius = 25.0, blur = 0.0) },
            "report on the air" to squads { messages += Message(sender = 1, contact, sent = 1, due = 5_000) },
            "last report" to squads { aired++ },
            "next message" to squads { nextMessage++ },
            "answered call" to squads { answered += 1L },
            "help on its way" to squads { coming += due },
            "help outside" to squads { waiting += due },
        ) + others.withIndex().flatMap { (index, other) ->
            listOf(
                "squad's contact $index" to first { lastKnown = other },
                "man's contact $index" to mate { this.contact = other },
                "call's contact $index" to first { this.call = call.copy(contact = other) },
            )
        }
        val before = world.fingerprint()
        val prints = changes.mapValues { (name, change) ->
            val other = world.copy()
            assertEquals(before, other.fingerprint())
            change(other)
            other.fingerprint().also { assertNotEquals(before, it, "Nobody notices: $name") }
        }
        assertEquals(changes.size, prints.values.toSet().size, "Two different changes look the same")

        // A replay goes through the same report and the same call to the same end.
        val live = scenario.world(1)
        val log = InputLog("count", seed = 1)
        val events = buildList {
            repeat(500) {
                val input = Input(mx = if (it in 100..110) 0.5 else 0.0, holdFire = true)
                log.record(live, input)
                addAll(play(live, 1, input = input))
            }
        }
        assertTrue(told(events, 3).isNotEmpty() && events.only<HelpCall>().any { it.second.stage == CallStage.SENT })
        assertEquals(live.fingerprint(), log.play(scenario, real).fingerprint())
        // One changed order in one tick is enough to end differently, although the next tick puts it right.
        fun meddled(tick: Long) = real.with(Stage.DAMAGE) { if (it.tick == tick) mate { order = Order.entries.first { other -> other != order } }(it) }
        assertNotEquals(live.fingerprint(), log.play(scenario, meddled(499)).fingerprint())
        assertNotEquals(live.fingerprint(), log.play(scenario, real.with(Stage.INPUT) { Squads.of(it).messages.clear() }).fingerprint())
    }

    @Test
    fun `Squad · remove a sender before delivery`() {
        val start = alone(seer, man(2, 150.0, 60.0, FoeKind.RADIOWALA)).world(1)
        until<Radio>(start)

        /** Everything the report could change about man 2. */
        fun receiver(world: World) = world.run {
            val sense = Senses.of(this)[2L]
            listOf(state(2), member(2).contact, member(2).words, Squads.of(this)[foe(2)!!]!!.lastKnown, sense.heard, sense.aware, foe(2)!!.pos)
        }
        val calm = receiver(start)
        assertEquals(State.Routine, calm[0])
        val ways = mapOf<String, (World) -> Unit>(
            "dead" to { it.foe(1)!!.hp = 0.0 },
            "surrendered" to { it.foe(1)!!.surrendered = true },
            "out" to { mindOf(it, it.foe(1)!!).out = true },
            "far" to { Senses.of(it)[1L].far = true },
            "gone" to { it.foes.remove(it.foe(1)!!) },
        )
        // At once, half way, and just before the tick in which it would arrive.
        for (tick in listOf(19L, 50L, 78L)) {
            play(start, (tick - start.tick).toInt())
            assertEquals(1, Squads.of(start).messages.size)
            for ((way, stop) in ways) {
                val world = start.copy().also(stop)
                val first = play(world, 1)
                assertEquals(calm, receiver(world), "$way at $tick, one tick later")
                val log = first + play(world, 199)
                assertEquals(emptyList(), log.only<Told>(), "$way at $tick")
                assertEquals(emptyList(), log.only<Radio>(), "$way at $tick")
                assertEquals(calm, receiver(world), "$way at $tick")
            }
        }
        // Left alone, the same sender reaches him in the very next tick.
        assertEquals(listOf(78L), told(play(start, 1), 2).map { it.first })
        play(start, 1)
        assertEquals(called, assertIs<State.Alert>(start.state(2)).lastKnown)
    }

    @Test
    fun `Squad · delay an old report`() {
        // Man 2 looks south. Man 3 is far from both.
        fun scene() = alone(seer, man(2, 150.0, 60.0, FoeKind.RADIOWALA), man(3, 20.0, 150.0, FoeKind.RADIOWALA)).world(1).also {
            for (id in 2L..3L) it.foe(id)!!.heading = PI
            play(it, 40)
        }
        val here = Vec2(150.0, 75.0)

        // He is in the middle of his own fight when the older report comes in.
        val sure = scene()
        sure.soldier.pos = here
        val own = until<Shout>(sure) { it.who == 2L }.contact
        assertTrue(own.seen in 40..77)
        val log = play(sure, (79 - sure.tick).toInt())
        assertEquals(listOf(78L to 18L), log.only<Radio>().filter { it.second.stage == RadioStage.DONE }.map { it.first to it.second.contact.seen })
        assertEquals(emptyList(), told(log, 2))
        assertEquals(listOf(own, own), listOf(sure.member(2).contact, Squads.of(sure)[sure.foe(2)!!]!!.lastKnown))
        assertEquals(here, assertIs<State.Combat>(sure.state(2)).lastKnown)

        // Man 3 sees the soldier later than that, but man 2 has him in sight again when that report comes in.
        fun shows(world: World, id: Long) = world.foe(id)!!.let {
            it.heading = PI
            (it.pos + Vec2(0.0, 15.0)).also { place -> world.soldier.pos = place }
        }
        val back = sure.copy()
        shows(back, 3)
        val between = until<Shout>(back) { it.who == 3L }.contact
        assertTrue(between.seen > own.seen)
        shows(back, 2)
        val since = play(back, 70)
        assertEquals(1, since.only<Radio>().count { (_, radio) -> radio.sender == 3L && radio.stage == RadioStage.DONE && radio.contact.seen == between.seen })
        assertEquals(emptyList(), told(since, 2))
        assertEquals(own, back.member(2).contact)

        // Without a sighting of his own the same report sends him to the old place.
        val calm = scene()
        calm.soldier.pos = away
        assertEquals(listOf(78L), told(play(calm, 39), 2).map { it.first })
        play(calm, 1)
        assertEquals(called, assertIs<State.Alert>(calm.state(2)).lastKnown)

        // A newer report counts for both of them, whether they saw the older place or were told.
        for (world in listOf(sure, calm)) {
            world.soldier.pos = away
            play(world, 20)
            val old = assertNotNull(world.member(2).contact)
            // Man 3 has turned towards the first report by now.
            val later = shows(world, 3)
            val news = until<Told>(world) { it.receiver == 2L }.contact
            assertTrue(news.seen > old.seen)
            assertEquals(later, news.place)
            assertEquals(news, world.member(2).contact)
            assertEquals(later, Senses.of(world)[2L].clue, "He would go there now")
        }
        play(calm, 1)
        assertEquals(calm.member(2).contact?.place, assertIs<State.Alert>(calm.state(2)).lastKnown)
    }

    @Test
    fun `Squad · split a squad across a ridge`() {
        // One squad, and everybody stands within 25 m of man 1. The ridge is 1 m wide and 5 m high.
        fun scene(vararg ridge: Zone) = walled(
            "ridge", seer, man(2, 62.0, 60.0), man(3, 72.0, 62.0), man(4, 74.0, 64.0, FoeKind.SARDAR),
        ).copy(zones = ridge.toList()).with(SquadPlan(listOf(PlannedSquad(1, (1L..4L).toList())))).world(1)
        fun tellings(log: List<Pair<Long, Event>>) = log.only<Told>().map { (tick, told) -> Triple(tick, told.sender, told.receiver) }

        val flat = scene()
        assertEquals((2L..4L).map { Triple(18L, 1L, it) }, tellings(play(flat, 19)))

        val world = scene(Zone(Shape.Box(66.0, 52.0, 1.0, 147.0), Surface.GROUND, 5.0))
        // The near mate hears the shout, and the Sardar gets the report two seconds later.
        assertEquals(listOf(Triple(18L, 1L, 2L), Triple(78L, 1L, 4L)), tellings(play(world, 80)))
        assertNotNull(Squads.of(world).all.single().lastKnown, "The squad knows, but that tells man 3 nothing")
        assertEquals(called, assertIs<State.Alert>(world.state(4)).lastKnown)
        assertNull(world.member(3).contact)
        assertNull(Senses.of(world)[3L].heard)
        assertEquals(State.Routine, world.state(3))

        // The Sardar sees the soldier himself, on his own side of the ridge, and calls out.
        val sardar = world.foe(4)!!
        sardar.heading = PI
        val beyond = sardar.pos + Vec2(0.0, 14.0)
        world.soldier.pos = beyond
        val shout = until<Shout>(world)
        assertEquals(4L to beyond, shout.who to shout.contact.place)
        assertEquals(shout.contact, world.member(3).contact)
        assertNull(Senses.of(world)[3L].lastSeenTick, "He saw nobody himself")
        assertNotEquals(shout.contact, world.member(2).contact, "The ridge stops this shout too")
        play(world, 1)
        assertEquals(beyond, assertIs<State.Alert>(world.state(3)).lastKnown)
    }

    private fun radios(vararg men: Long) = walled("alone", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 150.0, 60.0, FoeKind.RADIOWALA))
        .with(SquadPlan(men.map { PlannedSquad(it, listOf(it)) })).world(1)

    @Test
    fun `Squad · a report that breaks off does not even make him wary`() {
        val world = radios(1, 2)
        until<Radio>(world)
        world.foe(1)!!.hp = 0.0
        repeat(5) {
            play(world, 1)
            assertEquals(0.0, Senses.of(world)[2L].aware)
        }
    }

    @Test
    fun `Squad · a report he does not need leaves his ears alone`() {
        val world = radios(1, 2)
        world.foe(2)!!.heading = PI
        play(world, 40)
        val here = Vec2(150.0, 75.0)
        world.soldier.pos = here
        until<Shout>(world) { it.who == 2L }
        val heard = Senses.of(world)[2L].heard
        assertEquals(1, play(world, (79 - world.tick).toInt()).only<Radio>().count { it.second.sender == 1L && it.second.stage == RadioStage.DONE })
        assertEquals(heard, Senses.of(world)[2L].heard)
        assertEquals(here, Senses.of(world)[2L].clue)
        // The soldier slips away. The man looks for him where he saw him last, not where the old report put him.
        world.soldier.pos = Vec2(190.0, 20.0)
        play(world, 2)
        assertEquals(here, Senses.of(world)[2L].clue)
    }

    @Test
    fun `Squad · the older report loses, whichever has the higher number`() {
        val world = radios(1, 2)
        val foe = world.foe(2)!!
        world.soldier.pos = away
        play(world, 30)
        val squad = Squads.of(world)[foe]!!
        val news = Contact(Vec2(150.0, 90.0), seen = 25, message = 1)
        val older = Contact(called, seen = 18, message = 99)
        assertTrue(brief(world, foe, world.member(2), squad, news))
        val heard = Senses.of(world)[2L].heard
        play(world, 1)
        val before = listOf(world.state(2), world.member(2).contact, world.member(2).words, squad.lastKnown, heard)
        assertEquals(news.place, assertIs<State.Alert>(world.state(2)).lastKnown)
        // He was only told the newer place, and the older report still changes nothing for him.
        assertEquals(false, brief(world, foe, world.member(2), squad, older))
        assertEquals(before, listOf(world.state(2), world.member(2).contact, world.member(2).words, squad.lastKnown, Senses.of(world)[2L].heard))
        play(world, 1)
        assertEquals(news.place, assertIs<State.Alert>(world.state(2)).lastKnown)
    }
}
