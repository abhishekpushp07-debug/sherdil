package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.*
import app.sherdil.game.expedition.FlarePool
import app.sherdil.rules.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class FlareFlightTest {
    private val mission = chowki7()
    private val mesh = ShotMesh()
    private val bytes = ByteBuffer.allocate(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.LITTLE_ENDIAN)
    private val lens = ChaseCamera().apply { resize(960, 540); turn(259.0 - yawDegrees, .0) }

    private val level = FloatArray(4)
    private val pool = FlarePool { x, z, radius, power ->
        level[0] = x
        level[1] = z
        level[2] = radius
        level[3] = power
    }

    private fun reachTrench(game: NightSession, tick: () -> Unit) {
        val world = game.world
        val man = world.soldier
        tick()
        fun reach(x: Double, z: Double) {
            val dest = Vec2(x, z)
            val first = world.tick
            while (distance(man.pos, dest) > .09) {
                assertTrue("Stuck at ${man.pos} to $dest", world.tick - first < 330L)
                val speed = .85 / distance(man.pos, dest)
                game.move((x - man.pos.x) * speed, (man.pos.y - z) * speed, .0)
                tick()
            }
        }
        reach(54.2, 91.0)
        reach(48.0, 91.0)
        reach(48.0, 116.5)
        reach(74.0, 116.5)
        game.move(.0, .0, .0)
        val launch = (game.view.step as Step.Plant).seconds * TICKS_PER_SECOND + 1
        while (world.tick < launch - 31L) tick()
    }

    @Test fun followTheWestGroupThroughStoneCover() {
        // Same armoury departure, now with the director, door, stair, body clearance
        // and automatic camera active. Never point the lens at a hidden actor.
        val start = mission.copy(scenario = mission.scenario.copy(soldier = ARMOURY))
        val game = NightSession(Attempt(start.withArmouryDoor(),
            NIGHT_RULES.withArmouryDoor().withSignalStair().withPatrolClearance(), 7L))
        val patrol = PatrolStart(game)
        val world = game.world
        lens.turn(248.0 - lens.yawDegrees, .0)
        game.frame(0L)
        fun tick() {
            assertEquals(1, game.frame((world.tick + 1) * 33_333_334L))
            lens.follow(world, game.view, game.lastHitTick)
            assertEquals(Status.PLAYING, world.status)
        }
        reachTrench(game, ::tick)
        val file = File("build/reports/western-line.bin")
        file.parentFile!!.mkdirs()
        val firstSeen = mutableMapOf<Long, Int>()
        var together = 0
        GuardRecorder(patrol).record(file) { tape, snapshot ->
            for (age in -30 until 180) {
                tick()
                if (age == 0) assertEquals(248.0, lens.yawDegrees, .001)
                if (age == 90) assertTrue(lens.yawDegrees in 268.0..270.0)
                val ids = world.foes.filter { it.hp > 0 && it.id in world.visible }.map { it.id }
                val west = ids.filter { it in 112L..115L }
                for ((i, id) in west.withIndex()) {
                    firstSeen.putIfAbsent(id, age + 31)
                    val at = world.foe(id)!!.pos
                    for (other in west.take(i)) {
                        assertTrue("Overlapping men at $age", distance(at, world.foe(other)!!.pos) >= 2 * BODY_RADIUS)
                    }
                }
                if (west.size >= 3) together++
                pool.update(game.view)
                level.forEach(tape::writeFloat)
                tape.writeFloat(lens.fov.toFloat())
                tape.writeInt(ids.size)
                ids.forEach(tape::writeLong)
                snapshot(lens, age + 31)
                val quads = mesh.write(game.bursts.effects, lens, bytes, game.view)
                tape.writeInt(quads)
                tape.write(bytes.array(), 0, bytes.remaining())
            }
        }
        println("First view of each western contact $firstSeen, three together for $together ticks")
        assertTrue(firstSeen.size >= 3 && together >= 5)
        tick()
        assertEquals(248.0, lens.yawDegrees, .001)
        assertEquals(420, game.view.flareTicks)
    }

    @Test fun launchAndExtinguishWithTheActualDefenceClock() {
        // Isolate the defence timer from enemy tactics as in FlarePoolTest.
        // Walk out of the armoury, around the bank and into the western trench.
        val start = mission.copy(scenario = mission.scenario.copy(soldier = ARMOURY))
        val game = NightSession(Attempt(start, Rules.BASE, 7L))
        val patrol = PatrolStart(game)
        if (game.autoFire) game.toggleAutoFire()
        val world = game.world
        val man = world.soldier
        game.frame(0L)
        fun tick() {
            assertEquals(1, game.frame((world.tick + 1) * 33_333_334L))
            lens.follow(world)
            assertEquals(Status.PLAYING, world.status)
        }
        reachTrench(game, ::tick)
        val file = File("build/reports/flare.bin")
        file.parentFile!!.mkdirs()
        val open = Vec2(3.0, 118.0)
        val hidden = Vec2(3.0, 113.0)
        val released = List(3) { ChaseCamera().apply { resize(960, 540); turn(38.0 - yawDegrees, .0) } }
        var atTurn = .0
        val bearing = Math.toRadians(38.0)
        val path = man.pos
        GuardRecorder(patrol).record(file) { tape, snapshot ->
            for (age in -30..600) {
                // Pan into the saddle as the soldier steps along the parapet.
                // Manual replay input takes priority over the automatic look.
                val u = ((age + 8.0) / 105).coerceIn(.0, 1.0)
                val ease = u * u * (3 - 2 * u)
                lens.turn(259.0 + 12.0 * ease - lens.yawDegrees, .0)
                if (age in 24..67) {
                    game.steer(-.57 * kotlin.math.cos(bearing), -.57 * kotlin.math.sin(bearing), released[1], true)
                }
                if (age == 68) game.move(.0, .0, .0)
                tick()
                val view = game.view
                if (age == 60) {
                    atTurn = released.first().yawDegrees
                    // Just under half of the 129° turn has elapsed on tick 59.
                    assertTrue("turn $atTurn", atTurn in 335.0..338.0)
                    released[0].interruptGlance()
                    released[1].turn(7.0, 2.0)
                }
                for ((i, look) in released.withIndex()) {
                    look.follow(world, view, if (i == 2 && age == 60) world.tick else game.lastHitTick)
                    if (age >= 60) {
                        assertEquals((atTurn + (if (i == 1) 7.0 else .0)).mod(360.0), look.yawDegrees, 1e-8)
                    }
                }
                if (age in 24..67) assertEquals(path.y, man.pos.y, 1e-5)
                if (age == 67) assertTrue(man.pos.x < path.x - 1.0)
                pool.update(view)
                val active = age in 0..599
                assertEquals(if (active) 600 - age else 0, view.flareTicks)
                assertEquals(if (active) 340.0 else 170.0, visionRange(world, man, open), .001)
                assertTrue(lineOfSight(world, man.pos, man.eyes, open, 1.6))
                assertFalse(lineOfSight(world, man.pos, man.eyes, hidden, 1.6))
                val quads = mesh.write(game.bursts.effects, lens, bytes, view)
                if (active) assertTrue("No visible burn at $age", quads in 1..48)
                else assertEquals(0, quads)
                if (age < 180) {
                    level.forEach(tape::writeFloat)
                    snapshot(lens, age + 31)
                    tape.writeInt(quads)
                    tape.write(bytes.array(), 0, bytes.remaining())
                }
            }
        }
    }

    @Test fun worldAnchorRiseFadePauseSeekAndACrowdedExchange() {
        val attempt = Attempt(mission, Rules.BASE, 7L)
        val dark = attempt.view()
        val defence = mission.steps.filterIsInstance<Step.Defend>().single()
        val burn = dark.copy(step = defence, flareTicks = 600)
        lens.follow(attempt.world)
        fun centre(ticks: Int): Vec3 {
            val count = mesh.write(emptyList(), lens, bytes, burn.copy(flareTicks = ticks))
            assertTrue("No source with $ticks ticks left", count in 1..48)
            // The bright centre is blended last.
            fun mean(offset: Int) = (1..4).sumOf {
                bytes.getFloat(bytes.limit() - it * ShotMesh.STRIDE + offset).toDouble()
            } / 4
            return Vec3(mean(0), mean(4), mean(8))
        }
        val start = centre(600)
        val peak = centre(552)
        val saved = bytes.array().copyOf(bytes.remaining())
        val end = centre(1)
        assertTrue(peak.y > start.y + 7 && peak.y > end.y + 2 && end.y > 8)
        assertTrue(distance(Vec2(peak.x, peak.z), Vec2(defence.flare.x, defence.flare.y)) < .6)
        assertTrue((bytes.get(bytes.limit() - 5).toInt() and 255) in 1..18)
        assertEquals(peak, centre(552))
        assertArrayEquals(saved, bytes.array().copyOf(bytes.remaining()))
        lens.turn(38.0, 4.0)
        lens.follow(attempt.world)
        assertTrue((centre(552) - peak).length < .00002)
        assertEquals(0, mesh.write(emptyList(), lens, bytes, dark.copy(flareTicks = 600)))
        val flash = NightBurst(BurstKind.FLASH, 7L, 1, start, peak)
        val busy = List(ShotMesh.LIMIT) { flash }
        assertTrue(mesh.write(busy, lens, bytes, burn) in 210..ShotMesh.QUADS)
        assertEquals(ShotMesh.QUADS, mesh.write(busy, lens, bytes, dark))
    }
}
