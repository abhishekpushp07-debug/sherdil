package app.sherdil.game.night

import app.sherdil.rules.Event
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class EngagementTest {
    @Test fun returnFireFromTheSandbagWall() {
        val game = NightSession()
        val world = game.world
        val man = world.soldier
        val recorder = GuardRecorder(PatrolStart(game))
        val lens = ChaseCamera().apply { resize(960, 540) }
        val effects = ShotMesh()
        val bytes = ByteBuffer.allocate(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.LITTLE_ENDIAN)
        val file = File("build/reports/engagement.bin")
        requireNotNull(file.parentFile).mkdirs()
        val outgoing = mutableListOf<Int>()
        val incoming = mutableListOf<Int>()
        var active = 0
        var peak = 0
        var damage = .0
        val first = 1331
        game.frame(0L)
        recorder.record(file) { tape, snapshot ->
            for (tick in 1..1540) {
                val time = tick * 33_333_334L
                // Follow the low trail and draw the first patrol with a single shot.
                when (tick) {
                    23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
                    39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
                }
                if (game.playerShots > 0 && game.autoFire && tick < 1400) game.toggleAutoFire()
                if (tick == 1400) game.toggleAutoFire()
                if (man.pos.y > 116.42) game.move(.185, 1.0, .0) else {
                    game.move(.0, .0, .0)
                    game.cover(tick < 295)
                }
                assertEquals(1, game.frame(time))
                assertEquals(Status.PLAYING, world.status)
                val frame = tick - first + 1
                fun ease(start: Int, span: Int) = ((frame - start).toDouble() / span).coerceIn(.0, 1.0).let {
                    it * it * (3 - 2 * it)
                }
                val yaw = -58.0 - 13 * ease(1, 102) + 5 * ease(116, 82)
                lens.turn(Math.IEEEremainder(yaw - lens.yawDegrees, 360.0), if (tick == 1) 1.7 else .0)
                lens.follow(world)
                if (frame < 1) continue
                assertEquals(46.0, lens.fov, .0)
                val before = world.fingerprint()
                snapshot(lens, frame)
                val quads = effects.write(game.bursts.effects, lens, bytes)
                tape.writeInt(quads)
                tape.write(bytes.array(), 0, bytes.remaining())
                assertEquals(before, world.fingerprint())
                if (quads > 0) active++
                peak = maxOf(peak, quads)
                for (event in world.events) when (event) {
                    is Event.Shot -> {
                        if (event.who == man.id) outgoing += frame else incoming += frame
                        assertTrue(quads > 0)
                        val muzzle = game.bursts.effects.first { it.kind == BurstKind.FLASH && it.age == 0 }.from
                        val screen = lens.project(muzzle.x, muzzle.y, muzzle.z)
                        assertTrue(screen.depth > 0 && screen.x in 20f..940f && screen.y in 20f..520f)
                    }
                    is Event.Hit -> if (event.target == man.id) {
                        assertEquals(world.tick, game.lastHitTick)
                        damage += event.damage
                    }
                    else -> Unit
                }
            }
        }
        assertTrue(incoming.size >= 3 && outgoing.size >= 10 && damage > 0)
        assertTrue(active >= 50 && peak in 1..ShotMesh.QUADS)
        println("Incoming $incoming, return $outgoing, damage $damage, $active active frames, peak $peak quads")
    }
}
