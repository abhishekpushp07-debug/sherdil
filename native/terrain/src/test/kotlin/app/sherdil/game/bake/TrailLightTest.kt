package app.sherdil.game.bake

import app.sherdil.game.terrain.Chowki7
import app.sherdil.game.terrain.HeightField
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TrailLightTest {
    private fun ground(grade: Double = 0.0) = HeightField(81, 111, 2.0) { x, _ -> grade * (x - 80) }

    private fun Geometry.wall(x: Float, z: Float, bottom: Float, top: Float, width: Float = 1f) {
        val a = vertex(x, bottom, z, 0)
        val b = vertex(x, bottom, z + width, 0)
        val c = vertex(x, top, z + width, 0)
        val d = vertex(x, top, z, 0)
        face(a, b, c)
        face(c, d, a)
    }

    private fun ByteArray.at(x: Double, z: Double) =
        this[(z * 16).toInt() * 768 + ((x - 56) * 16).toInt()].toInt() and 255

    @Test fun oneMetreCasterHasContactAFilteredEastSouthShadowAndClearOppositeSide() {
        val bank = Geometry(205).apply {
            wall(80f, 30f, -.12f, 1f)
            wall(84f, 60f, -.02f, .34f, .026f)
        }
        val map = trailLight(ground(), bank)
        assertEquals(768 * 1152, map.size)
        assertEquals(255, map.at(79.5, 30.5))
        assertTrue(map.at(80.0, 30.5) in 60..78)
        assertEquals(125, map.at(81.0, 30.8))
        assertEquals(255, map.at(81.8, 30.1))
        assertEquals(125, map.at(81.8, 31.2))
        assertTrue(map.at(82.05, 30.8) in 126..254)
        assertEquals(255, map.at(82.25, 30.8))
        assertTrue("Subpixel blade", map.at(84.38, 60.1) in 126..254)
    }

    @Test fun risingTerrainShortensTheRayAndBuriedSurfacesCastNothing() {
        val bank = Geometry(205).apply {
            wall(80f, 14f, -.1f, 1f)
            wall(90f, 31f, 3f, 4.8f)
        }
        val map = trailLight(ground(.5), bank)
        assertEquals(125, map.at(80.7, 14.6))
        assertEquals(255, map.at(81.3, 14.6))
        assertEquals(255, map.at(90.0, 31.4))
    }

    @Test fun castersOutsideTheCropCanShadeItsEdgesWithoutWrapping() {
        val map = trailLight(ground(), Geometry(205).apply {
            wall(55.4f, 1f, -.1f, 1f)
            wall(103.4f, 71.5f, -.1f, 1f)
        })
        assertEquals(125, map.at(56.0, 1.5))
        assertEquals(125, map.at(103.99, 71.99))
        assertEquals(255, map.at(56.0, 71.99))
        assertEquals(255, map.at(103.99, 0.0))
        assertTrue(trailLight(ground(), Geometry(205)).all { it.toInt() == -1 })
        assertThrows(IllegalArgumentException::class.java) {
            trailLight(HeightField(3, 3, 1.0) { _, _ -> 0.0 }, Geometry(205))
        }
    }

    @Test fun actualBankHasReproduciblePatchyShadeAndClearMargins() {
        val hill = Chowki7.create()
        val bank = scree(hill)
        val map = trailLight(hill, bank)
        assertArrayEquals(map, trailLight(hill, bank))
        assertTrue(map.count { (it.toInt() and 255) < 110 } > 300)
        assertTrue(map.count { (it.toInt() and 255) in 110..155 } > 1000)
        assertTrue(map.count { it.toInt() == -1 } > map.size / 2)
    }
}
