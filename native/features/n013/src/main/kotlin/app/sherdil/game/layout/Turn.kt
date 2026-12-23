package app.sherdil.game.layout

/** Translation and line breaks are prepared once, in the game's authored language order. */
enum class TurnLanguage(val lines: List<String>) {
    HINGLISH(listOf("phone teda karo")),
    HINDI(listOf("फ़ोन टेढ़ा करो")),
    ENGLISH(listOf("Turn your phone", "sideways"));

    val label = lines.joinToString(" ")
}

fun needsTurn(screen: String, layout: LayoutClass): Boolean =
    layout == LayoutClass.UPRIGHT && when (screen) {
        "play", "paused", "revive" -> true
        else -> false
    }
