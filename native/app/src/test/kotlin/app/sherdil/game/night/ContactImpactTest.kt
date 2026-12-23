package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class ContactImpactTest {
    private val world = chowki7().start(7L)
    private val man = world.soldier
    private val foe = world.foes.first()
    private val lens = ChaseCamera().apply { resize(960, 540); follow(world) }
    private val mesh = ShotMesh()
    private val buffer = ByteBuffer.allocate(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.LITTLE_ENDIAN)

    private fun miss(z: Double, material: CoverMaterial? = null, matched: Boolean = true): NightBurst {
        val at = Vec2(80.3, z)
        val source = Vec3(80.3, 5.4, 107.0)
        val pool = NightBursts { source }
        world.visible += foe.id
        Rules.EMPTY.step(world, Input())
        world.events.addAll(listOf(
            Event.Shot(foe.id, Weapon.AK, foe.pos, man.pos, man.id),
            Event.Miss(foe.id, Weapon.AK, man.id, at),
            Event.Impact(if (matched) at else foe.pos, material),
        ))
        val before = world.fingerprint()
        pool.observe(world)
        assertEquals(before, world.fingerprint())
        return pool.effects.single { it.kind == BurstKind.MISS }
    }

    private fun draw(e: NightBurst, age: Int): Int {
        e.age = age
        return mesh.write(listOf(e), lens, buffer)
    }

    private fun vertex(i: Int): Vec3 {
        val at = i * ShotMesh.STRIDE
        return Vec3(buffer.getFloat(at).toDouble(), buffer.getFloat(at + 4).toDouble(), buffer.getFloat(at + 8).toDouble())
    }

    private fun centre(q: Int) = (0..3).map { vertex(q * 4 + it) }.reduce(Vec3::plus) * .25
    private fun channel(q: Int, c: Int) = buffer.get(q * 4 * ShotMesh.STRIDE + 12 + c).toInt() and 255

    @Test fun shallowDustStaysOnTheHitPointEvenWhenTheLensTurns() {
        for (z in listOf(116.57, 131.1)) {
            val shot = miss(z)
            assertEquals(4, draw(shot, 1))
            val patch = (0..3).map(::vertex)
            for (v in patch) assertEquals(snowHeight(v.z), v.y, .016)
            assertEquals(shot.from.x, centre(0).x, .0001)
            assertEquals(z, centre(0).z, .0001)
            lens.turn(73.0, 3.0)
            lens.follow(world)
            draw(shot, 1)
            assertEquals(patch, (0..3).map(::vertex))
            assertEquals(0, draw(shot, 6))
        }
        assertEquals(2, draw(miss(117.0, CoverMaterial.STEEL, matched = false), 0))
        assertEquals(2, draw(miss(117.0, matched = false), 0))
    }

    @Test fun snowPowderRisesFurtherThanDirtAndOnlyOnTheRealSnowSurface() {
        // The smoothed visual slope starts before the authored snow.
        val earth = miss(119.3)
        val snow = miss(122.2)
        assertEquals(Surface.GROUND, world.terrain.surface(Vec2(80.3, 119.3)))
        assertEquals(Surface.SNOW, world.terrain.surface(Vec2(80.3, 122.2)))
        draw(earth, 4)
        val dirt = centre(1).y - earth.from.y
        assertTrue("Brown dust expected", channel(1, 0) > channel(1, 2))
        draw(snow, 4)
        assertTrue(channel(1, 2) > channel(1, 0))
        assertTrue(centre(1).y - snow.from.y > dirt + .06)
        val plume = centre(1)
        val opacity = channel(1, 3)
        draw(snow, 5)
        assertTrue(channel(1, 3) < opacity && centre(1).y > plume.y)
    }

    @Test fun aBlindLocalMissCarriesNoInformationAboutTheShootersDirection() {
        fun vertices(source: Vec2): ByteArray {
            val field = chowki7().start(7L)
            val hidden = field.foes.first()
            hidden.pos = source
            val soldier = field.soldier
            val at = Vec2(soldier.pos.x + .6, soldier.pos.y)
            val pool = NightBursts { error("No visible muzzle") }
            Rules.EMPTY.step(field, Input())
            field.events.addAll(listOf(
                Event.Shot(hidden.id, Weapon.AK, source, soldier.pos, soldier.id),
                Event.Miss(hidden.id, Weapon.AK, soldier.id, at),
                Event.Impact(at, null),
            ))
            pool.observe(field)
            val miss = pool.effects.single()
            assertNull(miss.incoming)
            assertTrue(draw(miss, 2) in 1..4)
            return buffer.array().copyOf(buffer.remaining())
        }
        assertArrayEquals(vertices(Vec2(9.0, 128.0)), vertices(Vec2(145.0, 132.0)))
    }

    @Test fun chipsEjectFromTheNearFaceAndDropUnderGravity() {
        for (kind in listOf(CoverMaterial.WOOD, CoverMaterial.STONE)) {
            val e = miss(114.0, kind)
            val heights = (0..2).map { age ->
                val count = draw(e, age)
                assertTrue(count in 2..4)
                val q = count - 1
                val i = q * 4
                val length = ((vertex(i + 2) + vertex(i + 3)) - (vertex(i) + vertex(i + 1))).length * .5
                val width = (vertex(i + 1) - vertex(i)).length
                assertTrue("A flying $kind chip needs a long axis", length > width * 1.8)
                assertTrue(channel(q, 0) < 245 && centre(q).z < e.from.z)
                centre(q).y
            }
            assertTrue(heights[1] > heights[0])
            assertTrue(heights[2] - heights[1] < heights[1] - heights[0] - .004)
        }
    }
}
