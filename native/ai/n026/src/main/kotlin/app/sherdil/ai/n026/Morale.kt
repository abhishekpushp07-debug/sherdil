package app.sherdil.ai.n026

import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.World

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

/** Everything this phase remembers, in the world under "n026". */
class Morale : Part {
    override fun copy(): Morale = TODO()
    override fun digest(into: Digest): Unit = TODO()

    companion object {
        const val NAME = "n026"

        fun of(world: World): Morale = world.parts.getOrPut(NAME) { Morale() } as Morale
    }
}

/** The whole game up to here, with squads that can lose their nerve. */
fun Rules.withMorale(below: Below): Rules = TODO()
