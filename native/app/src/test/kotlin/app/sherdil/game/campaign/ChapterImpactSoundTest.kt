package app.sherdil.game.campaign

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt
import org.junit.Assert.*
import org.junit.Test

class ChapterImpactSoundTest {
    @Test fun bridgeShotsAndClatterOnlyEnterAtTheirResolvedTicks() {
        val game = bridge()
        val audio = Comparison(4, game)
        audio.observe()
        // Any last regular report from the approach has already finished when sampling begins.
        audio.diff(ChapterSound.RATE)
        val beats = mutableMapOf<Int, IntArray>()
        repeat(68) {
            game.tick(Orders(low = true))
            audio.observe()
            repeat(3) { audio.observe() }
            beats[game.bridgeTick] = audio.diff(1600)
        }
        val clatter = ROPE_TICK + 19
        for (tick in listOf(LAMP_TICK - 1, ROPE_TICK - 1, clatter - 1)) {
            assertTrue("Unexpected sound at tick $tick", beats.getValue(tick).all { it == 0 })
        }
        for (tick in listOf(LAMP_TICK, ROPE_TICK, clatter)) {
            assertTrue("No impact at tick $tick", beats.getValue(tick).rms() > 130.0)
        }
        assertTrue("Bridge clatter should pan from the listener's left",
            beats.getValue(clatter).rms(0) > beats.getValue(clatter).rms(1) * 1.16)
        val glass = beats.getValue(LAMP_TICK + 4)
        val timber = beats.getValue(ROPE_TICK + 4)
        assertTrue("Glass should ring brighter than the bridge timber", glass.brightness() > timber.brightness())
        assertTrue(audio.peak < 26_866)
    }

    @Test fun aPausedBridgeBeatDoesNotReplayFromTheSameSnapshot() {
        val game = bridge()
        val audio = Comparison(4, game)
        audio.observe()
        audio.diff(ChapterSound.RATE)
        repeat(LAMP_TICK) { game.tick(Orders(low = true)) }
        assertTrue(game.lampHit)
        audio.observe()
        assertTrue(audio.diff(800).rms() > 130.0)
        audio.pauseAndResume()
        audio.observe()
        assertTrue(audio.diff(1600).all { it == 0 })
    }

    @Test fun anOffCenterGrenadeUsesItsLandingPositionAndDoesNotRepeat() {
        for (moveEast in listOf(false, true)) {
            val game = Rasad()
            game.walk(0.0, 31.0)
            repeat(550) { if (game.step == 0) game.tick(Orders(low = true)) }
            assertEquals(1, game.step)
            game.walk(0.0, 35.0, low = true)
            repeat(210) { if (game.grenadeIn == 0) game.tick(Orders(low = true)) }
            assertTrue(game.grenadeIn > 0)
            while (game.grenadeIn > 2) game.tick(Orders(east = if (moveEast) 1.0 else -1.0))
            assertTrue(abs(game.x - game.grenadeX) > 4.0)

            val audio = Comparison(3, game)
            audio.observe()
            // A new observer first sees the slide stage here. Let that earlier cue and
            // the warning ring decay before measuring the actual grenade.
            audio.warmUp()
            repeat(2) {
                game.tick(Orders(low = true))
                audio.observe()
                if (!game.grenadeImpact) assertTrue(audio.diff(1600).all { it == 0 })
            }
            assertTrue(game.grenadeImpact)
            repeat(4) { audio.observe() }
            val hit = audio.diff(2200)
            val nearChannel = if (moveEast) 0 else 1
            assertTrue(hit.rms() > 200.0)
            assertTrue(hit.rms(nearChannel) > 1.16 * hit.rms(1 - nearChannel))
            audio.diff(14_400)
            assertTrue("The blast has no decay tail", audio.diff(4800).rms() > 35.0)
            audio.diff(ChapterSound.RATE)
            audio.observe()
            assertTrue(audio.diff(4000).all { it == 0 })
            assertTrue("Grenade mix peak ${audio.peak} hit the output ceiling", audio.peak < 26_866)
        }
    }

    private fun bridge(): Baaz {
        val game = Baaz()
        for ((x, y) in listOf(-8.0 to 10.0, 7.0 to 19.0, -7.0 to 28.0, 0.0 to 38.0)) {
            game.waitForReport()
            game.walk(x, y)
        }
        game.walk(game.goalX, game.goalY)
        game.tick(Orders(act = true))
        repeat(3) {
            game.waitForReport()
            game.walk(game.goalX, game.goalY)
            game.waitForReport()
            repeat(18) { game.tick(Orders(act = true)) }
        }
        assertEquals(0, game.bridgeTick)
        return game
    }

    private fun Baaz.waitForReport() {
        val previous = lastReport
        repeat(220) {
            tick(Orders(low = true))
            if (lastReport !== previous) return
        }
        error("No report at step $step")
    }

    private fun Chapter.walk(east: Double, north: Double, low: Boolean = false) {
        repeat(720) {
            val dx = east - x
            val dy = north - y
            val gap = hypot(dx, dy)
            if (gap <= .25) return
            assertEquals(cue, Result.LIVE, result)
            tick(Orders(east = dx / gap, north = dy / gap, low = low))
        }
        error("Cannot reach ($east, $north) from ($x, $y)")
    }

    private class Comparison(operation: Int, private val game: Chapter) {
        private val audio = ChapterSound(operation)
        private val bed = ChapterSound(operation)
        private val common = object : Chapter by game {}
        var peak = 0
            private set

        fun observe() {
            audio.observe(game)
            bed.observe(common)
        }

        fun pauseAndResume() {
            for (sound in listOf(audio, bed)) {
                sound.enable(false)
                sound.enable(true)
            }
        }

        fun warmUp() {
            diff(2 * ChapterSound.RATE)
            peak = 0
        }

        fun diff(frames: Int): IntArray {
            val actual = ShortArray(frames * 2).also(audio::render)
            val ambient = ShortArray(frames * 2).also(bed::render)
            peak = maxOf(peak, actual.maxOf { abs(it.toInt()) })
            return IntArray(actual.size) { actual[it] - ambient[it] }
        }
    }

    private fun IntArray.rms(channel: Int? = null): Double {
        val samples = if (channel == null) indices else channel until size step 2
        return sqrt(samples.sumOf { this[it].toDouble() * this[it] } / samples.count())
    }

    private fun IntArray.brightness(): Double {
        val changes = (2 until size).sumOf {
            val delta = (this[it] - this[it - 2]).toDouble()
            delta * delta
        }
        val energy = sumOf { it.toDouble() * it }
        return if (energy > 0.0) sqrt(changes / energy) else 0.0
    }
}
