package app.sherdil.rules

import app.sherdil.rules.tools.WARNING
import app.sherdil.rules.tools.ammoPicture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AmmoPictureTest {
    /** Warning-red points in the lower third, and in the rest of the picture. */
    private fun red(rounds: Int): Pair<Int, Int> {
        val image = ammoPicture(rounds).image
        val rows = (0 until image.height).map { y -> (0 until image.width).count { x -> image.getRGB(x, y) == WARNING.rgb } }
        return rows.drop(image.height * 2 / 3).sum() to rows.take(image.height * 2 / 3).sum()
    }

    @Test
    fun `Picture · the low warning shows at a quarter magazine and not above it`() {
        for (rounds in listOf(4, 5)) {
            val (low, rest) = red(rounds)
            assertTrue(low > 1_000, "Only $low red points with $rounds rounds")
            assertEquals(0, rest)
        }
        assertEquals(0 to 0, red(rounds = 6))
    }
}
