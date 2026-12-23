package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.*
import org.junit.Test

class CloseHoldTest {
    private val bind = solve(BIND)

    private fun FloatBuffer.point(offset: Int, at: Vec3): Vec3 {
        fun axis(n: Int): Double {
            val i = offset + n
            return get(i) * at.x + get(i + 4) * at.y + get(i + 8) * at.z + get(i + 12)
        }
        return Vec3(axis(0), axis(1), axis(2))
    }

    private fun turn(start: Double, angle: Double, metres: Double) {
        val world = Scenario("short", Size(160.0, 220.0), Vec2(80.0, 130.0),
            foes = listOf(ScenarioFoe(3L, FoeKind.PEHREDAR, Vec2(20.0, 205.0)))).world(7L)
        val man = world.soldier
        man.stance = Stance.PRONE
        man.heading = start
        val actor = PatrolPose(man.id, true)
        actor.observe(world)
        assertEquals(Weapon.INSAS, man.gun?.weapon)
        val sockets = SOCKETS.getValue(Weapon.INSAS)
        val fore = requireNotNull(sockets.support).at
        var shots = 0
        var last = .0
        for (t in 1..36) {
            if (t == 16) {
                val bearing = start + Math.toRadians(angle)
                world.foes.first().pos = man.pos + Vec2(metres * sin(bearing), -metres * cos(bearing))
            }
            Rules.BASE.step(world, Input(holdFire = t <= 15))
            actor.observe(world)
            val draw = actor.matrices(world)
            fun hand(socket: Socket) = draw.point(socket.bone.joint * JOINT_FLOATS,
                bind[socket.bone] * socket.local.at)
            fun gun(at: Vec3) = draw.point(PALETTE_FLOATS, at)
            val back = (gun(-Vec3.FORWARD) - gun(Vec3.ZERO)).unit()
            val offset = hand(Socket.PALM_L) - gun(fore)
            // A short slide on the same fore-end is allowed. Never leave the grip sideways.
            val slide = (offset dot back).coerceIn(.0, .024)
            val miss = (offset - back * slide).length
            assertTrue("Support gap $miss at $metres m on tick $t", miss < .001)
            assertTrue("Hand jumped on tick $t", kotlin.math.abs(slide - last) < .020)
            assertTrue("Trigger gap", (hand(Socket.PALM_R) - gun(sockets.grip.at)).length < .001)
            last = slide
            if (world.events.any { it is Event.Shot && it.who == man.id }) shots++
        }
        assertTrue("No shot during turn", shots > 0)
    }

    @Test fun reachingAcrossTheSlope() {
        for (metres in listOf(3.0, 4.25, 6.0)) turn(.0, 170.0, metres)
    }

    @Test fun turningBackFromADiagonal() {
        for (metres in listOf(3.0, 3.5)) turn(-PI / 4, 180.0, metres)
    }

    @Test fun foldingTheElbowWhenTurningBack() {
        for (metres in listOf(3.0, 4.25, 6.0)) turn(PI, -180.0, metres)
    }
}
