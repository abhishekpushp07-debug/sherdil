package app.sherdil.game.night

import app.sherdil.rules.*
import java.io.DataOutputStream
import java.io.File
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

/** Cross the incline, roll in stride, then turn uphill. One continuous mission clock. */
class RollApproachTest {
    @Test fun theStickDrivesOneCompleteShoulderRollBeforeTheClimb() {
        val session = NightSession()
        val world = session.world
        val man = world.soldier
        val recorder = NightRouteRecorder(PatrolStart(session))
        val lens = ChaseCamera().apply { resize(960, 540) }
        val ui = FieldControls(1280f, 720f)
        val file = File("build/reports/roll-approach.bin")
        requireNotNull(file.parentFile).mkdirs()
        session.frame(0L)
        session.toggleAutoFire()
        val atStart = man.pos
        var takeoff = man.pos
        var landed = man.pos
        var rollEdges = 0
        var lastPitch = .0
        DataOutputStream(file.outputStream().buffered()).use { tape ->
            for (frame in 1..150) {
                val time = frame * 33_333_334L
                val t = ((frame - 73.0) / 54).coerceIn(.0, 1.0)
                val bend = t * t * (3 - 2 * t)
                val stick = Math.PI * .5 * bend
                session.move(cos(stick), sin(stick), .0)
                if (frame == 46) {
                    takeoff = man.pos
                    val button = ui.roll
                    val tap = requireNotNull(ui.controlAt(button.x, button.y, session))
                    assertEquals(Control.ROLL, tap)
                    val finger = FieldTouch(tap, button.x, button.y, null, .75f)
                    assertTrue(ui.release(finger, button.x + 2, button.y, session, lens))
                    session.roll()
                }
                assertEquals(1, session.frame(time))
                if (world.controls.roll) rollEdges++
                if (frame in 46..59) assertTrue(man.action is Action.Roll)
                if (frame == 60) {
                    assertTrue(man.action is Action.Recover)
                    landed = man.pos
                    assertEquals(Player.ROLL_METRES, distance(takeoff, landed), 1e-6)
                }
                val yaw = 352.0 - 24 * bend
                lens.turn(yaw - lens.yawDegrees, if (frame == 1) -4.0 else .0)
                lens.follow(world)
                if (frame in 46..60) assertEquals(lastPitch, lens.forwardY, 1e-10)
                lastPitch = lens.forwardY
                assertEquals(46.0, lens.fov, .0)
                assertEquals(Status.PLAYING, world.status)
                recorder.write(tape, lens, frame)
            }
        }
        assertEquals(1, rollEdges)
        assertEquals(0, session.playerShots)
        assertTrue(takeoff.x > atStart.x + 1.0 && man.pos.y < landed.y - 1.0)
        assertEquals(Stance.STAND, man.stance)
        assertNull(man.action)
    }
}
