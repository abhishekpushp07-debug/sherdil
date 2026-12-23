package app.sherdil.ai.squads

import app.sherdil.ai.minds.State
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Keeping apart must never keep a man out of the fight. */
class WaitingTest {
    /** One squad, and a long wall with one gate in it at x = 100. */
    private fun wall(gap: Double, soldier: Vec2, vararg men: ScenarioFoe) = Scenario(
        "one gate", Size(200.0, 200.0), soldier,
        cover = listOf(Shape.Box(0.0, 60.0, 100.0 - gap / 2, 1.0), Shape.Box(100.0 + gap / 2, 60.0, 98.0 - gap / 2, 1.0)).map { ScenarioCover(CoverKind.BRICK_WALL, it) },
        foes = men.toList(),
    ).with(SquadPlan(listOf(PlannedSquad(1, men.map { it.id }))))

    @Test
    fun `Squad · men behind two mates who fight in a gate come through`() {
        val men = listOf(man(1, 100.0, 60.5)) + List(5) { man(2L + it, 99.0 + 1.5 * (it % 2), 70.0 + 3 * it) }
        for (seed in 1L..5L) {
            val world = wall(2.5, Vec2(100.0, 30.0), *men.toTypedArray()).world(seed)
            val fired = play(world, 3_600).only<Event.Shot>().map { it.second.who }.toSet() - world.soldier.id
            assertEquals((1L..6L).toSet(), fired, "Seed $seed: who fired in two minutes")
        }
    }

    @Test
    fun `Squad · a told man does not wait for ever behind a mate who knows nothing`() {
        // Man 1 is at his post in the gate. Man 2 is told of a place behind it.
        val world = wall(1.5, Vec2(190.0, 190.0), man(1, 100.0, 60.5), man(2, 100.0, 72.0)).world(1)
        play(world, 3)
        val squad = Squads.of(world).all.single()
        assertTrue(brief(world, world.foe(2)!!, squad.members[1], squad, Contact(Vec2(100.0, 30.0), seen = 2, message = 77)))
        play(world, 300)
        assertTrue(world.state(2) is State.Alert)
        play(world, 2_400)
        assertEquals(State.Routine, world.state(2), "He has waited ${squad.members[1].waited} ticks at ${world.foe(2)!!.pos}")
    }

    @Test
    fun `Squad · a man who finds no better place does not keep another squad from spreading`() {
        // Six men stand in a half circle on the other side, all too far apart. They look round in the same ticks as the squad in the gate.
        val soldier = Vec2(68.0, 82.0)
        val ring = List(6) { ScenarioFoe(it + 1L, FoeKind.BANDOOKCHI, soldier + forward(PI / 2 + PI * (it + 0.5) / 6) * 35.0) }
        val shares = eachSeed(1L..6L) { seed ->
            val scenario = gate(seed, 2.5, *Array(6) { FoeKind.BANDOOKCHI })
            val men = scenario.foes.map { it.copy(id = it.id + 15) }
            val world = scenario.copy(foes = ring + men).with(SquadPlan(listOf(PlannedSquad(1, ring.map { it.id }), PlannedSquad(2, men.map { it.id })))).world(seed)
            for (foe in world.foes) foe.heading = headingOf(soldier - foe.pos)
            play(world, 450)
            val near = buildList {
                repeat(25) {
                    play(world, 30)
                    for (one in men) add(men.filter { it !== one }.minOf { distance(world.foe(it.id)!!.pos, world.foe(one.id)!!.pos) } in 4.0..8.0)
                }
            }
            near.count { it }.toDouble() / near.size
        }
        assertTrue(shares.average() > 0.9, "Share of the time at four to eight metres: $shares")
    }
}
