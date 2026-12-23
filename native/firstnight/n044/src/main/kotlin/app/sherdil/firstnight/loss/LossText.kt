package app.sherdil.firstnight.loss

import app.sherdil.firstnight.Word
import app.sherdil.rules.Cause
import app.sherdil.rules.FoeKind
import kotlin.math.roundToInt

enum class Language { HINGLISH, HINDI, ENGLISH }

/** The words of the loss screen. The advice is one line that names the cause and what to do, or null when only the facts are known. */
data class LossText(val title: String, val facts: List<String>, val advice: String?)

/** One phrase in the order of the languages above. */
private class Words(private vararg val each: String) {
    operator fun get(language: Language) = each[language.ordinal]
}

private operator fun Word.get(language: Language) = when (language) {
    Language.HINGLISH -> hinglish
    Language.HINDI -> hindi
    Language.ENGLISH -> english
}

fun LossReport.text(language: Language): LossText {
    val title = when (loss.primary) {
        is LossCause.SoldierFell -> SOLDIER_FELL
        is LossCause.PostFell -> POST_FELL
    }
    // The hut is the only post there is. Its name comes from here and not from the record, which knows no language.
    val posts = loss.causes.filterIsInstance<LossCause.PostFell>().map { (post) ->
        "${Word.HUT[language]}: ${HEALTH[language]} ${post.hp.roundToInt()} / ${post.maxHp.roundToInt()}"
    }
    return LossText(title[language], listOfNotNull(hitFact(language)) + posts, reason?.advice?.get(language))
}

/** Who, what and how far, as much of it as the player may know. */
private fun LossReport.hitFact(language: Language): String? {
    val harm = cause?.words?.get(language) ?: return null
    val man = shooter ?: return harm.replaceFirstChar(Char::uppercase)
    val metres = man.distance?.let { "${maxOf(1, it.roundToInt())} ${METRES[language]}" }
    return listOfNotNull(man.kind.words[language], harm, metres).joinToString(" · ")
}

private val SOLDIER_FELL = Words("Is baar yahin tak", "इस बार यहीं तक", "Not this time")
private val POST_FELL = Words("Chowki haath se nikal gayi", "चौकी हाथ से निकल गई", "The post is lost")
private val HEALTH = Words("haalat", "हालत", "health")
private val METRES = Words("m", "मी", "m")

private val Cause.words get() = when (this) {
    Cause.BULLET -> Words("goli", "गोली", "bullet")
    Cause.BLAST -> Words("dhamaka", "धमाका", "blast")
    Cause.FALL -> Words("oonchai se girna", "ऊँचाई से गिरना", "long drop")
    Cause.BLADE -> Words("chaaku", "चाकू", "blade")
}

private val Reason.advice get() = when (this) {
    Reason.BLAST -> Words("Dhamaka paas tha: door raho.", "धमाका पास था: दूर रहो।", "Blast too close: keep away.")
    Reason.EXPOSED_SIDE -> Words("Aad ke bahar se goli: hato.", "आड़ के बाहर से गोली: हटो।", "Shot past your cover: move.")
    Reason.RELOADING_IN_THE_OPEN -> Words("Khule mein reload: aad lo.", "खुले में रीलोड: आड़ लो।", "Reload in the open: use cover.")
    Reason.OPEN_GROUND -> Words("Khule mein the: aad pakdo.", "खुले में थे: आड़ पकड़ो।", "In the open: get to cover.")
}

private val FoeKind.words get() = when (this) {
    FoeKind.PEHREDAR -> Words("Pehredar", "पहरेदार", "Sentry")
    FoeKind.BANDOOKCHI -> Words("Bandookchi", "बंदूकची", "Rifleman")
    FoeKind.DHAAVA -> Words("Dhaava", "धावा", "Rusher")
    FoeKind.GOLABAAZ -> Words("Gola-baaz", "गोलाबाज़", "Grenadier")
    FoeKind.MACHINEGUN -> Words("Machine-gun wala", "मशीनगन वाला", "Machine gunner")
    FoeKind.NISHANCHI -> Words("Nishanchi", "निशानची", "Marksman")
    FoeKind.DHAALWALA -> Words("Dhaal wala", "ढाल वाला", "Shield man")
    FoeKind.RADIOWALA -> Words("Radio wala", "रेडियो वाला", "Radio man")
    FoeKind.TOPWALA -> Words("Top wala", "तोप वाला", "Mortar man")
    FoeKind.DRONEWALA -> Words("Drone wala", "ड्रोन वाला", "Drone operator")
    FoeKind.SARDAR -> Words("Mukhiya", "मुखिया", "Leader")
    FoeKind.BHAARI -> Words("Bhaari", "भारी", "Heavy")
}
