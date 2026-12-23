package app.sherdil.ai.senses.tools

import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Routine
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import kotlin.math.PI

private const val WARY_METRES = 40.0

/** Crouches while a foe is near and nobody has fully noticed him, and stands up otherwise. It never asks what foes saw or heard. */
fun sneaky(pilot: Pilot): Pilot = { world ->
    val senses = Senses.of(world)
    val foes = world.foes.filter { it.hostile }
    val hide = foes.any { distance(it.pos, world.soldier.pos) <= WARY_METRES } && foes.none { senses[it].aware >= Notice.SEEN.aware }
    val input = pilot(world)
    if (hide) input.copy(stance = Stance.CROUCH, sprint = false) else input.copy(stance = Stance.STAND)
}

private const val PASSING_METRES = 25.0
private const val WALK_FROM = 60.0
private const val WALK_TO = 140.0
private const val LONGEST_TICKS = 90 * TICKS_PER_SECOND

/** The same walk past one sentry, upright and then low. */
fun Report.sneak() {
    val walk: Pilot = { Input(mx = 0.4) }
    val upright = passSentry("upright", walk)
    val low = passSentry("sneaky", sneaky(walk))
    if (upright == null) return require(false) { "The sentry never noticed a man who walked past upright" }
    if (low == null) return
    require(low.seconds >= upright.seconds * 1.5) { "Keeping low won no time" }
    // He also walks more slowly when he is low, so the time alone would not prove that he is harder to notice.
    require(low.metres > upright.metres) { "Keeping low did not bring him any farther" }
}

private class Suspicion(val seconds: Double, val metres: Double)

/** How long and how far he walked until the sentry became suspicious, or null if that never happened. */
private fun Report.passSentry(name: String, pilot: Pilot): Suspicion? {
    val sentry = Foe(3, FoeKind.PEHREDAR, Vec2(100.0, 100.0), FoeKind.PEHREDAR.hp, Routine.Stand).also { it.heading = PI }
    val world = field(Vec2(WALK_FROM, 100.0 + PASSING_METRES), listOf(sentry))
    val sense = Senses.of(world)[sentry]
    var peak = 0.0
    var suspicious: Suspicion? = null
    while (world.soldier.pos.x < WALK_TO && world.tick < LONGEST_TICKS) {
        GAME.step(world, pilot(world))
        peak = maxOf(peak, sense.aware)
        if (suspicious == null && sense.aware >= Notice.SUSPICIOUS.aware) {
            suspicious = Suspicion(world.tick * DT, world.soldier.pos.x - WALK_FROM)
        }
    }
    println("%-8s peak awareness %3.0f, suspicious %s".format(name, peak, suspicious?.let { "after %.2f s and %.1f m".format(it.seconds, it.metres) } ?: "never"))
    require(world.soldier.pos.x >= WALK_TO) { "$name: he never got past the sentry" }
    checked++
    return suspicious
}
