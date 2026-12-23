package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.Step
import app.sherdil.rules.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.IdentityHashMap
import org.junit.Assert.*
import org.junit.Test

class EffectBudgetTest {
    private val world = chowki7().start(7L)
    private val man = world.soldier
    private val target = world.foes.first()
    private val shot = Event.Shot(man.id, Weapon.INSAS, man.pos, target.pos, target.id)
    private val start = Vec3(man.pos.x, 1.45, man.pos.y)
    private val pool = NightBursts { start }
    private val miss = Event.Miss(man.id, shot.weapon, target.id, target.pos)

    private fun advance() {
        Rules.EMPTY.step(world, Input())
        world.visible += target.id
    }

    @Test fun `Anim · effect pools stay fixed under stress`() {
        val lens = ChaseCamera().apply { resize(1280, 720); follow(world) }
        val data = ByteBuffer.allocateDirect(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.nativeOrder())
        val mesh = ShotMesh()
        val used = IdentityHashMap<NightBurst, Boolean>()
        val effects = pool.effects
        val mission = chowki7()
        val view = Attempt(mission, Rules.BASE, 7L).view().copy(
            step = mission.steps.filterIsInstance<Step.Defend>().single(), flareTicks = 405)
        val hit = Event.Hit(man.id, target.id, target.pos, 5.0, Cause.BULLET, man.pos, shot.weapon, null, false)
        val step = Event.Step(man.id, man.pos, Surface.SNOW, 7.0)
        repeat(60 * TICKS_PER_SECOND) { tick ->
            advance()
            world.events += step
            world.events += shot
            world.events += hit
            repeat(8) {
                world.events += shot
                world.events += miss
                world.events += Event.Impact(target.pos, CoverMaterial.entries[it % CoverMaterial.entries.size])
            }
            pool.observe(world)
            assertSame(effects, pool.effects)
            assertTrue("unbounded at tick $tick: ${effects.size}", effects.size in 24..ShotMesh.LIMIT)
            for (e in effects) used[e] = true
            assertTrue("allocated a fresh effect at tick $tick", used.size <= ShotMesh.LIMIT)
            assertEquals(world.tick - 1, effects.last().tick)
            assertEquals(BurstKind.MISS, effects.last().kind)
            assertEquals(start, effects.last().incoming)
            assertTrue(effects.any { it.kind == BurstKind.HIT && it.blood })
            assertTrue(effects.any { it.kind == BurstKind.STEP })
            val count = mesh.write(effects, lens, data, view)
            assertTrue(count in 1..ShotMesh.QUADS)
            assertEquals(count * ShotMesh.STRIDE * 4, data.remaining())
        }
        assertEquals(ShotMesh.LIMIT, used.size)
        assertEquals(0, data.position())
        repeat(6) { pool.finishFrame() }
        assertTrue(effects.isEmpty())
        advance()
        world.events += shot.copy(flash = false)
        pool.observe(world)
        val sole = effects.single()
        assertTrue(used.containsKey(sole))
        assertEquals(0, sole.age)
        assertNull(sole.material)
        assertNull(sole.incoming)
        assertEquals(start, sole.displayOrigin)
        assertFalse(sole.blood)
    }

    @Test fun manySimultaneousShotsCannotTransferAnEvictedRoundsImpactToANewerOne() {
        advance()
        repeat(ShotMesh.LIMIT + 1) { world.events += shot }
        world.events += miss.copy(at = man.pos)
        pool.observe(world)
        assertTrue(pool.effects.size <= ShotMesh.LIMIT)
        assertTrue(pool.effects.none { it.kind == BurstKind.TRACER && it.to.z == man.pos.y })
        assertEquals(BurstKind.MISS, pool.effects.last().kind)
        assertNull(pool.effects.last().incoming)
        pool.clear()
        assertTrue(pool.effects.isEmpty())
    }
}
