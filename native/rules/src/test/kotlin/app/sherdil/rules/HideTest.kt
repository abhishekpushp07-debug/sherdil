package app.sherdil.rules

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HideTest {
    private val watchers = listOf(18.0, 22.0).mapIndexed { index, y -> ScenarioFoe(index + 1L, FoeKind.BANDOOKCHI, Vec2(37.0, y)) }

    private fun yard(soldier: Vec2, vararg cover: ScenarioCover) =
        Scenario("yard", Size(60.0, 50.0), soldier, cover = cover.toList(), foes = watchers).world(seed = 7).apply {
            for (foe in foes) foe.heading = headingOf(soldier - foe.pos)
        }

    private fun World.inView() = foes.count { lineOfSight(this, it.pos, it.eyes, soldier.pos, soldier.eyes) }

    @Test
    fun `Bot · hides where no foe can see`() {
        val boulder = ScenarioCover(CoverKind.BOULDER, Shape.Circle(22.0, 20.0, 2.0))
        val farWall = ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(27.0, 17.0, 1.0, 6.0))
        val nearWall = ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(22.0, 17.0, 1.0, 6.0))
        // The boulder stands behind him, so he must walk round it. The walls stand before him, and the near one is enough.
        // In the third yard he starts with his back against the wrong side of a wall.
        val worlds = listOf(yard(Vec2(27.0, 20.0), boulder), yard(Vec2(18.0, 20.0), farWall, nearWall), yard(Vec2(28.35, 20.0), farWall))
        val behind = listOf(22.0, 22.0, 27.0)
        for ((world, x) in worlds.zip(behind)) {
            assertTrue(world.foes.all { canSee(world, it, world.soldier) }, "Both foes see him at the start")
            var aside = 0.0
            repeat(450) {
                val before = world.fingerprint()
                val input = hider(world)
                assertEquals(before, world.fingerprint(), "A pilot only looks")
                Rules.BASE.step(world, input)
                assertFalse(world.soldier.bumped, "He walked into cover at tick ${world.tick}")
                assertTrue(world.events.none { it is Event.Shot })
                aside = maxOf(aside, abs(world.soldier.pos.y - 20.0))
                if (world.tick >= 300) assertEquals(0 to Gait.STILL, world.inView() to world.soldier.gait, "Tick ${world.tick}")
            }
            val soldier = world.soldier
            assertEquals(Stance.CROUCH, soldier.stance)
            assertTrue(soldier.pos.x < x, "He stopped at ${soldier.pos}")
            if (world.cover.size == 1) assertTrue(aside > 2.0, "He never went round")
        }
        // With nowhere to hide he keeps still and holds his fire.
        assertEquals(Input(holdFire = true), hider(yard(Vec2(27.0, 20.0))))
        // With a foe on either side of the boulder, each side of it is in somebody's view.
        val between = yard(Vec2(27.0, 20.0), boulder)
        between.foes[1].pos = Vec2(5.0, 20.0)
        assertEquals(Input(holdFire = true), hider(between))
        // A wall right across the map has no way round, so the safe side of it is no use to him.
        val shut = yard(Vec2(27.0, 20.0), ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 0.0, 1.0, 50.0)))
        assertEquals(Input(holdFire = true), hider(shut))
    }

    private fun corner(soldier: Vec2, foes: List<Vec2>, kind: CoverKind, shape: Shape) = Scenario(
        "corner", Size(60.0, 50.0), soldier, cover = listOf(ScenarioCover(kind, shape)),
        foes = foes.mapIndexed { index, at -> ScenarioFoe(index + 1L, FoeKind.BANDOOKCHI, at) },
    ).world(seed = 7)

    @Test
    fun `Bot · does not stop a step short of his hiding place`() {
        val world = corner(Vec2(23.2, 9.7), listOf(Vec2(14.7, 16.0)), CoverKind.STONE_WALL_LOW, Shape.Box(17.2, 7.9, 3.1, 2.2))
        repeat(450) { Rules.BASE.step(world, hider(world)) }
        assertEquals(Stance.CROUCH, world.soldier.stance)
        assertEquals(0, world.inView(), "He stopped at ${world.soldier.pos}")
    }

    @Test
    fun `Bot · walks quietly and does not hide from the dead`() {
        val boulder = Shape.Circle(20.0, 20.0, 2.0)
        val world = corner(Vec2(27.0, 20.0), listOf(Vec2(37.0, 20.0), Vec2(5.0, 20.0)), CoverKind.BOULDER, boulder)
        world.foes[1].hp = 0.0
        repeat(450) {
            Rules.BASE.step(world, hider(world))
            assertTrue(world.soldier.gait <= Gait.WALK, "${world.soldier.gait} at tick ${world.tick}")
        }
        assertEquals(Stance.CROUCH, world.soldier.stance)
        assertTrue(world.soldier.pos.x < 19.0, "He stopped at ${world.soldier.pos}")
    }
}
