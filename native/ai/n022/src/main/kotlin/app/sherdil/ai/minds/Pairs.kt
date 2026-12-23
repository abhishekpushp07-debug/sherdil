package app.sherdil.ai.minds

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.crossing
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.max
import kotlin.math.min

/** Two men on alert search together when they are at most this far apart. */
private const val PAIR_METRES = 20.0

/** So long after the last shot he feels safe enough to search with another man. */
private const val UNDER_FIRE_TICKS = 10 * TICKS_PER_SECOND

/** The second man stays this far behind the first. */
private const val BEHIND_METRES = 3.0

/** When he is farther behind than this he runs after him and looks ahead. */
private const val LEFT_BEHIND_METRES = 6.0
private const val CAUGHT_UP_METRES = 4.0
private const val HURRY_SPEED = 3.2

/** Closer than this he makes room. Behind a corner he comes closer to see the leader, but not as close as that. */
private const val ROOM_METRES = 2.0
private const val CORNER_METRES = 2.5

/** He lets a leader who comes back pass this far beside him. */
private const val PASS_METRES = 1.0

/** He waits when someone is so close in front of him. */
private const val WAIT_METRES = 1.3
internal const val STILL_TICKS = TICKS_PER_SECOND / 2

/** So far before a place he sees that another man has it already. */
private const val IN_USE_METRES = 3.0

private fun World.near(foe: Foe) = foe.hostile && !Senses.of(this)[foe].far && !Minds.of(this)[foe].out

/**
 * While shots fall each man looks to himself, or the second one would turn his back on the soldier. The ears count too,
 * because a man who has not had his turn in this tick has not dealt with the shot yet.
 */
private fun World.underFire(foe: Foe) =
    justNow(Minds.of(this)[foe].alarmTick) || Senses.of(this)[foe].heard.let { it != null && it.alarms && justNow(it.tick) }

private fun World.justNow(alarm: Long?) = alarm != null && tick - alarm < UNDER_FIRE_TICKS

/** He searches, and is free to do it with another man. */
private fun World.searches(foe: Foe) =
    near(foe) && Minds.of(this)[foe].let { it.state is State.Alert && !it.taken && !it.busy } && !underFire(foe)

/** Two men this close can whisper, when nothing high stands between them. */
private const val WHISPER_METRES = 6.0

/** What a man on alert believes. */
private val Mind.believed get() = (state as State.Alert).lastKnown

/**
 * Two men search one place, or the one with the older news can hear the newer place from the other. Nobody tells where
 * the soldier is while he sees him, because then the other would aim at a man only his partner can see.
 */
private fun World.agree(foe: Foe, other: Foe): Boolean {
    val (mine, his) = Minds.of(this).let { it[foe] to it[other] }
    if (distance(mine.believed, his.believed) < APART_METRES) return true
    val teller = if (mine.newsTick >= his.newsTick) foe else other
    return distance(foe.pos, other.pos) <= WHISPER_METRES && clear(this, foe.pos, other.pos) && !Senses.of(this)[teller].seesNow
}

/** Both know the newer place from now on. */
private fun share(one: Mind, other: Mind) {
    if (distance(one.believed, other.believed) < APART_METRES) return
    val (newer, older) = if (one.newsTick >= other.newsTick) one to other else other to one
    older.follow(State.Alert(newer.believed))
    older.newsTick = newer.newsTick
}

/**
 * The man he searches with. A pair stays as it is until one of them is gone, fights, is under fire, is far away, is moved by
 * another phase or knows of another place and cannot tell it. Then the other goes on alone: in the time that is left when his partner is only far away or has just given up, and otherwise all over again.
 */
internal fun partner(world: World, foe: Foe, mind: Mind, news: Boolean): Mind? {
    val minds = Minds.of(world)
    val old = mind.partner ?: return if (world.searches(foe)) pair(world, foe, mind) else null
    val other = world.foe(old)
    val his = other?.let { minds[it] }
    if (other != null && his?.partner == foe.id && world.searches(other) && world.searches(foe) && (news || world.agree(foe, other))) {
        // On a tick with news of his own he waits, for the other may hear the same in his turn.
        if (!news) share(mind, his)
        return his
    }
    val state = mind.state as State.Alert
    val left = mind.ticksLeft
    // The leader has his own search already. The second man begins one.
    val rest = other != null && other.hostile && his?.out == false && (Senses.of(world)[other].far || his.state !is State.Combat)
    if (mind.covers) mind.enter(State.Alert(state.lastKnown))
    mind.partner = null
    if (mind.ticksLeft == null && rest) mind.ticksLeft = left
    return null
}

/** The nearest free man becomes his partner. Whoever is nearer to the place leads. */
private fun pair(world: World, foe: Foe, mind: Mind): Mind? {
    val minds = Minds.of(world)
    var best: Foe? = null
    var metres = PAIR_METRES
    for (other in world.foes) {
        val away = distance(foe.pos, other.pos)
        val first = away < metres || away == metres && other.id < (best?.id ?: Long.MAX_VALUE)
        if (first && other !== foe && minds[other].partner == null && world.searches(other) && world.agree(foe, other)) {
            best = other
            metres = away
        }
    }
    val other = best ?: return null
    val his = minds.own(other)
    share(mind, his)
    val mine = mind.believed
    val order = compareBy<Foe>({ distance(it.pos, mine) }, { it.id })
    val leads = order.compare(foe, other) < 0
    val (leader, second) = if (leads) mind to his else his to mind
    // The one with more time left gives it to both. Null is a whole search.
    val left = mind.ticksLeft?.let { a -> his.ticksLeft?.let { b -> max(a, b) } }
    second.follow(State.Alert(second.believed))
    second.covers = true
    mind.partner = other.id
    his.partner = foe.id
    mind.ticksLeft = left
    his.ticksLeft = left
    return his
}

/**
 * One tick of the man who covers the leader's back. He walks backwards behind him and lets him pass when he turns round.
 * Once he stands he stands for a while, or every small change would make him step to and fro.
 */
internal fun cover(world: World, foe: Foe, mind: Mind, leader: Foe, walker: Walker) {
    hold(foe, mind, Pose.AIM)
    val apart = foe.pos - leader.pos
    val metres = apart.length
    val away = if (metres > 0.0) headingOf(apart) else foe.heading
    val inside = inside(world, foe)
    if (mind.still > 0) {
        mind.still--
        // Held up on a run he looks ahead all the time.
        return if (mind.runs) Unit else face(world, foe, away)
    }
    mind.runs = metres > if (mind.runs) CAUGHT_UP_METRES else LEFT_BEHIND_METRES
    // He walks out of a man he brushed against, and does not stop there.
    val to = if (inside != null) foe.pos - forward(towards(foe, inside.pos)) else nextStep(world, foe, mind, leader, away)
    if (to == null || blocked(world, foe, mind, to)) {
        mind.still = STILL_TICKS
        return if (mind.runs) Unit else face(world, foe, away)
    }
    val pull = metres - BEHIND_METRES
    // Only a man who runs looks ahead.
    mind.guard = if (mind.runs) null else away
    walker.go(world, foe, to, if (to == leader.pos && pull > 0.0) min(HURRY_SPEED, pull * TICKS_PER_SECOND) else SEARCH_SPEED)
    mind.guard = null
}

/** A man who stands so close that they touch. Of two second men only the one with the higher number makes room. */
private fun inside(world: World, foe: Foe): Foe? {
    val minds = Minds.of(world)
    return world.foes.find {
        it !== foe && it.velocity == AT_REST && distance(it.pos, foe.pos) < 2 * BODY_RADIUS && (it.id < foe.id || !minds[it].covers) && world.near(it)
    }
}

/** Where the second man goes now, or null when he is well where he is. */
private fun nextStep(world: World, foe: Foe, mind: Mind, leader: Foe, away: Double): Vec2? {
    val apart = foe.pos - leader.pos
    val metres = apart.length
    val pace = leader.velocity.length
    return when {
        mind.runs -> leader.pos
        pace > 0.0 && apart.x * leader.velocity.x + apart.y * leader.velocity.y > 0.0 -> {
            // How far to the right of the leader's way he stands, and to the left when it is less than 0.
            val right = Vec2(-leader.velocity.y, leader.velocity.x) * (1 / pace)
            val beside = apart.x * right.x + apart.y * right.y
            val side = if (beside < 0.0) -1.0 else 1.0
            if (beside * side < PASS_METRES) foe.pos + right * side else null
        }
        metres < ROOM_METRES -> leader.pos + forward(away) * BEHIND_METRES
        metres > BEHIND_METRES || metres > CORNER_METRES && !clear(world, foe.pos, leader.pos) -> leader.pos
        else -> null
    }
}

/** Another man is in his way. He waits for everybody but the second men with a higher number, so two of them never wait for each other. */
private fun blocked(world: World, foe: Foe, mind: Mind, to: Vec2): Boolean {
    val way = to - foe.pos
    val minds = Minds.of(world)
    return world.foes.any {
        val gap = it.pos - foe.pos
        it !== foe && it.id != mind.partner && gap.length < WAIT_METRES && gap.x * way.x + gap.y * way.y > 0.0 &&
            (it.id < foe.id || !minds[it].covers) && world.near(it)
    }
}

/** The place he searches now, or null for a second man and for everyone who does not search. */
private val Mind.goal get() = (state as? State.Alert)?.takeIf { !covers }?.let { it.points.getOrElse(point) { _ -> it.lastKnown } }

/** Another searcher walks the same way right in front of him, so he lets that man go ahead. */
internal fun queues(world: World, foe: Foe, to: Vec2): Boolean {
    val minds = Minds.of(world)
    val way = minds[foe].way ?: (to - foe.pos)
    return world.foes.any {
        val gap = it.pos - foe.pos
        val his = minds[it]
        // A man who has got where he wanted only turns round there, and is in nobody's row.
        if (it === foe || his.there || gap.length >= WAIT_METRES || gap.x * way.x + gap.y * way.y <= 0.0) false
        else {
            val goes = his.way ?: his.goal?.let { goal -> goal - it.pos } ?: it.velocity
            val along = goes.x * way.x + goes.y * way.y
            // Of two who stand and would wait for each other the one with the lower number goes.
            along > 0.0 && (it.velocity != AT_REST || it.id < foe.id) && world.near(it)
        }
    }
}

/** He can see over low cover. */
internal fun clear(world: World, from: Vec2, to: Vec2) = world.cover.none { it.kind.height != CoverHeight.LOW && crossing(from, to, it.shape) != null }

/** Another man stands before him on the last metres to a place, so he looks from here. */
internal fun inUse(world: World, foe: Foe, at: Vec2): Boolean {
    val mine = distance(foe.pos, at)
    val minds = Minds.of(world)
    return mine <= IN_USE_METRES && world.foes.any {
        val his = distance(it.pos, at)
        it !== foe && min(mine, distance(it.pos, foe.pos)) < PASS_METRES && (his < mine || his == mine && it.id < foe.id) && world.near(it) &&
            // Someone who is only on his way past does not count.
            (it.velocity == AT_REST && (minds[it].there || minds[it].covers) && his < APART_METRES || minds[it].goal?.let { goal -> distance(goal, at) < APART_METRES } == true)
    }
}

/** The first place after the one he looked at where no other man looks now, or null when that was the last. */
internal fun nextPlace(world: World, foe: Foe, mind: Mind, points: List<Vec2>): Int? {
    val minds = Minds.of(world)
    return (mind.point + 1..points.lastIndex).firstOrNull { index ->
        world.foes.none {
            val his = minds[it]
            val looks = his.there && distance(it.pos, points[index]) < APART_METRES
            it !== foe && !his.covers && (looks || his.goal?.let { goal -> distance(goal, points[index]) < APART_METRES } == true) && world.near(it)
        }
    }
}
