package app.sherdil.game.expedition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceTextureTest {
    @Test fun grainAndReliefShareOneUploadWithIndependentUnsignedChannels() {
        val grain = ByteArray(256 * 256) { it.toByte() }
        val relief = ByteArray(grain.size) { (it / 256).toByte() }
        val map = grainRelief(grain, relief)
        assertEquals("grain", map.name)
        assertEquals(256, map.width)
        assertEquals(256, map.height)
        assertEquals(2, map.channels)
        assertTrue(map.pixels.isDirect)
        assertEquals(0, map.pixels.position())
        assertEquals(grain.size * 2, map.pixels.remaining())
        for (i in grain.indices) {
            assertEquals(i % 256, map.pixels[2 * i].toInt() and 255)
            assertEquals(i / 256, map.pixels[2 * i + 1].toInt() and 255)
        }
    }

    @Test fun bothSourcePlanesMustBeExact() {
        val source = ByteArray(256 * 256)
        assertThrows(IllegalArgumentException::class.java) { grainRelief(source.copyOf(source.size - 1), source) }
        assertThrows(IllegalArgumentException::class.java) { grainRelief(source, source.copyOf(source.size + 1)) }
    }
}
