package app.sherdil.ai.squads

import app.sherdil.ai.minds.State
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A long way to a place he was only told of. */
class WalkOnTest {
    private val away = Vec2(390.0, 20.0)
    private val place = Vec2(50.0, 100.0)

    /** One man north of a high wall, and the soldier out of sight south of it. */
    private fun world(vararg more: Shape.Box, men: Int = 1) = Scenario(
        "remind", Size(400.0, 200.0), soldier = away,
        cover = (listOf(Shape.Box(0.0, 50.0, 400.0, 1.0)) + more).map { ScenarioCover(CoverKind.BRICK_WALL, it) },
        foes = List(men) { man(1L + it, 200.0, 100.0 + 4 * it) },
    ).with(SquadPlan(List(men) { PlannedSquad(1L + it, listOf(1L + it)) })).world(1)

    private fun squad(world: World, id: Long = 1) = Squads.of(world)[world.foe(id)!!]!!
    private fun words(world: World, id: Long = 1) = squad(world, id).members.single().words
    private fun tell(world: World, at: Vec2 = place, id: Long = 1) =
        assertTrue(brief(world, world.foe(id)!!, squad(world, id).members.single(), squad(world, id), Contact(at, seen = world.tick, message = 100)))

    private fun told(vararg more: Shape.Box) = world(*more).also { play(it, 5); tell(it) }

    /** The soldier stands before him for so many ticks, and is gone again. */
    private fun show(world: World, ticks: Int) {
        val man = world.foe(1)!!
        world.soldier.pos = man.pos + Vec2(0.0, 15.0)
        man.heading = PI
        play(world, ticks)
        world.soldier.pos = away
    }

    @Test
    fun `Squad · a man who fought him on the way looks for him there and not where he was told long ago`() {
        val world = told()
        play(world, 1_600)
        show(world, 60)
        val lost = generateSequence { play(world, 1); world.state(1) }.take(600).first { it is State.Alert } as State.Alert
        assertTrue(distance(lost.lastKnown, place) > 50.0)
        play(world, 5 * 30)
        assertEquals(lost.lastKnown, assertIs<State.Alert>(world.state(1)).lastKnown)
    }

    @Test
    fun `Squad · what he was told in an old alarm does not come back in a new one`() {
        val world = world()
        play(world, 5)
        tell(world, Vec2(190.0, 100.0))
        play(world, 120 * 30)
        assertEquals(State.Routine, world.state(1))
        val old = Vec2(190.0, 100.0)
        // However long he sees the soldier, he never turns back to the place of the old alarm.
        val back = (1..14).filter { ticks ->
            val again = world.copy()
            show(again, ticks)
            (1..150).any { play(again, 1); (again.state(1) as? State.Alert)?.lastKnown == old }
        }
        assertEquals(emptyList(), back)
    }

    @Test
    fun `Squad · a place nobody can reach ends the search all the same`() {
        val yard = arrayOf(Shape.Box(40.0, 90.0, 20.0, 1.0), Shape.Box(40.0, 109.0, 20.0, 1.0), Shape.Box(40.0, 90.0, 1.0, 20.0), Shape.Box(59.0, 90.0, 1.0, 20.0))
        val world = told(*yard)
        play(world, 200 * 30)
        assertEquals(State.Routine, world.state(1))
        val words = words(world)
        play(world, 60 * 30)
        assertEquals(State.Routine to words, world.state(1) to words(world))
    }

    @Test
    fun `Squad · a newer sound of his own leads him, and nobody reminds him of the old place`() {
        val world = told()
        val sound = Vec2(300.0, 100.0)
        val rules = real.with(Stage.FIRE) { if (it.tick == 305L) it.events += Event.Noise(it.soldier.id, sound, 150.0) }
        play(world, 320, rules)
        val led = assertIs<State.Alert>(world.state(1)).lastKnown
        assertTrue(distance(led, sound) < 20.0)
        val heard = Senses.of(world)[1L].heard
        play(world, 32 * 30, rules)
        assertEquals(heard, Senses.of(world)[1L].heard)
    }

    @Test
    fun `Squad · his orders stay his own words, and are repeated every twenty nine seconds only`() {
        val world = told()
        val times = mutableSetOf<Heard?>()
        repeat(65 * 30) { play(world, 1); times += words(world); assertEquals(words(world), Senses.of(world)[1L].heard) }
        assertEquals(listOf(5L, 875L, 1745L), times.map { it!!.tick })
        assertEquals(setOf(place to 0.0), times.map { it!!.at to it.blur }.toSet())
        assertEquals(5L, squad(world).members.single().contact?.seen, "Nothing new for the squad")
        // Newer news still turns him round in the middle of the way.
        tell(world, Vec2(300.0, 100.0))
        play(world, 1)
        assertEquals(Vec2(300.0, 100.0), assertIs<State.Alert>(world.state(1)).lastKnown)
    }

    @Test
    fun `Squad · every man in every squad gets there`() {
        val world = world(men = 2)
        play(world, 5)
        for (id in 1L..2L) tell(world, id = id)
        play(world, 100 * 30)
        for (id in 1L..2L) assertTrue(distance(world.foe(id)!!.pos, place) < 25.0, "Man $id")
    }

    @Test
    fun `Squad · a save on the way changes nothing`() {
        val world = told()
        play(world, 900)
        val again = saved(world)
        assertEquals(play(world, 3_600), play(again, 3_600))
        assertEquals(world.fingerprint(), again.fingerprint())
    }

    @Test
    fun `Squad · the dead and surrendered go nowhere`() {
        for (stop in listOf<(World) -> Unit>({ it.foe(1)!!.hp = 0.0 }, { it.foe(1)!!.surrendered = true })) {
            val world = told()
            play(world, 100)
            stop(world)
            val at = world.foe(1)!!.pos
            val log = play(world, 100 * 30)
            assertEquals(at, world.foe(1)!!.pos)
            assertEquals(5L, words(world)?.tick, "Nobody reminds him")
            assertEquals(emptyList(), log.map { it.second }.filter { it is Shout || it is Told })
        }
    }

    @Test
    fun `Squad · he keeps to his own words, whatever his squad has learned since`() {
        val base = world(men = 2)
        val world = Scenario("one", base.size, away, cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 50.0, 400.0, 1.0))), foes = listOf(man(1, 200.0, 100.0), man(2, 300.0, 150.0)))
            .with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))))).world(1)
        // Man 2 follows a sound of his own, and nobody ever told him anything.
        val sound = Vec2(300.0, 60.0)
        val rules = real.with(Stage.FIRE) { if (it.tick == 5L) it.events += Event.Noise(it.soldier.id, sound, 100.0) }
        play(world, 6, rules)
        val squad = squad(world)
        val news = Contact(place, seen = world.tick, message = 100)
        assertTrue(brief(world, world.foe(1)!!, squad.members[0], squad, news))
        play(world, 20, rules)
        squad.learn(news.copy(place = Vec2(390.0, 190.0), seen = world.tick, message = 101))
        val heard = Senses.of(world)[2L].heard
        assertTrue(heard != null && world.state(2) is State.Alert && squad.members[1].words == null)
        play(world, 31 * 30, rules)
        assertEquals(place, Senses.of(world)[1L].heard?.at)
        assertEquals(heard, Senses.of(world)[2L].heard)
    }
}
