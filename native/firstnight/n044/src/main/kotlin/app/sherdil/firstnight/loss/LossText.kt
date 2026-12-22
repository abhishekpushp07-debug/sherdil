package app.sherdil.firstnight.loss

import kotlin.math.roundToInt

enum class Language { HINGLISH, HINDI, ENGLISH }

/** The words of the loss screen. The advice is one line, or null when only the facts are known. */
data class LossText(val title: String, val facts: List<String>, val advice: String?)

/** One phrase in the order of the languages above. */
private class Words(private vararg val each: String) {
    operator fun get(language: Language) = each[language.ordinal]
}

fun LossReport.text(language: Language): LossText {
    val title = when (loss.primary) {
        is LossCause.SoldierFell -> SOLDIER_FELL
        is LossCause.PostFell -> POST_FELL
    }
    val facts = loss.causes.filterIsInstance<LossCause.PostFell>().map { (post) ->
        "${post.name}: ${post.hp.roundToInt()} / ${post.maxHp.roundToInt()}"
    }
    return LossText(title[language], facts, advice = null)
}

private val SOLDIER_FELL = Words("Is baar yahin tak", "इस बार यहीं तक", "This far, this time")
private val POST_FELL = Words("Chowki haath se gayi", "चौकी हाथ से गई", "The post is lost")
