package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Mission
import app.sherdil.firstnight.NightEvent
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Played
import app.sherdil.save.RunLog
import app.sherdil.save.RunLogs

/** The world after the last tick of a step. */
data class StepEnd(val step: String, val tick: Long, val fingerprint: String)

/** The step that ended on the tick just played, or null. A host also asks here when to mark its log. */
fun World.stepEnd(): StepEnd? =
    events.filterIsInstance<NightEvent.StepDone>().singleOrNull()?.let { StepEnd(it.step, tick, fingerprint()) }

/** Where every step of this log ends, in the order he played them. Fails when the log cannot be played. */
fun Mission.stepEnds(logs: RunLogs, log: RunLog, rules: Rules = FirstNight.rules): List<StepEnd> = buildList {
    watch(logs, log, rules) { world -> world.stepEnd()?.let { add(it) } }
}

/** Where one person stands in two runs, the soldier before all others. Null is somebody who is not there. */
data class Moved(val tick: Long, val who: Long, val here: Vec2?, val there: Vec2?)

/** The first tick after which two runs are not the same, and the first place that differs then or later. */
data class Divergence(val tick: Long, val moved: Moved?)

/** The world after a tick: its fingerprint and where everyone stands, the soldier first. */
private class Frame(val fingerprint: String, val places: Map<Long, Vec2>)

/** Says where two runs part that began at the same tick, or null when they never do. Fails when one of them cannot be played. */
fun Mission.divergence(logs: RunLogs, here: RunLog, there: RunLog, rules: Rules = FirstNight.rules): Divergence? {
    val start = here.start.tick
    require(start == there.start.tick) { "One log begins at tick $start and the other at ${there.start.tick}" }
    val (one, two) = listOf(here, there).map { frames(logs, it, rules) }
    val ticks = 1..maxOf(one.size, two.size)

    // A run that has ended stays as it was.
    fun List<Frame>.after(tick: Int) = getOrNull(tick - 1) ?: lastOrNull()
    val parted = if (here.start.fingerprint != there.start.fingerprint) 0
    else ticks.find { one.getOrNull(it - 1)?.fingerprint != two.getOrNull(it - 1)?.fingerprint } ?: return null
    val moved = ticks.asSequence().filter { it >= parted }.firstNotNullOfOrNull { tick ->
        val a = one.after(tick)?.places.orEmpty()
        val b = two.after(tick)?.places.orEmpty()
        (a.keys + b.keys).find { a[it] != b[it] }?.let { Moved(start + tick, it, a[it], b[it]) }
    }
    return Divergence(start + parted, moved)
}

private fun Mission.frames(logs: RunLogs, log: RunLog, rules: Rules): List<Frame> = buildList {
    watch(logs, log, rules) { world ->
        val men = (listOf(world.soldier) + world.foes).associate { it.id to it.pos }
        add(Frame(world.fingerprint(), men + world.civilians.associate { it.id to it.pos }))
    }
}

private fun Mission.watch(logs: RunLogs, log: RunLog, rules: Rules, seen: (World) -> Unit) {
    val played = play(logs, log, rules = rules, afterTick = seen)
    check(played is Played.Done) { "The log cannot be played: $played" }
}
