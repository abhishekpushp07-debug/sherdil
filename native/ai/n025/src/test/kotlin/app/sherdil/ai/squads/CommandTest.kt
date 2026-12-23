package app.sherdil.ai.squads

import app.sherdil.ai.fight.fighterOf
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Shape
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CommandTest {
    /** Six riflemen, but the man with this number carries the radio. The first three come out of the gate in front. */
    private fun men(radio: Long) = Array(6) { if (it + 1L == radio) FoeKind.RADIOWALA else FoeKind.BANDOOKCHI }

    /** Plays until the squad has fought for so many seconds. */
    private fun fight(world: World, seconds: Int) = world.also {
        repeat(300) { if (Squads.of(world).all.single().state != Mood.ENGAGED) play(world, 1) }
        play(world, seconds * 30)
    }

    /** How much farther from the place the squad knows this man is than the average of the line. */
    private fun behind(world: World, radio: Long): Double {
        val squad = Squads.of(world).all.single()
        val known = squad.lastKnown!!.place
        fun metres(id: Long) = distance(world.foe(id)!!.pos, known)
        return metres(radio) - squad.members.filter { it.job == SquadRole.LINE && world.foe(it.id)!!.hostile }.map { metres(it.id) }.average()
    }

    private fun member(world: World, foe: Long) = Squads.of(world).all.single().members.single { it.id == foe }

    @Test
    fun `Squad · the commander hangs back`() {
        // Man 2 is the first out of the gate, and has to get past the others. The rest are behind the line in five seconds.
        for ((radio, seconds) in listOf(2L to 8, 3L to 5, 4L to 5, 5L to 5, 6L to 5)) {
            val results = eachSeed(1L..20L) { seed ->
                val world = fight(gate(seed, 2.5, *men(radio)).facing(seed), seconds)
                val at = world.foe(radio)!!.pos
                behind(world, radio) to world.foes.filter { it.id != radio }.minOf { distance(it.pos, at) }
            }
            println("man $radio after $seconds s: at least ${results.minOf { it.first }} m behind the line, at most ${results.maxOf { it.second }} m from a mate")
            assertTrue(results.all { it.first >= 5.0 }, "Man $radio: $results")
            assertTrue(results.all { it.second <= 20.0 }, "Man $radio: $results")
        }
    }

    @Test
    fun `Squad · a commander without cover behind him or without a line fights where he is`() {
        // There is no cover behind the line. He takes the best there is, and does not run into the open.
        val open = gate(1, 2.5, *men(2)).run { copy(cover = cover.filter { (it.shape as Shape.Box).y > 40.0 }) }
        val world = fight(open.facing(1), 8)
        assertTrue(world.foe(2)!!.pos.y > 40.0)
        assertNotNull(fighterOf(world, world.foe(2)!!).spot)

        // Alone he has nobody to stay behind.
        val alone = fight(gate(1, 2.5, FoeKind.RADIOWALA).facing(1), 5)
        val free = gate(1, 2.5, FoeKind.RADIOWALA).copy(setups = emptyList()).facing(1)
        play(free, alone.tick.toInt())
        assertEquals(free.foe(1)!!.pos, alone.foe(1)!!.pos)

        // Two leaders without a line still keep their distance from each other. Nobody moves for less than half a metre.
        val apart = eachSeed(1L..20L) { seed ->
            fight(gate(seed, 2.5, FoeKind.RADIOWALA, FoeKind.SARDAR).facing(seed), 6).foes.let { (one, other) -> distance(one.pos, other.pos) }
        }
        assertTrue(apart.all { it >= 3.5 }, "$apart")

        // Everybody else falls while he runs back. He finishes his run and gets no other order.
        val last = gate(3, 2.5, *men(2)).facing(3)
        repeat(300) { if (member(last, 2).sent == null) play(last, 1) }
        val sent = assertNotNull(member(last, 2).sent)
        for (foe in last.foes) if (foe.id != 2L) foe.hp = 0.0
        play(last, 150)
        assertEquals(sent, member(last, 2).sent)
    }

    @Test
    fun `Squad · a commander with the soldier on top of him does not run back`() {
        /** In how many of twenty fights he is behind the gate two seconds after it began. */
        fun ranBack(metres: Double) = eachSeed(1L..20L) { seed ->
            // They have room enough, so nobody moves only to get away from a mate.
            val scene = gate(seed, 5.0, *men(2))
            val world = scene.copy(soldier = Vec2(68.0, 42.5 + metres), cover = scene.cover.filter { (it.shape as Shape.Box).y < 42.5 + metres - 2.0 }).facing(seed)
            fight(world, 2)
            (member(world, 2).sent?.at?.y ?: 99.0) < 38.0
        }.count { it }
        assertEquals(0, ranBack(13.0))
        assertTrue(ranBack(18.0) >= 10)
    }
}
