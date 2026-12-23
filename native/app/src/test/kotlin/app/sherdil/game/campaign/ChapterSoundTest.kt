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
            Triple(4, 1, "The shot passed. Move now."),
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
