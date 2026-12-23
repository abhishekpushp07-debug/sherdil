package app.sherdil.game.night

import app.sherdil.rules.Event
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.fingerprint
import app.sherdil.actors.hold.Recent
import app.sherdil.actors.rig.PALETTE_FLOATS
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
        val patrol = PatrolStart(game)
        val recorder = GuardRecorder(patrol)
        val recent = Recent(man.id)
        val recovery = mutableMapOf<Int, Double>()
        val lens = ChaseCamera().apply { resize(960, 540) }
        val starts = mutableListOf<SoundStart>()
        val mix = FieldMix { starts.add(it) }.apply { prepare(); enable(true) }
        game.sound = { now -> mix.observe(now.world, lens.yawDegrees, now.warnings) }
        val interval = FieldMix.RATE / TICKS_PER_SECOND
        val pcm = ShortArray(2 * interval)
        val take = ByteBuffer.allocate(210 * pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        val stereo = take.asShortBuffer()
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
                mix.render(pcm)
                recent.observe(world)
                assertEquals(Status.PLAYING, world.status)
                val frame = tick - first + 1
                fun ease(start: Int, span: Int) = ((frame - start).toDouble() / span).coerceIn(.0, 1.0).let {
                    it * it * (3 - 2 * it)
                }
                val yaw = -58.0 - 13 * ease(1, 102) + 5 * ease(116, 82)
                lens.turn(Math.IEEEremainder(yaw - lens.yawDegrees, 360.0), if (tick == 1) 1.7 else .0)
                lens.follow(world)
                if (frame < 1) continue
                stereo.put(pcm)
                assertEquals(46.0, lens.fov, .0)
                val before = world.fingerprint()
                snapshot(lens, frame)
                // Sample the actual bore while the first patrol returns fire.
                // The flash tick must stay true to the shot. The support hand
                // then raises the barrel and settles back before the next burst.
                if (frame in 79..85) {
                    val shot = requireNotNull(recent.aim())
                    val pose = patrol.pose(man.id).matrices(world)
                    val bore = Math.toDegrees(kotlin.math.asin(-pose[PALETTE_FLOATS + 9].toDouble()))
                    recovery[frame] = bore - shot.pitch
                }
                val quads = effects.write(game.bursts.effects, lens, bytes, cases = game.bursts.cases)
                tape.writeInt(quads)
                tape.write(bytes.array(), 0, bytes.remaining())
                assertEquals(before, world.fingerprint())
                if (quads > 0) active++
                peak = maxOf(peak, quads)
                for (event in world.events) when (event) {
                    is Event.Shot -> {
                        if (event.who == man.id) {
                            outgoing += frame
                            assertTrue(game.bursts.cases.size > 0)
                        } else incoming += frame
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
        assertFalse(stereo.hasRemaining())
        val reports = starts.filter { it.tick >= first && it.id == CombatCue.INSAS && it.distance == .0 && !it.echo }
        assertEquals(outgoing.map { (it - 1L) * interval }, reports.map { it.frame - (first - 1L) * interval })
        File(file.parentFile, "engagement.pcm").writeBytes(take.array())
        println("Gun over aim $recovery")
        for (shot in listOf(79, 81)) {
            assertEquals("clear bore on shot $shot", .0, recovery.getValue(shot), .15)
            assertTrue("no shoulder response $recovery", recovery.getValue(shot + 1) in 1.8..3.5)
        }
        assertTrue(recovery.getValue(83) in .55..1.7)
        assertTrue(recovery.getValue(84) in .0.. .65)
        assertEquals(.0, recovery.getValue(85), .15)
        assertTrue(active >= 50 && peak in 1..ShotMesh.QUADS)
        println("Incoming $incoming, return $outgoing, damage $damage, $active active frames, peak $peak quads")
    }
}
