package app.sherdil.game.campaign

import app.sherdil.game.words.GameLanguage
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot

class RadioFocusTest {
    @Test fun radioLanguagesReachEveryOpeningAndGiveWayToIncomingFire() {
        for (game in listOf(Gaon(), Rasad(), Baaz())) {
            val texts = GameLanguage.entries.map { requireNotNull(game.subtitle(it)) }
            assertEquals(3, texts.distinct().size)
        }
        val game = Baaz()
        repeat(64) { game.tick(Orders(north = if (game.y < 6.0) 1.0 else .0)) }
        assertTrue(game.risk > 0)
        assertNull(game.subtitle(GameLanguage.ENGLISH))
        repeat(19) { game.tick(Orders()) }
        assertEquals("The shot passed. Move now.", game.cue)
        assertNull(game.subtitle(GameLanguage.HINDI))
    }

    @Test fun theSpotterTracksTheLampThenRopeAndNeverPredictsAnUnresolvedCollapse() {
        val game = Baaz()
        fun travel() {
            val x = game.goalX
            val y = game.goalY
            repeat(170) {
                val dx = x - game.x
                val dy = y - game.y
                val d = hypot(dx, dy)
                if (d < .25) return
                game.tick(Orders(dx / d, dy / d))
            }
            error(game.cue)
        }
        travel()
        travel()
        game.tick(Orders(act = true))
        repeat(3) {
            travel()
            repeat(18) { game.tick(Orders(act = true)) }
        }
        for (i in 0..108) {
            val words = game.subtitle(GameLanguage.ENGLISH)
            when (i) {
                in 0..15 -> assertTrue("Missing anticipation at $i", words?.contains("lamp") == true)
                in 16..38 -> assertTrue("Lamp call out of order at $i", words?.contains("dark") == true)
                in 39..75 -> assertTrue("Missing route change at $i", words?.contains("banks") == true)
                108 -> assertNull(words)
            }
            game.tick(Orders(low = true))
        }
        assertEquals("Baaz fired. Bolt open.", game.cue)
        assertNull(game.subtitle(GameLanguage.HINGLISH))
    }
}
