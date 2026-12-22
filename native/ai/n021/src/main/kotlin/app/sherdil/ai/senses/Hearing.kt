package app.sherdil.ai.senses

import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Size
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import kotlin.math.floor
import kotlin.math.min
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
    val clear = lineOfSight(world, best.at, Hearing.NOISE_HEIGHT, foe.pos, Hearing.EAR_HEIGHT)
    val heard = if (clear) Heard(best.at, world.tick, best.radius, blur = 0.0)
    else Heard(squareOf(best.at, world.size), world.tick, best.radius, HALF_DIAGONAL)
    sense.heard = heard
    raise(world, foe, if (best.radius >= Hearing.ALARM_METRES) Notice.ALERT else Notice.SUSPICIOUS, heard.at)
}

/** From the middle of a square to its corners. */
private val HALF_DIAGONAL = Hearing.SQUARE / 2 * sqrt(2.0)

/** The middle of the square that holds this place. The squares never move, so the middle says no more than which one it is. */
private fun squareOf(at: Vec2, size: Size): Vec2 {
    fun middle(metres: Double, edge: Double) = min(edge, (floor(metres / Hearing.SQUARE) + 0.5) * Hearing.SQUARE)
    return Vec2(middle(at.x, size.w), middle(at.y, size.h))
}

/** The distance without a new point, because it is asked for every foe and every noise. */
private fun metres(a: Vec2, b: Vec2): Double {
    val x = b.x - a.x
    val y = b.y - a.y
    return sqrt(x * x + y * y)
}
