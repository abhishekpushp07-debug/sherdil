package app.sherdil.ai.squads

import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.withMinds
import app.sherdil.ai.pressure.withPressure
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.raise
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The real rules, senses, minds and squads. The tests place men on a map. One also puts a vague sound in a man's ears. */
class ChainTest {
    private val rules = Rules.BASE.withMinds().withPressure().withSquads()

    /** Man 1 faces north and sees the soldier 20 m before him. A high wall hides the soldier from everyone else. */
    private fun ambush(first: FoeKind = FoeKind.BANDOOKCHI) = Scenario(
        "ambush", Size(200.0, 200.0), soldier = Vec2(50.0, 40.0),
        cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(56.0, 50.0, 140.0, 1.0))),
        foes = listOf(man(1, 50.0, 60.0, first), man(2, 74.0, 60.0), man(3, 76.0, 60.0), man(4, 150.0, 60.0, FoeKind.RADIOWALA), man(5, 72.0, 62.0)),
    ).world(1, SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3)), PlannedSquad(2, listOf(4)), PlannedSquad(3, listOf(5)))))

    private fun World.state(foe: Long) = mindOf(this, foe(foe)!!).state

    /** Plays until the first event of this kind, and answers with it. */
    private inline fun <reified T : Event> until(world: World, crossinline wanted: (T) -> Boolean = { true }): T {
        repeat(300) {
            rules.step(world, Input(holdFire = true))
            world.events.filterIsInstance<T>().firstOrNull { wanted(it) }?.let { return it }
        }
        error("No ${T::class.simpleName} in 10 s")
    }

    @Test
    fun `Squad · a real sighting reaches the mate in earshot`() {
        val world = ambush()
        val shout = until<Shout>(world)
        assertEquals(1, shout.who)
        assertEquals(world.soldier.pos, shout.contact.place)

        // For 3 s more the news stays with both men, and the man at 26 m knows nothing.
        val (seer, near, away) = Squads.of(world).all.first().members
        repeat(90) {
            assertEquals(listOf(shout.contact, shout.contact, null), listOf(seer, near, away).map { it.contact }, "Tick ${world.tick}")
            assertEquals(shout.contact, Squads.of(world).all.first().lastKnown)
            rules.step(world, Input(holdFire = true))
            // One tick later he thinks of the place he was told.
            assertEquals(shout.contact.place, assertIs<State.Alert>(world.state(2), "Tick ${world.tick}").lastKnown)
            assertEquals(State.Routine, world.state(3))
            // A stranger in earshot of the shout learns nothing from it.
            assertNull(Squads.of(world).all.last().members.single().contact)
            assertEquals(State.Routine, world.state(5))
        }
        assertIs<State.Combat>(world.state(1))
        assertEquals(Mood.ENGAGED, Squads.of(world).all.first().state)
    }

    @Test
    fun `Squad · a report beats a sound the radio man heard himself`() {
        val world = ambush(first = FoeKind.RADIOWALA)
        val report = until<Radio>(world).contact
        // One tick after the sighting he heard something vague elsewhere.
        val listener = world.foe(4)!!
        Senses.of(world)[listener].heard = Heard(Vec2(170.0, 60.0), world.tick, radius = 20.0, blur = 15.0)
        raise(world, listener, Notice.SUSPICIOUS, Vec2(170.0, 60.0))
        rules.step(world, Input(holdFire = true))
        assertIs<State.Suspicious>(world.state(4))

        until<Told>(world) { it.receiver == 4L }
        val receiver = Squads.of(world).all.elementAt(1)
        repeat(90) {
            rules.step(world, Input(holdFire = true))
            assertEquals(listOf(report, report), listOf(receiver.members.single().contact, receiver.lastKnown), "Tick ${world.tick}")
            assertEquals(report.place, assertIs<State.Alert>(world.state(4)).lastKnown)
        }
    }

    @Test
    fun `Squad · a man who only heard the shot shouts once`() {
        // The shot carries 60 m, so only man 1 hears it. The wall hides the soldier from both.
        // It also muffles the shot, so he knows only the 6 m square it came from (N021.25).
        val world = Scenario(
            "shot", Size(200.0, 200.0), soldier = Vec2(50.0, 40.0),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(56.0, 50.0, 140.0, 1.0))),
            foes = listOf(man(1, 100.0, 62.0), man(2, 124.0, 62.0)),
        ).world(1, SquadPlan(listOf(PlannedSquad(1, listOf(1, 2)))))
        val shot = rules.with(Stage.FIRE) { if (it.tick == 9L) it.events += Event.Noise(it.soldier.id, it.soldier.pos, radius = 60.0) }
        val shouts = mutableListOf<Shout>()
        repeat(70) {
            shot.step(world, Input(holdFire = true))
            shouts += world.events.filterIsInstance<Shout>()
        }
        val heard = assertNotNull(Senses.of(world)[1].heard)
        assertEquals(Vec2(51.0, 39.0), heard.at)
        val contact = Contact(heard.at, seen = 9, message = 1, blur = heard.blur)
        assertEquals(listOf(1L to contact), shouts.map { it.who to it.contact })
        assertEquals(contact, Squads.of(world).all.single().members.last().contact)
        for (id in 1L..2L) assertEquals(contact.place, assertIs<State.Alert>(world.state(id)).lastKnown)
    }
}
