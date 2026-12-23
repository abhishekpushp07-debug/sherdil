package app.sherdil.ai.senses.tools

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import kotlin.math.PI
import kotlin.math.abs

/** Copied by hand from docs/v2/SENSES.md, so the arena does not compare the game with its own table. */
private val STANDING_BY_DAY = mapOf(10.0 to 0.4, 20.0 to 0.8, 30.0 to 1.2, 45.0 to 3.0)
private val SLOWER = mapOf(Stance.STAND to 1.0, Stance.CROUCH to 2.0, Stance.PRONE to 4.0)
private val NEARER = mapOf(Stance.STAND to 1.0, Stance.CROUCH to 0.75, Stance.PRONE to 0.5)
private val DARKER = mapOf(Weather.CLEAR to 1.0, Weather.NIGHT to 0.5)
private const val RANGE = 45.0

private const val TOLERANCE = 0.07

/** The longest time on the page is 12 s, so a foe who needs more than this never notices him. */
private const val NEVER_TICKS = 20 * TICKS_PER_SECOND

/** Times how long a foe needs to notice a man who stands still, at each distance, stance and light. */
fun Report.senses() {
    println("%6s %-7s %-6s %9s  %s".format("metres", "stance", "light", "design s", "game s, for three neighbours"))
    var worst = 0.0
    for ((light, share) in DARKER) for (stance in Stance.entries) for ((metres, seconds) in STANDING_BY_DAY) {
        val inRange = metres <= RANGE * share * NEARER.getValue(stance)
        val design = if (inRange) seconds * SLOWER.getValue(stance) else null
        // Foes take turns to look, so three neighbours show the best and the worst luck.
        val measured = (3L..5L).map { id -> timeToNotice(id, metres, stance, light) }
        println("%6.1f %-7s %-6s %9s  %s".format(metres, stance, light, show(design), measured.joinToString(" ", transform = ::show)))
        for (time in measured) {
            val off = when {
                time == null && design == null -> 0.0
                time == null || design == null -> Double.POSITIVE_INFINITY
                else -> abs(time - design)
            }
            require(off <= TOLERANCE) { "At $metres m, $stance, $light: ${show(time)} s instead of ${show(design)}" }
            worst = maxOf(worst, off)
        }
        checked++
    }
    println("Worst difference: %.3f s, limit %.2f s".format(worst, TOLERANCE))
}

private fun show(seconds: Double?) = seconds?.let { "%.2f".format(it) } ?: "never"

private fun timeToNotice(id: Long, metres: Double, stance: Stance, light: Weather): Double? {
    val at = Vec2(100.0, 150.0)
    val foe = Foe(id, FoeKind.BANDOOKCHI, at.copy(y = at.y - metres), FoeKind.BANDOOKCHI.hp, Routine.Stand).also { it.heading = PI }
    val world = field(at, listOf(foe), weather = light)
    world.soldier.stance = stance
    while (world.tick < NEVER_TICKS) {
        GAME.step(world, Input())
        if (Senses.of(world)[foe].aware >= 100.0) return world.tick * DT
    }
    return null
}
