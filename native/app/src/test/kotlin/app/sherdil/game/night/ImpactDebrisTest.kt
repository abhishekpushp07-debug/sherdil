package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.CoverMaterial
import app.sherdil.rules.Surface
import app.sherdil.rules.TICKS_PER_SECOND
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class ImpactDebrisTest {
    private val world = chowki7().start(7L)
    private val lens = ChaseCamera().apply { resize(1280, 720); follow(world) }
    private val mesh = ShotMesh()
    private val data = ByteBuffer.allocate(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.nativeOrder())
    private val point = Vec3(80.3, snowHeight(119.3) + 1.1, 119.3)
    private fun hit(material: CoverMaterial? = null, surface: Surface? = null, dx: Double = 1.0) =
        NightBurst(BurstKind.MISS, 73L, 6, point, incoming = point + Vec3(dx * 8, .4, .0),
            material = material, surface = surface)
    private fun draw(hit: NightBurst, age: Int): Int {
        hit.age = age
        return mesh.write(listOf(hit), lens, data)
    }
    private fun vertex(i: Int): Vec3 {
        val b = i * ShotMesh.STRIDE
        return Vec3(data.getFloat(b).toDouble(), data.getFloat(b + 4).toDouble(), data.getFloat(b + 8).toDouble())
    }
    private fun centre(q: Int): Vec3 {
        val i = q * 4
        return (vertex(i) + vertex(i+1) + vertex(i+2) + vertex(i+3)) * .25
    }

    @Test fun shardsGritAndSparksFollowGravityAndReboundFromTheNearFace() {
        for (wall in listOf(CoverMaterial.ICE, CoverMaterial.TIN, CoverMaterial.SANDBAG,
            CoverMaterial.EARTH, CoverMaterial.STONE, CoverMaterial.WOOD)) {
            val heights = DoubleArray(3)
            for (age in 0..2) {
                val q = draw(hit(wall), age) - 1
                assertTrue(q in 1..3)
                val p = centre(q)
                heights[age] = p.y
                assertTrue("$wall must eject on the near side", p.x > point.x)
                draw(hit(wall, dx = -1.0), age)
                val back = centre(q)
                assertEquals("$wall reversed X", 2 * point.x, back.x + p.x, .00003)
                assertEquals("$wall reversed Z", 2 * point.z, back.z + p.z, .00003)
                assertEquals(p.y, back.y, .00003)
            }
            val acceleration = (heights[2] - 2 * heights[1] + heights[0]) * TICKS_PER_SECOND * TICKS_PER_SECOND
            assertEquals("$wall gravity", -9.81, acceleration, .025)
        }
    }

    @Test fun canvasSpillsLowWhileIceSplintersAndTinSparksTravelFurther() {
        fun fragment(material: CoverMaterial) = centre(draw(hit(material), 2) - 1) - point
        val ice = fragment(CoverMaterial.ICE)
        val canvas = fragment(CoverMaterial.SANDBAG)
        val earth = fragment(CoverMaterial.EARTH)
        assertTrue("Ice splinters must clear the heavy grit", ice.y > canvas.y + .06)
        assertTrue("Sandbag and earth should have different ejection", (earth - canvas).length > .045)
        assertTrue("Tin sparks should travel further than grit", fragment(CoverMaterial.TIN).length > canvas.length + .09)
        assertTrue("Canvas spill should fall below the entry", centre(draw(hit(CoverMaterial.SANDBAG), 5) - 1).y < point.y)
    }

    @Test fun groundProfilesHaveDifferentFlightsAndNeverChaseTheLens() {
        val shots = Surface.entries.map { hit(surface = it) }
        val centres = shots.map {
            assertEquals(4, draw(it, 3))
            centre(2)
        }
        lens.turn(60.0, 1.5)
        lens.follow(world)
        for (i in shots.indices) {
            draw(shots[i], 3)
            assertTrue((centre(2) - centres[i]).length < .00003)
            for (j in 0 until i)
                assertTrue("Identical spray for ${shots[i].surface} and ${shots[j].surface}",
                    (centres[i] - centres[j]).length > .03)
        }
    }

    @Test fun fullImpactBudgetReplaysByteForByteAndExpires() {
        val shots = List(2 * ShotMesh.LIMIT) { hit(CoverMaterial.entries[it % CoverMaterial.entries.size]) }
        for (age in 0..5) {
            shots.forEach { it.age = age }
            val quads = mesh.write(shots, lens, data)
            assertTrue(quads in ShotMesh.LIMIT * 2..ShotMesh.QUADS)
            val first = data.array().copyOf(data.limit())
            assertEquals(quads, mesh.write(shots, lens, data))
            assertArrayEquals(first, data.array().copyOf(data.limit()))
        }
        shots.forEach { it.age = 6 }
        assertEquals(0, mesh.write(shots, lens, data))
    }
}
