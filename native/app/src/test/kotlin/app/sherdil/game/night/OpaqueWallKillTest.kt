package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class OpaqueWallKillTest {
    @Test fun anInRangeKillThroughAnOpaqueWallNeverRevealsTheGuard() {
        val start = kill(blocked = true)
        val world = start.session.world
        val guard = world.foes.first()
        assertFalse(guard.id in world.visible)
        assertFalse(canSee(world, world.soldier, guard))
        assertTrue(start.falls.bodies.isEmpty())
        assertTrue(start.session.bursts.effects.none { it.kind == BurstKind.HIT })
        val uniform = FloatArray(4) { -1f }
        for (slot in 0..1) {
            start.falls.mark(slot, true, uniform)
            assertArrayEquals(FloatArray(4), uniform, 0f)
        }
    }

    @Test fun theSameKillWithoutTheWallCreatesAVisibleFallAndImpact() {
        val start = kill(blocked = false)
        val guard = start.session.world.foes.first()
        assertSame(guard, start.falls.bodies.single().foe)
        assertTrue(start.session.bursts.effects.single { it.kind == BurstKind.HIT }.blood)
        val uniform = FloatArray(4)
        start.falls.mark(0, true, uniform)
        assertArrayEquals(FloatArray(4), uniform, .0f)
        val body = start.falls.bodies.single()
        body.advance(body.impact.tick + 49)
        start.falls.mark(0, true, uniform)
        assertTrue(uniform[3] >= 28f)
    }

    private fun kill(blocked: Boolean): PatrolStart {
        val start = PatrolStart()
        val session = start.session
        val world = session.world
        val player = world.soldier
        val guard = world.foes.first()
        guard.pos = Vec2(player.pos.x, player.pos.y - 4.0)
        guard.heading = Math.PI
        session.bursts.bloodEnabled = true

        Rules.EMPTY.step(world, Input())
        assertTrue("The fixture must be visible at four metres without this wall", canSee(world, player, guard))
        world.visible.clear()
        world.visible.add(guard.id)
        session.afterTick!!.invoke(world)
        start.pose(guard.id).matrices(world)

        if (blocked) {
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(player.pos.x - 1.5, player.pos.y - 2.2, 3.0, .4))
            assertFalse("Only the new brick wall occludes this guard", lineOfSight(world, player, guard))
        }
        Rules.EMPTY.step(world, Input())
        assertEquals("The wall is the only difference in sight", !blocked, canSee(world, player, guard))

        // Inject resolved damage at the renderer boundary; this does not test
        // whether normal projectiles can penetrate the wall.
        applyHit(world, Hit(guard.id, 500.0, Cause.BULLET, player.pos, player.id, Weapon.INSAS))
        assertEquals(0.0, guard.hp, 0.0)
        assertTrue(world.events.any { it is Event.Kill && it.target == guard.id })
        val fingerprint = world.fingerprint()
        session.afterTick!!.invoke(world)
        session.bursts.observe(world)
        assertEquals(fingerprint, world.fingerprint())
        return start
    }
}
