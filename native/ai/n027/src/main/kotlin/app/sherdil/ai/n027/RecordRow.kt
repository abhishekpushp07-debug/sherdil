package app.sherdil.ai.n027

import app.sherdil.rules.Words
import app.sherdil.save.Language
import app.sherdil.save.LevelBook

/** One line in the list of records. The level is its name in the player's language. */
data class RecordRow(val ticks: Long, val kills: Int, val level: String)

/** Null for a mission he has not won yet. */
fun LevelBook.recordRow(scenario: String, language: Language): RecordRow? =
    best[scenario]?.let { RecordRow(it.ticks, it.kills, it.level.text.title.of(language)) }

internal fun Words.of(language: Language) = when (language) {
    Language.HINGLISH -> hinglish
    Language.HINDI -> hindi
    Language.ENGLISH -> english
}
