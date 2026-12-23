package app.sherdil.game.night

import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.Step
import app.sherdil.rules.*
import java.io.DataOutputStream
import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** N040.21. Walk to the two outer parapets before the attack. The mission supplies
 * the future flare footprint and the scout's wait and hiding places. */
class WesternSaddleTest {
    private val patrol = PatrolStart()
    private val session = patrol.session
    private val world = session.world
    private val man = world.soldier
    private val lens = ChaseCamera().apply {
        resize(960, 540)
        turn(-yawDegrees, .0)
    }

    @Test fun standingAtEitherTrenchFramesTheRidgeAndTheFlareEntrance() {
        val defence = Night.of(world).mission.steps.filterIsInstance<Step.Defend>().single()
        val west = defence.probes.single { lane -> lane.men.any { it.id == ChowkiId.SCOUT } }
        val gate = world.cover.single { it.id == defence.fence }.shape as Shape.Box
        val x = gate.x + gate.w / 2
        assertTrue(west.wait in defence.flare)
        assertTrue(Vec2(x, gate.y) in defence.flare && Vec2(x, gate.y + gate.h) in defence.flare)
        val recorder = NightRouteRecorder(patrol)
        val report = File("build/reports/saddle.bin")
        requireNotNull(report.parentFile).mkdirs()
        session.frame(0)
        runTo(84.0)
        DataOutputStream(report.outputStream().buffered()).use { out ->
            for ((index, trench) in listOf(200L, 202L).withIndex()) {
                runTo(if (index == 0) 74.0 else 95.0)
                session.move(.0, .0, lens.yawDegrees)
                // Half a second to turn as both feet settle after releasing the stick.
                repeat(15) {
                    lens.turn(-101.0 / 15, .0)
                    tick()
                }
                assertEquals(trench, coverInReach(world, man.pos)?.piece?.id)
                assertEquals(Stance.STAND, man.stance)
                assertEquals(Gait.STILL, man.gait)
                assertNull(man.shelter)
                assertTrue(crossing(man.pos, west.wait, gate) != null)
                assertTrue(lineOfSight(world, man.pos, man.eyes, west.wait, StanceRow.STAND.eyes))
                assertFalse(lineOfSight(world, man.pos, man.eyes, west.hide, StanceRow.STAND.eyes))
                assertFalse(lineOfSight(world, man.pos, man.eyes, west.wait, StanceRow.PRONE.eyes))
                val open = world.copy().also { it.removeCover(defence.fence) }
                assertTrue(lineOfSight(open, man.pos, man.eyes, west.wait, StanceRow.PRONE.eyes))

                // Check both ends of each wall as well as the projected width of the notch.
                for (id in listOf(204L, 205L, defence.fence)) {
                    assertTrue("Cut away $id from trench $trench", lens.showPiece(id, world))
                    val piece = world.cover.single { it.id == id }
                    val box = piece.shape as Shape.Box
                    for (z in listOf(box.y, box.y + box.h)) {
                        val top = lens.project(box.x + box.w, snowHeight(z) + piece.kind.height.metres, z)
                        assertTrue("Cropped $id from trench $trench at $top",
                            top.depth > 0 && top.x in 24f..936f && top.y in 80f..460f)
                    }
                }
                fun rail(z: Double) = lens.project(x, snowHeight(z) + .73, z).x
                val span = rail(gate.y) - rail(gate.y + gate.h)
                val wait = lens.project(west.wait.x, snowHeight(west.wait.y) + StanceRow.STAND.eyes, west.wait.y)
                println("Trench $trench tick=${world.tick} at=${man.pos} gate=${span}px scout=$wait")
                assertTrue("Narrow saddle from $trench", span >= 18f)
                assertTrue("Scout outside notch from $trench",
                    wait.depth > 0 && wait.x in rail(gate.y + gate.h) + 4f..rail(gate.y) - 4f &&
                        wait.x in 560f..840f && wait.y in 80f..330f)
                recorder.write(out, lens, index + 1, climbing = true)
                lens.turn(-lens.yawDegrees, .0)
            }
        }
    }

    private fun runTo(x: Double) {
        val destination = Vec2(x, 116.5)
        val start = world.tick
        while (distance(man.pos, destination) > .08) {
            assertTrue("Blocked at ${man.pos} toward $destination", world.tick - start < 180)
            val push = .85 / distance(man.pos, destination)
            session.move((x - man.pos.x) * push, (man.pos.y - destination.y) * push, lens.yawDegrees)
            tick()
        }
    }

    private fun tick() {
        assertEquals(1, session.frame((world.tick + 1) * 33_333_334L))
        assertEquals(Status.PLAYING, world.status)
        lens.follow(world)
    }
}
