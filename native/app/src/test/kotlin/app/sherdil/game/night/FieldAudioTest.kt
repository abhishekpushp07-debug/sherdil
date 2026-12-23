package app.sherdil.game.night

import org.junit.Assert.*
import org.junit.Test

/** Exercise the real output pump with deliberate short writes. No Android device is implied. */
class FieldAudioTest {
    private class Device(private val chunk: Int = 82) : FieldPump.Device {
        val samples = mutableListOf<Short>()
        var released = 0

        override fun write(pcm: ShortArray, offset: Int): Int {
            val n = minOf(chunk, pcm.size - offset)
            if (n > 0) repeat(n) { samples += pcm[offset + it] }
            return n
        }

        override fun release() { released++ }
    }

    private var serial = 0
    private val switches = mutableListOf<Boolean>()
    private val pump = FieldPump({ switches += it }) { pcm ->
        val first = ++serial * 1000
        for (i in pcm.indices) pcm[i] = (first + i).toShort()
    }

    @Test fun stereoShortWritesNeverRepeatAReportOrMixTwice() {
        val device = Device()
        val key = Any()
        pump.request(key)
        assertFalse(pump.block())
        assertTrue(pump.gain(key) { device })
        assertFalse(pump.gain(key) { error("duplicate track") })
        assertTrue(pump.block())
        assertEquals(1, serial)
        assertEquals((1000 until 1480).map(Int::toShort), device.samples)
        assertEquals(listOf(true), switches)
    }

    @Test fun delayedFocusLossPauseAndFreshGainNeverRestoreAnOldBuffer() {
        val first = Device()
        val second = Device()
        val key = Any()
        pump.request(key)
        assertTrue(pump.gain(key) { first })
        assertTrue(pump.block())
        pump.silence()
        assertFalse(pump.block())
        assertEquals(1, first.released)
        assertTrue(pump.gain(key) { second })
        assertTrue(pump.block())
        assertEquals(2000.toShort(), second.samples.first())
        pump.cancel()
        pump.cancel()
        assertEquals(1, second.released)
        assertFalse(pump.gain(key) { error("late gain after pause") })
        pump.request(Any())
        assertFalse(pump.gain(key) { error("previous listener still owns focus") })
        assertEquals(listOf(true, false, true, false), switches)
    }

    @Test fun failedWritesReleaseTheTrackAndDoNotLoopOnSilence() {
        for (result in listOf(0, -6)) {
            val key = Any()
            val device = Device(result)
            pump.request(key)
            assertTrue(pump.gain(key) { device })
            assertFalse(pump.block())
            assertFalse(pump.block())
            assertEquals(1, device.released)
            assertFalse(switches.last())
        }
    }
}
