package app.sherdil.firstnight

import app.sherdil.ai.n026.Deed
import app.sherdil.ai.n026.Grade
import app.sherdil.rules.Status
import app.sherdil.rules.Weapon

/** What the result screen shows. Everything but the goals covers the whole sitting, with the parts he had to play again. */
data class NightResult(
    val status: Status,
    val grade: Grade,
    val ticks: Int,
    /** No weapon means a device or a grenade. */
    val kills: Map<Weapon?, Int>,
    val shots: Int,
    val hits: Int,
    val silentKills: Int,
    val damageTaken: Double,
    /** What he had left when the night ended, 0 when he fell. */
    val health: Double,
    val retries: Int,
    val deeds: List<Deed>,
    val goals: Goals,
) {
    val accuracy get() = if (shots == 0) 0.0 else hits.toDouble() / shots
}
