package app.sherdil.game.night

import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Shape
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.distance
import app.sherdil.rules.itemRow
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The live soldier has one collision radius at every pack level. This measures
 * gameplay clearance with a real load. The host test also checks the worn mesh. */
class TankReturnTest {
    @Test fun collectThePackAndSuppliesThenReturnFromTheCacheUpTheEastStair() {
        val patrol = PatrolStart()
        val game = patrol.session
        val world = game.world
        val man = world.soldier
        val tank = world.cover.single { it.id == ChowkiId.TANK }.shape as Shape.Circle
        val cargo = listOf(312L, 313L, 311L).sumOf { id ->
            val pile = world.items.single { it.id == id }
            requireNotNull(itemRow(pile.itemId)).weight * pile.count
        }
        val camera = ChaseCamera().apply { resize(960, 540) }
        val recorder = NightRouteRecorder(patrol)
        var tape: DataOutputStream? = null
        val sounds = ByteBuffer.allocate(345 * 16)
        var frame = 0
        var closestTank = Double.POSITIVE_INFINITY
        var closestRail = Double.POSITIVE_INFINITY
        var climbing = 0
        fun tick() {
            val from = man.pos
            val rise = man.raised
            assertEquals(1, game.frame((world.tick + 1) * 33_333_334L))
            assertEquals(Status.PLAYING, world.status)
            val out = tape ?: return
            frame++
            if (frame in 255..256) {
                val flash = game.bursts.effects.single { it.kind == BurstKind.FLASH && it.age == frame - 255 }
                val tip = requireNotNull(patrol.pose(man.id).muzzle(world))
                assertEquals("Moving flash $frame", tip, flash.displayOrigin)
                if (frame == 256) assertTrue("The rifle must move", tip != flash.from)
            }
            val ring = game.noise
            sounds.putFloat(ring.centre?.x?.toFloat() ?: 0f).putFloat(ring.centre?.y?.toFloat() ?: 0f)
            sounds.putFloat(ring.radius.toFloat()).putFloat(ring.opacity)
            assertEquals(1, man.pack)
            assertTrue("Keep the supplies on the return", man.carriedWeight >= cargo)
            assertTrue("Discontinuity at $frame", distance(from, man.pos) <= .141 && man.raised - rise in .0.. .051)
            val tankGap = hypot(man.pos.x - tank.x, man.pos.y - tank.y) - tank.r - BODY_RADIUS
            closestTank = minOf(closestTank, tankGap)
            // Both handrails in NightPosts run 56 cm off the stair centre,
            // from the landing to 1 cm past the foot, with 57 mm square stock.
            val dx = man.pos.x - man.pos.x.coerceIn(STAIR_FOOT.x - 1.20, STAIR_FOOT.x + .01)
            val dz = abs(man.pos.y - STAIR_FOOT.y) - .56
            val railGap = hypot(dx, dz) - BODY_RADIUS - .0285
            closestRail = minOf(closestRail, railGap)
            if (man.raised > .0 && man.raised < 3.0) climbing++
            val t = (frame / 210.0).coerceAtMost(1.0)
            camera.turn(347.0 - 56.0 * t * t * (3 - 2 * t) - camera.yawDegrees, .0)
            camera.follow(world)
            if (tankGap < 2.0) assertTrue("Tank hidden at $frame", camera.showPiece(ChowkiId.TANK, world))
            recorder.write(out, camera, frame, climbing = true)
        }
        fun walk(x: Double, z: Double) {
            val goal = Vec2(x, z)
            val start = world.tick
            while (distance(man.pos, goal) > .08) {
                assertTrue("Blocked at ${man.pos} toward $goal", world.tick - start < 180)
                val push = .85 / distance(man.pos, goal)
                game.move((x - man.pos.x) * push, (man.pos.y - z) * push, .0)
                tick()
            }
        }
        fun take(id: Long) {
            game.move(.0, .0, .0)
            assertEquals("Pickup at ${man.pos}", id, game.view.button)
            game.use(true)
            tick()
            game.use(false)
            tick()
            assertFalse("Item $id left behind", world.items.any { it.id == id })
        }

        game.frame(0L)
        assertEquals(0, man.pack)
        walk(81.0, 127.0)
        walk(78.65, 116.5)
        walk(78.65, 113.8)
        walk(74.0, 113.8)
        take(300L)
        assertEquals(1, man.pack)
        walk(84.0, 113.8)
        take(312L)
        walk(95.0, 113.8)
        take(313L)
        walk(99.5, 113.8)
        walk(100.0, 119.5)
        walk(108.0, 119.5)
        take(311L)
        walk(112.5, 119.7)
        assertFalse(game.view.goals.cacheFound)

        val firstTick = world.tick + 1
        val report = File("build/reports/tank-return.bin")
        requireNotNull(report.parentFile).mkdirs()
        DataOutputStream(report.outputStream().buffered()).use { out ->
            tape = out
            take(310L)
            assertTrue(game.view.goals.cacheFound)
            walk(109.9, 119.4)
            walk(107.6, 118.6)
            walk(107.5, 116.8)
            walk(100.5, 111.6)
            walk(89.35, 102.3)
            walk(89.3, STAIR_FOOT.y)
            walk(84.0, STAIR_FOOT.y)
            assertEquals(Floor.ROOF, Night.of(world).floor)
            assertEquals(3.0, man.raised, .0)
            game.move(.0, .0, .0)
            while (frame < 345) tick()
        }
        println("firstTick=$firstTick frames=$frame cargo=$cargo tankGap=$closestTank railGap=$closestRail climbing=$climbing")
        assertEquals(345, frame)
        assertFalse(sounds.hasRemaining())
        report.resolveSibling("tank-return-sound.bin").writeBytes(sounds.array())
        assertTrue("Skirt the tank without contact", closestTank in .12.. .55)
        assertTrue("Turn and climb between the rails", closestRail in .05.. .19)
        assertTrue("Full stair ascent", climbing in 59..60)
    }
}
