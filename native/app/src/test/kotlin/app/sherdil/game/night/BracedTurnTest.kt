package app.sherdil.game.night

import app.sherdil.actors.hold.AIMING_EYE
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.*
import org.junit.Test

class BracedTurnTest {
    private val bind = solve(BIND)

    private fun FloatBuffer.point(offset: Int, p: Vec3): Vec3 {
        fun axis(n: Int): Double {
            val i = offset + n
            return get(i) * p.x + get(i + 4) * p.y + get(i + 8) * p.z + get(i + 12)
        }
        return Vec3(axis(0), axis(1), axis(2))
    }

    private fun checkHold(start: Double, turn: Double?) {
        val night = turn == null
        val world = if (night) chowki7().start(7L) else Scenario(
            "braced", Size(160.0, 220.0), Vec2(80.0, 130.0),
            foes = listOf(ScenarioFoe(3L, FoeKind.PEHREDAR, Vec2(20.0, 205.0)))
        ).world(7L)
        val man = world.soldier
        if (night) man.pos = Vec2(84.0, 101.5)
        man.stance = Stance.PRONE
        man.heading = start
        val actor = PatrolPose(man.id, true)
        actor.observe(world)
        assertEquals(Weapon.INSAS, man.gun?.weapon)
        val gun = SOCKETS.getValue(Weapon.INSAS)
        val sights = requireNotNull(gun.sight)
        val rules = if (night) NIGHT_RULES else Rules.BASE
        var last: Vec3? = null
        var shots = 0
        for (t in 1..36) {
            if (turn != null && t == 16) {
                // Introduce a threat on the flank after the idle pose has settled.
                val target = start + Math.toRadians(turn)
                world.foes.first().pos = man.pos + Vec2(12 * sin(target), -12 * cos(target))
            }
            rules.step(world, Input(holdFire = t <= 15))
            actor.observe(world)
            val draw = actor.matrices(world)
            fun part(p: Vec3) = draw.point(PALETTE_FLOATS, p)
            fun on(bone: Bone, local: Vec3) = draw.point(bone.joint * JOINT_FLOATS, bind[bone] * local)
            fun gap(palm: Socket, grip: Frame) = (on(palm.bone, palm.local.at) - part(grip.at)).length
            val miss = maxOf(gap(Socket.PALM_R, gun.grip), gap(Socket.PALM_L, requireNotNull(gun.support)))
            assertTrue("Turn $turn palm gap $miss on tick $t", miss < .001)
            val rear = part(sights.rear)
            val ray = (part(sights.front) - rear).unit()
            if (!night) last?.let { assertTrue("Barrel jumped", (ray dot it) > cos(Math.toRadians(24.0))) }
            last = ray
            val shot = world.events.filterIsInstance<Event.Shot>().firstOrNull { it.who == man.id } ?: continue
            shots++
            val eye = on(Bone.HEAD, AIMING_EYE)
            assertTrue("Eye behind sight", ((rear - eye) dot ray) > .08)
            assertTrue("Eye off sight", ((rear - eye) cross ray).length < .00005)
            val up = world.terrain.height(shot.to) + (world.foe(shot.target)?.eyes ?: man.eyes) -
                world.terrain.height(shot.from) - man.eyes
            val line = Vec3(shot.to.x - shot.from.x, up, shot.to.y - shot.from.y).unit()
            assertTrue("Shot left the sight line", (line dot ray) > .999999)
        }
        assertTrue("No shot facing $start", shots > 0)
    }

    @Test fun rifleOnTheSouthApproach() = checkHold(.0, null)

    @Test fun proneRifleThroughTheTurn() {
        for (turn in listOf(155.0, 170.0, 180.0, -170.0, -155.0)) checkHold(.0, turn)
    }

    @Test fun facingAcrossTheGradeAndTurningThroughSouth() {
        for (heading in listOf(-PI / 2, PI / 2, PI)) {
            for (turn in listOf(-180.0, -175.0, 170.0, 179.0)) checkHold(heading, turn)
        }
    }
}
