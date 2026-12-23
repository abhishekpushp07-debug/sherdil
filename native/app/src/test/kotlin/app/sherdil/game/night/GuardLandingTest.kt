package app.sherdil.game.night

import app.sherdil.rules.Event
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

import org.junit.Test

class GuardLandingTest {
    /** Same approach as EngagementTest. Resume earlier to keep the guard in view after the hit. */
    @Test fun aGuardRemainsOnTheSlopeAfterTheDecisiveShot() {
        val enable = 1250
        val death = 1276
        val yaw = -39.5
        val deathFrame = 124
        val first = death - deathFrame + 1
        val game = NightSession()
        val world = game.world
        val man = world.soldier
        val patrol = PatrolStart(game)
        val recorder = GuardRecorder(patrol)
        val lens = ChaseCamera().apply { resize(960, 540) }
        val effects = ShotMesh()
        val bytes = ByteBuffer.allocate(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.LITTLE_ENDIAN)
        val file = File("build/reports/landing.bin")
        requireNotNull(file.parentFile).mkdirs()
        var firstKill = -1
        var active = 0
        game.frame(0L)
        recorder.record(file) { tape, snapshot ->
            for (tick in 1..first+209) {
                val time = tick * 33_333_334L
                when (tick) {
                    23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
                    39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
                }
                if (game.playerShots > 0 && game.autoFire && tick < enable) game.toggleAutoFire()
                if (tick == enable && !game.autoFire) game.toggleAutoFire()
                if (man.pos.y > 116.42) game.move(.185, 1.0, .0) else {
                    game.move(.0, .0, .0)
                    game.cover(tick < 295)
                }
                check(game.frame(time) == 1 && world.status == Status.PLAYING)
                val frame = tick - first + 1
                val u = ((frame - 15) / 92.0).coerceIn(.0, 1.0)
                val bearing = yaw - 5.0 * (1.0 - u*u*(3.0 - 2.0*u))
                lens.turn(Math.IEEEremainder(bearing - lens.yawDegrees, 360.0), if (tick == 1) 1.7 else .0)
                lens.follow(world)
                for (e in world.events) if (e is Event.Kill && e.who == man.id) {
                    if (firstKill < 0) firstKill = tick
                    val head = lens.project(e.at.x, 5.69, e.at.y)
                    val feet = lens.project(e.at.x, 4.0, e.at.y)
                    println("kill ${e.target} tick $tick frame $frame distance ${e.distance}, head $head feet $feet fov ${lens.fov}")
                    check(firstKill == death)
                }
                if (frame < 1) continue
                val before = world.fingerprint()
                if (frame >= deathFrame) {
                    val body = patrol.falls.bodies.single { it.foe.id == 102L }
                    check(body.age == frame - deathFrame)
                    check(body.foe.hp <= .0 && game.muzzle!!.invoke(body.foe.id) == null)
                    if (frame == deathFrame) println("Impact ${body.impact.zone} style ${body.style} at ${body.contact}")
                }
                snapshot(lens, frame)
                val quads = effects.write(game.bursts.effects, lens, bytes, cases = game.bursts.cases)
                tape.writeInt(quads)
                tape.write(bytes.array(), 0, bytes.remaining())
                if (quads > 0) active++
                check(before == world.fingerprint())
            }
        }
        check(firstKill == death)
        check(active >= 50)
        println("Resume $enable, first kill $firstKill, active frames $active")
    }
}
