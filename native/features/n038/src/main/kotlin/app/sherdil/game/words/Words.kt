package app.sherdil.game.words

/** Preference IDs remain stable if the language menu changes order. */
enum class GameLanguage(val id: String) {
    HINGLISH("hinglish"),
    HINDI("hindi"),
    ENGLISH("english");

    companion object {
        fun read(value: String?): GameLanguage = entries.firstOrNull { it.id == value } ?: HINGLISH
    }
}

private val namedToken = Regex("""\{([A-Za-z_][A-Za-z0-9_]*)\}""")

/** A complete catalogue entry. Named tokens like {distance} can move but must keep their count. */
class Words(val key: String, private val hinglish: String, private val hindi: String, private val english: String) {
    init {
        require(key.isNotBlank()) { "Translation key is blank" }
        for (language in GameLanguage.entries) {
            require(this[language].isNotBlank()) { "$key has a blank ${language.id} translation" }
        }
        val expected = tokens(hinglish)
        for (language in listOf(GameLanguage.HINDI, GameLanguage.ENGLISH)) {
            val found = tokens(this[language])
            require(found == expected) { "$key ${language.id} placeholders $found must match $expected" }
        }
    }

    operator fun get(language: GameLanguage): String = when (language) {
        GameLanguage.HINGLISH -> hinglish
        GameLanguage.HINDI -> hindi
        GameLanguage.ENGLISH -> english
    }

    companion object {
        fun from(key: String, translations: Map<GameLanguage, String>): Words {
            fun text(language: GameLanguage) = requireNotNull(translations[language]) {
                "$key is missing its ${language.id} translation"
            }
            return Words(key, text(GameLanguage.HINGLISH), text(GameLanguage.HINDI), text(GameLanguage.ENGLISH))
        }

        private fun tokens(text: String) =
            namedToken.findAll(text).groupingBy { it.groupValues[1] }.eachCount()
    }
}
