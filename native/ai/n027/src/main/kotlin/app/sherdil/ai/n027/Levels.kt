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

/** Seconds of reaction and skill for each kind. From design2/enemies.json. */
private enum class KindRow(val react: Double, val skill: Double) {
    PEHREDAR(1.2, 0.45),
    BANDOOKCHI(0.9, 0.6),
    DHAAVA(0.7, 0.5),
    GOLABAAZ(0.9, 0.55),
    MACHINEGUN(1.0, 0.55),
    NISHANCHI(1.5, 0.85),
    DHAALWALA(0.9, 0.5),
    RADIOWALA(1.0, 0.45),
    TOPWALA(1.2, 0.4),
    DRONEWALA(1.2, 0.4),
    SARDAR(0.7, 0.7),
    BHAARI(1.0, 0.5),
}

/** Seconds before a foe's first shot, and his skill. */
data class Tuned(val react: Double, val skill: Double)

private val TUNED = KindRow.entries.map { kind ->
    LevelRow.entries.map { level -> Tuned(kind.react * level.reaction, kind.skill * level.skill) }
}

/** The only place where the level changes how a foe fights. */
fun tuned(kind: FoeKind, difficulty: Difficulty): Tuned = TUNED[kind.ordinal][difficulty.ordinal]
