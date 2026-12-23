package app.sherdil.ai.minds

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.Routine
import app.sherdil.rules.Scenario
import app.sherdil.rules.Setup
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.contains
import app.sherdil.rules.crossing
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max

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

internal fun metres(at: Vec2, shape: Shape) = when (shape) {
    is Shape.Circle -> distance(at, Vec2(shape.x, shape.y)) - shape.r
    is Shape.Box -> distance(at, Vec2(at.x.coerceIn(shape.x, shape.x + shape.w), at.y.coerceIn(shape.y, shape.y + shape.h)))
}

/** Rounding must not turn away a man who just touches a wall. */
private const val CLEARANCE = BODY_RADIUS - 1e-9

/** Whether a body fits here without touching the edge of the map or a piece of cover. */
internal fun fits(at: Vec2, size: Size, shapes: Sequence<Shape>) =
    at.x in CLEARANCE..size.w - CLEARANCE && at.y in CLEARANCE..size.h - CLEARANCE && shapes.all { metres(at, it) >= CLEARANCE }

/** A man warms himself this far from the fire, or a little farther where the ground is not free. */
private const val FIRE_METRES = 1.2

/** A man at work stands close to his bench. */
private const val WORK_METRES = 0.8
private const val FARTHEST_METRES = 1.5
private const val FARTHER_METRES = 0.1

/** Two men on the same beat walk this far beside each other, so they never touch. */
private const val LANE_METRES = 0.8

/** A lane farther from the first one is another beat. */
private const val FARTHEST_LANE_METRES = 3.0

/** So finely he feels his way along a lane. */
private const val OPEN_STEP_METRES = 0.2

/** Two men who sit beside each other keep this much room. */
private const val ELBOW_METRES = 0.8

/** So many places are tried round a circle. */
private const val DIRECTIONS = 36

/** First straight ahead, and then one step to each side, two steps, and so on. */
private fun outward(step: Int) = if (step % 2 == 0) step / 2 else -(step + 1) / 2

/** A body has room on this spot, away from the men who are there already, and nothing lies between it and the place. */
private fun free(spot: Vec2, place: Vec2, size: Size, cover: List<Shape>, taken: List<Vec2>) =
    fits(spot, size, cover.asSequence()) && taken.all { distance(it, spot) >= ELBOW_METRES - 1e-9 } &&
        // The fire itself may be a piece of cover, and that does not stand between him and the fire.
        cover.all { place in it || crossing(spot, place, it) == null }

/** The spot beside a place that asks for the shortest way round, with nothing between the two. Null when all are taken. */
private fun beside(place: Vec2, from: Vec2, metres: Double, size: Size, cover: List<Shape>, taken: List<Vec2>): Vec2? {
    val nearest = headingOf(from - place)
    var radius = metres
    while (radius <= max(FARTHEST_METRES, metres) + 1e-9) {
        for (step in 0 until DIRECTIONS) {
            val spot = place + forward(nearest + outward(step) * 2 * PI / DIRECTIONS) * radius
            if (free(spot, place, size, cover, taken)) return spot
        }
        radius += FARTHER_METRES
    }
    return null
}

/** Whether a body can walk straight from one spot to the other. */
private fun open(from: Vec2, to: Vec2, size: Size, cover: List<Shape>): Boolean {
    val steps = ceil(distance(from, to) / OPEN_STEP_METRES).toInt()
    return (0..steps).all { fits(between(from, to, it / max(1, steps).toDouble()), size, cover.asSequence()) }
}

/**
 * The beat of a man who walks it with others. The whole beat moves by one step, to the right if there is room, so that
 * on every leg he keeps his distance from the men before him. A lane that runs into something between two stops
 * counts only when there is no better one. Null where no lane fits.
 */
private fun lane(stops: List<Vec2>, before: List<List<Vec2>>, size: Size, cover: List<Shape>, taken: List<Vec2>): List<Vec2>? {
    if (before.isEmpty()) return stops
    val ways = stops.indices.map { stops[(it + 1) % stops.size] - stops[it] }.filter { it.length > 0.0 }.map { it * (1 / it.length) }
    val ahead = ways.firstOrNull()?.let { headingOf(it) } ?: 0.0
    var blocked: List<Vec2>? = null
    var metres = LANE_METRES
    while (metres <= FARTHEST_LANE_METRES) {
        for (step in 0 until DIRECTIONS) {
            val shift = forward(ahead + PI / 2 + outward(step) * 2 * PI / DIRECTIONS) * metres
            val route = stops.map { it + shift }
            val apart = before.all { other ->
                val gap = route[0] - other[0]
                gap.length >= LANE_METRES - 1e-9 && ways.all { abs(it.x * gap.y - it.y * gap.x) >= LANE_METRES - 1e-9 }
            }
            if (!apart || !stops.indices.all { free(route[it], stops[it], size, cover, taken) }) continue
            if (route.indices.all { open(route[it], route[(it + 1) % route.size], size, cover) }) return route
            blocked = blocked ?: route
        }
        metres += FARTHER_METRES
    }
    return blocked
}

/** Puts him on a beat with the men before him. This answers false when there is no lane for him. */
internal fun Mind.walkLane(foe: Foe, stops: List<Vec2>, before: List<List<Vec2>>, world: World, taken: List<Vec2>): Boolean {
    // A mission may name no stops at all. Then he stays where he is.
    route = lane(stops, before, world.size, world.cover.map { it.shape }, taken)?.ifEmpty { listOf(foe.pos) } ?: return false
    facing = foe.heading
    // Men on one beat are at different stops of it.
    leg = before.size % route.size
    // Straight to a stop he would cross the others for a whole leg.
    if (before.isNotEmpty()) entry = nearest(route[(leg + route.size - 1) % route.size], route[leg], foe.pos)
    return true
}

/** Where a man stands who only wants to stay: right here, or close by when others need this ground. */
private fun ground(from: Vec2, size: Size, cover: List<Shape>, taken: List<Vec2>) =
    if (taken.all { distance(it, from) >= ELBOW_METRES - 1e-9 }) from else beside(from, from, ELBOW_METRES, size, cover, taken) ?: from

/** Where this duty takes a man who starts here, or null when there is no free ground beside his place. */
private fun Duty.route(id: Long, from: Vec2, places: List<Vec2>, size: Size, cover: List<Shape>, taken: List<Vec2>): List<Vec2>? = when (this) {
    is Duty.Fire -> beside(places.single(), from, FIRE_METRES, size, cover, taken)?.let { listOf(it) }
    is Duty.Work -> beside(places.single(), from, WORK_METRES, size, cover, taken)?.let { listOf(it) }
    // A second man for the same post or bed takes the ground beside it.
    is Duty.Post, is Duty.Sleep -> {
        val at = places.single()
        val spot = if (taken.all { distance(it, at) >= ELBOW_METRES }) at else beside(at, from, WORK_METRES, size, cover, taken)
        spot?.let { listOf(it) }
    }
    // The one with the lower number stands to the west.
    is Duty.Chat -> listOf(footing(places.single())[if (id < with) 0 else 1])
    // A man who names no place keeps the one where he stands.
    else -> places.ifEmpty { listOf(from) }
}

/** Who does what in one scenario, by foe id. The scenario carries it among its setups, so everyone knows his duty before the first tick. */
data class Roster(val places: List<Place>, val duties: Map<Long, Duty>) : Setup {
    override val name get() = Minds.KEY

    override fun make(world: World) = Minds().also { give(world, it) }

    /** A copy does the work of his original. Only two men can talk, so a copy of one, or one left alone, stands where he starts. */
    override fun withMen(gone: Set<Long>, copies: Map<Long, Long>): Roster {
        val stay = duties.filterKeys { it !in gone }.mapValues { (_, duty) -> if (duty is Duty.Chat && duty.with in gone) Duty.Stand else duty }
        val more = copies.toSortedMap().mapNotNull { (id, first) -> duties[first]?.let { id to if (it is Duty.Chat) Duty.Stand else it } }
        return copy(duties = stay + more)
    }

    /** Everything that keeps these men from their work, in words an author can act on. */
    override fun problems(scenario: Scenario): List<String> = buildList {
        places.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys.forEach { add("Place \"$it\" is named twice") }
        for (place in places) if (place.pos !in scenario.size) add("Place \"${place.id}\" is outside the map")
        for (fire in duties.values.filterIsInstance<Duty.Fire>().map { it.place }.distinct()) {
            val at = places.find { it.id == fire }?.pos ?: continue
            if (scenario.cover.none { it.kind?.height == CoverHeight.LOW && at in it.shape }) {
                add("Fire \"$fire\" has no stones: put a low piece of cover on it, or men will walk through it")
            }
        }
        val men = scenario.foes.map { it.id }.toSet()
        val cover = scenario.cover.map { it.shape }
        val starts = scenario.foes.filter { stands(it.id, it.routine) }.associate { it.id to it.pos }
        val standing = standing(starts, scenario.size, cover)
        // Nobody chose the start of a copy, so only the scenario as its author wrote it can be wrong here.
        val authored = scenario.level == null
        if (authored) for ((id, at) in starts) if (standing[id] != at) {
            add(if (id in duties) "Foe $id is told to stand where another man has to be" else "Foe $id has no duty and starts where another man has to be")
        }
        val taken = (standing.values + footings<Duty.Chat>()).toMutableList()
        val pairs = mutableSetOf<Vec2>()
        val beats = mutableMapOf<Duty, List<List<Vec2>>>()
        for ((id, duty) in duties.toSortedMap()) {
            if (id !in men) add("Foe $id has a duty but is not in the scenario")
            for (stop in duty.stops) {
                val place = places.find { it.id == stop }
                if (place == null) add("Foe $id is sent to \"$stop\", which is not a place")
                else if (duty.footing(place.pos).any { !fits(it, scenario.size, cover.asSequence()) }) {
                    val aside = if (duty is Duty.Chat) ", and each man stands $CHAT_STEP m to one side of the place" else ""
                    add("Foe $id has no room at \"$stop\": keep $BODY_RADIUS m from cover and the map edge$aside")
                }
            }
            val from = scenario.foes.find { it.id == id }?.pos
            val stops = duty.stops.mapNotNull { stop -> places.find { it.id == stop }?.pos }
            // A copy without room or without a lane of his own is no mistake. He stands where he starts.
            if (from != null && stops.size == duty.stops.size && duty is Duty.Patrol) {
                val before = beats[duty].orEmpty()
                val route = lane(stops, before, scenario.size, cover, taken)
                if (route != null) beats[duty] = before + listOf(route)
                else if (authored) add("Foe $id has no lane of his own beside ${duty.points.joinToString(" and ") { "\"$it\"" }}")
            } else if (from != null && stops.size == duty.stops.size && duty != Duty.Stand) {
                val route = duty.route(id, from, stops, scenario.size, cover, taken)
                if (duty is Duty.Chat) {
                    if (!pairs.add(route!!.single())) add("Foe $id has no room to talk at \"${duty.place}\": another pair stands there")
                } else if (route != null) {
                    taken += route
                } else if (authored) {
                    add("Foe $id finds no free ground within $FARTHEST_METRES m of \"${duty.stops.single()}\"")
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

    /** He stays where the scenario puts him. */
    private fun stands(id: Long, routine: Routine) = when (duties[id]) {
        null -> routine !is Routine.Patrol || routine.points.isEmpty()
        else -> duties[id] == Duty.Stand
    }

    /** The very ground that men with this kind of duty need. */
    private inline fun <reified T : Duty> footings() = duties.values.filterIsInstance<T>().flatMap { duty ->
        duty.stops.flatMap { stop -> places.find { it.id == stop }?.let { duty.footing(it.pos) }.orEmpty() }
    }.distinct()

    /** Where the men stay who only stand, given where they start. They leave pairs, posts and beds to those who need them. */
    private fun standing(starts: Map<Long, Vec2>, size: Size, cover: List<Shape>): Map<Long, Vec2> {
        val needed = footings<Duty.Chat>() + footings<Duty.Post>() + footings<Duty.Sleep>()
        val spots = starts.toSortedMap()
        for ((id, from) in starts.toSortedMap()) {
            // Two men whom the author put close together stay so.
            if (needed.any { distance(it, from) < ELBOW_METRES }) spots[id] = ground(from, size, cover, needed + spots.filterKeys { it != id }.values)
        }
        return spots
    }

    /**
     * With exact, a man who stands or sleeps gets the very spot the roster names, whoever is near it. A man on a beat gets
     * its very line, unless another man walks that already. Then he gets a lane beside it, if there is one.
     */
    internal fun give(world: World, minds: Minds, exact: Boolean = false) {
        val cover = world.cover.map { it.shape }
        // Whoever gets a new duty leaves his old place free for the others.
        for (id in duties.keys) world.foe(id)?.let { minds.own(it).relieve() }
        val starts = if (exact) emptyMap() else world.foes.filter { stands(it.id, it.routine) }.associate { it.id to it.pos }
        val standing = standing(starts, world.size, cover)
        for ((id, at) in standing) if (at != starts[id]) world.foe(id)?.let { minds.own(it).stand(it, at) }
        val claimed = if (exact) emptyList() else standing.values + footings<Duty.Chat>()
        // Copies have higher numbers than the author's men, so his men keep the places themselves.
        for ((id, duty) in duties.toSortedMap()) {
            val foe = requireNotNull(world.foe(id)) { "Foe $id has a duty but is not in the world" }
            val mind = minds.own(foe)
            mind.duty = duty
            if (!exact && duty == Duty.Stand) {
                mind.stand(foe, standing.getValue(id))
                continue
            }
            val stops = duty.stops.map { stop -> requireNotNull(places.find { it.id == stop }) { "There is no place $stop" }.pos }
            // A man on his beat only passes by.
            val taken = claimed + world.foes.filter { it !== foe && minds[it].duty !is Duty.Patrol }.flatMap { minds[it].route }
            val before = world.foes.filter { it !== foe && minds[it].duty == duty }.map { minds[it].route }
            val named = exact && (duty is Duty.Post || duty is Duty.Sleep)
            val fits = if (duty is Duty.Patrol) {
                val others = if (exact && stops !in before) emptyList() else before
                mind.walkLane(foe, stops, others, world, taken) || exact && mind.walkLane(foe, stops, emptyList(), world, taken).also {
                    // Behind the man on the same line, and not in him.
                    mind.leg = before.size % mind.route.size
                }
            } else {
                val route = duty.route(id, foe.pos, stops, world.size, cover, if (named) emptyList() else taken)
                // An order in the middle of a fight never fails. Without room he goes as close to the place as he can.
                mind.route = route ?: stops
                mind.leg = 0
                exact || route != null
            }
            if (!fits) {
                mind.duty = Duty.Stand
                mind.stand(foe, ground(foe.pos, world.size, cover, taken))
                continue
            }
            mind.facing = when (duty) {
                is Duty.Post -> duty.facing
                is Duty.Fire, is Duty.Work, is Duty.Chat -> headingOf(stops.single() - mind.route.single())
                else -> foe.heading
            }
            // He leaves the pause or the walk of the old duty. A man on alert goes on with that first.
            if (mind.state == State.Routine) mind.enter(State.Routine)
        }
    }
}

/**
 * Relieves men in a world that runs already, as a mission does when it gives them new orders. A post or a
 * bed is exactly where it says, whoever is there, so a mission gives each man a place of his own. Men on one beat may
 * share it: the first has its very line and the others walk beside him.
 */
fun World.assign(roster: Roster) = roster.give(this, Minds.own(this), exact = true)
