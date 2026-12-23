package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class ShotMeshTest {
    private val mesh = ShotMesh()
    private val data = ByteBuffer.allocateDirect(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.nativeOrder())
    private val world = chowki7().start(7L)
    private val lens = ChaseCamera().apply { resize(1280, 720); turn(-yawDegrees, .0); follow(world) }
    private val start = Vec3(lens.eyeX + 1.2, lens.eyeY, lens.eyeZ - 4)
    private val end = Vec3(start.x + 8.0, start.y - .6, start.z - 60.0)
    private fun draw(vararg effects: NightBurst): Int {
        val count = mesh.write(effects.asList(), lens, data)
        assertEquals(count * 4 * ShotMesh.STRIDE, data.remaining())
        for (v in 0 until count * 4) {
            val p = point(v)
            assertTrue(p.x.isFinite() && p.y.isFinite() && p.z.isFinite())
            assertTrue(alpha(v) in 1..255)
        }
        return count
    }
    private fun point(i: Int): Vec3 {
        val base = i * ShotMesh.STRIDE
        return Vec3(data.getFloat(base).toDouble(), data.getFloat(base + 4).toDouble(), data.getFloat(base + 8).toDouble())
    }
    private fun alpha(i: Int) = data.get(i * ShotMesh.STRIDE + 15).toInt() and 255
    private fun centre(i: Int) = (point(i) + point(i + 1) + point(i + 2) + point(i + 3)) * .25
    private fun close(a: Vec3, b: Vec3) = assertTrue("expected $a, got $b", (a - b).length < .00003)
    private fun bytes() = ByteArray(data.remaining()).also { data.duplicate().get(it) }

    @Test fun aRecedingTracerAdvancesInMetresAndDoesNotMoveWithTheCamera() {
        val line = NightBurst(BurstKind.TRACER, 7L, 1, start, end)
        assertEquals(2, draw(line))
        close(start, (point(0) + point(1)) * .5)
        val tip = start + (end - start) * (1.0 / 3)
        close(tip, (point(2) + point(3)) * .5)
        fun x(p: Vec3) = lens.project(p.x, p.y, p.z).x
        assertTrue(abs(x(tip) - (x(start) + (x(end) - x(start)) / 3)) > 20f)
        assertTrue(alpha(2) > alpha(0))
        lens.turn(18.0, -2.0)
        lens.follow(world)
        draw(line)
        close(tip, (point(2) + point(3)) * .5)
        line.age = 2
        draw(line)
        close(end, (point(2) + point(3)) * .5)
        line.age = 3
        assertEquals(0, draw(line))
    }

    @Test fun flashesUseTheSocketAndVaryByShotWithoutFlickeringOnASecondDraw() {
        val man = world.soldier
        val foe = world.foes.first()
        val shot = Event.Shot(man.id, Weapon.INSAS, man.pos, foe.pos, foe.id)
        var socket = start
        val pool = NightBursts { socket }
        world.visible += foe.id
        Rules.EMPTY.step(world, Input())
        world.events += shot
        pool.observe(world)
        val light = pool.effects.first { it.kind == BurstKind.FLASH }
        assertTrue((light.to - start).length > 1.0)
        assertTrue(draw(light) in 2..4)
        close(start, centre(0))
        val initial = bytes()
        draw(light)
        assertArrayEquals(initial, bytes())
        draw(NightBurst(BurstKind.FLASH, light.tick, light.ordinal + 3, start, light.to))
        assertFalse(initial.contentEquals(bytes()))
        socket = Vec3(start.x - .22, start.y, start.z)
        Rules.EMPTY.step(world, Input())
        pool.observe(world)
        assertTrue(draw(light) > 0)
        close(socket, centre(0))
        assertEquals(start, pool.effects.first { it.kind == BurstKind.TRACER }.from)
        light.age = 2
        assertEquals(0, draw(light))
        light.age = 1
        light.displayOrigin = null
        assertEquals(0, draw(light))
    }

    @Test fun impactsRiseSpreadFadeAndAreGoneByTheSixthTick() {
        for (kind in listOf(BurstKind.HIT, BurstKind.MISS)) {
            val dust = NightBurst(kind, 7L, 13, start)
            assertTrue(draw(dust) in 2..4)
            val first = centre(0)
            val width = (point(1) - point(0)).length
            val opacity = alpha(0)
            dust.age = 5
            assertTrue(draw(dust) > 0)
            assertTrue(centre(0).y > first.y)
            assertTrue((point(1) - point(0)).length > width)
            assertTrue(alpha(0) < opacity)
            dust.age = 6
            assertEquals(0, draw(dust))
        }
    }

    @Test fun theFixedBudgetPrioritisesFreshShotsAndClearsTheReusableBuffer() {
        val sockets = Array(80) { NightBurst(BurstKind.FLASH, it.toLong(), 0, Vec3(it.toDouble(), 1.0, 0.0), end) }
        assertTrue(draw(*sockets) in 1..ShotMesh.QUADS)
        val centres = (0 until data.remaining() / (4 * ShotMesh.STRIDE)).map { centre(it * 4).x }
        assertTrue(centres.any { abs(it - 79.0) < .00003 })
        assertTrue(centres.none { it < 15.0 })
        assertEquals(0, draw())
        assertEquals(0, data.remaining())
    }

    @Test fun onlyAnInterceptAtTheMatchingPointThrowsMetalSparks() {
        val man = world.soldier
        val foe = world.foes.first()
        val shot = Event.Shot(man.id, Weapon.INSAS, man.pos, foe.pos, foe.id)
        val point = Vec2(man.pos.x + .6, man.pos.y - 1.7)
        val miss = Event.Miss(man.id, shot.weapon, foe.id, point)
        val pool = NightBursts { start }
        world.visible += foe.id
        fun impact(at: Vec2, material: CoverMaterial): NightBurst {
            Rules.EMPTY.step(world, Input())
            world.events.addAll(listOf(shot, miss, Event.Impact(at, material)))
            pool.observe(world)
            return pool.effects.last { it.kind == BurstKind.MISS }
        }
        assertEquals(2, draw(impact(point, CoverMaterial.WOOD)))
        assertEquals(2, draw(impact(man.pos, CoverMaterial.STEEL)))
        val metal = impact(point, CoverMaterial.STEEL)
        assertEquals(4, draw(metal))
        metal.age = 3
        assertEquals(2, draw(metal))
    }
}
