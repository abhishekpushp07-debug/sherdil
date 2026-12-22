package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind

/** What each level multiplies. From design2/difficulty.json. */
internal enum class LevelRow(val enemyDamage: Double, val reaction: Double, val skill: Double, val numbers: Double) {
    RANGROOT(0.35, 1.4, 0.8, 0.8),
    JAWAN(0.5, 1.0, 1.0, 1.0),
    COMMANDO(0.7, 0.8, 1.15, 1.15),
    SHERDIL(0.9, 0.65, 1.25, 1.25),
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

/** Seconds before a foe's first shot, his skill, and the share of a weapon's damage that reaches the soldier. */
data class Tuned(val react: Double, val skill: Double, val damage: Double)

private val TUNED = KindRow.entries.map { kind ->
    LevelRow.entries.map { level -> Tuned(kind.react * level.reaction, kind.skill * level.skill, level.enemyDamage) }
}

/** The only place where the level changes a foe. */
fun tuned(kind: FoeKind, difficulty: Difficulty): Tuned = TUNED[kind.ordinal][difficulty.ordinal]
