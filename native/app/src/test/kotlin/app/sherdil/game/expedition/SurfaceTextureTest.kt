package app.sherdil.game.expedition

import java.io.ByteArrayInputStream
import java.io.EOFException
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

    @Test fun foliagePreservesEveryCoverageByteAcrossRowsChannelsAndStreamChunks() {
        val count = 256 * 256
        val planes = mapOf(
            "bough.r8" to ByteArray(count) { it.toByte() },
            "sedge.r8" to ByteArray(count) { (it / 256).toByte() },
            "spruce.r8" to ByteArray(count) { (it xor (it / 256)).toByte() },
            "runner.r8" to ByteArray(count) { (it * 43 + 11).toByte() },
        )
        val map = foliageMasks { name ->
            object : ByteArrayInputStream(planes.getValue(name)) {
                override fun read(bytes: ByteArray, offset: Int, length: Int) =
                    super.read(bytes, offset, minOf(length, 137))
            }
        }
        assertEquals("bough", map.name)
        assertEquals(256, map.width)
        assertEquals(256, map.height)
        assertEquals(4, map.channels)
        assertTrue(map.pixels.isDirect)
        assertEquals(0, map.pixels.position())
        assertEquals(4 * count, map.pixels.remaining())
        for (i in 0 until count) {
            assertEquals(i % 256, map.pixels[4 * i].toInt() and 255)
            assertEquals(i / 256, map.pixels[4 * i + 1].toInt() and 255)
            assertEquals((i % 256) xor (i / 256), map.pixels[4 * i + 2].toInt() and 255)
            assertEquals((i * 43 + 11) and 255, map.pixels[4 * i + 3].toInt() and 255)
        }
    }

    @Test fun eachFoliageMaskMustFillExactlyOnePlane() {
        for (bad in listOf("bough.r8", "sedge.r8", "spruce.r8", "runner.r8")) {
            fun malformed(delta: Int) = foliageMasks { name ->
                ByteArrayInputStream(ByteArray(256 * 256 + if (name == bad) delta else 0))
            }
            assertThrows(EOFException::class.java) { malformed(-1) }
            assertThrows(IllegalArgumentException::class.java) { malformed(1) }
        }
    }
}
