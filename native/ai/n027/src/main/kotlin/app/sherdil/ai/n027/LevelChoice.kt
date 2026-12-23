package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Words
import app.sherdil.save.LevelBook

/** What the player reads about a level. A note says only what the game does today. */
enum class LevelText(val title: Words, val note: Words) {
    RANGROOT(
        Words("Rangroot", "रंगरूट", "Rangroot"),
        Words("Saamne kam log, jawab dheema. Zyada chot par thodi raahat.", "सामने कम लोग, जवाब धीमा। ज़्यादा चोट पर थोड़ी राहत।", "Fewer men against you, slower to react. A short breather when badly hurt."),
    ),
    JAWAN(
        Words("Jawan", "जवान", "Jawan"),
        Words("Barabar ka muqabla. Zyada chot par thodi raahat.", "बराबर का मुक़ाबला। ज़्यादा चोट पर थोड़ी राहत।", "An even fight. A short breather when badly hurt."),
    ),
    COMMANDO(
        Words("Commando", "कमांडो", "Commando"),
        Words("Saamne zyada log, tez jawab, pakka nishana.", "सामने ज़्यादा लोग, तेज़ जवाब, पक्का निशाना।", "More men against you, faster and with a surer aim."),
    ),
    SHERDIL(
        Words("Sherdil", "शेरदिल", "Sherdil"),
        Words("Sabse kathin. Haare to shuru se.", "सबसे कठिन। हारे तो शुरू से।", "The hardest. A loss sends you back to the start."),
    ),
}

val Difficulty.text get() = LevelText.entries[ordinal]

/** One of the four levels on offer. */
data class LevelChoice(val level: Difficulty, val text: LevelText, val chosen: Boolean)

fun LevelBook.choices() = Difficulty.entries.map { LevelChoice(it, it.text, chosen = it == chosen) }

/** Null while a mission is under way, because it ends on the level it began on. A lost mission that he can retry is still under way. */
fun LevelBook.choose(level: Difficulty, inMission: Boolean): LevelBook? = if (inMission) null else copy(chosen = level)
