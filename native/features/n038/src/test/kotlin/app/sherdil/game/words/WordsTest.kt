package app.sherdil.game.words

import org.junit.Assert.*
import org.junit.Test

class WordsTest {
    @Test fun languagePreferencesUseExplicitIds() {
        val persisted = listOf(
            "english" to GameLanguage.ENGLISH,
            "hinglish" to GameLanguage.HINGLISH,
            "hindi" to GameLanguage.HINDI,
        )
        for ((id, language) in persisted) {
            assertEquals(id, language.id)
            assertEquals(language, GameLanguage.read(id))
        }
        for (invalid in listOf(null, "", "2", "ENGLISH", "future-language")) {
            assertEquals(GameLanguage.HINGLISH, GameLanguage.read(invalid))
        }
    }

    @Test fun missingHindiAndBlankEnglishIdentifyTheEntryAndLanguage() {
        val missing = assertThrows(IllegalArgumentException::class.java) {
            Words.from("combat.pickup", mapOf(GameLanguage.ENGLISH to "Take", GameLanguage.HINGLISH to "Uthao"))
        }
        assertTrue(missing.message.orEmpty().contains("combat.pickup"))
        assertTrue(missing.message.orEmpty().contains("hindi"))

        val blank = assertThrows(IllegalArgumentException::class.java) {
            Words("combat.drop", "Chhodo", "छोड़ो", " \n\t")
        }
        assertTrue(blank.message.orEmpty().contains("combat.drop"))
        assertTrue(blank.message.orEmpty().contains("english"))
    }

    @Test fun translationsAndRepeatedTokensCanAppearInDifferentOrders() {
        val words = Words.from("combat.nearby", linkedMapOf(
            GameLanguage.ENGLISH to "{distance} to {item}, then take {item}",
            GameLanguage.HINDI to "{item} उठाओ। {distance} दूर है {item}।",
            GameLanguage.HINGLISH to "{item} {distance} door, {item} uthao",
        ))
        assertEquals("combat.nearby", words.key)
        assertEquals("{item} {distance} door, {item} uthao", words[GameLanguage.HINGLISH])
        assertEquals("{item} उठाओ। {distance} दूर है {item}।", words[GameLanguage.HINDI])
        assertEquals("{distance} to {item}, then take {item}", words[GameLanguage.ENGLISH])
    }

    @Test fun droppingDistanceOrDuplicatingItemFailsValidation() {
        val missing = assertThrows(IllegalArgumentException::class.java) {
            Words("combat.range", "{item} {distance} door", "{item} दूर", "{item} at {distance}")
        }
        assertTrue(missing.message.orEmpty().contains("combat.range"))
        assertTrue(missing.message.orEmpty().contains("hindi"))
        assertTrue(missing.message.orEmpty().contains("distance"))

        val duplicate = assertThrows(IllegalArgumentException::class.java) {
            Words("combat.take", "{item} uthao", "{item} उठाओ", "Take {item} {item}")
        }
        assertTrue(duplicate.message.orEmpty().contains("combat.take"))
        assertTrue(duplicate.message.orEmpty().contains("english"))
        assertTrue(duplicate.message.orEmpty().contains("item"))
    }
}
