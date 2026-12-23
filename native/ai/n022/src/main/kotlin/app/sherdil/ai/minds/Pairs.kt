package app.sherdil.ai.minds

import app.sherdil.ai.senses.Senses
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

/** The second man stays this far behind the first. */
private const val BEHIND_METRES = 3.0

/** When he is farther behind than this he runs after him and looks ahead. */
private const val LEFT_BEHIND_METRES = 4.5
private const val HURRY_SPEED = 3.2

/** Closer than this he makes room, and lets a leader who comes back pass this far beside him. */
private const val ROOM_METRES = 2.0
private const val PASS_METRES = 1.0

/** So far before a place he sees that another man has it already. */
private const val IN_USE_METRES = 3.0

private fun World.near(foe: Foe) = foe.hostile && !Senses.of(this)[foe].far && !Minds.of(this)[foe].out

private fun World.searches(foe: Foe) = near(foe) && Minds.of(this)[foe].state is State.Alert

/**
 * The man he searches with. A pair stays as it is until one of them is gone, fights or is far away. Then the other goes on
 * alone: in the time that is left when his partner is only far away or has just given up, and otherwise all over again.
 */
internal fun partner(world: World, foe: Foe, mind: Mind): Mind? {
    val minds = Minds.of(world)
    val old = mind.partner ?: return pair(world, foe, mind)
    val other = world.foe(old)
    val his = other?.let { minds[it] }
    if (other != null && his?.partner == foe.id && world.searches(other)) return his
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
        if (first && other !== foe && minds[other].partner == null && world.searches(other)) {
            best = other
            metres = away
        }
    }
    val other = best ?: return null
    val his = minds.own(other)
    val mine = (mind.state as State.Alert).lastKnown
    val order = compareBy<Foe>({ distance(it.pos, mine) }, { it.id })
    val leads = order.compare(foe, other) < 0
    val (leader, second) = if (leads) mind to his else his to mind
    // The one with more time left gives it to both. Null is a whole search.
    val left = mind.ticksLeft?.let { a -> his.ticksLeft?.let { b -> max(a, b) } }
    second.follow(State.Alert((leader.state as State.Alert).lastKnown))
    second.covers = true
    mind.partner = other.id
    his.partner = foe.id
    mind.ticksLeft = left
    his.ticksLeft = left
    return his
}

/** One tick of the man who covers the leader's back. He walks backwards behind him and lets him pass when he turns round. */
internal fun cover(world: World, foe: Foe, mind: Mind, leader: Foe, walker: Walker) {
    hold(foe, mind, Pose.AIM)
    val apart = foe.pos - leader.pos
    val metres = apart.length
    val out = if (metres > 0.0) apart * (1 / metres) else Vec2(1.0, 0.0)
    if (metres > LEFT_BEHIND_METRES) {
        walker(world, foe, leader.pos, HURRY_SPEED)
        return
    }
    val away = headingOf(out)
    val pace = leader.velocity.length
    val comes = pace > 0.0 && apart.x * leader.velocity.x + apart.y * leader.velocity.y > 0.0
    val crowd = world.foes.find { it !== foe && it !== leader && distance(it.pos, foe.pos) < PASS_METRES && world.near(it) }
    val to = when {
        crowd != null -> foe.pos + forward(towards(foe, crowd.pos)) * -PASS_METRES
        comes -> {
            // How far to the right of the leader's way he stands, and to the left when it is less than 0.
            val right = Vec2(-leader.velocity.y, leader.velocity.x) * (1 / pace)
            val beside = apart.x * right.x + apart.y * right.y
            val side = if (beside < 0.0) -1.0 else 1.0
            if (beside * side < PASS_METRES) foe.pos + right * side else null
        }
        metres < ROOM_METRES -> leader.pos + out * BEHIND_METRES
        metres > BEHIND_METRES || !clear(world, foe.pos, leader.pos) -> leader.pos
        else -> null
    }
    if (to == null) return face(world, foe, away)
    val pull = metres - BEHIND_METRES
    mind.guard = away
    walker(world, foe, to, if (to == leader.pos && pull > 0.0) min(HURRY_SPEED, pull * TICKS_PER_SECOND) else SEARCH_SPEED)
    mind.guard = null
}

/** He can see over low cover. */
private fun clear(world: World, from: Vec2, to: Vec2) = world.cover.none { it.kind.height != CoverHeight.LOW && crossing(from, to, it.shape) != null }

/** Another man stands before him on the last metres to a place, so he looks from here. */
internal fun inUse(world: World, foe: Foe, at: Vec2): Boolean {
    val mine = distance(foe.pos, at)
    return mine <= IN_USE_METRES && world.foes.any {
        val his = distance(it.pos, at)
        it !== foe && distance(it.pos, foe.pos) < PASS_METRES && (his < mine || his == mine && it.id < foe.id) && world.near(it)
    }
}

/** The first place after the one he looked at where no other man looks now, or null when that was the last. */
internal fun nextPlace(world: World, foe: Foe, mind: Mind, points: List<Vec2>): Int? {
    val minds = Minds.of(world)
    return (mind.point + 1..points.lastIndex).firstOrNull { index ->
        world.foes.none {
            val his = minds[it]
            val places = (his.state as? State.Alert)?.points.orEmpty()
            it !== foe && !his.covers && his.point in places.indices && distance(places[his.point], points[index]) < APART_METRES && world.near(it)
        }
    }
}
