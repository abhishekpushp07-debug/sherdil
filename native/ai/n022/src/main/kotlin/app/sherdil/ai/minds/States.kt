package app.sherdil.ai.minds

import app.sherdil.ai.senses.Sense
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Vec2

/** What a foe believes, and so what he is busy with. Every place comes from his own eyes and ears. */
sealed interface State {
    /** He knows of nothing and does his job. */
    data object Routine : State

    /** Something was not right at this spot, so he goes to look. */
    data class Suspicious(val spot: Vec2) : State

    /** Someone is here. He searches these points, weapon up. */
    data class Alert(val lastKnown: Vec2, val points: List<Vec2> = emptyList()) : State

    /** He knows exactly whom he fights. */
    data class Combat(val lastKnown: Vec2) : State

    /** The other man slipped out of sight during the fight. */
    data class Lost(val lastKnown: Vec2) : State
}

internal fun State.digest(into: Digest) = with(into) {
    when (val state = this@digest) {
        State.Routine -> add(0)
        is State.Suspicious -> {
            add(1)
            add(state.spot)
        }
        is State.Alert -> {
            add(2)
            add(state.lastKnown)
            addAll(state.points) { add(it) }
        }
        is State.Combat -> {
            add(3)
            add(state.lastKnown)
        }
        is State.Lost -> {
            add(4)
            add(state.lastKnown)
        }
    }
}

/** Why a foe changed his mind, for a log that a person can read. */
enum class Why { HEARD, SAW, CONFIRMED }

/** Every change of state is reported exactly once. */
data class Changed(val who: Long, val from: State, val to: State, val why: Why) : Event

/** Awareness runs from 0 to 100. These levels come from docs/v2/SENSES.md and are meant to move to N021. */
internal object Aware {
    const val SUSPICIOUS = 35.0
    const val ALERT = 70.0
    const val SURE = 100.0
}

/** What his senses make of him now, or null when nothing changes. The highest level counts, so he skips the lower ones. */
internal fun changeOf(who: Long, from: State, sense: Sense): Changed? {
    val seen = sense.lastSeen
    if (from is State.Combat) return null
    if (from is State.Lost) {
        // Awareness is still full just after he loses sight, so only his eyes bring him back.
        return if (sense.seesNow && seen != null) Changed(who, from, State.Combat(seen), Why.SAW) else null
    }
    if (sense.aware < Aware.SUSPICIOUS) return null
    if (sense.aware >= Aware.SURE && seen != null) return Changed(who, from, State.Combat(seen), Why.CONFIRMED)

    val byEar = sense.heard != null && (seen == null || sense.heardTick > sense.lastSeenTick)
    val spot = (if (byEar) sense.heard else seen) ?: return null
    val to = when {
        sense.aware >= Aware.ALERT && from !is State.Alert -> State.Alert(spot)
        from == State.Routine -> State.Suspicious(spot)
        else -> return null
    }
    return Changed(who, from, to, if (byEar) Why.HEARD else Why.SAW)
}
