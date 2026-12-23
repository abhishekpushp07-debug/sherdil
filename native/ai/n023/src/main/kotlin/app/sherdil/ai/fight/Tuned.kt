package app.sherdil.ai.fight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind

/** How quick and how good a foe is at this difficulty. The damage factor is applied once, by the rules. */
data class Tuned(
    /** Seconds before his first shot at someone he has just noticed. */
    val reaction: Double,
    /** His hit chance is the common accuracy rule times this. */
    val skill: Double,
)

/** From design2/difficulty.json. */
private val Difficulty.reaction get() = when (this) {
    Difficulty.RANGROOT -> 1.4
    Difficulty.JAWAN -> 1.0
    Difficulty.COMMANDO -> 0.8
    Difficulty.SHERDIL -> 0.65
}

private val Difficulty.skill get() = when (this) {
    Difficulty.RANGROOT -> 0.8
    Difficulty.JAWAN -> 1.0
    Difficulty.COMMANDO -> 1.15
    Difficulty.SHERDIL -> 1.25
}

fun tuned(kind: FoeKind, difficulty: Difficulty) = Tuned(kind.react * difficulty.reaction, kind.skill * difficulty.skill)
