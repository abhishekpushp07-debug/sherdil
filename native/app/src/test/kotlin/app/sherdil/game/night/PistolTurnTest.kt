package app.sherdil.game.night

import app.sherdil.actors.hold.AIMING_EYE
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.*
import org.junit.Test

class PistolTurnTest {
    private val bind = solve(BIND)

    private fun FloatBuffer.point(offset: Int, p: Vec3): Vec3 {
        fun axis(n: Int): Double {
            val i = offset + n
            return get(i) * p.x + get(i + 4) * p.y + get(i + 8) * p.z + get(i + 12)
        }
        return Vec3(axis(0), axis(1), axis(2))
    }

    private fun checkHold(start: Double, turn: Double, metres: Double) {
        val world = Scenario(
            "braced", Size(160.0, 220.0), Vec2(80.0, 130.0),
            foes = listOf(ScenarioFoe(3L, FoeKind.PEHREDAR, Vec2(20.0, 205.0)))
        ).world(7L)
        val man = world.soldier
        man.hand = Slot.SIDE
        man.stance = Stance.PRONE
        man.heading = start
        val actor = PatrolPose(man.id, true)
        actor.observe(world)
        assertEquals(Weapon.PISTOL, man.gun?.weapon)
        val gun = SOCKETS.getValue(Weapon.PISTOL)
        val sights = requireNotNull(gun.sight)
        var last: Vec3? = null
        val arms = listOf(Bone.UPPER_ARM_R, Bone.UPPER_ARM_L, Bone.FOREARM_R,
            Bone.FOREARM_L, Bone.HAND_R, Bone.HAND_L)
        val previous = FloatArray(PALETTE_FLOATS)
        var shots = 0
        for (t in 1..36) {
            if (t == 16) {
                // Introduce a threat on the flank after the idle pose has settled.
                val target = start + Math.toRadians(turn)
                world.foes.first().pos = man.pos + Vec2(metres * sin(target), -metres * cos(target))
            }
            Rules.BASE.step(world, Input(holdFire = t <= 15))
            actor.observe(world)
            val draw = actor.matrices(world)
            fun part(p: Vec3) = draw.point(PALETTE_FLOATS, p)
            fun on(bone: Bone, local: Vec3) = draw.point(bone.joint * JOINT_FLOATS, bind[bone] * local)
            fun gap(palm: Socket, grip: Frame) = (on(palm.bone, palm.local.at) - part(grip.at)).length
            val miss = maxOf(gap(Socket.PALM_R, gun.grip), gap(Socket.PALM_L, requireNotNull(gun.support)))
            assertTrue("Turn $turn palm gap $miss on tick $t", miss < .001)
            val head = on(Bone.HEAD, Vec3.ZERO)
            val height = head.y - snowHeight(head.z)
            assertTrue("Prone head rose to $height on tick $t", height in .25.. .50)
            if (t > 1) for (joint in arms) {
                var trace = .0
                for (column in 0..2) for (row in 0..2) {
                    val i = joint.joint * JOINT_FLOATS + 4 * column + row
                    trace += previous[i] * draw.get(i)
                }
                assertTrue("$joint jumped on tick $t", (trace - 1) * .5 > cos(Math.toRadians(62.0)))
            }
            draw.duplicate().get(previous)
            val rear = part(sights.rear)
            val ray = (part(sights.front) - rear).unit()
            last?.let { assertTrue("Barrel jumped", (ray dot it) > cos(Math.toRadians(47.0))) }
            last = ray
            val shot = world.events.filterIsInstance<Event.Shot>().firstOrNull { it.who == man.id } ?: continue
            shots++
            val eye = on(Bone.HEAD, AIMING_EYE)
            assertTrue("Eye behind sight", ((rear - eye) dot ray) > .19)
            assertTrue("Eye off sight", ((rear - eye) cross ray).length < .00005)
            val up = world.terrain.height(shot.to) + (world.foe(shot.target)?.eyes ?: man.eyes) -
                world.terrain.height(shot.from) - man.eyes
            val line = Vec3(shot.to.x - shot.from.x, up, shot.to.y - shot.from.y).unit()
            assertTrue("Shot left the sight line", (line dot ray) > .999999)
        }
        assertTrue("No shot facing $start", shots > 0)
    }

    @Test fun triggerHandFollowsASharpLeftTurn() {
        for (metres in listOf(3.0, 6.0, 12.0)) checkHold(-PI / 2, -175.0, metres)
    }

    @Test fun supportHandFollowsASharpRightTurn() {
        for (metres in listOf(3.0, 6.0, 12.0)) checkHold(.0, 175.0, metres)
    }

    @Test fun turningThroughSouthKeepsTheSightsOnTheShot() {
        for (heading in listOf(.0, -PI / 4, -PI / 2, PI / 2, PI)) {
            for (turn in listOf(155.0, -155.0, 180.0, -180.0)) checkHold(heading, turn, 3.0)
        }
    }

    @Test fun aSwingAcrossTheSlopeKeepsBothArmsWithThePistol() {
        checkHold(.0, -175.0, 3.0)
        checkHold(PI / 4, 175.0, 3.0)
        checkHold(-3 * PI / 4, -180.0, 12.0)
    }
}
