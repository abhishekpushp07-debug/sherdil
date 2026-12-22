package app.sherdil.ai.senses

import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import kotlin.math.sqrt

/** Something that can be heard. It carries the place of the noise, never the place of the man who made it. */
private class Cue(val at: Vec2, val radius: Double)

/** Every foe listens to what happened during this tick. */
internal fun hear(world: World) {
    if (world.status != Status.PLAYING) return
    val cues = world.events.mapNotNull { cue(world, it) }
    if (cues.isEmpty()) return
    val senses = Senses.of(world)
    for (foe in world.foes) if (foe.hostile) listen(world, foe, senses[foe], cues)
}

/** Foes know their own side by its sound, so they never follow it. */
private fun cue(world: World, event: Event) = when (event) {
    is Event.Step -> Cue(event.at, event.radius).takeIf { world.foe(event.who) == null }
    is Event.Noise -> Cue(event.at, event.radius).takeIf { world.foe(event.who) == null }
    else -> null
}

private fun listen(world: World, foe: Foe, sense: Sense, cues: List<Cue>) {
    val reach = if (sense.asleep) Hearing.ASLEEP else 1.0
    var best: Cue? = null
    for (index in cues.indices) {
        val cue = cues[index]
        if (metres(foe.pos, cue.at) <= cue.radius * reach && (best == null || cue.radius > best.radius)) best = cue
    }
    if (best == null) return
    sense.heard = Heard(best.at, world.tick, best.radius, blur = 0.0)
    raise(world, foe, if (best.radius >= Hearing.ALARM_METRES) Notice.ALERT else Notice.SUSPICIOUS, best.at)
}

/** The distance without a new point, because it is asked for every foe and every noise. */
private fun metres(a: Vec2, b: Vec2): Double {
    val x = b.x - a.x
    val y = b.y - a.y
    return sqrt(x * x + y * y)
}
