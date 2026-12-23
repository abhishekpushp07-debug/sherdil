package app.sherdil.firstnight

import app.sherdil.firstnight.loss.LossCause
import app.sherdil.firstnight.loss.LossReport
import app.sherdil.rules.Cause

/** What this night says to the player. The keys are those of the shared string table, and a step's key is its id. */
enum class Word(val key: String, val hinglish: String, val hindi: String, val english: String) {
    REACH("chowki7_reach", "Armoury jao. Jacket, patti aur goliyan lo.", "शस्त्रागार जाओ। जैकेट, पट्टी और गोलियाँ लो।", "Go to the armoury. Take a jacket, bandages and rounds."),
    PLANT("chowki7_plant", "60 second hain. Do claymore nishaan par lagao.", "60 सेकंड हैं। दो क्लेमोर निशान पर लगाओ।", "You have 60 seconds. Place two claymores on their marks."),
    DEFEND("chowki7_defend", "Khandak se jhopdi bachao.", "खंदक से झोपड़ी बचाओ।", "Hold the hut from the trench."),
    COLLECT("chowki7_collect", "Scout ka radio uthao.", "स्काउट का रेडियो उठाओ।", "Take the scout's radio."),
    MARK("chowki7_mark", "Chhat par signal ki aag jalao.", "छत पर सिग्नल की आग जलाओ।", "Light the signal fire on the roof."),
    USE("night.use", "Uthao", "उठाओ", "Use"),
    PLACE("night.place", "Lagao", "लगाओ", "Place"),
    HUT("night.hut", "Signal jhopdi", "सिग्नल झोपड़ी", "Signal hut"),
    TRENCH("night.trench", "Khandak mein jao, jhuk ke lado.", "खंदक में जाओ, झुककर लड़ो।", "Go to the trench and fight from low cover."),
    HUT_THREAT("night.hut_threat", "Woh jhopdi jalane aa rahe hain!", "वे झोपड़ी जलाने आ रहे हैं!", "They are coming to burn the hut!"),
    HUT_BURNS("night.hut_burns", "Jhopdi jal rahi hai!", "झोपड़ी जल रही है!", "The hut is burning!"),
    OPEN_SPOT("night.open_spot", "Khaali nishaan par claymore lagao.", "खाली निशान पर क्लेमोर लगाओ।", "Place a claymore on an empty mark."),
    NO_DEVICE("night.no_device", "Claymore uthao, phir nishaan par lagao.", "क्लेमोर उठाओ, फिर निशान पर लगाओ।", "Pick up a claymore, then place it on an empty mark."),
    CLOCK_WAITS("night.clock_waits", "Nishaan bharo, chowki bachao.", "निशान भरो, चौकी बचाओ।", "Fill the mark, save the post."),
    /** Beside the heal button, the first time a bandage would help him. */
    HEAL("night.heal", "Patti baandho. Aad mein raho.", "पट्टी बाँधो। आड़ में रहो।", "Bandage yourself. Stay behind cover."),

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
    RETRIES("result.retries", "Dobara koshish", "दोबारा कोशिश", "Retries"),
    HEALTH_KEPT("result.health_kept", "Jaan 40 se neeche nahi gayi", "जान 40 से नीचे नहीं गई", "Health never below 40"),
    CACHE_FOUND("result.cache_found", "Tanki ke neeche chhupi peti mili", "टंकी के नीचे छिपी पेटी मिली", "Found the crate under the tank"),
    COVER_KILLS("result.cover_kills", "Aad se 5 dher", "आड़ से 5 ढेर", "5 kills from cover"),
    HOME("result.home", "Chowki", "चौकी", "Home"),
}

/** Null for a step of a later operation. */
val Step.word get() = Word.entries.find { it.key == id }

/** What went wrong when N044 knows of nothing he could do differently. Its advice stands for every other loss. */
val LossReport.word get() = when {
    reason != null -> null
    loss.primary is LossCause.PostFell -> Word.HUT_BURNT
    cause == Cause.BULLET -> Word.OUT_SHOT
    else -> null
}
