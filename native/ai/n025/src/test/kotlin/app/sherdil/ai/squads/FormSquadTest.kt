package app.sherdil.ai.squads

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FormSquadTest {
    private val places = listOf(Vec2(50.0, 60.0), Vec2(62.0, 60.0), Vec2(66.0, 62.0), Vec2(70.0, 64.0))

    /** Four men come in. Only the first can see the soldier. */
    private fun World.enter() = places.map { addFoe(FoeKind.BANDOOKCHI, it) }
    private fun World.squadOf(id: Long) = Squads.of(this)[foe(id)!!]
    private fun told(world: World) = play(world, 40).only<Told>().map { it.second.receiver }.toSet()

    @Test
    fun `Squad · men who enter together form one squad`() {
        val plan = SquadPlan(listOf(PlannedSquad(4, listOf(9))))
        for (planned in listOf(true, false)) {
            val start = walled("enter", man(9, 190.0, 190.0)).let { if (planned) it.with(plan) else it }.world(1)
            // With a plan they enter in the middle of the game, without one before the first tick.
            if (planned) play(start, 5)
            val alone = start.copy()
            val men = start.enter()
            // The order in which they are named does not matter.
            val id = formSquad(start, men.reversed())
            play(start, 1)
            for (man in men) assertEquals(id to men, start.squadOf(man)!!.let { it.id to it.members.map { member -> member.id } })
            assertEquals(listOf(9L), start.squadOf(9)!!.members.map { it.id })
            assertEquals(2, Squads.of(start).all.size)
            assertEquals(men.drop(1).toSet(), told(start), "The first man's shout reaches his mates")

            alone.enter()
            play(alone, 1)
            assertEquals(5, Squads.of(alone).all.size, "Nobody joined them")
            assertEquals(emptySet(), told(alone))
        }
    }

    @Test
    fun `Squad · a man joins one squad only`() {
        val world = walled("enter", man(9, 190.0, 190.0)).world(1)
        play(world, 1)
        val men = world.enter()
        val before = world.fingerprint()
        for (wrong in listOf(emptyList(), men + men[0], men + 77L, men + 9L)) assertFailsWith<IllegalArgumentException>("$wrong") { formSquad(world, wrong) }
        assertEquals(before, world.fingerprint(), "A refusal changes nothing")
        formSquad(world, men)
        assertNotEquals(before, world.fingerprint())
        assertFailsWith<IllegalArgumentException> { formSquad(world, men) }
    }

    private fun World.pair(count: Int = 2) = List(count) { addFoe(FoeKind.BANDOOKCHI, Vec2(74.0 + it, 60.0)) }

    @Test
    fun `Squad · a refusal before the first tick leaves the world as it was`() {
        val world = walled("enter", man(9, 190.0, 190.0)).world(1)
        val men = world.pair()
        val before = world.fingerprint()
        assertFailsWith<IllegalArgumentException> { formSquad(world, men + 77L) }
        assertEquals(before, world.fingerprint())
        assertEquals(emptySet(), world.parts.keys)
    }

    @Test
    fun `Squad · the id is free, also while help is on its way`() {
        val plan = SquadPlan(
            listOf(PlannedSquad(4, listOf(9))), listOf(EntryPoint(1, Vec2(150.0, 100.0), EntryKind.DOOR)), Reinforcements(listOf(listOf(FoeKind.DHAAVA))),
        )
        for (late in listOf(false, true)) {
            val world = walled("enter", man(9, 190.0, 190.0)).with(plan).world(1)
            play(world, 1)
            val help = assertNotNull(answer(world, HelpCall(CallStage.SENT, 4, 9, Vec2(190.0, 190.0), Contact(Vec2(50.0, 40.0), seen = 0, message = 8))))
            if (late) play(world, 1_900) else play(world, 1)
            assertEquals(if (late) 1 else 0, Squads.of(world).due.size)
            val men = world.pair()
            val id = formSquad(world, men)
            assertEquals(listOf(5L, 6L), listOf(help.id, id))
            // The help still comes as a squad of its own.
            if (!late) play(world, 1_900)
            arrive(world, help, listOf(Vec2(150.0, 100.0)))
            assertEquals(listOf(listOf(9L), listOf(men.last() + 1), men), Squads.of(world).all.map { squad -> squad.members.map { it.id } })
            for (squad in Squads.of(world).all) for (man in squad.members) assertEquals(squad.id, Squads.of(world)[world.foe(man.id)!!]?.id)
        }
    }

    @Test
    fun `Squad · a man who enters has his job from the first moment`() {
        val world = walled("enter").world(1)
        val men = listOf(FoeKind.SARDAR, FoeKind.DHAAVA).map { world.addFoe(it, Vec2(74.0, 60.0 + it.ordinal)) }
        formSquad(world, men)
        assertEquals(listOf(FoeKind.SARDAR.squad, FoeKind.DHAAVA.squad), Squads.of(world).all.single().members.map { it.job })
    }

    @Test
    fun `Squad · a squad that entered can be saved at once`() {
        val world = walled("enter", man(9, 190.0, 190.0)).world(1)
        play(world, 5)
        val men = world.pair()
        val id = formSquad(world, men)
        val again = saved(world)
        assertEquals(world.fingerprint(), again.fingerprint())
        assertEquals(world.copy().fingerprint(), again.fingerprint())
        for (man in men) assertEquals(id, Squads.of(again)[again.foe(man)!!]?.id)
        assertEquals(play(world, 600), play(again, 600))
        assertEquals(world.fingerprint(), again.fingerprint())
    }

    @Test
    fun `Squad · a dead or surrendered man in it says nothing and hears nothing`() {
        for (stop in listOf<(World, Long) -> Unit>({ w, id -> w.foe(id)!!.hp = 0.0 }, { w, id -> w.foe(id)!!.surrendered = true })) {
            val world = walled("enter", man(9, 190.0, 190.0)).world(1)
            play(world, 1)
            val men = listOf(Vec2(50.0, 60.0), Vec2(62.0, 60.0), Vec2(66.0, 62.0)).map { world.addFoe(FoeKind.BANDOOKCHI, it) }
            stop(world, men[1])
            val id = formSquad(world, men)
            assertEquals(listOf(men[2]), play(world, 40).only<Told>().map { it.second.receiver })
            val squad = Squads.of(world).all.single { it.id == id }
            assertNull(squad.members[1].job)
            assertNull(squad.members[1].contact)
        }
        // A squad of nobody but the dead stays calm for good.
        val world = walled("enter", man(9, 190.0, 190.0)).world(1)
        play(world, 1)
        val men = world.pair().onEach { world.foe(it)!!.hp = 0.0 }
        formSquad(world, men)
        play(world, 60)
        assertEquals(Mood.CALM, Squads.of(world)[world.foe(men[0])!!]?.state)
    }
}
