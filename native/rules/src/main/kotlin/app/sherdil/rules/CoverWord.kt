package app.sherdil.rules

/** What the buttons for cover, rolling and climbing say. A key that begins with ctl is a label and must fit on its button. */
enum class CoverWord(val key: String, val hinglish: String, val hindi: String, val english: String) {
    AAD("ctl.aad", "Aad", "आड़", "Cover"),
    PEEK("ctl.peek", "Jhaanko", "झाँको", "Peek"),
    BLIND("ctl.blind", "Bina dekhe", "बिना देखे", "Blind"),
    ROLL("ctl.roll", "Lot", "लोट", "Roll"),
    CLIMB("ctl.climb", "Chadho", "चढ़ो", "Climb"),

    /** The full name of the shot, where there is room for it. */
    BLIND_FIRE("cover.blind", "Andhadhundh goli", "अंधाधुंध गोली", "Blind fire"),
    BROKEN("cover.broken", "Aad toot gayi", "आड़ टूट गई", "Your cover broke"),
}
