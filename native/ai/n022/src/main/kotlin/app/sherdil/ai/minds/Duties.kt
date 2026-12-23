package app.sherdil.ai.minds

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Digest
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance

/** A named spot on the map where men have something to do. */
data class Place(val id: String, val pos: Vec2)

/** A man's job while nothing disturbs him. It names places by id. */
sealed interface Duty {
    /** He stays where he started. */
    data object Stand : Duty

    /** He walks these places in order, round and round. Pause is in seconds, and null means what suits his kind. */
    data class Patrol(val points: List<String>, val pause: Double? = null) : Duty

    /** He watches the arc around a heading in radians. */
    data class Post(val place: String, val facing: Double) : Duty
    data class Fire(val place: String) : Duty
    data class Sleep(val place: String) : Duty
    data class Work(val place: String) : Duty

    /** He talks at this place with the foe of this id, who must have the same duty with him. */
    data class Chat(val place: String, val with: Long) : Duty
}

internal fun Duty.digest(into: Digest) = with(into) {
    when (val duty = this@digest) {
        Duty.Stand -> add(0)
        is Duty.Patrol -> {
            add(1)
            addAll(duty.points) { add(it) }
            addOptional(duty.pause) { add(it) }
        }
        is Duty.Post -> {
            add(2)
            add(duty.place)
            add(duty.facing)
        }
        is Duty.Fire -> {
            add(3)
            add(duty.place)
        }
        is Duty.Sleep -> {
            add(4)
            add(duty.place)
        }
        is Duty.Work -> {
            add(5)
            add(duty.place)
        }
        is Duty.Chat -> {
            add(6)
            add(duty.place)
            add(duty.with)
        }
    }
}

/** The ids of the places this duty names, in order. */
private val Duty.stops get() = when (this) {
    Duty.Stand -> emptyList()
    is Duty.Patrol -> points
    is Duty.Post -> listOf(place)
    is Duty.Fire -> listOf(place)
    is Duty.Sleep -> listOf(place)
    is Duty.Work -> listOf(place)
    is Duty.Chat -> listOf(place)
}

/** Two men who talk stand this far to the west and to the east of their place. */
private const val CHAT_STEP = 0.75

/** Where a man's own feet must fit. Beside a fire or a bench he finds room by himself. */
private fun Duty.footing(at: Vec2) = when (this) {
    is Duty.Patrol, is Duty.Post, is Duty.Sleep -> listOf(at)
    is Duty.Chat -> listOf(Vec2(at.x - CHAT_STEP, at.y), Vec2(at.x + CHAT_STEP, at.y))
    Duty.Stand, is Duty.Fire, is Duty.Work -> emptyList()
}

private fun metres(at: Vec2, shape: Shape) = when (shape) {
    is Shape.Circle -> distance(at, Vec2(shape.x, shape.y)) - shape.r
    is Shape.Box -> distance(at, Vec2(at.x.coerceIn(shape.x, shape.x + shape.w), at.y.coerceIn(shape.y, shape.y + shape.h)))
}

/** Rounding must not turn away a man who just touches a wall. */
private const val CLEARANCE = BODY_RADIUS - 1e-9

/** Whether a body fits here without touching the edge of the map or a piece of cover. */
internal fun fits(at: Vec2, size: Size, shapes: Sequence<Shape>) =
    at.x in CLEARANCE..size.w - CLEARANCE && at.y in CLEARANCE..size.h - CLEARANCE && shapes.all { metres(at, it) >= CLEARANCE }

/** Who does what in one scenario, by foe id. */
data class Roster(val places: List<Place>, val duties: Map<Long, Duty>) {
    /** Everything that keeps these men from their work, in words an author can act on. */
    fun problems(scenario: Scenario): List<String> = buildList {
        places.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys.forEach { add("Place \"$it\" is named twice") }
        for (place in places) if (place.pos !in scenario.size) add("Place \"${place.id}\" is outside the map")
        val men = scenario.foes.map { it.id }.toSet()
        for ((id, duty) in duties) {
            if (id !in men) add("Foe $id has a duty but is not in the scenario")
            for (stop in duty.stops) {
                val place = places.find { it.id == stop }
                if (place == null) add("Foe $id is sent to \"$stop\", which is not a place")
                else if (duty.footing(place.pos).any { !fits(it, scenario.size, scenario.cover.asSequence().map { it.shape }) }) {
                    val aside = if (duty is Duty.Chat) ", and each man stands $CHAT_STEP m to one side of the place" else ""
                    add("Foe $id has no room at \"$stop\": keep $BODY_RADIUS m from cover and the map edge$aside")
                }
            }
            when (duty) {
                is Duty.Patrol -> {
                    if (duty.points.isEmpty()) add("Foe $id patrols nowhere")
                    if (duty.pause != null && !(duty.pause.isFinite() && duty.pause >= 0.0)) add("Foe $id has an impossible pause")
                }
                is Duty.Post -> if (!duty.facing.isFinite()) add("Foe $id watches an impossible heading")
                is Duty.Chat -> when {
                    duty.with == id -> add("Foe $id talks to himself")
                    duty.with !in men -> add("Foe $id talks to foe ${duty.with}, who is not in the scenario")
                    duties[duty.with] != Duty.Chat(duty.place, id) -> {
                        add("Foe $id talks to foe ${duty.with}, who does not talk back at \"${duty.place}\"")
                    }
                }
                Duty.Stand, is Duty.Fire, is Duty.Sleep, is Duty.Work -> {}
            }
        }
    }
}

/** Gives the men of a new world their duties. Roster.problems says beforehand whether they can do them. */
fun World.assign(roster: Roster) {
    for ((id, duty) in roster.duties) {
        val foe = requireNotNull(foe(id)) { "Foe $id has a duty but is not in the world" }
        val mind = mindOf(this, foe)
        val stops = duty.stops.map { stop -> requireNotNull(roster.places.find { it.id == stop }) { "There is no place $stop" }.pos }
        mind.duty = duty
        // A man who names no place keeps the one where he stands.
        mind.route = stops.ifEmpty { listOf(foe.pos) }
        mind.facing = foe.heading
        mind.leg = 0
        // He leaves the pause or the walk of the old duty. A man on alert goes on with that first.
        if (mind.state == State.Routine) mind.enter(State.Routine)
    }
}
