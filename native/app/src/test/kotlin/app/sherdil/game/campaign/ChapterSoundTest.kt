package app.sherdil.game.campaign

import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.*
import org.junit.Test

class ChapterSoundTest {
    private class Scene : Chapter {
        override var step = 0
        override var cue = ""
        override var hp = 100
        override var risk = 0f
        override var result = Result.LIVE
        override val objective = ""
        override val status = ""
        override val action = ""
        override val x = .0
        override val y = .0
        override val goalX = .0
        override val goalY = .0
        override val stars = 0
        override fun tick(input: Orders) = Unit
        override fun scene(out: SceneSink) = Unit
    }

    private fun ChapterSound.samples(frames: Int) = ShortArray(2 * frames).also(::render)
    private fun ShortArray.rms() = sqrt(map { it.toDouble() * it }.average())
    private fun ShortArray.rms(channel: Int) = sqrt((channel until size step 2)
        .sumOf { this[it].toDouble() * this[it] } / (size / 2))

    @Test fun bedsAreStereoDistinctAndContinuousAcrossWrites() {
        val village = ChapterSound(2).samples(7200)
        val river = ChapterSound(3).samples(7200)
        val ridge = ChapterSound(4).samples(7200)
        assertFalse(village.contentEquals(river))
        assertFalse(village.contentEquals(ridge))
        assertFalse(river.contentEquals(ridge))
        for (bed in listOf(village, river, ridge)) {
            assertTrue(bed.rms() in 70.0..3000.0)
            assertTrue((0 until bed.size step 2).any { bed[it] != bed[it + 1] })
        }
        val blocked = ChapterSound(3)
        assertArrayEquals(river, blocked.samples(2400) + blocked.samples(4800))
    }

    @Test fun landmarkCuesAreAudibleAndARepeatedSnapshotDoesNotReplayThem() {
        for ((operation, step, cue) in listOf(
            Triple(2, 3, "The school bell rings. The fog lifts."),
            Triple(3, 1, "Rockslide ahead. Ambush above the road."),
        )) {
            val sound = ChapterSound(operation)
            val bed = ChapterSound(operation)
            val scene = Scene()
            sound.observe(scene)
            scene.step = step
            scene.cue = cue
            repeat(20) { sound.observe(scene) }
            val first = sound.samples(7200)
            val ambient = bed.samples(7200)
            assertTrue("operation $operation", first.rms() > ambient.rms() * 1.4)
            assertTrue(first.maxOf { abs(it.toInt()) } < 28_000)
            sound.samples(3 * ChapterSound.RATE)
            bed.samples(3 * ChapterSound.RATE)
            sound.observe(scene)
            assertArrayEquals(bed.samples(240), sound.samples(240))
        }
    }

    @Test fun theRidgeReportFollowsTheNestSideAndOnlyPlaysOncePerShot() {
        for (playerMovesEast in listOf(false, true)) {
            val game = Baaz()
            repeat(82) { game.tick(Orders(east = if (playerMovesEast) 1.0 else -1.0)) }
            assertEquals(100, game.hp)
            game.tick(Orders(low = true))
            assertEquals(71, game.hp)
            assertEquals(29, requireNotNull(game.lastReport).damage)

            val sound = ChapterSound(4)
            val bed = ChapterSound(4)
            repeat(20) { sound.observe(game) }
            // Measure the direct attack before the fixed reflection arrives.
            val received = sound.samples(2200)
            val ambient = bed.samples(2200)
            val direct = ShortArray(received.size) { (received[it] - ambient[it]).toShort() }
            val nearer = if (playerMovesEast) 0 else 1
            assertTrue(direct.rms(nearer) > direct.rms(1 - nearer) * 1.15)
            assertTrue(received.rms() > ambient.rms() * 1.4)
            assertTrue(received.maxOf { abs(it.toInt()) } < 28_000)

            sound.samples(3 * ChapterSound.RATE)
            bed.samples(3 * ChapterSound.RATE)
            sound.observe(game)
            assertArrayEquals(bed.samples(240), sound.samples(240))
        }
    }

    @Test fun ridgeCaptionAndUnrelatedHealthDropDoNotCreateAReport() {
        val sound = ChapterSound(4)
        val bed = ChapterSound(4)
        val scene = Scene()
        sound.observe(scene)
        scene.cue = "The shot passed. Move now."
        scene.hp = 71
        sound.observe(scene)
        assertArrayEquals(bed.samples(7200), sound.samples(7200))
    }

    @Test fun riskWarningHasHeadroomAndACompletedRouteFadesQuietly() {
        val sound = ChapterSound(3)
        val scene = Scene()
        scene.risk = 1f
        sound.observe(scene)
        val warning = sound.samples(22_000)
        assertTrue(warning.rms() > ChapterSound(3).samples(22_000).rms() * 1.2)
        assertTrue(warning.maxOf { abs(it.toInt()) } < 28_000)

        scene.result = Result.WON
        sound.observe(scene)
        sound.samples(3 * ChapterSound.RATE)
        assertTrue(sound.samples(240).all { it == 0.toShort() })
    }
}
