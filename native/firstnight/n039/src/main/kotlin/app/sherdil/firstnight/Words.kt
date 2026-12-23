package app.sherdil.firstnight

import app.sherdil.firstnight.loss.LossCause
import app.sherdil.firstnight.loss.LossReport
import app.sherdil.firstnight.loss.Reason
import app.sherdil.rules.Cause

/** What this night says to the player. The keys are those of the shared string table, and a step's key is its id. */
enum class Word(val key: String, val hinglish: String, val hindi: String, val english: String) {
    REACH("chowki7_reach", "Armoury jao. Jacket, patti aur goliyan lo.", "शस्त्रागार जाओ। जैकेट, पट्टी और गोलियाँ लो।", "Go to the armoury. Take a jacket, bandages and rounds."),
    PLANT("chowki7_plant", "60 second hain. Do claymore nishaan par lagao.", "60 सेकंड हैं। दो क्लेमोर निशान पर लगाओ।", "You have 60 seconds. Place two claymores on their marks."),
    DEFEND("chowki7_defend", "Signal jhopdi bachao.", "सिग्नल झोपड़ी बचाओ।", "Hold the signal hut."),
    COLLECT("chowki7_collect", "Gire hue scout ka radio uthao.", "गिरे हुए स्काउट का रेडियो उठाओ।", "Take the radio from the fallen scout."),
    MARK("chowki7_mark", "Chhat par signal ki aag jalao.", "छत पर सिग्नल की आग जलाओ।", "Light the signal fire on the roof."),
    USE("night.use", "Uthao", "उठाओ", "Use"),
    HUT("night.hut", "Signal jhopdi", "सिग्नल झोपड़ी", "Signal hut"),

    BLAST("death.blast", "Dhamake ke bahut paas the.", "धमाके के बहुत पास थे।", "You were too close to the blast."),
    EXPOSED_SIDE("death.exposed_side", "Dushman ne khule bazu se maara.", "दुश्मन ने खुले बाज़ू से मारा।", "They hit your open side."),
    RELOADING("death.reloading", "Khule mein reload kar rahe the.", "खुले में रीलोड कर रहे थे।", "You were reloading in the open."),
    OPEN_GROUND("death.open_ground", "Khule maidan mein 3 second se zyada rahe.", "खुले मैदान में 3 सेकंड से ज़्यादा रहे।", "You stayed in the open for more than 3 seconds."),
    OUT_SHOT("death.out_shot", "Is baar unka nishana behtar tha.", "इस बार उनका निशाना बेहतर था।", "This time they shot better."),
    HUT_BURNT("death.hut_burnt", "Signal jhopdi jal gayi.", "सिग्नल झोपड़ी जल गई।", "The signal hut burned down."),
    RETRY("death.retry", "Phir koshish", "फिर कोशिश", "Try again"),
    RESTART("death.restart", "Shuru se", "शुरू से", "Start over"),
    LEAVE("death.leave", "Bahar", "बाहर", "Leave"),

    WON("result.won", "Chowki bach gayi", "चौकी बच गई", "The post held"),
    GRADE("result.grade", "Grade", "ग्रेड", "Grade"),
    TIME("result.time", "Samay", "समय", "Time"),
    KILLS("result.kills", "Dher", "ढेर", "Kills"),
    ACCURACY("result.accuracy", "Nishana", "निशाना", "Accuracy"),
    SILENT("result.silent", "Chupchap dher", "चुपचाप ढेर", "Silent kills"),
    DAMAGE("result.damage", "Chot", "चोट", "Damage taken"),
    RETRIES("result.retries", "Phir koshish ki", "फिर कोशिश की", "Retries"),
    HEALTH_KEPT("result.health_kept", "Jaan 40 se neeche nahi gayi", "जान 40 से नीचे नहीं गई", "Health never below 40"),
    CACHE_FOUND("result.cache_found", "Tanki ke neeche chhupi peti mili", "टंकी के नीचे छुपी पेटी मिली", "Found the crate under the tank"),
    COVER_KILLS("result.cover_kills", "Aad se 5 dher", "आड़ से 5 ढेर", "5 kills from cover"),
    HOME("result.home", "Ghar", "घर", "Home"),
}

/** Null for a step of a later operation. */
val Step.word get() = Word.entries.find { it.key == id }

/** Why the night was lost, as far as the screen may say. Null when only the facts are known. */
val LossReport.word: Word? get() = when (reason) {
    Reason.BLAST -> Word.BLAST
    Reason.EXPOSED_SIDE -> Word.EXPOSED_SIDE
    Reason.RELOADING_IN_THE_OPEN -> Word.RELOADING
    Reason.OPEN_GROUND -> Word.OPEN_GROUND
    null -> when {
        loss.primary is LossCause.PostFell -> Word.HUT_BURNT
        cause == Cause.BULLET -> Word.OUT_SHOT
        else -> null
    }
}
