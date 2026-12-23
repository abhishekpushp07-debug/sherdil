package app.sherdil.game.night

import app.sherdil.actors.hold.ContactName
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.joint
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Event
import app.sherdil.rules.Options
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import app.sherdil.rules.reloadTicks
import java.nio.FloatBuffer
import org.junit.Assert.*
import org.junit.Test

class InsasLandingTest {
    private val soles = listOf(Socket.HEEL_L, Socket.TOE_L, Socket.HEEL_R, Socket.TOE_R)

    private fun FloatBuffer.sole(socket: Socket): Vec3 {
        val point = socket.rest.at
        val joint = socket.bone.joint * JOINT_FLOATS
        fun axis(i: Int): Double = point.x * get(joint + i) + point.y * get(joint + 4 + i) +
            point.z * get(joint + 8 + i) + get(joint + 12 + i)
        return Vec3(axis(0), axis(1), axis(2))
    }

    @Test fun bothBootsStayOnTheLandingUntilAndAfterTheBoxSeats() {
        for (reserve in listOf(30, 3)) {
            val post = chowki7()
            val scenario = post.scenario.copy(soldier = STAIR_FOOT, foes = emptyList())
            val game = NightSession(Attempt(post.copy(scenario = scenario), NIGHT_RULES.withSignalStair(),
                7L, Options(autoReload = false)))
            val world = game.world
            val man = world.soldier
            val rifle = Weapon.INSAS
            val gun = world.newGun(rifle, rounds = 1)
            man[Slot.LONG0] = gun
            man.hand = Slot.LONG0
            val calibre = Calibre.MM556
            man.ammo.take(calibre, man.ammo[calibre])
            man.ammo.add(calibre, reserve)
            val patrol = PatrolStart(game)
            assertEquals(0, game.frame(0L))
            fun tick() = assertEquals(1, game.frame((world.tick + 1) * 33_333_334L))

            game.move(-.85, .0, .0)
            while (man.pos.x > STAIR_FOOT.x - 1.55) {
                assertTrue("Ascent stalled at ${man.pos}", world.tick < 90)
                tick()
            }
            game.move(.0, .0, .0)
            repeat(12) { tick() }
            assertEquals(Floor.ROOF, Night.of(world).floor)
            assertEquals(3.0, man.raised, .00001)
            val position = man.pos
            val actor = patrol.pose(man.id)
            val planted = actor.matrices(world).let { palette -> soles.map { palette.sole(it) } }

            val duration = reloadTicks(rifle)
            val loaded = minOf(reserve, rifle.magazine)
            game.reload()
            for (i in 1..duration + 2) {
                tick()
                assertEquals(position, man.pos)
                val palette = actor.matrices(world)
                for ((index, socket) in soles.withIndex()) {
                    val point = palette.sole(socket)
                    val where = "$socket with $reserve spare at reload tick $i ($point)"
                    assertEquals(where, 7.0, point.y, .025)
                    assertTrue(where, point.x in (STAIR_FOOT.x - 1.9)..(STAIR_FOOT.x - 1.16))
                    assertTrue(where, point.z in (STAIR_FOOT.y - .56)..(STAIR_FOOT.y + .56))
                    assertTrue(where, (point - planted[index]).length < .025)
                }

                assertEquals(i == 1, Event.ReloadStarted(rifle) in world.events)
                assertEquals(i < duration, man.action is Action.Reload)
                assertEquals(i == duration, Event.ReloadDone(rifle) in world.events)
                assertEquals(if (i == duration) ContactName.BOX_SEAT else null, actor.reloadContact)
                if (i == duration - 1) assertNotNull(actor.magazineDelta)
                if (i >= duration) assertNull(actor.magazineDelta)
                assertEquals(if (i < duration) reserve else reserve - loaded, man.ammo[calibre])
                assertEquals(if (i < duration) 1 else 1 + loaded, gun.rounds)
            }
        }
    }
}
