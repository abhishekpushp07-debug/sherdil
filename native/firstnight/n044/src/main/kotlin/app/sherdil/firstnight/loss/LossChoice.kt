package app.sherdil.firstnight.loss

import app.sherdil.firstnight.Word
import app.sherdil.rules.Difficulty
import app.sherdil.rules.World

/**
 * The buttons of the loss screen, in this order. RETRY is Attempt.retry(). RESTART is a new night with the same mission,
 * rules, seed, options and slot. It is always there, because a retry can begin with too little health to win.
 */
fun World.lossChoices(): List<Word> =
    // On the hardest level a retry goes back to the start as well.
    if (options.difficulty == Difficulty.SHERDIL) listOf(Word.RESTART) else listOf(Word.RETRY, Word.RESTART)
