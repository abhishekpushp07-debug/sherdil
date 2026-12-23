package app.sherdil.game.night

import app.sherdil.rules.ArmourPiece
import app.sherdil.rules.fingerprint
import kotlin.math.pow
import org.junit.Assert.*
import org.junit.Test

class HealthBarTest {
    private val world = NightSession().world
    private val man = world.soldier
    private val bar = HealthBar()

    @Test fun healthBarShowsThe75MarkAtTheSameAnchorOnPhoneAndFold() = with(bar) {
        for (w in listOf(720f, 864f, 979f, 980f, 1280f, 1440f)) {
            man.hp = 75.0
            val before = world.fingerprint()
            read(man, w)
            assertEquals(before, world.fingerprint())
            assertEquals(w - 235f, left, 0f)
            assertEquals(w - 25f, right, 0f)
            assertEquals(157.5f, mark - left, 0f)
            assertEquals(mark, fill, 0f)
            assertEquals(.75f, share, 0f)
            assertEquals(75, points)
            val vest = ArmourPanel(ArmourPiece.VEST).apply { place(w) }
            assertTrue(vest.left + vest.width < left)
            assertTrue(StatusHeader.iconTop + StatusHeader.iconSize < top)
            assertTrue(bottom > top && bottom < 83f)
        }
    }

    @Test fun aFractionOfHealthCannotReportDeathFullHealthOrAnUnreachedMark() = with(bar) {
        for ((hp, number) in listOf(-7.0 to 0, 0.0 to 0, .4 to 1, 1.0 to 1, 29.9 to 29,
            74.9 to 74, 75.0 to 75, 75.5 to 75, 99.6 to 99, 100.0 to 100, 110.0 to 100)) {
            man.hp = hp
            read(man, 720f)
            assertEquals("HP $hp", number, points)
            assertEquals(hp.coerceIn(0.0, 100.0) / 100.0, share.toDouble(), .000001)
            assertEquals(hp < 75.0, fill < mark)
            assertEquals(hp > 75.0, fill > mark)
            assertTrue(fill in left..right)
        }
    }

    @Test fun theMarkHasItsOwnContrastAboveAndBelow75() = with(bar) {
        fun light(rgb: Int): Double {
            fun component(shift: Int): Double {
                val s = (rgb.ushr(shift) and 255) / 255.0
                return if (s <= .04045) s / 12.92 else ((s + .055) / 1.055).pow(2.4)
            }
            return .2126 * component(16) + .7152 * component(8) + .0722 * component(0)
        }
        for (hp in listOf(.4, 74.9, 75.0, 75.5, 100.0)) {
            man.hp = hp
            read(man, 720f)
            assertEquals(255, markInk.ushr(24))
            assertEquals(255, outline.ushr(24))
            assertTrue((light(markInk) + .05) / (light(outline) + .05) >= 7.0)
        }
    }
}
