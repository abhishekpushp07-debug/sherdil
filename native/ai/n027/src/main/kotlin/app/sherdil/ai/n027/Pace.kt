package app.sherdil.ai.n027

import app.sherdil.rules.DT
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Part
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import kotlin.math.max
import kotlin.math.min

/** How hot a fight feels, from 0 to 100. The amounts are our choices. */
object Heat {
    const val MOST = 100.0
    const val PER_FIGHTER = 12.0

    /** Points a second. */
    const val RISE = 20.0
    const val DRAIN = 5.0

    /** A fight must be over for this long before the heat drains. */
    const val QUIET_TICKS = 5 * TICKS_PER_SECOND

    const val CALM_UP_TO = 25.0
    const val HOT_FROM = 60.0

    /** Help that may wait comes after this long, however hot the fight is. */
    const val LONGEST_WAIT_TICKS = 30 * TICKS_PER_SECOND
}

enum class Mood { CALM, TENSE, HOT }

/** It always follows from the intensity, so nobody stores it. */
fun mood(intensity: Double) = when {
    intensity <= Heat.CALM_UP_TO -> Mood.CALM
    intensity < Heat.HOT_FROM -> Mood.TENSE
    else -> Mood.HOT
}

/** Everything the director remembers, in the world under "n027". */
class Director : Part {
    var intensity = 0.0
        internal set

    /** The last tick when someone fought the soldier or he was hurt. */
    internal var lastFight = 0L

    override fun copy() = Director().also {
        it.intensity = intensity
        it.lastFight = lastFight
    }

    override fun digest(into: Digest) = with(into) {
        add(intensity)
        add(lastFight)
    }

    companion object {
        const val NAME = "n027"

        fun of(world: World) = world.parts.getOrPut(NAME) { Director() } as Director
    }
}

/** Harm to the soldier and men who fight him heat the fight. Quiet cools it. */
internal fun feel(world: World, below: Below) {
    val director = Director.of(world)
    val fighters = world.foes.count { it.hostile && below.threat(world, it) == Threat.FIGHTING }
    val harm = world.events.sumOf { if (it is Event.Hit && it.target == world.soldier.id) it.damage else 0.0 }
    if (fighters > 0 || harm > 0.0) director.lastFight = world.tick
    val hurt = director.intensity + harm
    val risen = min(hurt + Heat.RISE * DT, fighters * Heat.PER_FIGHTER)
    val drained = if (world.tick - director.lastFight > Heat.QUIET_TICKS) hurt - Heat.DRAIN * DT else hurt
    director.intensity = max(drained, risen).coerceIn(0.0, Heat.MOST)
}

/** Whether the heat lets a squad come. Where it may come in is another question, which this never answers. */
internal fun mayArrive(world: World, squad: DueSquad) = !squad.optional ||
    mood(Director.of(world).intensity) != Mood.HOT || world.tick - squad.since >= Heat.LONGEST_WAIT_TICKS
