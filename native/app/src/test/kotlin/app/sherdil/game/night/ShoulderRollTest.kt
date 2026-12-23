package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import java.nio.FloatBuffer
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class ShoulderRollTest {
    private val bind = solve(BIND)

    private fun FloatBuffer.point(offset: Int, p: Vec3): Vec3 {
        fun axis(n: Int): Double {
            val i = offset + n
            return get(i) * p.x + get(i + 4) * p.y + get(i + 8) * p.z + get(i + 12)
        }
        return Vec3(axis(0), axis(1), axis(2))
    }

    private fun tumble(start: Stance, heading: Double, pack: Int, z: Double, weapon: Weapon = Weapon.INSAS) {
        val world = Scenario("roll", Size(160.0, 220.0), Vec2(80.0, z)).world(7L)
        val man = world.soldier
        man.heading = heading
        man.stance = start
        man.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
        if (man.gun?.weapon != weapon) man[man.hand] = Gun(77L, weapon)
        man.pack = pack
        val gun = SOCKETS.getValue(requireNotNull(man.gun).weapon)
        val actor = PatrolPose(man.id, true)
        actor.observe(world)
        val forward = Vec3(sin(heading), .0, -cos(heading))
        var angle = .0
        var total = .0
        var lastHead = .0
        var low = 2.0
        var inverted = false
        var barrel: Vec3? = null
        for (t in -16..ROLL_TICKS) {
            Rules.BASE.step(world, Input(roll = t == 1, holdFire = true))
            val before = world.fingerprint()
            actor.observe(world)
            if (t < 0) continue
            val draw = actor.matrices(world)
            fun part(v: Vec3) = draw.point(PALETTE_FLOATS, v)
            fun on(j: Bone, at: Vec3) = draw.point(j.joint * JOINT_FLOATS, bind[j] * at)
            fun gap(s: Socket, grip: Frame) = (on(s.bone, s.local.at) - part(grip.at)).length
            val head = on(Bone.HEAD, Vec3.ZERO)
            val y = head.y - snowHeight(head.z)
            val up = on(Bone.PELVIS, Vec3.UP) - on(Bone.PELVIS, Vec3.ZERO)
            val current = atan2(up dot forward, up.y)
            if (t > 0) {
                val step = Math.IEEEremainder(current - angle, 2 * PI)
                total += step
                assertTrue("Pelvis jumped at tick $t", abs(step) < PI / 3)
                assertTrue("Head jumped at tick $t", abs(y - lastHead) < .47)
            }
            lastHead = y
            angle = current
            if (t in 1 until ROLL_TICKS) {
                assertTrue(man.action is Action.Roll)
                if (t in 6..10) low = minOf(low, y)
                if (up.y < -.6) inverted = true
                val miss = maxOf(gap(Socket.PALM_R, gun.grip), gap(Socket.PALM_L, requireNotNull(gun.support)))
                assertTrue("Loose grip on tick $t by $miss", miss < .001)
                val muzzle = part(gun.muzzle)
                assertTrue("Muzzle buried on tick $t", muzzle.y > snowHeight(muzzle.z))
            }
            val ray = (part(Vec3.FORWARD) - part(Vec3.ZERO)).unit()
            barrel?.let { assertTrue("Weapon flipped at tick $t", (ray dot it) > cos(Math.toRadians(70.0))) }
            barrel = ray
            assertEquals(before, world.fingerprint())
        }
        if (start != Stance.PRONE) assertEquals("Forward turn in 15 ticks", 360.0, Math.toDegrees(total), 25.0)
        assertTrue("Never turned over", inverted)
        assertTrue("Never rolled down onto his shoulder", low < .40)
        assertTrue("Did not come upright", lastHead > .9 && cos(angle) > .82)
        assertTrue(man.action is Action.Recover)
    }

    @Test fun rollsForwardAndRecovers() = tumble(Stance.STAND, .0, 0, 161.0)

    @Test fun loadedOnTheGrade() {
        for (pack in 1..3) for (heading in listOf(.0, PI / 2, PI))
            tumble(Stance.STAND, heading, pack, 130.0)
    }

    @Test fun startsLow() {
        tumble(Stance.CROUCH, PI / 2, 3, 130.0)
        tumble(Stance.PRONE, .0, 1, 161.0)
    }

    @Test fun sidearmTurn() = tumble(Stance.STAND, .0, 0, 161.0, Weapon.PISTOL)
    @Test fun proneGripAndMuzzleClearance() {
        for (weapon in Weapon.entries.filter { it != Weapon.KHUKRI })
            tumble(Stance.PRONE, .0, 1, 161.0, weapon)
    }

    @Test fun aLongStockStaysBetweenTheHands() {
        for (weapon in Weapon.entries.filter { it != Weapon.PISTOL && it != Weapon.KHUKRI })
            tumble(Stance.STAND, .0, 0, 161.0, weapon)
    }
}
