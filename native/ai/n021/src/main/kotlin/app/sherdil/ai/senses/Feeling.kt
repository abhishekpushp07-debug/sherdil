package app.sherdil.ai.senses

import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Size
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distanceToLine
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.round

/** The way of one round, or of the harm that struck one man. */
private class Harm(val from: Vec2, val to: Vec2, val target: Long, val passes: Boolean) {
    fun touches(foe: Foe) = foe.id == target && !passes || passes && distanceToLine(foe.pos, from, to) <= Feeling.NEAR
}

/**
 * Whoever is hit, or has a round pass close to him, knows from which side it came, even when he cannot hear the gun. He does
 * not know how far away the shooter is. This runs after he listened, because a gun he hears tells him more.
 */
internal fun feel(world: World) {
    if (world.status != Status.PLAYING) return
    val harms = world.events.flatMap { harms(world, it) }
    if (harms.isEmpty()) return
    for (foe in world.foes) {
        if (!foe.hostile) continue
        val harm = harms.find { it.touches(foe) } ?: continue
        feel(world, foe, harm.from)
    }
}

private fun feel(world: World, foe: Foe, from: Vec2) {
    val sense = Senses.of(world)[foe]
    val heard = sense.heard
    if (heard != null && heard.tick == world.tick && heard.radius >= Hearing.ALARM_METRES) return
    val seen = sense.lastSeen
    if (sense.seesNow && seen != null) return raise(world, foe, Notice.ALERT, seen)
    val at = place(foe.pos, from, world.size)
    sense.heard = Heard(at, world.tick, radius = 0.0, Feeling.BLUR)
    raise(world, foe, Notice.ALERT, at)
}

/** Nobody is alarmed by the rounds of his own side, and a fall comes from nobody. */
private fun harms(world: World, event: Event): List<Harm> = when (event) {
    is Event.Hit -> if (event.who == null || world.foe(event.who!!) != null) emptyList() else buildList {
        add(Harm(event.from, event.at, event.target, passes = false))
        if (event.cause == Cause.BULLET) add(Harm(event.from, event.at, event.target, passes = true))
    }
    is Event.Miss -> listOfNotNull(
        world.events.filterIsInstance<Event.Shot>().find { it.who == event.who && it.target == event.target }
            ?.takeIf { world.foe(event.who) == null }?.let { Harm(it.from, event.at, event.target, passes = true) },
    )
    else -> emptyList()
}

/** A place on that side, always equally far away, so that it says nothing about the distance. It never leaves the map. */
private fun place(foe: Vec2, from: Vec2, size: Size): Vec2 {
    val heading = round(headingOf(from - foe) / Feeling.STEP) * Feeling.STEP
    val way = forward(heading)
    return (Feeling.METRES downTo 1).map { foe + way * it.toDouble() }.find { it in size } ?: foe
}
