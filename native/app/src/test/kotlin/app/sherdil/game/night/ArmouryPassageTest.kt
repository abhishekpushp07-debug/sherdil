package app.sherdil.game.night

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.DoorOpened
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.canSee
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import java.io.DataOutputStream
import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** Send the same stick through the west trench gap. The two branches meet
 * again at the north door. Use the live mission, including both sentries. */
class ArmouryPassageTest {
    private data class Visit(val metres: Double, val ticks: Int, val exposed: Int, val rounds: Int)

    private fun travel(bank: Boolean, delay: Int = 0, tape: DataOutputStream? = null,
                       supplies: DataOutputStream? = null, bankRecording: DataOutputStream? = null,
                       besideBank: ((World) -> Unit)? = null): Visit {
        var exposed = 0
        var tracing = false
        val rules = NIGHT_RULES.withArmouryDoor().withSignalStair().with(Stage.SENSES) { world ->
            if (world.foes.any { it.hostile && it.id in 101L..102L && canSee(world, it, world.soldier) }) {
                exposed++
            }
            if (tracing) besideBank?.invoke(world)
        }
        val game = NightSession(Attempt(chowki7().withArmouryDoor(), rules, 7L))
        val recorder = (tape ?: supplies ?: bankRecording)?.let { NightRouteRecorder(PatrolStart(game)) }
        val camera = ChaseCamera().apply { resize(960, 540) }
        var frame = 0
        val world = game.world
        val man = world.soldier
        var metres = 0.0
        var opened = 0
        fun step() {
            val before = man.pos
            assertEquals(1, game.frame((world.tick + 1) * 33_333_334L))
            assertEquals("Lost at ${man.pos} after ${world.tick} ticks", Status.PLAYING, world.status)
            val length = distance(before, man.pos)
            assertTrue(length <= .141)
            metres += length
            if (world.events.any { it is DoorOpened && it.door == ARMOURY_DOOR }) {
                assertTrue("Door opened from inside", man.pos.y < 92.0)
                opened++
                if (tape != null) println("Door opened on frame ${frame + 1} at ${man.pos}")
            }
            if (tape != null && world.tick > 715) {
                frame++
                fun sweep(start: Int, end: Int): Double {
                    val t = ((frame - start).toDouble() / (end - start)).coerceIn(0.0, 1.0)
                    return t * t * (3 - 2 * t)
                }
                val look = 310 + 76 * sweep(0, 80) + 148 * sweep(91, 198) + 60 * sweep(255, 337)
                camera.turn(Math.IEEEremainder(look - camera.yawDegrees, 360.0), 0.0)
                camera.follow(world)
                if (frame == 191) {
                    // Keep the fixed door view in night_flare.py and night_marker.py
                    // tied to Reach, before the actual leaf starts to turn.
                    assertTrue(game.view.step is Step.Reach)
                    assertTrue(world.cover.any { it.id == ARMOURY_DOOR })
                    val goal = fieldObjective(game.view, Night.of(world).floor, man.raised)
                    val target = requireNotNull(goal.at)
                    assertEquals(Vec2(54.0, 96.0), target)
                    val point = camera.project(target.x, snowHeight(target.y) + goal.raised + 1.7, target.y)
                    assertTrue(point.depth > 0)
                    assertEquals(508.8f, point.x, .1f)
                    assertEquals(200.1f, point.y, .1f)
                    val scale = 540f / 720f
                    val baseline = FieldLabel.distanceBaseline(point.x / scale, point.y / scale, 960f / scale)
                    assertEquals(176.1f, baseline * scale, .1f)
                }
                if (frame >= 199) {
                    assertTrue("Camera above the entrance on $frame", camera.eyeY < 6.25)
                    assertTrue("Missing gable on $frame", camera.showPiece(-3L, world))
                }
                if (frame >= 255) {
                    assertTrue("Wall lost during turn at $frame", (234L..238L).all { camera.showPiece(it, world) })
                    assertTrue(camera.eyeZ > 92.4 && camera.eyeX < 58.1)
                }
                checkNotNull(recorder).write(tape, camera, frame, armoury = true)
            }
        }
        fun go(x: Double, z: Double, observe: ((World) -> Unit)? = null) {
            val end = Vec2(x, z)
            val start = world.tick
            while (distance(man.pos, end) > .08) {
                assertTrue("Blocked at ${man.pos} en route to $end", world.tick - start < 600)
                val push = .85 / distance(man.pos, end)
                game.move((x - man.pos.x) * push, (man.pos.y - z) * push, 0.0)
                step()
                observe?.invoke(world)
            }
        }
        assertEquals(Vec2(80.0, 138.0), man.pos)
        assertEquals(2, world.foes.count { it.hostile && it.id in 101L..102L })
        assertTrue(world.cover.any { it.id == ARMOURY_DOOR })
        game.frame(0)
        repeat(delay) { step() }
        assertEquals(0, exposed)
        go(78.7, 121.0)
        go(78.7, 113.8)
        if (bank) {
            go(75.0, 104.8)
            game.toggleCrouch()
            tracing = true
            var index = 0
            var pitch = -180.0 / 19
            go(53.0, 104.8) {
                if (bankRecording != null) {
                    index++
                    val progress = ((75.0 - man.pos.x) / 22.0).coerceIn(0.0, 1.0)
                    val tilt = minOf(progress * 6, (1 - progress) * 6, 1.0)
                    val next = -180.0 / 19 + 17.25 * tilt * tilt * (3 - 2 * tilt)
                    val look = 333 + 50 * progress
                    camera.turn(Math.IEEEremainder(look - camera.yawDegrees, 360.0), next - pitch)
                    pitch = next
                    camera.follow(world)
                    assertTrue(camera.showPiece(203, world))
                    checkNotNull(recorder).write(bankRecording, camera, index)
                }
            }
            tracing = false
            game.toggleCrouch()
            go(48.7, 101.0)
            go(48.7, 91.0)
        } else {
            go(76.75, 101.6)
            go(59.1, 91.1)
        }
        go(54.3, 91.0)
        go(54.3, 93.1)
        assertEquals(1, opened)
        assertTrue(world.cover.none { it.id == ARMOURY_DOOR })
        assertTrue(distance(man.pos, Vec2(54.3, 93.1)) <= .08)
        val result = Visit(metres, world.tick.toInt() - delay, exposed, game.enemyShots)
        if (supplies != null) {
            // Identical feet and angles on the wide and square lenses.
            val required = setOf(301L, 302L, 303L, 304L, 307L)
            assertTrue(world.items.map { it.id }.containsAll(required))
            assertEquals(required.size, world.items.filter { it.id in required }.map { it.pos }.distinct().size)
            val square = ChaseCamera().apply { resize(864, 720) }
            var sample = 0
            fun turn(inside: Boolean, vararg bearings: Int) {
                for (yaw in bearings) {
                    for (lens in listOf(camera, square)) {
                        lens.turn(yaw - lens.yawDegrees, 0.0)
                        lens.follow(world)
                        if (inside) {
                            assertTrue(lens.eyeX in 49.9..58.1 && lens.eyeZ in 92.4..99.6)
                            assertTrue((234L..238L).all { lens.showPiece(it, world) })
                        }
                    }
                    assertEquals(46.0, camera.fov, 0.0)
                    assertEquals(54.0, square.fov, 0.0)
                    assertEquals(camera.eyeX, square.eyeX, 0.0)
                    assertEquals(camera.eyeY, square.eyeY, 0.0)
                    assertEquals(camera.eyeZ, square.eyeZ, 0.0)
                    assertEquals(camera.forwardY, square.forwardY, 0.0)
                    sample++
                    checkNotNull(recorder).write(supplies, camera, sample, armoury = true)
                }
            }
            turn(false, 205, 217, 219, 220, 221, 222, 225, 231, 242)
            // Keep the entire boom inside for the next two turns.
            go(54.7, 95.6)
            turn(true, 229, 230, 233, 234)
            go(54.0, 96.2)
            turn(true, 212, 224, 232, 246, 253)
            fun collect(id: Long) {
                val item = world.items.single { it.id == id }
                go(item.pos.x, item.pos.y)
                game.move(0.0, 0.0, 0.0)
                if (id != 307L) {
                    assertEquals("Offer at ${man.pos}", id, game.view.button)
                    game.use(true)
                    step()
                    game.use(false)
                    step()
                }
                assertTrue("Uncollected $id", world.items.none { it.id == id })
            }
            collect(301)
            assertNotNull(man.vest)
            collect(302)
            assertNotNull(man.helmet)
            val calibre = checkNotNull(man.gun?.weapon?.calibre)
            val reserve = man.ammo[calibre]
            collect(307)
            assertEquals(reserve + 24, man.ammo[calibre])
            val devices = game.view.devices
            collect(303)
            collect(304)
            assertEquals(devices + 2, game.view.devices)
        }
        if (tape != null) {
            assertEquals(210, frame)
            go(54.3, 95.4)
            game.move(0.0, 0.0, 0.0)
            while (frame < 240) step()
            assertEquals(240, frame)
            // Continue the same recording. Walk the lens through the physical
            // opening before turning, with the gable and both jambs still up.
            go(54.3, 96.75)
            game.move(0.0, 0.0, 0.0)
            while (frame < 360) step()
            assertEquals(360, frame)
            assertEquals(234.0, camera.yawDegrees, 1e-6)
        }
        return result
    }

    @Test fun roundTheSnowbankToTheOpenArmoury() {
        val report = File("build/reports/armoury.bin")
        checkNotNull(report.parentFile).mkdirs()
        DataOutputStream(report.outputStream().buffered()).use { tape ->
            tape.writeBytes("SDH1")
            assertEquals(travel(true), travel(true, tape = tape))
        }
    }

    @Test fun walkFromTheDoorToTheVestRoundsAndBothMissionCases() {
        val report = File("build/reports/supplies.bin")
        checkNotNull(report.parentFile).mkdirs()
        DataOutputStream(report.outputStream().buffered()).use { views ->
            views.writeBytes("SDS3")
            travel(true, supplies = views)
        }
    }

    @Test fun crossingTheOpenYardSavesDistanceAtTheCostOfExposure() {
        for (delay in 0..720 step 120) {
            val yard = travel(false, delay)
            val bank = travel(true, delay)
            println("delay=$delay yard=$yard bank=$bank")
            assertTrue(yard.metres < bank.metres && yard.ticks < bank.ticks)
            assertTrue("At $delay ticks the detour lost its concealment", yard.exposed > bank.exposed)
        }
    }

    @Test fun aCrouchedWalkChecksBothDirectionsOfSightAtTheBank() {
        val report = File("build/reports/bank.bin")
        checkNotNull(report.parentFile).mkdirs()
        DataOutputStream(report.outputStream().buffered()).use { bank ->
            for (delay in 0..720 step 120) {
                var steps = 0
                var sheltered = 0
                var drawn = 0
                var culled = 0
                travel(true, delay, bankRecording = if (delay == 0) bank else null, besideBank = { world ->
                    steps++
                    val player = world.soldier
                    assertTrue(player.pos.y in 104.71..104.89)
                    // Low cover shelters a crouching player while allowing a peek
                    // at standing guards. Check both directions at SENSES, before AI moves.
                    val open = world.copy().also { it.removeCover(203) }
                    for (guard in world.foes.filter { it.hostile && it.id in 101L..102L }) {
                        val visible = guard.id in world.visible
                        assertEquals(canSee(world, player, guard), visible)
                        if (visible) drawn++ else culled++
                        if (!lineOfSight(world, guard, player) && lineOfSight(open, guard, player)) sheltered++
                    }
                })
                println("delay=$delay steps=$steps sheltered=$sheltered drawn=$drawn culled=$culled")
                assertEquals(506, steps)
                assertTrue(sheltered > 0 && drawn > 0 && culled > 0)
            }
        }
    }
}
