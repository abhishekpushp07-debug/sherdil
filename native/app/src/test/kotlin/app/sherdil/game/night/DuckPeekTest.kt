package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test
import java.nio.FloatBuffer

class DuckPeekTest {
    private val bind = solve(BIND)

    private fun FloatBuffer.point(offset: Int, p: Vec3): Vec3 {
        fun axis(n: Int): Double {
            val i = offset + n
            return get(i) * p.x + get(i + 4) * p.y + get(i + 8) * p.z + get(i + 12)
        }
        return Vec3(axis(0), axis(1), axis(2))
    }

    private fun approach(hold: Boolean) {
        val game = NightSession()
        val world = game.world
        val man = world.soldier
        val actor = PatrolPose(man.id, true)
        actor.observe(world)
        game.frame(0L)
        for (tick in 1..325) {
            val time = tick * 33_333_334L
            when (tick) {
                23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
                39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
            }
            if (game.playerShots > 0 && game.autoFire) game.toggleAutoFire()
            if (man.pos.y > 116.42) game.move(.185, 1.0, .0) else {
                game.move(.0, .0, .0)
                game.cover(hold || tick < 295 || game.playerShots > 0)
            }
            assertEquals(1, game.frame(time))
            actor.observe(world)
            if (tick < 277) continue
            assertEquals(201L, man.shelter?.cover)
            val before = world.fingerprint()
            val m = actor.matrices(world)
            val sockets = SOCKETS.getValue(man.gun!!.weapon)
            fun body(b: Bone, local: Vec3) = m.point(b.joint * JOINT_FLOATS, bind[b] * local)
            fun gun(at: Vec3) = m.point(PALETTE_FLOATS, at)
            fun miss(palm: Socket, grip: Frame) = (body(palm.bone, palm.local.at) - gun(grip.at)).length
            val gap = maxOf(miss(Socket.PALM_R, sockets.grip), miss(Socket.PALM_L, sockets.support!!))
            assertTrue("Palm slipped $gap m at $tick", gap < .001)
            val floor = snowHeight(man.pos.y)
            val height = body(Bone.HEAD, Vec3.ZERO).y - floor
            val muzzle = gun(sockets.muzzle)
            assertTrue("Muzzle inside wall at $tick", muzzle.y - floor > 1.0 || muzzle.z > 115.80)
            if (tick in 285..295 || tick >= 320 || hold && tick >= 285) {
                assertEquals(Guard.DUCKED, man.guard)
                assertTrue("Head above the edge at $tick", height < .81)
            }
            if (!hold && tick == 310) {
                assertEquals(1, game.playerShots)
                assertEquals(Guard.PEEKING, man.guard)
                assertTrue(height > 1.30 && muzzle.y - floor > 1.20)
            }
            assertEquals(before, world.fingerprint())
        }
    }

    @Test fun theDuckedAndPeekingPosesReadDifferently() = approach(false)
    @Test fun holdingCoverKeepsHisHeadBelowTheEdge() = approach(true)
}
