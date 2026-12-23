package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty

/** How each level scales the number of men, and whether the director eases off when the soldier is hurt. From design2/difficulty.json. */
internal enum class LevelRow(val numbers: Double, val eases: Boolean) {
    RANGROOT(0.8, true),
    JAWAN(1.0, true),
    COMMANDO(1.15, false),
    SHERDIL(1.25, false),
}

internal val Difficulty.row get() = LevelRow.entries[ordinal]
