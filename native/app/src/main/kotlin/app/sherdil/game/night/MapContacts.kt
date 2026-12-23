package app.sherdil.game.night

import app.sherdil.ai.senses.Hearing
import app.sherdil.rules.Event
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import kotlin.math.floor

/** Heading in radians, full width in degrees, and range in metres. */
internal data class MapCone(val heading: Double, val width: Double, val range: Double)

/** The map remembers observations, independent of whether the map was open when they happened. */
internal class MapContacts {
    internal class Seen(val id: Long, var at: Vec2, var tick: Long, var cone: MapCone? = null)
    internal class Heard(val at: Vec2, val tick: Long)

    private var previous: World? = null
    private var completed = -1L
    private val sightings = ArrayList<Seen>()
    private val sounds = ArrayDeque<Heard>()
    private val heardThisTick = mutableSetOf<Vec2>()

    inline fun forEachFoe(draw: (id: Long, at: Vec2, ageTicks: Long, cone: MapCone?) -> Unit) {
        for (i in sightings.indices) {
            val seen = sightings[i]
            val age = completed - seen.tick
            draw(seen.id, seen.at, age, if (age == 0L) seen.cone else null)
        }
    }

    inline fun forEachRipple(draw: (at: Vec2, progress: Float) -> Unit) {
        for (i in sounds.indices) {
            val sound = sounds[i]
            draw(sound.at, (completed - sound.tick).toFloat() / RIPPLE_TICKS)
        }
    }

    fun clear() {
        previous = null
        completed = -1L
        sightings.clear()
        sounds.clear()
        heardThisTick.clear()
    }

    /** Observe each completed tick before the next tick can recycle its events. */
    fun observe(world: World) {
        if (world !== previous || world.tick < completed) clear()
        if (world.tick == completed) return
        previous = world
        completed = world.tick
        if (completed == 0L) return

        val player = world.soldier
        for (id in world.visible) {
            val foe = world.foe(id) ?: continue
            // Movement or a new obstruction can invalidate the earlier sight pass.
            if (!canSee(world, player, foe)) continue
            val index = sighting(id)
            if (foe.hostile) {
                val seen = if (index >= 0) sightings[index] else Seen(id, foe.pos, completed).also { sightings.add(it) }
                seen.at = foe.pos
                seen.tick = completed
                seen.cone = if (id != player.aim.tapped) null else
                    seen.cone?.takeIf { it.heading == foe.heading } ?: MapCone(foe.heading, foe.kind.cone, foe.kind.sight)
            } else if (index >= 0) sightings.removeAt(index)
        }
        for (i in sightings.lastIndex downTo 0) {
            if (completed - sightings[i].tick >= SIGHT_TICKS) sightings.removeAt(i)
        }

        while (sounds.firstOrNull()?.let { completed - it.tick >= RIPPLE_TICKS } == true) sounds.removeFirst()
        heardThisTick.clear()
        for (event in world.events) when (event) {
            is Event.Step -> hear(world, event.who, event.at, event.raised, event.radius)
            is Event.Noise -> hear(world, event.who, event.at, event.raised, event.radius)
            is Event.Kill -> {
                val index = sighting(event.target)
                val foe = world.foe(event.target)
                // Damage removes a fallen foe from visible before the tick ends.
                if (index >= 0 && foe != null && canSee(world, player, foe)) sightings.removeAt(index)
            }
            else -> Unit
        }
    }

    private fun sighting(id: Long): Int {
        for (i in sightings.indices) if (sightings[i].id == id) return i
        return -1
    }

    private fun hear(world: World, who: Long, at: Vec2, raised: Double, radius: Double) {
        val player = world.soldier
        if (who == player.id || radius <= 0.0 || distance(at, player.pos) > radius) return
        // A concealed sound reports only its square. The ripple carries no emitter ID or event type.
        val known = sightings.getOrNull(sighting(who))?.tick == completed &&
            lineOfSight(world, at, raised + Hearing.NOISE_HEIGHT, player.pos, player.eyes)
        val centre = if (known) at else Vec2(squareCentre(at.x, world.size.w), squareCentre(at.y, world.size.h))
        if (heardThisTick.add(centre)) sounds += Heard(centre, completed)
    }

    private fun squareCentre(metres: Double, edge: Double) =
        ((floor(metres / Hearing.SQUARE) + .5) * Hearing.SQUARE).coerceIn(0.0, edge)

    internal companion object {
        const val SIGHT_TICKS = 5 * TICKS_PER_SECOND
        const val RIPPLE_TICKS = 3 * TICKS_PER_SECOND / 2
    }
}
