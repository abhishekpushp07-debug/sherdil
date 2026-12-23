package app.sherdil.ai.squads

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertEquals

/** The men stand still, because only the soldier's rules run. */
class RadioPilotTest {
    private val pilot = radioPilot { Input(holdFire = true) }

    /** A rifleman at 16 m and a radio man at 30 m, both in the open. East of them is a wall. */
    private fun world(vararg men: Pair<FoeKind, Vec2> = arrayOf(FoeKind.BANDOOKCHI to Vec2(95.0, 85.0), FoeKind.RADIOWALA to Vec2(105.0, 70.0))) =
        Scenario("pilot", Size(200.0, 200.0), Vec2(100.0, 100.0), cover = wall, foes = men.mapIndexed { index, (kind, at) -> man(index + 1L, at.x, at.y, kind) }).world(1)

    private val wall get() = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(110.0, 75.0, 10.0, 1.0)))

    private fun World.play(ticks: Int) = repeat(ticks) { Rules.BASE.step(this, pilot(this)) }

    @Test
    fun `Squad · the pilot picks the visible radio man before a closer rifleman`() {
        val world = world()
        repeat(3) { Rules.BASE.step(world, Input(holdFire = true)) }
        assertEquals(1L, world.soldier.aim.target, "Left alone he takes the nearer man")
        world.play(3)
        assertEquals(2L, world.soldier.aim.target)

        // Behind a wall the pilot leaves the choice to the ordinary rules, and takes the radio man again when he shows himself.
        val open = world.foe(2)!!.pos
        world.foe(2)!!.pos = Vec2(117.0, 70.0)
        world.play(1)
        assertEquals(Input(holdFire = true), pilot(world))
        world.play(90)
        assertEquals(1L, world.soldier.aim.target)
        world.foe(2)!!.pos = open
        world.play(3)
        assertEquals(2L, world.soldier.aim.target)
    }

    @Test
    fun `Squad · the pilot asks for no radio man who is dead, has given up or is not there`() {
        val base = radioPilot { Input(tap = 7) }
        for (stop in listOf<(World) -> Unit>({ it.foe(2)!!.hp = 0.0 }, { it.foe(2)!!.surrendered = true })) {
            val world = world()
            world.play(3)
            assertEquals(2L, base(world).tap)
            stop(world)
            // What he saw in the last tick still names the man.
            assertEquals(7L, base(world).tap)
        }
        val riflemen = world(FoeKind.BANDOOKCHI to Vec2(95.0, 85.0), FoeKind.SARDAR to Vec2(105.0, 70.0))
        riflemen.play(3)
        assertEquals(7L, base(riflemen).tap)
    }

    @Test
    fun `Squad · the pilot changes nothing but the target`() {
        val world = field(man(1, 150.0, 270.0, FoeKind.RADIOWALA)).world(1)
        val base = Input(mx = 0.5, my = -0.5, sprint = true, holdFire = true)
        repeat(3) { Rules.BASE.step(world, Input(holdFire = true)) }
        assertEquals(base.copy(tap = 1), radioPilot { base }(world))
    }
}
