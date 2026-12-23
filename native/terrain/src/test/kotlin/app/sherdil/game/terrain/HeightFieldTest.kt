package app.sherdil.game.terrain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.math.sqrt

class HeightFieldTest {
    @Test fun twistedCellUsesItsOwnPlaneOnEitherSideOfTheNortheastSouthwestDiagonal() {
        val field = HeightField(2, 2, 2.0) { east, south -> east * south }
        assertEquals(0.0, field.floor(0.5, 0.5)!!.up, 0.0)
        assertEquals(0.0, field.floor(0.5, 1.5)!!.up, 0.0)
        assertEquals(2.0, field.floor(1.5, 1.5)!!.up, 0.0)
        assertEquals(4.0, field.floor(2.0, 2.0)!!.up, 0.0)
    }

    @Test fun tiltedPlaneYieldsAnUpwardUnitNormalAndItsFootingOnBothTriangles() {
        val field = HeightField(3, 2, 2.0, surfaceId = 71L, footingAt = { east, _ ->
            if (east < 2) Footing.SOIL else Footing.ROCK
        }) { east, south -> 3 + 2 * east - 3 * south }
        for (east in listOf(0.25, 1.5, 2.0, 3.5)) {
            val hit = field.floor(east, 1.0)!!
            assertEquals(2 * east, hit.up, 1e-12)
            assertEquals(-2 / sqrt(14.0), hit.normal.east, 1e-12)
            assertEquals(3 / sqrt(14.0), hit.normal.south, 1e-12)
            assertEquals(1 / sqrt(14.0), hit.normal.up, 1e-12)
            assertEquals(71L, hit.surfaceId)
            assertEquals(if (east < 2) Footing.SOIL else Footing.ROCK, hit.material)
        }
    }

    @Test fun invalidDimensionsAndNonFiniteHeightsFailBeforePublishingTheGrid() {
        fun invalid(cols: Int, rows: Int, spacing: Double, height: Double = 0.0) {
            assertThrows(IllegalArgumentException::class.java) {
                HeightField(cols, rows, spacing) { _, _ -> height }
            }
        }
        invalid(1, 2, 1.0)
        invalid(2, 1, 1.0)
        invalid(2, 2, -1.0)
        invalid(2, 2, Double.NaN)
        invalid(Int.MAX_VALUE, 2, 1.0)
        invalid(257, 256, 1.0)
        invalid(2, 2, 1.0, Double.NEGATIVE_INFINITY)
    }
}
