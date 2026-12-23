package app.sherdil.ai.n026

import app.sherdil.rules.World

/** What this phase says to the player. The keys are those of the shared string table. */
enum class Word(val key: String, val hinglish: String, val hindi: String, val english: String) {
    TIE_PROMPT("tie.prompt", "Haath baandho", "इसके हाथ बाँधो", "Tie his hands"),
    IZZAT_LOST("izzat.lost", "Izzat ghati", "इज़्ज़त घटी", "Honour fell"),
    IZZAT_GAIN("izzat.gain", "Izzat badhi", "इज़्ज़त बढ़ी", "Honour rose"),
}

/** The button to show now, and how much of the tying is done, from 0 to 1. */
data class TiePrompt(val word: Word, val progress: Double)

/** Null while there is nobody he can tie. */
fun tiePrompt(world: World): TiePrompt? {
    val man = inReach(world) ?: return null
    val ticks = Morale.peek(world)?.tying?.takeIf { it.who == man.id && world.lastControls.tie }?.ticks ?: 0
    return TiePrompt(Word.TIE_PROMPT, ticks.toDouble() / TIE_TICKS)
}

/** Only a number that really moved is worth a word. */
fun izzatWord(before: Int, after: Int) = when {
    after < before -> Word.IZZAT_LOST
    after > before -> Word.IZZAT_GAIN
    else -> null
}
