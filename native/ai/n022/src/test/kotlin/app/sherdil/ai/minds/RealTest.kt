package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.math.abs
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Nothing is set by hand here. The scenario is plain, and the soldier does only what a player can tell him to do. */
class RealTest {
    @Test
    fun `Real · a man on patrol notices the soldier, goes for him, loses him and searches`() {
        val beat = listOf(Vec2(20.0, 20.0), Vec2(20.0, 36.0))
        val scenario = Scenario(
            "real", Size(80.0, 60.0), soldier = Vec2(31.0, 30.0),
            cover = listOf(
                ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(34.0, 8.0, 0.5, 20.0)),
                // A yard in the far corner, open only at the edge of the map.
                ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(52.0, 3.0, 0.5, 12.0)),
                ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(52.0, 15.0, 26.0, 0.5)),
                ScenarioCover(CoverKind.CRATE, Shape.Box(33.0, 34.0, 1.0, 1.0)),
                ScenarioCover(CoverKind.ROCK, Shape.Circle(28.0, 26.0, 0.6)),
            ),
            foes = listOf(ScenarioFoe(1, FoeKind.PEHREDAR, beat[0], Routine.Patrol(beat))),
        )
        val world = scenario.world(seed = 3)
        val foe = world.foes[0]
        val rules = Rules.BASE.withMinds()
        val changes = mutableListOf<Changed>()
        val visited = mutableSetOf<Vec2>()
        var closest = Double.POSITIVE_INFINITY
        var runs = false
        repeat(3600) {
            // The player stands still until the man points his gun at him. Then he runs along the wall and hides in the yard.
            runs = runs || world.mind().pose == Pose.AIM
            val at = world.soldier.pos
            rules.step(world, Input(
                mx = if (!runs) 0.0 else if (at.y > 5.0 && at.x < 79.0) 1.0 else if (at.y <= 5.0 && at.x > 65.0) -1.0 else 0.0,
                my = if (runs && at.x >= 79.0 && at.y > 5.0) -1.0 else 0.0,
                holdFire = true,
            ))
            changes += world.events.filterIsInstance<Changed>()
            val state = world.mind().state
            if (state is State.Lost) closest = min(closest, distance(foe.pos, state.lastKnown))
            if (state is State.Alert && world.mind().there) visited += foe.pos
        }
        val story = listOf(Why.SAW, Why.SAW, Why.CONFIRMED, Why.LOST_SIGHT, Why.SLIPPED_AWAY, Why.GAVE_UP)
        assertEquals(story, changes.map { it.why }, "${changes.map { it.to }}")
        val lost = (changes[3].to as State.Lost).lastKnown
        assertTrue(closest < distance(beat[0], lost) - 8.0, "He did not go after him: $closest m")
        assertTrue(visited.size >= 3 && visited.any { distance(it, lost) < 0.3 }, "He searched only $visited")
        assertEquals(State.Routine, world.mind().state)
        assertTrue(abs(foe.pos.x - 20.0) < 0.5 && foe.pos.y in 19.0..37.0, "He is not back on his beat but at ${foe.pos}")
    }
}
