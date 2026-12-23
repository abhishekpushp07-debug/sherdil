package app.sherdil.game.night

import app.sherdil.rules.Status
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.fingerprint
import java.util.concurrent.FutureTask
import org.junit.Assert.*
import org.junit.Test

class PatrolStartTest {
    @Test fun removingAGuardDropsThePreparedGunEvenWhenItsVisibilityIdLingers() {
        val session = NightSession()
        val world = session.world
        val foe = world.foes.first()
        world.visible.add(foe.id)
        val start = PatrolStart(session)
        val before = start.pose(foe.id)
        assertNotNull(before.muzzle(world))
        val soldier = start.pose(world.soldier.id)
        // The visible list and actor lifetime can change in different stages.
        Rules.EMPTY.step(world, Input())
        world.foes.remove(foe)
        assertTrue(foe.id in world.visible)
        val removed = world.fingerprint()
        session.afterTick!!.invoke(world)
        assertNull(session.muzzle!!.invoke(foe.id))
        assertThrows(NoSuchElementException::class.java) { start.pose(foe.id) }
        assertSame(soldier, start.pose(world.soldier.id))
        assertEquals(removed, world.fingerprint())
        Rules.EMPTY.step(world, Input())
        val restored = foe.copy()
        world.foes.add(restored)
        session.afterTick!!.invoke(world)
        val replacement = start.pose(foe.id)
        assertNotSame(before, replacement)
        Rules.EMPTY.step(world, Input())
        world.visible.remove(foe.id)
        session.afterTick!!.invoke(world)
        assertSame(replacement, start.pose(foe.id))
        assertNull(session.muzzle!!.invoke(foe.id))
        Rules.EMPTY.step(world, Input())
        restored.hp = 0.0
        world.visible.add(foe.id)
        session.afterTick!!.invoke(world)
        assertThrows(NoSuchElementException::class.java) { start.pose(foe.id) }
        assertNull(session.muzzle!!.invoke(foe.id))
    }

    @Test fun theWorkerHandsOffAReadyPoseAndAnUnstartedClock() {
        val task = FutureTask { PatrolStart() }
        Thread(task, "ChowkiAssets").start()
        val start = task.get()
        val session = start.session
        val world = session.world
        val id = world.soldier.id
        val expected = NightSession().world
        assertEquals(expected.fingerprint(), world.fingerprint())
        val packed = start.pose(id).matrices(world)
        assertTrue(packed.isDirect)
        assertEquals(packed.capacity(), packed.remaining())
        val cold = PatrolPose(id, true)
        cold.observe(expected)
        assertEquals(cold.matrices(expected), packed)
        assertEquals(cold.muzzle(expected), session.muzzle!!.invoke(id))
        assertTrue(world.foes.isNotEmpty())
        val unseen = world.foes.first { it.id !in world.visible }
        assertNull(session.muzzle!!.invoke(unseen.id))
        session.frame(8_000_000_000L)
        assertEquals(0L, world.tick)
        session.move(.185,1.0,0.0)
        val x = packed.get(12)
        session.frame(8_100_000_000L)
        assertEquals(3L, world.tick)
        assertNotEquals(x, start.pose(id).matrices(world).get(12))
    }

    @Test fun retryReplacesTheOldPoseEvenBeforeTheFirstNewTick() {
        val start = PatrolStart()
        val session = start.session
        val id = session.world.soldier.id
        val old = start.pose(id)
        session.world.status = Status.LOST
        session.retry()
        assertNotSame(old, start.pose(id))
        assertEquals(0L, session.world.tick)
        assertEquals(start.pose(id).muzzle(session.world), session.muzzle!!.invoke(id))
    }
}
