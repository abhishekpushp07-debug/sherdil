package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.JOINTS
import app.sherdil.actors.rig.PALETTE_FLOATS
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import org.junit.Assert.*
import org.junit.Test

class PatrolPoseTest {
    @Test fun firingPointMatchesTheDrawnGunJointBeforeAndAfterPaletteUpload() {
        val session = NightSession()
        val world = session.world
        val man = world.soldier
        val foe = world.foes.first()
        val hero = PatrolPose(man.id, true)
        val guard = PatrolPose(foe.id, false)
        session.afterTick = { hero.observe(it); guard.observe(it) }
        session.afterTick!!.invoke(world)
        session.frame(0L)
        session.toggleCrouch()
        session.move(0.8, 0.2, 33.0)
        for (tick in 0..16) {
            session.frame(tick * 33_333_334L)
            val before = world.fingerprint()
            for (actor in listOf(hero, guard)) {
                val weapon = if (actor === hero) man.gun!!.weapon else foe.kind.weapon
                val socket = SOCKETS.getValue(weapon).muzzle
                val tip = requireNotNull(actor.muzzle(world))
                val data = FloatArray((JOINTS + 1) * 16)
                actor.matrices(world).get(data)
                fun axis(i: Int): Double {
                    val base = PALETTE_FLOATS + i
                    return data[base] * socket.x + data[base + 4] * socket.y +
                        data[base + 8] * socket.z + data[base + 12]
                }
                assertEquals(axis(0), tip.x, .00002)
                assertEquals(axis(1), tip.y, .00002)
                assertEquals(axis(2), tip.z, .00002)
                assertEquals(tip, actor.muzzle(world))
                assertEquals(data.size, actor.matrices(world).remaining())
            }
            assertEquals(before, world.fingerprint())
        }
        man[man.hand] = null
        hero.observe(world)
        assertNull(hero.muzzle(world))
    }

    @Test fun onlyThePresentationMovesAndRepeatingATickIsIdempotent() {
        val session = NightSession()
        val world = session.world
        val hero = PatrolPose(world.soldier.id, true)
        val guard = PatrolPose(world.foes.first().id, false)
        fun read(actor: PatrolPose): FloatArray {
            val before = world.fingerprint()
            actor.observe(world)
            val palette = actor.matrices(world)
            val data = FloatArray((JOINTS + 1) * 16)
            assertEquals(data.size, palette.remaining())
            palette.get(data)
            assertTrue(data.all { it.isFinite() })
            assertEquals(before, world.fingerprint())
            return data
        }
        val idle = read(hero)
        assertArrayEquals(idle, read(hero), 0f)
        val foe = read(guard)
        assertTrue(foe[12] in 60f..62f)
        assertTrue(idle[12] in 79f..81f)
        assertTrue(idle[14] in 137f..139f)
        session.afterTick = { hero.observe(it); guard.observe(it) }
        session.move(0.0,1.0,0.0)
        for (i in 0..30) session.frame(i * 33_333_334L)
        val moved = read(hero)
        assertTrue(moved[14] < idle[14] - 1)
        assertArrayEquals(moved, read(hero), 0f)
        assertTrue(moved[PALETTE_FLOATS + 14] < idle[PALETTE_FLOATS + 14] - 1)
        assertFalse(foe.contentEquals(read(guard)))
    }

    @Test fun roofHeightMovesEveryJointOnceAndAnEmptyHandHidesTheGun() {
        val world = chowki7().start(7L)
        val man = world.soldier
        man.pos = Vec2(84.0,96.0)
        fun bones(): FloatArray {
            val actor = PatrolPose(man.id, true)
            actor.observe(world)
            val data = FloatArray((JOINTS + 1) * 16)
            actor.matrices(world).get(data)
            return data
        }
        val yard = bones()
        man.raised = 3.0
        val roof = bones()
        for (joint in 0..JOINTS) {
            val y = joint * 16 + 13
            assertEquals(3f, roof[y] - yard[y], .0001f)
        }
        man[man.hand] = null
        val empty = bones()
        assertTrue((0..11).all { empty[PALETTE_FLOATS + it] == 0f })
    }
}
