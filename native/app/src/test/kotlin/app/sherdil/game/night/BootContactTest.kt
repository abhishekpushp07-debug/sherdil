package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import app.sherdil.rules.Surface
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class BootContactTest {
    @Test fun fallbackUsesTheEventHeightAndPositionEvenIfTheBodyHasMoved() {
        val man = chowki7().start(7L).soldier
        val step = Event.Step(man.id, Vec2(82.0, 120.0), Surface.WOOD, 5.0, 1.85)
        man.velocity = Vec2(.0, -3.0)
        val p = bootContact(man, step, 32L)
        man.pos = Vec2(10.0, 50.0)
        man.raised = .0
        assertEquals(p, bootContact(man, step, 32L))
        assertTrue(kotlin.math.abs(p.x - step.at.x) in .035.. .16)
        assertTrue(kotlin.math.abs(p.z - step.at.y) <= .18)
        assertTrue(p.y - snowHeight(p.z) - step.raised in .0.. .035)
    }

    @Test fun footprintsUseRenderedSolesAndIgnoreAnUnrelatedFloorOrActorPosition() {
        val game = NightSession()
        val patrol = PatrolStart(game)
        val world = game.world
        val man = world.soldier
        val actor = patrol.pose(man.id)
        game.frame(0L)
        game.move(.0, 1.0, .0)
        val soles = listOf(Socket.HEEL_L, Socket.HEEL_R, Socket.TOE_L, Socket.TOE_R)
        val bind = solve(BIND)
        var matched = 0
        for (tick in 1..70) {
            game.frame(tick * 33_333_334L)
            val step = world.events.filterIsInstance<Event.Step>().firstOrNull { it.who == man.id } ?: continue
            val before = world.fingerprint()
            assertNull(actor.bootContact(world, step.copy(at = Vec2(20.0, 20.0))))
            assertNull(actor.bootContact(world, step.copy(raised = 4.5)))
            val p = actor.bootContact(world, step) ?: continue
            val data = actor.matrices(world)
            assertTrue(run {
                for (sole in soles) {
                    val pos = bind[sole].at
                    val b = sole.bone.joint * JOINT_FLOATS
                    fun axis(i: Int) = data[b+i]*pos.x + data[b+i+4]*pos.y + data[b+i+8]*pos.z + data[b+i+12]
                    if ((Vec3(axis(0), axis(1), axis(2)) - p).length < .075) return@run true
                }
                false
            })
            assertEquals(p, actor.bootContact(world, step))
            assertEquals(before, world.fingerprint())
            matched++
        }
        assertTrue("No real boot was sampled", matched >= 3)
    }

    @Test fun smallPuffsTravelBehindTheBootFadeAndStayBelowShinHeight() {
        val world = chowki7().start(7L)
        val camera = ChaseCamera().apply { resize(1280, 720); follow(world) }
        val mesh = ShotMesh()
        val data = ByteBuffer.allocate(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.nativeOrder())
        val p = Vec3(80.0, snowHeight(131.0) + 1.4, 131.0)
        fun vertex(i: Int): Vec3 {
            val b = i * ShotMesh.STRIDE
            return Vec3(data.getFloat(b).toDouble(), data.getFloat(b+4).toDouble(), data.getFloat(b+8).toDouble())
        }
        fun centre() = (vertex(0) + vertex(1) + vertex(2) + vertex(3)) * .25
        fun alpha() = data[15].toInt() and 255
        val opacity = Surface.entries.associateWith { surface ->
            val puff = NightBurst(BurstKind.STEP, 5L, 0, p, incoming = p + Vec3.RIGHT, surface = surface)
            val flashes = listOf(puff)
            var start = 0
            for (age in 0..6) {
                puff.age = age
                val quads = mesh.write(flashes, camera, data)
                if (age == 6) {
                    assertEquals(0, quads)
                    continue
                }
                assertTrue(quads in 1..3)
                if (age == 0) start = alpha() else assertTrue(alpha() < start)
                assertTrue(centre().x > p.x)
                assertTrue(centre().y - p.y in .0.. .20)
                if (age == 3) {
                    val at = centre()
                    camera.turn(84.0, -4.0)
                    camera.follow(world)
                    mesh.write(flashes, camera, data)
                    assertTrue((centre() - at).length < .00003)
                }
            }
            start
        }
        assertTrue(opacity.getValue(Surface.SNOW) > opacity.getValue(Surface.GROUND))
        assertTrue(opacity.getValue(Surface.WOOD) < opacity.getValue(Surface.GROUND))
        assertEquals(4, opacity.values.toSet().size)
    }
}
