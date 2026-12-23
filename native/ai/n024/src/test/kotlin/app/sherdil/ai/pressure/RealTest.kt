package app.sherdil.ai.pressure

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Whole runs of a plain scenario. Nothing is set by hand, so these hold only when every phase below works too. */
class RealTest {
    /** He looks north, at a soldier behind sandbags. */
    private val sandbags = Scenario(
        id = "sandbags",
        size = Size(100.0, 100.0),
        soldier = Vec2(50.0, 40.0),
        cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(45.0, 40.7, 10.0, 0.6))),
        foes = listOf(ScenarioFoe(id = 10, FoeKind.GOLABAAZ, Vec2(50.0, 64.0))),
    )

    /** The soldier shows himself for two seconds and then holds the button. */
    private val ducks: Pilot = { Input(aad = it.tick >= 60, holdFire = true) }

    @Test
    fun `Real · whoever stays behind his cover gets a grenade, and whoever leaves its circle is unhurt`() {
        for (seed in 1L..5L) {
            fun play(pilot: Pilot): Pair<Double, List<Event>> {
                val world = sandbags.world(seed)
                val rules = Rules.BASE.withPressure()
                val events = (1..400).flatMap {
                    rules.step(world, pilot(world))
                    world.events.toList()
                }
                return world.soldier.hp to events
            }

            val (hurt, events) = play(ducks)
            val circle = events.filterIsInstance<Danger>().first()
            assertEquals(10, circle.by)
            assertTrue(distance(circle.at, sandbags.soldier) < circle.radius, "Seed $seed: the circle lies around him")
            assertTrue(hurt < 100.0, "Seed $seed: he stayed")
            assertEquals(100.0, play(careful(ducks)).first, "Seed $seed: he left the circle")
        }
    }
}
