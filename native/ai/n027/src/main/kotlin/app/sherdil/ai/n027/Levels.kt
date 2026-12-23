package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind

/** What each level multiplies here, and whether the director eases off when the soldier is hurt. From design2/difficulty.json. The rules own its damage, because they apply it. */
internal enum class LevelRow(val reaction: Double, val skill: Double, val numbers: Double, val eases: Boolean) {
    RANGROOT(1.4, 0.8, 0.8, true),
    JAWAN(1.0, 1.0, 1.0, true),
    COMMANDO(0.8, 1.15, 1.15, false),
    SHERDIL(0.65, 1.25, 1.25, false),
}

internal val Difficulty.row get() = LevelRow.entries[ordinal]

/** Seconds before a foe's first shot, and his skill. */
data class Tuned(val react: Double, val skill: Double)

private val TUNED = FoeKind.entries.map { kind ->
    LevelRow.entries.map { level -> Tuned(kind.react * level.reaction, kind.skill * level.skill) }
}

/** The only place where the level changes how a foe fights. */
fun tuned(kind: FoeKind, difficulty: Difficulty): Tuned = TUNED[kind.ordinal][difficulty.ordinal]
