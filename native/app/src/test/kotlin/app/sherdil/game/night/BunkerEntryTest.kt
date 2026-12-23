package app.sherdil.game.night

import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Guard
import app.sherdil.rules.PEEK_TICKS
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.guard
import java.io.DataOutputStream
import java.io.File
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

/** Walk the live mission to the trench, then record fourteen seconds with no cuts or repositioning. */
class BunkerEntryTest {
    private val patrol = PatrolStart()
    private val session = patrol.session
    private val world = session.world
    private val man = world.soldier
    private val floor get() = Night.of(world).floor
    private val camera = ChaseCamera().apply { resize(960, 540) }
    private val recorder = NightRouteRecorder(patrol)
    private val report = File("build/reports/bunker.bin")
    private var tape: DataOutputStream? = null
    private var frame = 0
    private var climbing = false

    @Test fun retreatThroughTheDoorTakeBothSuppliesThenReachTheRoofOnlyFromOutdoors() {
        session.frame(0)
        runTo(84.0, 116.5)
        assertTrue("Trench not in reach", session.canCover)
        assertEquals(Floor.OUTSIDE, floor)
        requireNotNull(report.parentFile).mkdirs()
        DataOutputStream(report.outputStream().buffered()).use { out ->
            tape = out
            session.move(0.0, 0.0, 0.0)
            session.cover(true)
            repeat(6) { tick() }
            assertEquals(201L, man.shelter?.cover)
            assertEquals(Guard.DUCKED, man.guard)
            session.cover(false)
            repeat(PEEK_TICKS) { tick() }
            assertEquals(Guard.PEEKING, man.guard)
            runTo(78.65, 116.5)
            runTo(78.65, 90.8)
            runTo(81.95, 90.8)
            assertEquals(Floor.OUTSIDE, floor)
            runTo(81.95, 97.6)
            take(314, "firstaid")
            runTo(85.8, 94.2)
            take(315, "frag")
            // The cutaway must not turn an east wall or the stair into a second exit.
            runTo(81.95, 94.2)
            runTo(81.95, 90.8)
            assertEquals(Floor.OUTSIDE, floor)
            assertTrue("Round trip took $frame ticks", frame <= 420)
            session.move(0.0, 0.0, 0.0)
            while (frame < 420) tick()
            tape = null
        }
        runTo(STAIR_FOOT.x + 2.1, 90.8)
        runTo(STAIR_FOOT.x + 2.1, STAIR_FOOT.y)
        assertEquals(Floor.OUTSIDE, floor)
        // The second take starts in the courtyard, with the same session,
        // backpack, patrol and cover state as the exit from the signal room.
        climbing = true
        frame = 0
        DataOutputStream(File(report.parentFile, "ascent.bin").outputStream().buffered()).use { out ->
            tape = out
            runTo(84.0, STAIR_FOOT.y, climbAllowance = 60)
            assertEquals(Floor.ROOF, floor)
            assertEquals(3.0, man.raised, 0.0)
            assertTrue(camera.showPiece(-2L, world))
            runTo(84.0, 96.1)
            assertTrue("Climb took $frame ticks", frame <= 135)
            session.move(0.0, 0.0, 0.0)
            while (frame < 135) tick()
            val fire = Night.of(world).mark.at
            val point = camera.project(fire.x, 7.35, fire.y)
            assertTrue("Signal cropped at $point", point.depth > 0 && point.x in 160f..800f &&
                point.y in 80f..480f)
            assertTrue("Signal hidden behind the player at $point", kotlin.math.abs(point.x - 480f) > 60f)
            tape = null
        }
    }

    @Test fun westTrenchAlsoReachesTheSignalDoor() = flank(200L, 74.0, 78.65, 1.0)
    @Test fun eastTrenchSkirtsTheStairAndReachesTheSameDoor() = flank(202L, 95.0, 89.3, -1.0)

    @Test fun southernLipAndTankFromTheEastTrenchAndRoof() {
        // Three independent stills during one continuous walk. Turning the
        // inspection lens leaves movement and the gameplay camera untouched.
        val file = File(report.parentFile, "sights.bin")
        requireNotNull(file.parentFile).mkdirs()
        session.frame(0)
        DataOutputStream(file.outputStream().buffered()).use { out ->
            fun look(index: Int, bearing: Double, up: Double) {
                val lens = ChaseCamera().apply {
                    resize(960, 540)
                    turn(bearing - yawDegrees, up)
                    follow(world)
                }
                if (index == 1) {
                    assertTrue(lens.showPiece(201L, world))
                    val lip = lens.project(84.0, 4.8, 115.4)
                    assertTrue("Trench outside the central view: $lip",
                        lip.depth > 0 && lip.x in 250f..710f && lip.y in 90f..450f)
                } else {
                    assertTrue(lens.showPiece(ChowkiId.TANK, world))
                    val tank = lens.project(110.0, 5.2, 117.0)
                    assertTrue("Tank behind player or out of frame: $tank",
                        tank.depth > 0 && tank.x in 565f..838f && tank.y in 95f..430f)
                }
                recorder.write(out, lens, index, climbing = true)
            }
            runTo(81.0, 127.0)
            look(1, 359.0, -2.0)
            runTo(84.0, 116.5)
            runTo(95.0, 116.5)
            session.move(0.0, 0.0, 0.0)
            session.cover(true)
            repeat(6) { tick() }
            assertEquals(202L, man.shelter?.cover)
            assertEquals(Guard.DUCKED, man.guard)
            look(2, 78.0, .0)
            session.cover(false)
            repeat(PEEK_TICKS) { tick() }
            runTo(89.3, 116.5)
            runTo(89.3, STAIR_FOOT.y)
            climbing = true
            runTo(84.0, STAIR_FOOT.y, climbAllowance = 60)
            assertEquals(Floor.ROOF, floor)
            look(3, 113.0, -2.0)
        }
    }

    private fun flank(cover: Long, x: Double, gap: Double, pan: Double) {
        session.frame(0)
        runTo(84.0, 116.5)
        runTo(x, 116.5)
        session.move(0.0, 0.0, 0.0)
        session.cover(true)
        repeat(6) { tick() }
        assertEquals(cover, man.shelter?.cover)
        assertEquals(Guard.DUCKED, man.guard)
        for (width in listOf(1280, 864)) {
            val lens = ChaseCamera()
            lens.resize(width, 720)
            // From the west parapet the two roofs span more than the square
            // lens. Keep its actual field of view and inspect both ends of a pan.
            val views = when {
                cover == 202L -> listOf(312.0)
                width == 1280 -> listOf(348.0)
                else -> listOf(337.0, 359.0)
            }
            val file = File("build/reports/trench-$cover-$width.bin")
            requireNotNull(file.parentFile).mkdirs()
            DataOutputStream(file.outputStream().buffered()).use { out ->
                for ((i, heading) in views.withIndex()) {
                    lens.turn(heading - lens.yawDegrees, if (i == 0) 2.0 else .0)
                    lens.follow(world)
                    recorder.write(out, lens, i + 1)
                }
            }
        }
        session.cover(false)
        repeat(PEEK_TICKS) { tick() }
        assertEquals(Guard.PEEKING, man.guard)
        runTo(gap, 116.5)
        runTo(gap, 90.8)
        assertEquals(Floor.OUTSIDE, floor)
        // Match a continuous right-thumb pan while the movement stick stays held north-up.
        val steps = kotlin.math.ceil(distance(man.pos, Vec2(81.95, 90.8)) / .14).toInt()
        val startYaw = camera.yawDegrees
        repeat(steps) {
            session.move(pan * .85, 0.0, .0)
            camera.turn(pan * 100.0 / steps, 0.0)
            tick()
        }
        assertEquals((startYaw + pan * 100.0).mod(360.0), camera.yawDegrees, .001)
        runTo(81.95, 90.8)
        runTo(81.95, 94.5)
        assertEquals(Floor.ROOM, floor)
        assertEquals(.0, man.raised, .0)
    }

    private fun take(id: Long, item: String) {
        assertEquals(Floor.ROOM, floor)
        assertEquals(id, session.view.button)
        fun count() = man.bag.filter { it.itemId == item }.sumOf { it.count }
        val old = count()
        session.move(0.0, 0.0, 0.0)
        session.use(true)
        tick()
        session.use(false)
        tick()
        assertEquals(old + 1, count())
        assertTrue(world.items.none { it.id == id })
        println("frame=$frame collected=$item at=${man.pos}")
    }

    private fun runTo(x: Double, z: Double, climbAllowance: Int = 0) {
        val destination = Vec2(x, z)
        val start = world.tick
        val budget = (distance(man.pos, destination) / .14).toInt() + 12 + climbAllowance
        while (distance(man.pos, destination) > .08) {
            assertTrue("Blocked at ${man.pos} toward $destination", world.tick - start < budget)
            // Keep the initial north-up stick basis while panning, as a held move does on screen.
            val push = .85 / distance(man.pos, destination)
            session.move((x - man.pos.x) * push, (man.pos.y - z) * push, 0.0)
            tick()
        }
    }

    private fun tick() {
        val old = man.pos
        val previous = floor
        val rise = man.raised
        assertEquals(1, session.frame((world.tick + 1) * 33_333_334L))
        assertEquals(Status.PLAYING, world.status)
        assertTrue("Unexpected jump at $frame", distance(old, man.pos) <= .141)
        if (floor != previous) {
            val location = if (tape == null) "off-tape" else "frame=${frame + 1}"
            println("$location tick=${world.tick} $previous -> $floor at=${man.pos}")
            if (floor == Floor.ROOM || previous == Floor.ROOM) {
                assertTrue(man.pos.x in 81.3 + BODY_RADIUS..82.6 - BODY_RADIUS)
                assertTrue(man.pos.y in 92.85..93.15)
            } else {
                assertEquals(Floor.ROOF, floor)
                assertTrue(man.pos.x in 86.7..87.0 && man.pos.y in 97.4..98.7)
            }
        }
        assertEquals("A continuous rise on each tick", rise, man.raised, .09)
        when {
            floor == Floor.ROOF -> assertEquals(3.0, man.raised, 0.0)
            climbing && man.pos.x in 87.0..88.2 ->
                assertEquals((88.2 - man.pos.x) * 2.5, man.raised, .00001)
            else -> assertEquals(0.0, man.raised, .0)
        }
        val out = tape
        if (out == null) {
            val x = camera.eyeX
            val y = camera.eyeY
            val z = camera.eyeZ
            camera.follow(world)
            if (world.tick > 1) {
                val step = hypot(hypot(camera.eyeX - x, camera.eyeZ - z), camera.eyeY - y)
                assertTrue("Lens jumped $step m on tick ${world.tick}", step < 1.25)
            }
            return
        }
        frame++
        fun sweep(start: Int, end: Int): Double {
            val t = ((frame - start).toDouble() / (end - start)).coerceIn(0.0, 1.0)
            return t * t * (3 - 2 * t)
        }
        val heading = if (climbing) 294 - 18 * sweep(0, 66) + 28 * sweep(73, 118)
        else 350 + 10 * sweep(0, 130) + 175 * sweep(150, 248) -
            48 * sweep(255, 310) + 51 * sweep(310, 371) - 23 * sweep(371, 420)
        val x = camera.eyeX
        val y = camera.eyeY
        val z = camera.eyeZ
        camera.turn(Math.IEEEremainder(heading - camera.yawDegrees, 360.0), 0.0)
        camera.follow(world)
        val drift = hypot(hypot(camera.eyeX - x, camera.eyeZ - z), camera.eyeY - y)
        if (frame > 1) assertTrue("Lens jumped $drift m at $frame", drift < if (climbing) .50 else 1.25)
        val boots = camera.project(man.pos.x, snowHeight(man.pos.y) + man.raised, man.pos.y)
        assertTrue("Feet cropped at $frame $boots", boots.depth > 0 && boots.y in 280f..525f)
        if (floor == Floor.ROOM) {
            assertTrue("Lens below the lintel at $frame", camera.eyeY < 6.25)
            assertTrue("Slab must still shelter the room at $frame", camera.showPiece(-2L, world))
        }
        recorder.write(out, camera, frame, climbing)
    }
}
