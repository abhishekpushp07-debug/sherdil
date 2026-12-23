package app.sherdil.ai.minds

import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Hearing
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Sense
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** What a foe believes, and so what he is busy with. Every place comes from his own eyes and ears. */
sealed interface State {
    /** He knows of nothing and does his job. */
    data object Routine : State

    /** Something was not right at this spot, or within blur metres of it, so he goes to look. */
    data class Suspicious(val spot: Vec2, val blur: Double = 0.0) : State

    /** Someone is here. He searches with the weapon up. The points are empty until he has reached the last known place. */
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
            add(state.blur)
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
enum class Why { HEARD, SAW, CONFIRMED, NOTHING_THERE, LOST_SIGHT, SLIPPED_AWAY, GAVE_UP }

/** Every change of state is reported exactly once. */
data class Changed(val who: Long, val from: State, val to: State, val why: Why) : Event

/** Close enough to a spot to see that nobody is there. */
private const val LOOK_METRES = 1.5

/** Seconds from docs/v2/SENSES.md. */
private const val LOOK_LEAST = 8.0
private const val LOOK_MOST = 12.0
private const val SEARCH_LEAST = 30.0
private const val SEARCH_MOST = 45.0

/** What a search adds to the awareness he keeps, and the most that searches can leave him with. */
private const val WARIER = 20.0
private const val MOST_WARY = 30.0

/** He fights on for a second without seeing his man, then presses him where he saw him last for six. */
private const val UNSEEN_TICKS = 1 * TICKS_PER_SECOND
internal const val LOST_TICKS = 6 * TICKS_PER_SECOND

/**
 * One tick of thought. News is something he saw or heard since his last tick. A missed noise reached him while he was
 * far away, and counts as if he heard it now, because his awareness has drained since.
 */
internal fun reconsider(world: World, foe: Foe, mind: Mind, sense: Sense, news: Boolean, missed: Heard?): Changed? =
    rise(world, foe, mind.state, sense, news, missed) ?: when (val state = mind.state) {
        is State.Suspicious -> suspect(world, foe, mind, state, sense, news)
        is State.Combat -> fight(foe, mind, state, sense)
        is State.Lost -> if (mind.waits { LOST_TICKS }) null else Changed(foe.id, state, State.Alert(ground(world, foe, state.lastKnown)), Why.SLIPPED_AWAY)
        is State.Alert -> search(world, foe, mind, state, sense, news)
        State.Routine -> null
    }

/** The highest level counts, so he skips the lower ones. */
private fun rise(world: World, foe: Foe, from: State, sense: Sense, news: Boolean, missed: Heard?): Changed? {
    val seen = sense.lastSeen
    if (from is State.Combat) return null
    if (from is State.Lost) {
        // Awareness is still full just after he loses sight, so only his eyes bring him back.
        return if (sense.seesNow && seen != null) Changed(foe.id, from, State.Combat(seen), Why.SAW) else null
    }
    val aware = if (missed == null) sense.aware
    else max(sense.aware, (if (missed.alarms) Notice.ALERT else Notice.SUSPICIOUS).aware)
    if (aware < Notice.SUSPICIOUS.aware) return null
    if (aware >= Notice.SEEN.aware && sense.seesNow && seen != null) return Changed(foe.id, from, State.Combat(seen), Why.CONFIRMED)

    // What is left of his awareness after a search is not a reason to begin another.
    if (from == State.Routine && !news) return null
    val alert = aware >= Notice.ALERT.aware
    // Asked last, because a look for free ground is slow and most men are already as wary as this makes them.
    if (from is State.Alert || from is State.Suspicious && !alert) return null
    val spot = ground(world, foe, sense.clue ?: return null)
    val to = if (alert) State.Alert(spot) else suspicion(sense, spot)
    return Changed(foe.id, from, to, if (sense.byEar) Why.HEARD else Why.SAW)
}

/** A shot or a blast. A round he only felt has no radius, and it is as bad. */
internal val Heard.alarms get() = radius >= Hearing.ALARM_METRES || radius == 0.0

/** His clue is a sound, and not something he saw. */
private val Sense.byEar get() = heard.let { it != null && !seesNow && it.tick > (lastSeenTick ?: -1) }

private fun suspicion(sense: Sense, spot: Vec2): State.Suspicious {
    val heard = sense.heard
    // The spot may lie beside the middle of a rough place, and he still stays within that place.
    return State.Suspicious(spot, if (sense.byEar && heard != null) max(0.0, heard.blur - distance(heard.at, spot)) else 0.0)
}

/** He is close enough to look. A rough place he has reached only when no wall keeps him from seeing it. */
private fun near(world: World, foe: Foe, state: State.Suspicious): Boolean {
    val metres = distance(foe.pos, state.spot)
    return metres <= LOOK_METRES || metres <= state.blur && clear(world, foe.pos, state.spot)
}

/** The look begins when he is there, and whatever is new begins it again. */
private fun suspect(world: World, foe: Foe, mind: Mind, state: State.Suspicious, sense: Sense, news: Boolean): Changed? {
    val spot = if (news) sense.clue?.let { ground(world, foe, it) } else null
    if (spot != null) {
        val next = suspicion(sense, spot)
        if (mind.there && near(world, foe, next)) {
            // It goes on right here. He turns to it and looks on, or a row of steps would make his head twitch.
            mind.state = next
            mind.look = towards(foe, spot)
            mind.ticksLeft = null
        } else if (mind.there && !near(world, foe, state) && distance(spot, state.spot) < LOOK_METRES) {
            // He could not get to this place before, so he does not try again for each new sound.
            mind.ticksLeft = null
        } else mind.follow(next)
        return null
    }
    if (!mind.there && near(world, foe, state)) mind.lookRound(towards(foe, state.spot))
    // The time of his look begins when he is out of bed.
    if (!mind.there || mind.rise > 0 || mind.waits { world.ticks(LOOK_LEAST, LOOK_MOST) }) return null
    return Changed(foe.id, state, State.Routine, Why.NOTHING_THERE)
}

/** Only his eyes tell a fighting man where the other one is. */
private fun fight(foe: Foe, mind: Mind, state: State.Combat, sense: Sense): Changed? {
    val seen = sense.lastSeen
    if (sense.seesNow && seen != null) {
        if (seen != state.lastKnown) mind.state = State.Combat(seen)
        mind.ticksLeft = null
        return null
    }
    return if (mind.waits { UNSEEN_TICKS }) null else Changed(foe.id, state, State.Lost(state.lastKnown), Why.LOST_SIGHT)
}

/** His time runs from the last contact. When it is over he goes back to his job, but he stays on his guard. */
private fun search(world: World, foe: Foe, mind: Mind, state: State.Alert, sense: Sense, news: Boolean): Changed? {
    val spot = if (news) sense.clue?.let { ground(world, foe, it) } else null
    val partner = partner(world, foe, mind, spot != null)
    if (spot != null) {
        // He is at this place already. More sound gives him more time, but does not make him start again.
        if (mind.there && mind.point == 0 && distance(spot, state.lastKnown) < LOOK_METRES) mind.ticksLeft = null
        else mind.follow(State.Alert(spot))
        // The two share their time. The place he tells his partner in the next tick, when he can.
        partner?.ticksLeft = null
        return null
    }
    if (partner != null && partner.thoughtTick == world.tick) {
        // Only the first of the two in each tick counts the time, so both end together.
        mind.ticksLeft = partner.ticksLeft
        return null
    }
    if (mind.waits { world.ticks(SEARCH_LEAST, SEARCH_MOST) }) return null
    sense.base = max(sense.base, min(MOST_WARY, sense.base + WARIER))
    sense.aware = max(sense.aware, sense.base)
    return Changed(foe.id, state, State.Routine, Why.GAVE_UP)
}

/** A chance wait between so many seconds, in ticks. */
internal fun World.ticks(least: Double, most: Double) = (rng.between(least, most) * TICKS_PER_SECOND).roundToInt()
