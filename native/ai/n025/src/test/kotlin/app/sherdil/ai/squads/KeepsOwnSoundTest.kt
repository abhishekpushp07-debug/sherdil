package app.sherdil.ai.squads

import app.sherdil.ai.minds.State
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class KeepsOwnSoundTest {
    @Test
    fun `Squad · a man on a long way follows a new sound and is not called back`() {
        val far = Scenario(
            "far", Size(400.0, 200.0), soldier = Vec2(50.0, 40.0),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(56.0, 50.0, 340.0, 1.0))),
            foes = listOf(man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 250.0, 100.0, FoeKind.RADIOWALA)),
        ).with(SquadPlan(listOf(PlannedSquad(1, listOf(1)), PlannedSquad(2, listOf(2)))))
        val world = far.world(1)
        val sound = Vec2(260.0, 190.0)
        // The report reaches man 2 at tick 78. On his way he hears a shot elsewhere.
        val rules = real.with(Stage.FIRE) { if (it.tick == 200L) it.events += Event.Noise(it.soldier.id, sound, radius = 150.0) }
        play(world, 100, rules)
        world.soldier.pos = Vec2(390.0, 20.0)
        assertEquals(Vec2(50.0, 40.0), assertIs<State.Alert>(world.state(2)).lastKnown)
        play(world, 110, rules)
        val own = assertIs<State.Alert>(world.state(2)).lastKnown
        play(world, 760, rules)
        assertEquals(own, assertIs<State.Alert>(world.state(2)).lastKnown)
    }
}
