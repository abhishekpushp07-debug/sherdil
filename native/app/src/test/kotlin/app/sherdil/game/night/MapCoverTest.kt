package app.sherdil.game.night

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.damageCover
import org.junit.Assert.assertEquals
import org.junit.Test

class MapCoverTest {
    private fun field() = World(7L, Size(200.0, 200.0), Soldier(0L, Vec2(100.0, 100.0), 100.0), 1L)

    private fun World.footprints(): List<Shape> = buildList {
        forEachMapCover(
            circle = { x, y, radius -> add(Shape.Circle(x, y, radius)) },
            box = { left, top, right, bottom -> add(Shape.Box(left, top, right - left, bottom - top)) },
        )
    }

    @Test fun `Hud · map shows cover north up`() {
        val world = field()
        world.addCover(CoverKind.BOULDER, Shape.Circle(113.0, 94.0, 1.0))
        world.addCover(CoverKind.STONE_WALL_LOW, Shape.Box(85.0, 106.0, 3.0, 2.0))
        val expected = listOf(Shape.Circle(13.0, -6.0, 1.0), Shape.Box(-15.0, 6.0, 3.0, 2.0))
        assertEquals(expected, world.footprints())
        world.soldier.heading = Math.PI
        assertEquals(expected, world.footprints())
        world.soldier.pos = Vec2(113.0, 94.0)
        assertEquals(listOf(Shape.Circle(0.0, 0.0, 1.0), Shape.Box(-28.0, 12.0, 3.0, 2.0)),
            world.footprints())
    }

    @Test fun circleBoundaryUsesTheNearestPartOfTheFootprint() {
        val world = field()
        assertEquals(40.0, MAP_COVER_RADIUS, 0.0)
        world.addCover(CoverKind.BOULDER, Shape.Circle(142.0, 100.0, 3.0))
        world.addCover(CoverKind.BOULDER, Shape.Circle(142.0, 100.0, 2.0))
        world.addCover(CoverKind.BOULDER, Shape.Circle(142.0, 100.0, 1.0))
        world.addCover(CoverKind.BOULDER, Shape.Circle(132.0, 132.0, 3.0))
        world.addCover(CoverKind.STONE_WALL_LOW, Shape.Box(138.0, 99.0, 12.0, 2.0))
        world.addCover(CoverKind.STONE_WALL_LOW, Shape.Box(124.0, 132.0, 2.0, 2.0))
        world.addCover(CoverKind.STONE_WALL_LOW, Shape.Box(125.0, 132.0, 2.0, 2.0))
        assertEquals(
            listOf(
                Shape.Circle(42.0, 0.0, 3.0), Shape.Circle(42.0, 0.0, 2.0),
                Shape.Box(38.0, -1.0, 12.0, 2.0), Shape.Box(24.0, 32.0, 2.0, 2.0),
            ),
            world.footprints(),
        )
    }

    @Test fun liveCoverUpdatesAfterDamageAndRemoval() {
        val world = field()
        val crate = world.addCover(CoverKind.CRATE, Shape.Box(105.0, 100.0, 2.0, 2.0))
        val stone = world.addCover(CoverKind.STONE_WALL_LOW, Shape.Box(107.0, 100.0, 2.0, 2.0))
        damageCover(world, crate, CoverKind.CRATE.hp - 1.0)
        assertEquals(2, world.footprints().size)
        damageCover(world, crate, 1.0)
        assertEquals(listOf(Shape.Box(7.0, 0.0, 2.0, 2.0)), world.footprints())
        world.removeCover(stone)
        assertEquals(emptyList<Shape>(), world.footprints())
    }

    @Test fun raisedFloorHidesCoverAtOrBelowTheSoldiersFeet() {
        val world = field()
        world.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(102.0, 103.0, 2.0, 2.0))
        world.addCover(CoverKind.HUT_WALL, Shape.Box(106.0, 103.0, 2.0, 2.0))
        assertEquals(2, world.footprints().size)
        world.soldier.raised = CoverKind.STONE_WALL_HIGH.height.metres
        assertEquals(listOf(Shape.Box(6.0, 3.0, 2.0, 2.0)), world.footprints())
    }
}
