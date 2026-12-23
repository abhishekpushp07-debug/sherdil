package app.sherdil.game.night

import app.sherdil.actors.rig.BIND
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.joint
import app.sherdil.actors.rig.solve
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import java.nio.FloatBuffer
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BootGroundTest {
    private val bind = solve(BIND)
    private val boots = listOf(Socket.HEEL_L, Socket.TOE_L, Socket.HEEL_R, Socket.TOE_R)

    // Transform the actual sculpted socket with the same palette the Filament vertex shader reads.
    private fun clearance(data: FloatBuffer, socket: Socket, raised: Double): Double {
        val rest = bind[socket.bone] * socket.local.at
        fun axis(i: Int): Double {
            val base = socket.bone.joint * JOINT_FLOATS + i
            return rest.x * data[base] + rest.y * data[base + 4] + rest.z * data[base + 8] + data[base + 12]
        }
        return axis(1) - raised - snowHeight(axis(2))
    }

    @Test fun aStandingPatrolRestsOnSnowAtSpawnAndOnBothSidesOfAllEightStepEdges() {
        val world = chowki7().start(7L)
        val soldier = world.soldier
        val guard = world.foes.first()
        fun check(z: Double, heading: Double) {
            soldier.pos = Vec2(80.0, z)
            soldier.heading = heading
            guard.pos = Vec2(95.0, z)
            guard.heading = heading
            val before = world.fingerprint()
            for (id in listOf(soldier.id, guard.id)) {
                val actor = PatrolPose(id, id == soldier.id)
                actor.observe(world)
                val draw = actor.matrices(world)
                val gaps = boots.associateWith { clearance(draw, it, 0.0) }
                assertTrue("id=$id z=$z heading=$heading, boot gaps in metres $gaps",
                    gaps.values.all { abs(it) < .035 })
            }
            assertEquals(before, world.fingerprint())
        }
        check(soldier.pos.y, soldier.heading)
        for (edge in 120..141 step 3) {
            for (delta in listOf(-.07, 0.0, .07)) {
                for (heading in listOf(0.0, Math.PI / 2, Math.PI)) check(edge + delta, heading)
            }
        }
    }

    @Test fun aMovingPatrolCrossesTheSlopeWithoutBuryingEitherBootOrFlatteningItsStride() {
        val night = NightSession()
        val world = night.world
        val man = world.soldier
        val actor = PatrolPose(man.id, true)
        actor.observe(world)
        night.afterTick = actor::observe
        night.move(.185, 1.0, 0.0)
        night.frame(0)
        var lowest = Double.POSITIVE_INFINITY
        var highest = Double.NEGATIVE_INFINITY
        var tick = 0L
        while (man.pos.y > 118.0 && tick < 240) {
            night.frame(++tick * 33_333_334L)
            val draw = actor.matrices(world)
            for (socket in boots) {
                val gap = clearance(draw, socket, man.raised)
                lowest = minOf(lowest, gap)
                highest = maxOf(highest, gap)
            }
        }
        assertTrue("Stopped short at z=${man.pos.y}", man.pos.y <= 118.0)
        assertTrue("Boot clearance ranged from $lowest to $highest metres", lowest > -.035 && highest > .05)
    }
}
