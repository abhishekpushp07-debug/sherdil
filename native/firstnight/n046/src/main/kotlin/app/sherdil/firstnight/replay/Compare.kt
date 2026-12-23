package app.sherdil.firstnight.replay

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.Mission
import app.sherdil.firstnight.NightEvent
import app.sherdil.rules.InputLog
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.script

/** The world after the last tick of a step. */
data class StepEnd(val step: String, val tick: Long, val fingerprint: String)

/** The step that ended on the tick just played, or null. A host also asks here when to mark its log. */
fun World.stepEnd(): StepEnd? =
    events.filterIsInstance<NightEvent.StepDone>().singleOrNull()?.let { StepEnd(it.step, tick, fingerprint()) }

/** Where every step of this log ends, in the order he played them. */
fun Mission.stepEnds(log: InputLog, rules: Rules): List<StepEnd> = buildList {
    val night = Rerun(this@stepEnds, log, rules)
    while (night.playing) {
        night.step()
        night.world.stepEnd()?.let { add(it) }
    }
}

/** Where one person stands in two runs, the soldier before all others. Null is somebody who is not there. */
data class Moved(val tick: Long, val who: Long, val here: Vec2?, val there: Vec2?)

/** The first tick after which two runs are not the same, and the first place that differs then or later. */
data class Divergence(val tick: Long, val moved: Moved?)

/** Plays both logs side by side and says where they part, or null when they never do. */
fun Mission.divergence(here: InputLog, there: InputLog, rules: Rules): Divergence? {
    val nights = listOf(here, there).map { Rerun(this, it, rules) }
    var parted: Long? = if (nights[0].print == nights[1].print) null else 0
    var ticks = 0L
    while (true) {
        if (parted != null) nights[0].world.moved(nights[1].world, ticks)?.let { return Divergence(parted, it) }
        if (nights.none { it.playing }) return parted?.let { Divergence(it, null) }
        nights.forEach { it.step() }
        ticks++
        // Once they have parted only places are of interest, and a fingerprint costs much more than those.
        if (parted == null && nights[0].print != nights[1].print) parted = ticks
    }
}

private fun World.moved(other: World, tick: Long): Moved? {
    fun World.places() = mapOf(soldier.id to soldier.pos) + foes.associate { it.id to it.pos } + civilians.associate { it.id to it.pos }
    val here = places()
    val there = other.places()
    return (here.keys + there.keys).firstOrNull { here[it] != there[it] }?.let { Moved(tick, it, here[it], there[it]) }
}

/** A log that is played again one tick at a time. */
private class Rerun(mission: Mission, private val log: InputLog, rules: Rules) {
    private val attempt = Attempt(mission, rules, log.seed, log.options)
    private val pilot = script(*log.entries.toTypedArray())
    val world get() = attempt.world
    val print get() = world.fingerprint()
    val playing get() = world.status == Status.PLAYING && world.tick < log.end

    fun step() { if (playing) attempt.step(pilot(world)) }
}
