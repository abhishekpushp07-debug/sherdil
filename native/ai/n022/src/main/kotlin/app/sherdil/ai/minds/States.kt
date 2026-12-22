package app.sherdil.ai.minds

import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Sense
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Vec2
import kotlin.math.max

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

/** A noise that carries this far is a shot or a blast, and nobody takes it for a footstep. */
private const val LOUD_METRES = 40.0

/**
 * What his senses make of him now, or null when nothing changes. The highest level counts, so he skips the lower ones.
 * A noise he missed while he was far away counts as if he heard it now, because his awareness has drained since.
 */
internal fun changeOf(who: Long, from: State, sense: Sense, missed: Heard?): Changed? {
    val seen = sense.lastSeen
    if (from is State.Combat) return null
    if (from is State.Lost) {
        // Awareness is still full just after he loses sight, so only his eyes bring him back.
        return if (sense.seesNow && seen != null) Changed(who, from, State.Combat(seen), Why.SAW) else null
    }
    val aware = if (missed == null) sense.aware
    else max(sense.aware, (if (missed.radius >= LOUD_METRES) Notice.ALERT else Notice.SUSPICIOUS).aware)
    if (aware < Notice.SUSPICIOUS.aware) return null
    if (aware >= Notice.SEEN.aware && sense.seesNow && seen != null) return Changed(who, from, State.Combat(seen), Why.CONFIRMED)

    val heard = sense.heard
    val byEar = heard != null && heard.tick > (sense.lastSeenTick ?: -1)
    val spot = (if (byEar) heard?.at else seen) ?: return null
    val to = when {
        aware >= Notice.ALERT.aware && from !is State.Alert -> State.Alert(spot)
        from == State.Routine -> State.Suspicious(spot)
        else -> return null
    }
    return Changed(who, from, to, if (byEar) Why.HEARD else Why.SAW)
}
