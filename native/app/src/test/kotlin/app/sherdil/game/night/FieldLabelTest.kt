package app.sherdil.game.night

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot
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

    @Test fun actionTextAtTheSmallScreenMinimumFitsTheRoundButtonsAndGoldPrompt() {
        assertTrue(FieldLabel.buttonSize >= 24f)
        assertTrue(FieldLabel.promptSize >= 24f)
        // Roboto Medium advances at 24 units rounded up, plus the deepest 5-unit descender.
        val scale = FieldLabel.buttonSize / 24f
        val bottom = FieldLabel.buttonBaseline + 5f * scale
        assertTrue(hypot(64f * scale / 2, bottom) <= 51f - 2f) // Sprint
        for (width in listOf(77f, 63f, 75f, 87f, 63f, 84f)) { // Crouch, Stand, Reload, Loading, Cover, Holding
            assertTrue(hypot(width * scale / 2, bottom) <= 56f - 2f)
        }
        // Hold to plant is the longest action. Keep both rounded ends and the progress strip clear.
        val prompt = FieldLabel.promptSize / 24f
        assertTrue(138f * prompt + 2 * 16f <= 175f)
        assertTrue(8f + 5f * prompt < 94f / 2 - 15f)
    }

    @Test fun bothStanceActionsClearTheCaptionAndStayInsideTheButtonEvenAt640By320() = with(StanceAction) {
        val top = FieldLabel.buttonBaseline - 18f * maxOf(24f, FieldLabel.buttonSize) / 24f
        val knee = FieldLabel.symbolY + symbolTop + StatusHeader.iconSize
        assertTrue((top - knee) * 320f / 720f >= 1f)
        val limit = FieldControls(1440f, 720f).crouch.radius - 2f
        assertTrue(hypot(symbolLeft, FieldLabel.symbolY + symbolTop) < limit)
        assertTrue(symbolLeft + StatusHeader.iconSize < arrowX - wing - stroke / 2)
        assertTrue(hypot(arrowX + wing, FieldLabel.symbolY + arrowTop) + stroke / 2 < limit)
        assertTrue(FieldLabel.symbolY + arrowBottom + stroke / 2 < top)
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
