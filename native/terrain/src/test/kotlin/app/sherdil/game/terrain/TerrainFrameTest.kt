package app.sherdil.game.terrain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class TerrainFrameTest {
    @Test fun eastUpSouthInFilamentRoundTripsWithinOneMillimetre() {
        val xyz = FloatArray(6)
        TerrainFrame.write(xyz, 0, east = 12.0, south = 8.0, up = 3.0)
        TerrainFrame.write(xyz, 3, east = 159.793, south = 219.933, up = -23.712)
        assertArrayEquals(floatArrayOf(12f, 3f, 8f, 159.793f, -23.712f, 219.933f), xyz, 0f)
        val point = TerrainFrame.read(xyz, 3)
        assertEquals(159.793, point.east, 0.001)
        assertEquals(219.933, point.south, 0.001)
        assertEquals(-23.712, point.up, 0.001)
    }
}
