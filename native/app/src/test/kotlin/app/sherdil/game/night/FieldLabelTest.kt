package app.sherdil.game.night

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.pow

class FieldLabelTest {
    private fun contrast(ground: Int, backing: Int, foreground: Int = FieldLabel.text): Double {
        val opacity = backing.ushr(24) / 255.0
        fun channel(rgb: Int, shift: Int) = (rgb.ushr(shift) and 255) / 255.0
        fun linear(s: Double) = if (s <= .04045) s / 12.92 else ((s + .055) / 1.055).pow(2.4)
        fun light(sample: (Int) -> Double) =
            .2126 * linear(sample(16)) + .7152 * linear(sample(8)) + .0722 * linear(sample(0))
        val text = light { channel(foreground, it) }
        val panel = light { channel(backing, it) * opacity + channel(ground, it) * (1.0 - opacity) }
        return (maxOf(text, panel) + .05) / (minOf(text, panel) + .05)
    }

    @Test fun anUrgentRangeStaysReadableAcrossSnowAndShadow() {
        assertTrue(contrast(0xffffff, FieldLabel.backing, 0xffff806c.toInt()) < 4.5)
        for (ground in listOf(0x000000, 0xffffff)) {
            assertTrue(contrast(ground, FieldLabel.backing, EdgeWarnings.rangeInk) >= 4.5)
        }
    }

    @Test fun bothHintsReadAgainstSnowAndShadow() {
        // Median RGB in the 960 x 540 Android opening, 49 m [400,349..437,354)
        // and MOVE [70,501..78,514), with a light and a dark extreme.
        for (ground in listOf(0x7c8a98, 0x8995a3, 0xffffff, 0x000000)) {
            if (ground != 0) assertTrue(contrast(ground, 0) < 4.5)
            assertTrue(contrast(ground, FieldLabel.backing) >= 4.5)
        }
    }

    @Test fun aThreeDigitDistanceFitsBothEdgesAndMoveClearsTheStickAndAmmo() {
        assertEquals(24f, FieldLabel.moveSize, 0f)
        assertEquals(24f, FieldLabel.distanceSize, 0f)
        for (width in listOf(720f, 864f, 1280f, 1440f)) {
            val stick = if (width < 930f) 106f else 143f
            val move = 720f - 156f + 80f + 34f
            assertTrue(move - FieldLabel.above > 720f - 156f + 80f)
            assertTrue(move + FieldLabel.below < 720f)
            assertTrue(stick - FieldLabel.halfWidth(80f) > 0)
            assertTrue(stick + FieldLabel.halfWidth(80f) < ammoPanel(width, 720f).left)
            val arrow = if (width >= 980f) 97f else 160f
            val caption = FieldLabel.distanceBaseline(width / 2, arrow, width)
            assertTrue(caption - FieldLabel.above > arrow + 21f)
            assertTrue(caption + FieldLabel.below < 720f)
            for (x in listOf(53f, width - 53f)) for (y in listOf(147f, 550f)) {
                val half = FieldLabel.halfWidth(80f)
                assertTrue(x - half > 0 && x + half < width)
                val baseline = FieldLabel.distanceBaseline(x, y, width)
                val top = baseline - FieldLabel.above
                assertTrue(top > y + 19f)
                assertTrue(baseline + FieldLabel.below < 720f)
            }
        }
    }

    @Test fun theOpeningDistanceDoesNotCoverTheHelmetOnAFold() {
        val session = NightSession()
        val world = session.world
        val goal = requireNotNull(session.view.target)
        val man = world.soldier.pos
        for (width in listOf(720, 864)) {
            val camera = ChaseCamera().apply { resize(width, 720); follow(world) }
            val helmet = camera.project(man.x, snowHeight(man.y) + 1.8, man.y)
            val marker = camera.project(goal.x, snowHeight(goal.y) + 1.7, goal.y)
            val bottom = FieldLabel.distanceBaseline(marker.x, marker.y, width.toFloat()) + FieldLabel.below
            assertTrue("distance $bottom, helmet ${helmet.y}", bottom < helmet.y)
            assertTrue(bottom < marker.y - 20f)
        }
    }
}
