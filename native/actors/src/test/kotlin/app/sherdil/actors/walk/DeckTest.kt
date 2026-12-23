package app.sherdil.actors.walk

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Deck
import app.sherdil.rules.Gait
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Up
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.floorAt
import app.sherdil.rules.headingOf
import app.sherdil.rules.onStair
import app.sherdil.rules.treadTop
import kotlin.math.abs
import kotlin.math.sign
import kotlin.test.Test
import kotlin.test.assertTrue

/** The hut of the rules' own DecksTest: a room, a roof at 3 m and the stair to it with 17 treads along its east wall. */
class DeckTest {
    private val hut = Scenario(
        "hut", Size(100.0, 110.0), Vec2(87.65, 91.9),
        cover = listOf(
            Shape.Box(81.0, 93.0, 6.0, 0.3), Shape.Box(81.0, 98.7, 6.0, 0.3), Shape.Box(81.0, 93.3, 0.3, 2.1),
            Shape.Box(81.0, 96.9, 0.3, 1.8), Shape.Box(86.7, 93.3, 0.3, 4.1),
        ).map { ScenarioCover(CoverKind.BRICK_WALL, it) },
        zones = listOf(Zone(Shape.Box(0.0, 0.0, 100.0, 110.0), Surface.GROUND, 4.0)),
        decks = listOf(
            Deck.Stair(Shape.Box(87.0, 92.3, 1.3, 5.1), Up.SOUTH, foot = 0.0, head = 3.0, treads = 17),
            Deck.Floor(Shape.Box(87.0, 97.4, 1.3, 1.3), height = 3.0, solid = true), Deck.Floor(Shape.Box(81.0, 93.0, 6.0, 6.0), height = 3.0),
        ),
    )

    private class Case(val name: String, val measure: Measure, val onStair: Measure)

    /** On the stair he covers 1.5 m/s at most, as decision 79 asks. The rules do not hold him to it yet, so this moves him back. */
    private fun World.slow(from: Vec2) {
        val far = soldier.pos.y - from.y
        if (!onStair(from, soldier.raised) || abs(far) <= 0.05) return
        soldier.pos = Vec2(soldier.pos.x, from.y + 0.05 * sign(far))
        soldier.raised = floorAt(soldier.pos, soldier.raised) ?: soldier.raised
    }

    /** Eight starts a little farther on each time. Upstairs he turns onto the roof at the end. */
    private fun cases(up: Boolean, stance: Stance) = List(8) { part ->
        val way = if (up) 1.0 else -1.0
        val world = hut.world(1)
        world.soldier.pos = Vec2(87.65, if (up) 90.0 + part * 0.11 else 98.0 + part * 0.08)
        world.soldier.raised = if (up) 0.0 else 3.0
        world.soldier.stance = stance
        world.soldier.heading = headingOf(Vec2(0.0, way))
        val walker = Walker(world.soldier.id, 7).also { it.observe(world) }
        val figures = mutableListOf<Figure>()
        for (tick in 1..if (stance == Stance.CROUCH) 300 else 200) {
            val from = world.soldier.pos
            val stick = if (up && from.y > 98.0) Vec2(-1.0, 0.0) else Vec2(0.0, way)
            Rules.BASE.step(world, stick(Gait.WALK, stick).copy(stance = stance))
            world.slow(from)
            walker.observe(world)
            for (i in 1..4) if (tick > 1 || i == 4) figures += figure(walker.sample(i / 4.0))
        }
        fun ground(x: Double, z: Double) = 4.0 + if (x < 87.0 || z > 97.4) 3.0 else world.treadTop(Vec2(x, z), 1.5)
        val stair = figures.filter { it[Joint.PELVIS].z in 92.6..97.1 }
        Case("$stance ${if (up) "up" else "down"}, start $part", Measure(figures, 1 / 120.0, ::ground), Measure(stair, 1 / 120.0, ::ground))
    }

    private fun hold(limit: Double, cases: List<Case>, of: (Case) -> Worst) {
        val broken = cases.map { it.name to of(it) }.filter { it.second.value > limit }.sortedByDescending { it.second.value }
        assertTrue(broken.isEmpty(), "${broken.size} of ${cases.size} pass $limit: ${broken.take(4)}")
    }

    @Test fun `he walks up to the roof on the treads, with a boot down all the way up the stair`() {
        val cases = cases(up = true, Stance.STAND)
        hold(5.0, cases) { it.measure.sunk() }
        hold(5.0, cases) { it.measure.slide() }
        hold(5.0, cases) { it.measure.hover() }
        hold(25.0, cases) { it.measure.speed(true, BOOTS) }
        hold(0.0, cases) { it.onStair.flight() }
    }

    @Test fun `he goes up to the roof and down again crouched, on the treads`() {
        val cases = cases(up = true, Stance.CROUCH) + cases(up = false, Stance.CROUCH)
        hold(5.0, cases) { it.measure.sunk() }
        hold(6.0, cases) { it.measure.slide() }
        hold(5.0, cases) { it.measure.hover() }
        hold(30.0, cases) { it.measure.speed(true, BOOTS) }
        hold(60.0, cases) { it.onStair.flight() }
    }

    @Test fun `he walks down from the roof on boots that stand, and none is flung about`() {
        val cases = cases(up = false, Stance.STAND)
        hold(5.0, cases) { it.measure.slide() }
        hold(5.0, cases) { it.measure.hover() }
        hold(25.0, cases) { it.measure.speed(true, BOOTS) }
    }
}
