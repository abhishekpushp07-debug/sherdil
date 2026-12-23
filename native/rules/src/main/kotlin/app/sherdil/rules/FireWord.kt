package app.sherdil.rules

/** What the fire controls say to the player. The keys are those of the shared string table. */
enum class FireWord(val key: String, val hinglish: String, val hindi: String, val english: String) {
    HOLD("fire.hold", "Goli roko", "गोली रोको", "Hold fire"),
    FREE("fire.free", "Goli chalao", "गोली चलाओ", "Resume fire"),
    SINGLE("fire.single", "Ek-ek goli", "एक-एक गोली", "Single"),
    BURST("fire.burst", "Burst mode", "बर्स्ट", "Burst"),
    AUTO("fire.auto", "Auto mode", "ऑटो", "Auto"),
}
