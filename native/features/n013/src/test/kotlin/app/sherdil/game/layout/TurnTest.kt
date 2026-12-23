package app.sherdil.game.layout

import org.junit.Assert.assertEquals
import org.junit.Test

class TurnTest {
    @Test fun turnCardSaysPhoneTedaKaro() {
        assertEquals("phone teda karo", TurnLanguage.HINGLISH.label)
        assertEquals("फ़ोन टेढ़ा करो", TurnLanguage.HINDI.label)
        assertEquals("Turn your phone sideways", TurnLanguage.ENGLISH.label)
        assertEquals(listOf("Turn your phone", "sideways"), TurnLanguage.ENGLISH.lines)
        for (language in TurnLanguage.entries) {
            assertEquals(language.label, language.lines.joinToString(" "))
        }
    }

    @Test fun uprightBlocksOnlyTheMission() {
        val mission = listOf("play", "paused", "revive")
        val menus = listOf("title", "missions", "brief", "guide", "records", "result", "home", "shop", "settings", "replay")
        for (layout in LayoutClass.entries) {
            for (screen in mission + menus) {
                assertEquals("$layout $screen", layout == LayoutClass.UPRIGHT && screen in mission, needsTurn(screen, layout))
            }
        }
    }
}
