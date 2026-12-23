package app.sherdil.ai.fight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind

/** What a difficulty changes, from design2/difficulty.json. Its damage stands beside Difficulty in the rules, which apply it once. */
data class DifficultyRow(
    /** Times the seconds before a foe's first shot. */
    val reaction: Double,
    /** Times his skill. */
    val skill: Double,
    /** Times the number of foes. */
    val numbers: Double,
    /** The director eases off when the soldier is in trouble. */
    val eases: Boolean,
)

private val ROWS = mapOf(
    Difficulty.RANGROOT to DifficultyRow(1.4, 0.8, 0.8, eases = true),
    Difficulty.JAWAN to DifficultyRow(1.0, 1.0, 1.0, eases = true),
    Difficulty.COMMANDO to DifficultyRow(0.8, 1.15, 1.15, eases = false),
    Difficulty.SHERDIL to DifficultyRow(0.65, 1.25, 1.25, eases = false),
)

val Difficulty.row get() = ROWS.getValue(this)

/** How quick and how good a foe is at this difficulty. */
data class Tuned(
    /** Seconds before his first shot at someone he has just noticed. */
    val reaction: Double,
    /** His hit chance is the common accuracy rule times this. */
    val skill: Double,
)

fun tuned(kind: FoeKind, difficulty: Difficulty) = difficulty.row.run { Tuned(kind.react * reaction, kind.skill * skill) }
