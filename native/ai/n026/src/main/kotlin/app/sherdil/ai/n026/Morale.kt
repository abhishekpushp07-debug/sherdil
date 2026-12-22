package app.sherdil.ai.n026

import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import kotlin.math.max

/** Every amount that moves morale. The Sardar's 40 and the two break points are authored, the rest are our choices. */
object Nerve {
    const val START = 100.0
    const val DEATH = 80.0
    const val CROSSFIRE = 10.0
    const val SARDAR = 40.0
    const val SARDAR_FLOOR = 31.0
    const val GRENADE = 10.0
    const val HELP = 25.0
    /** Morale per second. */
    const val RECOVER = 1.0
    const val SHAKEN = 30.0
    const val BROKEN = 15.0
}

enum class NerveLevel { SHAKEN, BROKEN }

/** A squad's morale fell to a break point. */
data class NerveLost(val squad: Long, val level: NerveLevel) : Event

/** He reached a way out and left the world alive. */
data class Escaped(val who: Long) : Event
data class Surrendered(val who: Long) : Event
data class Tied(val who: Long) : Event

/** What a tied man tells. The id "remaining" goes with how many of his squad still fight. */
data class Intel(val who: Long, val id: String, val remaining: Int) : Event

/** Left alone too long, he took his weapon back. */
data class TookUpArms(val who: Long) : Event

/** The soldier's blast reached a man who had given himself up. */
data class Harmed(val who: Long) : Event

/** How a squad holds up. Its size is the number of men it started with. */
class SquadNerve(val size: Int) {
    var morale = Nerve.START
        internal set

    internal fun copy() = SquadNerve(size).also { it.morale = morale }

    internal fun digest(into: Digest) = with(into) {
        add(size)
        add(morale)
    }
}

/** Everything this phase remembers, in the world under "n026". */
class Morale : Part {
    private val squads = sortedMapOf<Long, SquadNerve>()

    /** The squad of every man ever seen, because a man who is gone still belonged somewhere. */
    private val squadOf = sortedMapOf<Long, Long>()

    operator fun get(squad: Long): SquadNerve? = squads[squad]

    /** Runs before anyone fires, so a man who falls on the first tick still counts in his squad's size. */
    internal fun enrol(world: World, rosters: List<Roster>) {
        rosters.forEach(::enrol)
        val listed = rosters.flatMapTo(hashSetOf()) { it.men }
        for (foe in world.foes) if (foe.hostile && foe.id !in listed) enrol(Roster(-foe.id - 1, listOf(foe.id)))
    }

    private fun enrol(roster: Roster) {
        if (roster.men.isNotEmpty()) squads.getOrPut(roster.id) { SquadNerve(roster.men.size) }
        for (man in roster.men) squadOf[man] = roster.id
    }

    /** What this tick did to every squad. */
    internal fun weigh(world: World) {
        for ((id, squad) in squads) {
            val deaths = world.events.count { it is Event.Kill && squadOf[it.target] == id }
            squad.morale = max(0.0, squad.morale - deaths * Nerve.DEATH / squad.size)
        }
    }

    override fun copy() = Morale().also {
        for ((id, squad) in squads) it.squads[id] = squad.copy()
        it.squadOf += squadOf
    }

    override fun digest(into: Digest) = with(into) {
        addAll(squads.entries) { (id, squad) ->
            add(id)
            squad.digest(this)
        }
        addAll(squadOf.entries) { (man, squad) ->
            add(man)
            add(squad)
        }
    }

    companion object {
        const val NAME = "n026"

        fun of(world: World): Morale = world.parts.getOrPut(NAME) { Morale() } as Morale
    }
}

/** The whole game up to here, with squads that can lose their nerve. */
fun Rules.withMorale(below: Below): Rules = this
    .with(Stage.AI) { world -> Morale.of(world).enrol(world, below.squads(world)) }
    .with(Stage.DAMAGE) { world -> Morale.of(world).weigh(world) }
