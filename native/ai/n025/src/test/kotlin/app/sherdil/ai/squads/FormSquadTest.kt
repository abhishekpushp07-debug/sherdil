package app.sherdil.ai.squads

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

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
}
