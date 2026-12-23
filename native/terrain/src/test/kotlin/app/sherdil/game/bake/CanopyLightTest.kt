package app.sherdil.game.bake

import app.sherdil.game.terrain.Chowki7
import app.sherdil.game.terrain.HeightField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanopyLightTest {
    private fun ByteArray.at(east: Double, south: Double): Int {
        val x = (east * 512 / 160).toInt()
        val z = (south * 704 / 220).toInt()
        return this[z * 512 + x].toInt() and 255
    }

    private fun panel(x: Float, y: Float, z: Float, half: Float) = Geometry(255).apply {
        vertex(x - half, y, z - half, 0)
        vertex(x + half, y, z - half, 0)
        vertex(x - half, y, z + half, 0)
        vertex(x + half, y, z + half, 0)
        face(0, 1, 2)
        face(1, 2, 3) // Opposite winding, both sides should block light.
    }

    @Test fun emptyForestLeavesTheWholeFieldLit() {
        val light = canopyLight(Chowki7.create(), emptyList())
        assertEquals(512 * 704, light.size)
        assertTrue(light.all { it == 255.toByte() })
    }

    @Test fun projectedShadeMeetsRisingTerrainBeforeTheFlatGroundIntercept() {
        val hill = HeightField(81, 111, 2.0) { x, _ -> 0.25 * x }
        val light = canopyLight(hill, listOf(panel(38f, 19.5f, 40f, 2f)))
        // Ten metres above the receiver, with 0.25 m of rise per metre east.
        val distance = 10.0 / (0.43 + 0.25 * 0.88)
        assertTrue(light.at(38 + 0.88 * distance, 40 + 0.20 * distance) in 100..160)
        assertEquals(255, light.at(38 + 8.8 / 0.43, 40 + 2.0 / 0.43))
        assertEquals(255, light.at(38.0, 40.0))
    }

    @Test fun distantBranchesCastSofterShadowsThanLowOnes() {
        val flat = HeightField(81, 111, 2.0) { _, _ -> 0.0 }
        // Align the two shadow centres with texel centres.
        fun branch(target: Float, height: Float) = panel(
            target - height * 0.88f / 0.43f, height, 65.15625f - height * 0.20f / 0.43f, 0.46f,
        )
        val light = canopyLight(flat, listOf(branch(40.15625f, 1f), branch(90.15625f, 14f)))
        assertTrue(light.at(40.15, 65.15) < light.at(90.15, 65.15))
        assertEquals(255, light.at(41.10, 65.15))
        assertTrue(light.at(91.10, 65.15) in 165..254)
    }

    @Test fun theActualTreesHaveDarkRootsWithClearGroundInTheYard() {
        val hill = Chowki7.create()
        val light = canopyLight(hill, deodars(hill))
        assertTrue(light.at(66.0, 94.0) < 165)
        assertTrue(light.at(66.0, 94.0) < light.at(65.0, 94.0))
        assertEquals(255, light.at(Chowki7.post.east, Chowki7.post.south))
    }
}
