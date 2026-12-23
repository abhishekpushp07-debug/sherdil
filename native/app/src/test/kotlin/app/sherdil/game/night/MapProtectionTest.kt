package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class MapProtectionTest {
    private data class Bounds(val x: Float, val y: Float, val halfWidth: Float, val halfHeight: Float) {
        fun covers(x: Float, y: Float) = x in this.x - halfWidth..this.x + halfWidth &&
            y in this.y - halfHeight..this.y + halfHeight
    }

    private class Lane {
        val man = Soldier(0L, Vec2(100.0, 110.0), 100.0)
        val target = Foe(1L, FoeKind.BANDOOKCHI, Vec2(104.0, 92.0), 100.0, Routine.Stand)
        val world = World(7L, Size(200.0, 220.0), man, 2L, listOf(target))

        init {
            man[Slot.LONG0] = world.newGun(Weapon.INSAS)
            Rules.BASE.step(world, Input(tap = target.id, holdFire = true))
            assertEquals(target.id, man.aim.target)
        }

        fun lens(scale: Int) = ChaseCamera().apply {
            resize(1280 * scale, 720 * scale)
            turn(-yawDegrees, .0)
            follow(world)
        }

        fun bounds(camera: ChaseCamera, scale: Int = 1) = buildList {
            forEachProtectedFigure(world, camera, scale.toFloat()) { x, y, w, h -> add(Bounds(x, y, w, h)) }
        }
    }

    @Test fun `Hud · nothing covers soldier or target`() {
        val lane = Lane()
        lane.target.raised = 3.0
        lane.target.stance = Stance.CROUCH
        val camera = lane.lens(1)
        val (soldier, target) = lane.bounds(camera)
        for ((body, box) in listOf(lane.man to soldier, lane.target to target)) {
            val at = body.pos
            val boot = camera.project(at.x, snowHeight(at.y) + body.raised, at.y)
            val crown = camera.project(at.x, snowHeight(at.y) + body.eyes + .2, at.y)
            assertTrue(box.covers(boot.x, boot.y))
            assertTrue(box.covers(crown.x, crown.y))
        }
        val aim = camera.projectFigure(lane.target)
        assertTrue(target.covers(aim.x - 53f, aim.y - 53f))
        assertTrue(target.covers(aim.x + 53f, aim.y + 53f))

        val scaled = lane.bounds(lane.lens(2), scale = 2)
        for ((actual, expected) in scaled.zip(listOf(soldier, target))) {
            assertEquals(expected.x, actual.x, .001f)
            assertEquals(expected.y, actual.y, .001f)
            assertEquals(expected.halfWidth, actual.halfWidth, .001f)
            assertEquals(expected.halfHeight, actual.halfHeight, .001f)
        }
    }

    @Test fun aHiddenOrRearwardTargetCannotSuppressAFieldPanel() {
        val lane = Lane()
        val camera = lane.lens(1)
        assertEquals(2, lane.bounds(camera).size)
        lane.world.addCover(CoverKind.BRICK_WALL, Shape.Box(97.0, 100.0, 12.0, .5))
        assertTrue(lane.target.id in lane.world.visible)
        assertEquals(1, lane.bounds(camera).size)

        lane.target.pos = Vec2(104.0, 145.0)
        assertTrue(canSee(lane.world, lane.man, lane.target))
        assertTrue(camera.projectFigure(lane.target).depth < .0)
        assertEquals(1, lane.bounds(camera).size)
    }
}
